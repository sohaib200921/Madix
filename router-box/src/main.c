#include "madixd.h"
Cfg cfg = {.api_allow = "10.77.0.1", .lan_if = "br-lan", .gw = "10.5.50.1", .state = "/etc/madix", .work = "/tmp/madix", .rom = "/usr/share/madix/hotspot",
    .fetch = "/usr/lib/madix/fetch", .setup = "/usr/lib/madix/setup", .leases = "/tmp/dhcp.leases", .tunnel_net = "10.77.0.0/16", .api_port = 8728, .http_port = 8080, .max_users = 500, .idle = 900, .max_files_kb = 3072};
Conn conns[MAXC]; volatile sig_atomic_t want_exit; static volatile sig_atomic_t got_hup;
static struct Job { pid_t pid; int kind, slot; unsigned gen; char tag[64], tmp[200], dst[600]; } jobs[24];

void cfg_load(const char *path) {
    FILE *f = fopen(path, "r"); char l[400]; if (!f) return;
    while (fgets(l, sizeof l, f)) {
        l[strcspn(l, "\r\n")] = 0; char *v = strchr(l, '='); if (!v || *l == '#') continue; *v++ = 0;
#define S(n) if (!strcmp(l, #n)) snprintf(cfg.n, sizeof cfg.n, "%s", v)
#define I(n) if (!strcmp(l, #n)) cfg.n = atoi(v)
        S(api_user); S(api_pass); S(api_allow); S(lan_if); S(gw); S(state); S(work); S(rom); S(fetch); S(setup); S(leases); S(tunnel_net);
        I(api_port); I(http_port); I(max_users); I(idle); I(linked); I(max_files_kb);
    }
    fclose(f);
}
int job_running(int k) { for (int i = 0; i < 24; i++) if (jobs[i].pid && jobs[i].kind == k) return 1; return 0; }
int job_start(int kind, int slot, const char *tag, const char *tmp, const char *dst) {
    int i = 0; while (i < 24 && jobs[i].pid) i++;
    if (i == 24) { if (slot >= 0) api_job_done(slot, tag, J_FETCH, 0, "/nonexistent", ""); return -1; }
    pid_t p = fork();
    if (p < 0) { logmsg("system,error", "fork: %s", strerror(errno)); if (slot >= 0) api_job_done(slot, tag, J_FETCH, 0, "/nonexistent", ""); return -1; }
    if (!p) { signal(SIGPIPE, SIG_DFL); signal(SIGTERM, SIG_DFL); signal(SIGINT, SIG_DFL); signal(SIGHUP, SIG_DFL); signal(SIGCHLD, SIG_DFL); return 0; }
    jobs[i].pid = p; jobs[i].kind = kind; jobs[i].slot = slot; jobs[i].gen = slot >= 0 ? conns[slot].gen : 0; if (slot >= 0) conns[slot].busy = 1;
    snprintf(jobs[i].tag, sizeof jobs[i].tag, "%s", tag); snprintf(jobs[i].tmp, sizeof jobs[i].tmp, "%s", tmp); snprintf(jobs[i].dst, sizeof jobs[i].dst, "%s", dst);
    return p;
}
static void reap(void) {
    /* only our own jobs: popen()/system() wait for theirs */
    for (int i = 0; i < 24; i++) {
        int st; if (!jobs[i].pid || waitpid(jobs[i].pid, &st, WNOHANG) != jobs[i].pid) continue;
        struct Job j = jobs[i]; jobs[i].pid = 0; int ok = WIFEXITED(st) && !WEXITSTATUS(st);
        if (j.kind == J_WALLED) { if (ok) walled_loaded(); }
        else if (j.kind == J_RESTORE) { if (!ok || rename(j.tmp, j.dst)) unlink(j.tmp); else files_restored(); }
        else if (j.slot >= 0) {
            Conn *c = &conns[j.slot];
            if (c->type == C_API && c->gen == j.gen) { c->busy = 0; c->last = mono(); api_job_done(j.slot, j.tag, j.kind, ok, j.tmp, j.dst); api_input(j.slot); }
            else if (*j.tmp) unlink(j.tmp);
        }
    }
}
static int listen_on(int port) {
    int s = socket(AF_INET, SOCK_STREAM | SOCK_NONBLOCK | SOCK_CLOEXEC, 0), one = 1; struct sockaddr_in a = {.sin_family = AF_INET, .sin_port = htons(port)};
    setsockopt(s, SOL_SOCKET, SO_REUSEADDR, &one, sizeof one);
    if (s < 0 || bind(s, (void *)&a, sizeof a) || listen(s, 32)) { fprintf(stderr, "port %d: %s\n", port, strerror(errno)); exit(1); }
    return s;
}
static void drop(Conn *c) { close(c->fd); if (c->file >= 0) close(c->file); buf_free(&c->in); buf_free(&c->out); unsigned g = c->gen; memset(c, 0, sizeof *c); c->gen = g + 1; c->fd = c->file = -1; }
static void take(int ls, int type) {
    struct sockaddr_in a; socklen_t l = sizeof a; int fd = accept4(ls, (void *)&a, &l, SOCK_NONBLOCK | SOCK_CLOEXEC), one = 1, i, n = 0; if (fd < 0) return;
    char ip[16]; inet_ntop(AF_INET, &a.sin_addr, ip, sizeof ip);
    if (type == C_API && *cfg.api_allow && strcmp(ip, cfg.api_allow)) { close(fd); return; }
    /* slots 0-7 are kept for the panel, so busy phones never lock it out */
    int lo = type == C_API ? 0 : 8, hi = type == C_API ? 8 : MAXC;
    if (type == C_HTTP) for (i = lo; i < hi; i++) n += conns[i].type && !strcmp(conns[i].ip, ip);
    for (i = lo; i < hi && conns[i].type; i++) {}
    if (i == hi || n >= 10) { close(fd); return; }
    Conn *c = &conns[i]; setsockopt(fd, IPPROTO_TCP, TCP_NODELAY, &one, sizeof one);
    c->fd = fd; c->type = type; c->file = -1; c->since = c->last = mono(); snprintf(c->ip, sizeof c->ip, "%s", ip);
}
static void push(Conn *c) {
    for (;;) {
        if (!c->out.n && c->file >= 0) { char b[8192]; ssize_t r = read(c->file, b, sizeof b); if (r > 0) buf_add(&c->out, b, r); else { close(c->file); c->file = -1; } }
        if (!c->out.n) break;
        ssize_t w = write(c->fd, c->out.d, c->out.n);
        if (w < 0) { if (errno != EAGAIN && errno != EINTR) { drop(c); } return; }
        c->last = mono(); memmove(c->out.d, c->out.d + w, c->out.n - w); c->out.n -= w;
        if (!c->out.n && c->out.cap > 16384) buf_free(&c->out);
    }
    if (c->closing && !c->busy) { shutdown(c->fd, SHUT_WR); drop(c); }
}
static void on_sig(int s) { if (s == SIGHUP) got_hup = 1; else if (s != SIGCHLD) want_exit = 1; }

int main(int argc, char **argv) {
    const char *conf = argc > 1 ? argv[1] : "/etc/madix/box.conf";
    cfg_load(conf); mkdir(cfg.state, 0700); mkdir(cfg.work, 0755); char p[200]; snprintf(p, sizeof p, "%s/files", cfg.work); mkdir(p, 0755);
    if (!valid_ip(cfg.gw) || strpbrk(cfg.lan_if, " ;|&$`'\"\n") || (*cfg.tunnel_net && strspn(cfg.tunnel_net, "0123456789./") != strlen(cfg.tunnel_net))) { fprintf(stderr, "bad configuration\n"); return 1; }
    struct sigaction sa = {.sa_handler = on_sig}; sigaction(SIGTERM, &sa, NULL); sigaction(SIGINT, &sa, NULL); sigaction(SIGHUP, &sa, NULL); sigaction(SIGCHLD, &sa, NULL); signal(SIGPIPE, SIG_IGN);
    for (int i = 0; i < MAXC; i++) conns[i].fd = conns[i].file = -1;
    db_load(); int la = listen_on(cfg.api_port), lh = listen_on(cfg.http_port);
    logmsg("system,info", "MADIX Box %s started", VERSION); if_sample(); fw_sync(); walled_refresh();
    time_t t10 = mono(), t300 = t10;
    while (!want_exit) {
        struct pollfd f[MAXC + 2]; int m[MAXC + 2], n = 2; f[0] = (struct pollfd){la, POLLIN, 0}; f[1] = (struct pollfd){lh, POLLIN, 0};
        for (int i = 0; i < MAXC; i++) if (conns[i].type && !conns[i].busy) { f[n].fd = conns[i].fd; f[n].events = (conns[i].closing ? 0 : POLLIN) | (conns[i].out.n || conns[i].file >= 0 ? POLLOUT : 0); f[n].revents = 0; m[n++] = i; }
        int pr = poll(f, n, 1000); time_t now = mono();
        if (pr > 0) {
            for (int k = 2; k < n; k++) {
                Conn *c = &conns[m[k]]; if (!c->type || c->fd != f[k].fd) continue;
                if (f[k].revents & POLLIN) {
                    char b[4096]; ssize_t r = read(c->fd, b, sizeof b);
                    if (r > 0) { buf_add(&c->in, b, r); c->last = now; if (c->type == C_API) api_input(m[k]); else http_input(m[k]); }
                    else if (r == 0 || (errno != EAGAIN && errno != EINTR)) { drop(c); continue; }
                } else if (f[k].revents & (POLLERR | POLLHUP | POLLNVAL)) { drop(c); continue; }
                if (c->type && !c->busy) push(c);
            }
            if (f[0].revents) take(la, C_API);
            if (f[1].revents) take(lh, C_HTTP);
        }
        reap();
        for (int i = 0; i < MAXC; i++) { Conn *c = &conns[i]; if (!c->type) continue; if (!c->busy && (c->out.n || c->closing)) push(c); if (c->type && !c->busy && now - c->last > (c->type == C_HTTP ? 20 : c->authed ? 120 : 10)) drop(c); }
        if (now - t10 >= 10) { t10 = now; if_sample(); hs_tick(); db_tick(); }
        files_restore();
        if (now - t300 >= 300) { t300 = now; walled_refresh(); }
        if (got_hup) { got_hup = 0; fw_clear(); cfg_load(conf); fw_sync(); walled_refresh(); }
    }
    for (int i = 0; i < MAXC; i++) if (conns[i].type) push(&conns[i]);
    hs_counters(); db_save(1); fw_clear();
    if (want_exit == 2) { sync(); execlp("reboot", "reboot", (char *)NULL); return 1; }
    return 0;
}
