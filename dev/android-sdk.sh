#!/usr/bin/env bash
# Android SDK for building the app. The network must allow dl.google.com.
#   dev/android-sdk.sh            installs into /opt/android-sdk (or $ANDROID_SDK) and writes android/local.properties
set -euo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SDK="${ANDROID_SDK:-/opt/android-sdk}"
TOOLS="$SDK/cmdline-tools/latest/bin"

if ! command -v java >/dev/null || ! command -v unzip >/dev/null; then
  apt-get update -qq
  DEBIAN_FRONTEND=noninteractive apt-get install -y -qq openjdk-21-jdk-headless unzip >/dev/null
fi

if [ ! -x "$TOOLS/sdkmanager" ]; then
  echo "==> command-line tools"
  tmp=$(mktemp -d)
  curl -fsSL -o "$tmp/tools.zip" https://dl.google.com/android/repository/commandlinetools-linux-17093898_latest.zip
  unzip -q "$tmp/tools.zip" -d "$tmp"
  mkdir -p "$SDK/cmdline-tools"
  rm -rf "$SDK/cmdline-tools/latest"
  mv "$tmp/cmdline-tools" "$SDK/cmdline-tools/latest"
  rm -rf "$tmp"
fi

echo "==> licenses and packages"
yes | "$TOOLS/sdkmanager" --sdk_root="$SDK" --licenses >/dev/null 2>&1 || true
"$TOOLS/sdkmanager" --sdk_root="$SDK" "platform-tools" "platforms;android-37.2" "build-tools;37.0.0" >/dev/null

echo "sdk.dir=$SDK" >"$REPO/android/local.properties"
echo "==> ready: $SDK"
