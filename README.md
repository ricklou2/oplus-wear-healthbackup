# Oplus Wear Health Backup

**Languages:** [English](#english) | [简体中文](#简体中文) | [繁體中文](#繁體中文)

---

## English

An Xposed tool for Wear OS watches that captures the **SQLCipher database passphrase** of the OPPO/HeyTap "Health" app, decrypts the database locally on the watch, and exports the health data to CSV backups in one tap. A single APK acts as both the settings application and the LSPosed module.

### Tested configuration

| Item | Value |
|---|---|
| Device | OnePlus Watch 2 Global (OPWWE231) |
| System | Wear OS 5.0 (Android 14, SDK 34) |
| Firmware | OPWWE231_11_A.190 |
| Root | Magisk |
| Hook framework | LSPosed (Zygisk) |
| Module package | com.example.healthdbhook |
| Version | v7.1-dark (versionCode 15) |

### Features

1. Shows the LSPosed injection status in real time.
2. Hooks the database decryption to capture the SQLCipher passphrase, with one-tap copy.
3. Saves the key automatically via root.
4. One-tap backup: copies the database over root, decrypts it locally with the bundled SQLCipher, exports every table to CSV, and packages the result with device info and the field-reference document.
5. Force-stops the Health app so passphrase capture can be retriggered.

### Artifact

| File | Size | MD5 |
|---|---:|---|
| release/healthbackup.apk | 6,132,859 B | `40a8fd96690c9ce8b9b867808f983de3` |

### Install

```bash
adb install release/healthbackup.apk
```

Enable the module in LSPosed (the scope is statically declared as the Health app), grant root, open the Health app to trigger decryption, then run the backup. Backups contain sensitive health data and GPS tracks — keep them private.

### Details and license

The full Chinese documentation, including the passphrase format and database field reference, is in [README.zh-CN.md](README.zh-CN.md). The reference app is listed in [reference/README.md](reference/README.md). Licensed under the MIT License — see [LICENSE](LICENSE). Terms: [DISCLAIMER.md](DISCLAIMER.md). For learning and research on your own device only.

---

## 简体中文

一款 Wear OS 手表的 Xposed 工具，捕获 OPPO/欢太「运动健康」App 的 **SQLCipher 数据库口令**，在手表本地解密并一键导出健康数据为 CSV 备份。单 APK 同时作为设置应用与 LSPosed 模块。

### 测试环境

| 项目 | 信息 |
|---|---|
| 设备 | OnePlus Watch 2 全球版（OPWWE231） |
| 系统 | Wear OS 5.0（Android 14，SDK 34） |
| 固件 | OPWWE231_11_A.190 |
| Root | Magisk |
| Hook 框架 | LSPosed（Zygisk） |
| 模块包名 | com.example.healthdbhook |
| 版本 | v7.1-dark（versionCode 15） |

### 功能

1. 实时显示 LSPosed 注入状态；
2. Hook 数据库解密过程捕获 SQLCipher 口令，支持一键复制；
3. 捕获后通过 root 自动保存密钥；
4. 一键导出：root 拷贝数据库 → 内置 SQLCipher 本地解密 → 各表导出 CSV → 连同设备信息与字段文档打包；
5. 强行停止运动健康，便于重新触发口令捕获。

### 产物

| 文件 | 大小 | MD5 |
|---|---:|---|
| release/healthbackup.apk | 6,132,859 B | `40a8fd96690c9ce8b9b867808f983de3` |

### 安装

```bash
adb install release/healthbackup.apk
```

在 LSPosed 启用模块（作用域已静态声明为运动健康），授权 root，打开运动健康触发解密后执行备份。备份含敏感健康数据与 GPS 轨迹，务必保密。

### 详情与许可证

完整中文文档（含口令格式与数据库字段对照）见 [README.zh-CN.md](README.zh-CN.md)，参考应用见 [reference/README.md](reference/README.md)。采用 MIT 许可证，见 [LICENSE](LICENSE)；使用条款见 [DISCLAIMER.md](DISCLAIMER.md)。仅供在你自己的设备上学习研究。

---

## 繁體中文

一款 Wear OS 手錶的 Xposed 工具，擷取 OPPO/歡太「運動健康」App 的 **SQLCipher 資料庫口令**，在手錶本地解密並一鍵匯出健康資料為 CSV 備份。單一 APK 同時做為設定應用程式與 LSPosed 模組。

### 測試環境

| 項目 | 資訊 |
|---|---|
| 裝置 | OnePlus Watch 2 全球版（OPWWE231） |
| 系統 | Wear OS 5.0（Android 14，SDK 34） |
| 韌體 | OPWWE231_11_A.190 |
| Root | Magisk |
| Hook 框架 | LSPosed（Zygisk） |
| 模組套件 | com.example.healthdbhook |
| 版本 | v7.1-dark（versionCode 15） |

### 功能

1. 即時顯示 LSPosed 注入狀態；
2. Hook 資料庫解密過程擷取 SQLCipher 口令，支援一鍵複製；
3. 擷取後透過 root 自動儲存密鑰；
4. 一鍵備份：root 複製資料庫 → 內建 SQLCipher 本地解密 → 各資料表匯出 CSV → 連同裝置資訊與欄位文件打包；
5. 強制停止運動健康，便於重新觸發口令擷取。

### 產物

| 檔案 | 大小 | MD5 |
|---|---:|---|
| release/healthbackup.apk | 6,132,859 B | `40a8fd96690c9ce8b9b867808f983de3` |

### 安裝

```bash
adb install release/healthbackup.apk
```

在 LSPosed 啟用模組（作用域已靜態宣告為運動健康），授權 root，開啟運動健康觸發解密後執行備份。備份含敏感健康資料與 GPS 軌跡，務必保密。

### 詳情與授權

完整中文文件（含口令格式與資料庫欄位對照）見 [README.zh-CN.md](README.zh-CN.md)，參考應用程式見 [reference/README.md](reference/README.md)。採用 MIT 授權條款，見 [LICENSE](LICENSE)；使用條款見 [DISCLAIMER.md](DISCLAIMER.md)。僅供在你自己的裝置上學習研究。

---

## Donate

**English:** If you would like to donate to me:

**简体中文：** 如果你想捐赠支持我：

**繁體中文：** 如果你想捐贈支持我：

- USDT (BEP20): `0xf411865df639a6c39ba628856c4b193a3f7779a0`
- USDT (TRC20): `TCcHxQaE9As3a2nUBPYXXgue4HsPeHot8s`
- USDT (ERC20): `0xf411865df639a6c39ba628856c4b193a3f7779a0`
- HKD (FPS): Bank `930 EPAYLINKS TECHNOLOGY CO., LIMITED`; Account `ricklou2@outlook.com`
