"""Fake Telegram Bot API for local tests: records every call to /tmp/tg_calls.jsonl and answers ok."""
import json, re, sys, time, io
from email.parser import BytesParser
from email.policy import HTTP
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

LOG = '/tmp/tg_calls.jsonl'
MID = [1000]


class H(BaseHTTPRequestHandler):
    def log_message(self, *a):
        pass

    def do_POST(self):
        self.handle_req()

    def do_GET(self):
        self.handle_req()

    def handle_req(self):
        m = re.match(r'^/bot([^/]+)/(\w+)', self.path)
        if not m:
            self.send_response(404); self.end_headers(); return
        token, method = m.groups()
        n = int(self.headers.get('Content-Length') or 0)
        raw = self.rfile.read(n) if n else b''
        ctype = self.headers.get('Content-Type', '')
        params = {}
        if 'multipart/form-data' in ctype:
            msg = BytesParser(policy=HTTP).parsebytes(b'Content-Type: ' + ctype.encode() + b'\r\n\r\n' + raw)
            for part in msg.iter_parts():
                k = part.get_param('name', header='content-disposition')
                data = part.get_payload(decode=True) or b''
                fn = part.get_filename()
                if fn:
                    params[k] = {'filename': fn, 'size': len(data), 'head': data[:8].decode('latin1')}
                    with open('/tmp/tg_last_' + k + '.bin', 'wb') as fh:
                        fh.write(data)
                else:
                    params[k] = data.decode('utf-8', 'replace')
        elif 'json' in ctype:
            params = json.loads(raw or b'{}')
        else:
            from urllib.parse import parse_qsl
            params = dict(parse_qsl(raw.decode()))
        with open(LOG, 'a') as fh:
            fh.write(json.dumps({'t': time.time(), 'token': token[:6], 'method': method, 'params': params}, ensure_ascii=False) + '\n')
        result = True
        if method in ('sendMessage', 'sendDocument', 'editMessageText'):
            MID[0] += 1
            result = {'message_id': MID[0], 'chat': {'id': params.get('chat_id')}}
        elif method == 'getMe':
            result = {'id': 1, 'is_bot': True, 'username': 'madix_test_bot', 'first_name': 'Test'}
        elif method == 'getUpdates':
            result = []
        elif method == 'getWebhookInfo':
            result = {'url': ''}
        body = json.dumps({'ok': True, 'result': result}).encode()
        self.send_response(200)
        self.send_header('Content-Type', 'application/json')
        self.send_header('Content-Length', str(len(body)))
        self.end_headers()
        self.wfile.write(body)


ThreadingHTTPServer(('127.0.0.1', int(sys.argv[1]) if len(sys.argv) > 1 else 8098), H).serve_forever()
