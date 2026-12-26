"""Checks the verification codes of the server (password recovery, phone and email change) against the local copy and its mocks.

    dev/local-server.sh start && python3 -I dev/verify-codes.py [http://127.0.0.1:8090]

Text messages and mails go to dev/msg_mock.py. The demo accounts are put back as they were at the end."""
import html, http.cookiejar, json, os, re, subprocess, sys, urllib.error, urllib.parse, urllib.request

BASE = sys.argv[1] if len(sys.argv) > 1 else 'http://127.0.0.1:8090'
DIR = os.environ.get('MADIX_DIR', '/srv/madix')
DB = os.environ.get('MADIX_DB', 'mnx')
NET = '/galaxy-net'
API = BASE + NET + '/api/app/v1'
ROOT = BASE + '/api/app/v1'
passed, failed = 0, []


def check(name, ok, detail=''):
    global passed
    if ok:
        passed += 1
    else:
        failed.append(name)
        print('FAIL', name, detail)


def sql(q):
    return subprocess.run(['mariadb', '-uroot', '--default-character-set=utf8mb4', '-N', '-B', '-e', q], capture_output=True, text=True, check=True).stdout.strip()


def php(code):
    r = subprocess.run(['php', '-r', f'require "{DIR}/app/bootstrap.php"; App\\Core\\Platform::boot(); {code}'], capture_output=True, text=True)
    assert r.returncode == 0, r.stdout + r.stderr
    return r.stdout


def post(url, body, token=None):
    head = {'Content-Type': 'application/json', 'Accept': 'application/json'}
    if token:
        head['Authorization'] = 'Bearer ' + token
    try:
        with urllib.request.urlopen(urllib.request.Request(url, json.dumps(body).encode(), head), timeout=60) as r:
            return r.status, json.load(r)
    except urllib.error.HTTPError as e:
        return e.code, json.load(e)


def get(url, token=None):
    with urllib.request.urlopen(urllib.request.Request(url, headers={'Accept': 'application/json', **({'Authorization': 'Bearer ' + token} if token else {})}), timeout=60) as r:
        return json.load(r)


def last(to):
    return get('http://127.0.0.1:8096/last?' + urllib.parse.urlencode({'to': to}))


def code(to):
    m = last(to)
    return m['code'] if m else None


def fresh():
    """no old limits and no old messages"""
    sql(f'DELETE FROM {DB}_platform.throttle; DELETE FROM {DB}_galaxy_net.throttle')
    get('http://127.0.0.1:8096/clear')


def person(i, phone, email):
    q = lambda v: 'NULL' if v is None else "'" + v + "'"
    sql(f'UPDATE {DB}_galaxy_net.employees SET phone = {q(phone)}, email = {q(email)} WHERE id = {i}')


def field(i, name):
    return sql(f"SELECT IFNULL({name}, '') FROM {DB}_galaxy_net.employees WHERE id = {i}")


def login(user, password, base=API):
    s, d = post(base + '/login', {'username': user, 'password': password, 'device': 'verify'})
    return d.get('token') if s == 200 else None


class Browser:
    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.o = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar))
        self.csrf = ''

    def open(self, path, data=None, js=False):
        head = {'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest'} if js else {'Accept': 'text/html'}
        body = urllib.parse.urlencode({'_token': self.csrf, **data}).encode() if data is not None else None
        try:
            r = self.o.open(urllib.request.Request(BASE + path, body, head), timeout=60)
        except urllib.error.HTTPError as e:
            r = e
        text = r.read().decode()
        if js:
            return r.status, json.loads(text)
        m = re.search(r'name="csrf-token" content="([^"]+)"', text)
        self.csrf = html.unescape(m[1]) if m else self.csrf
        return urllib.parse.urlparse(r.geturl()).path, html.unescape(text)


staff = subprocess.run(['mariadb-dump', '-uroot', f'{DB}_galaxy_net', 'employees', 'employee_permissions', 'employee_routers', 'employee_devices'], capture_output=True, check=True).stdout
tenant = sql(f"SELECT IFNULL(phone, '~'), IFNULL(email, '~') FROM {DB}_platform.tenants WHERE slug = 'galaxy-net'").split('\t')
settings = "'sms.api_key','sms.sender','mail.host','mail.port','mail.secure','mail.from','sms.contact_change','sms.password_reset','mail.code','signup.verify_phone'"
kept = sql(f"SELECT `key`, `value` FROM {DB}_platform.platform_settings WHERE `key` IN ({settings})")


def gateway(sms=True, mail=True, **extra):
    v = {'sms.sender': 'MADIX' if sms else '', 'mail.host': '127.0.0.1' if mail else '', 'mail.port': '2526', 'mail.secure': 'none', 'mail.from': 'no-reply@example.com',
         'sms.contact_change': '1', 'sms.password_reset': '1', 'mail.code': '1', 'signup.verify_phone': '1', **extra}
    php('App\\Core\\Platform::setSettings(json_decode(\'' + json.dumps(v) + '\', true) + ["sms.api_key" => App\\Core\\Platform::seal("mock-key")]);')


try:
    fresh()
    gateway()
    person(1, '0599111222', 'Owner.One@Example.com')
    sql(f"UPDATE {DB}_platform.tenants SET phone = '0599111222', email = 'owner.one@example.com' WHERE slug = 'galaxy-net'")

    # ------------------------------------------------------------ the app: recovery by phone
    i = get(ROOT + '/info')
    check('info', i['forgot'] is True and i['recovery'] == ['phone', 'email'], i)
    check('info in a network', get(API + '/info')['recovery'] == ['phone', 'email'])
    for name, body in {'empty': {}, 'no contact': {'username': 'owner1'}, 'bad phone': {'username': 'owner1', 'contact': '12'}, 'bad mail': {'username': 'owner1', 'contact': 'a@b'},
                       'other phone': {'username': 'owner1', 'contact': '0599000111'}, 'other user': {'username': 'nobody', 'contact': '0599111222'}}.items():
        s, d = post(ROOT + '/forgot', body)
        check('refused: ' + name, s == 422 and not d['ok'] and d['message'] and 'flow' not in d, d)
    check('nothing was sent', get('http://127.0.0.1:8096/all') == [])
    fresh()
    s, d = post(ROOT + '/forgot', {'username': 'owner1', 'contact': ' ٠٥٩٩١١١٢٢٢ '})
    check('code by phone', s == 200 and d['channel'] == 'phone' and d['to'] == '0599•••222', d)
    c = code('972599111222')
    check('code arrived', bool(c) and 'استعادة' in last('972599111222')['text'], last('972599111222'))
    flow = d['flow']
    s, d = post(ROOT + '/forgot/verify', {'flow': flow, 'code': '%06d' % ((int(c) + 1) % 1000000)})
    check('wrong code', s == 422 and d['errors']['code'], d)
    for bad in ('', 'x', json.dumps({'k': 'app-reset-pass', 'x': 9999999999, 'u': 'owner1', 'c': '972599111222', 'h': ''}), 's1:' + 'A' * 80, flow[:-6] + 'AAAAAA'):
        s, d = post(ROOT + '/forgot/verify', {'flow': bad, 'code': c})
        check('forged step', s == 422 and d.get('restart') is True, d)
        s, d = post(ROOT + '/forgot/password', {'flow': bad, 'password': 'Hacked12345', 'password_confirmation': 'Hacked12345'})
        check('forged password step', s == 422 and d.get('restart') is True, d)
    s, d = post(ROOT + '/forgot/password', {'flow': flow, 'password': 'Hacked12345', 'password_confirmation': 'Hacked12345'})
    check('password before the code', s == 422 and d.get('restart') is True, d)
    s, d = post(ROOT + '/forgot/verify', {'flow': flow, 'code': c})
    check('right code', s == 200 and d['step'] == 'password' and d['username'] == 'owner1', d)
    ok = d['flow']
    s, d = post(ROOT + '/forgot/verify', {'flow': flow, 'code': c})
    check('a code works once', s == 422, d)
    s, d = post(ROOT + '/forgot/password', {'flow': ok, 'password': 'short', 'password_confirmation': 'short'})
    check('short password', s == 422 and d['errors']['password'], d)
    s, d = post(ROOT + '/forgot/password', {'flow': ok, 'password': 'NewPass12345', 'password_confirmation': 'NewPass1234'})
    check('password typed twice', s == 422 and d['errors']['password'], d)
    s, d = post(ROOT + '/forgot/password', {'flow': ok, 'password': 'NewPass12345', 'password_confirmation': 'NewPass12345'})
    check('new password', s == 200 and d['step'] == 'done', d)
    s, d = post(ROOT + '/forgot/password', {'flow': ok, 'password': 'Again1234567', 'password_confirmation': 'Again1234567'})
    check('a permission works once', s == 422 and d.get('restart') is True, d)
    check('sign in', login('owner1', 'NewPass12345', ROOT) and not login('owner1', 'Owner12345', ROOT))

    # ------------------------------------------------------------ recovery by email
    fresh()
    s, d = post(ROOT + '/forgot', {'username': 'owner1', 'contact': 'OWNER.one@example.COM '})
    m = last('owner.one@example.com')
    check('code by mail', s == 200 and d['channel'] == 'email' and d['to'] == 'ow••••e@example.com' and m and m['code'] and m['code'] in m['html'], (d, m))
    check('the subject hides the code', m['code'] not in m['subject'] and '{' not in m['text'] + m['subject'], m)
    check('no text message', not last('972599111222'))
    s, d2 = post(ROOT + '/forgot/resend', {'flow': d['flow']})
    first, second = m['code'], code('owner.one@example.com')
    s, x = post(ROOT + '/forgot/verify', {'flow': d2['flow'], 'code': first})
    check('the last code counts', s == 422 or first == second, x)
    s, x = post(ROOT + '/forgot/verify', {'flow': d2['flow'], 'code': second})
    check('resent code', s == 200, x)
    s, x = post(ROOT + '/forgot/password', {'flow': x['flow'], 'password': 'Owner12345', 'password_confirmation': 'Owner12345'})
    check('password by mail', s == 200, x)
    fresh()
    s, d = post(ROOT + '/forgot', {'username': 'owner1', 'contact': '0599111222'})
    c = code('972599111222')
    for n in range(5):
        post(ROOT + '/forgot/verify', {'flow': d['flow'], 'code': '%06d' % ((int(c) + 1 + n) % 1000000)})
    s, x = post(ROOT + '/forgot/verify', {'flow': d['flow'], 'code': c})
    check('five tries', s == 422, x)
    for n in range(2):
        s, x = post(ROOT + '/forgot/resend', {'flow': d['flow']})
        check('resend', s == 200, x)
    s, x = post(ROOT + '/forgot/resend', {'flow': d['flow']})
    check('three codes an hour', s == 422 and 'كثيرة' in x['message'], x)

    # ------------------------------------------------------------ the app: phone and email change
    fresh()
    t = login('owner1', 'Owner12345')
    a = get(API + '/account', t)['account']
    check('account', a['verify_contact'] is True and a['phone'] == '0599111222', a)
    s, d = post(API + '/account', {'name': 'مدير النظام', 'phone': '0599 111 222', 'email': 'owner.one@example.com'}, t)
    check('save without a change', s == 200 and field(1, 'phone') == '0599111222' and field(1, 'email') == 'Owner.One@Example.com', d)
    s, d = post(API + '/account', {'name': 'مدير النظام', 'phone': '0599333444', 'email': 'owner.one@example.com'}, t)
    check('no change without a code', s == 422 and d['errors']['phone'] and field(1, 'phone') == '0599111222', d)
    s, d = post(API + '/account', {'name': 'مدير النظام', 'phone': '0599111222', 'email': ''}, t)
    check('no removal without a code', s == 422 and d['errors']['email'], d)
    e = get(API + '/employees/1', t)['employee']
    check('own record is locked', e['contact_locked'] is True and get(API + '/employees/2', t)['employee']['contact_locked'] is False, e)
    s, d = post(API + '/employees/1', {'name': 'مدير النظام', 'username': 'owner1', 'phone': '0599333444', 'email': '', 'status': 'active', 'router_scope': 'all'}, t)
    check('own record in staff', s == 422 and field(1, 'phone') == '0599111222', d)
    s, d = post(API + '/employees/1', {'name': 'مدير النظام', 'username': 'owner1', 'phone': '0599111222', 'email': 'owner.one@example.com', 'status': 'active', 'router_scope': 'all'}, t)
    check('own record saves', s == 200, d)
    old = field(2, 'phone')
    s, d = post(API + '/employees/2', {'name': 'موظف المبيعات', 'username': 'cashier', 'phone': '0598000999', 'email': 'cash@example.com', 'status': 'active', 'router_scope': 'all', 'role_preset': 'seller'}, t)
    check('a manager edits the others', s == 200 and field(2, 'phone') == '0598000999', d)
    for name, body in {'field': {'field': 'name', 'value': 'x'}, 'empty': {'field': 'phone', 'value': ''}, 'invalid': {'field': 'phone', 'value': '123'}, 'same': {'field': 'phone', 'value': '+972599111222'},
                       'mail in phone': {'field': 'phone', 'value': 'a@example.com'}, 'phone in mail': {'field': 'email', 'value': '0599111222'}}.items():
        s, d = post(API + '/account/contact', body, t)
        check('change refused: ' + name, s == 422 and d['message'], d)
    check('no code for a refused change', get('http://127.0.0.1:8096/all') == [])
    s, d = post(API + '/account/contact', {'field': 'phone', 'value': '0599-333-444'}, t)
    check('code to the old number', s == 200 and d['step'] == 'old' and d['to'] == '0599•••222' and d['other'] == {'channel': 'email', 'to': 'ow••••e@example.com'}, d)
    check('nothing to the new number yet', code('972599111222') and not last('972599333444'))
    s, x = post(API + '/account/contact/verify', {'flow': d['flow'], 'code': '000000' if code('972599111222') != '000000' else '111111'}, t)
    check('wrong old code', s == 422 and field(1, 'phone') == '0599111222', x)
    cashier = None
    php('$t = App\\Core\\Platform::tenantBySlug("galaxy-net"); App\\Core\\Tenant::pdo($t)->prepare("UPDATE employees SET password_hash = ? WHERE id = 2")->execute([password_hash("Cashier12345", PASSWORD_DEFAULT)]);')
    cashier = login('cashier', 'Cashier12345')
    s, x = post(API + '/account/contact/verify', {'flow': d['flow'], 'code': code('972599111222')}, cashier)
    check('a step belongs to one person', s == 422 and x.get('restart') is True, x)
    s, x = post(API + '/account/contact/verify', {'flow': d['flow'], 'code': code('972599111222')}, t)
    check('old number confirmed', s == 200 and x['step'] == 'new' and x['to'] == '0599•••444' and field(1, 'phone') == '0599111222', x)
    s, y = post(API + '/account/contact/verify', {'flow': x['flow'], 'code': code('972599111222')}, t)
    check('the old code is not the new one', s == 422 or code('972599111222') == code('972599333444'), y)
    s, y = post(API + '/account/contact/verify', {'flow': x['flow'], 'code': code('972599333444')}, t)
    check('phone changed', s == 200 and y['step'] == 'done' and y['value'] == '0599333444' and field(1, 'phone') == '0599333444', y)
    check('the network follows its owner', sql(f"SELECT phone FROM {DB}_platform.tenants WHERE slug = 'galaxy-net'") == '0599333444')
    s, y = post(API + '/account/contact/verify', {'flow': x['flow'], 'code': code('972599333444')}, t)
    check('a finished change is over', s == 422 and y.get('restart') is True, y)
    fresh()
    s, d = post(API + '/account/contact', {'field': 'phone', 'value': '0599555666'}, t)
    s, d = post(API + '/account/contact/resend', {'flow': d['flow'], 'via': 'email'}, t)
    check('the old number is lost: code by mail', s == 200 and d['channel'] == 'email' and d['other']['channel'] == 'phone', d)
    s, d = post(API + '/account/contact/verify', {'flow': d['flow'], 'code': code('owner.one@example.com')}, t)
    s, d = post(API + '/account/contact/resend', {'flow': d['flow']}, t)
    check('resend to the new number', s == 200 and d['step'] == 'new' and len([m for m in get('http://127.0.0.1:8096/all') if m['to'] == '972599555666']) == 2, d)
    s, d = post(API + '/account/contact/verify', {'flow': d['flow'], 'code': code('972599555666')}, t)
    check('changed by mail', s == 200 and field(1, 'phone') == '0599555666', d)
    fresh()
    s, d = post(API + '/account/contact', {'field': 'email', 'value': ' New.Mail@Example.com'}, t)
    check('email: code to the old one', s == 200 and d['channel'] == 'email' and d['to'] == 'ow••••e@example.com' and 'تغيير' in last('owner.one@example.com')['text'], d)
    s, d = post(API + '/account/contact/verify', {'flow': d['flow'], 'code': code('owner.one@example.com')}, t)
    check('email: code to the new one', d['step'] == 'new' and code('new.mail@example.com'), d)
    s, d = post(API + '/account/contact/verify', {'flow': d['flow'], 'code': code('new.mail@example.com')}, t)
    check('email changed', s == 200 and field(1, 'email') == 'new.mail@example.com' and sql(f"SELECT email FROM {DB}_platform.tenants WHERE slug = 'galaxy-net'") == 'new.mail@example.com', d)
    fresh()
    person(2, None, None)
    s, d = post(API + '/account/contact', {'field': 'phone', 'value': '0598123123'}, cashier)
    check('nothing registered: password', s == 200 and d['step'] == 'password', d)
    s, x = post(API + '/account/contact/verify', {'flow': d['flow'], 'password': 'wrong'}, cashier)
    check('wrong password', s == 422 and x['errors']['password'], x)
    s, x = post(API + '/account/contact/verify', {'flow': d['flow'], 'password': 'Cashier12345'}, cashier)
    check('then the new number', s == 200 and x['step'] == 'new', x)
    s, x = post(API + '/account/contact/verify', {'flow': x['flow'], 'code': code('972598123123')}, cashier)
    check('first number', s == 200 and field(2, 'phone') == '0598123123', x)

    # ------------------------------------------------------------ gateways that fail or are off
    fresh()
    person(1, '0599111000', 'owner.one@example.com')
    s, d = post(API + '/account/contact', {'field': 'phone', 'value': '0599333444'}, t)
    check('a failed message says so and offers the mail', s == 200 and d['sent'] is False and d['other'] and d['message'], d)
    s, d = post(ROOT + '/forgot', {'username': 'owner1', 'contact': '0599111000'})
    check('a failed recovery message', s == 422 and 'تعذّر' in d['message'], d)
    gateway(sms=False)
    check('mail only', get(ROOT + '/info')['recovery'] == ['email'])
    s, d = post(ROOT + '/forgot', {'username': 'owner1', 'contact': '0599111000'})
    check('phone while off', s == 422 and 'البريد' in d['message'], d)
    s, d = post(API + '/account/contact', {'field': 'phone', 'value': '08 283 1234'}, t)
    check('no text messages: code by mail', d['step'] == 'old' and d['channel'] == 'email', d)
    s, d = post(API + '/account/contact/verify', {'flow': d['flow'], 'code': code('owner.one@example.com')}, t)
    check('a number that gets no messages', s == 200 and d['step'] == 'done' and field(1, 'phone') == '08 283 1234', d)
    gateway(sms=False, mail=False)
    i = get(ROOT + '/info')
    check('all off', i['forgot'] is False and i['recovery'] == [], i)
    s, d = post(ROOT + '/forgot', {'username': 'owner1', 'contact': '0599111000'})
    check('recovery off', s == 422, d)
    s, d = post(API + '/account/contact', {'field': 'email', 'value': 'x.y@example.com'}, t)
    check('all off: password', d['step'] == 'password', d)
    s, d = post(API + '/account/contact/verify', {'flow': d['flow'], 'password': 'Owner12345'}, t)
    check('all off: saved', d['step'] == 'done' and field(1, 'email') == 'x.y@example.com', d)

    # ------------------------------------------------------------ the website
    gateway()
    fresh()
    person(1, '0599111222', 'owner.one@example.com')
    b = Browser()
    p, page = b.open('/login')
    check('link on the sign-in page', '/auth/forgot' in page)
    p, page = b.open('/auth/reset')
    check('no reset without a code', p == '/auth/forgot')
    p, page = b.open('/auth/forgot', {'username': 'owner1', 'contact': '0599000000'})
    check('web: no match', p == '/auth/forgot' and 'لا يطابق' in page)
    p, page = b.open('/auth/forgot', {'username': 'owner1', 'contact': 'owner.one@example.com'})
    check('web: code page', p == '/auth/verify' and 'ow••••e@example.com' in page, p)
    p, page = b.open('/auth/reset')
    check('web: the code comes first', p == '/auth/verify')
    s, d = b.open('/auth/verify', {'phone_code': '12'}, js=True)
    check('web: wrong code', s == 422 and d['message'], d)
    s, d = b.open('/auth/resend', {}, js=True)
    check('web: resend', s == 200, d)
    s, d = b.open('/auth/verify', {'phone_code': code('owner.one@example.com')}, js=True)
    check('web: verified', s == 200 and d['redirect'].endswith('/auth/reset'), d)
    p, page = b.open('/auth/reset')
    check('web: new password page', p == '/auth/reset' and 'password_confirmation' in page)
    p, page = b.open('/auth/reset', {'password': 'WebPass12345', 'password_confirmation': 'nope'})
    check('web: mismatch', p == '/auth/reset' and 'غير مطابق' in page)
    p, page = b.open('/auth/reset', {'password': 'WebPass12345', 'password_confirmation': 'WebPass12345'})
    check('web: saved', p == '/login' and 'تم تغيير كلمة المرور' in page)
    p, page = b.open('/login', {'username': 'owner1', 'password': 'WebPass12345'})
    check('web: signed in', p.startswith(NET), p)
    p, page = b.open(NET + '/account')
    check('web: account', '0599111222' in page and p == NET + '/account')
    s, d = b.open(NET + '/account', {'name': 'مدير النظام', 'phone': '0599777888', 'theme': 'light'}, js=True)
    check('web: no change without a code', s == 422 and field(1, 'phone') == '0599111222', d)
    p, page = b.open(NET + '/account', {'name': 'مدير النظام', 'theme': 'light'})
    check('web: save', field(1, 'phone') == '0599111222' and field(1, 'email') == 'owner.one@example.com')
    s, d = b.open(NET + '/account/contact', {'field': 'phone', 'value': '0599777888'}, js=True)
    s, d = b.open(NET + '/account/contact/verify', {'flow': d['flow'], 'code': code('972599111222')}, js=True)
    s, d = b.open(NET + '/account/contact/verify', {'flow': d['flow'], 'code': code('972599777888')}, js=True)
    check('web: phone changed', s == 200 and d['step'] == 'done' and field(1, 'phone') == '0599777888', d)
    p, page = b.open(NET + '/employees/1/edit')
    check('web: own staff record', p.endswith('/employees/1/edit') and '0599777888' in page)

    # ------------------------------------------------------------ signup keeps its own code
    fresh()
    b = Browser()
    b.open('/signup')
    form = {'name': 'شبكة الفحص', 'slug': 'verify-net', 'owner_name': 'مدير النظام', 'phone': '0597000123', 'email': 'sign@example.com', 'username': 'verifyowner', 'password': 'Signup12345', 'password_confirmation': 'Signup12345', 'terms': '1'}
    p, page = b.open('/signup', form)
    check('signup: code page', p == '/signup/verify', (p, re.findall(r'field-error">([^<]+)', page)))
    s, d = b.open('/signup/code', {}, js=True)
    check('signup: resend', s == 200, d)
    s, d = b.open('/signup/verify', {'phone_code': '1'}, js=True)
    check('signup: wrong code', s == 422, d)
    s, d = b.open('/signup/verify', {'phone_code': code('972597000123')}, js=True)
    check('signup: done', s == 200 and '/auth/ticket/' in d['redirect'], d)
    check('no code is readable in the logs', '0' == sql(f"SELECT COUNT(*) FROM {DB}_platform.platform_sms WHERE body REGEXP '[0-9]{{6}}' AND audience LIKE '%رمز%' AND created_at > NOW() - INTERVAL 1 HOUR"))
finally:
    subprocess.run(['mariadb', '-uroot', f'{DB}_galaxy_net'], input=staff, check=True)
    q = lambda v: 'NULL' if v == '~' else "'" + v + "'"
    sql(f"UPDATE {DB}_platform.tenants SET phone = {q(tenant[0])}, email = {q(tenant[1])} WHERE slug = 'galaxy-net'")
    sql(f"DELETE FROM {DB}_platform.platform_settings WHERE `key` IN ({settings})")
    for row in filter(None, kept.split('\n')):
        k, v = (row.split('\t') + [''])[:2]
        sql(f"INSERT INTO {DB}_platform.platform_settings (`key`, `value`, updated_at) VALUES ('{k}', '{v}', NOW())")
    made = sql(f"SELECT db_name FROM {DB}_platform.tenants WHERE slug = 'verify-net'")
    if made.startswith(DB + '_') and 'verify' in made:
        sql(f"DROP DATABASE `{made}`; DELETE FROM {DB}_platform.tenants WHERE slug = 'verify-net'")
    sql(f'DELETE FROM {DB}_platform.throttle; DELETE FROM {DB}_galaxy_net.throttle')

print(f'{passed} checks passed' + (f', {len(failed)} FAILED: ' + '; '.join(failed) if failed else ''))
sys.exit(1 if failed else 0)
