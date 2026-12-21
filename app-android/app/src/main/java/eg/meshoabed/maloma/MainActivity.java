package eg.meshoabed.maloma;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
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

import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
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

    private volatile boolean downloadRunning = false;
    private volatile Thread downloadThread;

    private String shareUrl = "";
    private String shareTitle = "";
    private String shareCaption = "";
    private File shareTarget;
    private File sharePartFile;
    private boolean shareInFlight = false;
    private String pendingUrl;
    private String pendingName;
    private String pendingTitle;

    private boolean pageFailed = false;
    private boolean exitArmed = false;

    private WebView javaWeb;
    private WebView consoleWeb;
    private WebView godotWeb;
    private WebView shortsWeb;
    private WebView tricksWeb;
    private WebView godotTricksWeb;
    private Tabs tabs;
    private int activeTab = 0;
    private volatile String javaState = "list";
    private volatile String consoleState = "list";
    private volatile String godotState = "list";
    private volatile String shortsState = "list";
    private volatile String tricksState = "list";
    private volatile String godotTricksState = "list";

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
        tabs.tricksTab.setOnClickListener(v -> selectTab(Tabs.TRICKS));
        tabs.godotTricksTab.setOnClickListener(v -> selectTab(Tabs.GODOT_TRICKS));
        setupJavaWeb();
        setupConsoleWeb();
        setupGodotWeb();
        setupShortsWeb();
        setupTricksWeb();
        setupGodotTricksWeb();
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

    private void setupTricksWeb() {
        tricksWeb = findViewById(R.id.web_tricks);
        WebSettings s = tricksWeb.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setAllowFileAccess(true);       // tricks.html جوه assets
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        tricksWeb.setBackgroundColor(0xFFF3EDE4);
        tricksWeb.setOverScrollMode(View.OVER_SCROLL_NEVER);
        tricksWeb.addJavascriptInterface(new Bridge(), "MalomaApp");
        tricksWeb.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectVideos(tricksWeb, VideoList.cachedJson(VideoList.TRICKS_URL));
                loadVideos(tricksWeb, VideoList.TRICKS_URL);
            }
        });
        tricksWeb.loadUrl("file:///android_asset/tricks.html");
    }

    private void setupGodotTricksWeb() {
        godotTricksWeb = findViewById(R.id.web_godot_tricks);
        WebSettings s = godotTricksWeb.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setAllowFileAccess(true);       // godot-tricks.html جوه assets
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        godotTricksWeb.setBackgroundColor(0xFFF3EDE4);
        godotTricksWeb.setOverScrollMode(View.OVER_SCROLL_NEVER);
        godotTricksWeb.addJavascriptInterface(new Bridge(), "MalomaApp");
        godotTricksWeb.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectVideos(godotTricksWeb, VideoList.cachedJson(VideoList.GODOT_TRICKS_URL));
                loadVideos(godotTricksWeb, VideoList.GODOT_TRICKS_URL);
            }
        });
        godotTricksWeb.loadUrl("file:///android_asset/godot-tricks.html");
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
        tricksWeb.setVisibility(which == Tabs.TRICKS ? View.VISIBLE : View.GONE);
        godotTricksWeb.setVisibility(which == Tabs.GODOT_TRICKS ? View.VISIBLE : View.GONE);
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
        if (which == Tabs.TRICKS) {
            tricksWeb.onResume();
            loadVideos(tricksWeb, VideoList.TRICKS_URL);   // أي تركة جديدة تنزل تبان أول ما يفتح القسم
        } else {
            tricksWeb.onPause();
        }
        if (which == Tabs.GODOT_TRICKS) {
            godotTricksWeb.onResume();
            loadVideos(godotTricksWeb, VideoList.GODOT_TRICKS_URL);   // تركات جودوت بتتقرا من الموقع
        } else {
            godotTricksWeb.onPause();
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
        public void tricksOpen(String state) {
            tricksState = (state == null) ? "list" : state;
        }

        @JavascriptInterface
        public void godotTricksOpen(String state) {
            godotTricksState = (state == null) ? "list" : state;
        }

        /** سحب لتحت في تاب تركات Godot: التطبيق بيقرا الليستة من الموقع تاني. */
        @JavascriptInterface
        public void godotTricksRefresh() {
            runOnUiThread(() -> loadVideos(godotTricksWeb, VideoList.GODOT_TRICKS_URL));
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

    /**
     * زرار «تحميل»: الفيديو بيتحفظ على طول في مجلد التنزيلات عن طريق MediaStore.
     * مفيش شيت مشاركة في السكة دي خالص، وأي فشل بيطلع بسببه الحقيقي على الشاشة.
     */
    private void startDownload(String url, String filename, String title) {
        String abs = ShareKit.absoluteUrl(url);
        if (abs == null) {
            Log.w(TAG, "download rejected url: " + url);
            downloadFailed(new IllegalArgumentException("url rejected"));
            return;
        }
        if (!canWritePublicDownloads()) {
            pendingUrl = abs;
            pendingName = filename;
            pendingTitle = title;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_WRITE_STORAGE);
            return;
        }
        Thread running = downloadThread;
        if (downloadRunning && running != null && running.isAlive()) {
            toast(getString(R.string.download_busy));
            return;
        }
        downloadRunning = false;
        startSaveUrl(abs, ShareKit.safeFileName(filename));
    }

    /** بينزّل اللينك ويكتبه في التنزيلات على thread تاني، والتقدم بيتعرض وهو شغال. */
    private void startSaveUrl(final String url, final String name) {
        downloadRunning = true;
        showDownloadBar(getString(R.string.download_started) + " " + name);
        Thread worker = new Thread(() -> {
            DownloadsTarget dest = new DownloadsTarget(this, name);
            try {
                HttpURLConnection conn = openConnection(url);
                long total = conn.getContentLengthLong();
                InputStream in = conn.getInputStream();
                OutputStream out = dest.open();
                final String shown = dest.name();
                long bytes = Saver.copyVideo(in, out, total,
                        (done, all) -> publishDownloadProgress(done, all, shown));
                closeQuietly(out);
                closeQuietly(in);
                dest.finish();
                runOnUiThread(() -> downloadDone(dest.name(), bytes));
            } catch (Throwable e) {
                dest.abort();
                Log.w(TAG, "download failed for " + url, e);
                runOnUiThread(() -> downloadFailed(e));
            }
        }, "download");
        downloadThread = worker;
        worker.start();
    }

    static HttpURLConnection openConnection(String url) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("User-Agent", "maloma-videos-android");
        int code = conn.getResponseCode();
        if (code != HttpURLConnection.HTTP_OK) {
            conn.disconnect();
            throw new Saver.HttpStatusException(code);
        }
        String type = conn.getContentType();
        if (type != null && type.toLowerCase().contains("text/html")) {
            conn.disconnect();
            throw new Saver.SourceException(R.string.reason_not_video, "html instead of a video: " + type);
        }
        return conn;
    }

    private static void closeQuietly(Closeable closeable) {
        if (closeable == null) return;
        try {
            closeable.close();
        } catch (IOException ignored) {
        }
    }

    /** اتكتب في التنزيلات: اسم الملف وحجمه على الشاشة، والسطر بيفضل شوية يتصوّر. */
    private void downloadDone(String name, long bytes) {
        downloadRunning = false;
        dlProgress.setIndeterminate(false);
        dlProgress.setProgress(100);
        String line = getString(R.string.saved_to, name) + " · " + Saver.humanSize(bytes);
        dlText.setText(line);
        dlBar.setVisibility(View.VISIBLE);
        toast(line);
        handler.postDelayed(this::hideDownloadBar, 9000);
    }

    /** فشل: السطر بيقول السبب الحقيقي ونوع الخطأ، وبيفضل على الشاشة 15 ثانية. */
    private void downloadFailed(Throwable e) {
        downloadRunning = false;
        String line = Saver.failLine(this, getString(R.string.action_download), e)
                + " · v" + BuildConfig.VERSION_NAME;
        Log.w(TAG, "download failed line: " + line);
        dlProgress.setIndeterminate(false);
        dlProgress.setProgress(0);
        dlText.setText(line);
        dlBar.setVisibility(View.VISIBLE);
        toast(line);
        handler.postDelayed(this::hideDownloadBar, 15000);
    }

    private void publishDownloadProgress(long done, long total, String name) {
        final int pct = (total > 0) ? (int) Math.min(100, done * 100 / total) : -1;
        handler.post(() -> {
            if (pct >= 0) {
                dlProgress.setIndeterminate(false);
                dlProgress.setProgress(pct);
                dlText.setText(getString(R.string.downloading_pct, pct) + " · " + name);
            } else {
                dlProgress.setIndeterminate(true);
                dlText.setText(getString(R.string.downloading) + " · " + name);
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_WRITE_STORAGE) return;
        boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        String u = pendingUrl;
        String f = pendingName;
        pendingUrl = null;
        pendingName = null;
        pendingTitle = null;
        if (granted && u != null) {
            startDownload(u, f, null);
        } else {
            downloadFailed(new SecurityException("WRITE_EXTERNAL_STORAGE denied"));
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

    // ---------------------------------------------------------------- share

    /**
     * المشاركة: بينزّل الفيديو في فولدر التطبيق الخاص (لو مش موجود) وبعدين بيفتح شيت المشاركة.
     * التنزيل بيتم في ملف ".part" وبعدين يتغيّر اسمه، فالملف الناقص عمره ما بيتشارك.
     * ولو مفيش تطبيق على الموبايل يستقبل الفيديو، بنحفظه في التنزيلات ونقول إنه اتحفظ.
     */
    private void startShare(String url, String filename, String title, String caption) {
        try {
            startShareInner(url, filename, title, caption);
        } catch (Throwable t) {
            Log.e(TAG, "share crashed for " + url, t);
            shareInFlight = false;
            hideDownloadBar();
            shareFailed(t);
        }
    }

    /** كل فشل في المشاركة بيطلع بسببه الحقيقي وبرقم نسخة التطبيق. */
    private void shareFailed(Throwable e) {
        String line = Saver.failLine(this, getString(R.string.action_share), e)
                + " · v" + BuildConfig.VERSION_NAME;
        Log.w(TAG, "share failed line: " + line + " | " + shareUrl);
        dlProgress.setIndeterminate(false);
        dlProgress.setProgress(0);
        dlText.setText(line);
        dlBar.setVisibility(View.VISIBLE);
        toast(line);
        handler.postDelayed(this::hideDownloadBar, 15000);
    }

    private void startShareInner(String url, String filename, String title, String caption) {
        String abs = ShareKit.absoluteUrl(url);
        if (abs == null) {
            Log.w(TAG, "share rejected url: " + url);
            shareFailed(new IllegalArgumentException("url rejected"));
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
            shareFailed(new Saver.StoreException("share dir not writable"));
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
        if (sharePartFile.exists() && !sharePartFile.delete()) {
            Log.w(TAG, "cannot clear " + sharePartFile);
        }

        shareInFlight = true;
        showDownloadBar(getString(R.string.preparing_share));
        final File part = sharePartFile;
        new Thread(() -> {
            try {
                HttpURLConnection conn = openConnection(abs);
                long total = conn.getContentLengthLong();
                InputStream in = conn.getInputStream();
                OutputStream out = new FileOutputStream(part);
                Saver.copyVideo(in, out, total, this::publishShareProgress);
                closeQuietly(out);
                closeQuietly(in);
                if (part.length() == 0) {
                    throw new IOException("downloaded file is empty");
                }
                runOnUiThread(this::finishShareDownload);
            } catch (Throwable e) {
                if (part.exists() && !part.delete()) {
                    Log.w(TAG, "cannot delete " + part);
                }
                Log.w(TAG, "share download failed for " + abs, e);
                runOnUiThread(() -> {
                    shareInFlight = false;
                    hideDownloadBar();
                    shareFailed(e);
                });
            }
        }, "share-prep").start();
    }

    private void publishShareProgress(long done, long total) {
        final int pct = (total > 0) ? (int) Math.min(100, done * 100 / total) : -1;
        handler.post(() -> {
            if (pct >= 0) {
                dlProgress.setIndeterminate(false);
                dlProgress.setProgress(pct);
            } else {
                dlProgress.setIndeterminate(true);
            }
            dlText.setText(getString(R.string.preparing_share));
        });
    }

    /** التنزيل خلص: نغيّر اسم .part للاسم النهائي و بعدها نشارك. */
    private void finishShareDownload() {
        File part = sharePartFile;
        File target = shareTarget;
        shareInFlight = false;
        hideDownloadBar();
        if (part == null || target == null || !part.exists() || part.length() == 0) {
            Log.w(TAG, "share part missing after download for " + shareUrl);
            shareFailed(new Saver.StoreException("share file missing"));
            return;
        }
        if (target.exists() && !target.delete()) {
            Log.w(TAG, "share cannot replace " + target);
            shareFailed(new Saver.StoreException("cannot replace " + target.getName()));
            return;
        }
        if (!part.renameTo(target)) {
            Log.w(TAG, "share rename failed " + part + " -> " + target);
            shareFailed(new Saver.StoreException("rename failed"));
            return;
        }
        doShare(target, shareTitle, shareCaption);
    }

    /** شيت المشاركة بملف الفيديو نفسه عن طريق content:// — مش file://. */
    private void doShare(File file, String title, String caption) {
        try {
            doShareInner(file, title, caption);
        } catch (Throwable t) {
            Log.e(TAG, "share intent crashed", t);
            shareFailed(t);
        }
    }

    private void doShareInner(File file, String title, String caption) {
        if (file == null || !file.exists() || file.length() == 0) {
            Log.w(TAG, "share file missing: " + file);
            shareFailed(new Saver.StoreException("share file missing"));
            return;
        }
        Intent send = ShareKit.buildShareIntent(this, file, title, caption);
        // الشيت بيتفتح حتى لو مفيش تطبيق بياخد الفيديو، فبنسأل قبلها ونحفظ بدله
        boolean someoneTakesVideos;
        try {
            someoneTakesVideos = !getPackageManager()
                    .queryIntentActivities(send, PackageManager.MATCH_DEFAULT_ONLY).isEmpty();
        } catch (Exception e) {
            Log.w(TAG, "cannot list share targets", e);
            someoneTakesVideos = false;
        }
        if (!someoneTakesVideos) {
            savedInsteadOfSharing(file);
            return;
        }
        Intent chooser = Intent.createChooser(send, getString(R.string.share_chooser));
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(chooser);
        } catch (Exception e) {
            Log.w(TAG, "share sheet missing", e);
            savedInsteadOfSharing(file);
        }
    }

    /** مفيش شيت مشاركة على الموبايل: نحفظ نسخة في التنزيلات ونقول له إنها اتحفظت. */
    private void savedInsteadOfSharing(File file) {
        final String name = ShareKit.safeFileName(file.getName());
        showDownloadBar(getString(R.string.preparing_share));
        new Thread(() -> {
            try {
                long bytes = copyLocalIntoDownloads(file, name);
                runOnUiThread(() -> {
                    hideDownloadBar();
                    String line = getString(R.string.saved_instead_of_share, name)
                            + " · " + Saver.humanSize(bytes);
                    dlText.setText(line);
                    dlBar.setVisibility(View.VISIBLE);
                    toast(line);
                    handler.postDelayed(this::hideDownloadBar, 12000);
                });
            } catch (Throwable e) {
                Log.w(TAG, "cannot save instead of sharing " + file, e);
                runOnUiThread(() -> {
                    hideDownloadBar();
                    shareFailed(e);
                });
            }
        }, "share-save").start();
    }

    /** بينقل ملف موجود على الموبايل لمجلد التنزيلات، وبيرجّع عدد البايتس. */
    private long copyLocalIntoDownloads(File source, String name) throws IOException {
        DownloadsTarget dest = new DownloadsTarget(this, name);
        try {
            InputStream in = new FileInputStream(source);
            OutputStream out = dest.open();
            long bytes = Saver.copy(in, out, source.length(), null);
            closeQuietly(out);
            closeQuietly(in);
            dest.finish();
            return bytes;
        } catch (IOException e) {
            dest.abort();
            throw e;
        } catch (RuntimeException e) {
            dest.abort();
            throw e;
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
        if (activeTab == Tabs.TRICKS) {
            if (!"list".equals(tricksState)) {
                tricksWeb.evaluateJavascript("window.pageBack && window.pageBack();", null);
                return;
            }
            selectTab(Tabs.VIDEOS);
            return;
        }
        if (activeTab == Tabs.GODOT_TRICKS) {
            if (!"list".equals(godotTricksState)) {
                godotTricksWeb.evaluateJavascript("window.pageBack && window.pageBack();", null);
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
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
        web.pauseTimers();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (fullscreenView != null) exitFullscreen();
        if (web != null) {
            web.removeJavascriptInterface("MalomaApp");
            web.loadUrl("about:blank");
            web.destroy();
        }
        super.onDestroy();
    }
}
