package com.rajol.darsi;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import java.io.File;

public class MainActivity extends Activity {
    private static final int BAR_COLOR = Color.parseColor("#1b2a2a");
    private WebView web;
    private long downloadId = -1;
    private boolean waitingForPermission = false;
    private ValueCallback<Uri[]> fileCallback;
    private static final int PICK_FILE = 7;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        // A frame around the WebView. It gets padding equal to the status bar,
        // the notch and the navigation bar, so the app never draws under them.
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BAR_COLOR);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int left, top, right, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                left = i.left; top = i.top; right = i.right; bottom = i.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(left, top, right, bottom);
            return insets;
        });

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);                 // keeps XP, progress and downloaded app updates
        s.setMediaPlaybackRequiresUserGesture(false); // sound effects
        web.setWebViewClient(new WebViewClient());
        // Lets <input type="file"> open Android's file picker (course and Anki imports).
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                try {
                    startActivityForResult(Intent.createChooser(pick, "Choose a course or flashcards file"), PICK_FILE);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });
        web.setBackgroundColor(BAR_COLOR);
        web.addJavascriptInterface(new Bridge(), "DarsiNative");
        root.addView(web, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
        root.requestApplyInsets();

        // Bar colors: only after setContentView, when the window's views exist.
        try {
            getWindow().setStatusBarColor(BAR_COLOR);
            getWindow().setNavigationBarColor(BAR_COLOR);
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController c = getWindow().getInsetsController();
                if (c != null) c.setSystemBarsAppearance(0,
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
        } catch (Exception ignored) {}

        IntentFilter f = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(onDownloaded, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(onDownloaded, f);

        takeIncoming(getIntent());
        if (state != null) web.restoreState(state);
        else web.loadUrl("file:///android_asset/index.html");
    }

    /* ---------- "Share" / "Open with" a course or deck file into Darsi ---------- */
    private byte[] incoming = null;
    private String incomingName = "";

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        takeIncoming(i);
        js("window.darsiIncoming&&darsiIncoming()");
    }

    private void takeIncoming(Intent i) {
        if (i == null) return;
        Uri u = null;
        if (Intent.ACTION_SEND.equals(i.getAction())) u = i.getParcelableExtra(Intent.EXTRA_STREAM);
        else if (Intent.ACTION_VIEW.equals(i.getAction())) u = i.getData();
        if (u == null) return;
        try (java.io.InputStream in = getContentResolver().openInputStream(u)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[65536]; int n; long total = 0;
            while ((n = in.read(buf)) > 0) { out.write(buf, 0, n); total += n; if (total > 60L * 1024 * 1024) return; }
            incoming = out.toByteArray();
            incomingName = nameOf(u);
        } catch (Exception e) { incoming = null; }
        i.setAction(Intent.ACTION_MAIN);   // don't import twice after rotation
    }

    private String nameOf(Uri u) {
        String name = null;
        try (Cursor c = getContentResolver().query(u, new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) name = c.getString(0);
        } catch (Exception ignored) {}
        if (name == null) name = u.getLastPathSegment();
        return name == null ? "shared-file" : name;
    }

    /** What the web page can ask the phone to do. */
    private class Bridge {
        @JavascriptInterface
        public int versionCode() {
            try {
                PackageInfo p = getPackageManager().getPackageInfo(getPackageName(), 0);
                return (int) (Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode);
            } catch (Exception e) { return 0; }
        }

        @JavascriptInterface
        public String versionName() {
            try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
            catch (Exception e) { return ""; }
        }

        /** Daily study reminder at h:m (on=false turns it off). */
        @JavascriptInterface
        public void setReminder(boolean on, int h, int m) {
            if (on) askNotify();
            Reminders.setDaily(MainActivity.this, on, h, m);
        }

        /** Notification when a focus session ends (0 cancels). */
        @JavascriptInterface
        public void focusAt(double whenMs) {
            if (whenMs > 0) askNotify();
            Reminders.focusAt(MainActivity.this, (long) whenMs);
        }

        /** A file shared into Darsi: its name and size, or "" when there is none. */
        @JavascriptInterface
        public String incomingInfo() {
            if (incoming == null) return "";
            return incomingName.replace("|", "_") + "|" + incoming.length;
        }

        /** Part of the shared file as base64 (read in pieces so big decks fit). */
        @JavascriptInterface
        public String incomingChunk(int from, int len) {
            if (incoming == null || from >= incoming.length) return "";
            int n = Math.min(len, incoming.length - from);
            return android.util.Base64.encodeToString(incoming, from, n, android.util.Base64.NO_WRAP);
        }

        @JavascriptInterface
        public void incomingDone() { incoming = null; }

        /** Shares a PNG (base64) through Android's share menu: WhatsApp, Instagram, Telegram, anything. */
        @JavascriptInterface
        public void shareImage(String b64) {
            try {
                byte[] png = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
                java.io.File dir = new java.io.File(getCacheDir(), "share");
                dir.mkdirs();
                java.io.File f = new java.io.File(dir, "darsi-streak.png");
                try (java.io.FileOutputStream o = new java.io.FileOutputStream(f)) { o.write(png); }
                Uri uri = androidx_like_uri(f);
                Intent send = new Intent(Intent.ACTION_SEND).setType("image/png")
                        .putExtra(Intent.EXTRA_STREAM, uri)
                        .putExtra(Intent.EXTRA_TEXT, "My Darsi streak \uD83D\uDD25 darsi.abdelrahmanrawhy.com")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                send.setClipData(android.content.ClipData.newRawUri("", uri));
                runOnUiThread(() -> startActivity(Intent.createChooser(send, "Share your streak")));
            } catch (Exception e) {
                js("window.toast&&toast('Could not share')");
            }
        }

        /** Sends today's numbers to the home screen widget. */
        @JavascriptInterface
        public void widget(String day, int streak, int q, int minQ, int min, int minMin, boolean met) {
            StreakWidget.save(MainActivity.this, day, streak, q, minQ, min, minMin, met);
        }

        /** "github" or "play": the Play version never installs APKs itself. */
        @JavascriptInterface
        public String store() { return BuildConfig.SELF_UPDATE ? "github" : "play"; }

        /** Downloads a new APK, then opens Android's installer (GitHub version only). */
        @JavascriptInterface
        public void downloadApk(String url) {
            if (!BuildConfig.SELF_UPDATE) return;
            runOnUiThread(() -> startDownload(url));
        }
    }

    /** content:// link to a file in cache/share, served by ShareFiles (no extra libraries). */
    private Uri androidx_like_uri(java.io.File f) {
        return Uri.parse("content://" + getPackageName() + ".share/" + f.getName());
    }

    private void askNotify() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
            runOnUiThread(() -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 3));
    }

    private void startDownload(String url) {
        try {
            File old = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Darsi-update.apk");
            if (old.exists()) old.delete();
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url))
                    .setTitle("Darsi update")
                    .setMimeType("application/vnd.android.package-archive")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                    .setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, "Darsi-update.apk");
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            downloadId = dm.enqueue(r);
            js("window.darsiApkState&&darsiApkState('downloading')");
        } catch (Exception e) {
            js("window.darsiApkState&&darsiApkState('failed')");
        }
    }

    private final BroadcastReceiver onDownloaded = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            long id = i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
            if (id != downloadId) return;
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            boolean ok = false;
            try (Cursor cur = dm.query(new DownloadManager.Query().setFilterById(id))) {
                if (cur != null && cur.moveToFirst()) {
                    int col = cur.getColumnIndex(DownloadManager.COLUMN_STATUS);
                    ok = col >= 0 && cur.getInt(col) == DownloadManager.STATUS_SUCCESSFUL;
                }
            }
            if (!ok) { js("window.darsiApkState&&darsiApkState('failed')"); return; }
            js("window.darsiApkState&&darsiApkState('downloaded')");
            install();
        }
    };

    private void install() {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            // Android asks once: "Allow installs from Darsi". We install when the user comes back.
            waitingForPermission = true;
            js("window.darsiApkState&&darsiApkState('permission')");
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        Uri apk = dm.getUriForDownloadedFile(downloadId);
        if (apk == null) { js("window.darsiApkState&&darsiApkState('failed')"); return; }
        Intent it = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(apk, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(it);
        js("window.darsiApkState&&darsiApkState('installing')");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_FILE || fileCallback == null) return;
        Uri[] result = null;
        if (resultCode == RESULT_OK && data != null && data.getData() != null) result = new Uri[]{data.getData()};
        fileCallback.onReceiveValue(result);
        fileCallback = null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (waitingForPermission) {
            waitingForPermission = false;
            if (Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls()) install();
            else js("window.darsiApkState&&darsiApkState('denied')");
        }
    }

    private void js(String code) {
        if (web != null) web.post(() -> web.evaluateJavascript(code, null));
    }

    @Override
    protected void onDestroy() {
        try { unregisterReceiver(onDownloaded); } catch (Exception ignored) {}
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();   // the back button walks through app screens
        else super.onBackPressed();
    }
}
