package com.demo.resctrl;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    static final int PERM_CODE = 7421;

    private LinearLayout root;
    private TextView shizukuStatus;
    private TextView permStatus;
    private TextView panelBtn;
    private TextView nativeText;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int dp(int v) {
        return Ui.dp(this, v);
    }

    private LinearLayout.LayoutParams lay(int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(MATCH, WRAP);
        p.setMargins(0, dp(top), 0, dp(bottom));
        return p;
    }

    private LinearLayout card(String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Ui.box(this, Ui.CARD, 18, Ui.LINE));
        c.setPadding(dp(16), dp(14), dp(16), dp(16));
        TextView t = Ui.text(this, title, 11, Ui.MU, true);
        c.addView(t, lay(0, 8));
        root.addView(c, lay(0, 12));
        return c;
    }

    private TextView bigButton(String s) {
        TextView t = Ui.text(this, s, 15, Ui.DARK, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(15), dp(8), dp(15));
        t.setBackground(Ui.grad(this, 14));
        return t;
    }

    @Override
    protected void onCreate(Bundle state) {
        setTheme(android.R.style.Theme_DeviceDefault_NoActionBar);
        super.onCreate(state);
        getWindow().setBackgroundDrawable(new ColorDrawable(Ui.BG));
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        sv.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(24), dp(18), dp(28));
        sv.addView(root, new ViewGroup.LayoutParams(MATCH, WRAP));

        root.addView(Ui.text(this, "Res Control", 24, Ui.TX, true), lay(0, 2));
        root.addView(Ui.text(this, "Pengubah resolusi dan DPI lewat Shizuku", 13, Ui.MU, false), lay(0, 16));

        LinearLayout c0 = card("SHIZUKU");
        shizukuStatus = Ui.text(this, "", 14, Ui.TX, true);
        c0.addView(shizukuStatus, lay(0, 4));
        permStatus = Ui.text(this, "", 12, Ui.MU, false);
        c0.addView(permStatus, lay(0, 10));
        TextView reqBtn = bigButton("Minta izin Shizuku");
        reqBtn.setOnClickListener(v -> requestShizuku());
        c0.addView(reqBtn, lay(0, 0));
        c0.addView(Ui.text(this, "Aplikasi ini butuh Shizuku untuk mengubah resolusi tanpa root. "
                + "Pasang Shizuku dari sumber resminya, aktifkan lewat debugging nirkabel sekali, "
                + "lalu kembali ke sini dan minta izin.", 11, Ui.MU, false), lay(10, 0));

        LinearLayout c1 = card("LAYAR SAAT INI");
        nativeText = Ui.text(this, "", 13, Ui.TX, false);
        c1.addView(nativeText);

        LinearLayout c2 = card("PANEL MELAYANG");
        panelBtn = bigButton("");
        panelBtn.setOnClickListener(v -> togglePanel());
        c2.addView(panelBtn);
        c2.addView(Ui.text(this, "Panel menampilkan beberapa pilihan resolusi dan tombol kembali ke pengaturan asli. "
                + "Geser lewat garis tiga, ketuk sekali untuk ciutkan atau buka.", 11, Ui.MU, false), lay(10, 0));

        if (Build.VERSION.SDK_INT >= 23) {
            TextView overlay = bigButton("Izinkan tampil di atas aplikasi lain");
            overlay.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()))));
            c2.addView(overlay, lay(8, 0));
        }

        LinearLayout c3 = card("PERINGATAN");
        c3.addView(Ui.text(this, "Resolusi dan DPI yang terlalu jauh dari aslinya bisa membuat tampilan rusak "
                + "atau aplikasi tertentu force close. Kalau itu terjadi, buka aplikasi ini lagi dan ketuk "
                + "Kembalikan asli di panel, atau jalankan 'wm size reset' lewat ADB.", 12, Ui.MU, false));

        setContentView(sv);
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void requestShizuku() {
        if (!ShizukuBridge.isAvailable()) {
            Toast.makeText(this, "Shizuku belum berjalan. Buka aplikasi Shizuku dan aktifkan dulu.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (ShizukuBridge.hasPermission()) {
            Toast.makeText(this, "Izin sudah diberikan", Toast.LENGTH_SHORT).show();
            refresh();
            return;
        }
        ShizukuBridge.requestPermission(PERM_CODE, granted -> handler.post(() -> {
            Toast.makeText(this, granted ? "Izin diberikan" : "Izin ditolak", Toast.LENGTH_SHORT).show();
            refresh();
        }));
    }

    private void togglePanel() {
        if (FloatPanel.running) {
            stopService(new Intent(this, FloatPanel.class));
            handler.postDelayed(this::refresh, 300);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Izinkan 'Tampil di atas aplikasi lain' dulu", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        Intent i = new Intent(this, FloatPanel.class);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(i);
        } else {
            startService(i);
        }
        handler.postDelayed(this::refresh, 400);
    }

    private void refresh() {
        boolean avail = ShizukuBridge.isAvailable();
        boolean perm = avail && ShizukuBridge.hasPermission();
        shizukuStatus.setText(avail ? "Shizuku terdeteksi" : "Shizuku tidak terdeteksi");
        shizukuStatus.setTextColor(avail ? Ui.OK : Ui.BAD);
        permStatus.setText(!avail ? "Pasang dan jalankan Shizuku terlebih dulu"
                : (perm ? "Izin sudah diberikan" : "Izin belum diberikan"));
        ResCmd.Native n = ResCmd.nativeMetrics(this);
        nativeText.setText(n.w + " x " + n.h + "  @ " + n.dpi + " dpi");
        boolean on = FloatPanel.running;
        panelBtn.setText(on ? "Matikan panel" : "Nyalakan panel");
        panelBtn.setTextColor(on ? Ui.TX : Ui.DARK);
        panelBtn.setBackground(on ? Ui.box(this, 0x1AFFFFFF, 14, Ui.LINE) : Ui.grad(this, 14));
    }
}
