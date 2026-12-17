package eg.meshoabed.maloma;

import android.Manifest;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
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
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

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

    private static final long SHARE_TIMEOUT_MS = 90000L;

    private long shareDownloadId = -1L;
    private String shareUrl = "";
    private String shareTitle = "";
    private String shareCaption = "";
    private File shareTarget;
    private File sharePartFile;
    private long shareStartedAt = 0L;
    private boolean shareInFlight = false;
    private boolean fallbackRunning = false;
    private String pendingUrl;
    private String pendingName;
    private String pendingTitle;

    private boolean pageFailed = false;
    private boolean exitArmed = false;

    private WebView javaWeb;
    private WebView consoleWeb;
    private WebView godotWeb;
    private WebView shortsWeb;
    private Tabs tabs;
    private int activeTab = 0;
    private volatile String javaState = "list";
    private volatile String consoleState = "list";
    private volatile String godotState = "list";
    private volatile String shortsState = "list";

    private View updateBar;
    private TextView updateText;
    private Button updateAction;
    private volatile Updater.Info pendingUpdate;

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

        // رقم النسخة في الهيدر: أي سكرين شوت بيورّي أي بناء شغال على الموبايل
        ((TextView) findViewById(R.id.subtitle))
                .setText(getString(R.string.subtitle) + " · v" + BuildConfig.VERSION_NAME);

        applyWindowInsets(findViewById(R.id.content));
        setupWebView();
        setupTabs();
        registerDownloadReceiver();
        setupUpdater();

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

    // ---------------------------------------------------------------- updates

    private void setupUpdater() {
        updateBar = findViewById(R.id.update_bar);
        updateText = findViewById(R.id.update_text);
        updateAction = findViewById(R.id.update_action);
        updateAction.setOnClickListener(v -> {
            Updater.openInstallSettings(this);
            toast(getString(R.string.update_needs_permission));
        });
        // أي ملف ناقص من محاولة قديمة بيتشال قبل ما نبدأ
        new Thread(() -> Updater.clean(getApplicationContext()), "update-clean").start();
        checkForUpdate();
    }

    /**
     * بيبص على ملف النسخة على الموقع في الخلفية.
     * لو النت وقع أو الملف مش موجود، التطبيق بيكمل عادي ومفيش أي رسالة.
     */
    private void checkForUpdate() {
        final int current = BuildConfig.VERSION_CODE;
        new Thread(() -> {
            final Updater.Info info = Updater.latest();
            if (info == null || !Updater.isNewer(current, info.code)) {
                return;
            }
            pendingUpdate = info;
            runOnUiThread(() -> showUpdateBar(getString(R.string.update_installing, info.name)));

            File apk;
            try {
                apk = Updater.download(getApplicationContext(), info.apk);
            } catch (Exception e) {
                Log.w(TAG, "update download failed", e);
                runOnUiThread(() -> hideUpdateBar());
                return;
            }
            runOnUiThread(() -> {
                if (Updater.canInstall(MainActivity.this)) {
                    hideUpdateBar();
                    if (!Updater.install(MainActivity.this, apk)) {
                        showUpdateBar(getString(R.string.update_ready, info.name));
                    }
                } else {
                    showUpdateBar(getString(R.string.update_needs_permission));
                }
            });
        }, "update-check").start();
    }

    private void showUpdateBar(String message) {
        if (updateBar == null) {
            return;
        }
        updateText.setText(message);
        boolean needsPermission = !Updater.canInstall(this);
        updateAction.setVisibility(needsPermission ? View.VISIBLE : View.GONE);
        updateBar.setVisibility(View.VISIBLE);
    }

    private void hideUpdateBar() {
        if (updateBar != null) {
            updateBar.setVisibility(View.GONE);
        }
    }

    // ---------------------------------------------------------------- tabs

    private void setupTabs() {
        tabs = new Tabs(findViewById(R.id.content));
        tabs.videosTab.setOnClickListener(v -> selectTab(Tabs.VIDEOS));
        tabs.javaTab.setOnClickListener(v -> selectTab(Tabs.JAVA));
        tabs.consoleTab.setOnClickListener(v -> selectTab(Tabs.CONSOLE));
        tabs.godotTab.setOnClickListener(v -> selectTab(Tabs.GODOT));
        tabs.shortsTab.setOnClickListener(v -> selectTab(Tabs.SHORTS));
        setupJavaWeb();
        setupConsoleWeb();
        setupGodotWeb();
        setupShortsWeb();
        selectTab(Tabs.VIDEOS);   // التطبيق بيفتح على مكتبة الفيديوهات
    }

    private void setupJavaWeb() {
        javaWeb = findViewById(R.id.web_java);
        WebSettings s = javaWeb.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setAllowFileAccess(true);       // java.html جوه assets
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        javaWeb.setBackgroundColor(0xFFF3EDE4);
        javaWeb.setOverScrollMode(View.OVER_SCROLL_NEVER);
        javaWeb.addJavascriptInterface(new Bridge(), "MalomaApp");
        javaWeb.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectVideos(javaWeb, VideoList.cachedJson(VideoList.JAVA_URL));
                loadVideos(javaWeb, VideoList.JAVA_URL);
            }
        });
        javaWeb.loadUrl("file:///android_asset/java.html");
    }

    private void injectVideos(WebView target, String json) {
        target.evaluateJavascript(
                "window.renderVideos && window.renderVideos(" + json + ");", null);
    }

    /** ليستة القسم بتتقرا من الموقع في الخلفية، والصفحة بتتحدث لوحدها. */
    private void loadVideos(WebView target, String url) {
        new Thread(() -> {
            final String json = VideoList.refresh(url);
            runOnUiThread(() -> injectVideos(target, json));
        }, "video-list").start();
    }

    private void setupConsoleWeb() {
        consoleWeb = findViewById(R.id.web_console);
        WebSettings s = consoleWeb.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setAllowFileAccess(true);       // console.html جوه assets
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        consoleWeb.setBackgroundColor(0xFFF3EDE4);
        consoleWeb.setOverScrollMode(View.OVER_SCROLL_NEVER);
        consoleWeb.addJavascriptInterface(new Bridge(), "MalomaApp");
        consoleWeb.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectVideos(consoleWeb, VideoList.cachedJson(VideoList.CONSOLE_URL));
                loadVideos(consoleWeb, VideoList.CONSOLE_URL);
            }
        });
        consoleWeb.loadUrl("file:///android_asset/console.html");
    }

    private void setupGodotWeb() {
        godotWeb = findViewById(R.id.web_godot);
        WebSettings s = godotWeb.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setAllowFileAccess(true);       // godot.html جوه assets
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        godotWeb.setBackgroundColor(0xFFF3EDE4);
        godotWeb.setOverScrollMode(View.OVER_SCROLL_NEVER);
        godotWeb.addJavascriptInterface(new Bridge(), "MalomaApp");
        godotWeb.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectVideos(godotWeb, VideoList.cachedJson(VideoList.GODOT_URL));
                loadVideos(godotWeb, VideoList.GODOT_URL);
            }
        });
        godotWeb.loadUrl("file:///android_asset/godot.html");
    }

    private void setupShortsWeb() {
        shortsWeb = findViewById(R.id.web_shorts);
        WebSettings s = shortsWeb.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setAllowFileAccess(true);       // shorts.html جوه assets
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        shortsWeb.setBackgroundColor(0xFFF3EDE4);
        shortsWeb.setOverScrollMode(View.OVER_SCROLL_NEVER);
        shortsWeb.addJavascriptInterface(new Bridge(), "MalomaApp");
        shortsWeb.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectVideos(shortsWeb, VideoList.cachedJson(VideoList.SHORTS_URL));
                loadVideos(shortsWeb, VideoList.SHORTS_URL);
            }
        });
        shortsWeb.loadUrl("file:///android_asset/shorts.html");
    }

    private void selectTab(int which) {
        activeTab = which;
        tabs.paint(which);
        errorView.setVisibility(View.GONE);
        pageBar.setVisibility(View.GONE);
        web.setVisibility(which == Tabs.VIDEOS ? View.VISIBLE : View.GONE);
        javaWeb.setVisibility(which == Tabs.JAVA ? View.VISIBLE : View.GONE);
        consoleWeb.setVisibility(which == Tabs.CONSOLE ? View.VISIBLE : View.GONE);
        godotWeb.setVisibility(which == Tabs.GODOT ? View.VISIBLE : View.GONE);
        shortsWeb.setVisibility(which == Tabs.SHORTS ? View.VISIBLE : View.GONE);
        if (which == Tabs.VIDEOS) {
            web.onResume();
        } else {
            // نقفل مشغل الفيديو لو كان فاتح، عشان الصوت ما يفضلش شغال في الخلفية
            web.evaluateJavascript(
                    "(function(){var c=document.getElementById('close');if(c)c.click();})();", null);
            web.onPause();
        }
        if (which == Tabs.JAVA) {
            javaWeb.onResume();
            loadVideos(javaWeb, VideoList.JAVA_URL);   // أي درس جديد ينزل يبان أول ما يفتح القسم
        } else {
            javaWeb.onPause();
        }
        if (which == Tabs.CONSOLE) {
            consoleWeb.onResume();
            loadVideos(consoleWeb, VideoList.CONSOLE_URL);
        } else {
            consoleWeb.onPause();
        }
        if (which == Tabs.GODOT) {
            godotWeb.onResume();
            loadVideos(godotWeb, VideoList.GODOT_URL);   // أي درس جديد ينزل يبان أول ما يفتح القسم
        } else {
            godotWeb.onPause();
        }
        if (which == Tabs.SHORTS) {
            shortsWeb.onResume();
            loadVideos(shortsWeb, VideoList.SHORTS_URL);   // أي فيديو جديد ينزل يبان أول ما يفتح القسم
        } else {
            shortsWeb.onPause();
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
        public void javaOpen(String state) {
            javaState = (state == null) ? "list" : state;
        }

        @JavascriptInterface
        public void consoleOpen(String state) {
            consoleState = (state == null) ? "list" : state;
        }

        @JavascriptInterface
        public void godotOpen(String state) {
            godotState = (state == null) ? "list" : state;
        }

        @JavascriptInterface
        public void shortsOpen(String state) {
            shortsState = (state == null) ? "list" : state;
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
        String abs = ShareKit.absoluteUrl(url);
        if (abs == null) {
            Log.w(TAG, "download rejected url: " + url);
            toast(getString(R.string.download_failed));
            return;
        }
        url = abs;
        if (!canWritePublicDownloads()) {
            pendingUrl = url;
            pendingName = filename;
            pendingTitle = title;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_WRITE_STORAGE);
            return;
        }

        String name = ShareKit.safeFileName(filename);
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

    /**
     * بينزّل الفيديو في فولدر التطبيق الخاص (لو مش موجود) وبعدين بيفتح شيت المشاركة.
     * التنزيل بيتم في ملف ".part" وبعدين يتغيّر اسمه، فالملف الناقص عمره ما بيتشارك،
     * ولو DownloadManager رفض أو فشل بنكمّل بتحميل عادي على thread تاني.
     */
    private void startShare(String url, String filename, String title, String caption) {
        try {
            startShareInner(url, filename, title, caption);
        } catch (Throwable t) {
            // أي استثناء مش متوقع لازم يبان برقم سببه، مش برسالة عامة
            Log.e(TAG, "share crashed for " + url, t);
            shareInFlight = false;
            fallbackRunning = false;
            hideDownloadBar();
            shareFailed("crash");
        }
    }

    /** كل فشل في المشاركة بيطلع برقم السبب وبرقم نسخة التطبيق. */
    private void shareFailed(String reason) {
        Log.w(TAG, "share failed: " + reason + " | version " + BuildConfig.VERSION_NAME + " | " + shareUrl);
        toast(getString(R.string.share_failed_reason, reason) + " · " + BuildConfig.VERSION_NAME);
    }

    private void startShareInner(String url, String filename, String title, String caption) {
        String abs = ShareKit.absoluteUrl(url);
        if (abs == null) {
            Log.w(TAG, "share rejected url: " + url);
            shareFailed("url");
            return;
        }
        if (shareInFlight) {
            toast(getString(R.string.preparing_share));
            return;
        }
        String name = ShareKit.safeFileName(filename);
        File dir = ShareKit.shareDir(this);
        if (!dir.exists() && !dir.mkdirs()) {
            Log.w(TAG, "share dir not writable: " + dir);
            shareFailed("storage");
            return;
        }

        File target = new File(dir, name);
        shareUrl = abs;
        shareTarget = target;
        sharePartFile = ShareKit.partFileFor(target);
        shareTitle = (title == null || title.trim().isEmpty()) ? name : title.trim();
        shareCaption = caption == null ? "" : caption.trim();

        if (target.exists() && target.length() > 0) {
            doShare(target, shareTitle, shareCaption);
            return;
        }
        if (sharePartFile.exists()) {
            sharePartFile.delete();
        }

        DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null) {
            startFallbackDownload("no-manager");
            return;
        }
        DownloadManager.Request req = new DownloadManager.Request(Uri.parse(abs));
        req.setMimeType("video/mp4");
        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_HIDDEN);
        try {
            // نفس الملف اللي هنقراه بعدين — مصدر واحد للحقيقة
            req.setDestinationUri(Uri.fromFile(sharePartFile));
        } catch (Exception e) {
            Log.e(TAG, "share destination failed for " + abs, e);
            startFallbackDownload("destination");
            return;
        }
        try {
            shareDownloadId = dm.enqueue(req);
        } catch (Exception e) {
            Log.e(TAG, "share enqueue failed for " + abs, e);
            startFallbackDownload("enqueue");
            return;
        }
        shareInFlight = true;
        shareStartedAt = System.currentTimeMillis();
        showDownloadBar(getString(R.string.preparing_share));
        handler.removeCallbacks(shareTick);
        handler.postDelayed(shareTick, 400);
    }

    private final Runnable shareTick = new Runnable() {
        @Override
        public void run() {
            if (shareDownloadId < 0) return;
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                shareDownloadId = -1L;
                startFallbackDownload("no-manager");
                return;
            }
            if (System.currentTimeMillis() - shareStartedAt > SHARE_TIMEOUT_MS) {
                Log.w(TAG, "share download timed out for " + shareUrl);
                try {
                    dm.remove(shareDownloadId);
                } catch (Exception ignored) {
                }
                shareDownloadId = -1L;
                startFallbackDownload("timeout");
                return;
            }
            Cursor c = null;
            try {
                c = dm.query(new DownloadManager.Query().setFilterById(shareDownloadId));
                if (c == null || !c.moveToFirst()) {
                    Log.w(TAG, "share download row gone for " + shareUrl);
                    shareDownloadId = -1L;
                    startFallbackDownload("id-gone");
                    return;
                }
                int status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    shareDownloadId = -1L;
                    finishShareDownload();
                    return;
                }
                if (status == DownloadManager.STATUS_FAILED) {
                    int reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                    Log.w(TAG, "share download failed: reason=" + reason + " url=" + shareUrl);
                    shareDownloadId = -1L;
                    startFallbackDownload(String.valueOf(reason));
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
            } catch (Exception e) {
                Log.w(TAG, "share progress query failed", e);
            } finally {
                if (c != null) c.close();
            }
            handler.postDelayed(this, 500);
        }
    };

    /** التنزيل خلص: نغيّر اسم .part للاسم النهائي و بعدها نشارك. */
    private void finishShareDownload() {
        File part = sharePartFile;
        File target = shareTarget;
        if (part == null || target == null || !part.exists() || part.length() == 0) {
            Log.w(TAG, "share part missing after download for " + shareUrl);
            startFallbackDownload("empty");
            return;
        }
        if (target.exists() && !target.delete()) {
            Log.w(TAG, "share cannot replace " + target);
            shareInFlight = false;
            hideDownloadBar();
            shareFailed("rename");
            return;
        }
        if (!part.renameTo(target)) {
            Log.w(TAG, "share rename failed " + part + " -> " + target);
            shareInFlight = false;
            hideDownloadBar();
            shareFailed("rename");
            return;
        }
        shareInFlight = false;
        hideDownloadBar();
        doShare(target, shareTitle, shareCaption);
    }

    /** خطة بديلة: تحميل عادي بـ HttpURLConnection لو DownloadManager رفض أو فشل. */
    private void startFallbackDownload(final String why) {
        if (fallbackRunning) return;
        if (shareUrl == null || sharePartFile == null || shareTarget == null) {
            shareInFlight = false;
            hideDownloadBar();
            shareFailed(why);
            return;
        }
        fallbackRunning = true;
        shareInFlight = true;
        showDownloadBar(getString(R.string.preparing_share));
        Log.w(TAG, "share falling back to a plain download (" + why + ") for " + shareUrl);

        final String url = shareUrl;
        final File part = sharePartFile;
        final File target = shareTarget;
        new Thread(() -> {
            String error = null;
            try {
                if (part.exists() && !part.delete()) {
                    throw new IOException("cannot clear " + part);
                }
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(20000);
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent", "maloma-videos-android");
                int code = conn.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    error = String.valueOf(code);
                } else {
                    long total = conn.getContentLengthLong();
                    InputStream in = conn.getInputStream();
                    FileOutputStream out = new FileOutputStream(part);
                    byte[] buf = new byte[64 * 1024];
                    long done = 0;
                    long lastPublish = 0;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        long now = System.currentTimeMillis();
                        if (now - lastPublish > 250) {
                            lastPublish = now;
                            publishShareProgress(done, total);
                        }
                    }
                    out.close();
                    in.close();
                    if (part.length() == 0) {
                        error = "empty";
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "share fallback failed for " + url, e);
                error = "net";
            }
            final String result = error;
            runOnUiThread(() -> {
                fallbackRunning = false;
                shareInFlight = false;
                hideDownloadBar();
                if (result != null) {
                    if (part.exists()) part.delete();
                    Log.w(TAG, "share gave up: " + result + " for " + url);
                    shareFailed(result);
                    return;
                }
                if (target.exists() && !target.delete()) {
                    shareFailed("rename");
                    return;
                }
                if (!part.renameTo(target)) {
                    shareFailed("rename");
                    return;
                }
                doShare(target, shareTitle, shareCaption);
            });
        }, "share-fallback").start();
    }

    private void publishShareProgress(final long done, final long total) {
        runOnUiThread(() -> {
            if (total > 0) {
                dlProgress.setIndeterminate(false);
                dlProgress.setProgress((int) Math.min(100, done * 100 / total));
            } else {
                dlProgress.setIndeterminate(true);
            }
            dlText.setText(getString(R.string.preparing_share));
        });
    }

    /** شيت المشاركة بملف الفيديو نفسه عن طريق content:// — مش file://. */
    private void doShare(File file, String title, String caption) {
        try {
            doShareInner(file, title, caption);
        } catch (Throwable t) {
            Log.e(TAG, "share intent crashed", t);
            shareFailed("crash");
        }
    }

    private void doShareInner(File file, String title, String caption) {
        if (file == null || !file.exists() || file.length() == 0) {
            Log.w(TAG, "share file missing: " + file);
            shareFailed("file");
            return;
        }
        Intent send = ShareKit.buildShareIntent(this, file, title, caption);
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
        if (activeTab == Tabs.JAVA) {
            if (!"list".equals(javaState)) {
                javaWeb.evaluateJavascript("window.pageBack && window.pageBack();", null);
                return;
            }
            selectTab(Tabs.VIDEOS);
            return;
        }
        if (activeTab == Tabs.CONSOLE) {
            if (!"list".equals(consoleState)) {
                consoleWeb.evaluateJavascript("window.pageBack && window.pageBack();", null);
                return;
            }
            selectTab(Tabs.VIDEOS);
            return;
        }
        if (activeTab == Tabs.GODOT) {
            if (!"list".equals(godotState)) {
                godotWeb.evaluateJavascript("window.pageBack && window.pageBack();", null);
                return;
            }
            selectTab(Tabs.VIDEOS);
            return;
        }
        if (activeTab == Tabs.SHORTS) {
            if (!"list".equals(shortsState)) {
                shortsWeb.evaluateJavascript("window.pageBack && window.pageBack();", null);
                return;
            }
            selectTab(Tabs.VIDEOS);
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
