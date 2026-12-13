#!/usr/bin/env bash
if grep -q $'\r' "$0" 2>/dev/null; then sed -i 's/\r$//' "$0" && exec bash "$0" "$@"; fi #
#
# Tawla (طاولة) — café menu platform: server installer and updater.
# Ubuntu 22.04 / 24.04, Debian 12 / 13, with Apache (it can share the server with MADIX NEXUS).
#
#   sudo bash tawla-vps.sh --domain=menu.example.com      install, or update an existing installation
#   sudo bash tawla-vps.sh --help                          all options
#
# Tawla adds its own files only: /opt/tawla, /var/lib/tawla, /etc/tawla, /var/log/tawla, its Apache sites
# (tawla*.conf) and its services (tawla-*). Other sites on the same Apache keep working: every Apache change
# is tested, applied gracefully and undone if another site stops answering, and the PHP of the other sites is
# never restarted (reloaded gracefully at most, when Debian asks for it while packages are added).
#
set -Eeuo pipefail
umask 022

TAWLA_VERSION="@VERSION@"
PAYLOAD_SHA256="@SHA256@"
UPDATE_URL_BUILT="@UPDATE_URL@"

LOG_FILE=/var/log/tawla/install.log
CRED_FILE=/root/tawla.txt

ARG_DOMAIN=""
ARG_EMAIL=""
ADMIN_USER=""
ADMIN_PASS="${TAWLA_ADMIN_PASS:-}"
IPS_ARG=""
TIMEZONE=""
SSL_ARG=""
AI_ARG=""
AI_MODELS_ARG=""
ACME_ARG=""
SOURCE=""
ASSUME_YES=0
DEMO=0
ACTION=""
STEP=0
STAGE=""
FAILED=0
AI_LOW_MEM=0
DEMO_INFO=""
PASS_GENERATED=0
HTTPS_WAIT=""

# ---------------------------------------------------------------- output (before lib.sh is loaded)
if [ -t 1 ]; then C_HEAD=$'\e[36;1m'; C_ERR=$'\e[31m'; C_OFF=$'\e[0m'; else C_HEAD=""; C_ERR=""; C_OFF=""; fi
early_die() { printf '\n%s✘ %s%s\n' "$C_ERR" "$*" "$C_OFF" >&2; exit 1; }
step() { STEP=$((STEP + 1)); printf '\n%s[%d] %s%s\n' "$C_HEAD" "$STEP" "$*" "$C_OFF"; log "[$STEP] $*"; }
# shellcheck disable=SC2317  # run by the EXIT trap
cleanup() {
    [ -n "$STAGE" ] && rm -rf "$STAGE"
    # never leave the package restart hold behind (see lib.sh)
    if declare -F release_restarts >/dev/null; then release_restarts; fi
    return 0
}

# an unexpected stop says where (die() gives its own reason; commands inside $(…) are left alone)
# shellcheck disable=SC2317  # run by the ERR trap
on_error() {
    local rc=$? line=${BASH_LINENO[0]:-?} cmd=${BASH_COMMAND:-?}
    [ "$BASHPID" = "$$" ] || return 0
    printf '\n%s✘ The installer stopped unexpectedly (line %s: %s, code %s). Details: %s%s\n' \
        "$C_ERR" "$line" "$cmd" "$rc" "$LOG_FILE" "$C_OFF" >&2
    if declare -F log >/dev/null; then log "error: stopped unexpectedly at line $line: $cmd (code $rc)"; fi
    return 0
}

usage() {
    cat <<'EOF'
Tawla — café menu platform: install or update.

  sudo bash tawla-vps.sh --domain=menu.example.com [options]

Options:
  --domain=NAME        address of the platform (example: menu.example.com); it must point to this server
  --email=ADDRESS      email for Let's Encrypt notices (optional)
  --admin=USERNAME     first administrator (default: admin). First install only
  --password=PASS      its password, 8 characters or more (default: a generated one, saved in /root/tawla.txt)
  --ip=A[,B]           this server's public addresses (default: found automatically)
  --timezone=ZONE      time zone of the platform (default: the server's, else Asia/Gaza)
  --no-ai              no local background removal for photos (default: on with 1.5 GB of memory or more)
  --ai                 background removal even on a small server
  --ai-models=a,b      AI models to download (silueta, u2netp, u2net, isnet-general-use, birefnet-general-lite)
  --demo               also create a demo café (slug: demo)
  --no-ssl             no HTTPS certificates (only for tests)
  --acme-server=URL    another ACME server (Let's Encrypt staging, tests)
  --source=DIR         install from a folder (a copy of cafe-menu) instead of the built-in copy
  --yes                no questions
  -h, --help           this help

Afterwards: the `tawla` command (tawla status, tawla domains, tawla backup, tawla update…).
EOF
}

# ---------------------------------------------------------------- arguments
parse_args() {
    while [ $# -gt 0 ]; do
        case "$1" in
            --domain=*) ARG_DOMAIN=${1#*=} ;;
            --email=*) ARG_EMAIL=${1#*=} ;;
            --admin=*) ADMIN_USER=${1#*=} ;;
            --password=*) ADMIN_PASS=${1#*=} ;;
            --ip=*) IPS_ARG=${1#*=} ;;
            --timezone=*) TIMEZONE=${1#*=} ;;
            --no-ssl) SSL_ARG=0 ;;
            --ssl) SSL_ARG=1 ;;
            --no-ai) AI_ARG=0 ;;
            --ai) AI_ARG=1 ;;
            --ai-models=*) AI_MODELS_ARG=${1#*=} ;;
            --demo) DEMO=1 ;;
            --acme-server=*) ACME_ARG=${1#*=} ;;
            --source=*) SOURCE=${1#*=} ;;
            --yes | -y) ASSUME_YES=1 ;;
            -h | --help) usage; exit 0 ;;
            *) early_die "Unknown option: $1 (see --help)" ;;
        esac
        shift
    done
}

# ---------------------------------------------------------------- the files to install
# STAGE: a temporary folder with the app (from the built-in copy, or --source, or this script's checkout)
load_payload() {
    STAGE=$(mktemp -d /tmp/tawla-stage.XXXXXX)
    local self dir line sum f
    self=$(readlink -f "$0" 2>/dev/null || printf '%s' "$0")
    if [ -z "$SOURCE" ] && ! grep -qa '^__TAWLA_PAYLOAD_BELOW__$' "$self" 2>/dev/null; then
        # not built: run from a checkout (tools/server/install.sh)
        dir=$(cd "$(dirname "$self")/../.." 2>/dev/null && pwd) || dir=""
        if [ -n "$dir" ] && [ -f "$dir/app/bootstrap.php" ]; then SOURCE=$dir; fi
    fi
    if [ -n "$SOURCE" ]; then
        if [ ! -f "$SOURCE/app/bootstrap.php" ] || [ ! -f "$SOURCE/public/index.php" ]; then
            early_die "Not a Tawla folder: $SOURCE"
        fi
        tar -C "$SOURCE" --exclude=./config.php --exclude=./storage --exclude=./public/uploads --exclude=./VERSION \
            --exclude=./tools/bgremove/venv --exclude=./tools/bgremove/models --exclude='__pycache__' --exclude=./.git \
            -cf - . | tar -C "$STAGE" -xmf -
        if [ "$TAWLA_VERSION" = "@VERSION@" ]; then
            TAWLA_VERSION="dev-$(date -u +%Y%m%d%H%M%S)"
            if command -v git >/dev/null 2>&1 && git -C "$SOURCE" rev-parse --short=8 HEAD >/dev/null 2>&1; then
                TAWLA_VERSION="$(date -u +%Y.%m.%d)-$(git -C "$SOURCE" rev-parse --short=8 HEAD)-dev"
            fi
        fi
    else
        [ -f "$self" ] || early_die "Download the installer first, then run the file:  sudo bash tawla-vps.sh --domain=…"
        line=$(grep -an '^__TAWLA_PAYLOAD_BELOW__$' "$self" | tail -n1 | cut -d: -f1 || true)
        [ -n "$line" ] || early_die "This installer has no built-in copy of Tawla. Use --source=DIR."
        tail -n +"$((line + 1))" "$self" | base64 -d >"$STAGE/.payload.tgz" 2>/dev/null \
            || early_die "The installer file is damaged or incomplete. Download it again."
        sum=$(sha256sum "$STAGE/.payload.tgz" | awk '{print $1}')
        [ "$sum" = "$PAYLOAD_SHA256" ] || early_die "The installer file is damaged or incomplete. Download it again."
        # -m: files get the time of this install, so browsers and OPcache see every update as new
        tar -xzmf "$STAGE/.payload.tgz" -C "$STAGE" || early_die "The installer file is damaged. Download it again."
        rm -f "$STAGE/.payload.tgz"
    fi
    for f in app/bootstrap.php app/cli.php public/index.php tools/server/lib.sh tools/server/tawla-domains tools/server/tawla; do
        [ -f "$STAGE/$f" ] || early_die "The system files are incomplete ($f is missing)."
    done
    printf '%s\n' "$TAWLA_VERSION" >"$STAGE/VERSION"
}

# ---------------------------------------------------------------- checks
preflight() {
    [ -d /run/systemd/system ] || die "systemd is needed (this does not look like a normal server)."
    mkdir -p "$TAWLA_LOGS"
    chmod 750 "$TAWLA_LOGS"
    touch "$LOG_FILE"
    chmod 600 "$LOG_FILE"
    TAWLA_LOG_FILE=$LOG_FILE
    log "==== Tawla $TAWLA_VERSION ($(date '+%Z'))"
    exec 8>/run/lock/tawla-install.lock
    flock -n 8 || die "Another Tawla install or update is running."
    # the café address helper waits until this is done (both change Apache)
    exec 7>/run/lock/tawla-domains.lock
    flock -w 900 7 || die "The café address helper is busy. Try again in a few minutes."
    drop_stale_hold

    local os
    # shellcheck disable=SC2030  # read in a subshell on purpose: os-release has its own VERSION
    os=$(. /etc/os-release && printf '%s:%s:%s' "${ID:-}" "${VERSION_ID:-}" "${PRETTY_NAME:-unknown}")
    case "${os%:*}" in
        ubuntu:22.04 | ubuntu:24.04 | debian:12 | debian:13) ;;
        *) warn "Tested on Ubuntu 22.04/24.04 and Debian 12/13; this is ${os##*:}." ;;
    esac
    command -v apt-get >/dev/null 2>&1 || die "This installer needs a Debian or Ubuntu server (apt-get)."
    MEM_MB=$(awk '/^MemTotal:/ {print int($2 / 1024)}' /proc/meminfo)
    local free_mb
    free_mb=$(df -Pm /var/lib | awk 'NR == 2 {print $4}')
    [ "${free_mb:-0}" -ge 1200 ] || die "Not enough disk space: ${free_mb} MB free, 1200 MB needed."

    if [ -f "$TAWLA_ENV" ]; then
        ACTION=update
        tawla_load_env
    else
        ACTION=install
    fi
    # the web server on port 80 must be Apache (or nothing yet)
    local p80
    p80=$(ss -Hltnp '( sport = :80 )' 2>/dev/null | grep -o 'users:(("[^"]*' | head -n1 | cut -d'"' -f2 || true)
    if [ -n "$p80" ] && [ "$p80" != apache2 ] && [ "$p80" != httpd ]; then
        die "Port 80 is used by \"$p80\", not Apache. Tawla works with Apache."
    fi
    if command -v apache2ctl >/dev/null 2>&1; then
        local v
        v=$(apache2ctl -v 2>/dev/null | grep -o 'Apache/[0-9.]*' | cut -d/ -f2 || true)
        if [ -n "$v" ] && [ "$(printf '%s\n2.4.34\n' "$v" | sort -V | head -n1)" != 2.4.34 ]; then
            die "Apache $v is too old (2.4.34 or newer is needed)."
        fi
        if systemctl is-active --quiet apache2 && ! apache2ctl configtest >/dev/null 2>&1; then
            die "Apache's present settings have an error (apache2ctl configtest). Fix it first: Tawla changed nothing."
        fi
    fi
    # how the other sites answer before anything changes
    SITES_BEFORE=""
    if command -v apache2ctl >/dev/null 2>&1 && systemctl is-active --quiet apache2; then
        SITES_BEFORE=$(apache_probe)
        log "other sites: $(printf '%s' "$SITES_BEFORE" | tr '\n' ';')"
    fi
}

valid_domain() { [[ "$1" =~ ^([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z][a-z0-9-]{0,61}[a-z0-9]$ ]] && [ ${#1} -le 253 ]; }
clean_domain() { printf '%s' "$1" | tr '[:upper:]' '[:lower:]' | sed -E 's#^[a-z]+://##; s#[/?#].*$##; s#:[0-9]+$##; s#\.$##'; }

settings() {
    step "Settings"
    # what was given now wins over what was saved by the last install
    DOMAIN=${DOMAIN:-}
    [ -n "$ARG_DOMAIN" ] && DOMAIN=$(clean_domain "$ARG_DOMAIN")
    EMAIL=${EMAIL:-}
    [ -n "$ARG_EMAIL" ] && EMAIL=$ARG_EMAIL
    if [ -z "$DOMAIN" ] && [ "$ASSUME_YES" = 0 ] && [ -t 0 ]; then
        read -r -p "    Address of the platform (example: menu.example.com): " DOMAIN
        DOMAIN=$(clean_domain "$DOMAIN")
    fi
    [ -n "$DOMAIN" ] || die "The platform address is needed: --domain=menu.example.com"
    valid_domain "$DOMAIN" || die "Not a valid address: $DOMAIN"
    if [ -n "$EMAIL" ] && [[ ! "$EMAIL" =~ ^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$ ]]; then
        die "Not a valid email: $EMAIL"
    fi
    if command -v apache2ctl >/dev/null 2>&1; then
        local owner
        if owner=$(apache_owner "$DOMAIN"); then
            die "$DOMAIN is already used by another site on this server ($owner). Choose another address, for example menu.$DOMAIN"
        fi
    fi
    if [ "$ACTION" = install ] && [ -n "$ADMIN_PASS" ] && [ ${#ADMIN_PASS} -lt 8 ]; then
        die "The password needs 8 characters or more."
    fi
    [ -n "$SSL_ARG" ] && SSL=$SSL_ARG
    SSL=${SSL:-1}
    if [ -n "$AI_ARG" ]; then
        AI=$AI_ARG
    elif [ -z "${AI:-}" ]; then
        AI=1
        if [ "$MEM_MB" -lt 1500 ]; then AI=0; AI_LOW_MEM=1; fi
    fi
    [ -n "$ACME_ARG" ] && ACME_SERVER=$ACME_ARG
    ACME_SERVER=${ACME_SERVER:-}
    if [ -n "$IPS_ARG" ]; then
        SERVER_IPS=$(printf '%s' "$IPS_ARG" | tr ',' ' ' | xargs)
    else
        SERVER_IPS=$(detect_ips)
    fi
    if [ -z "$TIMEZONE" ]; then
        TIMEZONE=${TIMEZONE_SAVED:-}
    fi
    if [ -z "$TIMEZONE" ]; then
        TIMEZONE=$(timedatectl show -p Timezone --value 2>/dev/null || true)
        case "$TIMEZONE" in "" | UTC | Etc/* | GMT) TIMEZONE=Asia/Gaza ;; esac
    fi
    [ -f "/usr/share/zoneinfo/$TIMEZONE" ] || die "Unknown time zone: $TIMEZONE"
    UPDATE_URL=${UPDATE_URL:-}
    [ "$UPDATE_URL_BUILT" != "@UPDATE_URL@" ] && UPDATE_URL=$UPDATE_URL_BUILT
    ok "Address: $DOMAIN"
    ok "This server: ${SERVER_IPS:-address not found (use --ip=)}"
    # shellcheck disable=SC2031  # VERSION: the installed one, from tawla.env
    if [ "$ACTION" = update ]; then ok "Updating ${VERSION:-?} → $TAWLA_VERSION"; fi
    return 0
}

# ---------------------------------------------------------------- packages
packages() {
    step "Packages"
    local pkgs=() added=() fpm_new=0 mods
    command -v apache2ctl >/dev/null 2>&1 || pkgs+=(apache2)
    if ! command -v php >/dev/null 2>&1; then pkgs+=(php-cli php-fpm); fpm_new=1; fi
    command -v curl >/dev/null 2>&1 || pkgs+=(curl)
    command -v openssl >/dev/null 2>&1 || pkgs+=(openssl)
    [ -f /etc/ssl/certs/ca-certificates.crt ] || pkgs+=(ca-certificates)
    if [ ${#pkgs[@]} -gt 0 ]; then
        pkg_install "${pkgs[@]}" || die "Packages could not be installed: ${pkgs[*]}. Details: $LOG_FILE"
        added+=("${pkgs[@]}")
        pkgs=()
    fi
    PHPV=$(php_version || true)
    [ -n "$PHPV" ] || die "PHP is not working."
    if [ "$(printf '%s\n8.1\n' "$PHPV" | sort -V | head -n1)" != 8.1 ]; then
        die "PHP $PHPV is too old (8.1 or newer is needed)."
    fi
    mods=$(php -m 2>/dev/null | tr '[:upper:]' '[:lower:]' || true)
    if [ ! -x "/usr/sbin/php-fpm$PHPV" ]; then pkgs+=("php$PHPV-fpm"); fpm_new=1; fi
    grep -qx pdo_sqlite <<<"$mods" || pkgs+=("php$PHPV-sqlite3")
    grep -qx gd <<<"$mods" || pkgs+=("php$PHPV-gd")
    grep -qx mbstring <<<"$mods" || pkgs+=("php$PHPV-mbstring")
    grep -qx intl <<<"$mods" || pkgs+=("php$PHPV-intl")
    grep -qx curl <<<"$mods" || pkgs+=("php$PHPV-curl")
    grep -qx zip <<<"$mods" || pkgs+=("php$PHPV-zip")
    grep -qx dom <<<"$mods" || pkgs+=("php$PHPV-xml")
    if [ "$SSL" = 1 ] && ! command -v certbot >/dev/null 2>&1; then pkgs+=(certbot); fi
    if [ ${#pkgs[@]} -gt 0 ]; then
        pkg_install "${pkgs[@]}" || die "Packages could not be installed: ${pkgs[*]}. Details: $LOG_FILE"
        added+=("${pkgs[@]}")
    fi
    if [ "$fpm_new" = 1 ]; then
        # Tawla runs its own PHP-FPM: the system one that just came with the package serves nothing
        systemctl disable --now "php$PHPV-fpm.service" >/dev/null 2>&1 || true
        log "php$PHPV-fpm.service (new, unused) disabled"
    fi
    php -r 'exit(function_exists("imagewebp") && class_exists("finfo") && function_exists("idn_to_ascii") && class_exists("ZipArchive")
        && class_exists("PDO") && in_array("sqlite", PDO::getAvailableDrivers(), true) ? 0 : 1);' \
        || die "PHP lacks one of: WebP images, fileinfo, intl, zip, SQLite. Details: $LOG_FILE"
    # Tawla's PHP-FPM reads the system's PHP-FPM settings: an extension switched off there only is caught here
    local m fpm_mods off=()
    fpm_mods=$("/usr/sbin/php-fpm$PHPV" -m 2>/dev/null | tr '[:upper:]' '[:lower:]' || true)
    for m in pdo_sqlite gd mbstring intl curl zip dom fileinfo; do
        grep -qx "$m" <<<"$fpm_mods" || off+=("$m")
    done
    [ ${#off[@]} -eq 0 ] || die "PHP-FPM $PHPV has these extensions switched off: ${off[*]} (they are on for the command line). Switch them on with: phpenmod -v $PHPV -s fpm ${off[*]}"
    if [ ${#added[@]} -gt 0 ]; then ok "Added: ${added[*]}"; else ok "Everything needed is already installed"; fi
    ok "PHP $PHPV"
}

# ---------------------------------------------------------------- user, folders, files
users_and_folders() {
    step "Folders"
    if ! id "$TAWLA_USER" >/dev/null 2>&1; then
        useradd --system --user-group --home-dir "$TAWLA_DATA" --no-create-home --shell /usr/sbin/nologin "$TAWLA_USER"
    fi
    install -d -m 755 -o root -g root "$TAWLA_BASE" "$TAWLA_BASE/releases" "$TAWLA_DATA" "$TAWLA_ACME" "$TAWLA_MODELS" /usr/local/lib/tawla
    install -d -m 755 -o root -g root "$TAWLA_ACME/.well-known" "$TAWLA_ACME/.well-known/acme-challenge"
    install -d -m 700 -o root -g root "$TAWLA_STATE"
    install -d -m 750 -o root -g "$TAWLA_USER" "$TAWLA_ETC"
    install -d -m 750 -o "$TAWLA_USER" -g "$TAWLA_USER" "$TAWLA_STORAGE"
    local d
    for d in db sessions logs backups tmp run; do
        install -d -m 750 -o "$TAWLA_USER" -g "$TAWLA_USER" "$TAWLA_STORAGE/$d"
    done
    install -d -m 755 -o "$TAWLA_USER" -g "$TAWLA_USER" "$TAWLA_UPLOADS"
    install -d -m 750 -o root -g adm "$TAWLA_LOGS"
    ok "$TAWLA_BASE, $TAWLA_DATA"
}

backup_before_update() {
    if [ "$ACTION" != update ] || [ ! -f "$TAWLA_APP/app/cli.php" ] || [ ! -x /usr/local/bin/tawla ]; then return 0; fi
    step "Backup before the update"
    local out
    if out=$(/usr/local/bin/tawla backup --auto 2>&1); then
        ok "${out##*$'\n'}"
    else
        warn "No backup now: ${out##*$'\n'}"
    fi
}

install_release() {
    step "Files"
    NEW_RELEASE="$TAWLA_BASE/releases/$TAWLA_VERSION"
    [ -e "$NEW_RELEASE" ] && NEW_RELEASE="$NEW_RELEASE-$(date +%s)"
    mkdir -p "$NEW_RELEASE"
    cp -a "$STAGE/." "$NEW_RELEASE/"
    rm -rf "$NEW_RELEASE/storage" "$NEW_RELEASE/public/uploads" "$NEW_RELEASE/config.php"
    ln -s "$TAWLA_ETC/config.php" "$NEW_RELEASE/config.php"
    chown -R root:root "$NEW_RELEASE"
    find "$NEW_RELEASE" -type d -exec chmod 755 {} +
    find "$NEW_RELEASE" -type f -exec chmod 644 {} +
    chmod 755 "$NEW_RELEASE/tools/server/install.sh" "$NEW_RELEASE/tools/server/tawla-domains" "$NEW_RELEASE/tools/server/tawla"
    ok "$TAWLA_VERSION"
}

write_config() {
    [ -n "${AI_TOKEN:-}" ] || AI_TOKEN=$(openssl rand -hex 24)
    local tmp ips_php="" ip base
    for ip in $SERVER_IPS; do ips_php="$ips_php'$ip', "; done
    if [ "$SSL" = 1 ]; then
        # https as soon as the certificate is in place (the installer and the café address helper mark it)
        base="(is_file('$TAWLA_HTTPS_MARK') ? 'https' : 'http') . '://$DOMAIN'"
    else
        base="'http://$DOMAIN'"
    fi
    tmp=$(mktemp "$TAWLA_ETC/.config.XXXXXX")
    cat >"$tmp" <<EOF
<?php
// Tawla — written by the installer from /etc/tawla/tawla.env (written again on every update).
// Your own settings go in $TAWLA_ETC/config.local.php, for example: <?php return ['max_upload_mb' => 15];
\$config = [
    'base_url'   => $base,
    'storage'    => '$TAWLA_STORAGE',
    'uploads'    => '$TAWLA_UPLOADS',
    'timezone'   => '$TIMEZONE',
    'server_ips' => [${ips_php%, }],
    'bgremove'   => [
        'url'        => 'http://127.0.0.1:$AI_PORT',
        'token'      => '$AI_TOKEN',
        'python'     => '',
        'models_dir' => '$TAWLA_MODELS',
        'model'      => 'silueta',
    ],
];
if (is_file('$TAWLA_ETC/config.local.php')) {
    \$config = array_replace_recursive(\$config, (array) require '$TAWLA_ETC/config.local.php');
}
return \$config;
EOF
    chown root:"$TAWLA_USER" "$tmp"
    chmod 640 "$tmp"
    php -l "$tmp" >/dev/null 2>&1 || die "The configuration could not be written."
    mv -f "$tmp" "$TAWLA_ETC/config.php"
}

save_env() {
    tawla_env_set DOMAIN "$DOMAIN"
    tawla_env_set EMAIL "$EMAIL"
    tawla_env_set SERVER_IPS "$SERVER_IPS"
    tawla_env_set TIMEZONE_SAVED "$TIMEZONE"
    tawla_env_set SSL "$SSL"
    tawla_env_set AI "$AI"
    tawla_env_set AI_MODELS "${AI_MODELS:-}"
    tawla_env_set AI_TOKEN "$AI_TOKEN"
    tawla_env_set ACME_SERVER "$ACME_SERVER"
    tawla_env_set PHPV "$PHPV"
    tawla_env_set UPDATE_URL "${UPDATE_URL:-}"
    tawla_env_set VERSION "$TAWLA_VERSION"
}

# ---------------------------------------------------------------- PHP-FPM of its own
php_fpm() {
    step "PHP for Tawla (its own PHP-FPM)"
    local children=$((MEM_MB / 256))
    [ "$children" -lt 3 ] && children=3
    [ "$children" -gt 12 ] && children=12
    cat >/usr/local/lib/tawla/php-fpm <<'EOF'
#!/bin/sh
# Starts Tawla's PHP-FPM with the PHP version installed now (keeps working after a PHP upgrade).
v=$(php -r 'echo PHP_MAJOR_VERSION, ".", PHP_MINOR_VERSION;' 2>/dev/null)
bin=/usr/sbin/php-fpm$v
[ -x "$bin" ] || bin=$(ls /usr/sbin/php-fpm* 2>/dev/null | sort -V | tail -n 1)
[ -n "$bin" ] || { echo "php-fpm is not installed" >&2; exit 1; }
exec "$bin" "$@"
EOF
    chmod 755 /usr/local/lib/tawla/php-fpm
    cat >"$TAWLA_ETC/php-fpm.conf" <<EOF
; Tawla — its own PHP-FPM, separate from the system's php-fpm (and from MADIX NEXUS).
; Written by the installer.
[global]
pid = /run/tawla/php-fpm.pid
error_log = $TAWLA_LOGS/php-fpm.log
log_level = notice
emergency_restart_threshold = 10
emergency_restart_interval = 1m
process_control_timeout = 20s

[tawla]
user = $TAWLA_USER
group = $TAWLA_USER
listen = $TAWLA_SOCK
listen.owner = www-data
listen.group = www-data
listen.mode = 0660
pm = ondemand
pm.max_children = $children
pm.process_idle_timeout = 20s
pm.max_requests = 500
request_terminate_timeout = 300
catch_workers_output = yes
decorate_workers_output = no
env[PATH] = /usr/local/bin:/usr/bin:/bin
php_admin_flag[log_errors] = on
php_admin_value[error_log] = $TAWLA_STORAGE/logs/php-error.log
php_admin_value[memory_limit] = 384M
php_admin_value[upload_max_filesize] = 25M
php_admin_value[post_max_size] = 30M
php_admin_value[max_execution_time] = 180
php_admin_value[max_input_time] = 120
php_admin_value[upload_tmp_dir] = $TAWLA_STORAGE/tmp
php_admin_value[sys_temp_dir] = $TAWLA_STORAGE/tmp
php_admin_value[session.save_path] = $TAWLA_STORAGE/sessions
php_admin_value[open_basedir] = $TAWLA_BASE/:$TAWLA_DATA/:$TAWLA_ETC/
php_admin_flag[expose_php] = off
EOF
    chmod 644 "$TAWLA_ETC/php-fpm.conf"
    quiet /usr/local/lib/tawla/php-fpm -t --fpm-config "$TAWLA_ETC/php-fpm.conf" || die "PHP-FPM settings are not valid. Details: $LOG_FILE"
    cat >/etc/systemd/system/tawla-php.service <<EOF
[Unit]
Description=Tawla café menus: PHP-FPM
After=network.target

[Service]
Type=notify
ExecStartPre=/usr/local/lib/tawla/php-fpm -t --fpm-config $TAWLA_ETC/php-fpm.conf
ExecStart=/usr/local/lib/tawla/php-fpm --nodaemonize --fpm-config $TAWLA_ETC/php-fpm.conf
ExecReload=/bin/kill -USR2 \$MAINPID
RuntimeDirectory=tawla
RuntimeDirectoryMode=0755
RuntimeDirectoryPreserve=restart
Restart=always
RestartSec=2
# the other sites on this server come first
Nice=3
OOMScoreAdjust=300

[Install]
WantedBy=multi-user.target
EOF
    systemctl daemon-reload
    ok "Its own PHP-FPM: up to $children workers, started on demand"
}

php_start() {
    systemctl enable tawla-php.service >/dev/null 2>&1 || true
    if systemctl is-active --quiet tawla-php.service; then
        # graceful: running requests finish; the new code and settings serve the next ones
        systemctl reload tawla-php.service || systemctl restart tawla-php.service || die "Tawla's PHP-FPM does not start. Details: journalctl -u tawla-php"
    else
        systemctl start tawla-php.service || die "Tawla's PHP-FPM does not start. Details: journalctl -u tawla-php"
    fi
    for _ in $(seq 1 20); do
        [ -S "$TAWLA_SOCK" ] && return 0
        sleep 1
    done
    die "Tawla's PHP-FPM socket is missing. Details: journalctl -u tawla-php"
}

# ---------------------------------------------------------------- database and first administrator
new_cli() { runuser -u "$TAWLA_USER" -- php "$NEW_RELEASE/app/cli.php" "$@"; }

database() {
    step "Database"
    local out
    # the new code brings the database up to date before it is switched on
    out=$(new_cli status 2>&1) || die "The database could not be prepared: ${out##*$'\n'}. Details: $LOG_FILE"
    log "$out"
    if grep -q '^setup needed: yes' <<<"$out"; then
        ADMIN_USER=${ADMIN_USER:-admin}
        if [ -n "$ADMIN_PASS" ]; then
            # in the environment, not on the command line (process lists show those)
            out=$(TAWLA_PASSWORD=$ADMIN_PASS new_cli create-admin "$ADMIN_USER" --name=Admin 2>&1) \
                || die "The administrator could not be created: ${out##*$'\n'}"
        else
            out=$(new_cli create-admin "$ADMIN_USER" --name=Admin 2>&1) || die "The administrator could not be created: ${out##*$'\n'}"
            ADMIN_PASS=$(sed -n 's/^password: //p' <<<"$out")
            PASS_GENERATED=1
        fi
        ADMIN_USER=$(sed -n 's/^username: //p' <<<"$out")
        ok "Administrator: $ADMIN_USER"
    else
        ADMIN_USER=""
        ADMIN_PASS=""
        ok "Up to date"
    fi
    if [ "$DEMO" = 1 ]; then
        if out=$(new_cli demo 2>&1); then
            DEMO_INFO=$(grep -E '^(username|password):' <<<"$out" | tr '\n' ' ' | xargs || true)
            # the password goes to the screen and /root/tawla.txt, not to the log
            printf '    %s✔%s %s\n' "$C_OK" "$C_OFF" "Demo café: /demo ($DEMO_INFO)"
            log "ok: Demo café: /demo"
        else
            warn "The demo café was not created: ${out##*$'\n'}"
        fi
    fi
}

switch_release() {
    local tmp="$TAWLA_BASE/.current.$$" keep=0 r cur
    ln -sfn "$NEW_RELEASE" "$tmp"
    mv -Tf "$tmp" "$TAWLA_APP"
    # keep the three newest releases (the running one always)
    cur=$(readlink -f "$TAWLA_APP" || true)
    while read -r r; do
        [ -n "$r" ] || continue
        [ "$r" = "$cur" ] && continue
        keep=$((keep + 1))
        [ "$keep" -le 2 ] && continue
        rm -rf "$r"
    done < <(find "$TAWLA_BASE/releases" -mindepth 1 -maxdepth 1 -type d -printf '%T@ %p\n' | sort -rn | cut -d' ' -f2-)
}

# ---------------------------------------------------------------- Apache
apache_files() {
    install -d -m 755 "$TAWLA_APACHE"
    cat >"$TAWLA_APACHE/app.conf" <<EOF
# Tawla — shared by every Tawla site (the platform and the café addresses). Written by the installer.
DocumentRoot $TAWLA_APP/public
<Directory $TAWLA_BASE>
    # $TAWLA_APP is a link to the version in use
    Options FollowSymLinks
    AllowOverride None
    Require all denied
</Directory>
<Directory $TAWLA_APP/public>
    Options FollowSymLinks
    AllowOverride None
    Require all granted
    DirectoryIndex index.php
    FallbackResource /index.php
</Directory>
<DirectoryMatch "^$TAWLA_BASE/releases/[^/]+/public">
    Options FollowSymLinks
    AllowOverride None
    Require all granted
    DirectoryIndex index.php
    FallbackResource /index.php
</DirectoryMatch>
Alias /uploads/ $TAWLA_UPLOADS/
<Directory $TAWLA_UPLOADS>
    Options None
    AllowOverride None
    Require all granted
    FallbackResource disabled
    <FilesMatch "\.(?i:php[0-9]?|phtml|phar|pht|shtml|cgi|pl|py|sh)$">
        Require all denied
    </FilesMatch>
</Directory>
<IfModule proxy_fcgi_module>
    <FilesMatch "\.php$">
        SetHandler "proxy:unix:$TAWLA_SOCK|fcgi://tawla"
    </FilesMatch>
</IfModule>
<IfModule !proxy_fcgi_module>
    <FilesMatch "\.php$">
        Require all denied
    </FilesMatch>
</IfModule>
<IfModule mod_headers.c>
    Header always set X-Content-Type-Options nosniff
</IfModule>
<IfModule setenvif_module>
    # MADIX NEXUS measures the speed of its own pages: Tawla's requests stay out of it
    SetEnvIf Request_URI "^" madix_static
</IfModule>
ErrorLog \${APACHE_LOG_DIR}/tawla-error.log
CustomLog \${APACHE_LOG_DIR}/tawla-access.log vhost_combined
EOF
    cat >"$TAWLA_APACHE/acme.conf" <<EOF
# Tawla — Let's Encrypt checks for Tawla's names. Written by the installer.
Alias /.well-known/acme-challenge/ $TAWLA_ACME/.well-known/acme-challenge/
<Directory $TAWLA_ACME/.well-known/acme-challenge>
    Options None
    AllowOverride None
    ForceType text/plain
    Require all granted
</Directory>
EOF
    cat >"$TAWLA_APACHE/tls.conf" <<'EOF'
# Tawla — HTTPS settings of Tawla's sites. Written by the installer.
SSLProtocol all -SSLv3 -TLSv1 -TLSv1.1
SSLHonorCipherOrder off
<IfModule http2_module>
    Protocols h2 http/1.1
</IfModule>
<IfModule mod_headers.c>
    Header always set Strict-Transport-Security "max-age=15552000"
</IfModule>
EOF
    local cert="$LE_LIVE/$TAWLA_CERT"
    cat >/etc/apache2/sites-available/tawla.conf <<EOF
# Tawla — the platform: admin panel, landing page, cafés on /<café>. Written by the installer.
<VirtualHost *:80>
    ServerName $DOMAIN
    Include $TAWLA_APACHE/acme.conf
    <IfFile $cert/fullchain.pem>
        RewriteEngine On
        RewriteCond %{REQUEST_URI} !^/\.well-known/acme-challenge/
        RewriteRule ^ https://$DOMAIN%{REQUEST_URI} [R=301,L]
    </IfFile>
    Include $TAWLA_APACHE/app.conf
</VirtualHost>
<IfModule ssl_module>
<IfFile $cert/fullchain.pem>
<VirtualHost *:443>
    ServerName $DOMAIN
    SSLEngine on
    SSLCertificateFile $cert/fullchain.pem
    SSLCertificateKeyFile $cert/privkey.pem
    Include $TAWLA_APACHE/tls.conf
    Include $TAWLA_APACHE/app.conf
</VirtualHost>
</IfFile>
</IfModule>
EOF
}

apache() {
    step "Apache"
    local m need=(rewrite headers setenvif alias dir proxy proxy_fcgi) enabled=()
    [ "$SSL" = 1 ] && need+=(ssl)
    apache_tx_begin
    apache_tx_keep "$TAWLA_APACHE"
    apache_tx_keep /etc/apache2/sites-available/tawla.conf
    for m in "${need[@]}"; do
        if [ ! -e "/etc/apache2/mods-enabled/$m.load" ]; then
            if ! quiet a2enmod -q "$m"; then
                apache_tx_restore
                apache_tx_end
                die "The Apache module $m could not be enabled. Details: $LOG_FILE"
            fi
            enabled+=("$m")
        fi
    done
    apache_files
    ln -sfn ../sites-available/tawla.conf /etc/apache2/sites-enabled/tawla.conf
    if ! apache_tx_apply; then
        die "Apache did not take Tawla's site, so nothing was changed there: $APACHE_ERROR. Details: $LOG_FILE"
    fi
    systemctl enable apache2 >/dev/null 2>&1 || true
    if [ ${#enabled[@]} -gt 0 ]; then ok "Apache modules enabled: ${enabled[*]}"; fi
    ok "Site $DOMAIN (the other sites were checked: they answer as before)"
    if command -v ufw >/dev/null 2>&1 && ufw status 2>/dev/null | grep -q '^Status: active'; then
        if ! ufw status 2>/dev/null | grep -qE '^(80|80/tcp|Apache|Apache Full|WWW|WWW Full)[[:space:]]'; then
            if quiet ufw allow 80/tcp; then ok "Firewall: port 80 opened"; else warn "Firewall: port 80 could not be opened (ufw allow 80/tcp)"; fi
        fi
        if [ "$SSL" = 1 ] && ! ufw status 2>/dev/null | grep -qE '^(443|443/tcp|Apache Full|Apache Secure|WWW Full|WWW Secure)[[:space:]]'; then
            if quiet ufw allow 443/tcp; then ok "Firewall: port 443 opened"; else warn "Firewall: port 443 could not be opened (ufw allow 443/tcp)"; fi
        fi
    fi
    return 0
}

# ---------------------------------------------------------------- HTTPS for the platform
ssl() {
    step "HTTPS certificate"
    if [ "$SSL" != 1 ]; then
        https_mark
        warn "Off (--no-ssl): the platform works on http://$DOMAIN"
        return 0
    fi
    if cert_ok "$TAWLA_CERT" 21 "$DOMAIN"; then
        https_mark
        ok "https://$DOMAIN (renews automatically)"
        return 0
    fi
    if ! reach "$DOMAIN"; then
        https_mark
        HTTPS_WAIT=dns
        warn "$DOMAIN does not lead to this server yet (it points to: $REACH_IPS; this server: ${SERVER_IPS:-?})."
        warn "Add the DNS record  $DOMAIN  A  ${SERVER_IPS%% *}  : the certificate is then taken by itself within minutes."
        return 0
    fi
    if cert_issue "$TAWLA_CERT" "$DOMAIN"; then
        apache_tx_begin
        if apache_tx_apply; then
            rm -f "$TAWLA_STATE/platform-cert"
            https_mark
            ok "https://$DOMAIN (renews automatically)"
        else
            warn "Apache did not take the certificate: $APACHE_ERROR"
        fi
    else
        https_mark
        HTTPS_WAIT=retry
        warn "The certificate was not issued: $CERT_ERROR"
        warn "It is tried again by itself. Meanwhile the platform works on http://$DOMAIN"
    fi
}

# ---------------------------------------------------------------- café addresses helper, tools, timers
tools() {
    step "Café addresses, backups, the tawla command"
    install -m 644 "$NEW_RELEASE/tools/server/lib.sh" /usr/local/lib/tawla/lib.sh
    install -m 755 "$NEW_RELEASE/tools/server/tawla-domains" /usr/local/sbin/tawla-domains
    install -m 755 "$NEW_RELEASE/tools/server/tawla" /usr/local/bin/tawla
    cat >/etc/systemd/system/tawla-domains.service <<'EOF'
[Unit]
Description=Tawla: café addresses (Apache sites and HTTPS certificates)
After=network-online.target apache2.service tawla-php.service
Wants=network-online.target

[Service]
Type=oneshot
ExecStart=/usr/local/sbin/tawla-domains
Nice=10
IOSchedulingClass=idle
TimeoutStartSec=20min
EOF
    cat >/etc/systemd/system/tawla-domains.timer <<'EOF'
[Unit]
Description=Tawla: look at café addresses every minute

[Timer]
OnBootSec=90s
OnUnitInactiveSec=60s
AccuracySec=10s

[Install]
WantedBy=timers.target
EOF
    cat >/etc/systemd/system/tawla-domains.path <<EOF
[Unit]
Description=Tawla: an address was changed in the admin panel

[Path]
PathChanged=$TAWLA_STORAGE/run/domains.trigger
Unit=tawla-domains.service

[Install]
WantedBy=paths.target
EOF
    cat >/etc/systemd/system/tawla-backup.service <<'EOF'
[Unit]
Description=Tawla: daily backup (database and photos)

[Service]
Type=oneshot
ExecStart=/usr/local/bin/tawla backup --auto
Nice=15
IOSchedulingClass=idle
EOF
    cat >/etc/systemd/system/tawla-backup.timer <<'EOF'
[Unit]
Description=Tawla: daily backup

[Timer]
OnCalendar=*-*-* 03:47:00
RandomizedDelaySec=15min
Persistent=true

[Install]
WantedBy=timers.target
EOF
    cat >/etc/logrotate.d/tawla <<EOF
$TAWLA_LOGS/*.log {
    weekly
    rotate 8
    compress
    delaycompress
    missingok
    notifempty
    copytruncate
}
$TAWLA_STORAGE/logs/*.log {
    su $TAWLA_USER $TAWLA_USER
    weekly
    rotate 8
    compress
    delaycompress
    missingok
    notifempty
    copytruncate
}
EOF
    systemctl daemon-reload
    systemctl enable --now tawla-domains.timer tawla-domains.path tawla-backup.timer >/dev/null 2>&1 \
        || warn "The timers did not start. Details: systemctl status tawla-domains.timer"
    ok "Café addresses: looked at every minute, and right after a change in the admin panel"
    ok "Backup every night (between 03:47 and 04:02), the 14 newest are kept"
    ok "Command: tawla"
}

# ---------------------------------------------------------------- AI background removal
ai() {
    step "Background removal for photos (local AI)"
    if [ "$AI" != 1 ]; then
        systemctl disable --now tawla-ai.service >/dev/null 2>&1 || true
        if [ "$AI_LOW_MEM" = 1 ]; then
            warn "Off: this server has $MEM_MB MB of memory (1.5 GB or more is advised). To turn it on anyway: tawla ai on"
        else
            warn "Off. To turn it on: tawla ai on"
        fi
        return 0
    fi
    if ai_setup "$AI_MODELS_ARG"; then
        ok "Models: $AI_MODELS (memory limit ${AI_MEMORY} MB, freed after 15 minutes without use)"
    else
        systemctl disable --now tawla-ai.service >/dev/null 2>&1 || true
        AI=0
        warn "Background removal is off for now. To try again: tawla ai on"
    fi
}

# ---------------------------------------------------------------- final checks
verify() {
    step "Checks"
    local code url=http://$DOMAIN/panel reg
    if [ -f "$TAWLA_HTTPS_MARK" ]; then
        url=https://$DOMAIN/panel
        if cert_served "$DOMAIN" "$TAWLA_CERT"; then
            code=$(curl -sk -o /dev/null -w '%{http_code}' --max-time 20 --noproxy '*' --resolve "$DOMAIN:443:127.0.0.1" "$url" || true)
        else
            code="with another site's certificate"
        fi
    else
        code=$(curl -s -o /dev/null -w '%{http_code}' --max-time 20 --noproxy '*' -H "Host: $DOMAIN" "http://127.0.0.1/panel" || true)
    fi
    if [ "$code" = 200 ]; then
        ok "$url answers"
    else
        warn "$url answered: $code. Details: /var/log/apache2/tawla-error.log, $TAWLA_STORAGE/logs/"
        FAILED=1
    fi
    if [ -n "$SITES_BEFORE" ]; then
        if reg=$(apache_regressed "$SITES_BEFORE"); then
            warn "Another site on this server does not answer as before: $reg"
            FAILED=1
        else
            ok "The other sites on this server answer as before ($(printf '%s\n' "$SITES_BEFORE" | awk '{print $2}' | sort -u | xargs))"
        fi
    fi
}

summary() {
    local scheme=http ip=${SERVER_IPS%% *}
    [ -f "$TAWLA_HTTPS_MARK" ] && scheme=https
    if [ "$ACTION" = install ] && [ -n "$ADMIN_USER" ]; then
        (
            umask 077
            {
                printf 'Tawla — %s\n' "$(date '+%F %T')"
                printf 'Panel:     https://%s/panel\n' "$DOMAIN"
                printf 'Username:  %s\n' "$ADMIN_USER"
                if [ "$PASS_GENERATED" = 1 ]; then printf 'Password:  %s\n' "$ADMIN_PASS"; fi
                if [ -n "$DEMO_INFO" ]; then printf 'Demo café: /demo (%s)\n' "$DEMO_INFO"; fi
            } >"$CRED_FILE"
        )
    fi
    printf '\n%s==== Tawla %s is ready ====%s\n' "$C_HEAD" "$TAWLA_VERSION" "$C_OFF"
    printf '  Panel:        %s://%s/panel\n' "$scheme" "$DOMAIN"
    if [ "$ACTION" = install ] && [ -n "$ADMIN_USER" ]; then
        printf '  Username:     %s\n' "$ADMIN_USER"
        if [ "$PASS_GENERATED" = 1 ]; then
            printf '  Password:     %s   (also in %s)\n' "$ADMIN_PASS" "$CRED_FILE"
        fi
    fi
    if [ "$scheme" = http ] && [ "$SSL" = 1 ]; then
        if [ "$HTTPS_WAIT" = dns ]; then
            printf '  HTTPS:        by itself, as soon as %s points to this server\n' "$DOMAIN"
        else
            printf '  HTTPS:        tried again by itself (tawla status shows how it goes)\n'
        fi
    fi
    printf '  Café menus:   %s://%s/<café>, or their own address (admin panel → café → menu address)\n' "$scheme" "$DOMAIN"
    printf '  Subdomains:   with the DNS record  *.%s  A  %s  cafés can have  name.%s\n' "$DOMAIN" "${ip:-<server address>}" "$DOMAIN"
    printf '  Command:      tawla status · tawla domains · tawla backup · tawla update\n'
    printf '  Install log:  %s\n\n' "$LOG_FILE"
}

# ---------------------------------------------------------------- main
main() {
    parse_args "$@"
    [ "$(id -u)" -eq 0 ] || early_die "Run as root:  sudo bash $0"
    trap cleanup EXIT
    trap on_error ERR
    load_payload
    # shellcheck source=lib.sh
    . "$STAGE/tools/server/lib.sh"
    TAWLA_LOG_FILE=""
    printf '%sTawla %s%s\n' "$C_HEAD" "$TAWLA_VERSION" "$C_OFF"
    preflight
    settings
    packages
    users_and_folders
    backup_before_update
    install_release
    write_config
    save_env
    php_fpm
    database
    switch_release
    php_start
    apache
    ssl
    tools
    ai
    tawla_env_set AI "$AI"
    verify
    # the café address helper may run again (it was kept waiting while Apache was changed)
    exec 7>&-
    systemctl start --no-block tawla-domains.service >/dev/null 2>&1 || true
    summary
    [ "$FAILED" = 0 ] || exit 2
}

main "$@"
exit 0
