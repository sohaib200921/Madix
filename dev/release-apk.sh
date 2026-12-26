#!/usr/bin/env bash
# Builds, signs and publishes the Android app file: release/Madix-Nexus-<version>.apk and its block in README.md.
#
#   MADIX_KEYSTORE_PASSWORD   environment variable set by the owner (never in a command, a file or a commit)
#   MADIX_KEY_PASSWORD        only when the key has a password of its own
#   MADIX_FONTS               folder of the Thmanyah font files (default ~/.fonts/thmanyah), see HANDOFF.md
#   dev/release-apk.sh /outside/the/repository/key.jks
#
# It takes only the key of the published app: a phone refuses an update signed with any other key, and Gradle
# falls back to its debug key without an error. Gradle never gets the password; only keytool and apksigner do.
set -euo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CERT=a32190942ffc4d507b97180fff3995dbd385bac0c3efe06405288af6cdb043ac
PACKAGE=com.madixnexus.android
ALIAS="${MADIX_KEY_ALIAS:-madix-nexus}"

say() { printf '==> %s\n' "$*"; }
stop() { printf 'STOPPED: %s\n' "$*" >&2; exit 1; }

[ $# -eq 1 ] && [ -f "$1" ] || stop "usage: dev/release-apk.sh KEY_FILE, with MADIX_KEYSTORE_PASSWORD in the environment"
KEY="$(realpath "$1")"
case "$KEY" in "$(realpath "$REPO")"/*) stop "the key file is inside the repository, and the repository is public: move it out" ;; esac
[ -n "${MADIX_KEYSTORE_PASSWORD:-}" ] || stop "MADIX_KEYSTORE_PASSWORD is not set in this session"
export MADIX_KEYSTORE_PASSWORD
export MADIX_KEY_PASSWORD="${MADIX_KEY_PASSWORD:-$MADIX_KEYSTORE_PASSWORD}"
BRANCH="$(git -C "$REPO" symbolic-ref --short -q HEAD)" || stop "check out a branch first: README.md links to the file on it"
[ -z "$(git -C "$REPO" status --porcelain -- android)" ] || stop "android/ has uncommitted changes; the published file must match a commit"

# Without the font files the app still builds, but in another font. MADIX_FONTS=none asks for that on purpose.
FONTS="${MADIX_FONTS:-$HOME/.fonts/thmanyah}"
if [ "$FONTS" != none ]; then
  for w in Regular Medium Bold; do
    [ -f "$FONTS/ThmanyahSerifDisplay-$w.ttf" ] || stop "ThmanyahSerifDisplay-$w.ttf is not in $FONTS: ask the owner for the font (its licence keeps it out of this public repository)"
  done
fi

[ -f "$REPO/android/local.properties" ] || "$REPO/dev/android-sdk.sh"
SDK="$(sed -n 's/^sdk\.dir=//p' "$REPO/android/local.properties")"
TOOLS="$(find "$SDK/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)"

say "checking the key"
entry="$(LC_ALL=C keytool -J-Duser.language=en -list -v -keystore "$KEY" -alias "$ALIAS" -storepass:env MADIX_KEYSTORE_PASSWORD 2>/dev/null)" \
  || stop "the key did not open: wrong password, wrong file, or no entry named $ALIAS"
have="$(sed -n 's/^.*SHA256: *//p' <<<"$entry" | sed -n 1p | tr -d ': ' | tr '[:upper:]' '[:lower:]')"
[ "$have" = "$CERT" ] || stop "this is not the key of the published app (certificate ${have:-unreadable}, expected $CERT)"

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

say "building, a few minutes"
BUILT="$REPO/android/app/build/outputs/apk/release/app-release.apk"
rm -f "$BUILT"
(cd "$REPO/android" && env -u MADIX_KEYSTORE -u MADIX_KEYSTORE_PASSWORD -u MADIX_KEY_PASSWORD \
  MADIX_FONTS="$FONTS" ./gradlew :app:assembleRelease --no-configuration-cache --max-workers=3 -q)
[ -f "$BUILT" ] || stop "the build made no file"
packed="$(unzip -l "$BUILT" | grep -c ' assets/faces/[A-Za-z]*\.bin$' || true)"
[ "$packed" = "$([ "$FONTS" = none ] && echo 0 || echo 3)" ] || stop "the file holds $packed font files, not the ones asked for"

say "signing"
APK="$WORK/app.apk"
# APK Signature Scheme v2 alone, like every published file (Android 8 and later)
"$TOOLS/apksigner" sign --ks "$KEY" --ks-key-alias "$ALIAS" --ks-pass env:MADIX_KEYSTORE_PASSWORD --key-pass env:MADIX_KEY_PASSWORD \
  --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled false --v4-signing-enabled false --out "$APK" "$BUILT"

say "checking the file"
signed="$("$TOOLS/apksigner" verify --print-certs "$APK" 2>/dev/null | sed -n 's/^.*certificate SHA-256 digest: *//p' | sort -u)" || stop "the signature does not verify"
[ "$signed" = "$CERT" ] || stop "the file is signed by another key ($signed)"
"$TOOLS/zipalign" -c -P 16 4 "$APK" >/dev/null || stop "the file is not aligned"
badge="$("$TOOLS/aapt2" dump badging "$APK")"
field() { sed -n "s/^package:.* $1='\([^']*\)'.*/\1/p" <<<"$badge"; }
VERSION="$(field versionName)"
BUILD="$(field versionCode)"
[ "$(sed -n "s/^package: name='\([^']*\)'.*/\1/p" <<<"$badge")" = "$PACKAGE" ] || stop "wrong package name"
! grep -q '^application-debuggable' <<<"$badge" || stop "this is a debug build"
grep -q "versionName = \"$VERSION\"" "$REPO/android/app/build.gradle.kts" && grep -q "versionCode = $BUILD\$" "$REPO/android/app/build.gradle.kts" \
  || stop "the file is version $VERSION ($BUILD), not the one in build.gradle.kts"

say "publishing"
NAME="Madix-Nexus-$VERSION.apk"
find "$REPO/release" -maxdepth 1 -name 'Madix-Nexus-*.apk' ! -name "$NAME" -delete
install -m 644 "$APK" "$REPO/release/$NAME"
python3 -I - "$REPO" "$NAME" "$VERSION" "$BUILD" "$CERT" "$BRANCH" <<'PY'
import hashlib, pathlib, re, sys

repo, name, version, build, cert, branch = sys.argv[1:]
data = (pathlib.Path(repo) / 'release' / name).read_bytes()
readme = pathlib.Path(repo) / 'README.md'
text = readme.read_text(encoding='utf-8')
block = f'''<!-- apk:start -->
**[{name}](https://github.com/sohaib200921/Madix/raw/refs/heads/{branch}/release/{name})** ({len(data) / 1e6:.1f} MB)

| | |
|---|---|
| الإصدار | {version} (رقم البناء {build}) |
| يحتاج | أندرويد 8.0 أو أحدث، والخادم `2.10.0` لكل الصفحات |
| بصمة الملف (SHA-256) | `{hashlib.sha256(data).hexdigest()}` |
| شهادة التوقيع (SHA-256) | `{cert}` |
<!-- apk:end -->'''
text, n = re.subn(r'<!-- apk:start -->.*?<!-- apk:end -->', lambda _: block, text, flags=re.S)
if n != 1:
    sys.exit('README.md has no apk:start/apk:end block')
readme.write_text(text, encoding='utf-8')
# the script behind https://app.madix.org carries the same file name and checksum
link = pathlib.Path(repo) / 'dev' / 'app-link.sh'
text = re.sub(r'^APK=.*$', f'APK={name}', link.read_text(encoding='utf-8'), flags=re.M)
link.write_text(re.sub(r'^SHA=.*$', f'SHA={hashlib.sha256(data).hexdigest()}', text, flags=re.M), encoding='utf-8')
PY

say "ready: release/$NAME, $(stat -c %s "$REPO/release/$NAME") bytes, SHA-256 $(sha256sum "$REPO/release/$NAME" | cut -d' ' -f1)"
say "next: commit release/, README.md and dev/app-link.sh with a row in HANDOFF.md, push, then download the README link and compare its SHA-256"
