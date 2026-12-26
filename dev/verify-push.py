#!/usr/bin/env python3
"""Notifications from the user's own server: the whole road through Apache and PHP-FPM.

  dev/verify-push.py BASE NETWORK MYSQL_DB [APP_DIR]
  e.g. dev/verify-push.py http://madix.test galaxy-net mnx_galaxy_net /srv/madix-p

Needs the demo data (owner1 / Owner12345), the push service running and Apache in front of it. Development only."""
import json, re, socket, subprocess, sys, threading, time, urllib.parse, urllib.request
from urllib.error import HTTPError

BASE, NET, DB = sys.argv[1:4]
DIR = sys.argv[4] if len(sys.argv) > 4 else '/srv/madix'
HOST = urllib.parse.urlparse(BASE).hostname
API = f'{BASE}/{NET}/api/app/v1'
opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
bad = 0
n = 0


def check(name, ok, detail=''):
    global bad, n
    n += 1
    bad += 0 if ok else 1
    print(('ok   ' if ok else 'FAIL ') + name + ('' if ok else f'   {detail}'))


def call(method, path, token=None, data=None):
    url = path if path.startswith('http') else API + path
    body = None if data is None else json.dumps(data).encode()
    r = urllib.request.Request(url, body, {'Content-Type': 'application/json', 'Accept': 'application/json'} | ({'Authorization': 'Bearer ' + token} if token else {}), method=method)
    try:
        with opener.open(r, timeout=30) as a:
            return a.status, json.load(a)
    except HTTPError as e:
        try:
            return e.code, json.load(e)
        except ValueError:
            return e.code, {}


def sql(q):
    return subprocess.run(['mariadb', '--default-character-set=utf8mb4', '-N', DB, '-e', q], capture_output=True, text=True, check=True).stdout.strip()


def php(code):
    """code inside the network, as the scheduled task runs it"""
    boot = ('require $argv[1] . "/app/bootstrap.php"; App\\Core\\Platform::boot();'
            'App\\Controllers\\MobileAuthController::enterTenant(App\\Core\\Platform::tenantBySlug($argv[2]));')
    r = subprocess.run(['runuser', '-u', 'www-data', '--', 'env', 'MADIX_PUSH_DIR=/run/madix', 'php', '-r', boot + code, DIR, NET], capture_output=True, text=True)
    if r.returncode or 'rror' in r.stderr:
        print(r.stdout, r.stderr)
    return r.stdout.strip()


class Phone(threading.Thread):
    """one phone on the line: reads what the server says until it closes"""

    def __init__(self, ticket, name=''):
        super().__init__(daemon=True)
        self.lines, self.status, self.head, self.closed, self.sock = [], 0, '', False, None
        self.ticket, self.who = ticket, name
        self.start()
        for _ in range(100):
            if self.status:
                break
            time.sleep(0.05)

    def run(self):
        s = self.sock = socket.create_connection(('127.0.0.1', 80), 10)
        s.sendall(f'GET /api/push/stream HTTP/1.1\r\nHost: {HOST}\r\nAccept-Encoding: gzip, br\r\nX-Push-Ticket: {self.ticket}\r\n\r\n'.encode())
        s.settimeout(60)
        buf = b''
        try:
            while True:
                d = s.recv(4096)
                if not d:
                    break
                buf += d
                if not self.status and b'\r\n\r\n' in buf:
                    head, buf = buf.split(b'\r\n\r\n', 1)
                    self.head = head.decode()
                    self.status = int(self.head.split()[1])
                for m in re.findall(rb'\{[^{}]*\}', buf):
                    self.lines.append((time.time(), json.loads(m)))
                    buf = buf.split(m, 1)[1]
                if self.status and re.search(rb'(^|\r\n)0\r\n\r\n$', buf):
                    break  # the last chunk: the answer ended, though Apache keeps the connection
        except OSError:
            pass
        self.closed = True

    def heard(self, kind='new'):
        return [at for at, m in self.lines if m.get('t') == kind]

    def bye(self):
        try:
            self.sock.shutdown(socket.SHUT_RDWR)
        except OSError:
            pass


def login(user='owner1', password='Owner12345', device='verify-push'):
    s, d = call('POST', '/login', None, {'username': user, 'password': password, 'device': device})
    assert d.get('token'), d
    return d['token']


def alert(kind, level, title, message='null', router='null', ref='null', extra=''):
    return php(f'echo App\\Services\\Notifier::alert("{kind}", "{level}", "{title}", {message}, {router}, {ref}, 0, false);')


owner = login()
sql("DELETE FROM throttle WHERE `key` LIKE 'push-test%'")
s, o = call('POST', '/push/open', owner, {'off': '', 'sale_min': 200})
check('the server offers the line', s == 200 and o['live'] and o['ticket'] and o['path'] == '/api/push/stream', o)
check('the owner sees every section', len(o['groups']) == 10, o['groups'])
check('without signing in nothing opens', call('POST', '/push/open', None, {})[0] == 401)
check('the inbox needs a session', call('GET', '/push/inbox?cursor=a1.s1')[0] == 401)

p = Phone(o['ticket'])
check('the line opens through Apache', p.status == 200 and p.heard('hi'), (p.status, p.head))
check('it is not compressed or cached', 'content-encoding' not in p.head.lower() and 'no-store' in p.head.lower(), p.head)
for name, t in (('no ticket', ''), ('a forged ticket', o['ticket'][:-4] + 'aaaa'), ('a changed ticket', 'A' + o['ticket'][1:])):
    check(name + ' is refused', Phone(t).status == 401)
old = php('echo App\\Services\\PushLine::ticket(App\\Core\\Platform::rootKey(), "n1", "9", ["router_down"], 0, time() - 1);')
check('an expired ticket is refused', Phone(old).status == 401)

# an alert reaches the phone, with its content through the session only
router = sql('SELECT id FROM routers WHERE is_active = 1 ORDER BY id LIMIT 1')
t0 = time.time()
alert('router_down', 'danger', 'انقطع الاتصال بجهاز MikroTik تجربة', router=router)
time.sleep(1.6)
check('a new alert wakes the phone within two seconds', len(p.heard()) == 1 and p.heard()[0] - t0 < 2.2, p.lines)
check('the line carries no content', all(set(m) <= {'t', 'beat'} for _, m in p.lines), p.lines)
s, i = call('GET', f"/push/inbox?cursor={o['cursor']}&sale_min=200", owner)
check('the inbox has it once', [x['title'] for x in i['items']] == ['انقطع الاتصال بجهاز MikroTik تجربة'] and i['more'] == 0, i)
check('with what the phone needs', i['items'][0]['tag'] == f'router:{router}' and i['items'][0]['group'] == 'outages' and i['items'][0]['level'] == 'danger' and i['items'][0]['kind'] == 'alert', i['items'])
c = i['cursor']
check('and not again', call('GET', f'/push/inbox?cursor={c}&sale_min=200', owner)[1]['items'] == [])
alert('router_up', 'success', 'عاد جهاز MikroTik تجربة', router=router)
s, i = call('GET', f'/push/inbox?cursor={c}', owner)
check('the return replaces the outage on the phone', i['items'][0]['tag'] == f'router:{router}' and i['items'][0]['level'] == 'success', i)
c = i['cursor']
check('a new phone starts from now, without old alerts', call('GET', '/push/inbox', owner)[1]['items'] == [] and call('GET', '/push/inbox?cursor=xx', owner)[1]['cursor'] == c)

# several at once: one wake
time.sleep(1.2)
before = len(p.heard())
for k in range(4):
    php(f'for ($k = 0; $k < 5; $k++) App\\Services\\Notifier::alert("power", "warning", "بطارية {k}-$k", null, null, "power-warn:" . (90 + {k} * 5 + $k), 0, false);')
time.sleep(1.8)
woke = len(p.heard()) - before
check('twenty alerts together wake it a few times, not twenty', 1 <= woke <= 4, woke)
s, i = call('GET', f'/push/inbox?cursor={c}', owner)
check('twelve are shown and the rest is a number', len(i['items']) == 12 and i['more'] == 8, (len(i['items']), i['more']))
check('in the order they happened', [x['id'] for x in i['items']] == sorted(x['id'] for x in i['items']))
c = i['cursor']

# what the phone switched off
s, o2 = call('POST', '/push/open', owner, {'off': 'power,network', 'sale_min': 500})
p.bye()
p = Phone(o2['ticket'])
alert('power', 'danger', 'لا تصل')
time.sleep(1.3)
check('a section switched off does not wake the phone', not p.heard(), p.lines)
check('nor does it come in the inbox', call('GET', f'/push/inbox?cursor={c}&off=power,network', owner)[1]['items'] == [])

# sales: above the amount the phone chose, by someone else
cat = sql("SELECT category_id FROM cards WHERE status='new' AND is_disabled=0 GROUP BY category_id ORDER BY COUNT(*) DESC LIMIT 1")
other = sql('SELECT id FROM employees WHERE is_owner = 0 ORDER BY id LIMIT 1')
sell = lambda price, who: php(f'App\\Core\\Auth::actingAs(App\\Core\\DB::row("SELECT * FROM employees WHERE id = ?", [{who}])); echo App\\Services\\SalesService::sell("direct", null, {cat}, 1, {price}.0, 0.0, {price}.0, null, null)["sale_id"];')
cur = call('GET', '/push/inbox', owner)[1]['cursor']
sales = [sell(100, other)]
time.sleep(1.2)
check('a small sale does not wake the phone', not p.heard(), p.lines)
sales.append(sell(750, other))
time.sleep(1.5)
check('a big sale does', len(p.heard()) == 1, p.lines)
i = call('GET', f'/push/inbox?cursor={cur}&sale_min=500', owner)[1]
check('and says how much, what and who', len(i['items']) == 1 and '750' in i['items'][0]['title'] and i['items'][0]['kind'] == 'sale', i)
me = sql("SELECT id FROM employees WHERE username = 'owner1'")
cur = i['cursor']
sales.append(sell(900, me))
check('the phone\'s owner is not told about a sale they made', call('GET', f'/push/inbox?cursor={cur}&sale_min=500', owner)[1]['items'] == [])

# an employee gets what their permissions allow
sql(f"DELETE FROM employees WHERE username = 'pushtest'; INSERT INTO employees (name, username, password_hash, is_owner, status, session_version, router_scope, created_at, updated_at) SELECT 'موظف تجربة', 'pushtest', password_hash, 0, 'active', 1, 'all', NOW(), NOW() FROM employees WHERE username = 'owner1'")
emp = sql("SELECT id FROM employees WHERE username = 'pushtest'")
grant = lambda *ps: sql(f'DELETE FROM employee_permissions WHERE employee_id = {emp};' + ''.join(f"INSERT INTO employee_permissions (employee_id, permission) VALUES ({emp}, '{x}');" for x in ps))
grant('dashboard.view')
staff = login('pushtest', device='verify-push-staff')
s, e = call('POST', '/push/open', staff, {'sale_min': 1})
check('an employee without alerts has nothing to switch on', e['groups'] == [], e['groups'])
grant('alerts.view', 'power.view')
e = call('POST', '/push/open', staff, {'sale_min': 1})[1]
check('and only the sections of their permissions', [g['key'] for g in e['groups']] == ['power'], e['groups'])
ps = Phone(e['ticket'])
cur = e['cursor']
alert('router_down', 'danger', 'انقطاع لا يخصه', router=router)
sales.append(sell(800, other))
time.sleep(1.4)
check('what is not theirs does not wake them', not ps.heard(), ps.lines)
check('and never reaches them', call('GET', f'/push/inbox?cursor={cur}&sale_min=1', staff)[1]['items'] == [])
alert('power', 'warning', 'بطارية تخصه')
time.sleep(1.4)
check('what is theirs does', len(ps.heard()) == 1 and [x['title'] for x in call('GET', f'/push/inbox?cursor={cur}', staff)[1]['items']] == ['بطارية تخصه'], ps.lines)
w = call('GET', '/widget', staff)[1]
check('the home screen numbers follow the permissions too', w['sales'] is None and w['devices'] is None and w['people'] is None, w)
w = call('GET', '/widget', owner)[1]
check('the owner has all of them', w['sales'] and w['devices']['total'] >= w['devices']['online'] and len(w['people']['day']) <= 25, w)

# only their routers
two = sql('SELECT id FROM routers WHERE is_active = 1 ORDER BY id LIMIT 2').split()
grant('alerts.view', 'routers.view')
sql(f"UPDATE employees SET router_scope = 'selected' WHERE id = {emp}; INSERT INTO employee_routers (employee_id, router_id) VALUES ({emp}, {two[0]})")
cur = call('GET', '/push/inbox', staff)[1]['cursor']
alert('router_down', 'danger', 'جهازه', router=two[0])
alert('router_down', 'danger', 'جهاز غيره', router=two[1])
check('an employee of one device hears about that device only', [x['title'] for x in call('GET', f'/push/inbox?cursor={cur}', staff)[1]['items']] == ['جهازه'])

# the trial notification goes the whole way, to this phone only
s, o = call('POST', '/push/open', owner, {'sale_min': 0})
p.bye(); p = Phone(o['ticket']); ps.bye(); ps = Phone(call('POST', '/push/open', staff, {})[1]['ticket'])
s, t = call('POST', '/push/test', owner)
time.sleep(1.3)
check('the trial wakes this phone', t['live'] and len(p.heard()) == 1, p.lines)
check('and no other', not ps.heard())
i = call('GET', f"/push/inbox?cursor={o['cursor']}", owner)[1]
check('and arrives once', [x['kind'] for x in i['items']] == ['test'] and call('GET', f"/push/inbox?cursor={o['cursor']}", owner)[1]['items'] == [], i)

# the same phone again: the old line is closed
q = Phone(call('POST', '/push/open', owner, {})[1]['ticket'])
time.sleep(0.5)
check('a phone has one line: the new one closes the old', p.closed and q.status == 200 and not q.closed)

# signing out
call('POST', '/logout', staff)
check('after signing out nothing is given', call('GET', '/push/inbox', staff)[0] == 401)

# many phones at once, and the site still answers
key = lambda k: f'App\\Services\\PushLine::ticket(App\\Core\\Platform::rootKey(), "n1", "load{k}", ["router_down"], 0)'
tickets = php('for ($i = 0; $i < 100; $i++) echo App\\Services\\PushLine::ticket(App\\Core\\Platform::rootKey(), "n1", "load$i", ["cable"], 0), "\\n";').split()
crowd = [Phone(t) for t in tickets]
check('a hundred phones hold the line together', sum(c.status == 200 for c in crowd) == 100, sum(c.status == 200 for c in crowd))
t0 = time.time()
s, _ = call('GET', '/dashboard', owner)
check('the site is as quick as before', s == 200 and time.time() - t0 < 2, time.time() - t0)
t0 = time.time()
alert('cable', 'danger', 'كابل للتجربة', router=router)
time.sleep(2.2)
late = [c.heard()[0] - t0 for c in crowd if c.heard()]
check('all hundred are woken within two seconds and a half', len(late) == 100 and max(late) < 2.5, (len(late), max(late or [0])))
for c in crowd:
    c.bye()
ps.bye(); q.bye()

# leave the demo data as it was
for sale in sales:
    php(f'App\\Services\\SalesService::cancel({sale});')
ids = ','.join(sales)
sql(f"DELETE FROM sales WHERE id IN ({ids}); DELETE FROM employees WHERE id = {emp}; DELETE FROM alerts WHERE title LIKE '%تجربة%' OR title LIKE 'بطارية %' OR title IN ('لا تصل', 'انقطاع لا يخصه', 'بطارية تخصه', 'جهازه', 'جهاز غيره', 'كابل للتجربة')")
print(f'{n - bad}/{n}')
sys.exit(1 if bad else 0)
