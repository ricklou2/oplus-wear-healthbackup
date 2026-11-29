package com.example.healthdbhook;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.AssetManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import net.sqlcipher.Cursor;
import net.sqlcipher.database.SQLiteDatabase;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {

    /** Hook 端写的口令文件（由 HookMain 写在健康 App 私有目录里） */
    private static final String PASS_PATH =
            "/data/data/com.heytap.wearable.health/files/db_pass.txt";
    private static final String BROADCAST_ACTION = "com.example.healthdbhook.PASS_CAPTURED";
    private static final long REFRESH_INTERVAL = 3000;

    private static final String SOURCE_DIR = "/data/user_de/0/com.heytap.wearable.health";
    private static final String BACKUP_BASE = "/storage/emulated/0/healthbackup";
    private static final String KEY_FILE = BACKUP_BASE + "/db_key.txt";
    private static final String DB_DIR = SOURCE_DIR + "/databases";
    private static final String PREFS_DIR = SOURCE_DIR + "/shared_prefs";

    private TextView statusView;
    private TextView passView;
    private TextView infoView;
    private Button copyBtn;
    private Button refreshBtn;
    private Button exportBtn;
    private Button forceStopBtn;

    private Handler handler;
    private Runnable refreshRunnable;
    private BroadcastReceiver receiver;
    private boolean rootAvailable = false;
    private String lastSavedKey = null;
    private boolean sqlCipherLoaded = false;
    private String decryptError = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);
        } catch (Throwable t) {
            TextView tv = new TextView(this);
            tv.setText("布局加载失败: " + t.getMessage());
            tv.setPadding(20, 20, 20, 20);
            setContentView(tv);
            return;
        }
        try {
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

            statusView = findViewById(R.id.status);
            passView = findViewById(R.id.pass);
            infoView = findViewById(R.id.info);
            copyBtn = findViewById(R.id.copy);
            refreshBtn = findViewById(R.id.refresh);
            exportBtn = findViewById(R.id.export);
            forceStopBtn = findViewById(R.id.force_stop);

            copyBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String p = passView.getText().toString();
                    if (p == null || p.length() < 10) {
                        Toast.makeText(MainActivity.this, "暂无口令", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("db_pass", p));
                    Toast.makeText(MainActivity.this, "已复制口令", Toast.LENGTH_SHORT).show();
                }
            });

            refreshBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    refresh();
                }
            });

            exportBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    doExport();
                }
            });

            forceStopBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    doForceStop();
                }
            });

            receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    String p = intent.getStringExtra("passphrase");
                    if (p != null && p.length() > 0) {
                        passView.setText(p);
                        statusView.setText("● 已捕获口令（实时）");
                        statusView.setTextColor(0xFF00E676);
                        infoView.setText("通过广播实时接收，密钥已保存到 healthbackup/db_key.txt");
                        copyBtn.setEnabled(true);
                        saveKeyFile(p);
                    }
                }
            };

            handler = new Handler(Looper.getMainLooper());
            refreshRunnable = new Runnable() {
                @Override
                public void run() {
                    refresh();
                    handler.postDelayed(this, REFRESH_INTERVAL);
                }
            };
        } catch (Throwable t) {
            if (infoView != null) {
                infoView.setText("初始化出错: " + t.getMessage());
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            IntentFilter filter = new IntentFilter(BROADCAST_ACTION);
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                registerReceiver(receiver, filter);
            }
        } catch (Exception e) {
            // 忽略广播注册失败，轮询仍可用
        }
        handler.post(refreshRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refreshRunnable);
        try { unregisterReceiver(receiver); } catch (Exception ignored) {}
    }

    private void refresh() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                rootAvailable = checkRoot();
                final String pass = rootAvailable ? readPassFromFile() : null;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        updateUI(pass);
                    }
                });
            }
        }).start();
    }

    /** 独立 root 检测：su -c id 是否返回 uid=0 */
    private boolean checkRoot() {
        String out = runSu("id");
        return out != null && out.contains("uid=0");
    }

    /** 读 Hook 端写的 db_pass.txt，trim 后返回；文件不存在/为空返回 null */
    private String readPassFromFile() {
        String content = runSu("cat '" + PASS_PATH + "' 2>/dev/null");
        if (content == null) return null;
        String s = content.trim();
        return s.length() > 0 ? s : null;
    }

    private void updateUI(String pass) {
        if (!rootAvailable) {
            statusView.setText("● 需要 root 权限");
            statusView.setTextColor(0xFFFF5252);
            infoView.setText("请在 Magisk 中授权本应用，或保持此界面打开后打开健康App（广播接收）");
            copyBtn.setEnabled(false);
            passView.setText("— — —");
            return;
        }

        if (pass == null || pass.length() < 10) {
            statusView.setText("● 等待捕获口令");
            statusView.setTextColor(0xFFFFB300);
            infoView.setText("请确认 LSPosed 已启用模块并勾选作用域，\n然后打开健康App触发数据库解密");
            copyBtn.setEnabled(false);
            passView.setText("— — —");
            return;
        }

        statusView.setText("● 已捕获口令");
        statusView.setTextColor(0xFF00E676);
        passView.setText(pass);
        infoView.setText("密钥已保存：healthbackup/db_key.txt");
        copyBtn.setEnabled(true);
        saveKeyFile(pass);
    }

    private void saveKeyFile(final String pass) {
        if (pass == null || pass.equals(lastSavedKey)) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                runSu("mkdir -p '" + BACKUP_BASE + "'");
                runSu("printf '%s\\n' '" + pass + "' > '" + KEY_FILE + "'");
                lastSavedKey = pass;
            }
        }).start();
    }

    // ================================================================
    //  一键导出备份（解密 + CSV + 设备信息 + 配置 + 文档）
    // ================================================================

    private void doExport() {
        exportBtn.setEnabled(false);
        exportBtn.setText("导出中…");
        final String currentPass = passView.getText().toString();

        new Thread(new Runnable() {
            @Override
            public void run() {
                String date = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
                String sdcardDir = BACKUP_BASE + "/" + date;
                String zipPath = BACKUP_BASE + "/" + date + ".zip";

                File tempDir = new File(getFilesDir(), "export_temp");
                File zipWorkDir = new File(getCacheDir(), "zip_work_" + date);

                boolean ok = false;
                String msg = "";

                try {
                    setStatus("步骤1/12：准备临时目录…");
                    runSu("rm -rf '" + tempDir.getAbsolutePath() + "'");
                    tempDir.mkdirs();
                    if (!tempDir.isDirectory()) {
                        msg = "创建临时目录失败";
                        return;
                    }

                    setStatus("步骤2/12：复制数据库文件…");
                    runSu("cp -r '" + DB_DIR + "/.' '" + tempDir.getAbsolutePath() + "/'");
                    runSu("chmod -R 777 '" + tempDir.getAbsolutePath() + "'");
                    File[] dbFiles = tempDir.listFiles();
                    int dbCount = 0;
                    if (dbFiles != null) {
                        for (File f : dbFiles) {
                            if (f.getName().endsWith(".db")) dbCount++;
                        }
                    }
                    if (dbCount == 0) {
                        msg = "未找到数据库文件（" + DB_DIR + "）";
                        return;
                    }

                    setStatus("步骤3/12：解密数据库并导出 CSV…");
                    if (!sqlCipherLoaded) {
                        SQLiteDatabase.loadLibs(MainActivity.this);
                        sqlCipherLoaded = true;
                    }
                    String passphrase = extractPassphrase(currentPass);
                    if (passphrase == null) {
                        msg = "口令格式无效，需要 32 位 hex + db_key 结尾的 38 位口令";
                        return;
                    }
                    decryptError = "";
                    int csvCount = decryptAndExportCsv(tempDir, passphrase);
                    File[] remaining = tempDir.listFiles();
                    if (remaining != null) {
                        for (File f : remaining) {
                            String name = f.getName();
                            if (name.endsWith(".db") || name.contains(".db-")
                                    || name.endsWith(".journal") || name.endsWith(".wal")
                                    || name.endsWith(".shm")) {
                                f.delete();
                            }
                        }
                    }

                    setStatus("步骤4/12：采集设备信息…");
                    String propOutput = runSu("getprop");
                    if (propOutput != null) {
                        writeTextFile(new File(tempDir, "deviceinfo.txt"), propOutput);
                    }

                    setStatus("步骤5/12：保存密钥文件…");
                    writeTextFile(new File(tempDir, "db_key.txt"), passphrase);

                    setStatus("步骤6/12：复制配置文件…");
                    String[] xmlFiles = listFilesViaSu(PREFS_DIR);
                    for (String xmlName : xmlFiles) {
                        if (xmlName.endsWith(".xml")) {
                            runSu("cp '" + PREFS_DIR + "/" + xmlName + "' '"
                                    + tempDir.getAbsolutePath() + "/" + xmlName + "'");
                        }
                    }

                    setStatus("步骤7/12：复制说明文档…");
                    copyAssetToFile("readme.md", new File(tempDir, "readme.md"));

                    File[] finalFiles = tempDir.listFiles();
                    int fileCount = finalFiles != null ? finalFiles.length : 0;

                    setStatus("步骤9/12：创建 sdcard 备份目录…");
                    runSu("mkdir -p '" + sdcardDir + "'");

                    setStatus("步骤10/12：移动文件到 sdcard…");
                    runSu("cp -r '" + tempDir.getAbsolutePath() + "/.' '" + sdcardDir + "/'");
                    runSu("rm -rf '" + tempDir.getAbsolutePath() + "'");

                    setStatus("步骤11/12：压缩为 zip…");
                    runSu("rm -rf '" + zipWorkDir.getAbsolutePath() + "'");
                    zipWorkDir.mkdirs();
                    File zipSourceDir = new File(zipWorkDir, date);
                    zipSourceDir.mkdirs();
                    runSu("cp -r '" + sdcardDir + "/.' '" + zipSourceDir.getAbsolutePath() + "/'");
                    File tempZip = new File(zipWorkDir, date + ".zip");
                    boolean zipOk = zipDirectory(zipSourceDir, tempZip);
                    if (zipOk) {
                        runSu("cp '" + tempZip.getAbsolutePath() + "' '" + zipPath + "'");
                    }

                    setStatus("步骤12/12：清理临时文件…");
                    runSu("rm -rf '" + sdcardDir + "'");
                    runSu("rm -rf '" + zipWorkDir.getAbsolutePath() + "'");
                    runSu("rm -rf '" + tempDir.getAbsolutePath() + "'");

                    if (zipOk) {
                        String zipSize = formatFileSize(tempZip.length());
                        ok = true;
                        msg = "备份完成\n文件：" + zipPath
                                + "\nCSV 表数：" + csvCount
                                + "\n总文件数：" + fileCount
                                + "\n压缩包大小：" + zipSize;
                        if (csvCount == 0) {
                            msg += "\n\n⚠ 未生成任何 CSV！\n解密诊断：" + (decryptError.isEmpty() ? "未知错误" : decryptError)
                                    + "\n请确认：1)口令正确 2)运动健康已打开过触发解密 3)数据库文件完整";
                        }
                    } else {
                        msg = "压缩失败，但原始文件已在 sdcard 备份目录";
                    }
                } catch (Throwable t) {
                    msg = "导出异常：" + t.getMessage();
                    runSu("rm -rf '" + tempDir.getAbsolutePath() + "'");
                    runSu("rm -rf '" + zipWorkDir.getAbsolutePath() + "'");
                }

                final boolean finalOk = ok;
                final String finalMsg = msg;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        exportBtn.setEnabled(true);
                        exportBtn.setText("一键导出备份");
                        infoView.setText(finalMsg);
                        Toast.makeText(MainActivity.this,
                                finalOk ? "备份成功" : "备份失败", Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private void setStatus(final String text) {
        runOnUiThread(new Runnable() {
            @Override public void run() { infoView.setText(text); }
        });
    }

    private String extractPassphrase(String text) {
        if (text == null) return null;
        text = text.trim();
        if (text.matches("^[0-9a-fA-F]{32}db_key$")) return text;
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("([0-9a-fA-F]{32}db_key)");
        java.util.regex.Matcher m = p.matcher(text);
        if (m.find()) return m.group(1);
        return null;
    }

    private int decryptAndExportCsv(File dir, String passphrase) {
        int totalCsv = 0;
        File[] files = dir.listFiles();
        if (files == null) return 0;
        for (File dbFile : files) {
            if (!dbFile.getName().endsWith(".db")) continue;
            SQLiteDatabase db = null;
            try {
                db = SQLiteDatabase.openOrCreateDatabase(dbFile.getAbsolutePath(), passphrase, null);
                Cursor tc = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_metadata' AND name != 'room_master_table'", null);
                List<String> tables = new ArrayList<>();
                while (tc.moveToNext()) {
                    tables.add(tc.getString(0));
                }
                tc.close();

                for (String table : tables) {
                    try {
                        Cursor dc = db.rawQuery("SELECT * FROM \"" + table.replace("\"", "\"\"") + "\"", null);
                        if (dc.getCount() <= 0) {
                            dc.close();
                            continue;
                        }
                        String[] cols = dc.getColumnNames();
                        File csvFile = new File(dir, table + ".csv");
                        BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(csvFile), "UTF-8"));
                        StringBuilder header = new StringBuilder();
                        for (int i = 0; i < cols.length; i++) {
                            if (i > 0) header.append(",");
                            header.append(csvEscape(cols[i]));
                        }
                        bw.write(header.toString());
                        bw.newLine();
                        while (dc.moveToNext()) {
                            StringBuilder row = new StringBuilder();
                            for (int i = 0; i < cols.length; i++) {
                                if (i > 0) row.append(",");
                                row.append(csvEscape(getColumnValue(dc, i)));
                            }
                            bw.write(row.toString());
                            bw.newLine();
                        }
                        dc.close();
                        bw.close();
                        totalCsv++;
                    } catch (Exception e) {
                        if (decryptError.isEmpty()) {
                            decryptError = "表[" + table + "]导出失败: " + e.getMessage();
                        }
                    }
                }
            } catch (Throwable t) {
                decryptError = "数据库[" + dbFile.getName() + "]解密失败: " + t.getMessage()
                        + " (文件大小:" + dbFile.length() + "字节, 可读:" + dbFile.canRead() + ")";
            } finally {
                if (db != null) {
                    try { db.close(); } catch (Exception ignored) {}
                }
            }
        }
        return totalCsv;
    }

    private String getColumnValue(Cursor c, int index) {
        try {
            int type = c.getType(index);
            switch (type) {
                case Cursor.FIELD_TYPE_NULL: return "";
                case Cursor.FIELD_TYPE_INTEGER: return String.valueOf(c.getLong(index));
                case Cursor.FIELD_TYPE_FLOAT: return String.valueOf(c.getDouble(index));
                case Cursor.FIELD_TYPE_STRING: return c.getString(index);
                case Cursor.FIELD_TYPE_BLOB:
                    byte[] blob = c.getBlob(index);
                    if (blob == null) return "";
                    StringBuilder sb = new StringBuilder();
                    for (byte b : blob) sb.append(String.format("%02x", b & 0xff));
                    return sb.toString();
                default: return "";
            }
        } catch (Exception e) {
            return "";
        }
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String[] listFilesViaSu(String dirPath) {
        String out = runSu("ls -1 '" + dirPath + "' 2>/dev/null");
        if (out == null || out.isEmpty()) return new String[0];
        return out.split("\\n");
    }

    private void writeTextFile(File file, String content) {
        try {
            BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), "UTF-8"));
            bw.write(content);
            bw.close();
        } catch (IOException ignored) {}
    }

    private void copyAssetToFile(String assetName, File dest) {
        InputStream is = null;
        FileOutputStream fos = null;
        try {
            AssetManager am = getAssets();
            is = am.open(assetName);
            fos = new FileOutputStream(dest);
            byte[] buffer = new byte[8192];
            int len;
            while ((len = is.read(buffer)) > 0) {
                fos.write(buffer, 0, len);
            }
        } catch (IOException ignored) {
        } finally {
            try { if (is != null) is.close(); } catch (IOException ignored) {}
            try { if (fos != null) fos.close(); } catch (IOException ignored) {}
        }
    }

    private boolean zipDirectory(File sourceDir, File zipFile) {
        FileOutputStream fos = null;
        ZipOutputStream zos = null;
        try {
            fos = new FileOutputStream(zipFile);
            zos = new ZipOutputStream(fos);
            addDirToZip(sourceDir, sourceDir.getName(), zos);
            zos.close();
            fos.close();
            return true;
        } catch (Exception e) {
            try { if (zos != null) zos.close(); } catch (IOException ignored) {}
            try { if (fos != null) fos.close(); } catch (IOException ignored) {}
            return false;
        }
    }

    private void addDirToZip(File dir, String basePath, ZipOutputStream zos) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) return;
        byte[] buffer = new byte[8192];
        for (File file : files) {
            if (file.isDirectory()) {
                addDirToZip(file, basePath + "/" + file.getName(), zos);
            } else {
                ZipEntry entry = new ZipEntry(basePath + "/" + file.getName());
                zos.putNextEntry(entry);
                FileInputStream fis = new FileInputStream(file);
                int len;
                while ((len = fis.read(buffer)) > 0) {
                    zos.write(buffer, 0, len);
                }
                fis.close();
                zos.closeEntry();
            }
        }
    }

    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024f);
        if (bytes < 1024 * 1024 * 1024) return String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024));
        return String.format(Locale.US, "%.2f GB", bytes / (1024f * 1024 * 1024));
    }

    // ================================================================
    //  强行停止运动健康
    // ================================================================

    private void doForceStop() {
        forceStopBtn.setEnabled(false);
        forceStopBtn.setText("停止中…");
        infoView.setText("正在通过 root 停止运动健康…");

        new Thread(new Runnable() {
            @Override
            public void run() {
                int code = runSuCode("am force-stop com.heytap.wearable.health");
                final boolean ok = (code == 0);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        forceStopBtn.setEnabled(true);
                        forceStopBtn.setText("强行停止运动健康");
                        if (ok) {
                            infoView.setText("已强行停止运动健康\n重新打开健康App可重新捕获口令");
                            statusView.setText("○ 健康App已停止");
                            statusView.setTextColor(0xFF888888);
                            Toast.makeText(MainActivity.this, "已停止运动健康", Toast.LENGTH_SHORT).show();
                        } else {
                            infoView.setText("停止失败，请确认已授予 root 权限");
                        }
                    }
                });
            }
        }).start();
    }

    // ================================================================
    //  root 工具方法
    // ================================================================

    private static int runSuCode(String cmd) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
            p.waitFor();
            return p.exitValue();
        } catch (Exception e) {
            return -1;
        }
    }

    private static String runSu(String cmd) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append("\n");
            }
            p.waitFor();
            if (p.exitValue() != 0) return null;
            return sb.toString().trim();
        } catch (Exception e) {
            return null;
        }
    }
}
