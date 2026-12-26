package id.kanjimaster;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONArray;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;

/** Dedicated offline manual practice screen. No changes to voice-session state. */
public final class ManualActivity extends Activity {
    private static final String ORIGIN = "https://kuro-study.local/";
    private static final String HOME = "kuro://home";
    private static final String MARKER = "/*KURO_WORDS_JSON*/[]";
    private WebView web;
    private SharedPreferences prefs;
    private HybridVoice hybrid;
    private final java.util.HashMap<String,String[]> audioWords=new java.util.HashMap<>();
    private final HashSet<String> vocabularyKeys = new HashSet<>();
    private boolean loaded, resumed;

    @SuppressLint("SetJavaScriptEnabled")
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        hybrid=new HybridVoice(this);
        prefs = getSharedPreferences("progress", MODE_PRIVATE);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xff111820);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                // Respect both edge-to-edge system bars and the software keyboard.
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        web = new WebView(this);
        web.setBackgroundColor(0xff111820);
        web.setFocusableInTouchMode(true);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true); // Only pre-session settings on the private local origin.
        ws.setAllowFileAccess(false);
        ws.setAllowContentAccess(false);
        ws.setBlockNetworkLoads(true);
        ws.setSupportMultipleWindows(false);
        ws.setJavaScriptCanOpenWindowsAutomatically(false);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        ws.setBuiltInZoomControls(false);
        ws.setDisplayZoomControls(false);
        web.addJavascriptInterface(new LocalBridge(), "KuroNative");
        web.setWebChromeClient(new WebChromeClient()); // Local confirmation dialog only.
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                return handleNavigation(request.getUrl().toString());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return handleNavigation(url);
            }
            @Override public void onPageFinished(WebView v, String url) {
                loaded = true;
                if (!resumed) runScript("nativePause()");
            }
        });
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        root.requestApplyInsets();
        try {
            String html = readAsset("manual_v36.html");
            if (!html.contains(MARKER)) throw new IllegalStateException("Template marker missing");
            String json = loadWords().toString().replace("<", "\\u003c")
                    .replace("\u2028", "\\u2028").replace("\u2029", "\\u2029");
            web.loadDataWithBaseURL(ORIGIN, html.replace(MARKER, json),
                    "text/html", "UTF-8", null);
        } catch (Exception e) {
            new AlertDialog.Builder(this).setTitle("Latihan manual tidak tersedia")
                    .setMessage("Data latihan tidak dapat dibuka. Silakan periksa paket aplikasi.")
                    .setPositiveButton("Kembali", (dialog, which) -> finish())
                    .setOnCancelListener(dialog -> finish()).show();
        }
    }

    private String readAsset(String name) throws Exception {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(getAssets().open(name), StandardCharsets.UTF_8))) {
            StringBuilder text = new StringBuilder();
            for (String line; (line = reader.readLine()) != null;) text.append(line).append('\n');
            return text.toString();
        }
    }

    private JSONArray loadWords() throws Exception {
        JSONArray all = new JSONArray();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(getAssets().open("words.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                JSONArray chapter = new JSONArray();
                for (String entry : line.split(";")) {
                    String[] fields = entry.split("\\|", -1);
                    if (fields.length < 3 || fields[0].isEmpty() || fields[1].isEmpty()) continue;
                    JSONArray word = new JSONArray();
                    word.put(fields[0]); word.put(fields[1]); word.put(fields[2]);
                    chapter.put(word);
                    vocabularyKeys.add(fields[0] + "|" + fields[1]);
                    audioWords.put(fields[0]+"|"+fields[1],fields);
                }
                if (chapter.length() > 0) all.put(chapter);
            }
        }
        if (all.length() == 0) throw new IllegalStateException("Empty vocabulary");
        return all;
    }

    private boolean handleNavigation(String url) {
        if (HOME.equals(url)) finish();
        return true; // Refuse external navigation. This screen has no network content.
    }

    private void runScript(String script) {
        if (web != null && loaded) web.evaluateJavascript(script, null);
    }

    // Only called by the bundled offline HTML. Validate against the real database.
    public final class LocalBridge {
        @JavascriptInterface public void stopAudio(){runOnUiThread(()->hybrid.stop());}
        @JavascriptInterface public void speakAnswer(String word,String reading,int request){
            String[] q=audioWords.get(word+"|"+reading);
            runOnUiThread(()->{
                if(!resumed||q==null){runScript("nativeAudioDone("+request+")");return;}
                HybridVoice.Part[] answer=HybridVoice.word(q,ZetaVocabulary.path(q),ZetaVocabulary.meaningPath(q));
                hybrid.play(new HybridVoice.Part[]{HybridVoice.part("hime/reactions/reveal_01.m4a","正解は",HybridVoice.JA),answer[0],answer[1]},failed->{if(failed)hybrid.warn();runScript("nativeAudioDone("+request+")");});
            });
        }
        @JavascriptInterface public void close() { runOnUiThread(() -> finish()); }
        @JavascriptInterface public void recordOutcome(String kanji, String reading, boolean correct) {
            if (kanji == null || reading == null) return;
            String key = kanji + "|" + reading;
            if (!vocabularyKeys.contains(key)) return;
            runOnUiThread(() -> {
                String prefKey = "weak:" + key;
                int old = prefs.getInt(prefKey, 0);
                int next = correct ? Math.max(0, old - 1) : Math.min(1000, old + 1);
                prefs.edit().putInt(prefKey, next).apply();
            });
        }
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (web != null) web.onResume();
        runScript("nativeResume()");
    }

    @Override protected void onPause() {
        resumed = false;
        hybrid.stop();
        runScript("nativePause()");
        if (web != null) web.onPause();
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (!loaded) finish();
        else runScript("nativeBack()");
    }

    @Override protected void onDestroy() {
        if(hybrid!=null)hybrid.close();
        if (web != null) {
            web.removeJavascriptInterface("KuroNative");
            web.stopLoading();
            if (web.getParent() instanceof ViewGroup) ((ViewGroup) web.getParent()).removeView(web);
            web.destroy();
            web = null;
        }
        loaded = false;
        super.onDestroy();
    }
}
