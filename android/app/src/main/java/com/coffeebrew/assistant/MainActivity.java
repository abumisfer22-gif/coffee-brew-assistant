package com.coffeebrew.assistant;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        // Keep the screen on while the app is open, so the brew timer stays visible.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new LocalOnlyClient(this));
        setContentView(web);
        if (state != null) web.restoreState(state);
        else web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        // Leave full-screen timer mode first, then exit.
        web.evaluateJavascript("document.body.classList.contains('focus')", (ValueCallback<String>) (ValueCallback) new BackHandler(this));
    }

    void onFocusState(String r) {
        if ("true".equals(r)) web.evaluateJavascript("document.getElementById('fs').click()", null);
        else finish();
    }

    /** Opens the bundled page inside the app; sends every other link (mail, web) to other apps. */
    static final class LocalOnlyClient extends WebViewClient {
        private final Activity act;
        LocalOnlyClient(Activity act) { this.act = act; }
        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
            Uri u = req.getUrl();
            if ("file".equals(u.getScheme())) return false;
            try { act.startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
            return true;
        }
    }

    // Raw type on purpose: the SDK's d8 crashes on this generic signature when compiled by newer javac.
    @SuppressWarnings({"rawtypes", "unchecked"})
    static final class BackHandler implements ValueCallback {
        private final MainActivity act;
        BackHandler(MainActivity act) { this.act = act; }
        @Override public void onReceiveValue(Object r) { act.onFocusState(String.valueOf(r)); }
    }
}
