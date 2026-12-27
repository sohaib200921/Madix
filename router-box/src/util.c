#include "madixd.h"
LogE logs[MAXLOG]; unsigned log_n;
IfS ifs[24]; int nifs, cpu_load;

void buf_add(Buf *b, const void *p, size_t n) {
    if (b->n + n + 1 > b->cap) {
        size_t c = b->cap ? b->cap : 256;
        while (c < b->n + n + 1) c = c < 65536 ? c * 2 : c + 65536;
        char *d = realloc(b->d, c);
        if (!d) { fprintf(stderr, "out of memory\n"); abort(); }
        b->d = d; b->cap = c;
    }
    memcpy(b->d + b->n, p, n); b->n += n; b->d[b->n] = 0;
}
void buf_str(Buf *b, const char *s) { buf_add(b, s, strlen(s)); }
void buf_fmt(Buf *b, const char *f, ...) {
    char t[1024]; va_list a; va_start(a, f); int n = vsnprintf(t, sizeof t, f, a); va_end(a);
    if (n < 0) return;
    if ((size_t)n >= sizeof t) n = sizeof t - 1;
    buf_add(b, t, n);
}
void buf_free(Buf *b) { free(b->d); memset(b, 0, sizeof *b); }

time_t mono(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return t.tv_sec; }

void logmsg(const char *topics, const char *f, ...) {
    LogE *e = &logs[log_n % MAXLOG]; e->id = ++log_n; e->t = time(NULL);
    snprintf(e->topics, sizeof e->topics, "%s", topics);
    va_list a; va_start(a, f); vsnprintf(e->msg, sizeof e->msg, f, a); va_end(a);
    fprintf(stderr, "%s: %s\n", e->topics, e->msg);
}

/* RouterOS durations: 1w2d3h4m5s, 1d02:03:04, 00:10:00, 90 */
long dur_parse(const char *s) {
    long tot = 0;
    while (*s) {
        char *e; long n = strtol(s, &e, 10);
        if (e == s) return tot;
        if (*e == ':') { int h = 0, m = 0, c = 0; sscanf(s, "%d:%d:%d", &h, &m, &c); return tot + h * 3600L + m * 60 + c; }
        if (!strncmp(e, "ms", 2)) { s = e + 2; continue; }
        switch (*e) {
        case 'w': tot += n * 604800; break; case 'd': tot += n * 86400; break; case 'h': tot += n * 3600; break;
        case 'm': tot += n * 60; break; case 's': tot += n; break; default: return tot + n;
        }
        s = e + 1;
    }
    return tot;
}
void dur_fmt(long s, char *o, size_t n) {
    static const struct { char c; long v; } u[] = {{'w', 604800}, {'d', 86400}, {'h', 3600}, {'m', 60}, {'s', 1}};
    size_t k = 0; if (s <= 0) { snprintf(o, n, "0s"); return; }
    for (int i = 0; i < 5; i++) if (s >= u[i].v && k < n) { k += snprintf(o + k, n - k, "%ld%c", s / u[i].v, u[i].c); s %= u[i].v; }
}
u64 rate_parse(const char *s) {
    char *e; double v = strtod(s, &e);
    if (e == s || v < 0) return 0;
    if (*e == 'k' || *e == 'K') v *= 1e3; else if (*e == 'M' || *e == 'm') v *= 1e6; else if (*e == 'G' || *e == 'g') v *= 1e9;
    return (u64)v;
}
int valid_ip(const char *s) { struct in_addr a; return inet_pton(AF_INET, s, &a) == 1; }
int valid_host(const char *s) {
    size_t n = strlen(s); if (!n || n > 253 || *s == '-' || *s == '.') return 0;
    for (; *s; s++) if (!isalnum((unsigned char)*s) && *s != '.' && *s != '-') return 0;
    return 1;
}
int norm_mac(const char *s, char *o) {
    int k = 0; if (strlen(s) != 17) return 0;
    for (int i = 0; i < 17; i++) {
        if (i % 3 == 2) { if (s[i] != ':' && s[i] != '-') return 0; o[k++] = ':'; }
        else { if (!isxdigit((unsigned char)s[i])) return 0; o[k++] = toupper((unsigned char)s[i]); }
    }
    o[k] = 0; return 1;
}
int arp_mac(const char *ip, char *mac) {
    FILE *f = fopen("/proc/net/arp", "r"); char l[256], a[64], m[64], d[32]; unsigned fl; int ok = 0;
    if (!f) return 0;
    while (!ok && fgets(l, sizeof l, f))
        if (sscanf(l, "%63s %*s %x %63s %*s %31s", a, &fl, m, d) == 4 && (fl & 2) && !strcmp(a, ip) && !strcmp(d, cfg.lan_if)) ok = norm_mac(m, mac);
    fclose(f); return ok;
}
int safe_rel(const char *p) {
    if (!*p || *p == '/' || strlen(p) > 200) return 0;
    for (const char *s = p; *s;) {
        size_t n = strcspn(s, "/");
        if (!n || (n == 1 && s[0] == '.') || (n == 2 && s[0] == '.' && s[1] == '.')) return 0;
        s += n; if (*s == '/' && !*++s) return 0;
    }
    for (const char *s = p; *s; s++) if ((unsigned char)*s < 32 || *s == '\\') return 0;
    return 1;
}
void mkdirs(const char *path) {
    char t[512]; snprintf(t, sizeof t, "%s", path);
    for (char *s = t + 1; *s; s++) if (*s == '/') { *s = 0; mkdir(t, 0755); *s = '/'; }
}
char *slurp(const char *path, size_t *n, size_t max) {
    int fd = open(path, O_RDONLY | O_CLOEXEC); if (fd < 0) return NULL;
    Buf b = {0}; char t[4096]; ssize_t r;
    while ((r = read(fd, t, sizeof t)) > 0 && b.n + r <= max) buf_add(&b, t, r);
    close(fd); if (!b.d) buf_add(&b, "", 0);
    if (n) *n = b.n;
    return b.d;
}

void if_sample(void) {
    static time_t last; static u64 pt, pi; time_t now = mono(); long dt = now - last;
    FILE *f = fopen("/proc/net/dev", "r"); char l[512];
    if (f) {
        IfS nw[24]; int k = 0;
        while (k < 24 && fgets(l, sizeof l, f)) {
            char *c = strchr(l, ':'); if (!c) continue;
            *c = 0; char *nm = l; while (*nm == ' ') nm++;
            if (!strcmp(nm, "lo")) continue;
            memset(&nw[k], 0, sizeof nw[k]); snprintf(nw[k].name, sizeof nw[k].name, "%.31s", nm);
            if (sscanf(c + 1, "%llu %*u %*u %*u %*u %*u %*u %*u %llu", &nw[k].rx, &nw[k].tx) != 2) continue;
            for (int i = 0; i < nifs; i++) if (!strcmp(ifs[i].name, nw[k].name)) {
                if (dt > 0 && nw[k].rx >= ifs[i].rx && nw[k].tx >= ifs[i].tx) { nw[k].rbps = (nw[k].rx - ifs[i].rx) * 8 / dt; nw[k].tbps = (nw[k].tx - ifs[i].tx) * 8 / dt; }
            }
            k++;
        }
        memcpy(ifs, nw, sizeof nw[0] * k); nifs = k; fclose(f);
    }
    f = fopen("/proc/stat", "r");
    if (f) {
        u64 v[8] = {0}, t = 0;
        if (fscanf(f, "cpu %llu %llu %llu %llu %llu %llu %llu %llu", &v[0], &v[1], &v[2], &v[3], &v[4], &v[5], &v[6], &v[7]) == 8) {
            for (int i = 0; i < 8; i++) t += v[i];
            u64 id = v[3] + v[4]; if (pt && t > pt) cpu_load = 100 - (int)((id - pi) * 100 / (t - pt));
            pt = t; pi = id;
        }
        fclose(f);
    }
    last = now;
}
