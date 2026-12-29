package io.github.zmkraus32.huntmap;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Shows the hunt map page full screen and gives it the phone features a page can't reach alone. */
public class MainActivity extends Activity {
    private static final String HOST = "zmkraus32.github.io";
    private static final String PAGE = "https://" + HOST + "/hunt-map/";
    private static final int ASK_LOCATION = 1, PICK_FILE = 2;

    private WebView web;
    private GeolocationPermissions.Callback locationReply;
    private String locationOrigin;
    private ValueCallback<Uri[]> fileReply;
    private final ConnectivityManager.NetworkCallback signal = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network n) { tellPage(true); }
        @Override public void onLost(Network n) { tellPage(false); }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(getColor(R.color.spruce));
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.spruce));
        root.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // Keep the map clear of the camera cutout, status bar, gesture bar and keyboard.
        root.setOnApplyWindowInsetsListener((v, in) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            }
            return v.onApplyWindowInsets(in);
        });
        setContentView(root);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setGeolocationEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.addJavascriptInterface(new Saver(), "HuntApp");
        web.setWebViewClient(new Client());
        web.setWebChromeClient(new Chrome());
        web.setDownloadListener((url, agent, disposition, mime, size) -> {
            if (url.startsWith("blob:https://" + HOST + "/"))
                web.evaluateJavascript("fetch('" + url.replace("'", "") + "').then(r=>r.text()).then(t=>HuntApp.savePins(t))", null);
            else openOutside(Uri.parse(url));
        });
        web.setNetworkAvailable(hasSignal());
        getSystemService(ConnectivityManager.class).registerDefaultNetworkCallback(signal);
        if (state == null || web.restoreState(state) == null) web.loadUrl(PAGE);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override protected void onPause() { super.onPause(); web.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); }
    @Override protected void onDestroy() { getSystemService(ConnectivityManager.class).unregisterNetworkCallback(signal); ((ViewGroup) web.getParent()).removeView(web); web.destroy(); super.onDestroy(); }

    private boolean hasSignal() {
        ConnectivityManager c = getSystemService(ConnectivityManager.class);
        NetworkCapabilities n = c.getNetworkCapabilities(c.getActiveNetwork());
        return n != null && n.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    /** The page switches to saved maps by itself when the phone loses signal. */
    private void tellPage(boolean on) {
        runOnUiThread(() -> { if (!isDestroyed()) { web.setNetworkAvailable(on); web.evaluateJavascript("window.huntSignal&&huntSignal(" + on + ")", null); } });
    }

    /** Back closes an open panel or search list first, then leaves the app. */
    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(()=>{const h=document.getElementById('hits');const o=document.body.classList.contains('open')||(h&&!h.hidden);"
                + "if(o)document.dispatchEvent(new KeyboardEvent('keydown',{key:'Escape',bubbles:true}));return o})()",
                r -> { if (!"true".equals(r)) moveTaskToBack(true); });
    }

    private void openOutside(Uri uri) {
        String scheme = uri.getScheme();
        if (!"https".equals(scheme) && !"http".equals(scheme)) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No app can open that link", Toast.LENGTH_SHORT).show();
        }
    }

    private class Client extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            if (isPage(r.getUrl())) return false;
            if (r.isForMainFrame()) openOutside(r.getUrl());
            return true;
        }

        /** Newest page when there is signal, else the last one that loaded, else the one shipped in the app. */
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            if (!r.isForMainFrame() || !isPage(r.getUrl())) return null;
            File saved = new File(getFilesDir(), "page.html");
            byte[] page = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(PAGE).openConnection();
                c.setConnectTimeout(4000);
                c.setReadTimeout(6000);
                try {
                    if (c.getResponseCode() == 200) {
                        byte[] got = read(c.getInputStream());
                        if (new String(got, StandardCharsets.UTF_8).trim().endsWith("</html>") || got.length > 200000) {
                            page = got;
                            File part = new File(getFilesDir(), "page.part");
                            try (OutputStream o = new FileOutputStream(part)) { o.write(got); }
                            part.renameTo(saved);
                        }
                    }
                } finally { c.disconnect(); }
            } catch (IOException ignored) { }
            try {
                // An app update can ship a newer page than the saved one.
                boolean useSaved = saved.exists() && saved.lastModified() > getPackageManager().getPackageInfo(getPackageName(), 0).lastUpdateTime;
                if (page == null) page = read(useSaved ? new FileInputStream(saved) : getAssets().open("index.html"));
            } catch (IOException | PackageManager.NameNotFoundException e) { return null; }
            return new WebResourceResponse("text/html", "utf-8", new ByteArrayInputStream(page));
        }

        @Override
        public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
            recreate();
            return true;
        }
    }

    private static boolean isPage(Uri u) {
        return "https".equals(u.getScheme()) && HOST.equals(u.getHost()) && u.getPath() != null
                && (u.getPath().equals("/hunt-map/") || u.getPath().equals("/hunt-map/index.html"));
    }

    private static byte[] read(InputStream in) throws IOException {
        try (InputStream i = in; ByteArrayOutputStream o = new ByteArrayOutputStream()) {
            byte[] b = new byte[16384];
            for (int n; (n = i.read(b)) > 0; ) o.write(b, 0, n);
            return o.toByteArray();
        }
    }

    private class Chrome extends WebChromeClient {
        @Override
        public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback reply) {
            if (!origin.startsWith("https://" + HOST)) { reply.invoke(origin, false, false); return; }
            if (canLocate()) { reply.invoke(origin, true, false); return; }
            locationReply = reply;
            locationOrigin = origin;
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, ASK_LOCATION);
        }

        @Override
        public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> reply, FileChooserParams p) {
            if (fileReply != null) fileReply.onReceiveValue(null);
            fileReply = reply;
            // GPX has no file type Android agrees on, so show every file.
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            try {
                startActivityForResult(i, PICK_FILE);
            } catch (ActivityNotFoundException e) { fileReply = null; return false; }
            return true;
        }
    }

    private boolean canLocate() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code, names, results);
        if (code == ASK_LOCATION && locationReply != null) {
            locationReply.invoke(locationOrigin, canLocate(), false);
            locationReply = null;
        }
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == PICK_FILE && fileReply != null) {
            fileReply.onReceiveValue(result == RESULT_OK && data != null && data.getData() != null ? new Uri[]{data.getData()} : null);
            fileReply = null;
        }
    }

    /** What the page may ask of the phone: write a pin backup to Downloads, and keep the screen on while a map saves. */
    private class Saver {
        @JavascriptInterface
        public void keepAwake(boolean on) {
            runOnUiThread(() -> {
                if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }

        @JavascriptInterface
        public void savePins(String gpx) {
            String said = "Couldn't save the pin backup";
            if (gpx != null && gpx.startsWith("<?xml") && gpx.length() < 5_000_000) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, "hunt-pins.gpx");
                v.put(MediaStore.Downloads.MIME_TYPE, "application/gpx+xml");
                Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (u != null) try (OutputStream o = getContentResolver().openOutputStream(u)) {
                    o.write(gpx.getBytes(StandardCharsets.UTF_8));
                    said = "Saved hunt-pins.gpx to Downloads";
                } catch (IOException | NullPointerException ignored) { }
            }
            String text = said;
            runOnUiThread(() -> Toast.makeText(MainActivity.this, text, Toast.LENGTH_LONG).show());
        }
    }
}
