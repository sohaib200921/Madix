#!/usr/bin/env bash
# يبني مثبّت Madix Nexus لويندوز 64 بت من لينكس (أو WSL):
#   release/MadixNexus-Setup-<الإصدار>.exe        المثبّت
#   windows/build/windows/MadixNexus-<الإصدار>-windows-x64.zip   نسخة محمولة بدون تثبيت
#   (خارج release/: حجمها فوق حد GitHub للملف الواحد، 100 MB)
# يحتاج: جافا 21، makensis، x86_64-w64-mingw32-gcc وwindres، unzip، curl، zip.
# خيارات Gradle الإضافية تمر كما هي، مثل: -Pmadix.server=https://example.com
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/.." && pwd)"
REPO="$(cd "$ROOT/.." && pwd)"
OUTDIR="$REPO/release"
WORK="$ROOT/build/windows"

# جافا المرفقة: Temurin 21 الرسمية لويندوز x64
JRE_TAG="jdk-21.0.13+9"
JRE_ZIP="OpenJDK21U-jre_x64_windows_hotspot_21.0.13_9.zip"
JRE_URL="https://github.com/adoptium/temurin21-binaries/releases/download/${JRE_TAG/+/%2B}/$JRE_ZIP"

need() { command -v "$1" >/dev/null || { echo "مطلوب: $1" >&2; exit 1; }; }
for t in makensis x86_64-w64-mingw32-gcc x86_64-w64-mingw32-windres unzip curl zip sha256sum; do need "$t"; done

VERSION="$(sed -nE 's/^version = "([0-9]+\.[0-9]+\.[0-9]+)"$/\1/p' "$ROOT/build.gradle.kts")"
[ -n "$VERSION" ] || { echo "تعذّر قراءة الإصدار من build.gradle.kts" >&2; exit 1; }
IFS=. read -r V1 V2 V3 <<<"$VERSION"
echo "Madix Nexus $VERSION"

# 1) ملفات التطبيق
(cd "$ROOT" && ./gradlew -q windowsApp -Pmadix.target=windows "$@")

# 2) جافا المرفقة مع التحقق من البصمة
mkdir -p "$WORK/cache"
if [ ! -f "$WORK/cache/$JRE_ZIP" ]; then
  curl -fsSL -o "$WORK/cache/$JRE_ZIP.part" "$JRE_URL"
  curl -fsSL -o "$WORK/cache/$JRE_ZIP.sha256.txt" "$JRE_URL.sha256.txt"
  mv "$WORK/cache/$JRE_ZIP.part" "$WORK/cache/$JRE_ZIP"
fi
(cd "$WORK/cache" && sha256sum -c "$JRE_ZIP.sha256.txt" >/dev/null) || {
  echo "بصمة جافا المحمّلة غير مطابقة" >&2; rm -f "$WORK/cache/$JRE_ZIP"; exit 1; }

# 3) المجلد النهائي
STAGE="$WORK/stage"
rm -rf "$STAGE" "$WORK/jre"
mkdir -p "$STAGE" "$WORK/jre"
cp -r "$WORK/app" "$STAGE/app"
unzip -q "$WORK/cache/$JRE_ZIP" -d "$WORK/jre"
mv "$WORK/jre/"*/ "$STAGE/runtime"
[ -f "$STAGE/runtime/bin/server/jvm.dll" ] || { echo "jvm.dll غير موجود في جافا المرفقة" >&2; exit 1; }
cp "$HERE/madix.ico" "$WORK/madix.ico"

# خيارات جافا (مثل jvmArgs في build.gradle.kts)
cat > "$STAGE/app/jvm.cfg" <<'EOF'
-Dfile.encoding=UTF-8
-Dstdout.encoding=UTF-8
-Dsun.java2d.d3d=true
-Xss4m
EOF

# 4) المشغّل: Madix Nexus.exe
L="$WORK/launcher"
rm -rf "$L" && mkdir -p "$L"
JAVA_INC="${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")}/include"
cp "$JAVA_INC/jni.h" "$L/"
cp "$HERE/launcher/jni_md.h" "$HERE/launcher/launcher.c" "$HERE/launcher/app.manifest" "$L/"
sed -e "s|@ICON@|madix.ico|" -e "s|@VERSION@|$VERSION|g" -e "s|@V1@|$V1|g" -e "s|@V2@|$V2|g" -e "s|@V3@|$V3|g" \
  "$HERE/launcher/app.rc.in" > "$L/app.rc"
cp "$HERE/madix.ico" "$L/"
(cd "$L" && x86_64-w64-mingw32-windres app.rc -O coff -o app.res \
  && x86_64-w64-mingw32-gcc -municode -mwindows -O2 -s -Wall -Wno-unused-parameter -I. \
       launcher.c app.res -o "Madix Nexus.exe" -lshell32 -static-libgcc)
cp "$L/Madix Nexus.exe" "$STAGE/"

# 5) المثبّت والنسخة المحمولة
mkdir -p "$OUTDIR"
SETUP="$OUTDIR/MadixNexus-Setup-$VERSION.exe"
PORTABLE="$WORK/MadixNexus-$VERSION-windows-x64.zip"
rm -f "$SETUP" "$PORTABLE"
makensis -V2 -DVERSION="$VERSION" -DSTAGE="$STAGE" -DOUT="$SETUP" "$HERE/installer.nsi"
rm -rf "$WORK/portable" && mkdir -p "$WORK/portable"
cp -r "$STAGE" "$WORK/portable/Madix Nexus"
(cd "$WORK/portable" && zip -qr -9 "$PORTABLE" "Madix Nexus")

ls -la "$SETUP" "$PORTABLE"
sha256sum "$SETUP" "$PORTABLE" | sed "s#  .*/#  #"
