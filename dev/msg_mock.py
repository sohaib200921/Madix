"""Fake TweetSMS gateway (HTTP 8096) and fake mail server (SMTP 2526) for local tests.
Every message is kept in memory; the last code sent to a number or an address:  GET http://127.0.0.1:8096/last?to=<number|email>
All messages: GET /all. Forget them: GET /clear. A number ending in 000 or an address starting with "fail" is refused."""
import json, re, socketserver, threading
from email import message_from_bytes, policy
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse

SENT = []


def keep(kind, to, subject, text, html=''):
    codes = re.findall(r'(?<!\d)\d{6}(?!\d)', text)
    SENT.append({'kind': kind, 'to': to, 'subject': subject, 'text': text, 'html': html, 'code': codes[-1] if codes else None})


class Http(BaseHTTPRequestHandler):
    def log_message(self, *a):
        pass

    def reply(self, data):
        body = json.dumps(data, ensure_ascii=False).encode()
        self.send_response(200)
        self.send_header('Content-Type', 'application/json; charset=utf-8')
        self.send_header('Content-Length', str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        u = urlparse(self.path)
        if u.path == '/last':
            to = parse_qs(u.query).get('to', [''])[0]
            return self.reply(next((m for m in reversed(SENT) if m['to'] == to), None))
        if u.path == '/clear':
            SENT.clear()
        self.reply(SENT if u.path == '/all' else {'ok': True})

    def do_POST(self):
        f = {k: v[0] for k, v in parse_qs(self.rfile.read(int(self.headers.get('Content-Length') or 0)).decode()).items()}
        if not self.path.rstrip('/').endswith('/sendsms'):
            return self.reply({'code': 999, 'desc': 'ok', 'balance': 100})
        to = f.get('to') or f.get('mobile') or f.get('numbers') or ''
        if to.endswith('000'):
            return self.reply({'code': -124, 'desc': 'no balance'})
        keep('sms', to, '', f.get('message') or f.get('msg') or '')
        self.reply({'code': 999, 'desc': 'sent'})


class Smtp(socketserver.StreamRequestHandler):
    def say(self, line):
        self.wfile.write((line + '\r\n').encode())

    def handle(self):
        self.say('220 mock ESMTP')
        to, auth = '', 0
        while True:
            line = self.rfile.readline()
            if not line:
                return
            cmd = line.decode(errors='replace').strip()
            up = cmd.upper()
            if auth:
                auth -= 1
                self.say('334 UGFzc3dvcmQ6' if auth else '235 ok')
            elif up.startswith(('EHLO', 'HELO')):
                self.say('250-mock'); self.say('250 AUTH LOGIN PLAIN')
            elif up == 'AUTH LOGIN':
                auth = 2
                self.say('334 VXNlcm5hbWU6')
            elif up.startswith('AUTH PLAIN'):
                self.say('235 ok')
            elif up.startswith('RCPT TO:'):
                to = re.sub(r'^.*<([^>]*)>.*$', r'\1', cmd)
                self.say('550 no such user' if to.startswith('fail') else '250 ok')
            elif up == 'DATA':
                self.say('354 go')
                raw = b''
                while (line := self.rfile.readline()) not in (b'.\r\n', b''):
                    raw += line[1:] if line.startswith(b'..') else line
                m = message_from_bytes(raw, policy=policy.default)
                plain, html = m.get_body(('plain',)), m.get_body(('html',))
                keep('mail', to, str(m['subject']), plain.get_content() if plain else '', html.get_content() if html else '')
                self.say('250 queued')
            elif up == 'QUIT':
                self.say('221 bye')
                return
            else:
                self.say('250 ok')


class SmtpServer(socketserver.ThreadingTCPServer):
    allow_reuse_address = True
    daemon_threads = True


threading.Thread(target=SmtpServer(('127.0.0.1', 2526), Smtp).serve_forever, daemon=True).start()
ThreadingHTTPServer(('127.0.0.1', 8096), Http).serve_forever()
