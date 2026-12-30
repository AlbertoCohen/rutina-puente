package com.rutinapuente.app;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.media.AudioAttributes;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.util.Locale;

public class MainActivity extends Activity {

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private WebView webView;
    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private volatile boolean keepScreenOn = false;
    private volatile boolean destroyed = false;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(0xFF0B1220);
        getWindow().setNavigationBarColor(0xFF0B1220);

        webView = new WebView(this);
        webView.setBackgroundColor(0xFF0B1220);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String scheme = request.getUrl().getScheme();
                return !"file".equalsIgnoreCase(scheme);
            }
        });

        webView.addJavascriptInterface(new ScreenBridge(), "AndroidScreen");
        webView.addJavascriptInterface(new TtsBridge(), "AndroidTTS");

        setContentView(webView);
        initTts();
        webView.loadUrl("file:///android_asset/index.html");
    }

    private void initTts() {
        tts = new TextToSpeech(this, status ->
                mainHandler.post(() -> configureTts(status))
        );
    }

    private void configureTts(int status) {
        if (destroyed || tts == null || status != TextToSpeech.SUCCESS) {
            ttsReady = false;
            return;
        }
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build();
        tts.setAudioAttributes(attrs);
        tts.setSpeechRate(1.05f);

        int res = tts.setLanguage(Locale.forLanguageTag("es-AR"));
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            res = tts.setLanguage(Locale.forLanguageTag("es-ES"));
        }
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.forLanguageTag("es"));
        }

        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {}

            @Override
            public void onDone(String utteranceId) {
                notifyJsTtsDone(utteranceId);
            }

            @Override
            public void onError(String utteranceId) {
                notifyJsTtsDone(utteranceId);
            }

            @Override
            public void onError(String utteranceId, int errorCode) {
                notifyJsTtsDone(utteranceId);
            }

            @Override
            public void onStop(String utteranceId, boolean interrupted) {
                notifyJsTtsDone(utteranceId);
            }
        });

        ttsReady = true;
    }

    private void notifyJsTtsDone(String utteranceId) {
        if (destroyed || utteranceId == null || !utteranceId.matches("\\d+")) {
            return;
        }
        mainHandler.post(() -> {
            if (!destroyed && webView != null) {
                webView.evaluateJavascript(
                        "if(window.__onNativeTTSDone){window.__onNativeTTSDone(" + utteranceId + ");}",
                        null
                );
            }
        });
    }

    private void applyKeepScreenOn(boolean enable) {
        keepScreenOn = enable;
        mainHandler.post(() -> {
            if (destroyed) {
                return;
            }
            if (enable) {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } else {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            if (webView != null) {
                webView.setKeepScreenOn(enable);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyKeepScreenOn(keepScreenOn);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (keepScreenOn) {
            new AlertDialog.Builder(this)
                    .setTitle("Rutina en curso")
                    .setMessage("¿Querés salir y cerrar el entrenador?")
                    .setNegativeButton("Seguir entrenando", null)
                    .setNeutralButton("Minimizar", (d, w) -> moveTaskToBack(true))
                    .setPositiveButton("Salir", (d, w) -> MainActivity.super.onBackPressed())
                    .show();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        mainHandler.removeCallbacksAndMessages(null);
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidScreen");
            webView.removeJavascriptInterface("AndroidTTS");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    private class ScreenBridge {
        @JavascriptInterface
        public void setKeepOn(boolean enable) {
            applyKeepScreenOn(enable);
        }
    }

    private class TtsBridge {
        @JavascriptInterface
        public void speak(String text, String token) {
            if (destroyed || !ttsReady || tts == null || text == null || text.isEmpty()) {
                notifyJsTtsDone(token);
                return;
            }
            String safeId = (token != null && token.matches("\\d+")) ? token : "0";
            int res = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, safeId);
            if (res == TextToSpeech.ERROR) {
                notifyJsTtsDone(safeId);
            }
        }

        @JavascriptInterface
        public void stop() {
            if (tts != null) {
                tts.stop();
            }
        }
    }
}
