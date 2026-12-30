package app.sofianxpower.voicecontrol;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import java.util.ArrayList;

/** One screen: type or say a command, hear what actually happened. */
public class MainActivity extends Activity {

    private static final int REQ_SPEECH = 11;

    private EditText input;
    private TextView status;
    private Speaker speaker;
    private SharedPreferences prefs;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        input = findViewById(R.id.command);
        status = findViewById(R.id.status);
        speaker = new Speaker(this);
        prefs = getSharedPreferences("avc", MODE_PRIVATE);

        findViewById(R.id.run).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { run(input.getText().toString()); }
        });
        findViewById(R.id.talk).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { listen(); }
        });
        findViewById(R.id.enable).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openAccessibility(); }
        });
        findViewById(R.id.settings).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { askKey(); }
        });

        say(getString(VoiceControlService.isRunning() ? R.string.ready : R.string.need_service));
    }

    private void say(String text) {
        status.setText(text);
        speaker.speak(text);
    }

    private void run(final String command) {
        if (TextUtils.isEmpty(command.trim())) {
            say(getString(R.string.ask_first));
            return;
        }
        status.setText("...");
        new Thread(new Runnable() {
            @Override public void run() {
                final String answer = Brain.handle(MainActivity.this, command);
                runOnUiThread(new Runnable() {
                    @Override public void run() { say(answer); }
                });
            }
        }).start();
    }

    private void listen() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-MA");
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.speak_now));
        try {
            startActivityForResult(i, REQ_SPEECH);
        } catch (Exception e) {
            say(getString(R.string.no_speech_engine));
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SPEECH && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String said = results.get(0);
                input.setText(said);
                run(said);
            }
        }
    }

    private void openAccessibility() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            say("حليت إعدادات الوصول. قلب على التحكم الصوتي المتقدم وفعّلو.");
        } catch (Exception e) {
            say("ما قدرتش نحل إعدادات الوصول.");
        }
    }

    private void askKey() {
        final EditText box = new EditText(this);
        box.setHint(getString(R.string.gemini_hint));
        box.setText(prefs.getString("gemini", ""));
        new AlertDialog.Builder(this)
                .setTitle(R.string.gemini_key)
                .setView(box)
                .setPositiveButton(R.string.save, (d, w) -> {
                    prefs.edit().putString("gemini", box.getText().toString().trim()).apply();
                    say(getString(R.string.key_saved));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override protected void onDestroy() {
        speaker.shutdown();
        super.onDestroy();
    }
}
