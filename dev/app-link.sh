#!/usr/bin/env bash
# app-link.sh: https://app.madix.org downloads the Android app from this server.
#
#   sudo bash app-link.sh [app.madix.org]
#
# Before it: an A record "app" with the same address as madix.org. Safe to run again: after each release it puts the
# new file behind the same link. It adds one Apache site of its own; the madix site, its data and `madix update` stay as they are.
set -euo pipefail

HOST="${1:-app.madix.org}"
APK=Madix-Nexus-3.2.0.apk
SHA=027df3fe61b652a03a1ed779928efe98a548ae9939755732b8df6a251b3d5328
FROM=https://github.com/sohaib200921/Madix/raw/refs/heads/sohaib/amazing-clarke-9zgc6w/release
ROOT=/var/www/madix-app
SITE=zz-madix-app # Apache reads sites by name: the madix site stays first, so it keeps answering for the bare address

say() { printf '==> %s\n' "$*"; }
stop() { printf 'STOPPED: %s\n' "$*" >&2; exit 1; }
address() { getent ahostsv4 "$1" 2>/dev/null | awk '{print $1; exit}' || true; }

[ "$(id -u)" = 0 ] || stop "run it with sudo"
[[ "$HOST" =~ ^[a-z0-9-]+(\.[a-z0-9-]+)+$ ]] || stop "not a domain name: $HOST"
[ -f /etc/apache2/sites-available/madix.conf ] || stop "Madix Nexus is not installed on this server"
main="$(address "${HOST#*.}")"; mine="$(address "$HOST")"
[ -n "$mine" ] || stop "$HOST has no address yet. Add an A record: app -> ${main:-this server}, wait a few minutes, then run this again"
[ "$mine" = "$main" ] || stop "$HOST points to $mine, but ${HOST#*.} is ${main:-unknown}. Correct the A record, then run this again"

say "downloading $APK"
work="$(mktemp -d)"; trap 'rm -rf "$work"' EXIT
curl -fsSL --retry 3 -o "$work/$APK" "$FROM/$APK" || stop "the download failed"
echo "$SHA  $work/$APK" | sha256sum -c --quiet - >/dev/null 2>&1 || stop "the file is not the published one"

install -d -m 755 "$ROOT"
install -m 644 "$work/$APK" "$ROOT/$APK"
cat >"$work/htaccess" <<EOF
AddType application/vnd.android.package-archive .apk
RewriteEngine On
RewriteCond %{REQUEST_URI} !^/\.well-known/
RewriteRule !^${APK//./\\.}\$ /$APK [R=302,L]
Header always set Cache-Control "no-cache"
Header always set X-Content-Type-Options "nosniff"
<FilesMatch "\.apk\$">
    Header set Content-Disposition "attachment"
</FilesMatch>
EOF
install -m 644 "$work/htaccess" "$ROOT/.htaccess"
find "$ROOT" -maxdepth 1 -name 'Madix-Nexus-*.apk' ! -name "$APK" -delete

if [ ! -f "/etc/apache2/sites-available/$SITE.conf" ]; then
  say "adding the site $HOST"
  cat >"/etc/apache2/sites-available/$SITE.conf" <<EOF
<VirtualHost *:80>
    ServerName $HOST
    DocumentRoot $ROOT
    <Directory $ROOT>
        Options -Indexes
        AllowOverride FileInfo
        Require all granted
    </Directory>
    ErrorLog \${APACHE_LOG_DIR}/madix-app-error.log
    CustomLog \${APACHE_LOG_DIR}/madix-app-access.log combined
</VirtualHost>
EOF
  a2enmod -q rewrite headers >/dev/null
  a2ensite -q "$SITE" >/dev/null
  if ! apache2ctl configtest >"$work/test" 2>&1; then
    a2dissite -q "$SITE" >/dev/null; rm -f "/etc/apache2/sites-available/$SITE.conf"
    cat "$work/test" >&2; stop "Apache refused the new site, so it was taken away again"
  fi
  systemctl reload apache2
fi

say "certificate"
command -v certbot >/dev/null || { apt-get update -qq && DEBIAN_FRONTEND=noninteractive apt-get install -y -qq certbot python3-certbot-apache >/dev/null; }
certbot --apache --non-interactive --agree-tos --register-unsafely-without-email --keep-until-expiring --redirect -d "$HOST" >"$work/cert" 2>&1 \
  || { tail -5 "$work/cert" >&2; stop "no certificate yet. The link works without the lock: http://$HOST. Run this again later"; }
systemctl reload apache2

say "checking the link"
got="$(curl -fsSL --max-time 60 --resolve "$HOST:443:127.0.0.1" "https://$HOST/" | sha256sum | cut -d' ' -f1)" || true
[ "$got" = "$SHA" ] || stop "https://$HOST did not give the app back"
say "READY: https://$HOST downloads $APK"
