package com.bukuceria.app;

import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import com.getcapacitor.BridgeActivity;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends BridgeActivity {
    private static final String TAG = "BukuCeriaTTS";
    private TextToSpeech textToSpeech;
    private boolean isTtsReady = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize Android Native TextToSpeech with Indonesian Locale
        textToSpeech = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                Locale indonesian = new Locale("id", "ID");
                int result = textToSpeech.setLanguage(indonesian);
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.w(TAG, "Indonesian language not supported or missing data, trying default locale");
                    textToSpeech.setLanguage(Locale.getDefault());
                } else {
                    Log.i(TAG, "Indonesian language initialized successfully");
                }

                // Choose the most natural/female teacher voice if available
                try {
                    Set<Voice> voices = textToSpeech.getVoices();
                    if (voices != null) {
                        for (Voice v : voices) {
                            if (v.getLocale() != null && v.getLocale().getLanguage().equals("id")) {
                                String name = v.getName().toLowerCase();
                                if (name.contains("female") || name.contains("gadis") || name.contains("id-id")) {
                                    textToSpeech.setVoice(v);
                                    Log.i(TAG, "Selected voice: " + v.getName());
                                    break;
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.w(TAG, "Error selecting voice: " + e.getMessage());
                }

                // Tuning for warm, cheerful teacher tone
                textToSpeech.setPitch(1.18f);      // Friendly, warm, cheerful tone
                textToSpeech.setSpeechRate(0.88f);  // Calm, articulated tempo for kids
                isTtsReady = true;
            } else {
                Log.e(TAG, "TextToSpeech initialization failed with status: " + status);
            }
        });

        // Setup WebView bridge & allow autoplay without user gesture
        try {
            WebView webView = getBridge().getWebView();
            webView.getSettings().setMediaPlaybackRequiresUserGesture(false);
            webView.addJavascriptInterface(new Object() {
                @JavascriptInterface
                public void speak(String text) {
                    if (textToSpeech != null && isTtsReady && text != null && !text.trim().isEmpty()) {
                        textToSpeech.stop();
                        textToSpeech.setPitch(1.18f);
                        textToSpeech.setSpeechRate(0.88f);
                        Bundle params = new Bundle();
                        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f);
                        textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, params, "BukuCeria_" + System.currentTimeMillis());
                        Log.i(TAG, "Native speak called: " + text);
                    }
                }

                @JavascriptInterface
                public void stop() {
                    if (textToSpeech != null) {
                        textToSpeech.stop();
                    }
                }

                @JavascriptInterface
                public boolean isAvailable() {
                    return isTtsReady;
                }
            }, "AndroidTTS");
        } catch (Exception e) {
            Log.e(TAG, "Error attaching AndroidTTS interface: " + e.getMessage());
        }
    }

    @Override
    public void onDestroy() {
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
        super.onDestroy();
    }
}
