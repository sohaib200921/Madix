#include "madixd.h"
/* Sessions, limits and the firewall. All rules live in our own MX_* chains and are rebuilt in one
 * iptables-restore transaction whenever something changes. */
Sess *sessions; static unsigned next_sess = 0x8000001;
#define USERS tab("/ip/hotspot/user")
#define PROFILES tab("/ip/hotspot/user/profile")

Sess *sess_by_ip(const char *ip, const char *mac) { for (Sess *s = sessions; s; s = s->next) if (!strcmp(s->ip, ip) && (!mac || !strcmp(s->mac, mac))) return s; return NULL; }
static Rec *user_profile(const Rec *u) { Rec *p = rfind(PROFILES, "name", rget(u, "profile")); return p ? p : rfind(PROFILES, "name", "default"); }

int hs_bypassed(const char *mac) {
    for (Rec *r = tab("/ip/hotspot/ip-binding")->head; r; r = r->next)
        if (!rtrue(r, "disabled") && !strcasecmp(rget(r, "mac-address"), mac)) {
            const char *t = rget(r, "type");
            if (!strcmp(t, "bypassed")) return 1;
            if (!strcmp(t, "blocked")) return -1;
        }
    return 0;
}

/* walled garden addresses, resolved in a child process */
typedef struct { char ip[16], proto[5]; int port; } Wall;
static Wall walls[256]; static int nwalls;

void walled_refresh(void) {
    static time_t last; time_t n = mono();
    if (job_running(J_WALLED) || (last && n - last < 2)) return;
    last = n;
    char out[200]; snprintf(out, sizeof out, "%s/walled", cfg.work);
    if (job_start(J_WALLED, -1, "", out, "") != 0) return;
    char t[210]; snprintf(t, sizeof t, "%s.new", out); FILE *f = fopen(t, "w"); if (!f) _exit(1);
    alarm(60);
    static const char *menus[] = {"/ip/hotspot/walled-garden", "/ip/hotspot/walled-garden/ip"};
    for (int m = 0; m < 2; m++) for (Rec *r = tab(menus[m])->head; r; r = r->next) {
        const char *act = rget(r, "action"), *h = rget(r, "dst-host"), *a = rget(r, "dst-address"), *pr = rget(r, "protocol"), *po = rget(r, "dst-port");
        if (rtrue(r, "disabled") || (*act && strcmp(act, "allow") && strcmp(act, "accept"))) continue;
        if (strcmp(pr, "tcp") && strcmp(pr, "udp")) pr = "any";
        int port = atoi(po); if (port && !strcmp(pr, "any")) pr = "tcp";
        if (valid_ip(a)) { fprintf(f, "%s %s %d\n", a, pr, port); continue; }
        while (*h == '*' || *h == '.' || *h == ':') h++;
        if (!valid_host(h)) continue;
        struct addrinfo hi = {.ai_family = AF_INET, .ai_socktype = SOCK_STREAM}, *ai = NULL;
        if (getaddrinfo(h, NULL, &hi, &ai)) continue;
        for (struct addrinfo *q = ai; q; q = q->ai_next) { char ip[16]; inet_ntop(AF_INET, &((struct sockaddr_in *)q->ai_addr)->sin_addr, ip, sizeof ip); fprintf(f, "%s %s %d\n", ip, pr, port); }
        freeaddrinfo(ai);
    }
    _exit(fclose(f) || rename(t, out) ? 1 : 0);
}
void walled_loaded(void) {
    char p[200]; snprintf(p, sizeof p, "%s/walled", cfg.work); FILE *f = fopen(p, "r"); if (!f) return;
    Wall w[256]; int n = 0; memset(w, 0, sizeof w);
    while (n < 256 && fscanf(f, "%15s %4s %d", w[n].ip, w[n].proto, &w[n].port) == 3) {
        int dup = !valid_ip(w[n].ip); for (int i = 0; i < n; i++) if (!memcmp(&w[i], &w[n], sizeof w[n])) dup = 1;
        if (dup) memset(&w[n], 0, sizeof w[n]); else n++;
    }
    fclose(f);
    /* keep the last good addresses when DNS is briefly down */
    if (n == 0 && nwalls && (tab("/ip/hotspot/walled-garden")->head || tab("/ip/hotspot/walled-garden/ip")->head)) return;
    if (n != nwalls || memcmp(w, walls, sizeof w)) { memcpy(walls, w, sizeof w); nwalls = n; fw_sync(); }
}

static int run_restore(Buf *b) {
    FILE *p = popen("iptables-restore -w --noflush", "w"); if (!p) return -1;
    fwrite(b->d, 1, b->n, p); int rc = pclose(p);
    if (rc) logmsg("firewall,error", "iptables-restore failed (%d)", rc);
    return rc;
}
static void limit_rule(Buf *b, const char *chain, const char *match, u64 bps, unsigned id, char dir) {
    if (!bps) return;
    u64 by = bps / 8; if (by < 1000) by = 1000;
    u64 burst = by < 65536 ? 65536 : by;   /* iptables refuses a burst below one second */
    /* a hashlimit table keeps its old rate while its name lives, so the rate is part of the name */
    unsigned h = (unsigned)(by * 2654435761u) >> 12;
    buf_fmt(b, "-A %s %s -m hashlimit --hashlimit-above %llub/s --hashlimit-burst %llub --hashlimit-name %c%x_%x --hashlimit-htable-size 16 --hashlimit-htable-max 64 -j DROP\n",
        chain, match, by, burst, dir, id & 0xffffff, h & 0xffff);
}

static int ready;
void fw_sync(void) {
    if (!ready) {
        /* create chains and hook them once, first in line */
        fw_clear();
        char c[1024]; const char *l = cfg.lan_if;
        snprintf(c, sizeof c, "iptables -w -t nat -N MX_N; iptables -w -N MX_U; iptables -w -N MX_D; iptables -w -N MX_I;"
            "iptables -w -t nat -I PREROUTING -i %s -j MX_N; iptables -w -I FORWARD -i %s -j MX_U; iptables -w -I FORWARD -o %s -j MX_D; iptables -w -I INPUT -i %s -j MX_I", l, l, l, l);
        if (system(c) != 0) logmsg("firewall,error", "cannot hook firewall chains");
        ready = 1;
    }
    if (!cfg.linked) {
        /* before linking the Wi-Fi is off: whoever is on the cable is the owner, and may open the panel through the box */
        Buf b = {0};
        buf_fmt(&b, "*nat\n-F MX_N\n-A MX_N -d %s -p tcp --dport 80 -j REDIRECT --to-ports %d\nCOMMIT\n*filter\n-F MX_U\n-A MX_U -j ACCEPT\nCOMMIT\n", cfg.gw, cfg.http_port);
        if (run_restore(&b)) ready = 0;
        buf_free(&b); return;
    }
    hs_counters();
    Buf n = {0}, u = {0}, d = {0}, all = {0}; char m[160];
    buf_fmt(&n, "-A MX_N -p udp --dport 53 -j REDIRECT --to-ports 53\n-A MX_N -p tcp --dport 53 -j REDIRECT --to-ports 53\n-A MX_N -d %s -p tcp --dport 80 -j REDIRECT --to-ports %d\n", cfg.gw, cfg.http_port);
    for (Rec *r = tab("/ip/hotspot/ip-binding")->head; r; r = r->next) {
        char mac[18]; if (rtrue(r, "disabled") || !norm_mac(rget(r, "mac-address"), mac)) continue;
        if (!strcmp(rget(r, "type"), "blocked")) buf_fmt(&u, "-A MX_U -m mac --mac-source %s -j DROP\n", mac);
    }
    /* clients never reach the management tunnel */
    if (*cfg.tunnel_net) buf_fmt(&u, "-A MX_U -d %s -j DROP\n", cfg.tunnel_net);
    for (int i = 0; i < nwalls; i++) {
        Wall *w = &walls[i]; char pr[48] = "";
        if (strcmp(w->proto, "any")) { if (w->port > 0 && w->port < 65536) snprintf(pr, sizeof pr, "-p %s --dport %d ", w->proto, w->port); else snprintf(pr, sizeof pr, "-p %s ", w->proto); }
        buf_fmt(&n, "-A MX_N -d %s %s-j RETURN\n", w->ip, pr);
        buf_fmt(&u, "-A MX_U -d %s %s-j ACCEPT\n", w->ip, pr);
        buf_fmt(&d, "-A MX_D -s %s -m conntrack --ctstate ESTABLISHED,RELATED -j ACCEPT\n", w->ip);
    }
    for (Rec *r = tab("/ip/hotspot/ip-binding")->head; r; r = r->next) {
        char mac[18]; if (rtrue(r, "disabled") || !norm_mac(rget(r, "mac-address"), mac) || strcmp(rget(r, "type"), "bypassed")) continue;
        buf_fmt(&n, "-A MX_N -m mac --mac-source %s -j RETURN\n", mac);
        buf_fmt(&u, "-A MX_U -m mac --mac-source %s -j ACCEPT\n", mac);
    }
    for (Sess *s = sessions; s; s = s->next) {
        Rec *usr = rfind(USERS, "name", s->user), *p = usr ? user_profile(usr) : NULL;
        u64 up = 0, dn = 0;
        if (p) { const char *rl = rget(p, "rate-limit"), *sl = strchr(rl, '/'); up = rate_parse(rl); dn = sl ? rate_parse(sl + 1) : up; }
        snprintf(m, sizeof m, "-s %s -m mac --mac-source %s", s->ip, s->mac);
        buf_fmt(&n, "-A MX_N %s -j RETURN\n", m);
        limit_rule(&u, "MX_U", m, up, s->id, 'u');
        buf_fmt(&u, "-A MX_U %s -j ACCEPT\n", m);
        snprintf(m, sizeof m, "-d %s", s->ip);
        limit_rule(&d, "MX_D", m, dn, s->id, 'd');
        buf_fmt(&d, "-A MX_D %s -j ACCEPT\n", m);
    }
    buf_fmt(&n, "-A MX_N -p tcp --dport 80 -j REDIRECT --to-ports %d\n", cfg.http_port);
    buf_str(&u, "-A MX_U -p tcp -j REJECT --reject-with tcp-reset\n-A MX_U -j REJECT\n");
    buf_str(&all, "*nat\n-F MX_N\n"); buf_add(&all, n.d, n.n); buf_str(&all, "COMMIT\n*filter\n-F MX_U\n-F MX_D\n-F MX_I\n");
    if (u.n) buf_add(&all, u.d, u.n);
    if (d.n) buf_add(&all, d.d, d.n);
    /* what a hotspot client may reach on the box itself: DHCP, DNS, ping, the login page, SSH (has a password) */
    buf_fmt(&all, "-A MX_I -p udp --dport 53 -j ACCEPT\n-A MX_I -p udp --dport 67 -j ACCEPT\n-A MX_I -p tcp --dport 22 -m conntrack --ctstate NEW -m hashlimit --hashlimit-above 4/min --hashlimit-burst 4 --hashlimit-mode srcip --hashlimit-name mxssh --hashlimit-htable-max 256 -j DROP\n-A MX_I -p tcp --dport 22 -j ACCEPT\n-A MX_I -p tcp --dport 53 -j ACCEPT\n-A MX_I -p tcp --dport %d -j ACCEPT\n-A MX_I -p icmp -j ACCEPT\n-A MX_I -m conntrack --ctstate ESTABLISHED,RELATED -j ACCEPT\n-A MX_I -j DROP\nCOMMIT\n", cfg.http_port);
    /* chains vanish if something reloads the firewall: hook again and retry once */
    static int again;
    if (run_restore(&all) == 0) { for (Sess *s = sessions; s; s = s->next) s->fin = s->fout = 0; }  /* counters restarted */
    else if (!again) { ready = 0; again = 1; fw_sync(); again = 0; }
    else {
        /* never fail open: nobody gets through until the next good update */
        logmsg("firewall,error", "firewall rules were refused, access is closed"); all.n = 0;
        buf_fmt(&all, "*nat\n-F MX_N\n-A MX_N -p tcp --dport 80 -j REDIRECT --to-ports %d\nCOMMIT\n*filter\n-F MX_U\n-F MX_D\n-A MX_U -j DROP\nCOMMIT\n", cfg.http_port);
        run_restore(&all); for (Sess *s = sessions; s; s = s->next) s->fin = s->fout = 0;
    }
    buf_free(&n); buf_free(&u); buf_free(&d); buf_free(&all);
}
void fw_clear(void) {
    ready = 0;
    char c[1200]; const char *l = cfg.lan_if;
    snprintf(c, sizeof c, "( while iptables -w -t nat -D PREROUTING -i %s -j MX_N; do :; done; while iptables -w -D FORWARD -i %s -j MX_U; do :; done; while iptables -w -D FORWARD -o %s -j MX_D; do :; done; while iptables -w -D INPUT -i %s -j MX_I; do :; done;"
        "iptables -w -t nat -F MX_N; iptables -w -t nat -X MX_N; for x in U D I; do iptables -w -F MX_$x; iptables -w -X MX_$x; done ) >/dev/null 2>&1; true", l, l, l, l);
    if (system(c)) {}
}

/* add what the firewall counted since the last read to each session and its user */
static int read_chain(const char *chain, int up) {
    char c[80], l[512]; snprintf(c, sizeof c, "iptables -w -t filter -nvxL %s 2>/dev/null", chain);
    FILE *p = popen(c, "r"); int seen = 0; if (!p) return 0;
    while (fgets(l, sizeof l, p)) {
        u64 by; char tg[32], src[64], dst[64];
        if (!strncmp(l, "Chain", 5)) { seen = 1; continue; }
        if (sscanf(l, "%*u %llu %31s %*s %*s %*s %*s %63s %63s", &by, tg, src, dst) != 4 || strcmp(tg, "ACCEPT")) continue;
        const char *ip = up ? src : dst, *other = up ? dst : src; if (strcmp(other, "0.0.0.0/0")) continue;
        Sess *s = sess_by_ip(ip, NULL); if (!s) continue;
        u64 *f = up ? &s->fin : &s->fout, dl = by >= *f ? by - *f : by; *f = by;
        if (!dl) continue;
        if (up) s->in += dl; else s->out += dl;
        if (up) s->last_act = mono();
        Rec *u = rfind(USERS, "name", s->user);
        if (u) { if (up) u->in += dl; else u->out += dl; db_touch(0); }
    }
    pclose(p); return seen;
}
void hs_counters(void) {
    if (!sessions) return;
    read_chain("MX_U", 1); read_chain("MX_D", 0);
    time_t n = mono();
    for (Sess *s = sessions; s; s = s->next) { Rec *u = rfind(USERS, "name", s->user); if (u) u->up += n - s->last_tick; s->last_tick = n; }
}
long hs_left(const Sess *s) {
    Rec *u = rfind(USERS, "name", s->user); if (!u) return 0;
    long l = dur_parse(rget(u, "limit-uptime")); if (l <= 0) return -1;
    l -= (long)u->up + (mono() - s->last_tick); return l > 0 ? l : 0;
}
static const char *over_limit(const Rec *u) {
    long l = dur_parse(rget(u, "limit-uptime")); u64 b = strtoull(rget(u, "limit-bytes-total"), NULL, 10), bi = strtoull(rget(u, "limit-bytes-in"), NULL, 10), bo = strtoull(rget(u, "limit-bytes-out"), NULL, 10);
    if (l > 0 && u->up >= (u64)l) return "uptime";
    if ((b && u->in + u->out >= b) || (bi && u->in >= bi) || (bo && u->out >= bo)) return "traffic";
    return NULL;
}

static void event(const Sess *s, const char *which) {
    /* the panel's on-login/on-logout script: only its "/tool fetch" address is used */
    Rec *u = rfind(USERS, "name", s->user), *p = u ? user_profile(u) : NULL; if (!p) return;
    const char *b = strstr(rget(p, which), "url=(\""); if (!b) return;
    char url[512]; size_t k = 0; b += 6;
    for (; *b && *b != '"' && k < 300; b++) if (*b != '\\') url[k++] = *b;
    url[k] = 0; if (strncmp(url, "http://", 7) && strncmp(url, "https://", 8)) return;
    for (const char *q = s->user; *q && k < 440; q++) if (isalnum((unsigned char)*q) || strchr("-_.", *q)) url[k++] = *q; else k += sprintf(url + k, "%%%02X", (unsigned char)*q);
    snprintf(url + k, sizeof url - k, "&m=%s&a=%s", s->mac, s->ip);
    if (job_start(J_EVENT, -1, "", "", "") == 0) { alarm(20); execl(cfg.fetch, cfg.fetch, url, "/dev/null", (char *)NULL); _exit(1); }
}

int hs_login(const char *name, const char *pass, const char *mac, const char *ip, const char *by, char *err, size_t en) {
    Rec *u = rfind(USERS, "name", name), *p; int cookie = !strcmp(by, "mac-cookie");
    if (hs_bypassed(mac) < 0) { snprintf(err, en, "this device is blocked"); return 0; }
    if (!u || rtrue(u, "disabled") || (!cookie && strcmp(rget(u, "password"), pass))) { snprintf(err, en, "invalid username or password"); return 0; }
    const char *um = rget(u, "mac-address");
    if (*um && strcmp(um, "00:00:00:00:00:00") && strcasecmp(um, mac)) { snprintf(err, en, "user %s is not allowed to log in from this MAC address", name); return 0; }
    const char *ov = over_limit(u);
    if (ov) { snprintf(err, en, "user %s has reached %s limit", name, ov); return 0; }
    p = user_profile(u); int shared = 1, n = 0;
    if (p && *rget(p, "shared-users")) shared = !strcmp(rget(p, "shared-users"), "unlimited") ? 0 : atoi(rget(p, "shared-users"));
    /* the same device logging in again replaces its old session; so does a new device on a reused address */
    for (Sess *s = sessions, *nx; s; s = nx) { nx = s->next; if (!strcmp(s->mac, mac) || !strcmp(s->ip, ip)) hs_logout(s, "replaced", 0); }
    for (Sess *s = sessions; s; s = s->next) n += !strcmp(s->user, name);
    if (shared > 0 && n >= shared) { snprintf(err, en, "no more sessions are allowed for user %s", name); return 0; }
    Sess *s = calloc(1, sizeof *s); if (!s) return 0;
    s->id = next_sess++; snprintf(s->user, sizeof s->user, "%s", name); snprintf(s->mac, sizeof s->mac, "%s", mac); snprintf(s->ip, sizeof s->ip, "%s", ip); snprintf(s->by, sizeof s->by, "%s", by);
    s->start = s->last_act = s->last_tick = mono(); s->next = sessions; sessions = s;
    fw_sync();
    if (p && rtrue(p, "add-mac-cookie") && !cookie) {
        Tab *t = tab("/ip/hotspot/cookie"); Rec *c = rfind(t, "mac-address", mac); if (!c) c = rec_new(t);
        char b[32]; long d = dur_parse(rget(p, "mac-cookie-timeout")); if (d <= 0) d = 3 * 86400;
        snprintf(b, sizeof b, "%ld", (long)time(NULL) + d); rset(c, "user", name); rset(c, "mac-address", mac); rset(c, "expires", b); rset(c, "mac-cookie", "true"); db_touch(0);
    }
    logmsg("hotspot,info,account", "%s (%s): logged in by %s", name, ip, by); event(s, "on-login");
    return 1;
}
int hs_cookie_login(const char *mac, const char *ip) {
    Tab *t = tab("/ip/hotspot/cookie"); Rec *c = rfind(t, "mac-address", mac); char err[160]; if (!c) return 0;
    if (atol(rget(c, "expires")) < (long)time(NULL)) { rec_del(t, c); db_touch(0); return 0; }
    char user[72]; snprintf(user, sizeof user, "%s", rget(c, "user"));
    if (hs_login(user, "", mac, ip, "mac-cookie", err, sizeof err)) return 1;
    if (!strstr(err, "no more sessions")) { c = rfind(t, "mac-address", mac); if (c) rec_del(t, c); db_touch(0); }
    return 0;
}
void hs_logout(Sess *s, const char *why, int drop_cookie) {
    hs_counters(); event(s, "on-logout");
    logmsg("hotspot,info,account", "%s (%s): logged out: %s", s->user, s->ip, why);
    if (drop_cookie) { Tab *t = tab("/ip/hotspot/cookie"); Rec *c = rfind(t, "mac-address", s->mac); if (c) rec_del(t, c); }
    for (Sess **q = &sessions; *q; q = &(*q)->next) if (*q == s) { *q = s->next; free(s); break; }
    db_touch(0); fw_sync();
}
void hs_kick_user(const char *user) { for (Sess *s = sessions, *n; s; s = n) { n = s->next; if (!strcmp(s->user, user)) hs_logout(s, "removed by admin", 0); } }
void hs_tick(void) {
    hs_counters(); time_t n = mono();
    for (Sess *s = sessions, *nx; s; s = nx) {
        nx = s->next; Rec *u = rfind(USERS, "name", s->user), *p = u ? user_profile(u) : NULL; const char *ov;
        if (!u || rtrue(u, "disabled")) { hs_logout(s, "removed by admin", 1); continue; }
        if ((ov = over_limit(u))) { hs_logout(s, ov[0] == 'u' ? "uptime limit reached" : "traffic limit reached", 1); continue; }
        long idle = p ? dur_parse(rget(p, "idle-timeout")) : 0; if (idle <= 0) idle = cfg.idle;
        if (idle > 0 && n - s->last_act > idle) hs_logout(s, "idle timeout", 0);
    }
}
