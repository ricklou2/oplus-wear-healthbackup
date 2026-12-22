# Reference Applications

**Languages:** [English](#english) · [简体中文](#简体中文) · [繁體中文](#繁體中文)

---

# English

This directory holds the **factory scoped applications** extracted from the test device — the hook targets and analysis references of this tool. The copyright belongs to the original owners. They are for principle study and reverse analysis only; do not redistribute them or use them for any other purpose.

## Application list and versions

| File | Package | Version name | Version code | Device path |
|---|---|---|---|---|
| HeyHealthService.apk | com.heytap.wearable.health | 4.0.1_27cfe14_260130 | 40001 | /system/app/HeyHealthService/HeyHealthService.apk |

## Correspondence with the tool's features

| Reference application | Related hooks |
|---|---|
| HeyHealthService.apk | Passphrase capture: `SQLiteDatabase.getBytes(char[])`, `Cipher.doFinal(byte[])`; the backup source of the database and configuration files |

## Extraction method

On a computer with the device connected and adb available, first query the install path:

```
adb shell pm path com.heytap.wearable.health
```

Confirm the version:

```
adb shell dumpsys package com.heytap.wearable.health
```

Then extract the APK:

```
adb pull /system/app/HeyHealthService/HeyHealthService.apk
```

> Note: the paths and versions above correspond to the test firmware **OPWWE231 A.190**. Paths or versions on other firmware may differ.

---

# 简体中文

本目录存放从测试设备提取的**原厂作用域应用**，即本工具的 hook 目标与分析参考。其版权归原所有者所有，仅用于原理学习与逆向分析，请勿传播或用于其他用途。

## 应用清单与版本

| 文件 | 包名 | 版本名 | 版本号 | 设备路径 |
|---|---|---|---|---|
| HeyHealthService.apk | com.heytap.wearable.health | 4.0.1_27cfe14_260130 | 40001 | /system/app/HeyHealthService/HeyHealthService.apk |

## 与工具功能的对应关系

| 参考应用 | 相关 hook |
|---|---|
| HeyHealthService.apk | 口令捕获：`SQLiteDatabase.getBytes(char[])`、`Cipher.doFinal(byte[])`；数据库与配置文件的备份来源 |

## 提取方法

在已连接设备、可用 adb 的电脑上，先查询安装路径：

```
adb shell pm path com.heytap.wearable.health
```

确认版本：

```
adb shell dumpsys package com.heytap.wearable.health
```

再提取 APK：

```
adb pull /system/app/HeyHealthService/HeyHealthService.apk
```

> 注意：以上路径与版本对应测试固件 **OPWWE231 A.190**。其他固件路径或版本可能不同。

---

# 繁體中文

本目錄存放從測試裝置提取的**原廠作用域應用**，即本工具的 hook 目標與分析參考。其版權歸原所有者所有，僅用於原理學習與逆向分析，請勿傳播或用於其他用途。

## 應用清單與版本

| 檔案 | 包名 | 版本名 | 版本號 | 裝置路徑 |
|---|---|---|---|---|
| HeyHealthService.apk | com.heytap.wearable.health | 4.0.1_27cfe14_260130 | 40001 | /system/app/HeyHealthService/HeyHealthService.apk |

## 與工具功能的對應關係

| 參考應用 | 相關 hook |
|---|---|
| HeyHealthService.apk | 口令捕獲：`SQLiteDatabase.getBytes(char[])`、`Cipher.doFinal(byte[])`；資料庫與配置檔案的備份來源 |

## 提取方法

在已連線裝置、可用 adb 的電腦上，先查詢安裝路徑：

```
adb shell pm path com.heytap.wearable.health
```

確認版本：

```
adb shell dumpsys package com.heytap.wearable.health
```

再提取 APK：

```
adb pull /system/app/HeyHealthService/HeyHealthService.apk
```

> 注意：以上路徑與版本對應測試韌體 **OPWWE231 A.190**。其他韌體路徑或版本可能不同。
