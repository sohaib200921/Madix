#!/usr/bin/env bash
# app-link.sh: https://app.madix.org opens the app's download page (name, account, verification code, then the app).
#
#   sudo bash app-link.sh [app.madix.org]
#
# Before it: an A record "app" with the same address as madix.org, and Madix Nexus 2.11.0 or newer on the server.
# Safe to run again: after each release it puts the new file behind the same page. It adds one Apache site of its own
# that opens the same system; the madix site, its data and `madix update` stay as they are.
set -euo pipefail

HOST="${1:-app.madix.org}"
APK=Madix-Nexus-3.2.0.apk
SHA=027df3fe61b652a03a1ed779928efe98a548ae9939755732b8df6a251b3d5328
FROM=https://github.com/sohaib200921/Madix/raw/refs/heads/sohaib/amazing-clarke-9zgc6w/release
NEED=2.11.0
SITE=zz-madix-app # Apache reads sites by name: the madix site stays first, so it keeps answering for the bare address
SITES=/etc/apache2/sites-available
OLD=/var/www/madix-app # the first version of this script downloaded the file from here

say() { printf '==> %s\n' "$*"; }
stop() { printf 'STOPPED: %s\n' "$*" >&2; exit 1; }
address() { getent ahostsv4 "$1" 2>/dev/null | awk '{print $1; exit}' || true; }

[ "$(id -u)" = 0 ] || stop "run it with sudo"
[[ "$HOST" =~ ^app(\.[a-z0-9-]+)+$ ]] || stop "the name must start with app. : $HOST"
[ -f "$SITES/madix.conf" ] || stop "Madix Nexus is not installed on this server"
APP="$(awk '$1 == "DocumentRoot" {print $2; exit}' "$SITES/madix.conf")"; APP="${APP%/public}"
[ -f "$APP/app/bootstrap.php" ] || stop "Madix Nexus was not found in ${APP:-its folder}"
php_do() { runuser -u www-data -- php -r "require '$APP/app/bootstrap.php'; App\\Core\\Platform::boot(); $1"; }
have="$(sed -n "s/^define('APP_VERSION', '\([0-9.]*\)');.*/\1/p" "$APP/app/bootstrap.php")"
[ "$(printf '%s\n' "$NEED" "${have:-0}" | sort -V | head -n 1)" = "$NEED" ] || stop "this server is on ${have:-an old version}. Update Madix Nexus to $NEED first, then run this again"
main="$(address "${HOST#*.}")"; mine="$(address "$HOST")"
[ -n "$mine" ] || stop "$HOST has no address yet. Add an A record: app -> ${main:-this server}, wait a few minutes, then run this again"
[ "$mine" = "$main" ] || stop "$HOST points to $mine, but ${HOST#*.} is ${main:-unknown}. Correct the A record, then run this again"

work="$(mktemp -d)"; trap 'rm -rf "$work"' EXIT
if ! echo "$SHA  $APP/storage/app/$APK" | sha256sum -c --quiet - >/dev/null 2>&1; then
  say "downloading $APK"
  curl -fsSL --retry 3 -o "$work/$APK" "$FROM/$APK" || stop "the download failed"
  echo "$SHA  $work/$APK" | sha256sum -c --quiet - >/dev/null 2>&1 || stop "the file is not the published one"
  install -d -m 750 -o www-data -g www-data "$APP/storage/app"
  install -m 640 -o www-data -g www-data "$work/$APK" "$APP/storage/app/$APK.new"
  mv -f "$APP/storage/app/$APK.new" "$APP/storage/app/$APK"
fi
find "$APP/storage/app" -maxdepth 1 -name 'Madix-Nexus-*.apk' ! -name "$APK" -delete

read -r -d '' rules <<EOF || true
<Directory $APP>
        Options -Indexes
        AllowOverride None
        Require all denied
    </Directory>
    <Directory $APP/public>
        Options -Indexes +FollowSymLinks
        AllowOverride All
        Require all granted
    </Directory>
EOF
mkdir "$work/before"; cp -a "$SITES/$SITE"*.conf "$work/before/" 2>/dev/null || true
changed=0
if [ ! -f "$SITES/$SITE.conf" ]; then
  say "adding the site $HOST"
  cat >"$SITES/$SITE.conf" <<EOF
<VirtualHost *:80>
    ServerName $HOST
    DocumentRoot $APP/public
    $rules
    ErrorLog \${APACHE_LOG_DIR}/madix-app-error.log
    CustomLog \${APACHE_LOG_DIR}/madix-app-access.log combined
</VirtualHost>
EOF
  a2ensite -q "$SITE" >/dev/null; changed=1
elif grep -q "DocumentRoot $OLD\$" "$SITES/$SITE"*.conf; then
  say "the site $HOST now opens the page"
  TO="$APP/public" RULES="$rules" FROM_DIR="$OLD" perl -0pi -e \
    's{DocumentRoot \Q$ENV{FROM_DIR}\E}{DocumentRoot $ENV{TO}}g; s{<Directory \Q$ENV{FROM_DIR}\E>.*?</Directory>}{$ENV{RULES}}gs' "$SITES/$SITE"*.conf
  changed=1
fi
if [ "$changed" = 1 ]; then
  if ! apache2ctl configtest >"$work/test" 2>&1; then
    if [ -n "$(ls -A "$work/before")" ]; then cp -a "$work/before/"* "$SITES/"; else a2dissite -q "$SITE" >/dev/null; rm -f "$SITES/$SITE.conf"; fi
    cat "$work/test" >&2; stop "Apache refused the change, so everything is as it was"
  fi
  systemctl reload apache2
fi
if [ -d "$OLD" ]; then rm -f "$OLD"/Madix-Nexus-*.apk "$OLD/.htaccess"; rmdir "$OLD" 2>/dev/null || true; fi

say "certificate"
command -v certbot >/dev/null || { apt-get update -qq && DEBIAN_FRONTEND=noninteractive apt-get install -y -qq certbot python3-certbot-apache >/dev/null; }
certbot --apache --non-interactive --agree-tos --register-unsafely-without-email --keep-until-expiring --redirect -d "$HOST" >"$work/cert" 2>&1 \
  || { tail -5 "$work/cert" >&2; stop "no certificate yet. Run this again later"; }
systemctl reload apache2
php_do "App\\Core\\Platform::setSettings(['app.host' => '$HOST']);" || stop "the address could not be saved in the system"

say "checking the page"
page="$(curl -fsSL --max-time 60 --resolve "$HOST:443:127.0.0.1" "https://$HOST/")" || true
grep -q 'pages/get-app.css' <<<"$page" || stop "https://$HOST did not open the download page"
if [ "$(php_do "echo App\\Platform\\AppDownload::open() ? 'open' : 'closed';")" = open ]; then
  say "READY: https://$HOST opens the download page of $APK"
else
  say "READY: https://$HOST opens, but the download is closed. Turn it on in the admin panel (App downloads), and set up text messages or e-mail there for the codes"
fi
