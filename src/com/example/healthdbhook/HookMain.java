package com.example.healthdbhook;

import android.content.Context;
import android.content.Intent;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 精简版 Hook 入口：
 *  - 只 hook 主包 com.heytap.wearable.health
 *  - 只捕获 SQLCipher 数据库口令
 *  - 抓到后写 files/db_pass.txt 并发本地广播给 GUI
 *  - 不再写 hook_status.txt，不再抓取健康数据 Bean
 */
public class HookMain implements IXposedHookLoadPackage {

    private static final String MAIN_PKG = "com.heytap.wearable.health";
    private static final String BROADCAST_ACTION = "com.example.healthdbhook.PASS_CAPTURED";

    private static String capturedPass = null;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!MAIN_PKG.equals(lpparam.packageName)) {
            return;
        }

        // 1) SQLCipher 直接传 char[] 口令
        try {
            XposedHelpers.findAndHookMethod(
                    "net.sqlcipher.database.SQLiteDatabase", lpparam.classLoader,
                    "getBytes", char[].class, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            char[] chars = (char[]) param.args[0];
                            if (chars == null || chars.length == 0) return;
                            String s = new String(chars);
                            onPassphraseCaptured(s, lpparam.classLoader);
                        }
                    });
        } catch (Throwable t) {}

        // 2) AndroidKeyStore AES-GCM 解出的口令（以 db_key 结尾）
        try {
            XposedHelpers.findAndHookMethod(
                    "javax.crypto.Cipher", lpparam.classLoader,
                    "doFinal", byte[].class, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Object r = param.getResult();
                            if (r instanceof byte[]) {
                                String s = new String((byte[]) r, StandardCharsets.UTF_8);
                                if (s.endsWith("db_key")) {
                                    onPassphraseCaptured(s, lpparam.classLoader);
                                }
                            }
                        }
                    });
        } catch (Throwable t) {}
    }

    private static void onPassphraseCaptured(String pass, ClassLoader cl) {
        if (pass == null || pass.length() == 0) return;
        if (pass.equals(capturedPass)) return;
        capturedPass = pass;

        writePassFile(pass);
        sendBroadcast(pass, cl);
    }

    /** 写 /data/data/com.heytap.wearable.health/files/db_pass.txt */
    private static void writePassFile(String pass) {
        try {
            File f = new File("/data/data/" + MAIN_PKG + "/files/db_pass.txt");
            f.getParentFile().mkdirs();
            FileOutputStream fos = new FileOutputStream(f, false);
            fos.write((pass + "\n").getBytes(StandardCharsets.UTF_8));
            fos.close();
        } catch (Throwable ignored) {}
    }

    private static void sendBroadcast(String pass, ClassLoader cl) {
        try {
            Object app = XposedHelpers.callStaticMethod(
                    XposedHelpers.findClass("android.app.ActivityThread", cl),
                    "currentApplication");
            if (app instanceof Context) {
                Intent i = new Intent(BROADCAST_ACTION);
                i.setPackage("com.example.healthdbhook");
                i.putExtra("passphrase", pass);
                i.putExtra("time", System.currentTimeMillis());
                ((Context) app).sendBroadcast(i);
            }
        } catch (Throwable t) {}
    }
}
