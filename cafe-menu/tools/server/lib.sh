# shellcheck shell=bash disable=SC2034
#
# Tawla — shell functions shared by the installer, the `tawla` command and the
# café address helper (tawla-domains).
#
# Rule for everything here: Tawla lives next to other sites on the same Apache
# (MADIX NEXUS). It adds its own files only, and every Apache change is checked
# (configtest), applied gracefully, and undone if any other site stops answering.

TAWLA_ETC=/etc/tawla
TAWLA_ENV=$TAWLA_ETC/tawla.env
TAWLA_BASE=/opt/tawla
TAWLA_APP=$TAWLA_BASE/current
TAWLA_DATA=/var/lib/tawla
TAWLA_STORAGE=$TAWLA_DATA/storage
TAWLA_UPLOADS=$TAWLA_DATA/uploads
TAWLA_ACME=$TAWLA_DATA/acme
TAWLA_MODELS=$TAWLA_DATA/models
TAWLA_STATE=$TAWLA_DATA/state
TAWLA_LOGS=/var/log/tawla
TAWLA_APACHE=/etc/apache2/tawla
TAWLA_USER=tawla
TAWLA_SOCK=/run/tawla/php-fpm.sock
TAWLA_CERT=tawla                       # certificate name of the platform address
LE_LIVE=/etc/letsencrypt/live

# ---------------------------------------------------------------- output
if [ -t 1 ]; then
    C_OK=$'\e[32m'; C_WARN=$'\e[33m'; C_ERR=$'\e[31m'; C_HEAD=$'\e[36;1m'; C_DIM=$'\e[2m'; C_OFF=$'\e[0m'
else
    C_OK=""; C_WARN=""; C_ERR=""; C_HEAD=""; C_DIM=""; C_OFF=""
fi
TAWLA_LOG_FILE=${TAWLA_LOG_FILE:-}

log()  { [ -n "$TAWLA_LOG_FILE" ] && printf '%s %s\n' "$(date '+%F %T')" "$*" >>"$TAWLA_LOG_FILE" 2>/dev/null; return 0; }
say()  { printf '%s\n' "$*"; log "$*"; }
ok()   { printf '    %s✔%s %s\n' "$C_OK" "$C_OFF" "$*"; log "ok: $*"; }
warn() { printf '    %s!%s %s\n' "$C_WARN" "$C_OFF" "$*"; log "warn: $*"; }
die()  { printf '\n%s✘ %s%s\n' "$C_ERR" "$*" "$C_OFF" >&2; log "error: $*"; exit 1; }

# run a command with its output in the log only
quiet() {
    log "\$ $*"
    if [ -n "$TAWLA_LOG_FILE" ]; then
        "$@" </dev/null >>"$TAWLA_LOG_FILE" 2>&1
    else
        "$@" </dev/null >/dev/null 2>&1
    fi
}

tawla_load_env() {
    # shellcheck disable=SC1090
    [ -f "$TAWLA_ENV" ] && . "$TAWLA_ENV"
    return 0
}

# set KEY=VALUE in tawla.env (values are written shell-quoted)
tawla_env_set() {
    local key=$1 val=$2 tmp
    mkdir -p "$TAWLA_ETC"
    touch "$TAWLA_ENV"
    tmp=$(mktemp "$TAWLA_ETC/.env.XXXXXX")
    grep -v "^$key=" "$TAWLA_ENV" >"$tmp" || true
    printf '%s=%q\n' "$key" "$val" >>"$tmp"
    chmod 600 "$tmp"
    mv -f "$tmp" "$TAWLA_ENV"
}

# the app's command line, as the tawla user
tawla_cli() { runuser -u "$TAWLA_USER" -- php "$TAWLA_APP/app/cli.php" "$@"; }

php_version() { php -r 'echo PHP_MAJOR_VERSION, ".", PHP_MINOR_VERSION;' 2>/dev/null; }

# ---------------------------------------------------------------- Apache: what is configured
# Every name Apache answers to: "port<TAB>name<TAB>config file" (aliases and wildcard aliases too).
apache_vhosts() {
    apache2ctl -S 2>/dev/null | awk '
        function emit(p, n, f) { if (n != "") print p "\t" tolower(n) "\t" f }
        function file(s) { gsub(/[()]/, "", s); sub(/:[0-9]+$/, "", s); return s }
        /^[^ \t]+:[0-9]+[ \t]/ {
            n = split($1, a, ":"); port = a[n]
            if ($2 != "is") { cur = file($3); emit(port, $2, cur) }
            next
        }
        /^[ \t]+port [0-9]+ namevhost / { port = $2; cur = file($5); emit(port, $4, cur); next }
        /^[ \t]+wild alias / { emit(port, $3, cur); next }
        /^[ \t]+alias / { emit(port, $2, cur); next }
    '
}

is_tawla_site() {
    case "$(basename "$1")" in
        tawla.conf | tawla-d-*.conf) return 0 ;;
    esac
    return 1
}

# Another site (not Tawla) answers to NAME: prints its config file and returns 0.
apache_owner() {
    local name=$1 port n f
    name=$(printf '%s' "$name" | tr '[:upper:]' '[:lower:]')
    while IFS=$'\t' read -r port n f; do
        [ -n "$n" ] || continue
        is_tawla_site "$f" && continue
        # shellcheck disable=SC2053
        if [ "$n" = "$name" ] || { [[ "$n" == *"*"* ]] && [[ "$name" == $n ]]; }; then
            printf '%s' "$f"
            return 0
        fi
    done <<<"${APACHE_VHOSTS_CACHE-$(apache_vhosts)}"
    return 1
}

# The other sites (not Tawla) to watch while Apache changes: "port name" lines.
apache_watch_list() {
    apache_vhosts | awk -F'\t' '$2 !~ /\*/ && $3 !~ /\/tawla(-d-[^\/]*)?\.conf$/ && !seen[$1 FS $2]++ && n++ < 8 { print $1 " " $2 }'
}

# HTTP status the site NAME answers with on this server (000: no answer)
site_code() {
    local port=$1 name=$2
    if [ "$port" = 443 ]; then
        curl -sk -o /dev/null -w '%{http_code}' --max-time 10 --noproxy '*' --resolve "$name:443:127.0.0.1" "https://$name/" 2>/dev/null || true
    else
        curl -s -o /dev/null -w '%{http_code}' --max-time 10 --noproxy '*' -H "Host: $name" "http://127.0.0.1:$port/" 2>/dev/null || true
    fi
}

# "port name code" for every watched site
apache_probe() {
    local port name
    while read -r port name; do
        [ -n "$name" ] || continue
        printf '%s %s %s\n' "$port" "$name" "$(site_code "$port" "$name")"
    done <<<"$(apache_watch_list)"
}

bad_code() { case "$1" in 000 | 5??) return 0 ;; esac; return 1; }

# a site that answered before and does not now (or now fails with 5xx) → prints it, returns 0
apache_regressed() {
    local before=$1 port name code now
    while read -r port name code; do
        [ -n "$name" ] || continue
        bad_code "$code" && continue
        for _ in 1 2 3; do
            now=$(site_code "$port" "$name")
            bad_code "$now" || continue 2
            sleep 2
        done
        printf '%s:%s answered %s, now %s' "$name" "$port" "$code" "$now"
        return 0
    done <<<"$before"
    return 1
}

# ---------------------------------------------------------------- Apache: changing it safely
# apache_tx_begin; change files (apache_tx_keep PATH before touching each file outside *-enabled);
# apache_tx_apply → configtest, graceful reload, other sites still answer; otherwise everything is put back.
APACHE_TX=""
APACHE_TX_BEFORE=""

apache_tx_begin() {
    APACHE_TX=$(mktemp -d /tmp/tawla-apache.XXXXXX)
    # the enabled sites, modules and confs are symlinks: keep them all
    tar -C /etc/apache2 -cf "$APACHE_TX/enabled.tar" sites-enabled mods-enabled conf-enabled 2>/dev/null
    : >"$APACHE_TX/kept"
    APACHE_TX_BEFORE=""
    if systemctl is-active --quiet apache2; then
        APACHE_TX_BEFORE=$(apache_probe)
    fi
}

# remember PATH as it is now (or that it does not exist), to put it back on failure
apache_tx_keep() {
    local p=$1 id
    [ -n "$APACHE_TX" ] || return 0
    grep -qxF "$p" "$APACHE_TX/kept" 2>/dev/null && return 0
    printf '%s\n' "$p" >>"$APACHE_TX/kept"
    id=$(printf '%s' "$p" | sha1sum | cut -c1-16)
    if [ -e "$p" ] || [ -L "$p" ]; then
        cp -a "$p" "$APACHE_TX/$id"
    fi
}

apache_tx_restore() {
    local p id
    [ -n "$APACHE_TX" ] || return 0
    while read -r p; do
        [ -n "$p" ] || continue
        id=$(printf '%s' "$p" | sha1sum | cut -c1-16)
        rm -rf "$p"
        if [ -e "$APACHE_TX/$id" ] || [ -L "$APACHE_TX/$id" ]; then
            mkdir -p "$(dirname "$p")"
            cp -a "$APACHE_TX/$id" "$p"
        fi
    done <"$APACHE_TX/kept"
    rm -rf /etc/apache2/sites-enabled /etc/apache2/mods-enabled /etc/apache2/conf-enabled
    tar -C /etc/apache2 -xf "$APACHE_TX/enabled.tar"
}

apache_tx_end() { [ -n "$APACHE_TX" ] && rm -rf "$APACHE_TX"; APACHE_TX=""; APACHE_TX_BEFORE=""; }

# → 0 when applied; on failure the old configuration is back and APACHE_ERROR says why
APACHE_ERROR=""
apache_tx_apply() {
    APACHE_ERROR=""
    local out reg
    if ! out=$(apache2ctl configtest 2>&1); then
        APACHE_ERROR="configtest: $(printf '%s' "$out" | grep -v '^Syntax OK' | head -n 3 | tr '\n' ' ')"
        log "apache: $APACHE_ERROR"
        apache_tx_restore
        apache_tx_end
        return 1
    fi
    if ! systemctl is-active --quiet apache2; then
        systemctl start apache2 >/dev/null 2>&1 || true
        apache_tx_end
        return 0
    fi
    if ! systemctl reload apache2 >/dev/null 2>&1; then
        APACHE_ERROR="reload failed"
        apache_tx_restore
        systemctl reload apache2 >/dev/null 2>&1 || systemctl restart apache2 >/dev/null 2>&1 || true
        apache_tx_end
        return 1
    fi
    sleep 1
    if reg=$(apache_regressed "$APACHE_TX_BEFORE"); then
        APACHE_ERROR="another site stopped answering ($reg); change undone"
        log "apache: $APACHE_ERROR"
        apache_tx_restore
        systemctl reload apache2 >/dev/null 2>&1 || systemctl restart apache2 >/dev/null 2>&1 || true
        apache_tx_end
        return 1
    fi
    apache_tx_end
    return 0
}

# ---------------------------------------------------------------- reachability and certificates
# the server's own public addresses (from tawla.env, else found now)
server_ips() {
    if [ -n "${SERVER_IPS:-}" ]; then
        printf '%s' "$SERVER_IPS"
        return
    fi
    detect_ips
}

is_public_ip() {
    case "$1" in
        10.* | 127.* | 0.* | 169.254.* | 192.168.* | 172.1[6-9].* | 172.2[0-9].* | 172.3[01].*) return 1 ;;
        100.6[4-9].* | 100.[7-9][0-9].* | 100.1[01][0-9].* | 100.12[0-7].*) return 1 ;;
        ::1 | fe80:* | fc* | fd*) return 1 ;;
    esac
    return 0
}

detect_ips() {
    local ip found=""
    for ip in $(ip -o addr show scope global 2>/dev/null | awk '{print $4}' | cut -d/ -f1); do
        is_public_ip "$ip" && found="$found $ip"
    done
    if ! printf '%s' "$found" | grep -q '\.'; then
        # behind NAT (cloud): ask what address the world sees
        for u in https://api.ipify.org https://ifconfig.me/ip https://icanhazip.com; do
            ip=$(curl -4 -fsS --max-time 8 "$u" 2>/dev/null | tr -d '[:space:]' || true)
            if [[ "$ip" =~ ^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
                found="$ip$found"
                break
            fi
        done
    fi
    printf '%s' "$found" | xargs
}

# every address NAME points to (ahostsv6 also lists IPv4 as ::ffff:a.b.c.d: those are left out)
resolve_all() { { getent ahostsv4 "$1"; getent ahostsv6 "$1"; true; } 2>/dev/null | awk '$1 !~ /^::ffff:/ {print $1}' | sort -u | xargs; }

# reach NAME → 0 when every address NAME points to leads to this server: one of the server's own addresses, or an
# address (a CDN, a NAT) through which a test file put under /.well-known/acme-challenge/ comes back.
# One stray record (a registrar's parking address next to the right one) is enough for Let's Encrypt to fail,
# so all of them must lead here. REACH_IPS: every address NAME points to ("-": none).
REACH_IPS=""
reach() {
    local name=$1 ip ips tok="" got good=0 bad=0 v6=0 at
    ips=" $(server_ips) "
    REACH_IPS=$(resolve_all "$name")
    [ -n "$REACH_IPS" ] || { REACH_IPS="-"; return 1; }
    ip -6 route show default 2>/dev/null | grep -q . && v6=1
    for ip in $REACH_IPS; do
        if [[ "$ips" == *" $ip "* ]]; then
            good=$((good + 1))
            continue
        fi
        # an IPv6 address cannot be tried from a server without IPv6
        [[ "$ip" == *:* ]] && [ "$v6" = 0 ] && continue
        if [ -z "$tok" ]; then
            mkdir -p "$TAWLA_ACME/.well-known/acme-challenge"
            tok="tawla-check-$(head -c 12 /dev/urandom | od -An -tx1 | tr -d ' \n')"
            printf '%s' "$tok" >"$TAWLA_ACME/.well-known/acme-challenge/$tok"
            chmod 644 "$TAWLA_ACME/.well-known/acme-challenge/$tok"
        fi
        at=$ip
        [[ "$ip" == *:* ]] && at="[$ip]"
        got=$(curl -fsS --max-time 8 --noproxy '*' --resolve "$name:80:$at" "http://$name/.well-known/acme-challenge/$tok" 2>/dev/null || true)
        if [ "$got" = "$tok" ]; then good=$((good + 1)); else bad=$((bad + 1)); fi
    done
    [ -n "$tok" ] && rm -f "$TAWLA_ACME/.well-known/acme-challenge/$tok"
    [ "$bad" = 0 ] && [ "$good" -gt 0 ]
}

# The platform's links use https once its certificate is in place (config.php looks for this file).
TAWLA_HTTPS_MARK=$TAWLA_ETC/https
https_mark() {
    if [ "${SSL:-1}" = 1 ] && [ -n "${DOMAIN:-}" ] && [[ " $(cert_names "$TAWLA_CERT") " == *" $DOMAIN "* ]]; then
        if [ ! -f "$TAWLA_HTTPS_MARK" ]; then
            printf 'https\n' >"$TAWLA_HTTPS_MARK"
            chmod 644 "$TAWLA_HTTPS_MARK"
            log "platform links: https"
        fi
    elif [ -f "$TAWLA_HTTPS_MARK" ]; then
        rm -f "$TAWLA_HTTPS_MARK"
        log "platform links: http"
    fi
    return 0
}

# the names a certificate covers (sorted, one line), empty when there is none
cert_names() {
    local f="$LE_LIVE/$1/cert.pem"
    [ -f "$f" ] || return 0
    openssl x509 -in "$f" -noout -ext subjectAltName 2>/dev/null | grep -o 'DNS:[^,]*' | cut -d: -f2 | tr -d ' ' | sort | xargs || true
}

# the certificate is there, covers exactly NAMES and has more than DAYS days left
cert_ok() {
    local name=$1 days=$2; shift 2
    local want have
    want=$(printf '%s\n' "$@" | sort | xargs)
    have=$(cert_names "$name")
    [ -n "$have" ] && [ "$have" = "$want" ] || return 1
    openssl x509 -in "$LE_LIVE/$name/cert.pem" -noout -checkend $((days * 86400)) >/dev/null 2>&1
}

# cert_covers CERTNAME DAYS NAME → 0 when that certificate exists, is good DAYS more days and covers NAME
cert_covers() {
    local f="$LE_LIVE/$1/cert.pem"
    [ -f "$f" ] && openssl x509 -in "$f" -noout -checkend $(($2 * 86400)) >/dev/null 2>&1 || return 1
    [[ " $(cert_names "$1") " == *" $3 "* ]]
}

# cert_served NAME CERTNAME → 0 when Apache here answers NAME over HTTPS with that very certificate (not another
# site's, as the first HTTPS site would for a name it does not know)
cert_served() {
    local want served
    want=$(openssl x509 -in "$LE_LIVE/$2/cert.pem" -noout -fingerprint -sha256 2>/dev/null) || return 1
    served=$(timeout 15 openssl s_client -connect 127.0.0.1:443 -servername "$1" </dev/null 2>/dev/null \
        | openssl x509 -noout -fingerprint -sha256 2>/dev/null) || return 1
    [ -n "$want" ] && [ "$served" = "$want" ]
}

# https_ok NAME CERTNAME → 0 when, on top of that, the page answers
https_ok() {
    local code
    cert_served "$1" "$2" || return 1
    code=$(curl -sk -o /dev/null -w '%{http_code}' --max-time 15 --noproxy '*' --resolve "$1:443:127.0.0.1" "https://$1/robots.txt" 2>/dev/null || true)
    [ "$code" = 200 ]
}

# certbot output → short reason for the admin panel
CERT_ERROR=""
CERT_BUSY=0
cert_issue() { # cert_issue CERTNAME name...
    local cname=$1 out args d rc; shift
    CERT_ERROR=""
    CERT_BUSY=0
    args=(certonly --webroot -w "$TAWLA_ACME" --cert-name "$cname" --non-interactive --agree-tos
        --deploy-hook "systemctl reload apache2")
    for d in "$@"; do args+=(-d "$d"); done
    if [ -n "${EMAIL:-}" ]; then args+=(-m "$EMAIL"); else args+=(--register-unsafely-without-email); fi
    [ -n "${ACME_SERVER:-}" ] && args+=(--server "$ACME_SERVER")
    mkdir -p "$TAWLA_ACME/.well-known/acme-challenge"
    out=$(certbot "${args[@]}" 2>&1) && rc=0 || rc=$?
    log "certbot $cname ($*): rc=$rc"
    printf '%s\n' "$out" | tail -n 25 >>"${TAWLA_LOG_FILE:-/dev/null}" 2>/dev/null || true
    [ "$rc" = 0 ] && return 0
    if printf '%s' "$out" | grep -qi 'another instance of certbot is already running'; then
        CERT_BUSY=1
        CERT_ERROR="certbot busy"
        return 1
    fi
    local detail
    detail=$(printf '%s\n' "$out" | grep -m1 -i '^ *Detail:' | sed 's/^ *Detail: *//' | cut -c1-160 || true)
    if [ -z "$detail" ]; then
        detail=$(printf '%s\n' "$out" | grep -m1 -A1 '^An unexpected error occurred:' | tail -n 1 | cut -c1-160 || true)
        [ "$detail" = "An unexpected error occurred:" ] && detail=""
    fi
    if printf '%s' "$out" | grep -qi 'caa'; then
        CERT_ERROR="سجل CAA في DNS النطاق لا يسمح لـ Let's Encrypt بإصدار الشهادة"
    elif printf '%s' "$out" | grep -qiE 'too many|rateLimited|rate limit'; then
        CERT_ERROR="تجاوز حدّ المحاولات لدى Let's Encrypt، ستُعاد المحاولة تلقائياً لاحقاً"
    elif printf '%s' "$out" | grep -qiE 'Type: *(connection|unauthorized)|Timeout during connect|Connection refused|Invalid response'; then
        CERT_ERROR="Let's Encrypt لم يصل إلى هذا السيرفر عبر المنفذ 80 لهذا النطاق${detail:+ ($detail)}"
    elif printf '%s' "$out" | grep -qiE 'Type: *dns|NXDOMAIN|DNS problem'; then
        CERT_ERROR="مشكلة في DNS النطاق${detail:+ ($detail)}"
    else
        CERT_ERROR="تعذّر إصدار الشهادة${detail:+: $detail}"
    fi
    return 1
}

# ---------------------------------------------------------------- packages
# Debian restarts php-fpm when a PHP extension is added, and Apache when mod_php's extensions change: those may
# serve the other sites. While Tawla adds packages such restarts are held back (policy-rc.d). Right after, Apache
# gets a graceful reload (running requests finish). The system php-fpm is left running: a php-fpm reload ends the
# requests running at that moment, and the other sites do not use what Tawla adds (Tawla runs its own php-fpm);
# only when its program itself was replaced by an update is it reloaded. A server's own policy-rc.d is left alone.
POLICY_RC=/usr/sbin/policy-rc.d
POLICY_RC_LOG=/run/tawla-policy-rc.log
POLICY_RC_OURS=0
POLICY_RC_SIGN="Written by Tawla while it adds packages"

hold_restarts() {
    [ -e "$POLICY_RC" ] && return 0
    : >"$POLICY_RC_LOG"
    cat >"$POLICY_RC" <<EOF
#!/bin/sh
# $POLICY_RC_SIGN; removed right after (graceful reloads are done instead).
[ "\$1" = --quiet ] && shift
case "\$1" in
    php*-fpm*) case "\$2" in *restart* | *reload* | stop) echo "\$1 \$2" >>$POLICY_RC_LOG; exit 101 ;; esac ;;
    apache2*) case "\$2" in *restart* | *reload*) echo "\$1 \$2" >>$POLICY_RC_LOG; exit 101 ;; esac ;;
esac
exit 0
EOF
    chmod 755 "$POLICY_RC"
    POLICY_RC_OURS=1
}

release_restarts() {
    [ "$POLICY_RC_OURS" = 1 ] || return 0
    rm -f "$POLICY_RC"
    POLICY_RC_OURS=0
    local svc pid
    while read -r svc; do
        [ -n "$svc" ] || continue
        systemctl is-active --quiet "$svc" || continue
        pid=$(systemctl show -p MainPID --value "$svc" 2>/dev/null || true)
        if [ "$svc" = apache2 ]; then
            if [ -n "$pid" ] && [ "$pid" != 0 ] && [[ "$(readlink "/proc/$pid/exe" 2>/dev/null)" == *"(deleted)"* ]]; then
                log "apache2 itself was updated: restart"
                systemctl restart apache2 >/dev/null 2>&1 || true
            elif apache2ctl configtest >/dev/null 2>&1; then
                log "apache2: graceful reload (held back while packages were added)"
                systemctl reload apache2 >/dev/null 2>&1 || true
            fi
        elif [ -n "$pid" ] && [ "$pid" != 0 ] && [[ "$(readlink "/proc/$pid/exe" 2>/dev/null)" == *"(deleted)"* ]]; then
            # updated along with the PHP extension: its reload starts the new program on the same socket
            log "$svc itself was updated: reload"
            systemctl reload "$svc" >/dev/null 2>&1 || log "$svc: reload failed"
        else
            log "$svc: left running (nothing it uses changed)"
        fi
    done < <(awk '{print $1}' "$POLICY_RC_LOG" 2>/dev/null | sed 's/\.service$//' | sort -u)
    rm -f "$POLICY_RC_LOG"
}

# a hold left behind by an install that was killed: never kept
drop_stale_hold() {
    if [ "$POLICY_RC_OURS" = 0 ] && [ -f "$POLICY_RC" ] && grep -qF "$POLICY_RC_SIGN" "$POLICY_RC" 2>/dev/null; then
        rm -f "$POLICY_RC" "$POLICY_RC_LOG"
        log "removed a stale $POLICY_RC"
    fi
    return 0
}

APT_UPDATED=0
pkg_install() { # pkg_install PKG... → 0 when installed
    local rc=0
    drop_stale_hold
    if [ "$APT_UPDATED" = 0 ]; then
        quiet env DEBIAN_FRONTEND=noninteractive apt-get -q -o DPkg::Lock::Timeout=600 update || log "apt-get update reported errors"
        APT_UPDATED=1
    fi
    hold_restarts
    quiet env DEBIAN_FRONTEND=noninteractive NEEDRESTART_SUSPEND=1 NEEDRESTART_MODE=l \
        apt-get -y -q -o DPkg::Lock::Timeout=600 -o Dpkg::Options::=--force-confdef -o Dpkg::Options::=--force-confold \
        install --no-install-recommends "$@" || rc=$?
    release_restarts
    return "$rc"
}

# ---------------------------------------------------------------- AI models for background removal
declare -A MODEL_FILE=(
    [silueta]=silueta.onnx
    [u2netp]=u2netp.onnx
    [u2net]=u2net.onnx
    [isnet-general-use]=isnet-general-use.onnx
    [birefnet-general-lite]=BiRefNet-general-bb_swin_v1_tiny-epoch_232.onnx
)
declare -A MODEL_SHA=(
    [silueta]=75da6c8d2f8096ec743d071951be73b4a8bc7b3e51d9a6625d63644f90ffeedb
    [u2netp]=309c8469258dda742793dce0ebea8e6dd393174f89934733ecc8b14c76f4ddd8
    [u2net]=8d10d2f3bb75ae3b6d527c77944fc5e7dcd94b29809d47a739a7a728a912b491
    [isnet-general-use]=60920e99c45464f2ba57bee2ad08c919a52bbf852739e96947fbb4358c0d964a
    [birefnet-general-lite]=5600024376f572a557870a5eb0afb1e5961636bef4e1e22132025467d0f03333
)
MODEL_URL=https://github.com/danielgatis/rembg/releases/download/v0.0.0

model_get() { # model_get NAME → 0 when the file is in place and correct
    local n=$1 f="${MODEL_FILE[$1]:-}" sum
    [ -n "$f" ] || { warn "Unknown model: $n"; return 1; }
    if [ -f "$TAWLA_MODELS/$f" ]; then
        return 0
    fi
    mkdir -p "$TAWLA_MODELS"
    curl -fsSL --retry 3 --max-time 1800 -o "$TAWLA_MODELS/$f.part" "$MODEL_URL/$f" >>"${TAWLA_LOG_FILE:-/dev/null}" 2>&1 || { rm -f "$TAWLA_MODELS/$f.part"; return 1; }
    sum=$(sha256sum "$TAWLA_MODELS/$f.part" | awk '{print $1}')
    if [ "$sum" != "${MODEL_SHA[$n]}" ]; then
        rm -f "$TAWLA_MODELS/$f.part"
        warn "The model $n was damaged on the way (checksum); try again later: tawla ai add $n"
        return 1
    fi
    chmod 644 "$TAWLA_MODELS/$f.part"
    mv -f "$TAWLA_MODELS/$f.part" "$TAWLA_MODELS/$f"
}

# ---------------------------------------------------------------- AI background removal service
# ai_setup [MODELS] → 0 when the service answers. MODELS: comma list, default: what was chosen before
# (AI_MODELS), else the light model (and the precise one on servers with enough memory). Sets AI_MODELS.
AI_PORT=8765
AI_MEMORY=""
ai_setup() {
    local want=${1:-${AI_MODELS:-}} venv=$TAWLA_BASE/venv py mem cpus n got=() def threads max high v
    case "$(uname -m)" in
        x86_64 | aarch64) ;;
        *) warn "Background removal is not available on $(uname -m) processors."; return 1 ;;
    esac
    [ -n "${AI_TOKEN:-}" ] || { warn "No AI token in $TAWLA_ENV."; return 1; }
    mem=$(awk '/^MemTotal:/ {print int($2 / 1024)}' /proc/meminfo)
    cpus=$(nproc 2>/dev/null || echo 1)
    if ! python3 -c 'import ensurepip, venv' >/dev/null 2>&1; then
        v=$(python3 -c 'import sys; print("%d.%d" % sys.version_info[:2])' 2>/dev/null || true)
        pkg_install python3-venv ${v:+"python$v-venv"} || pkg_install python3-venv \
            || { warn "python3-venv could not be installed."; return 1; }
    fi
    py=$(python3 -c 'import sys; print("%d.%d" % sys.version_info[:2])' 2>/dev/null || true)
    if [ -x "$venv/bin/python" ] && [ "$("$venv/bin/python" -c 'import sys; print("%d.%d" % sys.version_info[:2])' 2>/dev/null)" != "$py" ]; then
        rm -rf "$venv"   # Python changed (system upgrade): made again
    fi
    if [ ! -x "$venv/bin/python" ]; then
        rm -rf "$venv"
        quiet python3 -m venv "$venv" || { rm -rf "$venv"; warn "The Python environment could not be made."; return 1; }
    fi
    if ! "$venv/bin/python" -c 'import onnxruntime, numpy, PIL' >/dev/null 2>&1; then
        say "    downloading the AI libraries (about 100 MB), please wait…"
        # the server's own certificate store, as apt and curl use (pip's built-in one leaves out local CAs)
        local pip_ca=()
        [ -z "${PIP_CERT:-}" ] && [ -s /etc/ssl/certs/ca-certificates.crt ] && pip_ca=(--cert /etc/ssl/certs/ca-certificates.crt)
        quiet "$venv/bin/pip" install --disable-pip-version-check --no-cache-dir -q "${pip_ca[@]}" \
            'onnxruntime>=1.16,<2' 'numpy>=1.24,<3' 'pillow>=10,<13' \
            || { warn "The AI libraries could not be downloaded."; return 1; }
    fi
    if [ -z "$want" ]; then
        want=silueta
        [ "$mem" -ge 3500 ] && want="silueta,isnet-general-use"
    fi
    for n in ${want//,/ }; do
        if model_get "$n"; then got+=("$n"); else warn "The model $n could not be downloaded now (later: tawla ai add $n)."; fi
    done
    [ ${#got[@]} -gt 0 ] || { warn "No AI model could be downloaded."; return 1; }
    AI_MODELS=$(IFS=,; printf '%s' "${got[*]}")
    tawla_env_set AI_MODELS "$AI_MODELS"
    def=${got[0]}
    [[ ",$AI_MODELS," == *",silueta,"* ]] && def=silueta
    threads=$(((cpus + 1) / 2))
    # never at the expense of the other sites: a share of the memory, and the model is freed when not used
    max=$((mem * 35 / 100))
    [ "$max" -lt 700 ] && max=700
    [ "$max" -gt 2500 ] && max=2500
    high=$((max * 85 / 100))
    (
        umask 077
        printf 'BGREMOVE_TOKEN=%s\nBGREMOVE_PRELOAD=0\nBGREMOVE_IDLE=900\nOMP_NUM_THREADS=%s\n' "$AI_TOKEN" "$threads" >"$TAWLA_ETC/ai.env"
    )
    chown root:"$TAWLA_USER" "$TAWLA_ETC/ai.env"
    chmod 640 "$TAWLA_ETC/ai.env"
    cat >/etc/systemd/system/tawla-ai.service <<EOF
[Unit]
Description=Tawla: photo background removal (local AI)
After=network.target

[Service]
User=$TAWLA_USER
Group=$TAWLA_USER
EnvironmentFile=$TAWLA_ETC/ai.env
ExecStart=$venv/bin/python $TAWLA_APP/tools/bgremove/worker.py --serve --host 127.0.0.1 --port $AI_PORT --models-dir $TAWLA_MODELS --model $def --threads $threads
Restart=always
RestartSec=3
# never at the expense of the other sites on this server
Nice=10
CPUWeight=50
IOWeight=50
MemoryHigh=${high}M
MemoryMax=${max}M
OOMScoreAdjust=600
NoNewPrivileges=yes
PrivateTmp=yes
ProtectSystem=strict
ProtectHome=yes

[Install]
WantedBy=multi-user.target
EOF
    systemctl daemon-reload
    systemctl enable tawla-ai.service >/dev/null 2>&1 || true
    systemctl restart tawla-ai.service >/dev/null 2>&1 || true
    for _ in $(seq 1 40); do
        if curl -fsS --max-time 3 --noproxy '*' "http://127.0.0.1:$AI_PORT/health" >/dev/null 2>&1; then
            AI_MEMORY=$max
            return 0
        fi
        sleep 1
    done
    warn "The background removal service does not answer. Details: journalctl -u tawla-ai"
    return 1
}
