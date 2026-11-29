# OPlusWear HealthBackup（运动健康导出）

一个 Wear OS 手表的 Xposed 工具，用于捕获 OPPO/欢太「运动健康」App 的 **SQLCipher 数据库口令**，并在手表本地解密、一键导出健康数据为 CSV 备份。单 APK 同时作为设置应用与 LSPosed 模块。

> ⚠️ **重要提示**：本项目仅在 **OnePlus Watch 2 全球版（OPWWE231）、Wear OS 5.0、固件 A.190 以及特定参考应用版本**上测试通过，**仅供学习与研究底层原理，请勿直接在日常设备上使用**。完整声明见 [DISCLAIMER.md](DISCLAIMER.md)。

## 测试环境

| 项目 | 信息 |
|---|---|
| 设备 | OnePlus Watch 2 全球版（Global Version） |
| 型号 | OPWWE231 |
| 系统 | Wear OS 5.0（Android 14，SDK 34） |
| 固件 | OPWWE231_11_A.190（A.190） |
| Root | Magisk 30.7 |
| Hook 框架 | LSPosed（Zygisk） |
| 模块包名 | com.example.healthdbhook |
| 版本 | v7.1-dark（versionCode 15） |

参考应用（hook 目标）版本与提取方法见 [reference/README.md](reference/README.md)。

## 功能

1. **注入状态显示**：实时显示 LSPosed 注入状态（需要 root / 等待捕获口令 / 已捕获口令）；
2. **口令捕获与复制**：Hook 数据库解密过程，捕获 SQLCipher 口令，一键复制；
3. **密钥自动保存**：捕获后通过 root 写入 `/storage/emulated/0/healthbackup/db_key.txt`；
4. **一键导出备份**：root 拷贝数据库 → 本地 SQLCipher 解密 → 各表导出 CSV → 连同设备信息、配置、字段文档压缩为 `/storage/emulated/0/healthbackup/YYYYMMDD.zip`；
5. **强行停止运动健康**：`am force-stop com.heytap.wearable.health`，便于重新触发口令捕获。

## 工作原理

### 口令捕获（HookMain）

健康 App 打开数据库时，SQLCipher 口令经过两条路径，模块分别 Hook：

- `net.sqlcipher.database.SQLiteDatabase.getBytes(char[])`：直接传入的字符数组口令；
- `javax.crypto.Cipher.doFinal(byte[])`：AndroidKeyStore AES-GCM 解出的口令（结果以 `db_key` 结尾）。

抓到后去重，写入 `/data/data/com.heytap.wearable.health/files/db_pass.txt`，并向本模块发送本地广播，GUI 实时接收。

### 备份导出（MainActivity）

- GUI 通过 `su -c cat db_pass.txt` 轮询 + 广播双通道获取口令；
- root 拷贝 `/data/user_de/0/com.heytap.wearable.health/databases` 到临时目录；
- 用内置 SQLCipher（含四架构 native 库）以口令打开每个 `.db`，查询所有表并导出 UTF-8 CSV；
- 采集 `getprop` 设备信息、shared_prefs 配置、字段对照文档，统一压缩输出。

### 口令格式

`32 位 UUID（去横线） + "db_key"`，共 38 字符，例如：

```
d18dac93c78a4ec2816fcc34574e546bdb_key
```

## 目录结构

```
OplusWear-HealthBackup/
├── README.md                 # 项目说明（本文件）
├── DISCLAIMER.md             # 免责声明
├── .gitignore
├── build.sh                  # 手工构建脚本
├── AndroidManifest.xml       # Xposed 元数据 + 静态作用域
├── assets/
│   ├── xposed_init           # Xposed 入口类声明
│   └── readme.md             # 数据库字段对照表（备份时打进 zip）
├── lib/                      # SQLCipher Java 层 + 四架构 native 库 + 编译期 Xposed API
├── res/                      # 深色布局、图标、xposed_scope 数组
├── src/com/example/healthdbhook/
│   ├── HookMain.java         # Xposed 钩子：口令捕获
│   └── MainActivity.java     # GUI：状态、复制、导出、强停
├── release/
│   └── healthbackup.apk      # 预编译 APK
└── reference/
    ├── README.md
    └── HeyHealthService.apk  # 提取的作用域参考应用
```

## 安装与使用

1. 安装 `release/healthbackup.apk` 到手表；
2. LSPosed Manager 启用本模块，作用域已静态声明为 `com.heytap.wearable.health`，按提示确认；
3. 打开本应用并在 Magisk 授权 root；
4. 打开「运动健康」App 触发数据库解密，本应用捕获并显示口令；
5. 点击「一键导出备份」，完成后在 `/storage/emulated/0/healthbackup/` 取压缩包。

## 重新构建

无 Gradle 环境，使用 `build.sh` 手工链路（JDK 17 + Android build-tools 36.1.0 + android-36）。需自行准备 JDK、Android SDK 并调整脚本中的路径：

```
bash build.sh
```

产出 `build/运动健康导出-lite.apk`，并自动 `apksigner verify`、`aapt2 dump badging` 验证。

## 已知限制与风险

- Hook 依赖 SQLCipher 与健康 App 的具体实现，App 或固件更新后类名/方法可能变化，需重新反编译；
- 备份压缩包含完整健康数据、GPS 轨迹与设备序列号，务必妥善保管、勿外传；
- 导出过程在手表本地进行，数据量大时耗时较长；
- 本项目未在其他设备、固件或应用版本上测试，不保证兼容与稳定。

## 免责声明

本项目仅供学习研究，root 与系统注入存在风险，作者不对任何损失负责。完整声明见 [DISCLAIMER.md](DISCLAIMER.md)。
