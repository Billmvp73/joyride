package dev.local.probe;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

public final class Clicker extends AccessibilityService {
    static Clicker current;
    protected void onServiceConnected() { current = this; }
    public void onAccessibilityEvent(AccessibilityEvent event) {}
    public void onInterrupt() {}
    public void onDestroy() {
        if (current == this) current = null;
        super.onDestroy();
    }

    boolean press(boolean orange) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || !getPackageName().equals(root.getPackageName())) return false;
        String id = getPackageName() + ":id/" + (orange ? "orange" : "cyan");
        java.util.List<AccessibilityNodeInfo> hits = root.findAccessibilityNodeInfosByViewId(id);
        if (hits.size() != 1) return false;
        AccessibilityNodeInfo target = hits.get(0);
        return getPackageName().equals(target.getPackageName()) && target.isVisibleToUser()
            && target.isClickable() && target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }
}
