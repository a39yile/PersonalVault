#!/bin/sh
# XopProtector 加固一键脚本（Personal Vault / io.github.a39yile.keysggg）
# 用法: sh scripts/harden.sh <输入APK> <输出APK绝对路径>
#
# 引擎目录 /sdcard/01/xop-engine 已含跨平台 packer jar（打了 --allow-compose-strip 补丁）
# 与 4 ABI 壳产物，无需重新下载 104MB 官方包、无需跑 NDK 构建。
# 可用 XOP_ENGINE 环境变量覆盖引擎目录。
set -e

IN="$1"
OUT="$2"
if [ -z "$IN" ] || [ -z "$OUT" ]; then
  echo "用法: sh harden.sh <in.apk> <out.apk 绝对路径>"
  exit 1
fi

ENGINE=${XOP_ENGINE:-/var/minis/mounts/01/xop-engine}
JAVA=/usr/lib/jvm/java-17-openjdk/bin/java
REPO=$(cd "$(dirname "$0")/.." && pwd)

# ---------- 签名：与 Gradle 构建同一把 Istaroth 密钥 ----------
storeFile=keystore/Istaroth.jks
storePassword=Istaroth
keyAlias=istaroth
keyPassword=Istaroth
if [ -f "$REPO/keystore.properties" ]; then
  . "$REPO/keystore.properties"
fi
KS="$REPO/$storeFile"
if [ ! -f "$KS" ]; then
  echo "找不到签名密钥库: $KS"
  exit 1
fi

# 注意：
#  -o 必须带目录成分（工具 bug：裸文件名会在最后一步 getParentFile() NPE）
#  必须给 --keystore（未签名输入没有 Signing Block，取证书指纹会抛异常）
#  用 Istaroth 密钥重签 → 与 Gradle 产物同一证书，覆盖安装不会有签名冲突
#  --no-protect-so：本项目无自研 native，保护 ML Kit 的 so 只有风险没收益
#  --allow-compose-strip：绕过 Compose fragile 保护，否则业务 DEX 原样留明文（等于没加固）
"$JAVA" -jar "$ENGINE/protector-packer-0.8.6.jar" "$IN" -o "$OUT" \
  --shell-dir "$ENGINE/shell-files" \
  --profile aggressive \
  --hollow-prefix Lio/github/a39yile/keysggg/ \
  --allow-compose-strip \
  --no-protect-so \
  --keystore "$KS" \
  --alias "$keyAlias" --storepass "$storePassword" --keypass "$keyPassword"

echo
echo "=== 校验：明文 DEX 中业务类定义应为 0 ==="
T=$(mktemp -d /tmp/dexcheck.XXXXXX)
unzip -o -q "$OUT" "classes*.dex" -d "$T"
cd "$T"
python3 "$REPO/scripts/dexcheck.py" Lio/github/a39yile/keysggg/

echo
echo "=== 校验：加固后签名仍为 Istaroth ==="
"$JAVA" -jar /opt/android-sdk/build-tools/37.0.0/lib/apksigner.jar verify --print-certs "$OUT" \
  | head -4
