package app.sofianxpower.voicecontrol;

import android.content.Context;
import android.provider.Settings;

/**
 * Turns a command into one action, runs it, and returns the sentence to speak.
 * The sentence always describes what actually happened.
 */
public final class Brain {
    private Brain() { }

    public static String handle(Context ctx, String raw) {
        VoiceControlService svc = VoiceControlService.get();
        if (svc == null) {
            return "خدمة التحكم مطفية. دق على شغّل خدمة التحكم، ومن إعدادات الوصول فعّل التحكم الصوتي المتقدم.";
        }
        String cmd = Text.norm(raw);
        if (cmd.isEmpty()) return "ما سمعت والو. عاود كتب الأمر.";

        // open an app
        for (String p : new String[]{"افتح", "فتح", "شغل", "open", "launch"}) {
            if (cmd.startsWith(p + " ") || cmd.equals(p)) {
                String name = raw.trim().substring(Math.min(p.length(), raw.trim().length())).trim();
                if (name.isEmpty()) return "قول ليا سمية التطبيق اللي بغيتي نفتح.";
                String[] opened = svc.openApp(name);
                if (opened == null) return "ما لقيتش تطبيق سميتو " + name + ".";
                sleep(1400);
                String fg = svc.foregroundPackage();
                if (fg != null && fg.equals(opened[1])) return "فتحت " + opened[0] + ".";
                return "جربت نفتح " + opened[0] + " ولكن ما تأكدتش أنه تفتح.";
            }
        }

        // tap something on screen
        for (String p : new String[]{"دق على", "دق ف", "كليكي على", "اضغط على", "اضغط", "tap", "click"}) {
            if (cmd.startsWith(p + " ")) {
                String what = raw.trim().substring(Math.min(p.length(), raw.trim().length())).trim();
                boolean ok = svc.clickText(what);
                return ok ? ("دقيت على " + what + ".") : ("ما لقيتش شي حاجة فيها " + what + " فالشاشة.");
            }
        }

        // type into the field with the cursor
        for (String p : new String[]{"كتب", "type", "اكتب"}) {
            if (cmd.startsWith(p + " ")) {
                String what = raw.trim().substring(Math.min(p.length(), raw.trim().length())).trim();
                boolean ok = svc.typeText(what);
                return ok ? ("كتبت: " + what) : "ما لقيتش بلاصة مفتوحة باش نكتب فيها. دق على خانة الكتابة الأول.";
            }
        }

        if (cmd.contains("دوز لتحت") || cmd.contains("نزل") || cmd.contains("scroll down") || cmd.equals("scroll")) {
            return svc.scroll(true) ? "دوزت لتحت." : "ما لقيتش شي حاجة تتسكرول فالشاشة.";
        }
        if (cmd.contains("دوز لفوق") || cmd.contains("طلع") || cmd.contains("scroll up")) {
            return svc.scroll(false) ? "دوزت لفوق." : "ما لقيتش شي حاجة تتسكرول فالشاشة.";
        }
        if (cmd.equals("رجع") || cmd.equals("back")) {
            return svc.performGlobalAction(VoiceControlService.GLOBAL_ACTION_BACK) ? "رحمت." : "ما قدرتش نرجع.";
        }
        if (cmd.contains("الرئيسية") || cmd.contains("home")) {
            return svc.performGlobalAction(VoiceControlService.GLOBAL_ACTION_HOME) ? "مشيت للشاشة الرئيسية." : "ما قدرتش نمشي للرئيسية.";
        }
        if (cmd.contains("الاشعارات") || cmd.contains("notifications")) {
            boolean ok = svc.performGlobalAction(VoiceControlService.GLOBAL_ACTION_NOTIFICATIONS);
            return ok ? "حليت الإشعارات." : "ما قدرتش نحل الإشعارات.";
        }
        if (cmd.contains("wifi") || cmd.contains("wi-fi") || cmd.contains("واي فاي") || cmd.contains("wifi")) {
            boolean ok = svc.openPanel(Settings.ACTION_WIFI_SETTINGS);
            return ok ? "حليت إعدادات الواي فاي. الشاشة قدامك." : "ما قدرتش نحل إعدادات الواي فاي.";
        }
        if (cmd.contains("bluetooth") || cmd.contains("بلوتوث")) {
            boolean ok = svc.openPanel(Settings.ACTION_BLUETOOTH_SETTINGS);
            return ok ? "حليت إعدادات البلوتوث." : "ما قدرتش نحل إعدادات البلوتوث.";
        }
        if (cmd.contains("الوضع الليلي") || cmd.contains("dark") || cmd.contains("الشاشة")) {
            boolean ok = svc.openPanel(Settings.ACTION_DISPLAY_SETTINGS);
            return ok ? "حليت إعدادات الشاشة." : "ما قدرتش نحل إعدادات الشاشة.";
        }
        if (cmd.contains("الوصول") || cmd.contains("accessibility")) {
            boolean ok = svc.openPanel(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            return ok ? "حليت إعدادات الوصول." : "ما قدرتش نحل إعدادات الوصول.";
        }

        // free sentence: ask Gemini if he gave a key
        String key = ctx.getSharedPreferences("avc", Context.MODE_PRIVATE).getString("gemini", "");
        if (key != null && !key.trim().isEmpty()) {
            Gemini.Action a = Gemini.plan(key.trim(), raw);
            if (a != null) return run(ctx, svc, a);
            return "فهمت الجملة ولكن ما لقيتش فيها أمر نعرف ننفذو. جرب: افتح واتساب، دوز لتحت، دق على إرسال.";
        }
        return "ما فهمتش الأمر: " + raw + ". جرب: افتح واتساب، دوز لتحت، رجع، دق على إرسال.";
    }

    private static String run(Context ctx, VoiceControlService svc, Gemini.Action a) {
        switch (a.action) {
            case "open_app": {
                String[] opened = svc.openApp(a.arg);
                if (opened == null) return "ما لقيتش تطبيق سميتو " + a.arg + ".";
                sleep(1400);
                String fg = svc.foregroundPackage();
                if (fg != null && fg.equals(opened[1])) return "فتحت " + opened[0] + ".";
                return "جربت نفتح " + opened[0] + " ولكن ما تأكدتش.";
            }
            case "click": return svc.clickText(a.arg) ? ("دقيت على " + a.arg + ".") : ("ما لقيتش " + a.arg + " فالشاشة.");
            case "type": return svc.typeText(a.arg) ? ("كتبت: " + a.arg) : "ما لقيتش خانة كتابة مفتوحة.";
            case "scroll_down": return svc.scroll(true) ? "دوزت لتحت." : "ما لقيتش شي حاجة تتسكرول.";
            case "scroll_up": return svc.scroll(false) ? "دوزت لفوق." : "ما لقيتش شي حاجة تتسكرول.";
            case "back": return svc.performGlobalAction(VoiceControlService.GLOBAL_ACTION_BACK) ? "رحمت." : "ما قدرتش نرجع.";
            case "home": return svc.performGlobalAction(VoiceControlService.GLOBAL_ACTION_HOME) ? "مشيت للرئيسية." : "ما قدرتش نمشي للرئيسية.";
            case "notifications": return svc.performGlobalAction(VoiceControlService.GLOBAL_ACTION_NOTIFICATIONS) ? "حليت الإشعارات." : "ما قدرتش نحل الإشعارات.";
            case "settings_wifi": return svc.openPanel(Settings.ACTION_WIFI_SETTINGS) ? "حليت إعدادات الواي فاي." : "ما قدرتش نحلها.";
            case "settings_bluetooth": return svc.openPanel(Settings.ACTION_BLUETOOTH_SETTINGS) ? "حليت إعدادات البلوتوث." : "ما قدرتش نحلها.";
            case "settings_display": return svc.openPanel(Settings.ACTION_DISPLAY_SETTINGS) ? "حليت إعدادات الشاشة." : "ما قدرتش نحلها.";
            case "settings_accessibility": return svc.openPanel(Settings.ACTION_ACCESSIBILITY_SETTINGS) ? "حليت إعدادات الوصول." : "ما قدرتش نحلها.";
            default: return "ما فهمتش شنو بغيتي ندير.";
        }
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) { }
    }
}
