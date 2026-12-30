package app.sofianxpower.voicecontrol;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.List;

/**
 * The hands. Every method reports what really happened: true only when the
 * action was accepted by Android, so the app never says it did something it did not.
 */
public class VoiceControlService extends AccessibilityService {

    private static VoiceControlService instance;

    public static boolean isRunning() { return instance != null; }
    public static VoiceControlService get() { return instance; }

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override public void onInterrupt() { }

    /** Opens an app by the name the user said. Returns the real app label, or null. */
    public String[] openApp(String wanted) {
        String w = Text.norm(wanted);
        if (w.isEmpty()) return null;
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
        String bestPkg = null;
        String bestLabel = null;
        for (ResolveInfo ri : apps) {
            String label = String.valueOf(ri.loadLabel(pm));
            String n = Text.norm(label);
            if (n.equals(w)) { bestPkg = ri.activityInfo.packageName; bestLabel = label; break; }
            if (bestPkg == null && (n.contains(w) || w.contains(n))) {
                bestPkg = ri.activityInfo.packageName;
                bestLabel = label;
            }
        }
        if (bestPkg == null) return null;
        Intent launch = pm.getLaunchIntentForPackage(bestPkg);
        if (launch == null) return null;
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(launch);
        return new String[]{bestLabel, bestPkg};
    }

    /** Taps the first thing on screen whose text or spoken label matches. */
    public boolean clickText(String wanted) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo node = find(root, Text.norm(wanted), 0);
        if (node == null) return false;
        return node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }

    private AccessibilityNodeInfo find(AccessibilityNodeInfo node, String wanted, int depth) {
        if (node == null || depth > 40 || wanted.isEmpty()) return null;
        String t = node.getText() == null ? "" : Text.norm(node.getText().toString());
        String d = node.getContentDescription() == null ? "" : Text.norm(node.getContentDescription().toString());
        boolean hit = (!t.isEmpty() && t.contains(wanted)) || (!d.isEmpty() && d.contains(wanted));
        if (hit) {
            AccessibilityNodeInfo c = clickable(node);
            if (c != null) return c;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo r = find(node.getChild(i), wanted, depth + 1);
            if (r != null) return r;
        }
        return null;
    }

    private AccessibilityNodeInfo clickable(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo n = node;
        int guard = 0;
        while (n != null && guard < 6) {
            if (n.isClickable()) return n;
            n = n.getParent();
            guard++;
        }
        return null;
    }

    /** Types into the field that already has the cursor. */
    public boolean typeText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo field = focusedEditable(root, 0);
        if (field == null) return false;
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }

    private AccessibilityNodeInfo focusedEditable(AccessibilityNodeInfo node, int depth) {
        if (node == null || depth > 40) return null;
        if (node.isEditable() && node.isFocused()) return node;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo r = focusedEditable(node.getChild(i), depth + 1);
            if (r != null) return r;
        }
        return null;
    }

    public boolean scroll(boolean forward) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo sc = scrollable(root, 0);
        if (sc == null) return false;
        return sc.performAction(forward
                ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
    }

    private AccessibilityNodeInfo scrollable(AccessibilityNodeInfo node, int depth) {
        if (node == null || depth > 40) return null;
        if (node.isScrollable()) return node;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo r = scrollable(node.getChild(i), depth + 1);
            if (r != null) return r;
        }
        return null;
    }

    /** Opens a settings panel by its android.provider.Settings action. */
    public boolean openPanel(String action) {
        try {
            Intent i = new Intent(action);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public String foregroundPackage() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return null;
        CharSequence p = root.getPackageName();
        return p == null ? null : p.toString();
    }
}
