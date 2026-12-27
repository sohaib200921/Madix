#!/usr/bin/env bash
# Builds the MADIX Box firmware for the TP-Link TL-WR841N/ND.
#   build.sh IMAGEBUILDER_DIR SDK_DIR OUT_DIR [version ...]        versions: v5 v7 v8 v9 v10 v11 v12
# IMAGEBUILDER_DIR and SDK_DIR are the unpacked official OpenWrt 19.07.10 ar71xx/tiny tools. The image builder
# downloads the remaining packages from downloads.openwrt.org and checks their signatures.
set -euo pipefail
[ $# -ge 3 ] || { sed -n '2,6p' "$0"; exit 1; }
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
IB="$(cd "$1" && pwd)"; SDK="$(cd "$2" && pwd)"; mkdir -p "$3"; OUT="$(cd "$3" && pwd)"; shift 3
VERSIONS=("$@"); [ ${#VERSIONS[@]} -gt 0 ] || VERSIONS=(v5 v7 v8 v9 v10 v11 v12)
TREE="$(mktemp -d)"; trap 'rm -rf "${TREE:?}"' EXIT

export STAGING_DIR="$SDK/staging_dir"
CC="$(ls "$STAGING_DIR"/toolchain-mips_24kc_*/bin/mips-openwrt-linux-musl-gcc)"
cp -a "$HERE/files/." "$TREE/"; mkdir -p "$TREE/usr/sbin" "$TREE/usr/share/madix/hotspot"
cp "$HERE"/rom/* "$TREE/usr/share/madix/hotspot/"
"$CC" -std=gnu11 -Os -Wall -Wno-format-truncation -mips32r2 -mtune=24kc -msoft-float -ffunction-sections -fdata-sections \
  -fstack-protector-strong -Wl,--gc-sections,-z,now,-z,relro -s -o "$TREE/usr/sbin/madixd" "$HERE"/src/*.c

# 4 MB flash: everything the box does not need stays out (web panel, package manager, PPP, IPv6, WPA)
PACKAGES="-opkg -ppp -ppp-mod-pppoe -ip6tables -odhcpd-ipv6only -odhcp6c -uboot-envtools -wpad-mini -kmod-ipt-offload \
  hostapd-mini iw libustream-mbedtls kmod-wireguard wireguard-tools iptables-mod-hashlimit kmod-ipt-hashlimit"
for v in "${VERSIONS[@]}"; do
  rm -f "$IB"/bin/targets/ar71xx/tiny/*tl-wr841-"$v"-squashfs-*.bin
  make -C "$IB" image PROFILE="tl-wr841-$v" PACKAGES="$PACKAGES" FILES="$TREE" EXTRA_IMAGE_NAME=madix >"$OUT/build-$v.log" 2>&1 || { tail -30 "$OUT/build-$v.log"; exit 1; }
  # v11 and v12 stock firmware also checks the region, so these have extra factory images
  kinds="factory sysupgrade"; case $v in v11 | v12) kinds="factory factory-eu factory-us sysupgrade" ;; esac
  for kind in $kinds; do
    f=$(ls "$IB"/bin/targets/ar71xx/tiny/*tl-wr841-"$v"-squashfs-"$kind".bin 2>/dev/null || true)
    [ -n "$f" ] || { echo "$v: no $kind image: it does not fit (see build-$v.log)" >&2; continue; }
    cp "$f" "$OUT/madix-box-tl-wr841n-$v-$kind.bin"
  done
done
(cd "$OUT" && sha256sum ./*.bin >SHA256SUMS && cat SHA256SUMS && ls -l ./*.bin)
