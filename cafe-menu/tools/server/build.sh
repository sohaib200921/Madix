#!/usr/bin/env bash
#
# Builds tawla-vps.sh: the server installer with a copy of Tawla inside it (one file to download).
#
#   bash cafe-menu/tools/server/build.sh [--out=FILE] [--update-url=URL]
#
# The copy is the cafe-menu folder of the last commit (commit the app first, then build).
# The version is <date of that commit>-<commit>. `tawla update` downloads the installer again from
# --update-url (default: this file on GitHub, in the branch checked out now).
#
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
app=$(cd "$here/../.." && pwd)
repo=$(git -C "$app" rev-parse --show-toplevel)
rel=${app#"$repo"/}
out=$repo/tawla-vps.sh
url=""
for a in "$@"; do
    case "$a" in
        --out=*) out=${a#*=} ;;
        --update-url=*) url=${a#*=} ;;
        *) echo "unknown option: $a" >&2; exit 1 ;;
    esac
done
if [ -z "$url" ]; then
    branch=$(git -C "$repo" rev-parse --abbrev-ref HEAD)
    slug=$(git -C "$repo" remote get-url origin | sed -E 's#^.*github\.com[:/]##; s#\.git$##; s#^git/##')
    url="https://github.com/$slug/raw/refs/heads/$branch/tawla-vps.sh"
fi
if ! git -C "$repo" diff --quiet HEAD -- "$rel"; then
    echo "note: $rel has changes that are not committed; the installer gets the committed version" >&2
fi

commit=$(git -C "$repo" rev-parse --short=8 HEAD)
day=$(git -C "$repo" log -1 --format=%cd --date=format:%Y.%m.%d HEAD)
version="$day-$commit"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

# the same commit always gives the same bytes
git -C "$repo" archive --format=tar "HEAD:$rel" | gzip -9n >"$tmp/payload.tgz"
sum=$(sha256sum "$tmp/payload.tgz" | awk '{print $1}')

sed -e "s|^TAWLA_VERSION=\"@VERSION@\"$|TAWLA_VERSION=\"$version\"|" \
    -e "s|^PAYLOAD_SHA256=\"@SHA256@\"$|PAYLOAD_SHA256=\"$sum\"|" \
    -e "s|^UPDATE_URL_BUILT=\"@UPDATE_URL@\"$|UPDATE_URL_BUILT=\"$url\"|" \
    <(git -C "$repo" show "HEAD:$rel/tools/server/install.sh") >"$tmp/installer.sh"
if ! grep -q "^TAWLA_VERSION=\"$version\"$" "$tmp/installer.sh" || ! grep -q "^PAYLOAD_SHA256=\"$sum\"$" "$tmp/installer.sh"; then
    echo "the installer's placeholders were not filled" >&2
    exit 1
fi
# nothing may follow the payload marker but the payload
sed -i '/^exit 0$/q' "$tmp/installer.sh"
{
    cat "$tmp/installer.sh"
    printf '__TAWLA_PAYLOAD_BELOW__\n'
    base64 -w 76 "$tmp/payload.tgz"
} >"$tmp/tawla-vps.sh"
chmod 755 "$tmp/tawla-vps.sh"
bash -n "$tmp/tawla-vps.sh"
mv -f "$tmp/tawla-vps.sh" "$out"
printf 'Tawla %s → %s (%s MB)\nupdate address: %s\n' "$version" "$out" "$(($(stat -c %s "$out") / 1048576))" "$url"
