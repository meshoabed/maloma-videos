package eg.meshoabed.maloma;

import android.Manifest;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/**
 * مكتبة فيديوهات «معلومة برمجية على السريع» كتطبيق.
 * الصفحة نفسها هي اللي بتشتغل جوه WebView، والتطبيق بيضيف: تحميل الفيديو على الموبايل،
 * ملء الشاشة، شاشة مفيش نت، وزرار رجوع محترم.
 */
public class MainActivity extends Activity {

    private static final String TAG = "MalomaVideos";
    private static final String LIBRARY_URL = "https://meshoabed.github.io/maloma-videos/?app=1";
    private static final int REQ_WRITE_STORAGE = 41;

    private FrameLayout root;
    private WebView web;
    private ProgressBar pageBar;
    private View errorView;
    private TextView errorText;
    private View dlBar;
    private TextView dlText;
    private ProgressBar dlProgress;

    private View fullscreenView;
    private WebChromeClient.CustomViewCallback fullscreenCallback;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private long downloadId = -1L;
    private String downloadFileName = "";
    private String lastUrl;
    private String lastTitle;
    private int collisionRetries = 0;

    private long shareDownloadId = -1L;
    private String shareTitle = "";
    private String shareCaption = "";
    private File shareTarget;
    private String pendingUrl;
    private String pendingName;
    private String pendingTitle;

    private boolean pageFailed = false;
    private boolean exitArmed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        root = findViewById(R.id.root);
        web = findViewById(R.id.web);
        pageBar = findViewById(R.id.page_bar);
        errorView = findViewById(R.id.error_view);
        errorText = findViewById(R.id.error_text);
        dlBar = findViewById(R.id.dl_bar);
        dlText = findViewById(R.id.dl_text);
        dlProgress = findViewById(R.id.dl_progress);

        findViewById(R.id.retry).setOnClickListener(v -> reloadPage());
        findViewById(R.id.refresh).setOnClickListener(v -> reloadPage());

        applyWindowInsets(findViewById(R.id.content));
        setupWebView();
        registerDownloadReceiver();

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl(LIBRARY_URL);
        }
    }

    /** من أندرويد 15 التطبيق بيملا الشاشة، فبنسيب مساحة للستاتس بار وزرار التنقل. */
    private void applyWindowInsets(final View content) {
        if (Build.VERSION.SDK_INT < 35) return;
        content.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(
                    android.view.WindowInsets.Type.systemBars()
                            | android.view.WindowInsets.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    private void reloadPage() {
        hideError();
        if (web.getUrl() == null) {
            web.loadUrl(LIBRARY_URL);
        } else {
            web.reload();
        }
    }

    // ---------------------------------------------------------------- WebView

    private void setupWebView() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setGeolocationEnabled(false);
        s.setTextZoom(100);

        web.setBackgroundColor(0xFFF3EDE4);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.addJavascriptInterface(new Bridge(), "MalomaApp");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost() == null ? "" : uri.getHost();
                // كل حاجة على موقع المكتبة تتفتح جوه التطبيق، وأي لينك بره (يوتيوب مثلا) يفتح في المتصفح
                if (host.endsWith("meshoabed.github.io")) {
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (Exception e) {
                    Log.w(TAG, "no app for " + uri);
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                pageFailed = false;
                pageBar.setVisibility(View.VISIBLE);
                pageBar.setProgress(0);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageBar.setVisibility(View.GONE);
                if (!pageFailed) {
                    hideError();
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    pageFailed = true;
                    showError();
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress >= 100) {
                    pageBar.setVisibility(View.GONE);
                } else {
                    pageBar.setVisibility(View.VISIBLE);
                    pageBar.setProgress(newProgress);
                }
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (fullscreenView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                fullscreenView = view;
                fullscreenCallback = callback;
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                root.addView(view, lp);
                web.setVisibility(View.GONE);
                setSystemUiFullscreen(true);
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }

            @Override
            public void onHideCustomView() {
                exitFullscreen();
            }
        });

        // لو الصفحة استخدمت لينك تحميل عادي من غير الجسر
        web.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            if (url == null) return;
            String name = Uri.parse(url).getLastPathSegment();
            if (name == null || name.isEmpty()) name = "maloma-video.mp4";
            startDownload(url, name, null);
        });
    }

    private void setSystemUiFullscreen(boolean on) {
        View decor = getWindow().getDecorView();
        if (on) {
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        } else {
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    private void exitFullscreen() {
        if (fullscreenView == null) return;
        try {
            root.removeView(fullscreenView);
        } catch (Exception ignored) {
        }
        fullscreenView = null;
        web.setVisibility(View.VISIBLE);
        setSystemUiFullscreen(false);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (fullscreenCallback != null) {
            fullscreenCallback.onCustomViewHidden();
            fullscreenCallback = null;
        }
    }

    // ---------------------------------------------------------------- errors

    private boolean hasNetwork() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return true;
        try {
            NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        } catch (Exception e) {
            return true;
        }
    }

    private void showError() {
        if (fullscreenView != null) exitFullscreen();
        errorText.setText(hasNetwork() ? "الصفحة مفتحتش. جرب تاني." : getString(R.string.offline_body));
        errorView.setVisibility(View.VISIBLE);
        pageBar.setVisibility(View.GONE);
    }

    private void hideError() {
        errorView.setVisibility(View.GONE);
    }

    // ---------------------------------------------------------------- bridge

    public class Bridge {
        @JavascriptInterface
        public void download(String url, String filename, String title) {
            final String u = url;
            final String f = filename;
            final String t = title;
            runOnUiThread(() -> startDownload(u, f, t));
        }

        @JavascriptInterface
        public void share(String url, String filename, String title, String caption) {
            final String u = url;
            final String f = filename;
            final String t = title;
            final String c = caption;
            runOnUiThread(() -> startShare(u, f, t, c));
        }

        @JavascriptInterface
        public String appVersion() {
            return BuildConfig.VERSION_NAME;
        }
    }

    // ---------------------------------------------------------------- download

    private boolean canWritePublicDownloads() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return true;
        return checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void startDownload(String url, String filename, String title) {
        if (url == null || !url.startsWith("https://")) {
            toast(getString(R.string.download_failed));
            return;
        }
        if (!canWritePublicDownloads()) {
            pendingUrl = url;
            pendingName = filename;
            pendingTitle = title;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_WRITE_STORAGE);
            return;
        }

        String name = safeFileName(filename);
        String label = (title == null || title.trim().isEmpty()) ? name : title.trim();

        DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
        req.setTitle(label);
        req.setDescription(getString(R.string.app_name));
        req.setMimeType("video/mp4");
        req.setAllowedOverMetered(true);
        req.setAllowedOverRoaming(false);
        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        req.allowScanningByMediaScanner();
        try {
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
        } catch (Exception e) {
            toast(getString(R.string.download_failed));
            return;
        }

        DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null) {
            toast(getString(R.string.download_failed));
            return;
        }
        try {
            downloadId = dm.enqueue(req);
        } catch (Exception e) {
            Log.e(TAG, "enqueue failed", e);
            toast(getString(R.string.download_failed));
            return;
        }
        downloadFileName = name;
        lastUrl = url;
        lastTitle = title;
        showDownloadBar(getString(R.string.download_started) + " " + name);
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 400);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_WRITE_STORAGE) return;
        boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        String u = pendingUrl;
        String f = pendingName;
        String t = pendingTitle;
        pendingUrl = null;
        pendingName = null;
        pendingTitle = null;
        if (granted && u != null) {
            startDownload(u, f, t);
        } else {
            toast(getString(R.string.download_failed));
        }
    }

    private void showDownloadBar(String text) {
        dlText.setText(text);
        dlProgress.setIndeterminate(true);
        dlProgress.setProgress(0);
        dlBar.setVisibility(View.VISIBLE);
    }

    private void hideDownloadBar() {
        dlBar.setVisibility(View.GONE);
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (downloadId < 0) return;
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return;
            Cursor c = null;
            try {
                c = dm.query(new DownloadManager.Query().setFilterById(downloadId));
                if (c != null && c.moveToFirst()) {
                    int status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    long done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                    long total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        downloadId = -1L;
                        hideDownloadBar();
                        toast(getString(R.string.saved_to, downloadFileName));
                        return;
                    }
                    if (status == DownloadManager.STATUS_FAILED) {
                        int reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                        downloadId = -1L;
                        hideDownloadBar();
                        // الملف موجود بالفعل في التنزيلات؟ ننزله باسم جديد
                        if (reason == 1007 && collisionRetries < 5 && lastUrl != null) {
                            collisionRetries++;
                            String base = downloadFileName.replaceAll("(?i)\\.mp4$", "");
                            startDownload(lastUrl, base + " (" + (collisionRetries + 1) + ").mp4", lastTitle);
                            return;
                        }
                        toast(getString(R.string.download_failed));
                        return;
                    }
                    if (total > 0) {
                        int pct = (int) Math.min(100, done * 100 / total);
                        dlProgress.setIndeterminate(false);
                        dlProgress.setProgress(pct);
                        dlText.setText(getString(R.string.downloading_pct, pct) + " · " + downloadFileName);
                    } else {
                        dlProgress.setIndeterminate(true);
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "progress query failed", e);
            } finally {
                if (c != null) c.close();
            }
            handler.postDelayed(this, 500);
        }
    };

    // ---------------------------------------------------------------- share

    /** بينزّل الفيديو في فولدر التطبيق الخاص (لو مش موجود) وبعدين بيفتح شيت المشاركة. */
    private void startShare(String url, String filename, String title, String caption) {
        if (url == null || !url.startsWith("https://")) {
            toast(getString(R.string.share_failed));
            return;
        }
        String name = safeFileName(filename);
        File base = getExternalFilesDir(null);
        if (base == null) base = getCacheDir();
        File dir = new File(base, "share");
        if (!dir.exists() && !dir.mkdirs()) {
            toast(getString(R.string.share_failed));
            return;
        }
        File target = new File(dir, name);
        shareTitle = (title == null || title.trim().isEmpty()) ? name : title.trim();
        shareCaption = caption == null ? "" : caption.trim();
        shareTarget = target;

        if (target.exists() && target.length() > 0) {
            doShare(target, shareTitle, shareCaption);
            return;
        }

        DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null) {
            toast(getString(R.string.share_failed));
            return;
        }
        DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
        req.setMimeType("video/mp4");
        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_HIDDEN);
        req.setDestinationUri(Uri.fromFile(target));
        try {
            shareDownloadId = dm.enqueue(req);
        } catch (Exception e) {
            Log.e(TAG, "share download failed", e);
            toast(getString(R.string.share_failed));
            return;
        }
        showDownloadBar(getString(R.string.preparing_share));
        handler.removeCallbacks(shareTick);
        handler.postDelayed(shareTick, 400);
    }

    private final Runnable shareTick = new Runnable() {
        @Override
        public void run() {
            if (shareDownloadId < 0) return;
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return;
            Cursor c = null;
            try {
                c = dm.query(new DownloadManager.Query().setFilterById(shareDownloadId));
                if (c != null && c.moveToFirst()) {
                    int status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        shareDownloadId = -1L;
                        hideDownloadBar();
                        doShare(shareTarget, shareTitle, shareCaption);
                        return;
                    }
                    if (status == DownloadManager.STATUS_FAILED) {
                        shareDownloadId = -1L;
                        hideDownloadBar();
                        toast(getString(R.string.share_failed));
                        return;
                    }
                    long done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                    long total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                    if (total > 0) {
                        dlProgress.setIndeterminate(false);
                        dlProgress.setProgress((int) Math.min(100, done * 100 / total));
                        dlText.setText(getString(R.string.preparing_share));
                    } else {
                        dlProgress.setIndeterminate(true);
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "share progress query failed", e);
            } finally {
                if (c != null) c.close();
            }
            handler.postDelayed(this, 500);
        }
    };

    /** شيت المشاركة بملف الفيديو نفسه عن طريق content:// — مش file://. */
    private void doShare(File file, String title, String caption) {
        if (file == null || !file.exists() || file.length() == 0) {
            toast(getString(R.string.share_failed));
            return;
        }
        Uri uri = Uri.parse("content://" + getPackageName() + ".fileprovider/share/"
                + Uri.encode(file.getName()));
        String text = caption.isEmpty() ? title : title + "\n\n" + caption;

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("video/mp4");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(Intent.EXTRA_TEXT, text);
        send.putExtra(Intent.EXTRA_TITLE, title);
        send.putExtra(Intent.EXTRA_SUBJECT, title);
        send.setClipData(ClipData.newRawUri(title, uri));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        Intent chooser = Intent.createChooser(send, getString(R.string.share_chooser));
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(chooser);
        } catch (Exception e) {
            Log.e(TAG, "no share target", e);
            toast(getString(R.string.no_share_app));
        }
    }

    private final BroadcastReceiver downloadReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
            if (id >= 0 && id == downloadId) {
                handler.removeCallbacks(tick);
                handler.post(tick);
            }
        }
    };

    private void registerDownloadReceiver() {
        IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(downloadReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(downloadReceiver, filter);
        }
    }

    /** اسم الملف بيتشال منه أي حرف مش مسموح في أسماء الملفات. */
    private String safeFileName(String raw) {
        String name = (raw == null) ? "" : raw.trim();
        name = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "");
        name = name.replaceAll("\\s+", " ").trim();
        if (name.isEmpty()) name = "maloma-video";
        if (name.length() > 80) {
            name = name.substring(0, 80).trim();
        }
        if (!name.toLowerCase().endsWith(".mp4")) {
            name = name + ".mp4";
        }
        return name;
    }

    // ---------------------------------------------------------------- lifecycle

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onBackPressed() {
        if (fullscreenView != null) {
            exitFullscreen();
            return;
        }
        if (web.canGoBack()) {
            web.goBack();
            return;
        }
        if (exitArmed) {
            super.onBackPressed();
            return;
        }
        exitArmed = true;
        toast(getString(R.string.press_back_again));
        handler.postDelayed(() -> exitArmed = false, 2000);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        web.resumeTimers();
        if (downloadId >= 0) {
            handler.removeCallbacks(tick);
            handler.postDelayed(tick, 400);
        }
        if (shareDownloadId >= 0) {
            handler.removeCallbacks(shareTick);
            handler.postDelayed(shareTick, 400);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
        web.pauseTimers();
        handler.removeCallbacks(tick);
        handler.removeCallbacks(shareTick);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        try {
            unregisterReceiver(downloadReceiver);
        } catch (Exception ignored) {
        }
        if (fullscreenView != null) exitFullscreen();
        if (web != null) {
            web.removeJavascriptInterface("MalomaApp");
            web.loadUrl("about:blank");
            web.destroy();
        }
        super.onDestroy();
    }
}
