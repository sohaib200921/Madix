#!/usr/bin/env bash
# Local copy of the MADIX NEXUS server for developing and testing the Android app.
# Development only: never run this on a real server.
#
#   dev/local-server.sh setup   packages, unpack the installer payload, apply the mobile API patch
#                               (skipped when the payload has it already, as from 2026.12.07-7abe4431),
#                               config, databases with demo data, lab router on the RouterOS mock
#   dev/local-server.sh start   start MariaDB, the PHP server and the five mocks (idempotent)
#   dev/local-server.sh token   print a fresh owner token (network galaxy-net)
#
# Afterwards: API base  http://127.0.0.1:8090/galaxy-net/api/app/v1   (Authorization: Bearer <token>)
#             logins    owner1 / Owner12345  (network galaxy-net, the full demo data)
set -euo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DIR="${MADIX_DIR:-/srv/madix}"
PORT="${MADIX_PORT:-8090}"
DB="${MADIX_DB:-mnx}"
STATE="${MADIX_STATE:-/srv/madix-dev}"
# another installer, e.g. the 2026.12.05-8b28fb16 baseline, to check that the patch series still applies to it
INSTALLER="${MADIX_INSTALLER:-$REPO/madix-nexus-vps.sh}"
URL="http://127.0.0.1:$PORT"
API="$URL/galaxy-net/api/app/v1"

say() { printf '\033[1;34m==>\033[0m %s\n' "$*"; }

json() { php -r '$j = json_decode(stream_get_contents(STDIN), true); $k = $argv[1]; echo is_array($j) && isset($j[$k]) ? (is_scalar($j[$k]) ? $j[$k] : json_encode($j[$k])) : "";' "$1"; }

packages() {
  if command -v php >/dev/null && php -m | grep -qi '^pdo_mysql$' && command -v mariadb >/dev/null; then return; fi
  say "installing PHP and MariaDB"
  apt-get update -qq
  DEBIAN_FRONTEND=noninteractive apt-get install -y -qq php-cli php-mysql php-mbstring php-xml php-curl php-gd php-zip php-intl php-bcmath mariadb-server >/dev/null
}

mock() { # mock <port> <script> <name>: started once, shared by every local copy
  if (exec 3<>/dev/tcp/127.0.0.1/"$1") 2>/dev/null; then return; fi
  say "$3 on 127.0.0.1:$1"
  (cd "$REPO/dev" && nohup python3 -I "$2.py" >"$STATE/$2.log" 2>&1 </dev/null &) >/dev/null 2>&1
  for _ in $(seq 1 20); do (exec 3<>/dev/tcp/127.0.0.1/"$1") 2>/dev/null && return; sleep 0.2; done
  echo "$3 did not start, see $STATE/$2.log" >&2
}

start() {
  mkdir -p "$STATE"
  service mariadb start >/dev/null 2>&1 || true
  if ! curl -s -o /dev/null -m 3 "$URL/api/app/v1/info"; then
    say "PHP server on $URL"
    # existing files under public/ (assets, uploads) are served as they are, like nginx on a real server
    cat >"$STATE/router.php" <<'PHP'
<?php
$path = (string) parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH);
if ($path !== '/' && !str_contains($path, '..') && is_file($_SERVER['DOCUMENT_ROOT'] . $path)) {
    return false;
}
require $_SERVER['DOCUMENT_ROOT'] . '/index.php';
PHP
    (cd "$DIR" && nohup php -S "127.0.0.1:$PORT" -t public "$STATE/router.php" >"$STATE/php.log" 2>&1 </dev/null &) >/dev/null 2>&1
  fi
  mock 18728 ros_mock "RouterOS API mock"
  mock 8099 ai_mock "assistant mock"
  mock 8097 google_mock "Google Drive mock"
  mock 8098 tg_mock "Telegram mock"
  mock 8096 msg_mock "text message and mail mock"
  for _ in $(seq 1 30); do curl -s -o /dev/null -m 2 "$URL/api/app/v1/info" && return 0; sleep 0.5; done
  echo "the PHP server did not start, see $STATE/php.log" >&2
  return 1
}

token() {
  curl -s -m 20 -X POST "$URL/api/app/v1/login" -H 'Content-Type: application/json' \
    -d '{"username":"owner1","password":"Owner12345","device":"dev"}' | json token
}

setup() {
  packages
  service mariadb start >/dev/null 2>&1 || true
  mariadb -uroot -e "CREATE USER IF NOT EXISTS 'mnx'@'localhost' IDENTIFIED BY 'mnxpass'; GRANT ALL PRIVILEGES ON *.* TO 'mnx'@'localhost' WITH GRANT OPTION; FLUSH PRIVILEGES;"
  mariadb -uroot -e "CREATE DATABASE IF NOT EXISTS \`${DB}_platform\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

  if [ ! -f "$DIR/app/bootstrap.php" ]; then
    say "unpacking the installer payload into $DIR"
    local line
    line=$(grep -an '^__MADIX_PAYLOAD_BELOW__$' "$INSTALLER" | tail -n1 | cut -d: -f1)
    mkdir -p "$DIR"
    tail -n +"$((line + 1))" "$INSTALLER" | base64 -d | tar -xz -C "$DIR"
    git -C "$DIR" init -q
    git -C "$DIR" add -A
    git -C "$DIR" -c user.name=dev -c user.email=dev@localhost commit -qm "baseline (installer payload)"
    if [ -f "$DIR/app/Controllers/MobileAuthController.php" ]; then
      say "the installer payload has the mobile API already"
    else
      say "applying the mobile API patch series"
      git -C "$DIR" -c user.name=dev -c user.email=dev@localhost am -q "$REPO/madix-mobile-api.patch"
    fi
  fi
  mkdir -p "$DIR"/storage/{cache,locks,logs,sessions,tenants}

  if [ ! -f "$DIR/config/config.php" ]; then
    say "writing config/config.php"
    local key cron
    key=$(php -r 'echo base64_encode(random_bytes(32));')
    cron=$(php -r 'echo bin2hex(random_bytes(20));')
    cat >"$DIR/config/config.php" <<PHP
<?php
return [
    'app' => ['url' => '$URL', 'key' => 'base64:$key', 'debug' => true, 'timezone' => 'Asia/Gaza', 'cron_key' => '$cron'],
    'db' => ['host' => 'localhost', 'port' => 3306, 'name' => '${DB}_platform', 'user' => 'mnx', 'pass' => 'mnxpass', 'charset' => 'utf8mb4'],
    'platform' => ['enabled' => true, 'tenant_db' => ['host' => 'localhost', 'port' => 3306, 'user' => 'mnx', 'pass' => 'mnxpass', 'prefix' => '${DB}_']],
    'ai' => ['api_base' => 'http://127.0.0.1:8099'],
    'google' => ['oauth_base' => 'http://127.0.0.1:8097', 'token_base' => 'http://127.0.0.1:8097', 'api_base' => 'http://127.0.0.1:8097', 'upload_base' => 'http://127.0.0.1:8097'],
    'telegram' => ['api_base' => 'http://127.0.0.1:8098'],
    'sms' => ['api_base' => 'http://127.0.0.1:8096'],
    'passkeys' => ['rp' => 'madix.test'],
];
PHP
  fi

  say "databases and demo data"
  php "$REPO/dev/seed.php" "$DIR"
  php -r '
    require $argv[1] . "/app/bootstrap.php";
    App\Core\Platform::boot();
    App\Core\Platform::setSettings(["ai.enabled" => "1"]);
    App\Services\Ai::setKey("local-mock-key");
  ' "$DIR"

  start
  local tok
  tok=$(token)
  [ -n "$tok" ] || { echo "owner login failed" >&2; exit 1; }
  if ! curl -s -m 20 -H "Authorization: Bearer $tok" "$API/routers" | grep -q '18728\|مختبر MADIX'; then
    say "lab router on the RouterOS mock"
    curl -s -m 60 -X POST "$API/routers" -H "Authorization: Bearer $tok" -H 'Content-Type: application/json' -d '{
      "name": "مختبر MADIX", "area_id": 1, "site_id": 1, "lat": 31.52, "lng": 34.45,
      "host": "127.0.0.1", "api_port": 18728, "api_ssl": false, "api_username": "admin", "api_password": "lab",
      "wan_interface": "ether1", "is_active": true, "notes": "جهاز المختبر"
    }' | json message
    echo
  fi
  say "ready: $API"
  echo "owner token: $tok"
}

case "${1:-}" in
  setup) setup ;;
  start) start && say "running: $API" ;;
  token) token; echo ;;
  *) sed -n '2,13p' "$0"; exit 1 ;;
esac
