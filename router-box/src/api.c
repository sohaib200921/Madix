#include "madixd.h"
#include <sys/ioctl.h>
/* The subset of the RouterOS API that the MADIX NEXUS panel uses. Anything else answers
 * "no such command prefix", which the panel already treats as "not supported on this device". */
static void word(Buf *b, const char *s, size_t n) {
    unsigned char h[5]; int k;
    if (n < 0x80) { h[0] = n; k = 1; }
    else if (n < 0x4000) { h[0] = n >> 8 | 0x80; h[1] = n; k = 2; }
    else if (n < 0x200000) { h[0] = n >> 16 | 0xC0; h[1] = n >> 8; h[2] = n; k = 3; }
    else { h[0] = n >> 24 | 0xE0; h[1] = n >> 16; h[2] = n >> 8; h[3] = n; k = 4; }
    buf_add(b, h, k); buf_add(b, s, n);
}
static void words(Buf *b, const char *s) { word(b, s, strlen(s)); }
static void attr(Buf *b, const char *k, const char *v, size_t vn) { Buf t = {0}; buf_str(&t, "="); buf_str(&t, k); buf_str(&t, "="); buf_add(&t, v, vn); word(b, t.d, t.n); buf_free(&t); }
static void attrs(Buf *b, const char *k, const char *v) { attr(b, k, v, strlen(v)); }
static void end(Buf *b, const char *tag) { if (*tag) { char t[80]; snprintf(t, sizeof t, ".tag=%s", tag); words(b, t); } buf_add(b, "\0", 1); }
static void done(Buf *b, const char *tag, const char *ret) { words(b, "!done"); if (ret) attrs(b, "ret", ret); end(b, tag); }
static void trap(Buf *b, const char *tag, const char *msg) { words(b, "!trap"); attrs(b, "message", msg); end(b, tag); done(b, tag, NULL); }

#define MAXW 96
typedef struct { char *w[MAXW]; int n; char tag[64]; } Req;
static const char *arg(const Req *r, const char *k) { size_t l = strlen(k); for (int i = 1; i < r->n; i++) if (r->w[i][0] == '=' && !strncmp(r->w[i] + 1, k, l) && r->w[i][l + 1] == '=') return r->w[i] + l + 2; return NULL; }

/* ---- live menus, built when asked ---- */
static void add_rec(Tab *t, Rec **last, unsigned id, ...) {
    Rec *r = calloc(1, sizeof *r); if (!r) abort();
    r->id = id; va_list a; va_start(a, id);
    for (const char *k; (k = va_arg(a, const char *));) { const char *v = va_arg(a, const char *); if (v) rset(r, k, v); }
    va_end(a); if (*last) (*last)->next = r; else t->head = r; *last = r;
}
static void read_line(const char *p, char *o, size_t n) { *o = 0; char *s = slurp(p, NULL, n - 1); if (s) { snprintf(o, n, "%s", s); free(s); o[strcspn(o, "\r\n")] = 0; } }
static unsigned ip_id(const char *ip) { struct in_addr a = {0}; inet_pton(AF_INET, ip, &a); return ntohl(a.s_addr); }
static void num(char *o, u64 v) { sprintf(o, "%llu", v); }
static const char *iftype(const char *n) {
    char p[100]; struct stat st;
    snprintf(p, sizeof p, "/sys/class/net/%s/bridge", n); if (!stat(p, &st)) return "bridge";
    snprintf(p, sizeof p, "/sys/class/net/%s/phy80211", n); if (!stat(p, &st) || !strncmp(n, "wlan", 4)) return "wlan";
    if (!strncmp(n, "madix", 5) || !strncmp(n, "wg", 2)) return "wg";
    return strchr(n, '.') ? "vlan" : "ether";
}
static void files_walk(Tab *t, Rec **last, const char *base, const char *rel, int depth) {
    char p[700]; snprintf(p, sizeof p, "%s/%s", base, rel); DIR *d = opendir(p); struct dirent *e; if (!d) return;
    while ((e = readdir(d))) {
        if (e->d_name[0] == '.') continue;
        char r[400], f[1200], sz[24], ct[32]; struct stat st; int l = snprintf(r, sizeof r, "%s%s%s", rel, *rel ? "/" : "", e->d_name); if (l >= (int)sizeof r) continue;
        snprintf(f, sizeof f, "%s/%s", base, r); if (stat(f, &st)) continue;
        unsigned id = 5381; for (char *q = r; *q; q++) id = id * 33 + (unsigned char)*q;
        const char *dot = strrchr(e->d_name, '.'); char ty[40]; snprintf(ty, sizeof ty, "%.20s file", dot ? dot : "");
        strftime(ct, sizeof ct, "%Y-%m-%d %H:%M:%S", localtime(&st.st_mtime)); num(sz, st.st_size);
        if (S_ISDIR(st.st_mode)) { add_rec(t, last, id & 0x7fffffff, "name", r, "type", "directory", "creation-time", ct, NULL); if (depth < 6) files_walk(t, last, base, r, depth + 1); }
        else add_rec(t, last, id & 0x7fffffff, "name", r, "type", ty, "size", sz, "creation-time", ct, NULL);
    }
    closedir(d);
}
static void file_base(char *o, size_t n) { snprintf(o, n, "%s/files", cfg.work); }

static int live(const char *m, Tab *t) {
    Rec *last = NULL; char a[128], b[128], c[128], d[128], e[64], g[64], h[64]; time_t now = mono();
    if (!strcmp(m, "/system/resource")) {
        FILE *f = fopen("/proc/meminfo", "r"); u64 tot = 0, av = 0, fr = 0, v; char l[128], up[40]; double u = 0; struct statvfs sv; struct stat st;
        while (f && fgets(l, sizeof l, f)) { if (sscanf(l, "MemTotal: %llu", &v) == 1) tot = v; else if (sscanf(l, "MemAvailable: %llu", &v) == 1) av = v; else if (sscanf(l, "MemFree: %llu", &v) == 1) fr = v; }
        if (f) fclose(f);
        read_line("/proc/uptime", l, sizeof l); sscanf(l, "%lf", &u); dur_fmt((long)u, up, sizeof up);
        num(a, tot * 1024); num(b, (av ? av : fr) * 1024); num(c, 0); num(d, 0);
        if (!statvfs(stat("/overlay", &st) ? "/" : "/overlay", &sv)) { num(c, (u64)sv.f_blocks * sv.f_frsize); num(d, (u64)sv.f_bavail * sv.f_frsize); }
        sprintf(e, "%d", cpu_load); sprintf(g, "%ld", sysconf(_SC_NPROCESSORS_ONLN));
        char model[80], bn[128]; read_line("/tmp/sysinfo/model", model, sizeof model); snprintf(bn, sizeof bn, "MADIX Box%s%s", *model ? " " : "", model);
        add_rec(t, &last, 0, "uptime", up, "version", "7.15 (MADIX Box " VERSION ")", "cpu-load", e, "cpu-count", g, "total-memory", a, "free-memory", b, "total-hdd-space", c, "free-hdd-space", d, "architecture-name", "mips", "board-name", bn, "platform", "MADIX Box", NULL);
    } else if (!strcmp(m, "/system/routerboard")) {
        char p[100]; read_line("/tmp/sysinfo/model", a, sizeof a); snprintf(p, sizeof p, "/sys/class/net/%s/address", cfg.lan_if); read_line(p, b, sizeof b);
        char *o = b; for (char *q = b; *q; q++) if (*q != ':') *o++ = toupper((unsigned char)*q);
        *o = 0; add_rec(t, &last, 0, "routerboard", "false", "model", *a ? a : "MADIX Box", "serial-number", b, "current-firmware", VERSION, NULL);
    } else if (!strcmp(m, "/system/clock")) {
        time_t w = time(NULL); struct tm *q = localtime(&w); strftime(a, sizeof a, "%H:%M:%S", q); strftime(b, sizeof b, "%Y-%m-%d", q); add_rec(t, &last, 0, "time", a, "date", b, NULL);
    } else if (!strcmp(m, "/system/health")) {
    } else if (!strcmp(m, "/ip/hotspot/active")) {
        hs_counters();
        for (Sess *s = sessions; s; s = s->next) {
            long left = hs_left(s); dur_fmt(now - s->start, a, sizeof a); dur_fmt(now - s->last_act, b, sizeof b); num(c, s->in); num(d, s->out); dur_fmt(left, e, sizeof e);
            add_rec(t, &last, s->id, "server", rget(tab("/ip/hotspot")->head, "name"), "user", s->user, "address", s->ip, "mac-address", s->mac, "login-by", s->by, "uptime", a, "idle-time", b, "session-time-left", left >= 0 ? e : NULL, "bytes-in", c, "bytes-out", d, "radius", "false", NULL);
        }
    } else if (!strcmp(m, "/ip/hotspot/host") || !strcmp(m, "/ip/arp")) {
        int host = m[4] == 'h'; FILE *f = fopen("/proc/net/arp", "r"); char l[256], ip[32], hw[32], dev[32], mac[18]; unsigned fl; if (host) hs_counters();
        while (f && fgets(l, sizeof l, f)) {
            if (sscanf(l, "%31s %*s %x %31s %*s %31s", ip, &fl, hw, dev) != 4 || !(fl & 2) || !norm_mac(hw, mac)) continue;
            if (!host) { add_rec(t, &last, ip_id(ip), "address", ip, "mac-address", mac, "interface", dev, "dynamic", "true", "complete", "true", NULL); continue; }
            if (strcmp(dev, cfg.lan_if)) continue;
            Sess *s = sess_by_ip(ip, mac); num(a, s ? s->in : 0); num(b, s ? s->out : 0); dur_fmt(s ? now - s->start : 0, c, sizeof c); dur_fmt(s ? now - s->last_act : 0, d, sizeof d);
            add_rec(t, &last, ip_id(ip), "mac-address", mac, "address", ip, "to-address", ip, "server", rget(tab("/ip/hotspot")->head, "name"), "uptime", c, "idle-time", d, "bytes-in", a, "bytes-out", b, "authorized", s ? "true" : "false", "bypassed", hs_bypassed(mac) > 0 ? "true" : "false", NULL);
        }
        if (f) fclose(f);
    } else if (!strcmp(m, "/ip/dhcp-server/lease")) {
        FILE *f = fopen(cfg.leases, "r"); char l[400], hw[32], ip[32], mac[18]; long ex; time_t w = time(NULL);
        while (f && fgets(l, sizeof l, f)) if (sscanf(l, "%ld %31s %31s %127s", &ex, hw, ip, a) == 4 && norm_mac(hw, mac)) {
            dur_fmt(ex > w ? ex - w : 0, b, sizeof b); add_rec(t, &last, ip_id(ip), "address", ip, "active-address", ip, "mac-address", mac, "host-name", strcmp(a, "*") ? a : "", "server", "madix", "status", "bound", "expires-after", b, "dynamic", "true", "disabled", "false", NULL);
        }
        if (f) fclose(f);
    } else if (!strcmp(m, "/interface") || !strcmp(m, "/interface/ethernet")) {
        int eth = m[10] != 0; if_sample();
        for (int i = 0; i < nifs; i++) {
            const char *ty = iftype(ifs[i].name); char p[100], st[32], fl[32]; if (eth && strcmp(ty, "ether")) continue;
            snprintf(p, sizeof p, "/sys/class/net/%s/address", ifs[i].name); read_line(p, a, sizeof a); char mac[18]; if (!norm_mac(a, mac)) *mac = 0;
            snprintf(p, sizeof p, "/sys/class/net/%s/operstate", ifs[i].name); read_line(p, st, sizeof st);
            snprintf(p, sizeof p, "/sys/class/net/%s/flags", ifs[i].name); read_line(p, fl, sizeof fl); int up = strtol(fl, NULL, 16) & 1;
            num(c, ifs[i].rx); num(d, ifs[i].tx); unsigned id = 5381; for (char *q = ifs[i].name; *q; q++) id = id * 33 + (unsigned char)*q;
            add_rec(t, &last, id & 0xffffff, "name", ifs[i].name, "default-name", ifs[i].name, "type", ty, "mac-address", mac, "running", up && strcmp(st, "down") && strcmp(st, "lowerlayerdown") ? "true" : "false", "disabled", up ? "false" : "true", eth ? "rx-bytes" : "rx-byte", c, eth ? "tx-bytes" : "tx-byte", d, "dynamic", "false", NULL);
        }
    } else if (!strcmp(m, "/interface/wireless/registration-table")) {
        char l[256], cmd[80], mac[18] = "", sig[24] = "", tx[48] = "", rx[48] = ""; long up = 0; int have = 0;
        for (int i = 0; i < nifs; i++) if (!strncmp(ifs[i].name, "wlan", 4)) {
            snprintf(cmd, sizeof cmd, "iw dev %.15s station dump 2>/dev/null", ifs[i].name); FILE *f = popen(cmd, "r"); have = 0;
            for (int more = 1; f && more;) {
                more = fgets(l, sizeof l, f) != NULL;
                if ((!more || !strncmp(l, "Station ", 8)) && have) { dur_fmt(up, a, sizeof a); add_rec(t, &last, last ? last->id + 1 : 1, "interface", ifs[i].name, "mac-address", mac, "signal-strength", sig, "tx-rate", tx, "rx-rate", rx, "uptime", a, NULL); have = 0; }
                if (!more) break;
                char *q = l; while (isspace((unsigned char)*q)) q++;
                if (!strncmp(q, "Station ", 8)) { snprintf(a, sizeof a, "%.17s", q + 8); have = norm_mac(a, mac); *sig = *tx = *rx = 0; up = 0; }
                else if (!strncmp(q, "signal:", 7)) sscanf(q + 7, "%23s", sig);
                else if (!strncmp(q, "tx bitrate:", 11)) sscanf(q + 11, "%47s", tx);
                else if (!strncmp(q, "rx bitrate:", 11)) sscanf(q + 11, "%47s", rx);
                else if (!strncmp(q, "connected time:", 15)) up = atol(q + 15);
            }
            if (f) pclose(f);
        }
    } else if (!strcmp(m, "/ip/address")) {
        FILE *f = popen("ip -4 -o addr show 2>/dev/null", "r"); char l[300];
        while (f && fgets(l, sizeof l, f)) if (sscanf(l, "%*s %31s inet %40s %7s %40s", e, g, h, c) >= 3 && strcmp(e, "lo")) {
            char net[64]; if (!strcmp(h, "peer")) { snprintf(net, sizeof net, "%.*s", (int)strcspn(c, "/"), c); }
            else { char *sl = strchr(g, '/'); int bits = sl ? atoi(sl + 1) : 32; char ip[32]; snprintf(ip, sizeof ip, "%.*s", (int)strcspn(g, "/"), g); struct in_addr n = {htonl(bits ? ip_id(ip) & (0xffffffffu << (32 - bits)) : 0)}; inet_ntop(AF_INET, &n, net, sizeof net); }
            if (!strchr(g, '/')) strcat(g, "/32");
            add_rec(t, &last, last ? last->id + 1 : 1, "address", g, "network", net, "interface", e, "disabled", "false", "dynamic", "false", NULL);
        }
        if (f) pclose(f);
    } else if (!strcmp(m, "/ip/route")) {
        FILE *f = fopen("/proc/net/route", "r"); char l[300]; unsigned ds, gw, mk;
        while (f && fgets(l, sizeof l, f)) if (sscanf(l, "%31s %x %x %*x %*d %*d %*d %x", e, &ds, &gw, &mk) == 4) {
            struct in_addr n = {ds}, w = {gw}; char i1[16], i2[16]; inet_ntop(AF_INET, &n, i1, 16); inet_ntop(AF_INET, &w, i2, 16);
            snprintf(a, sizeof a, "%s/%d", i1, __builtin_popcount(mk)); snprintf(b, sizeof b, "%s%%%s", i2, e);
            add_rec(t, &last, last ? last->id + 1 : 1, "dst-address", a, "gateway", gw ? i2 : e, "immediate-gw", gw ? b : e, "active", "true", "disabled", "false", NULL);
        }
        if (f) fclose(f);
    } else if (!strcmp(m, "/user/active")) {
        for (int i = 0; i < MAXC; i++) if (conns[i].type == C_API && conns[i].authed) add_rec(t, &last, i + 1, "name", cfg.api_user, "address", conns[i].ip, "via", "api", NULL);
    } else if (!strcmp(m, "/log")) {
        for (unsigned i = log_n > MAXLOG ? log_n - MAXLOG : 0; i < log_n; i++) { LogE *q = &logs[i % MAXLOG]; strftime(a, sizeof a, "%Y-%m-%d %H:%M:%S", localtime(&q->t)); add_rec(t, &last, q->id, "time", a, "topics", q->topics, "message", q->msg, NULL); }
    } else if (!strcmp(m, "/ip/service")) {
        sprintf(a, "%d", cfg.api_port); add_rec(t, &last, 1, "name", "api", "port", a, "address", cfg.api_allow, "disabled", "false", NULL);
    } else if (!strcmp(m, "/file")) { file_base(a, sizeof a); files_walk(t, &last, a, "", 0);
    } else return 0;
    return 1;
}
static void free_tab(Tab *t) { while (t->head) { Rec *r = t->head; t->head = r->next; rec_free(r); } }

/* ---- print ---- */
static const char *val(const Rec *r, const char *k, char *b, int user) {
    if (!strcmp(k, ".id")) { sprintf(b, "*%X", r->id); return b; }
    if (user && !strcmp(k, "uptime")) { u64 u = r->up; dur_fmt(u, b, 40); return b; }
    if (user && !strcmp(k, "bytes-in")) { num(b, r->in); return b; }
    if (user && !strcmp(k, "bytes-out")) { num(b, r->out); return b; }
    return rhas(r, k) ? rget(r, k) : NULL;
}
static int match(const Rec *r, const Req *q, int user) {
    int st[32], n = 0; char b[48];
    for (int i = 1; i < q->n; i++) {
        const char *w = q->w[i]; if (*w != '?') continue;
        w++;
        if (*w == '#') { for (w++; *w; w++) { if (*w == '!' && n) st[n - 1] = !st[n - 1]; else if ((*w == '&' || *w == '|') && n > 1) { n--; st[n - 1] = *w == '&' ? st[n - 1] && st[n] : st[n - 1] || st[n]; } } continue; }
        int op = 0, v; if (strchr("=<>-", *w) && *w) op = *w++;
        const char *e = strchr(w, '='); char k[80]; snprintf(k, sizeof k, "%.*s", (int)(e ? (size_t)(e - w) : strlen(w)), w);
        const char *x = val(r, k, b, user);
        if (op == '-') v = !x; else if (!e) v = x != NULL; else if (op == '<') v = x && strtod(x, NULL) < strtod(e + 1, NULL); else if (op == '>') v = x && strtod(x, NULL) > strtod(e + 1, NULL);
        else { const char *want = e + 1; if (x && (!strcmp(x, "true") || !strcmp(x, "false"))) want = !strcmp(want, "yes") ? "true" : !strcmp(want, "no") ? "false" : want; v = x ? (strstr(k, "mac-address") ? !strcasecmp(x, want) : !strcmp(x, want)) : !*want; }
        if (n < 32) st[n++] = v;
    }
    for (int i = 0; i < n; i++) if (!st[i]) return 0;
    return 1;
}
static void print(Buf *o, const Tab *t, const Req *q, int user) {
    const char *pl = arg(q, ".proplist"); int count = 0, only = arg(q, "count-only") != NULL; char b[48];
    for (Rec *r = t->head; r; r = r->next) {
        if (!match(r, q, user)) continue;
        count++; if (only) continue;
        words(o, "!re");
        if (pl) { for (const char *p = pl; *p;) { size_t l = strcspn(p, ","); char k[80]; snprintf(k, sizeof k, "%.*s", (int)l, p); const char *v = val(r, k, b, user); if (v) attrs(o, k, v); p += l; if (*p) p++; } }
        else {
            sprintf(b, "*%X", r->id); attrs(o, ".id", b);
            for (Prop *p = r->p; p; p = p->next) attrs(o, p->k, p->v);
            if (user) { attrs(o, "uptime", val(r, "uptime", b, 1)); attrs(o, "bytes-in", val(r, "bytes-in", b, 1)); attrs(o, "bytes-out", val(r, "bytes-out", b, 1)); }
        }
        end(o, q->tag);
    }
    sprintf(b, "%d", count); done(o, q->tag, only ? b : NULL);
}

/* ---- changes ---- */
static int is_bool(const char *k) { return !strcmp(k, "disabled") || !strcmp(k, "add-mac-cookie") || !strcmp(k, "use-radius") || !strcmp(k, "radius-accounting"); }
static const char *check(const Tab *t, const char *k, const char *v, const Rec *self) {
    char m[18];
    if (strlen(v) > 2000 || strlen(k) > 60) return "failure: value is too long";
    if (!strcmp(k, "mac-address") && *v && !norm_mac(v, m)) return "invalid value of mac-address";
    if (strstr(k, "html-directory") && *v && !safe_rel(v)) return "invalid value of html-directory";
    if (!strcmp(t->path, "/ip/hotspot/user")) {
        if (!strcmp(k, "profile") && !rfind(tab("/ip/hotspot/user/profile"), "name", v)) return "input does not match any value of profile";
        if (!strcmp(k, "name")) { if (!*v || strlen(v) > 64) return "invalid value of name"; Rec *r = rfind(tab(t->path), "name", v); if (r && r != self) return "failure: already have user with this name for this server"; }
    }
    if (!strcmp(t->path, "/ip/hotspot/user/profile") && !strcmp(k, "name")) { Rec *r = rfind(tab(t->path), "name", v); if (r && r != self) return "failure: already have profile with this name"; }
    return NULL;
}
static void put(Rec *r, const char *k, const char *v) {
    char m[18]; if (is_bool(k)) v = !strcmp(v, "yes") || !strcmp(v, "true") ? "true" : "false";
    if (!strcmp(k, "mac-address") && norm_mac(v, m)) v = m;
    rset(r, k, v);
}
static const char *apply(Tab *t, Rec *r, const Req *q, int dry) {
    for (int i = 1; i < q->n; i++) if (q->w[i][0] == '=') {
        char k[64]; const char *e = strchr(q->w[i] + 1, '='); if (!e) continue;
        snprintf(k, sizeof k, "%.*s", (int)(e - q->w[i] - 1), q->w[i] + 1); if (*k == '.' || !strcmp(k, "numbers") || !strcmp(k, "uptime") || !strncmp(k, "bytes-", 6)) continue;
        if (dry) { const char *er = check(t, k, e + 1, r); if (er) return er; } else put(r, k, e + 1);
    }
    return NULL;
}
static Rec *by_id(Tab *t, const char *s, size_t n) {
    char b[80]; snprintf(b, sizeof b, "%.*s", (int)n, s);
    if (*b == '*') { unsigned id = strtoul(b + 1, NULL, 16); for (Rec *r = t->head; r; r = r->next) if (r->id == id) return r; return NULL; }
    return rfind(t, "name", b);
}
static void changed(Tab *t, int urgent) {
    db_touch(urgent);
    if (strstr(t->path, "walled-garden")) walled_refresh();
    else if (!strcmp(t->path, "/ip/hotspot/ip-binding") || (!strcmp(t->path, "/ip/hotspot/user/profile") && sessions)) fw_sync();
}
static int free_space_kb(void) {
    char b[200]; file_base(b, sizeof b); Tab t = {"", NULL}; Rec *l = NULL; u64 s = 0; files_walk(&t, &l, b, "", 0);
    for (Rec *r = t.head; r; r = r->next) s += strtoull(rget(r, "size"), NULL, 10) + 512;
    free_tab(&t); return cfg.max_files_kb - (int)(s / 1024);
}

static void run(int slot, Req *q) {
    Conn *c = &conns[slot]; Buf *o = &c->out; const char *p = q->w[0]; char menu[128]; const char *sl = strrchr(p, '/'), *verb;
    if (!strcmp(p, "/login")) {
        const char *u = arg(q, "name"), *w = arg(q, "password"); unsigned bad = 1;
        if (u && w && !strcmp(u, cfg.api_user) && *cfg.api_pass) { size_t a = strlen(w), b = strlen(cfg.api_pass); bad = a != b; for (size_t i = 0; i < b; i++) bad |= (unsigned char)cfg.api_pass[i] ^ (unsigned char)(i < a ? w[i] : 0); }
        if (bad) { trap(o, q->tag, "invalid user name or password (6)"); c->closing = 1; logmsg("system,error,critical", "login failure from %s via api", c->ip); }
        else { c->authed = 1; done(o, q->tag, NULL); }
        return;
    }
    if (!c->authed) { words(o, "!fatal"); words(o, "not logged in"); buf_add(o, "\0", 1); c->closing = 1; return; }
    if (!strcmp(p, "/cancel") || !strcmp(p, "/quit")) { done(o, q->tag, NULL); if (p[1] == 'q') c->closing = 1; return; }
    if (!sl || sl - p >= (int)sizeof menu) { trap(o, q->tag, "no such command prefix"); return; }
    snprintf(menu, sizeof menu, "%.*s", (int)(sl - p), p); verb = sl + 1;

    if (!strcmp(p, "/interface/monitor-traffic")) {
        const char *i = arg(q, "interface"); char a[32], b[32];
        for (int k = 0; i && k < nifs; k++) if (!strcmp(ifs[k].name, i)) { num(a, ifs[k].rbps); num(b, ifs[k].tbps); words(o, "!re"); attrs(o, "name", i); attrs(o, "rx-bits-per-second", a); attrs(o, "tx-bits-per-second", b); end(o, q->tag); done(o, q->tag, NULL); return; }
        trap(o, q->tag, "input does not match any value of interface"); return;
    }
    if (!strcmp(p, "/tool/fetch")) {
        const char *u = arg(q, "url"), *dst = arg(q, "dst-path"); char tmp[200], real[600];
        if (!u || strlen(u) > 900 || strpbrk(u, " \n\r\t\"'\\") || (strncmp(u, "http://", 7) && strncmp(u, "https://", 8))) { trap(o, q->tag, "failure: invalid URL"); return; }
        if (!dst || !safe_rel(dst)) { trap(o, q->tag, "failure: invalid dst-path"); return; }
        if (free_space_kb() < 16) { trap(o, q->tag, "failure: not enough space on device"); return; }
        static unsigned seq; snprintf(tmp, sizeof tmp, "%s/fetch.%u", cfg.work, ++seq); file_base(real, 200); snprintf(real + strlen(real), 300, "/%s", dst); mkdirs(real);
        /* remembered (without quotes or spaces) so pages come back after a restart: they live in RAM */
        Tab *t = tab("/madix/fetched"); Rec *r = rfind(t, "dst", dst); if (!r) r = rec_new(t);
        if (strcmp(rget(r, "url"), u)) { rset(r, "dst", dst); rset(r, "url", u); db_touch(1); }
        if (job_start(J_FETCH, slot, q->tag, tmp, real) == 0) { alarm(35); execl(cfg.fetch, cfg.fetch, u, tmp, (char *)NULL); _exit(127); }
        return;
    }
    if (!strcmp(p, "/ping") || !strcmp(p, "/tool/ping")) {
        const char *a = arg(q, "address"); int n = arg(q, "count") ? atoi(arg(q, "count")) : 4; if (n < 1) n = 1; if (n > 20) n = 20;
        if (!a || (!valid_ip(a) && !valid_host(a))) { trap(o, q->tag, "invalid value of address"); return; }
        if (job_start(J_PING, slot, q->tag, "", "") == 0) {
            char cmd[400], l[256], b[80]; snprintf(cmd, sizeof cmd, "ping -c %d -W 1 %s 2>/dev/null", n, a); alarm(n + 8); FILE *f = popen(cmd, "r"); int seq = 0, got = 0; Buf w = {0};
            fcntl(c->fd, F_SETFL, fcntl(c->fd, F_GETFL) & ~O_NONBLOCK);
            float ms[20]; for (int i = 0; i < 20; i++) ms[i] = -1;
            while (f && got < n && fgets(l, sizeof l, f)) { char *t = strstr(l, "time="); if (t) ms[got++] = atof(t + 5); }
            if (f) pclose(f);
            for (; seq < n; seq++) {
                words(&w, "!re"); sprintf(b, "%d", seq); attrs(&w, "seq", b); attrs(&w, "host", a);
                if (ms[seq] >= 0) { long us = ms[seq] * 1000; snprintf(b, sizeof b, "%ldms%ldus", us / 1000, us % 1000); attrs(&w, "time", b); } else attrs(&w, "status", "timeout");
                int rc = 0; for (int i = 0; i <= seq; i++) rc += ms[i] >= 0;
                sprintf(b, "%d", seq + 1); attrs(&w, "sent", b); sprintf(b, "%d", rc); attrs(&w, "received", b); sprintf(b, "%d", (seq + 1 - rc) * 100 / (seq + 1)); attrs(&w, "packet-loss", b); end(&w, q->tag);
            }
            for (size_t k = 0; k < w.n;) { ssize_t r = write(c->fd, w.d + k, w.n - k); if (r <= 0) _exit(1); k += r; }
            _exit(0);
        }
        return;
    }
    if (!strcmp(p, "/file/read")) {
        const char *f = arg(q, "file"), *of = arg(q, "offset"), *cs = arg(q, "chunk-size"); char real[600]; long off = of ? atol(of) : 0, sz = cs ? atol(cs) : 32768;
        if (!f || !safe_rel(f) || off < 0 || sz < 1 || sz > 32768) { trap(o, q->tag, "invalid value of file"); return; }
        file_base(real, 200); snprintf(real + strlen(real), 300, "/%s", f); int fd = open(real, O_RDONLY | O_CLOEXEC); if (fd < 0) { trap(o, q->tag, "no such item"); return; }
        char *b = malloc(sz); ssize_t n = b ? pread(fd, b, sz, off) : 0; if (n < 0) n = 0;
        close(fd); words(o, "!re"); attr(o, "data", b, n); end(o, q->tag); done(o, q->tag, NULL); free(b); return;
    }
    if (!strcmp(p, "/system/reboot")) { done(o, q->tag, NULL); logmsg("system,info", "reboot requested by the panel"); want_exit = 2; return; }

    Tab *t = tab(menu); if (!strncmp(menu, "/madix", 6)) t = NULL;
    int user = t && !strcmp(menu, "/ip/hotspot/user");
    if (!strcmp(verb, "print")) {
        if (t) { if (user) hs_counters(); print(o, t, q, user); return; }
        Tab l = {menu, NULL}; if (live(menu, &l)) print(o, &l, q, 0); else trap(o, q->tag, "no such command prefix");
        free_tab(&l); return;
    }
    const char *ids = arg(q, ".id"); if (!ids) ids = arg(q, "numbers");
    if (!strcmp(verb, "remove") && !strcmp(menu, "/ip/hotspot/active")) {
        if (!ids) { trap(o, q->tag, "no such item"); return; }
        for (const char *s = ids; *s;) { size_t n = strcspn(s, ","); unsigned id = strtoul(s + (*s == '*'), NULL, 16); for (Sess *x = sessions; x; x = x->next) if (x->id == id) { hs_logout(x, "admin reset", 0); break; } s += n; if (*s) s++; }
        done(o, q->tag, NULL); return;
    }
    if (!strcmp(verb, "remove") && !strcmp(menu, "/file")) {
        Tab l = {menu, NULL}; live(menu, &l); int hit = 0; char real[600];
        for (const char *s = ids ? ids : ""; *s;) { size_t n = strcspn(s, ","); Rec *r = by_id(&l, s, n); if (r) { file_base(real, 200); snprintf(real + strlen(real), 300, "/%s", rget(r, "name")); hit = !remove(real); Rec *k = rfind(tab("/madix/fetched"), "dst", rget(r, "name")); if (k) { rec_del(tab("/madix/fetched"), k); db_touch(1); } } s += n; if (*s) s++; }
        free_tab(&l); if (hit) done(o, q->tag, NULL); else trap(o, q->tag, "no such item"); return;
    }
    if (!t) { trap(o, q->tag, "no such command prefix"); return; }
    if (!strcmp(verb, "set") && !strcmp(menu, "/system/identity")) { const char *n = arg(q, "name"); if (n && *n) { rset(t->head, "name", n); db_touch(1); } done(o, q->tag, NULL); return; }
    if (!strcmp(verb, "add")) {
        if (!strcmp(menu, "/ip/hotspot") || !strcmp(menu, "/ip/hotspot/profile") || !strcmp(menu, "/system/identity") || !strcmp(menu, "/ip/hotspot/cookie")) { trap(o, q->tag, "failure: not supported on MADIX Box"); return; }
        int n = 0; for (Rec *r = t->head; r; r = r->next) n++;
        if (n >= (user ? cfg.max_users : 200)) { trap(o, q->tag, "failure: not enough memory for more items"); return; }
        if (strstr(menu, "/user") && !(arg(q, "name") && *arg(q, "name"))) { trap(o, q->tag, "missing value of argument name"); return; }
        const char *er = apply(t, NULL, q, 1); if (er) { trap(o, q->tag, er); return; }
        Rec *r = rec_new(t); rset(r, "disabled", "false");
        if (user) { rset(r, "server", "all"); rset(r, "profile", "default"); rset(r, "password", ""); rset(r, "dynamic", "false"); }
        else if (!strcmp(menu, "/ip/hotspot/user/profile")) rset(r, "shared-users", "1");
        apply(t, r, q, 0); changed(t, !user); char b[16]; sprintf(b, "*%X", r->id); done(o, q->tag, b); return;
    }
    if (!strcmp(verb, "set") || !strcmp(verb, "remove") || !strcmp(verb, "unset") || !strcmp(verb, "enable") || !strcmp(verb, "disable") || (user && !strcmp(verb, "reset-counters"))) {
        if (!ids || !*ids) { trap(o, q->tag, "no such item"); return; }
        for (const char *s = ids; *s;) { size_t n = strcspn(s, ","); Rec *r = by_id(t, s, n); if (!r) { trap(o, q->tag, "no such item"); return; } if (*verb == 's') { const char *er = apply(t, r, q, 1); if (er) { trap(o, q->tag, er); return; } } s += n; if (*s) s++; }
        int urgent = !user;
        for (const char *s = ids; *s;) {
            size_t n = strcspn(s, ","); Rec *r = by_id(t, s, n); s += n; if (*s) s++;
            if (!r) continue;
            char name[72]; snprintf(name, sizeof name, "%s", rget(r, "name")); int was = rtrue(r, "disabled");
            if (!strcmp(verb, "remove")) {
                if (!strcmp(menu, "/ip/hotspot") || !strcmp(menu, "/ip/hotspot/profile") || !strcmp(menu, "/system/identity") || (!user && !strcmp(name, "default"))) { trap(o, q->tag, "failure: this item can not be removed"); return; }
                if (user) hs_kick_user(name);
                rec_del(t, r); urgent = 1; continue;
            }
            if (*verb == 's') apply(t, r, q, 0);
            else if (*verb == 'u') { const char *v = arg(q, "value-name"); if (v) runset(r, v); }
            else if (*verb == 'r') { hs_counters(); r->up = r->in = r->out = 0; }
            else rset(r, "disabled", *verb == 'd' ? "true" : "false");
            if (rtrue(r, "disabled") != was) urgent = 1;
            if (user) for (Sess *x = sessions; x; x = x->next) if (!strcmp(x->user, name)) { const char *nn = rget(r, "name"); if (strcmp(nn, name)) snprintf(x->user, sizeof x->user, "%s", nn); urgent |= 2; }
        }
        if (user && (urgent & 2)) fw_sync();     /* a live session may have a new speed */
        changed(t, urgent & 1 || !user); done(o, q->tag, NULL); return;
    }
    trap(o, q->tag, "no such command");
}

/* ---- protocol ---- */
static int length(const unsigned char *d, size_t n, size_t *len) {
    if (!n) return 0;
    int k = d[0] < 0x80 ? 1 : d[0] < 0xC0 ? 2 : d[0] < 0xE0 ? 3 : d[0] < 0xF0 ? 4 : 5; if ((int)n < k) return 0;
    size_t v = k == 1 ? d[0] : k == 5 ? 0 : d[0] & (0xFF >> k); for (int i = 1; i < k; i++) v = v << 8 | d[i];
    *len = v; return k;
}
void api_input(int slot) {
    Conn *c = &conns[slot];
    while (!c->busy && !c->closing && c->in.n) {
        const unsigned char *d = (unsigned char *)c->in.d; size_t at = 0, l; int k, full = 0, bad = 0; Req q = {.n = 0};
        /* first pass: is a whole sentence here? */
        while ((k = length(d + at, c->in.n - at, &l))) { at += k; if (!l) { full = 1; break; } if (l > 16384) { bad = 1; break; } if (c->in.n - at < l) break; at += l; }
        if (bad || (!full && c->in.n > (c->authed ? 65536 : 1024))) { c->closing = 1; return; }
        if (!full) return;
        size_t total = at; at = 0;
        while ((k = length(d + at, total - at, &l)) && l) {
            at += k; char *w = malloc(l + 1); if (!w) abort(); memcpy(w, d + at, l); w[l] = 0; at += l;
            if (!strncmp(w, ".tag=", 5)) { snprintf(q.tag, sizeof q.tag, "%s", w + 5); free(w); } else if (q.n < MAXW) q.w[q.n++] = w; else free(w);
        }
        memmove(c->in.d, c->in.d + total, c->in.n - total); c->in.n -= total;
        if (q.n) run(slot, &q);
        for (int i = 0; i < q.n; i++) free(q.w[i]);
    }
}
void api_job_done(int slot, const char *tag, int kind, int ok, const char *tmp, const char *dst) {
    Buf *o = &conns[slot].out; struct stat st;
    if (kind == J_FETCH) {
        if (!ok || stat(tmp, &st)) { unlink(tmp); trap(o, tag, "failure: could not download the file"); return; }
        if (st.st_size / 1024 > free_space_kb()) { unlink(tmp); trap(o, tag, "failure: not enough space on device"); return; }
        if (rename(tmp, dst)) { unlink(tmp); trap(o, tag, "failure: cannot write the file"); return; }
        words(o, "!re"); attrs(o, "status", "finished"); end(o, tag);
    }
    done(o, tag, NULL);
}
/* after a restart, download the hotspot pages again, one at a time, until all are here */
static time_t restore_next; static int restore_fails;
void files_restored(void) { restore_fails = 0; restore_next = mono(); }
void files_restore(void) {
    time_t n = mono(); if (!cfg.linked || n < restore_next || job_running(J_RESTORE) || job_running(J_FETCH)) return;
    for (Rec *r = tab("/madix/fetched")->head; r; r = r->next) {
        char real[600], tmp[200]; struct stat st; file_base(real, 200); snprintf(real + strlen(real), 300, "/%s", rget(r, "dst")); if (!stat(real, &st)) continue;
        if (rtrue(r, "skip")) continue;
        mkdirs(real); snprintf(tmp, sizeof tmp, "%s/restore", cfg.work); restore_fails++; restore_next = n + (restore_fails > 200 ? 300 : restore_fails > 20 ? 20 : 3);
        /* the next one gets its turn even when this one keeps failing */
        Tab *t = tab("/madix/fetched"); for (Rec **q = &t->head; *q; q = &(*q)->next) if (*q == r) { *q = r->next; break; }
        Rec **e = &t->head; while (*e) e = &(*e)->next; *e = r; r->next = NULL;
        if (job_start(J_RESTORE, -1, "", tmp, real) == 0) { alarm(35); execl(cfg.fetch, cfg.fetch, rget(r, "url"), tmp, (char *)NULL); _exit(127); }
        return;
    }
    restore_fails = 0; restore_next = n + 10;
}
