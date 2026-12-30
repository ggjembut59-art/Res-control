package com.demo.resctrl;

import android.content.Context;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;

public class ResCmd {
    public static class Native {
        public int w, h, dpi;
    }

    public static Native nativeMetrics(Context c) {
        Native n = new Native();
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        DisplayMetrics dm = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        n.w = dm.widthPixels;
        n.h = dm.heightPixels;
        n.dpi = dm.densityDpi;
        return n;
    }

    public static class Result {
        public boolean ok;
        public String out;
    }

    public static Result run(String... cmds) {
        Result r = new Result();
        StringBuilder sb = new StringBuilder();
        try {
            Process p = Runtime.getRuntime().exec("sh");
            OutputStream os = p.getOutputStream();
            for (String c : cmds) {
                os.write((c + "\n").getBytes());
            }
            os.write("exit\n".getBytes());
            os.flush();
            os.close();
            InputStream is = p.getInputStream();
            BufferedReader br = new BufferedReader(new InputStreamReader(is));
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
            InputStream es = p.getErrorStream();
            BufferedReader eb = new BufferedReader(new InputStreamReader(es));
            while ((line = eb.readLine()) != null) {
                sb.append(line).append("\n");
            }
            int code = p.waitFor();
            r.ok = code == 0;
        } catch (Exception e) {
            sb.append("Gagal: ").append(e.getMessage());
            r.ok = false;
        }
        r.out = sb.toString().trim();
        return r;
    }

    public static Result setSize(int w, int h) {
        return run("wm size " + w + "x" + h);
    }

    public static Result setDensity(int dpi) {
        return run("wm density " + dpi);
    }

    public static Result resetSize() {
        return run("wm size reset");
    }

    public static Result resetDensity() {
        return run("wm density reset");
    }

    public static ArrayList<int[]> commonPresets(int nw, int nh) {
        ArrayList<int[]> out = new ArrayList<>();
        int[][] ratios = {{720, 1600}, {900, 2000}, {1080, 2400}, {nw, nh}};
        for (int[] r : ratios) {
            boolean dup = false;
            for (int[] e : out) {
                if (e[0] == r[0] && e[1] == r[1]) {
                    dup = true;
                }
            }
            if (!dup) {
                out.add(r);
            }
        }
        return out;
    }
}
