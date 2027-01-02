"""Checks «تصاميم التطبيقات» (server 2.14.0): who may choose, what is saved, and what the apps receive before and after sign-in.

    dev/local-server.sh start && python3 -I dev/verify-app-designs.py [http://127.0.0.1:8090]

The demo accounts it makes are deleted and the chosen designs are put back at the end."""
import http.cookiejar, json, os, re, subprocess, sys, urllib.error, urllib.parse, urllib.request

BASE = sys.argv[1] if len(sys.argv) > 1 else 'http://127.0.0.1:8090'
DIR = os.environ.get('MADIX_DIR', '/srv/madix')
DB = os.environ.get('MADIX_DB', 'mnx')
KEYS = ('app.design_windows', 'app.design_android')
passed, failed = 0, []


def check(name, ok, detail=''):
    global passed
    if ok:
        passed += 1
    else:
        failed.append(name)
        print('FAIL', name, str(detail)[:400])


def sql(q):
    return subprocess.run(['mariadb', '-uroot', '--default-character-set=utf8mb4', '-N', '-B', '-e', q], capture_output=True, text=True, check=True).stdout.strip()


def php(code):
    r = subprocess.run(['php', '-r', f'require "{DIR}/app/bootstrap.php"; App\\Core\\Platform::boot(); {code}'], capture_output=True, text=True)
    assert r.returncode == 0, r.stdout + r.stderr
    return r.stdout


def info(path=''):
    with urllib.request.urlopen(f'{BASE}{path}/api/app/v1/info', timeout=30) as r:
        return json.load(r)


class Admin:
    def __init__(self, name):
        self.o = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.token = ''
        self.get('/admin/login')
        self.post('/admin/login', username=name, password='Verify12345')

    def get(self, path, data=None):
        try:
            with self.o.open(urllib.request.Request(BASE + path, data, {'User-Agent': 'verify', 'Accept': 'text/html'}), timeout=30) as r:
                code, body = r.status, r.read().decode(errors='replace')
        except urllib.error.HTTPError as e:
            code, body = e.code, e.read().decode()
        m = re.search(r'name="csrf-token" content="([^"]+)"|name="_token" value="([^"]+)"', body)
        if m:
            self.token = m[1] or m[2]
        return code, body

    def post(self, path, **fields):
        return self.get(path, urllib.parse.urlencode({'_token': self.token, **fields}).encode())


def chosen(body):
    return dict(re.findall(r'name="(windows|android)" value="(\w+)" checked', body))


names = json.loads(php('echo json_encode(App\\Platform\\AppDesigns::ALL);'))
before = sql(f"SELECT `key`, value FROM {DB}_platform.platform_settings WHERE `key` IN {KEYS}")
secret = php("echo password_hash('Verify12345', PASSWORD_DEFAULT);")
sql(f"DELETE FROM {DB}_platform.platform_admins WHERE username IN ('verifyowner', 'verifystaff')")
sql(f"INSERT INTO {DB}_platform.platform_admins (name, username, password_hash, is_owner, is_active, created_at, permissions) VALUES "
    f"('مدير النظام', 'verifyowner', '{secret}', 1, 1, NOW(), NULL), ('موظف الدعم', 'verifystaff', '{secret}', 0, 1, NOW(), '[\"support.manage\"]')")
try:
    sql(f"DELETE FROM {DB}_platform.platform_settings WHERE `key` IN {KEYS}")
    first = {'windows': 'ice', 'android': 'ice'}
    check('the first design when nothing was chosen', info()['designs'] == first, info()['designs'])
    check('the same answer inside a network', info('/galaxy-net')['designs'] == first)

    a = Admin('verifyowner')
    code, page = a.get('/admin/app-designs')
    check('the page opens', code == 200 and 'data-app-designs' in page, code)
    check('both apps show every design', all(page.count(f'value="{k}"') == 2 and n in page for k, n in names.items()))
    check('the current ones are marked', chosen(page) == first, chosen(page))
    missing = sorted(s for s in set(re.findall(r'src="([^"]*img/apps/[^"]+)"', page)) if a.get(urllib.parse.urlsplit(s).path)[0] != 200)
    check('every design has its picture', not missing and page.count('img/apps/') == 2 * len(names), missing)
    check('the page is in the menu', re.search(r'href="[^"]*/admin/app-designs"', a.get('/admin')[1]))

    code, page = a.post('/admin/app-designs', windows='ruby', android='azure')
    picked = {'windows': 'ruby', 'android': 'azure'}
    check('each app has its own', code == 200 and chosen(page) == picked, (code, chosen(page)))
    check('the apps receive them before sign-in', info()['designs'] == picked, info()['designs'])
    check('and inside a network', info('/galaxy-net')['designs'] == picked)
    log = sql(f"SELECT COUNT(*) FROM {DB}_platform.platform_activity WHERE action = 'platform.app_design' AND created_at > NOW() - INTERVAL 1 MINUTE")
    check('the change is in the log', int(log) >= 2, log)
    a.post('/admin/app-designs', windows='nothing', android='')
    check('an unknown design changes nothing', info()['designs'] == picked, info()['designs'])
    a.post('/admin/app-designs', windows='mint')
    check('one app alone', info()['designs'] == {'windows': 'mint', 'android': 'azure'}, info()['designs'])
    sql(f"UPDATE {DB}_platform.platform_settings SET value = 'gone' WHERE `key` = '{KEYS[0]}'")
    check('a stored design that no longer exists is the first one', info()['designs']['windows'] == 'ice')

    s = Admin('verifystaff')
    check('staff without the permission do not see it', s.get('/admin/app-designs')[0] == 403, s.get('/admin/app-designs')[0])
    s.post('/admin/app-designs', windows='teal', android='teal')
    check('nor change it', info()['designs'] == {'windows': 'ice', 'android': 'azure'}, info()['designs'])
    out = urllib.request.build_opener().open(f'{BASE}/admin/app-designs', timeout=30)
    check('signed out goes to the sign-in page', '/admin/login' in out.url, out.url)
finally:
    sql(f"DELETE FROM {DB}_platform.platform_admins WHERE username IN ('verifyowner', 'verifystaff')")
    sql(f"DELETE FROM {DB}_platform.platform_settings WHERE `key` IN {KEYS}")
    for line in before.splitlines():
        k, v = line.split('\t')
        php(f"App\\Core\\Platform::setSettings(['{k}' => '{v}']);")

print(f'{passed} passed, {len(failed)} failed')
sys.exit(1 if failed else 0)
