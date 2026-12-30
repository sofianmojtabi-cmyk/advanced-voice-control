package app.sofianxpower.voicecontrol;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import java.util.Locale;

/** Speaks everything the app says, in Arabic when the phone has an Arabic voice. */
public class Speaker implements TextToSpeech.OnInitListener {
    private final TextToSpeech tts;
    private volatile boolean ready = false;

    public Speaker(Context c) {
        tts = new TextToSpeech(c.getApplicationContext(), this);
    }

    @Override public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) return;
        int r = tts.setLanguage(new Locale("ar"));
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.getDefault());
        }
        tts.setSpeechRate(1.0f);
        ready = true;
    }

    public void speak(String text) {
        if (!ready || text == null || text.isEmpty()) return;
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "avc");
    }

    public void shutdown() {
        try { tts.shutdown(); } catch (Exception ignored) { }
    }
}
