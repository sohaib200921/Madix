"""Checks the app's download page (server 2.11.0): who may download, the code, the file, the app address, and the admin list.

    dev/local-server.sh start && python3 -I dev/verify-app-page.py [http://127.0.0.1:8090]

Text messages and mails go to dev/msg_mock.py. The demo account and the settings are put back as they were at the end."""
import hashlib, html, http.cookiejar, json, os, re, subprocess, sys, urllib.error, urllib.parse, urllib.request

BASE = sys.argv[1] if len(sys.argv) > 1 else 'http://127.0.0.1:8090'
DIR = os.environ.get('MADIX_DIR', '/srv/madix')
DB = os.environ.get('MADIX_DB', 'mnx')
APK = b'PK\x03\x04' + bytes(range(256)) * 900
ANDROID = 'Mozilla/5.0 (Linux; Android 14; SM-S911B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36'
IPHONE = 'Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1'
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


def last(to):
    with urllib.request.urlopen('http://127.0.0.1:8096/last?' + urllib.parse.urlencode({'to': to}), timeout=20) as r:
        return json.load(r)


def fresh():
    sql(f'DELETE FROM {DB}_platform.throttle; DELETE FROM {DB}_galaxy_net.throttle')
    urllib.request.urlopen('http://127.0.0.1:8096/clear', timeout=20).read()


class Stay(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *a, **k):
        return None


class Browser:
    def __init__(self, agent=ANDROID, host=None):
        self.agent, self.host, self.csrf = agent, host, ''
        jar = urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar())
        self.o, self.still = urllib.request.build_opener(jar), urllib.request.build_opener(jar, Stay)

    def raw(self, path, data=None, js=False, follow=True, **head):
        head = {'User-Agent': self.agent, **({'Host': self.host} if self.host else {}), **({'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest'} if js else {'Accept': 'text/html'}), **head}
        body = urllib.parse.urlencode({'_token': self.csrf, **data}).encode() if data is not None else None
        try:
            r = (self.o if follow else self.still).open(urllib.request.Request(path if path.startswith('http') else BASE + path, body, head), timeout=60)
        except urllib.error.HTTPError as e:
            r = e
        return r.status, r.headers, r.read(), r.geturl()

    def page(self, path='/app', data=None):
        s, h, b, u = self.raw(path, data)
        text = b.decode()
        m = re.search(r'name="csrf-token" content="([^"]+)"', text)
        self.csrf = html.unescape(m[1]) if m else self.csrf
        m = re.search(r'data-ga-step="(\w+)"', text)
        return m[1] if m else '', html.unescape(text)

    def js(self, path, data):
        s, h, b, u = self.raw(path, data, js=True)
        return s, json.loads(b)


def ask(b, username='owner1', contact='0599111222', name='مدير النظام'):
    return b.js('/app', {'name': name, 'username': username, 'contact': contact})


def rows(where='1 = 1', cols='name, username, account_name, channel, contact, device, os, version, downloads'):
    return [r.split('\t') for r in sql(f'SELECT {cols} FROM {DB}_platform.app_downloads WHERE id > {seen} AND {where} ORDER BY id').split('\n') if r]


def setting(k, v):
    php("App\\Core\\Platform::setSettings(" + "json_decode('" + json.dumps({k: v}) + "', true));")


KEYS = "'sms.api_key','sms.sender','mail.host','mail.port','mail.secure','mail.from','mail.code','sms.app_download','app.download','app.host'"
kept = sql(f"SELECT `key`, `value` FROM {DB}_platform.platform_settings WHERE `key` IN ({KEYS})")
owner = sql(f"SELECT IFNULL(phone, '~'), IFNULL(email, '~') FROM {DB}_galaxy_net.employees WHERE id = 1").split('\t')
seen = int(sql(f'SELECT IFNULL(MAX(id), 0) FROM {DB}_platform.app_downloads') or 0)
folder = f'{DIR}/storage/app'
os.makedirs(folder, exist_ok=True)
aside = [f for f in os.listdir(folder) if f.endswith('.apk')]
for f in aside:
    os.rename(f'{folder}/{f}', f'{folder}/{f}.aside')
admin = 'verifyadmin'

try:
    fresh()
    sql(f"DELETE FROM {DB}_platform.platform_settings WHERE `key` IN ({KEYS})")
    php('App\\Core\\Platform::setSettings(["sms.sender"=>"MADIX","mail.host"=>"127.0.0.1","mail.port"=>"2526","mail.secure"=>"none","mail.from"=>"no-reply@example.com","mail.code"=>"1","sms.api_key"=>App\\Core\\Platform::seal("mock-key")]);')
    sql(f"UPDATE {DB}_galaxy_net.employees SET phone = '0599111222', email = 'Owner.One@Example.com' WHERE id = 1")

    # ------------------------------------------------------------ the file decides what the page offers
    b = Browser()
    step, page = b.page()
    check('no file: closed', step == 'closed' and 'التنزيل غير متاح حالياً' in page, step)
    check('no file: the landing page keeps its badge', '<a class="lp-store"' not in b.raw('/')[2].decode())
    for v, body in (('9.8.0', b'old'), ('9.10.0', APK)):
        with open(f'{folder}/Madix-Nexus-{v}.apk', 'wb') as f:
            f.write(body)
        os.chmod(f'{folder}/Madix-Nexus-{v}.apk', 0o644)
    step, page = b.page()
    check('newest file wins', step == 'ask' and '9.10.0' in page and '9.8.0' not in page, step)
    check('the landing page links to it', '<a class="lp-store"' in b.raw('/')[2].decode())
    check('must be registered is said', 'يجب أن يكون اسم المستخدم ورقم الهاتف أو البريد مسجّلين في المنصة.' in page)
    check('share picture', 'assets/img/app/og.jpg' in page and b.raw('/assets/img/app/og.jpg')[0] == 200)

    # ------------------------------------------------------------ who may not
    for name, (n, u, c, field) in {'no name': ('', 'owner1', '0599111222', 'name'), 'no username': ('م ن', '', '0599111222', 'username'), 'no contact': ('م ن', 'owner1', '', 'contact'),
                                   'bad phone': ('م ن', 'owner1', '12', 'contact'), 'bad mail': ('م ن', 'owner1', 'a@b', 'contact')}.items():
        s, d = ask(b, u, c, n)
        check('refused: ' + name, s == 422 and d['field'] == field and d['message'], d)
    for name, (u, c) in {'other phone': ('owner1', '0599000111'), 'other user': ('nobody', '0599111222'), 'other mail': ('owner1', 'x@example.com')}.items():
        s, d = ask(b, u, c)
        step, page = b.page()
        check('not registered: ' + name, step == 'missing' and 'غير مسجّل في المنصة' in page and '/signup"' in page and c in page, (s, d, step))
    check('nobody was texted', last('972599111222') in (None, {}) and last('972599000111') in (None, {}))
    check('nothing was recorded', rows() == [])
    s, d = b.js('/app/verify', {'phone_code': '123456'})
    check('no code step yet', s in (200, 302, 419, 422) and '/app/file' not in json.dumps(d), d)

    # ------------------------------------------------------------ by phone
    fresh()
    s, d = ask(b, contact=' ٠٥٩٩١١١٢٢٢ ')
    step, page = b.page()
    check('phone: code step', s == 200 and step == 'code' and '0599•••222' in page and '0599111222' not in page, (s, d, step))
    m = last('972599111222')
    check('phone: message', 'تنزيل التطبيق' in m['text'] and re.fullmatch(r'\d{6}', m['code']), m)
    s, d = b.js('/app/verify', {'phone_code': '%06d' % ((int(m['code']) + 1) % 1000000)})
    check('phone: wrong code', s == 422 and rows() == [], d)
    s, d = b.js('/app/verify', {'phone_code': m['code']})
    check('phone: right code', s == 200 and '/app/file?t=' in d['redirect'], d)
    r = rows()
    check('phone: recorded', r == [['مدير النظام', 'owner1', sql(f'SELECT name FROM {DB}_galaxy_net.employees WHERE id = 1'), 'phone', '972599111222', 'mobile', 'Android', '9.10.0', '0']], r)
    link = d['redirect']
    s, h, body, url = b.raw(link)
    check('the file', s == 200 and body == APK and url.endswith('/Madix-Nexus-9.10.0.apk'), (s, len(body), url))
    if h.get('Server', '').startswith('Apache'):
        check('Apache: saved as a file', h['Content-Type'] == 'application/vnd.android.package-archive' and h['Content-Disposition'] == 'attachment', dict(h))
        s, h, part, _ = b.raw(url, Range='bytes=1000-1999')
        check('Apache: a stopped download goes on', s == 206 and part == APK[1000:2000], s)
        check('Apache: the folder is not listed', b.raw(url.rsplit('/', 2)[0] + '/')[0] in (403, 404))
        check('Apache: the original is not reachable', b.raw('/storage/app/Madix-Nexus-9.10.0.apk')[0] == 404)
    check('counted', rows(cols='downloads') == [['1']] and rows('downloaded_at IS NOT NULL', 'id') != [])
    step, page = b.page()
    check('ready: again without a code', step == 'ready' and '/app/file?t=' in page, step)
    b.raw(link)
    check('counted again', rows(cols='downloads') == [['2']])
    for bad in ('', 'x', link.split('t=')[1][:-6] + 'AAAAAA'):
        s, h, body, url = b.raw('/app/file?t=' + bad)
        check('forged link', body != APK and urllib.parse.urlparse(url).path.endswith('/app'), url)
    n = Browser(); n.page()
    s, d = n.js('/app/verify', {'phone_code': m['code']})
    check("another visitor can't use it", '/app/file' not in json.dumps(d) and len(rows()) == 1, d)

    # ------------------------------------------------------------ by mail, then another account
    fresh()
    b = Browser('Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36')
    b.page()
    s, d = ask(b, contact='owner.one@example.com')
    m = last('owner.one@example.com')
    check('mail: code', s == 200 and m and m['code'], (s, d))
    s, d = b.js('/app/resend', {})
    m2 = last('owner.one@example.com')
    check('mail: sent again', s == 200 and m2['code'] != m['code'], d)
    s, d = b.js('/app/verify', {'phone_code': m['code']})
    check('mail: the first code stopped', s == 422, d)
    s, d = b.js('/app/verify', {'phone_code': m2['code']})
    check('mail: done', s == 200 and rows("channel = 'email'", 'contact, device') == [['owner.one@example.com', 'desktop']], (d, rows()))
    check('another account', b.page('/app?edit=1')[0] == 'ask')

    # ------------------------------------------------------------ limits
    fresh()
    b = Browser(); b.page()
    codes = [ask(b)[1] for _ in range(4)]
    check('three messages an hour to one number', 'كثيرة' in json.dumps(codes[3], ensure_ascii=False), codes[3])
    fresh()
    out = [ask(b, 'nobody%d' % i, '0599000111')[1] for i in range(41)]
    check('guessing stops', 'محاولات كثيرة' in json.dumps(out[40], ensure_ascii=False) and 'محاولات كثيرة' not in json.dumps(out[39], ensure_ascii=False), out[-2:])

    # ------------------------------------------------------------ other visitors and settings
    fresh()
    check('iPhone', 'التطبيق لأجهزة أندرويد' in Browser(IPHONE).page()[1])
    setting('sms.app_download', '0')
    page = Browser().page()[1]
    check('mail only', 'data-ga-kinds' not in page and 'اسم المستخدم والبريد مسجّلين' in page)
    setting('mail.host', '')
    check('no way to send a code: closed', Browser().page()[0] == 'closed')
    setting('mail.host', '127.0.0.1'); setting('sms.app_download', '1'); setting('app.download', '0')
    check('switched off', Browser().page()[0] == 'closed' and Browser().raw(link)[2] != APK)
    setting('app.download', '1')

    # ------------------------------------------------------------ its own address
    main = urllib.parse.urlparse(php('echo App\\Core\\Platform::rootUrl();'))
    own = 'app.' + main.netloc
    if BASE.startswith('http://127.0.0.1'):
        a = Browser(host=own)
        step, page = a.page('/')
        check('own address: the page', step == 'ask' and main.geturl() + '/signup"' in page, step)
        for path in ('/signup', '/galaxy-net/login?x=1', '/admin', '/uploads/none'):
            s, h, _, _ = a.raw(path, follow=False)
            check('own address: elsewhere ' + path, s == 302 and h['Location'] == main.geturl() + path, h.get('Location'))
        s, d = a.js('/app', {'name': 'مدير النظام', 'username': 'owner1', 'contact': '0599111222'})
        check('own address: the form', s == 200 and a.page('/')[0] == 'code', d)
        check('other names are the platform', Browser(host='apps.' + main.netloc).page('/')[0] == '')

    # ------------------------------------------------------------ the admin list
    sql(f"INSERT INTO {DB}_platform.platform_admins (name, username, password_hash, is_owner, created_at) VALUES ('مدير النظام', '{admin}', '" + php('echo password_hash("Verify12345", PASSWORD_DEFAULT);') + "', 1, NOW())")
    a = Browser()
    check('admin only', '/admin/login' in a.raw('/admin/app-downloads')[3])
    a.page('/admin/login'); a.page('/admin/login', {'username': admin, 'password': 'Verify12345'})
    page = a.page('/admin/app-downloads')[1]
    check('admin: the people', '0599111222' in page and 'owner.one@example.com' in page and 'نزّل 2 مرات' in page and '/galaxy-net' in page and '9.10.0' in page)
    check('admin: search by phone', '0599111222' in a.page('/admin/app-downloads?q=0599111222')[1].split('<tbody>')[1])
    check('admin: nothing found', 'لا نتائج' in a.page('/admin/app-downloads?q=zzz')[1])
    check('admin: switch off', 'صفحة التنزيل موقوفة' in a.page('/admin/app-downloads', {})[1] and Browser().page()[0] == 'closed')
    check('admin: switch on', 'صفحة التنزيل مفتوحة' in a.page('/admin/app-downloads', {'enabled': '1'})[1] and Browser().page()[0] == 'ask')

    # ------------------------------------------------------------ the copies go away
    copies = lambda: len(os.listdir(f'{DIR}/public/uploads/app')) if os.path.isdir(f'{DIR}/public/uploads/app') else 0
    n = copies()
    for d in os.listdir(f'{DIR}/public/uploads/app'):
        os.utime(f'{DIR}/public/uploads/app/{d}', (0, 0))
    subprocess.run(['php', '-r', f'require "{DIR}/app/bootstrap.php"; App\\Platform\\AppDownload::sweep();'], check=True)
    check('old copies are deleted', n > 0 and copies() == 0, (n, copies()))
finally:
    for f in ('Madix-Nexus-9.8.0.apk', 'Madix-Nexus-9.10.0.apk'):
        if os.path.exists(f'{folder}/{f}'):
            os.remove(f'{folder}/{f}')
    for f in aside:
        os.rename(f'{folder}/{f}.aside', f'{folder}/{f}')
    sql(f"DELETE FROM {DB}_platform.platform_admins WHERE username = '{admin}'; DELETE FROM {DB}_platform.app_downloads WHERE id > {seen}")
    q = lambda v: 'NULL' if v == '~' else "'" + v + "'"
    sql(f'UPDATE {DB}_galaxy_net.employees SET phone = {q(owner[0])}, email = {q(owner[1])} WHERE id = 1')
    sql(f"DELETE FROM {DB}_platform.platform_settings WHERE `key` IN ({KEYS})")
    for row in filter(None, kept.split('\n')):
        k, v = (row.split('\t') + [''])[:2]
        sql(f"INSERT INTO {DB}_platform.platform_settings (`key`, `value`, updated_at) VALUES ('{k}', '{v}', NOW())")
    sql(f'DELETE FROM {DB}_platform.throttle; DELETE FROM {DB}_galaxy_net.throttle')

print(f'{passed} checks passed' + (f', {len(failed)} FAILED: ' + '; '.join(failed) if failed else ''))
sys.exit(1 if failed else 0)
