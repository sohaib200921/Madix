#include "madixd.h"
/* Login page server for hotspot clients, and the first-time setup page. */
static void url_dec(char *s) {
    char *o = s;
    for (; *s; s++) {
        if (*s == '+') *o++ = ' ';
        else if (*s == '%' && isxdigit((unsigned char)s[1]) && isxdigit((unsigned char)s[2])) { char h[3] = {s[1], s[2], 0}; int c = strtol(h, NULL, 16); if (c) *o++ = c; s += 2; }
        else *o++ = *s;
    }
    *o = 0;
}
static void url_enc(Buf *b, const char *s) { for (; *s; s++) if (isalnum((unsigned char)*s) || strchr("-_.~", *s)) buf_add(b, s, 1); else buf_fmt(b, "%%%02X", (unsigned char)*s); }
/* value of a form field; empty when missing */
static void field(const char *q, const char *k, char *o, size_t n) {
    size_t kl = strlen(k); *o = 0;
    while (q && *q) {
        const char *e = q + strcspn(q, "&");
        if (!strncmp(q, k, kl) && q[kl] == '=') {
            size_t l = e - q - kl - 1; char *t = strndup(q + kl + 1, l); if (!t) return;
            url_dec(t); snprintf(o, n, "%s", t); free(t); return;
        }
        q = *e ? e + 1 : NULL;
    }
}
static int clean_text(const char *s) { for (; *s; s++) if ((unsigned char)*s < 32 || strchr("<>\"'\\&`", *s)) return 0; return 1; }
/* a return address that is safe inside a page and a header */
static void clean_url(const char *s, char *o, size_t n) {
    size_t k = 0; *o = 0; if (strncmp(s, "http://", 7) && strncmp(s, "https://", 8)) return;
    for (; *s && k + 4 < n; s++) if ((unsigned char)*s <= 32 || (unsigned char)*s > 126 || strchr("<>\"'\\`", *s)) k += snprintf(o + k, n - k, "%%%02X", (unsigned char)*s); else o[k++] = *s;
    o[k] = 0;
}

typedef struct { const char *ip, *mac, *err, *dst, *user; Sess *s; } Ctx;
static void human(u64 v, char *o, size_t n) { if (v >= 1073741824ULL) snprintf(o, n, "%.1f GiB", v / 1073741824.0); else if (v >= 1048576) snprintf(o, n, "%.1f MiB", v / 1048576.0); else if (v >= 1024) snprintf(o, n, "%.1f KiB", v / 1024.0); else snprintf(o, n, "%llu B", v); }
static void var(const Ctx *c, const char *k, char *o, size_t n) {
    *o = 0; Sess *s = c->s; time_t now = mono(); long left = s ? hs_left(s) : -1;
    size_t kl = strlen(k);
    if (kl > 4 && kl < 60 && !strcmp(k + kl - 4, "-esc")) { char b[64], v[1024]; snprintf(b, sizeof b, "%.*s", (int)(kl - 4), k); var(c, b, v, sizeof v); Buf e = {0}; url_enc(&e, v); if (e.d) snprintf(o, n, "%s", e.d); buf_free(&e); return; }
    if (!strcmp(k, "link-login-only")) snprintf(o, n, "http://%s/login", cfg.gw);
    else if (!strcmp(k, "link-login")) { Buf e = {0}; url_enc(&e, c->dst); snprintf(o, n, "http://%s/login%s%s", cfg.gw, e.n ? "?dst=" : "", e.n ? e.d : ""); buf_free(&e); }
    else if (!strcmp(k, "link-orig") || !strcmp(k, "link-redirect")) snprintf(o, n, "%s", *c->dst || k[5] == 'o' ? c->dst : "");
    else if (!strcmp(k, "link-logout")) snprintf(o, n, "http://%s/logout", cfg.gw);
    else if (!strcmp(k, "link-status")) snprintf(o, n, "http://%s/status", cfg.gw);
    else if (!strcmp(k, "mac")) snprintf(o, n, "%s", c->mac);
    else if (!strcmp(k, "ip")) snprintf(o, n, "%s", c->ip);
    else if (!strcmp(k, "error") || !strcmp(k, "error-orig")) snprintf(o, n, "%s", c->err);
    else if (!strcmp(k, "username")) snprintf(o, n, "%s", s ? s->user : c->user);
    else if (!strcmp(k, "identity")) snprintf(o, n, "%s", rget(tab("/system/identity")->head, "name"));
    else if (!strcmp(k, "hostname") || !strcmp(k, "server-address")) snprintf(o, n, "%s", cfg.gw);
    else if (!strcmp(k, "server-name")) snprintf(o, n, "%s", tab("/ip/hotspot")->head ? rget(tab("/ip/hotspot")->head, "name") : "");
    else if (!strcmp(k, "logged-in")) snprintf(o, n, "%s", s ? "yes" : "no");
    else if (!strcmp(k, "login-by")) snprintf(o, n, "%s", s ? s->by : "");
    else if (!strcmp(k, "login-by-mac") || !strcmp(k, "trial")) snprintf(o, n, "no");
    else if (s) {
        if (!strcmp(k, "uptime")) dur_fmt(now - s->start, o, n);
        else if (!strcmp(k, "uptime-secs")) snprintf(o, n, "%ld", (long)(now - s->start));
        else if (!strcmp(k, "bytes-in")) snprintf(o, n, "%llu", s->in);
        else if (!strcmp(k, "bytes-out")) snprintf(o, n, "%llu", s->out);
        else if (!strcmp(k, "bytes-in-nice")) human(s->in, o, n);
        else if (!strcmp(k, "bytes-out-nice")) human(s->out, o, n);
        else if (!strcmp(k, "session-time-left") && left >= 0) dur_fmt(left, o, n);
        else if (!strcmp(k, "session-time-left-secs") && left >= 0) snprintf(o, n, "%ld", left);
        else if (!strcmp(k, "refresh-timeout")) snprintf(o, n, "1m");
        else if (!strcmp(k, "refresh-timeout-secs")) snprintf(o, n, "60");
    }
}
static int cond(const Ctx *c, char *e) {
    char v[1024], *op = strstr(e, "=="); int neg = 0, q;
    if (!op && (op = strstr(e, "!="))) neg = 1;
    char *w = NULL; if (op) { *op = 0; w = op + 2; while (*w == ' ') w++; size_t l = strlen(w); while (l && w[l - 1] == ' ') w[--l] = 0; q = l > 1 && (*w == '\'' || *w == '"') && w[l - 1] == *w; if (q) { w[l - 1] = 0; w++; } }
    while (*e == ' ') e++;
    size_t l = strlen(e); while (l && e[l - 1] == ' ') e[--l] = 0;
    var(c, e, v, sizeof v);
    if (!op) return *v && strcmp(v, "no");
    return (!strcmp(v, w)) != neg;
}
static void render(Buf *o, const char *t, const Ctx *c) {
    int on[10] = {1}, done[10] = {1}, d = 0;
    while (*t) {
        const char *p = strstr(t, "$("), *e; if (!p) p = t + strlen(t);
        if (on[d]) buf_add(o, t, p - t);
        if (!*p) return;
        e = strchr(p, ')'); if (!e || e - p > 200) { if (on[d]) buf_add(o, "$(", 2); t = p + 2; continue; }
        char k[208]; snprintf(k, sizeof k, "%.*s", (int)(e - p - 2), p + 2); t = e + 1;
        if (!strncmp(k, "if ", 3)) { if (d < 9) { d++; done[d] = !on[d - 1]; on[d] = on[d - 1] && cond(c, k + 3); done[d] |= on[d]; } }
        else if (!strncmp(k, "elif ", 5)) { if (d) { on[d] = !done[d] && cond(c, k + 5); done[d] |= on[d]; } }
        else if (!strcmp(k, "else")) { if (d) { on[d] = !done[d]; done[d] = 1; } }
        else if (!strcmp(k, "endif")) { if (d) d--; }
        else if (on[d]) { char v[1024]; var(c, k, v, sizeof v); buf_str(o, v); }
    }
}

static void head(Conn *c, int code, const char *type, long len, const char *extra) {
    buf_fmt(&c->out, "HTTP/1.1 %d %s\r\nConnection: close\r\nCache-Control: %s\r\nContent-Type: %s\r\nContent-Length: %ld\r\n%s\r\n", code, code == 200 ? "OK" : code == 302 ? "Found" : code == 404 ? "Not Found" : "Error",
        strncmp(type, "text/html", 9) ? "max-age=3600" : "no-store", type, len, extra);
    c->closing = 1;
}
static void redirect(Conn *c, const char *url) { char x[1400]; snprintf(x, sizeof x, "Location: %.1300s\r\n", url); head(c, 302, "text/html", 0, x); }
static void html(Conn *c, int code, const Buf *b) { head(c, code, "text/html; charset=utf-8", b->n, ""); buf_add(&c->out, b->d ? b->d : "", b->n); }

static const char *page_dir(void) {
    Rec *hs = tab("/ip/hotspot")->head, *p = hs ? rfind(tab("/ip/hotspot/profile"), "name", rget(hs, "profile")) : NULL; if (!p) p = tab("/ip/hotspot/profile")->head;
    const char *o = p ? rget(p, "html-directory-override") : ""; return *o ? o : p ? rget(p, "html-directory") : "hotspot";
}
/* downloaded pages first, then the ones built into the firmware */
static int page_path(const char *rel, char *o, size_t n) {
    struct stat st; if (!safe_rel(rel) || !safe_rel(page_dir())) return 0;
    snprintf(o, n, "%s/files/%s/%s", cfg.work, page_dir(), rel); if (!stat(o, &st) && S_ISREG(st.st_mode)) return 1;
    snprintf(o, n, "%s/%s", cfg.rom, rel); return !stat(o, &st) && S_ISREG(st.st_mode);
}
static int page(Conn *c, const char *rel, const Ctx *x) {
    char p[600]; if (!page_path(rel, p, sizeof p)) return 0;
    char *t = slurp(p, NULL, 1 << 20); if (!t) return 0;
    Buf b = {0}; render(&b, t, x); free(t); html(c, 200, &b); buf_free(&b); return 1;
}
static const char *mime(const char *p) {
    static const char *m[][2] = {{".html", "text/html; charset=utf-8"}, {".htm", "text/html; charset=utf-8"}, {".js", "application/javascript; charset=utf-8"}, {".css", "text/css; charset=utf-8"}, {".png", "image/png"}, {".jpg", "image/jpeg"}, {".jpeg", "image/jpeg"}, {".gif", "image/gif"}, {".svg", "image/svg+xml"}, {".webp", "image/webp"}, {".ico", "image/x-icon"}, {".woff2", "font/woff2"}, {".woff", "font/woff"}, {".ttf", "font/ttf"}, {".json", "application/json"}, {".txt", "text/plain; charset=utf-8"}};
    const char *e = strrchr(p, '.'); for (size_t i = 0; e && i < sizeof m / sizeof *m; i++) if (!strcasecmp(e, m[i][0])) return m[i][1];
    return "application/octet-stream";
}

/* card guessing: ten wrong tries a minute per device */
static struct { char mac[18]; int n; time_t t; } bad[32];
static int too_many(const char *mac, int add) {
    int old = 0; time_t n = mono();
    for (int i = 0; i < 32; i++) {
        if (!strcmp(bad[i].mac, mac)) { if (n - bad[i].t > 60) { bad[i].n = 0; bad[i].t = n; } bad[i].n += add; return bad[i].n >= 10; }
        if (bad[i].t < bad[old].t) old = i;
    }
    if (add) { snprintf(bad[old].mac, 18, "%s", mac); bad[old].n = 1; bad[old].t = n; }
    return 0;
}

static void setup_page(Conn *c, const char *body, int post) {
    char p[200], msg[200] = "", st[300] = ""; Buf b = {0};
    snprintf(p, sizeof p, "%s/setup.status", cfg.work);
    if (post && !job_running(J_SETUP)) {
        char cmd[600], ssid[40], pw[72], url[300] = ""; field(body, "cmd", cmd, sizeof cmd); field(body, "ssid", ssid, sizeof ssid); field(body, "pw", pw, sizeof pw);
        const char *u = strstr(cmd, "https://"), *e;
        if (u) { e = u; while (*e && (isalnum((unsigned char)*e) || strchr(":/.-_", *e))) e++; if (e - u < 290) snprintf(url, sizeof url, "%.*s", (int)(e - u), u); }
        size_t l = strlen(url), k = strlen(ssid);
        int utf = 1; for (char *q = ssid; *q; q++) if ((unsigned char)*q < 32) utf = 0;
        if (l < 60 || strcmp(url + l - 4, ".rsc") || !strstr(url, "/routers/setup/")) snprintf(msg, sizeof msg, "أمر الربط غير صحيح. انسخه كاملاً من اللوحة.");
        else if (!k || k > 32 || !utf) snprintf(msg, sizeof msg, "اسم الشبكة لازم يكون من 1 إلى 32 بايت (16 حرفاً عربياً).");
        else if (strlen(pw) < 8 || strpbrk(pw, "\n\r")) snprintf(msg, sizeof msg, "كلمة سر الجهاز 8 أحرف على الأقل.");
        else {
            FILE *f = fopen(p, "w"); if (f) { fputs("work بدأ التجهيز…\n", f); fclose(f); }
            if (job_start(J_SETUP, -1, "", "", "") == 0) { execl(cfg.setup, cfg.setup, url, ssid, pw, p, (char *)NULL); _exit(1); }
            redirect(c, "/madix"); return;
        }
    }
    char *s = slurp(p, NULL, 250); if (s) { snprintf(st, sizeof st, "%s", s); free(s); st[strcspn(st, "\n")] = 0; }
    if (!strcmp(st, "done")) snprintf(st, sizeof st, "work تم الربط، الجهاز يطبّق الإعدادات الآن…"); // until the reload that marks it linked
    int work = !strncmp(st, "work ", 5) && job_running(J_SETUP), err = !strncmp(st, "error ", 6);
    buf_str(&b, "<!doctype html><html lang=ar dir=rtl><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'>");
    if (work) buf_str(&b, "<meta http-equiv=refresh content=3>");
    buf_str(&b, "<title>MADIX Box</title><style>body{font:16px/1.7 system-ui,Tahoma,sans-serif;background:#f3f6fb;color:#12213a;margin:0;padding:24px 16px}main{max-width:460px;margin:auto}h1{font-size:22px;margin:0 0 4px}label{display:block;margin:16px 0 4px;font-weight:600}input,textarea{width:100%;box-sizing:border-box;font:inherit;padding:10px;border:1px solid #b9c5d8;border-radius:8px;background:#fff}textarea{direction:ltr;height:110px;font-size:13px}button{margin-top:20px;width:100%;font:inherit;font-weight:700;padding:12px;border:0;border-radius:8px;background:#1257d6;color:#fff}.m{padding:10px 12px;border-radius:8px;background:#fff;border:1px solid #b9c5d8;margin-top:14px}.e{border-color:#c62828;color:#a11919}</style><main><h1>MADIX Box</h1>");
    if (cfg.linked) buf_str(&b, "<div class=m>الجهاز مربوط باللوحة. لإعادة الربط من الأول: اضغط زر Reset خلف الراوتر 10 ثوانٍ.</div>");
    else if (work) buf_fmt(&b, "<div class=m>%s</div>", st + 5);
    else {
        if (*msg || err) buf_fmt(&b, "<div class='m e'>%s</div>", *msg ? msg : st + 6);
        buf_str(&b, "<p>وصّل كابل الإنترنت بمنفذ WAN الأزرق، ومن اللوحة أضف جهاز MikroTik جديد واختر «نفق آمن»، ثم انسخ أمر الربط هنا.</p><form method=post action=/madix><label>أمر الربط من اللوحة</label><textarea name=cmd required></textarea><label>اسم شبكة الواي فاي</label><input name=ssid value=MADIX maxlength=32 required><label>كلمة سر الجهاز (لدخول SSH عند الصيانة)</label><input name=pw type=password minlength=8 required><button>اربط الجهاز</button></form>");
    }
    buf_str(&b, "</main></html>"); html(c, 200, &b); buf_free(&b);
}

static void handle(Conn *c, char *path, char *query, const char *host, const char *body, int post) {
    char mac[18] = "", err[200] = "", dst[700] = "", raw[1000], user[72] = "", pass[140] = "", to[1300];
    const char *form = post ? body : query;
    char h[128]; snprintf(h, sizeof h, "%s", host); h[strcspn(h, ":")] = 0;
    int ours = !strcmp(h, cfg.gw) || !*h;
    if (!cfg.linked) { if (ours && !strcmp(path, "/madix")) { setup_page(c, body, post); return; } snprintf(to, sizeof to, "http://%s/madix", cfg.gw); redirect(c, to); return; }
    if (!arp_mac(c->ip, mac)) { Buf b = {0}; buf_str(&b, "<!doctype html><meta charset=utf-8><p>MADIX Box</p>"); html(c, 200, &b); buf_free(&b); return; }
    Sess *s = sess_by_ip(c->ip, mac);
    if (!ours) {
        /* a captured request: remember where it was going */
        snprintf(raw, sizeof raw, "http://%s%s%s%s", h, path, *query ? "?" : "", query); clean_url(raw, dst, sizeof dst);
        if (!s && hs_cookie_login(mac, c->ip)) s = sess_by_ip(c->ip, mac);
        if (s) { redirect(c, dst); return; }
        Buf e = {0}; url_enc(&e, dst); snprintf(to, sizeof to, "http://%s/login?dst=%.1200s", cfg.gw, e.d ? e.d : ""); buf_free(&e); redirect(c, to); return;
    }
    field(form, "dst", raw, sizeof raw); clean_url(raw, dst, sizeof dst);
    Ctx x = {c->ip, mac, err, dst, user, s};
    if (!strcmp(path, "/madix")) { setup_page(c, "", 0); return; }
    if (!strcmp(path, "/") || !strcmp(path, "/login")) {
        field(form, "username", user, sizeof user); field(form, "password", pass, sizeof pass);
        if (*user) {
            if (!clean_text(user)) { *user = 0; snprintf(err, sizeof err, "invalid username or password"); }
            else if (too_many(mac, 0)) snprintf(err, sizeof err, "too many attempts, wait a minute");
            else if (hs_login(user, pass, mac, c->ip, "http-pap", err, sizeof err)) {
                x.s = sess_by_ip(c->ip, mac); if (page(c, "alogin.html", &x)) return;
                snprintf(to, sizeof to, "%s", *dst ? dst : "/status"); redirect(c, to); return;
            } else { if (!strncmp(err, "invalid", 7)) too_many(mac, 1); x.s = sess_by_ip(c->ip, mac); }
        } else if (!s && hs_cookie_login(mac, c->ip)) s = sess_by_ip(c->ip, mac);
        if (!*err && s) { redirect(c, *dst ? dst : "/status"); return; }
        if (page(c, "login.html", &x)) return;
    } else if (!strcmp(path, "/logout")) {
        if (s) { Sess copy = *s; hs_logout(s, "user request", 1); snprintf(user, sizeof user, "%s", copy.user); x.s = &copy; if (page(c, "logout.html", &x)) return; }
        redirect(c, "/login"); return;
    } else if (!strcmp(path, "/status")) {
        if (!s) { redirect(c, "/login"); return; }
        hs_counters(); if (page(c, "status.html", &x)) return;
    } else {
        char p[600], *rel = path + 1, *dot;
        if (page_path(rel, p, sizeof p)) {
            dot = strrchr(rel, '.');
            if (dot && (!strcasecmp(dot, ".html") || !strcasecmp(dot, ".htm"))) { if (page(c, rel, &x)) return; }
            else { int fd = open(p, O_RDONLY | O_CLOEXEC); struct stat st; if (fd >= 0 && !fstat(fd, &st)) { head(c, 200, mime(rel), st.st_size, ""); c->file = fd; return; } if (fd >= 0) close(fd); }
        }
    }
    Buf b = {0}; buf_str(&b, "<!doctype html><meta charset=utf-8><p>404</p>"); html(c, 404, &b); buf_free(&b);
}

void http_input(int slot) {
    Conn *c = &conns[slot]; if (!c->in.d || c->closing) return;
    char *e = strstr(c->in.d, "\r\n\r\n"); if (!e) { if (c->in.n > 8192) c->closing = 1; return; }
    size_t hl = e - c->in.d + 4; long len = 0; char host[128] = "";
    for (char *l = strstr(c->in.d, "\r\n"); l && l < e; l = strstr(l + 2, "\r\n")) {
        if (!strncasecmp(l + 2, "content-length:", 15)) len = atol(l + 17);
        if (!strncasecmp(l + 2, "host:", 5)) { char *h = l + 7; while (*h == ' ') h++; size_t n = strcspn(h, "\r"); snprintf(host, sizeof host, "%.*s", (int)(n < 120 ? n : 120), h); }
    }
    if (len < 0 || len > 8192) { c->closing = 1; return; }
    if (c->in.n < hl + len) return;
    char root[] = "/", *body = strndup(c->in.d + hl, len), *m = c->in.d, *p = strchr(m, ' '), *q; if (!body) return;
    if (!p) { c->closing = 1; free(body); return; }
    *p++ = 0; p[strcspn(p, " \r\n")] = 0;
    if (!strncasecmp(p, "http://", 7)) { q = strchr(p + 7, '/'); p = q ? q : root; }
    q = strchr(p, '?'); if (q) *q++ = 0;
    char path[600], query[2000]; snprintf(path, sizeof path, "%s", p); snprintf(query, sizeof query, "%s", q ? q : ""); url_dec(path);
    if (*path != '/') c->closing = 1; else handle(c, path, query, host, body, !strcmp(m, "POST"));
    if (!strcmp(m, "HEAD")) { if (c->file >= 0) { close(c->file); c->file = -1; } char *z = c->out.d ? strstr(c->out.d, "\r\n\r\n") : NULL; if (z) c->out.n = z - c->out.d + 4; }
    free(body); buf_free(&c->in);
}
