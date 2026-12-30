package com.demo.resctrl;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;

public class FloatPanel extends Service {
    public static boolean running = false;

    private WindowManager wm;
    private SharedPreferences sp;
    private LinearLayout bar;
    private LinearLayout body;
    private WindowManager.LayoutParams lp;
    private TextView statusLabel;
    private final Handler h = new Handler(Looper.getMainLooper());

    private int dp(int v) {
        return Ui.dp(this, v);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startAsForeground();
        if (bar == null) {
            build();
        }
        running = true;
        return START_STICKY;
    }

    private void startAsForeground() {
        String ch = "res_ch";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(ch, "Res Control", NotificationManager.IMPORTANCE_LOW));
            b = new Notification.Builder(this, ch);
        } else {
            b = new Notification.Builder(this);
        }
        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        b.setContentTitle("Res Control aktif")
                .setContentText("Ketuk untuk membuka pengaturan")
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setContentIntent(pi)
                .setOngoing(true);
        Notification n = b.build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
    }

    private TextView pill(String s) {
        TextView t = Ui.text(this, s, 12, Ui.TX, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.box(this, 0x14FFFFFF, 14, Ui.LINE));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38));
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        t.setPadding(dp(12), 0, dp(12), 0);
        t.setLayoutParams(p);
        return t;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private Handler h() {
        return h;
    }

    private void apply(final int w, final int h, final int dpi) {
        statusLabel.setText("Menerapkan...");
        new Thread(() -> {
            ResCmd.Result r1 = ShizukuBridge.hasPermission()
                    ? ShizukuBridge.run("wm size " + w + "x" + h + " && wm density " + dpi)
                    : ResCmd.run("wm size " + w + "x" + h, "wm density " + dpi);
            h().post(() -> {
                statusLabel.setText(r1.ok ? (w + "x" + h + " @" + dpi) : "Gagal: cek izin");
                if (!r1.ok) {
                    toast("Perintah ditolak. Pastikan Shizuku aktif dan izin diberikan.");
                }
            });
        }).start();
    }

    private void reset() {
        statusLabel.setText("Mereset...");
        new Thread(() -> {
            ResCmd.Result r1 = ShizukuBridge.hasPermission()
                    ? ShizukuBridge.run("wm size reset && wm density reset")
                    : ResCmd.run("wm size reset", "wm density reset");
            h().post(() -> statusLabel.setText(r1.ok ? "Asli" : "Gagal reset"));
        }).start();
    }

    private void build() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        sp = getSharedPreferences("res", MODE_PRIVATE);

        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setGravity(Gravity.CENTER_HORIZONTAL);
        bar.setBackground(Ui.box(this, 0xF0141821, 22, Ui.LINE));
        bar.setPadding(dp(4), dp(4), dp(4), dp(4));

        TextView grip = pill("\u2630");
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        statusLabel = pill("Siap");

        ResCmd.Native nat = ResCmd.nativeMetrics(this);
        ArrayList<int[]> presets = ResCmd.commonPresets(nat.w, nat.h);
        for (final int[] p : presets) {
            int dpi = Math.round(nat.dpi * (p[1] / (float) Math.max(nat.w, nat.h)));
            final int dp2 = Math.max(120, dpi);
            TextView t = pill(p[0] + "x" + p[1]);
            t.setOnClickListener(v -> apply(p[0], p[1], dp2));
            body.addView(t);
        }
        TextView resetBtn = pill("Kembalikan asli");
        resetBtn.setOnClickListener(v -> reset());
        TextView gear = pill("Buka aplikasi");
        gear.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
        TextView close = pill("\u2715 Tutup");
        close.setOnClickListener(v -> stopSelf());

        body.addView(statusLabel);
        body.addView(resetBtn);
        body.addView(gear);
        body.addView(close);
        bar.addView(grip);
        bar.addView(body);

        lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = sp.getInt("px", 0);
        lp.y = sp.getInt("py", dp(140));

        grip.setOnTouchListener(new View.OnTouchListener() {
            float tx, ty;
            int sx, sy;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = lp.x;
                        sy = lp.y;
                        tx = e.getRawX();
                        ty = e.getRawY();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - tx;
                        float dy = e.getRawY() - ty;
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) {
                            moved = true;
                        }
                        if (moved) {
                            lp.x = sx + (int) dx;
                            lp.y = sy + (int) dy;
                            wm.updateViewLayout(bar, lp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (moved) {
                            sp.edit().putInt("px", lp.x).putInt("py", lp.y).apply();
                        } else {
                            body.setVisibility(body.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                            wm.updateViewLayout(bar, lp);
                        }
                        return true;
                }
                return false;
            }
        });

        wm.addView(bar, lp);
    }

    @Override
    public void onDestroy() {
        if (bar != null && wm != null) {
            try {
                wm.removeView(bar);
            } catch (Exception ignored) {
            }
        }
        bar = null;
        running = false;
        super.onDestroy();
    }
}
