# 参考应用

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
