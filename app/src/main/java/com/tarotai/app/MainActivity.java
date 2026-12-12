package com.tarotai.app;

import android.app.Activity;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.util.Base64;
import android.webkit.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.Iterator;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech tts;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
        });
        web.addJavascriptInterface(new Bridge(), "Native");
        tts = new TextToSpeech(this, s -> { if (s == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ar")); });
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override public void onBackPressed() {
        web.evaluateJavascript("window.back()", r -> { if (!"true".equals(r)) finish(); });
    }

    @Override protected void onStop() { super.onStop(); tts.stop(); }
    @Override protected void onDestroy() { tts.shutdown(); super.onDestroy(); }

    class Bridge {
        @JavascriptInterface public void speak(String text) {
            tts.stop();
            for (int i = 0; i < text.length(); i += 3000)
                tts.speak(text.substring(i, Math.min(text.length(), i + 3000)), TextToSpeech.QUEUE_ADD, null, "t" + i);
        }
        @JavascriptInterface public void stop() { tts.stop(); }

        @JavascriptInterface public void request(int id, String url, String headers, String body) {
            new Thread(() -> {
                int code = 0;
                String result;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setConnectTimeout(30000);
                    c.setReadTimeout(180000);
                    JSONObject h = new JSONObject(headers);
                    for (Iterator<String> it = h.keys(); it.hasNext(); ) { String k = it.next(); c.setRequestProperty(k, h.getString(k)); }
                    c.setRequestProperty("Content-Type", "application/json");
                    c.setRequestProperty("User-Agent", "TarotAI/1.0");
                    if (!body.isEmpty()) {
                        c.setDoOutput(true);
                        try (OutputStream o = c.getOutputStream()) { o.write(body.getBytes("UTF-8")); }
                    }
                    code = c.getResponseCode();
                    InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    for (int n; in != null && (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
                    result = out.toString("UTF-8");
                } catch (Exception e) { result = String.valueOf(e.getMessage()); }
                String js;
                try { js = "window.onNative(" + id + "," + code + ",'" + Base64.encodeToString(result.getBytes("UTF-8"), Base64.NO_WRAP) + "')"; }
                catch (UnsupportedEncodingException e) { return; }
                runOnUiThread(() -> web.evaluateJavascript(js, null));
            }).start();
        }
    }
}
