package dev.local.probe;

import android.app.*;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;

public final class Capture extends Service {
    final Handler main = new Handler(Looper.getMainLooper());
    MediaProjection projection;
    VirtualDisplay display;
    ImageReader reader;
    Main owner;
    public IBinder onBind(Intent intent) { return null; }

    void end(String reason) {
        if (owner != null) owner.finishTest(reason);
        stopSelf();
    }

    public int onStartCommand(Intent intent, int flags, int id) {
        owner = Main.active();
        try {
            getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("check","单应用采集",NotificationManager.IMPORTANCE_LOW));
            startForeground(1,new Notification.Builder(this,"check")
                .setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle("光点自检 · 最长 15 秒")
                .setOngoing(true).build());
            if (owner == null || !owner.running) { end("页面不可见"); return START_NOT_STICKY; }
            Intent grant = intent.getParcelableExtra("consent",Intent.class);
            projection = getSystemService(MediaProjectionManager.class)
                .getMediaProjection(Activity.RESULT_OK,grant);
            projection.registerCallback(new MediaProjection.Callback() {
                public void onStop() { if (projection != null) end("共享已结束"); }
            },main);
            reader = ImageReader.newInstance(360,800,PixelFormat.RGBA_8888,3);
            reader.setOnImageAvailableListener(r -> {
                if (r != reader || owner != Main.active() || !owner.running) return;
                try (Image frame = r.acquireLatestImage()) {
                    if (frame == null) return;
                    Image.Plane plane = frame.getPlanes()[0];
                    owner.frame(Detector.detect(plane.getBuffer(),plane.getRowStride(),plane.getPixelStride()));
                } catch (RuntimeException e) { end(e.getClass().getSimpleName()); }
            },main);
            display = projection.createVirtualDisplay("Probe",360,800,
                getResources().getDisplayMetrics().densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.getSurface(),null,main);
            if (display == null) end("无法创建显示");
            main.postDelayed(() -> end("超时"),15000);
        } catch (RuntimeException e) { end(e.getClass().getSimpleName()); }
        return START_NOT_STICKY;
    }

    public void onDestroy() {
        main.removeCallbacksAndMessages(null);
        if (display != null) display.release();
        if (reader != null) { reader.close(); reader = null; }
        if (projection != null) { MediaProjection old = projection; projection = null; old.stop(); }
        owner = null;
        super.onDestroy();
    }
}
