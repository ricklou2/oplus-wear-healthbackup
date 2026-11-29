#!/bin/bash
# 运动健康导出 - Xposed 模块构建脚本（精简版 v7.0-lite）
# 用法: ./build.sh

set -e

# ===== 配置（按本机环境）=====
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
JAVA_HOME="${JAVA_HOME:-$SCRIPT_DIR/tools/jdk-17.0.12+7}"
ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
BUILD_TOOLS="${ANDROID_HOME}/build-tools/36.1.0"
PLATFORM="${ANDROID_HOME}/platforms/android-36/android.jar"
KEYSTORE="${KEYSTORE:-$SCRIPT_DIR/build/debug.keystore}"
KS_PASS="${KS_PASS:-android}"
# ============================

export PATH="${JAVA_HOME}/bin:${BUILD_TOOLS}:$PATH"

cd "$SCRIPT_DIR"

echo "==> 清理旧构建"
rm -rf build/classes build/dex build/gen build/res.zip
mkdir -p build/classes build/dex build/gen

echo "==> 编译资源"
aapt2 compile --dir res -o build/res.zip

echo "==> 链接资源并生成 R.java"
aapt2 link -o build/unsigned.apk \
    --manifest AndroidManifest.xml \
    -I "$PLATFORM" \
    -R build/res.zip \
    --auto-add-overlay \
    --java build/gen \
    --min-sdk-version 26 --target-sdk-version 34

echo "==> 编译 Java 源码"
javac --release 8 -cp "$PLATFORM:lib/api-82.jar:lib/sqlcipher.jar:lib/androidx-sqlite.jar:lib/androidx-sqlite-framework.jar" -d build/classes \
    build/gen/com/example/healthdbhook/R.java \
    src/com/example/healthdbhook/*.java

echo "==> Dex 转换"
d8 --release --lib "$PLATFORM" --classpath lib/api-82.jar \
    --min-api 26 --output build/dex \
    build/classes/com/example/healthdbhook/*.class \
    lib/sqlcipher.jar \
    lib/androidx-sqlite.jar \
    lib/androidx-sqlite-framework.jar

echo "==> 打包 APK"
cp build/unsigned.apk build/module.apk
zip -qr build/module.apk assets/
zip -qj build/module.apk build/dex/classes.dex

echo "==> 打包 SQLCipher native 库"
for arch in arm64-v8a armeabi-v7a x86 x86_64; do
    if [ -f "lib/$arch/libsqlcipher.so" ]; then
        mkdir -p build/native/lib/$arch
        cp "lib/$arch/libsqlcipher.so" "build/native/lib/$arch/"
    fi
done
if [ -d build/native/lib ]; then
    (cd build/native && zip -qr ../module.apk lib/)
fi

echo "==> 对齐并签名"
zipalign -f 4 build/module.apk build/aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" \
    --key-pass "pass:$KS_PASS" \
    --out build/运动健康导出-lite.apk build/aligned.apk

echo "==> 验证"
apksigner verify build/运动健康导出-lite.apk
aapt2 dump badging build/运动健康导出-lite.apk | head -3

echo ""
echo "✅ 构建完成: build/运动健康导出-lite.apk"
