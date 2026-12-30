#!/usr/bin/env python3
"""Passkeys against a running server: a software authenticator that signs as Android's credential manager does.

  dev/verify-passkeys.py BASE NETWORK MYSQL_DB RP
  e.g. dev/verify-passkeys.py http://madix.test galaxy-net mnx_galaxy_net madix.test

Needs the demo data (owner1 / Owner12345) and 'passkeys' => ['rp' => RP] in the server's config. Development only."""
import base64, hashlib, json, os, struct, subprocess, sys, urllib.request
from urllib.error import HTTPError
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import ec, padding, rsa

BASE, NET, DB, RP = sys.argv[1:5]
CERT = 'a32190942ffc4d507b97180fff3995dbd385bac0c3efe06405288af6cdb043ac'
opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
n = bad = 0


def check(name, ok, detail=''):
    global n, bad
    n += 1
    bad += 0 if ok else 1
    print(('ok   ' if ok else 'FAIL ') + name + ('' if ok else f'   {str(detail)[:400]}'))


def call(method, path, token=None, data=None, net=True):
    url = BASE + (f'/{NET}' if net else '') + '/api/app/v1' + path
    r = urllib.request.Request(url, None if data is None else json.dumps(data).encode(),
                               {'Content-Type': 'application/json'} | ({'Authorization': 'Bearer ' + token} if token else {}), method=method)
    try:
        with opener.open(r, timeout=30) as a:
            return a.status, json.load(a)
    except HTTPError as e:
        return e.code, json.load(e)


def sql(q):
    return subprocess.run(['mariadb', '--default-character-set=utf8mb4', '-N', DB, '-e', q], capture_output=True, text=True, check=True).stdout.strip()


b64 = lambda b: base64.urlsafe_b64encode(b).rstrip(b'=').decode()
unb64 = lambda s: base64.urlsafe_b64decode(s + '=' * (-len(s) % 4))


def cbor(v):
    def head(major, k):
        return bytes([major << 5 | k]) if k < 24 else bytes([major << 5 | 24, k]) if k < 256 else bytes([major << 5 | 25]) + struct.pack('>H', k)
    if isinstance(v, int):
        return head(0, v) if v >= 0 else head(1, -1 - v)
    if isinstance(v, bytes):
        return head(2, len(v)) + v
    if isinstance(v, str):
        return head(3, len(v.encode())) + v.encode()
    return head(5, len(v)) + b''.join(cbor(k) + cbor(x) for k, x in v.items())


class Authenticator:
    def __init__(self, alg=-7):
        self.alg, self.count = alg, 0
        self.id = os.urandom(16)
        self.key = ec.generate_private_key(ec.SECP256R1()) if alg == -7 else rsa.generate_private_key(65537, 2048)

    def client(self, kind, challenge, origin=None, **more):
        return json.dumps({'type': kind, 'challenge': challenge, 'origin': origin or 'android:apk-key-hash:' + b64(bytes.fromhex(CERT)), 'androidPackageName': 'com.madixnexus.android'} | more).encode()

    def data(self, flags, rp=None):
        return hashlib.sha256((rp or RP).encode()).digest() + bytes([flags]) + struct.pack('>I', self.count)

    def create(self, o, flags=0x5D, rp=None, **c):
        self.user = o['user']['id']
        p = self.key.public_key().public_numbers()
        cose = {1: 2, 3: -7, -1: 1, -2: p.x.to_bytes(32, 'big'), -3: p.y.to_bytes(32, 'big')} if self.alg == -7 else {1: 3, 3: -257, -1: p.n.to_bytes(256, 'big'), -2: p.e.to_bytes(3, 'big')}
        auth = self.data(flags, rp) + bytes(16) + struct.pack('>H', len(self.id)) + self.id + cbor(cose)
        client = self.client(c.pop('type', 'webauthn.create'), c.pop('challenge', o['challenge']), **c)
        return {'id': b64(self.id), 'rawId': b64(self.id), 'type': 'public-key', 'clientExtensionResults': {},
                'response': {'clientDataJSON': b64(client), 'attestationObject': b64(cbor({'fmt': 'none', 'attStmt': {}, 'authData': auth})), 'transports': ['internal']}}

    def get(self, o, flags=0x1D, rp=None, user=None, **c):
        auth = self.data(flags, rp)
        client = self.client(c.pop('type', 'webauthn.get'), c.pop('challenge', o['challenge']), **c)
        body = auth + hashlib.sha256(client).digest()
        sig = self.key.sign(body, ec.ECDSA(hashes.SHA256())) if self.alg == -7 else self.key.sign(body, padding.PKCS1v15(), hashes.SHA256())
        return {'id': b64(self.id), 'rawId': b64(self.id), 'type': 'public-key', 'clientExtensionResults': {},
                'response': {'clientDataJSON': b64(client), 'authenticatorData': b64(auth), 'signature': b64(sig), 'userHandle': user or self.user}}


sql("DELETE FROM throttle WHERE `key` LIKE '%passkey%'")
subprocess.run(['mariadb', 'mnx_platform', '-e', "DELETE FROM throttle WHERE `key` LIKE '%passkey%'"], check=False)
owner = call('POST', '/login', None, {'username': 'owner1', 'password': 'Owner12345', 'device': 'verify-passkeys'})[1]['token']
me = sql("SELECT id FROM employees WHERE username = 'owner1'")
sql(f'DELETE FROM employee_passkeys WHERE employee_id = {me}')

info = call('GET', '/info', net=False)[1]
check('the server says it has passkeys', 'passkeys' in info['features'])
r = opener.open(BASE + '/.well-known/assetlinks.json', timeout=20)
links = json.load(r)
check('the trust file for Android', r.headers['Content-Type'].startswith('application/json') and links[0]['target']['package_name'] == 'com.madixnexus.android'
      and links[0]['target']['sha256_cert_fingerprints'][0].replace(':', '').lower() == CERT and 'Set-Cookie' not in r.headers, links)

# creating
opts = lambda token=owner, password='Owner12345': call('POST', '/account/passkeys/options', token, {'password': password})
store = lambda flow, cred, token=owner: call('POST', '/account/passkeys', token, {'flow': flow, 'credential': cred, 'device': 'هاتف التجربة'})
check('a wrong password creates nothing', opts(password='no')[0] == 422)
check('nor does a request without signing in', opts(token=None)[0] == 401)
s, o = opts()
check('the request asks for a fingerprint and a synced key', s == 200 and o['options']['rp']['id'] == RP and o['options']['authenticatorSelection'] == {'residentKey': 'required', 'requireResidentKey': True, 'userVerification': 'required'}, o)
check('the key carries no name or number of the user', unb64(o['options']['user']['id']).decode().replace('.', '').isdigit())
for name, kw in (('another app', {'origin': 'android:apk-key-hash:' + b64(os.urandom(32))}), ('a website', {'origin': 'https://evil.example'}), ('another domain', {'rp': 'evil.example'}),
                 ('an old request', {'challenge': b64(os.urandom(32))}), ('a login answer', {'type': 'webauthn.get'}), ('no fingerprint', {'flags': 0x59}), ('a cut answer', None)):
    f = opts()[1]
    cred = Authenticator().create(f['options'], **(kw or {}))
    if kw is None:
        cred['response']['attestationObject'] = cred['response']['attestationObject'][:120]
    s, d = store(f['flow'], cred)
    check(f'refuses to keep a key from {name}', s == 422 and not d['ok'], d)
key = Authenticator()
f = opts()[1]
answer = key.create(f['options'])
s, d = store(f['flow'], answer)
check('keeps a good key', s == 200 and d['ok'], d)
check('the same answer again is refused', store(f['flow'], answer)[0] == 422)
f = opts()[1]
check('the phone is told which keys it has', [x['id'] for x in f['options']['excludeCredentials']] == [b64(key.id)], f)
rs = Authenticator(-257)
s, d = store(f['flow'], rs.create(f['options']))
check('keeps an RSA key too', s == 200, d)
acc = call('GET', '/account', owner)[1]
check('the account lists them', [x['name'] for x in acc['passkeys']] == ['هاتف التجربة'] * 2 and all(x['synced'] for x in acc['passkeys']), acc.get('passkeys'))

# signing in: from the root, no username
ask = lambda: call('POST', '/passkey/request', None, {}, net=False)[1]
enter = lambda flow, cred: call('POST', '/passkey/login', None, {'flow': flow, 'credential': cred, 'device': 'هاتف جديد', 'platform': 'android'}, net=False)
a = ask()
check('the request names no account', a['options']['rpId'] == RP and a['options']['allowCredentials'] == [] and a['options']['userVerification'] == 'required', a)
good = key.get(a['options'])
s, d = enter(a['flow'], good)
check('signs in to the right network and user', s == 200 and d['tenant'] == NET and d['user']['username'] == 'owner1' and call('GET', '/me', d.get('token'))[0] == 200, d)
check('the same answer again is refused', enter(a['flow'], good)[0] == 422)
a = ask()
check('the RSA key signs in too', enter(a['flow'], rs.get(a['options']))[0] == 200)

# Windows Hello: the origin is the platform's own address
check('the server says Windows can use passkeys', 'passkeys_desktop' in info['features'])
f = opts()[1]
hello = Authenticator(-257)
s, d = store(f['flow'], hello.create(f['options'], flags=0x45, origin='https://' + RP))
check('keeps a key from Windows Hello', s == 200 and d['ok'], d)
for name, origin in (('http', 'http://' + RP), ('a subdomain', 'https://x.' + RP), ('a longer name', 'https://' + RP + '.evil.example')):
    a = ask()
    check(f'refuses {name} as the origin', enter(a['flow'], hello.get(a['options'], flags=0x05, origin=origin))[0] == 422)
a = ask()
s, d = call('POST', '/passkey/login', None, {'flow': a['flow'], 'credential': hello.get(a['options'], flags=0x05, origin='https://' + RP), 'device': 'DESKTOP-TEST', 'platform': 'windows'}, net=False)
check('signs in from Windows', s == 200 and d['tenant'] == NET and d['user']['username'] == 'owner1', d)
a = ask()
check("the phone's key works from Windows", enter(a['flow'], key.get(a['options'], origin='https://' + RP))[0] == 200)
sql(f"DELETE FROM employee_passkeys WHERE credential_id = '{b64(hello.id)}'")
other = Authenticator()
other.user = key.user
stolen = Authenticator()
stolen.user, stolen.id = key.user, key.id
gone = Authenticator()
gone.user = b64(b'999.1')
for name, who, kw in (('another app', key, {'origin': 'android:apk-key-hash:' + b64(os.urandom(32))}), ('another domain', key, {'rp': 'evil.example'}), ('an old request', key, {'challenge': b64(os.urandom(32))}),
                      ('no fingerprint', key, {'flags': 0x19}), ('a create answer', key, {'type': 'webauthn.create'}), ('an unknown key', other, {}), ('a known name with another key', stolen, {}),
                      ('another user', key, {'user': b64(b'1.' + str(int(me) + 1).encode())}), ('no such network', gone, {}), ('no user', key, {'user': b64(b'x')})):
    a = ask()
    s, d = enter(a['flow'], who.get(a['options'], **kw))
    check(f'refuses {name}', s == 422 and 'token' not in d, d)
a = ask()
c = key.get(a['options'])
c['response']['signature'] = b64(os.urandom(70))
check('refuses a broken signature', enter(a['flow'], c)[0] == 422)
check('refuses a forged request', enter('s1:' + base64.b64encode(os.urandom(90)).decode(), key.get(ask()['options']))[0] == 422)
check('refuses rubbish', call('POST', '/passkey/login', None, {'flow': 5, 'credential': 'x'}, net=False)[0] == 422)
key.count = 9
a = ask()
check('a key that counts moves on', enter(a['flow'], key.get(a['options']))[0] == 200 and sql(f'SELECT MAX(sign_count) FROM employee_passkeys WHERE employee_id = {me}') == '9')
key.count = 4
a = ask()
check('and a copy of it is noticed', enter(a['flow'], key.get(a['options']))[0] == 422)
key.count = 10

# a stopped user, and deleting
sql(f"UPDATE employees SET status = 'suspended' WHERE id = {me}") if 'suspended' in sql("SHOW COLUMNS FROM employees LIKE 'status'") else sql(f"UPDATE employees SET status = 'disabled' WHERE id = {me}")
a = ask()
s, d = enter(a['flow'], key.get(a['options']))
sql(f"UPDATE employees SET status = 'active' WHERE id = {me}")
check('a stopped user does not get in', s == 422 and 'موقوف' in d['message'], d)
owner = call('POST', '/login', None, {'username': 'owner1', 'password': 'Owner12345', 'device': 'verify-passkeys'})[1]['token']
rid = [x['id'] for x in call('GET', '/account', owner)[1]['passkeys']]
first = sql(f"SELECT id FROM employee_passkeys WHERE credential_id = '{b64(rs.id)}'")
s, d = call('POST', f'/account/passkeys/{first}/delete', owner, {})
check('deleting one leaves the other', s == 200 and d['signal'] == {'rpId': RP, 'userId': key.user, 'allAcceptedCredentialIds': [b64(key.id)]}, d)
a = ask()
s, d = enter(a['flow'], rs.get(a['options']))
check('a deleted key says so, so the phone can drop it', s == 422 and d.get('gone') is True, d)
check('an id that is not theirs is not found', call('POST', '/account/passkeys/999999/delete', owner, {})[0] == 404)

# a new password cancels every key
s, d = call('POST', '/account', owner, {'name': sql(f'SELECT name FROM employees WHERE id = {me}'), 'phone': sql(f'SELECT phone FROM employees WHERE id = {me}'), 'email': sql(f"SELECT COALESCE(email, '') FROM employees WHERE id = {me}"),
                                       'current_password': 'Owner12345', 'new_password': 'Owner123456', 'new_password_confirmation': 'Owner123456'})
a = ask()
check('a new password cancels the keys', s == 200 and enter(a['flow'], key.get(a['options']))[0] == 422 and sql(f'SELECT COUNT(*) FROM employee_passkeys WHERE employee_id = {me}') == '0', d)
s, d2 = call('POST', '/account', d.get('token'), {'name': sql(f'SELECT name FROM employees WHERE id = {me}'), 'phone': sql(f'SELECT phone FROM employees WHERE id = {me}'), 'email': sql(f"SELECT COALESCE(email, '') FROM employees WHERE id = {me}"),
                                                 'current_password': 'Owner123456', 'new_password': 'Owner12345', 'new_password_confirmation': 'Owner12345'})
check('(the demo password is back)', s == 200, d2)
print(f'{n - bad}/{n}')
sys.exit(1 if bad else 0)
