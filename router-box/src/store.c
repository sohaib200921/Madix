#include "madixd.h"
/* Everything persistent is one text file. It is written rarely (flash wear):
 * within 15 s for settings and removals, every 10 minutes for new users and usage. */
static Tab tabs[] = {
    {"/system/identity", 0}, {"/ip/hotspot", 0}, {"/ip/hotspot/profile", 0}, {"/ip/hotspot/user/profile", 0}, {"/ip/hotspot/user", 0},
    {"/ip/hotspot/ip-binding", 0}, {"/ip/hotspot/walled-garden", 0}, {"/ip/hotspot/walled-garden/ip", 0}, {"/ip/hotspot/cookie", 0},
    {"/madix/fetched", 0},
};
#define NT (int)(sizeof tabs / sizeof *tabs)
static unsigned next_id = 1; static time_t dirty_u, dirty_l;

Tab *tab(const char *p) { for (int i = 0; i < NT; i++) if (!strcmp(tabs[i].path, p)) return &tabs[i]; return NULL; }
Rec *rec_new(Tab *t) {
    Rec *r = calloc(1, sizeof *r), **q = &t->head; if (!r) abort();
    r->id = next_id++; while (*q) q = &(*q)->next;
    *q = r; return r;
}
void rec_free(Rec *r) { while (r->p) { Prop *p = r->p; r->p = p->next; free(p->k); free(p->v); free(p); } free(r); }
void rec_del(Tab *t, Rec *r) { for (Rec **q = &t->head; *q; q = &(*q)->next) if (*q == r) { *q = r->next; rec_free(r); return; } }
static Prop *pf(const Rec *r, const char *k) { for (Prop *p = r->p; p; p = p->next) if (!strcmp(p->k, k)) return p; return NULL; }
const char *rget(const Rec *r, const char *k) { Prop *p = pf(r, k); return p ? p->v : ""; }
int rhas(const Rec *r, const char *k) { return pf(r, k) != NULL; }
void rset(Rec *r, const char *k, const char *v) {
    Prop *p = pf(r, k); char *nv = strdup(v); if (!nv) abort();
    if (p) { free(p->v); p->v = nv; return; }
    Prop **q = &r->p; while (*q) q = &(*q)->next;
    *q = p = calloc(1, sizeof *p); if (!p) abort();
    p->k = strdup(k); p->v = nv;
}
void runset(Rec *r, const char *k) { for (Prop **q = &r->p; *q; q = &(*q)->next) if (!strcmp((*q)->k, k)) { Prop *p = *q; *q = p->next; free(p->k); free(p->v); free(p); return; } }
Rec *rfind(Tab *t, const char *k, const char *v) { for (Rec *r = t->head; r; r = r->next) if (!strcmp(rget(r, k), v)) return r; return NULL; }
int rtrue(const Rec *r, const char *k) { const char *v = rget(r, k); return !strcmp(v, "true") || !strcmp(v, "yes"); }

static void esc(FILE *f, const char *s) { for (; *s; s++) if (*s == '\n') fputs("\\n", f); else if (*s == '\r') fputs("\\r", f); else if (*s == '\\') fputs("\\\\", f); else fputc(*s, f); }
static void unesc(char *s) { char *o = s; for (; *s; s++) if (*s == '\\' && s[1]) { s++; *o++ = *s == 'n' ? '\n' : *s == 'r' ? '\r' : *s; } else *o++ = *s; *o = 0; }

int db_save(int clean) {
    char p[200], t[210]; snprintf(p, sizeof p, "%s/db", cfg.state); snprintf(t, sizeof t, "%s.new", p);
    FILE *f = fopen(t, "w"); if (!f) return 0;
    fchmod(fileno(f), 0600);
    fprintf(f, "MADIX1 %d\n", clean);
    for (int i = 0; i < NT; i++) {
        fprintf(f, "T%s\n", tabs[i].path);
        for (Rec *r = tabs[i].head; r; r = r->next) {
            fprintf(f, "R%u %llu %llu %llu\n", r->id, r->up, r->in, r->out);
            for (Prop *q = r->p; q; q = q->next) { fputc('P', f); esc(f, q->k); fputc('=', f); esc(f, q->v); fputc('\n', f); }
        }
    }
    fputs("E\n", f);
    int ok = !ferror(f) && !fflush(f) && !fsync(fileno(f)); ok = !fclose(f) && ok;
    if (ok) ok = !rename(t, p); else unlink(t);
    if (!ok) logmsg("system,error", "cannot save settings: %s", strerror(errno));
    dirty_u = dirty_l = 0; return ok;
}
void db_touch(int urgent) { time_t n = mono(); if (urgent) { if (!dirty_u) dirty_u = n; } else if (!dirty_l) dirty_l = n; }
void db_tick(void) { time_t n = mono(); if ((dirty_u && n - dirty_u >= 15) || (dirty_l && n - dirty_l >= 600)) db_save(0); }

void db_load(void) {
    char p[200]; snprintf(p, sizeof p, "%s/db", cfg.state);
    size_t n; char *d = slurp(p, &n, 4 << 20); int clean = 0;
    if (d && !strncmp(d, "MADIX1 ", 7) && n > 10 && !strcmp(d + n - 3, "\nE\n")) {
        clean = d[7] == '1'; Tab *t = NULL; Rec *r = NULL;
        for (char *l = strchr(d, '\n') + 1, *e; (e = strchr(l, '\n')); l = e + 1) {
            *e = 0;
            if (*l == 'T') { t = tab(l + 1); r = NULL; }
            else if (*l == 'R' && t) { unsigned id = 0; r = rec_new(t); sscanf(l + 1, "%u %llu %llu %llu", &id, &r->up, &r->in, &r->out); r->id = id; if (id >= next_id) next_id = id + 1; }
            else if (*l == 'P' && r) { char *q = strchr(l, '='); if (!q) continue; *q++ = 0; unesc(l + 1); unesc(q); rset(r, l + 1, q); }
        }
        /* After a power cut the saved counters are older than what the panel already read. Restarting them
         * from zero makes the panel carry its own totals; what was used is taken off the limits instead. */
        if (!clean) for (Rec *u = tab("/ip/hotspot/user")->head; u; u = u->next) {
            char b[64]; long lu = dur_parse(rget(u, "limit-uptime")); u64 lb = strtoull(rget(u, "limit-bytes-total"), NULL, 10);
            if (lu > 0 && u->up) { dur_fmt(lu > (long)u->up ? lu - (long)u->up : 1, b, sizeof b); rset(u, "limit-uptime", b); }
            if (lb > 0 && u->in + u->out) { snprintf(b, sizeof b, "%llu", lb > u->in + u->out ? lb - u->in - u->out : 1); rset(u, "limit-bytes-total", b); }
            u->up = u->in = u->out = 0;
        }
    } else if (d) logmsg("system,error", "settings file is damaged, starting with defaults");
    free(d);
    Rec *r;
    if (!tab("/system/identity")->head) { r = rec_new(tab("/system/identity")); rset(r, "name", "MADIX-Box"); }
    if (!tab("/ip/hotspot/profile")->head) {
        r = rec_new(tab("/ip/hotspot/profile")); rset(r, "name", "madix"); rset(r, "html-directory", "hotspot"); rset(r, "html-directory-override", "");
        rset(r, "login-by", "http-pap,mac-cookie"); rset(r, "use-radius", "false"); rset(r, "dns-name", "");
    }
    if (!tab("/ip/hotspot")->head) { r = rec_new(tab("/ip/hotspot")); rset(r, "name", "hotspot1"); rset(r, "interface", cfg.lan_if); rset(r, "profile", "madix"); rset(r, "disabled", "false"); }
    if (!tab("/ip/hotspot/user/profile")->head) { r = rec_new(tab("/ip/hotspot/user/profile")); rset(r, "name", "default"); rset(r, "shared-users", "1"); rset(r, "rate-limit", ""); }
    db_save(0); /* mark as running: a power cut from here on is an unclean stop */
}
