package com.demo.resctrl;

import android.content.pm.PackageManager;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;

public class ShizukuBridge {
    public interface PermCb {
        void result(boolean granted);
    }

    private static Object listenerRef;

    public static boolean isAvailable() {
        try {
            Class<?> shizuku = Class.forName("rikka.shizuku.Shizuku");
            Method ping = shizuku.getMethod("pingBinder");
            return (boolean) ping.invoke(null);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean hasPermission() {
        try {
            Class<?> shizuku = Class.forName("rikka.shizuku.Shizuku");
            Method m = shizuku.getMethod("checkSelfPermission");
            int code = (int) m.invoke(null);
            return code == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void requestPermission(final int code, final PermCb cb) {
        try {
            Class<?> shizuku = Class.forName("rikka.shizuku.Shizuku");
            Class<?> listenerIface = Class.forName("rikka.shizuku.Shizuku$OnRequestPermissionResultListener");
            Object listener = java.lang.reflect.Proxy.newProxyInstance(
                    listenerIface.getClassLoader(), new Class<?>[]{listenerIface}, (proxy, method, args) -> {
                        if (method.getName().equals("onRequestPermissionResult")) {
                            int reqCode = (int) args[0];
                            int grant = (int) args[1];
                            if (reqCode == code) {
                                Method rm = shizuku.getMethod("removeRequestPermissionResultListener", listenerIface);
                                rm.invoke(null, listenerRef);
                                cb.result(grant == PackageManager.PERMISSION_GRANTED);
                            }
                        }
                        return null;
                    });
            listenerRef = listener;
            Method add = shizuku.getMethod("addRequestPermissionResultListener", listenerIface);
            add.invoke(null, listener);
            Method req = shizuku.getMethod("requestPermission", int.class);
            req.invoke(null, code);
        } catch (Throwable t) {
            cb.result(false);
        }
    }

    public static ResCmd.Result run(String cmd) {
        ResCmd.Result r = new ResCmd.Result();
        try {
            Class<?> shizuku = Class.forName("rikka.shizuku.Shizuku");
            Method np = shizuku.getMethod("newProcess", String[].class, String[].class, String.class);
            Object process = np.invoke(null, (Object) new String[]{"sh", "-c", cmd}, null, null);
            Method getOut = process.getClass().getMethod("getOutputStream");
            Method getIn = process.getClass().getMethod("getInputStream");
            Method getErr = process.getClass().getMethod("getErrorStream");
            Method waitFor = process.getClass().getMethod("waitFor");
            Object outStream = getOut.invoke(process);
            ((java.io.OutputStream) outStream).close();
            InputStream in = (InputStream) getIn.invoke(process);
            InputStream err = (InputStream) getErr.invoke(process);
            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(new InputStreamReader(in));
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
            BufferedReader be = new BufferedReader(new InputStreamReader(err));
            while ((line = be.readLine()) != null) {
                sb.append(line).append("\n");
            }
            int code = (int) waitFor.invoke(process);
            r.ok = code == 0;
            r.out = sb.toString().trim();
        } catch (Throwable t) {
            r.ok = false;
            r.out = "Shizuku gagal: " + t.getClass().getSimpleName()
                    + (t.getMessage() != null ? (" - " + t.getMessage()) : "");
        }
        return r;
    }
}
