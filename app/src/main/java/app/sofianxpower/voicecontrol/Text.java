package app.sofianxpower.voicecontrol;

/** Small text helpers so Arabic commands match what is on screen. */
public final class Text {
    private Text() { }

    public static String norm(String s) {
        if (s == null) return "";
        String t = s.trim().toLowerCase();
        t = t.replaceAll("[\u064B-\u0652\u0670\u0640]", "");
        t = t.replace('\u0623', '\u0627').replace('\u0625', '\u0627').replace('\u0622', '\u0627')
             .replace('\u0649', '\u064A').replace('\u0629', '\u0647');
        t = t.replaceAll("[\\p{Punct}\u061F\u060C\u061B\u00AB\u00BB]", " ");
        t = t.replaceAll("\\s+", " ").trim();
        return t;
    }

    public static boolean has(String text, String needle) {
        return norm(text).contains(norm(needle));
    }
}
