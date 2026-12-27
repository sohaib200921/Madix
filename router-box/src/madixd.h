/* MADIX Box: shared definitions */
#ifndef MADIXD_H
#define MADIXD_H
#define _GNU_SOURCE
#include <arpa/inet.h>
#include <ctype.h>
#include <dirent.h>
#include <errno.h>
#include <fcntl.h>
#include <netdb.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <poll.h>
#include <signal.h>
#include <stdarg.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <strings.h>
#include <sys/socket.h>
#include <sys/stat.h>
#include <sys/statvfs.h>
#include <sys/wait.h>
#include <time.h>
#include <unistd.h>

#define VERSION "0.1.0"
typedef unsigned long long u64;

/* growable buffer */
typedef struct { char *d; size_t n, cap; } Buf;
void buf_add(Buf *b, const void *p, size_t n);
void buf_str(Buf *b, const char *s);
void buf_fmt(Buf *b, const char *f, ...) __attribute__((format(printf, 2, 3)));
void buf_free(Buf *b);

/* store: menus (tables) of records of key=value */
typedef struct Prop { struct Prop *next; char *k, *v; } Prop;
typedef struct Rec { struct Rec *next; unsigned id; Prop *p; u64 up, in, out; } Rec;
typedef struct Tab { const char *path; Rec *head; } Tab;
Tab *tab(const char *path);                 /* stored table or NULL */
Rec *rec_new(Tab *t);
void rec_del(Tab *t, Rec *r);
void rec_free(Rec *r);
const char *rget(const Rec *r, const char *k);          /* "" when missing */
int rhas(const Rec *r, const char *k);
void rset(Rec *r, const char *k, const char *v);
void runset(Rec *r, const char *k);
Rec *rfind(Tab *t, const char *k, const char *v);
int rtrue(const Rec *r, const char *k);
void db_load(void);
int db_save(int clean);
void db_touch(int urgent);
void db_tick(void);

/* config */
typedef struct {
    char api_user[64], api_pass[128], api_allow[64], lan_if[16], gw[16], state[128], work[128], rom[128], fetch[128], setup[128], leases[128], tunnel_net[32];
    int api_port, http_port, max_users, idle, linked, max_files_kb;
} Cfg;
extern Cfg cfg;
void cfg_load(const char *path);

/* hotspot */
typedef struct Sess {
    struct Sess *next; unsigned id; char user[72], mac[18], ip[16], by[16];
    time_t start, last_act, last_tick; u64 in, out, fin, fout;
} Sess;
extern Sess *sessions;
Sess *sess_by_ip(const char *ip, const char *mac);
int hs_login(const char *user, const char *pass, const char *mac, const char *ip, const char *by, char *err, size_t en);
int hs_cookie_login(const char *mac, const char *ip);
void hs_logout(Sess *s, const char *why, int drop_cookie);
void hs_tick(void);
void hs_kick_user(const char *user);
void hs_counters(void);
long hs_left(const Sess *s);                /* seconds left, -1 = unlimited */
int hs_bypassed(const char *mac);           /* 1 bypassed, -1 blocked, 0 none */
void fw_sync(void);
void fw_clear(void);
void walled_refresh(void);
void walled_loaded(void);

/* http */
void http_input(int slot);

/* api */
void api_input(int slot);
void api_job_done(int slot, const char *tag, int kind, int ok, const char *tmp, const char *dst);

/* connections + jobs */
enum { C_FREE, C_API, C_HTTP };
typedef struct {
    int fd, type, busy, closing, authed; unsigned gen; time_t last, since;
    char ip[16]; Buf in, out; int file;
} Conn;
#define MAXC 48
extern Conn conns[MAXC];
enum { J_FETCH = 1, J_PING, J_WALLED, J_EVENT, J_SETUP, J_RESTORE };
int job_start(int kind, int slot, const char *tag, const char *tmp, const char *dst); /* fork: 0 in child */
int job_running(int kind);
void files_restored(void);

/* util */
extern volatile sig_atomic_t want_exit;
time_t mono(void);
void logmsg(const char *topics, const char *f, ...) __attribute__((format(printf, 2, 3)));
typedef struct { unsigned id; time_t t; char topics[24], msg[140]; } LogE;
#define MAXLOG 80
extern LogE logs[MAXLOG]; extern unsigned log_n;
long dur_parse(const char *s);
void dur_fmt(long s, char *o, size_t n);
u64 rate_parse(const char *s);              /* bits per second */
int valid_ip(const char *s);
int valid_host(const char *s);
int norm_mac(const char *s, char *o);       /* o[18] upper-case; 0 = invalid */
int arp_mac(const char *ip, char *mac);
int safe_rel(const char *p);                /* relative path without .. */
void mkdirs(const char *path);              /* parents of a file */
char *slurp(const char *path, size_t *n, size_t max);
void files_restore(void);
typedef struct { char name[32]; u64 rx, tx; long rbps, tbps; } IfS;
extern IfS ifs[24]; extern int nifs;
void if_sample(void);
extern int cpu_load;
#endif
