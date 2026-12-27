#!/usr/bin/env python3
"""Tests madixd in private network namespaces: a box, two phones and an "internet" host. Needs root, iproute2,
iptables, curl and gcc.   python3 router-box/tests/test_box.py"""
import os, random, re, shutil, signal, socket, subprocess, sys, tempfile, threading, time
HERE = os.path.dirname(os.path.abspath(__file__)); SRC = os.path.join(HERE, '..', 'src'); W = tempfile.mkdtemp(prefix='madixbox-')
NET, BOX, C1, C2 = 'tb-net', 'tb-box', 'tb-c1', 'tb-c2'; M1, M2 = '02:00:00:00:00:01', '02:00:00:00:00:02'
fails = 0
def sh(c, **k): return subprocess.run(c, shell=True, text=True, capture_output=True, **k)
def ns(n, c, t=15): return sh(f'ip netns exec {n} {c}', timeout=t)
def ok(name, cond, extra=''):
    global fails; print(('  ok   ' if cond else '  FAIL ') + name + ('' if cond else f'   <- {extra}'), flush=True); fails += not cond
def enc(n):
    if n < 0x80: return bytes([n])
    if n < 0x4000: return (n | 0x8000).to_bytes(2, 'big')
    return (n | 0xC00000).to_bytes(3, 'big')
class Api:
    """RouterOS API client running in the box's own namespace"""
    def __init__(s, login=True, pw='secret99'):
        fd = os.open(f'/run/netns/{NET}', os.O_RDONLY); me = os.open('/proc/thread-self/ns/net', os.O_RDONLY); os.setns(fd, 0)
        try: s.k = socket.create_connection(('100.65.0.2', 8728), 5)
        finally: os.setns(me, 0); os.close(fd); os.close(me)
        s.k.settimeout(12); s.b = b''
        if login: s.login = s('/login', '=name=madix-api', '=password=' + pw)
    def send(s, *w): s.k.sendall(b''.join(enc(len(x.encode())) + x.encode() for x in w) + b'\0')
    def rd(s, n):
        while len(s.b) < n:
            d = s.k.recv(65536)
            if not d: raise EOFError
            s.b += d
        r, s.b = s.b[:n], s.b[n:]; return r
    def sent(s):
        out = []
        while 1:
            c = s.rd(1)[0]; k = 0 if c < 0x80 else 1 if c < 0xC0 else 2 if c < 0xE0 else 3; n = int.from_bytes(bytes([c & (0xff >> k + 1 if k else 0xff)]) + s.rd(k), 'big')
            if not n: return out
            out.append(s.rd(n).decode('utf8', 'replace'))
    def __call__(s, *w):
        s.send(*w); rows, trap, ret = [], None, None
        while 1:
            x = s.sent(); a = dict(y[1:].split('=', 1) for y in x[1:] if y[:1] == '=')
            if x[0] == '!re': rows.append(a)
            elif x[0] == '!trap': trap = a.get('message')
            elif x[0] == '!fatal': raise EOFError
            elif x[0] == '!done': s.trap = trap; s.ret = a.get('ret'); return rows
def start(extra='', build=True):
    global P
    if build:
        pre = os.environ.get('MADIXD')     # test another build, e.g. MADIXD='qemu-mips -L <toolchain> madixd.mips'
        r = sh(f'printf "#!/bin/sh\nexec {pre} \\$@\n" > {W}/madixd; chmod +x {W}/madixd') if pre else sh(f'gcc -std=gnu11 -Wall -Wextra -Werror -Wno-format-truncation -O1 -g -fsanitize=address,undefined -fno-sanitize-recover -o {W}/madixd {SRC}/*.c')
        if r.returncode: print(r.stderr); sys.exit(1)
        open(f'{W}/fetch', 'w').write('#!/bin/sh\necho "$1" >> ' + W + '/fetched.log\nexec curl -sfL -m 10 -o "$2" "$1"\n'); os.chmod(f'{W}/fetch', 0o755)
        open(f'{W}/setup', 'w').write('#!/bin/sh\nprintf "%s\\n" "$@" > ' + W + '/setup.args\necho "done ok" > "$4"\n'); os.chmod(f'{W}/setup', 0o755)
        open(f'{W}/conf', 'w').write(f'api_user=madix-api\napi_pass=secret99\napi_allow=100.65.0.1\nstate={W}/state\nwork={W}/work\nrom={HERE}/../rom\nfetch={W}/fetch\nsetup={W}/setup\nleases={W}/leases\nlinked=1\nmax_files_kb=700\nmax_users=60\n' + extra)
    P = subprocess.Popen(['ip', 'netns', 'exec', BOX, f'{W}/madixd', f'{W}/conf'], stderr=open(f'{W}/log', 'a')); time.sleep(.8)
def stop(sig=signal.SIGTERM): P.send_signal(sig); P.wait(10); return P.returncode
def net():
    down()
    for n in (NET, BOX, C1, C2): sh(f'ip netns add {n}; ip -n {n} link set lo up')
    sh(f'''ip link add eth0 netns {NET} type veth peer name wan netns {BOX}; ip -n {NET} addr add 100.65.0.1/24 dev eth0; ip -n {NET} addr add 198.51.100.9/32 dev lo; ip -n {NET} addr add 198.51.100.8/32 dev lo; ip -n {NET} link set eth0 up
    ip -n {BOX} addr add 100.65.0.2/24 dev wan; ip -n {BOX} link set wan up; ip -n {BOX} route add default via 100.65.0.1
    ip -n {BOX} link add br-lan type bridge; ip -n {BOX} addr add 10.5.50.1/24 dev br-lan; ip -n {BOX} link set br-lan up''')
    for i, n in ((1, C1), (2, C2)): sh(f'ip link add eth0 netns {n} address 02:00:00:00:00:0{i} type veth peer name lan{i} netns {BOX}; ip -n {BOX} link set lan{i} master br-lan; ip -n {BOX} link set lan{i} up; ip -n {n} addr add 10.5.50.1{i}/24 dev eth0; ip -n {n} link set eth0 up; ip -n {n} route add default via 10.5.50.1')
    # like the firmware: forwarding is closed unless madixd opens it
    ns(BOX, 'sh -c "sysctl -qw net.ipv4.ip_forward=1; iptables -P FORWARD DROP; iptables -A FORWARD -m conntrack --ctstate ESTABLISHED,RELATED -j ACCEPT; iptables -t nat -A POSTROUTING -o wan -j MASQUERADE"')
def down():
    for n in (NET, BOX, C1, C2): sh(f'ip netns del {n}')
def curl(n, u, *a): return ns(n, 'curl -s -m 4 ' + ' '.join(a) + f" '{u}'").stdout
def code(n, u, *a): return curl(n, u, '-o /dev/null', "-w '%{http_code} %{redirect_url}'", *a)
def login(n, u, p): return curl(n, 'http://10.5.50.1/login', '-i', f"--data-urlencode 'username={u}' --data-urlencode 'password={p}'")
def err(r): m = re.search(r'class="e" id="e">([^<]*)<', r); return m and m[1]
def online(n): return 'internet' in curl(n, 'http://198.51.100.9/')

try:
    net(); os.makedirs(f'{W}/www'); open(f'{W}/www/index.html', 'w').write('internet'); open(f'{W}/www/big', 'wb').write(os.urandom(3000000)); open(f'{W}/www/huge', 'wb').write(b'x' * 900000)
    open(f'{W}/www/page.html', 'w').write('<p>$(if username == \'u1\')IS$(else)NOT$(endif)|$(if nothing)A$(elif mac)B$(else)C$(endif)|$(mac)|$(link-orig-esc)|$(unknown)|$(</p>')
    web = subprocess.Popen(['ip', 'netns', 'exec', NET, 'python3', '-I', '-m', 'http.server', '80', '--bind', '0.0.0.0', '-d', f'{W}/www'], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    open(f'{W}/leases', 'w').write(f'{int(time.time()) + 600} {M1} 10.5.50.11 phone-1 *\n'); sh(f'ip netns exec {C2} ping -c1 10.5.50.1'); start()

    print('api login'); ok('wrong password refused', Api(pw='secret9').trap and Api(pw='').trap); a = Api(); ok('right password', a.trap is None)
    x = Api(login=False)
    try: x('/ip/hotspot/user/print'); ok('commands need login', False)
    except EOFError: ok('commands need login', True)
    ok('refused from the hotspot side', ns(C1, 'curl -s -m 2 http://10.5.50.1:8728/').returncode in (7, 28)); a('/ppp/active/print'); ok('unknown menu traps', a.trap == 'no such command prefix')

    print('captive portal'); r = code(C1, 'http://198.51.100.9/a?b=1&c=2'); ok('redirect keeps the address', r == '302 http://10.5.50.1/login?dst=http%3A%2F%2F198.51.100.9%2Fa%3Fb%3D1%26c%3D2', r)
    ok('no internet before login', ns(C1, 'curl -s -m 2 http://198.51.100.9:443/').returncode == 7 and not online(C1)); ok('built-in page', 'name="username"' in curl(C1, 'http://10.5.50.1/login'))
    ok('status needs login', 'login' in code(C1, 'http://10.5.50.1/status'))

    print('cards'); a('/ip/hotspot/user/profile/add', '=name=p1', '=rate-limit=800k/1600k', '=shared-users=1', '=add-mac-cookie=yes', '=mac-cookie-timeout=1d', '=on-login=:do {/tool fetch url=("http://198.51.100.9/ev\\?k=ab&e=in&u=" . $user) output=none} on-error={}'); ok('profile added', a.trap is None and a.ret)
    a('/ip/hotspot/user/add', '=name=u1', '=password=p w&1', '=profile=p1', '=comment=sn:c7', '=limit-uptime=1h', '=limit-bytes-total=0', '=mac-address=00:00:00:00:00:00', '=disabled=no'); uid = a.ret; ok('user added', a.trap is None and uid[0] == '*')
    a('/ip/hotspot/user/add', '=name=u1'); ok('duplicate refused', 'already have' in (a.trap or '')); a('/ip/hotspot/user/add', '=name=u2', '=profile=nope'); ok('missing profile refused', 'profile' in (a.trap or ''))
    r = a('/ip/hotspot/user/print', '?name=u1', '=.proplist=.id,name,disabled'); ok('query and proplist', r == [{'.id': uid, 'name': 'u1', 'disabled': 'false'}], r); a('/ip/hotspot/user/print', '=count-only='); ok('count', a.ret == '1', a.ret)
    ok('wrong card password', err(login(C1, 'u1', 'x')) == 'invalid username or password'); r = login(C1, 'u1', 'p w&1'); ok('login', ' 302 ' in r and online(C1), r[:200])
    r = a('/ip/hotspot/active/print'); ok('active session', len(r) == 1 and r[0]['mac-address'] == M1 and r[0]['user'] == 'u1' and 'session-time-left' in r[0], r); ok('second phone refused', 'no more sessions' in (err(login(C2, 'u1', 'p w&1')) or ''))
    ok('status page', '>u1<' in curl(C1, 'http://10.5.50.1/status')); time.sleep(.5); ok('login event sent', f'http://198.51.100.9/ev?k=ab&e=in&u=u1&m={M1}&a=10.5.50.11' in open(f'{W}/fetched.log').read())
    t = float(curl(C1, 'http://198.51.100.9/big', '-o /dev/null', "-w '%{size_download}'", '-m 6')); ok('speed limited to 1600k', 0.9e6 < t < 1.7e6, t)
    r = a('/ip/hotspot/user/print', '?name=u1')[0]; ok('usage counted', abs(int(r['bytes-out']) - t) < t * .12, (r['bytes-out'], t)); a('/ip/hotspot/user/set', '=.id=' + uid, '=limit-bytes-total=1000'); time.sleep(10.5)
    ok('data limit ends the session', not online(C1) and 'traffic limit' in (err(login(C1, 'u1', 'p w&1')) or '')); a('/ip/hotspot/user/set', '=.id=' + uid, '=limit-bytes-total=0', '=limit-uptime=5s'); ok('time limit', 'uptime limit' in (err(login(C1, 'u1', 'p w&1')) or ''))
    a('/ip/hotspot/user/set', '=.id=' + uid, '=limit-uptime=0s', '=mac-address=' + M2); ok('card locked to a phone', 'MAC address' in (err(login(C1, 'u1', 'p w&1')) or '')); a('/ip/hotspot/user/set', '=.id=' + uid, '=mac-address=' + M1)
    login(C1, 'u1', 'p w&1'); ok('cookie saved', len(a('/ip/hotspot/cookie/print', '?user=u1')) == 1); i = a('/ip/hotspot/active/print', '=.proplist=.id')[0]['.id']; a('/ip/hotspot/active/remove', '=.id=' + i); ok('removed by the panel', not a('/ip/hotspot/active/print'))
    ok('cookie logs back in', code(C1, 'http://198.51.100.9/').startswith('302 http://198.51.100.9/') and online(C1)); code(C1, 'http://10.5.50.1/logout'); ok('logout drops the cookie', not online(C1) and not a('/ip/hotspot/cookie/print'))
    ok('spoofed address gets nothing', (login(C1, 'u1', 'p w&1'), sh(f'ip -n {C1} addr add 10.5.50.77/24 dev eth0; ip netns exec {C1} curl -s -m 2 --interface 10.5.50.77 http://198.51.100.9/').stdout)[1] != 'internet'); sh(f'ip -n {C1} addr del 10.5.50.77/24 dev eth0')
    a('/ip/hotspot/user/set', '=.id=' + uid, '=disabled=yes'); time.sleep(10.5); ok('disabled card is cut', not online(C1)); a('/ip/hotspot/user/set', '=.id=' + uid, '=disabled=no'); login(C1, 'u1', 'p w&1'); a('/ip/hotspot/user/remove', '=.id=' + uid); ok('deleted card is cut at once', not online(C1) and not a('/ip/hotspot/active/print'))

    print('bindings and walled garden'); a('/ip/hotspot/ip-binding/add', '=mac-address=' + M2.lower(), '=type=bypassed'); b = a.ret; ok('bypassed phone needs no card', online(C2)); a('/ip/hotspot/ip-binding/set', '=.id=' + b, '=type=blocked'); ok('blocked phone', not online(C2) and 'blocked' in (err(login(C2, 'x', 'x')) or '')); a('/ip/hotspot/ip-binding/remove', '=.id=' + b)
    a('/ip/hotspot/walled-garden/ip/add', '=dst-host=198.51.100.8', '=action=accept'); time.sleep(2.5); ok('walled garden host open, others not', 'internet' in curl(C1, 'http://198.51.100.8/') and not online(C1)); r = ''
    for _ in range(12): r = err(login(C2, 'guess', '1')) or ''
    ok('card guessing slowed', 'too many' in r, r)

    print('files'); a('/tool/fetch', '=url=http://198.51.100.9/page.html', '=dst-path=pages/login.html'); ok('fetch', a.trap is None, a.trap); a('/tool/fetch', '=url=http://198.51.100.9/none', '=dst-path=pages/x.html'); ok('missing file reported', 'could not' in (a.trap or ''))
    a('/tool/fetch', '=url=http://198.51.100.9/huge', '=dst-path=pages/huge'); ok('space limit', 'space' in (a.trap or ''), a.trap); a('/tool/fetch', '=url=http://198.51.100.9/page.html', '=dst-path=../../evil'); ok('path escape refused', 'dst-path' in (a.trap or '') and not os.path.exists(f'{W}/evil'))
    r = [f for f in a('/file/print') if f['name'] == 'pages/login.html']; want = open(f'{W}/www/page.html').read(); d = a('/file/read', '=file=pages/login.html', '=offset=0', '=chunk-size=32768')[0]['data']; ok('list and read back', r and int(r[0]['size']) == len(want) and d == want)
    i = a('/ip/hotspot/profile/print')[0]['.id']; a('/ip/hotspot/profile/set', '=.id=' + i, '=html-directory=../..'); ok('bad folder refused', a.trap); a('/ip/hotspot/profile/set', '=.id=' + i, '=html-directory=pages'); r = curl(C1, 'http://10.5.50.1/login?dst=http%3A%2F%2Fa.b%2F%22%3Cx')
    ok('template language', r == f'<p>NOT|B|{M1}|http%3A%2F%2Fa.b%2F%2522%253Cx||$(</p>', r); ok('no path escape over http', curl(C1, 'http://10.5.50.1/../../../../etc/passwd', '--path-as-is').find('root:') < 0 and curl(C1, 'http://10.5.50.1/%2e%2e/%2e%2e/box.conf').find('api_pass') < 0)
    ok('no script injection', '<script>' not in login(C1, '<script>1', 'x').split('id="e"')[-1][:80]); r = a('/ping', '=address=100.65.0.1', '=count=2'); ok('ping', len(r) == 2 and r[1]['packet-loss'] == '0' and 'ms' in r[0]['time'], r); a('/ping', '=address=1;reboot'); ok('ping takes only addresses', a.trap)

    print('restarts'); a('/ip/hotspot/user/add', '=name=u5', '=password=5', '=profile=p1', '=limit-uptime=1h', '=limit-bytes-total=50000000'); u5 = a.ret; login(C1, 'u5', '5'); curl(C1, 'http://198.51.100.9/big', '-o /dev/null', '-m 2'); used = a('/ip/hotspot/user/print', '?name=u5')[0]
    ok('clean stop', stop() == 0); left = ns(BOX, 'iptables-save').stdout; ok('firewall hooks removed, forwarding still closed', 'MX_' not in left and not online(C1)); os.remove(f'{W}/work/files/pages/login.html'); start(build=False); a = Api(); r = a('/ip/hotspot/user/print', '?name=u5')[0]
    ok('usage kept over a clean restart', int(r['bytes-out']) >= int(used['bytes-out']) > 100000 and r['.id'] == u5, (used, r)); ok('phone back by cookie', code(C1, 'http://198.51.100.9/').startswith('302 http://198') and online(C1)); time.sleep(11); ok('pages downloaded again', os.path.exists(f'{W}/work/files/pages/login.html'))
    stop(); start(build=False); stop(signal.SIGKILL); start(build=False); a = Api(); r = a('/ip/hotspot/user/print', '?name=u5')[0]; lim = int(r['limit-bytes-total']); ok('power cut: usage moves from counters to the limit', r['bytes-out'] == '0' and lim < 50000000 - 100000, r)
    a('/ip/hotspot/profile/set', '=.id=' + i, '=html-directory=hotspot'); ns(BOX, 'sh -c "iptables -F; iptables -t nat -F PREROUTING"'); time.sleep(.2); login(C1, 'u5', '5'); ns(BOX, 'iptables -A FORWARD -m conntrack --ctstate ESTABLISHED,RELATED -j ACCEPT'); P.send_signal(signal.SIGHUP); time.sleep(1); ok('recovers when the firewall is reloaded', '-j MX_U' in ns(BOX, 'iptables -S').stdout and code(C2, 'http://198.51.100.9/').startswith('302 http://10.5.50.1'))

    print('abuse'); n = 0
    for k in range(80): a('/ip/hotspot/user/add', f'=name=m{k}'); n += a.trap is None
    ok('user cap', n < 60 and 'memory' in a.trap, n); random.seed(5)
    for k in range(150):
        try:
            x = Api(login=k % 2 == 0); d = bytes(random.randrange(256) for _ in range(random.randrange(1, 300)))
            if k % 3 == 0: d = b''.join(enc(len(w)) + w for w in (random.choice([b'/ip/hotspot/user/set', b'/ip/hotspot/user/print', b'/file/read', b'/ping', b'/ip/hotspot/ip-binding/add', b'/interface/monitor-traffic', b'/ip/hotspot/active/remove', b'/', b'x', b'/ip/hotspot/user/profile/set']), *[random.choice([b'=', b'?', b'=.id=', b'=.id=*,,*FFFF,', b'?#&|!', b'?#', b'?>a=1', b'?name', b'=name==', b'=.proplist=,,name,', b'.tag=', b'.tag=' + b'z' * 200, b'=chunk-size=-1', b'=limit-uptime=99999w9:9', b'=rate-limit=/', b'=mac-address=zz', bytes(random.randrange(1, 256) for _ in range(9))]) for _ in range(random.randrange(6))])) + b'\0'
            x.k.sendall(d); x.k.settimeout(.02)
            try: x.k.recv(4096)
            except OSError: pass
            x.k.close()
        except (OSError, EOFError): pass
    fuzz = f'''import socket,random
random.seed(7)
P=[b"GET / HTTP/1.1\\r\\n\\r\\n",b"GET\\r\\n\\r\\n",b"\\r\\n\\r\\n",b"POST /login HTTP/1.1\\r\\nContent-Length: -5\\r\\n\\r\\n",b"POST /login HTTP/1.1\\r\\nHost: 10.5.50.1\\r\\nContent-Length: 9\\r\\n\\r\\nusername=",b"GET http://x HTTP/1.1\\r\\n\\r\\n",b"GET /%zz%00%?dst=%%% HTTP/1.0\\r\\nHost: 10.5.50.1\\r\\n\\r\\n",b"A"*20000,b"HEAD /login HTTP/1.1\\r\\nHost: 10.5.50.1\\r\\n\\r\\n",b"GET /"+b"a/"*900+b" HTTP/1.1\\r\\nHost: 10.5.50.1\\r\\n\\r\\n",b"GET /login?username="+b"%27"*500+b" HTTP/1.1\\r\\nHost: 10.5.50.1\\r\\n\\r\\n"]
for i in range(200):
    try:
        s=socket.create_connection(("10.5.50.1",80),2);s.settimeout(.03);d=P[i%len(P)] if i<60 else bytes(random.randrange(256) for _ in range(200))+b"\\r\\n\\r\\n";s.sendall(d)
        try:s.recv(999)
        except OSError:pass
        s.close()
    except OSError:pass'''
    open(f'{W}/fuzz.py', 'w').write(fuzz); ns(C2, f'python3 -I {W}/fuzz.py', 60); time.sleep(.5); ok('survives garbage on both ports', P.poll() is None and Api().trap is None and 'login' in code(C2, 'http://198.51.100.9/'), open(f'{W}/log').read()[-1500:])
    ok('stops cleanly, no memory errors', stop() == 0 and 'Sanitizer' not in open(f'{W}/log').read() and 'runtime error' not in open(f'{W}/log').read(), [l for l in open(f'{W}/log') if 'rror' in l][-5:])

    print('first setup'); shutil.rmtree(f'{W}/state'); s = open(f'{W}/conf').read().replace('linked=1', 'linked=0'); open(f'{W}/conf', 'w').write(s); start(build=False)
    ok('goes to the setup page', code(C1, 'http://10.5.50.1/') == '302 http://10.5.50.1/madix' and online(C1) and 'name=cmd' in curl(C1, 'http://10.5.50.1/madix')); T = 'a1' * 20; cmd = f'/tool fetch url="https://madix.org/net/routers/setup/{T}.rsc" dst-path=madix-nexus.rsc; :delay 1s; /import file-name=madix-nexus.rsc'
    post = lambda c, s, p: curl(C1, 'http://10.5.50.1/madix', f"--data-urlencode 'cmd={c}' --data-urlencode 'ssid={s}' --data-urlencode 'pw={p}'"); ok('bad input explained', 'أمر الربط' in post('https://evil/x', 'A', 'password1') and '8 أحرف' in post(cmd, 'A', 'x') and not os.path.exists(f'{W}/setup.args'))
    post(cmd, 'شبكتي $(x)', 'pass word1'); time.sleep(.5); r = open(f'{W}/setup.args').read().split('\n') if os.path.exists(f'{W}/setup.args') else []; ok('starts linking with exact values', r[:3] == [f'https://madix.org/net/routers/setup/{T}.rsc', 'شبكتي $(x)', 'pass word1'], r); stop()
finally:
    try: P.kill()
    except Exception: pass
    try: web.kill()
    except Exception: pass
    down()
    if fails: print('log:', W + '/log')
    else: shutil.rmtree(W, ignore_errors=True)
print('all passed' if not fails else f'{fails} failed'); sys.exit(fails > 0)
