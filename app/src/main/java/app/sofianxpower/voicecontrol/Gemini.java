package app.sofianxpower.voicecontrol;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Optional: turns a free sentence into one action, using the user's own Gemini key. */
public final class Gemini {
    private Gemini() { }

    public static class Action {
        public final String action;
        public final String arg;
        Action(String action, String arg) { this.action = action; this.arg = arg; }
    }

    private static final String ALLOWED =
            "open_app (arg: app name as the user said it), click (arg: the exact visible text or button label), "
          + "type (arg: the text to type), scroll_down, scroll_up, back, home, recents, notifications, "
          + "settings_wifi, settings_bluetooth, settings_display, settings_accessibility, none";

    public static Action plan(String key, String sentence) {
        try {
            String prompt = "You turn a Moroccan Arabic, Arabic or English phone command into one action. "
                    + "Allowed actions: " + ALLOWED + ". "
                    + "Answer only with JSON like {\"action\":\"open_app\",\"arg\":\"WhatsApp\"}. "
                    + "If nothing fits, answer {\"action\":\"none\",\"arg\":\"\"}. Command: " + sentence;
            JSONObject body = new JSONObject();
            JSONArray contents = new JSONArray();
            JSONObject part = new JSONObject().put("text", prompt);
            contents.put(new JSONObject().put("parts", new JSONArray().put(part)));
            body.put("contents", contents);
            body.put("generationConfig", new JSONObject().put("responseMimeType", "application/json"));

            URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + key);
            HttpURLConnection c = (HttpURLConnection) url.openConnection();
            c.setRequestMethod("POST");
            c.setRequestProperty("Content-Type", "application/json");
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setDoOutput(true);
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.toString().getBytes("UTF-8"));
            }
            int code = c.getResponseCode();
            if (code != 200) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
            }
            JSONObject root = new JSONObject(sb.toString());
            String text = root.getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
            JSONObject answer = new JSONObject(text);
            String action = answer.optString("action", "none");
            String arg = answer.optString("arg", "");
            if (action.isEmpty() || action.equals("none")) return null;
            return new Action(action, arg);
        } catch (Exception e) {
            return null;
        }
    }
}
