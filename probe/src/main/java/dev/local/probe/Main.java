package dev.local.probe;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public final class Main extends Activity {
    private static java.lang.ref.WeakReference<Main> current = new java.lang.ref.WeakReference<>(null);
    static Main active() { return current.get(); }
    TextView status, patch, access;
    Button start;
    boolean running, orange;
    int frames, seen, clicks;
    long next;
    int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    LinearLayout page;
    TextView label(String title, int size) {
        TextView v = new TextView(this);
        v.setText(title);
        v.setTextSize(size);
        v.setTextColor(0xff152535);
        v.setPadding(0,dp(5),0,dp(5));
        page.addView(v);
        return v;
    }
    Button button(String title, Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setOnClickListener(v -> action.run());
        page.addView(b, -1, dp(48));
        return b;
    }
    public void onCreate(Bundle state) {
        super.onCreate(state);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_VERTICAL);
        page.setPadding(dp(24),dp(16),dp(24),dp(16));
        page.setBackgroundColor(Color.WHITE);
        label("光点自检  /  01", 25);
        label("本机离线 · 不存图 · 15 秒自动停止\n仅共享「光点自检」，不要选择整个屏幕。",15);
        access = label("",15);
        button("1   查看无障碍设置", () -> {
            if (!running) startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        });
        start = button("2   开始单应用测试", () -> {
            if (!running) startActivityForResult(getSystemService(MediaProjectionManager.class)
                .createScreenCaptureIntent(), 42);
        });
        patch = label("",16);
        patch.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(84)));
        patch.setBackgroundColor(0xffeeeeee);
        status = label("等待测试 · 无障碍未开时仅测采集",15);
        button("橙色目标", () -> hit(true)).setId(R.id.orange);
        button("青色目标", () -> hit(false)).setId(R.id.cyan);
        button("停止测试", () -> finishTest("已停止"));
        button("停用本应用无障碍服务", () -> {
            finishTest("已停止");
            if (Clicker.current != null) Clicker.current.disableSelf();
            access.postDelayed(this::refresh, 500);
        });
        setContentView(page);
    }
    void refresh() {
        access.setText(Clicker.current == null ? "无障碍服务未连接" : "无障碍已连接 · 仅点本页目标");
    }
    protected void onResume() { super.onResume(); current = new java.lang.ref.WeakReference<>(this); refresh(); }
    protected void onPause() {
        current.clear();
        if (running) finishTest("离开页面，已停止");
        super.onPause();
    }
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code != 42 || result != RESULT_OK || data == null) {
            status.setText("未获得共享许可");
            return;
        }
        frames = seen = clicks = 0;
        running = true;
        patch.post(pulse);
        start.setEnabled(false);
        status.setText("启动中，请勿手动点击目标");
        change();
        try {
            startForegroundService(new Intent(this, Capture.class).putExtra("consent", data));
        } catch (RuntimeException e) { finishTest(e.getClass().getSimpleName()); }
    }
    void change() {
        orange = !orange;
        patch.setBackgroundColor(orange ? 0xffff6600 : 0xff00ccd5);
        next = SystemClock.elapsedRealtime() + 450;
    }
    // Keep generating fresh frames even when the compositor skips static content.
    final Runnable pulse = new Runnable() {
        public void run() {
            if (!running) return;
            patch.setText(SystemClock.elapsedRealtime() / 200 % 2 == 0 ? "   ●" : "      ●");
            patch.postDelayed(this, 200);
        }
    };
    int pending = -1;
    void hit(boolean value) {
        if (!running || pending != clicks || value != orange) return;
        pending = -1;
        clicks++;
        if (clicks == 6) finishTest("通过");
        else change();
    }
    void frame(int detected) {
        if (!running || !hasWindowFocus()) return;
        frames++;
        if (detected == (orange ? 1 : 2)) {
            seen++;
            if (SystemClock.elapsedRealtime() >= next) {
                next += 600;
                if (Clicker.current != null) {
                    pending = clicks;
                    if (!Clicker.current.press(detected == 1)) pending = -1;
                } else change();
            }
        }
        if (running) status.setText(summary("检测中"));
    }
    String summary(String result) {
        return result + " · 帧 " + frames + " · 识别 " + seen + " · 点击 " + clicks + "/6";
    }
    void finishTest(String reason) {
        if (!running) return;
        running = false;
        patch.removeCallbacks(pulse);
        patch.setText("");
        pending = -1;
        stopService(new Intent(this, Capture.class));
        start.setEnabled(true);
        patch.setBackgroundColor(0xffeeeeee);
        status.setText(summary(reason));
        android.util.Log.i("ScreenProbe",summary(reason));
    }
}
