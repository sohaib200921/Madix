#!/usr/bin/env python3
"""
Local stand-in for Google sign-in and Google Drive, for testing backups to Drive without a Google account.

  python3 dev/google_mock.py [port]      default port: 8097

config/config.php (local only, never committed):
  'google' => ['oauth_base' => 'http://127.0.0.1:8097', 'token_base' => 'http://127.0.0.1:8097',
               'api_base' => 'http://127.0.0.1:8097', 'upload_base' => 'http://127.0.0.1:8097'],
Client ID and Client Secret: any value of the right shape, in the admin panel (or the single install's settings).

The consent page approves at once. POST /_mock {"deny": true}    -> the next consent is refused
                                   POST /_mock {"broken": true}  -> every Drive call answers 401 until {"broken": false}
Files stay in memory until the mock stops.
"""
import json
import re
import sys
import threading
import time
from datetime import datetime, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlencode, urlsplit

PORT = int(sys.argv[1]) if len(sys.argv) > 1 else 8097
BASE = f"http://127.0.0.1:{PORT}"
FOLDER = "application/vnd.google-apps.folder"

lock = threading.Lock()
files: dict[str, dict] = {}
uploads: dict[str, dict] = {}
mode = {"deny": False, "broken": False}
count = [0]


def new_id(kind: str) -> str:
    count[0] += 1
    return f"mock{kind}{count[0]:06d}{int(time.time())}"


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, *_):
        pass

    def reply(self, code: int, data=None, headers=None, raw: bytes | None = None):
        body = raw if raw is not None else (b"" if data is None else json.dumps(data, ensure_ascii=False).encode())
        self.send_response(code)
        for k, v in (headers or {}).items():
            self.send_header(k, v)
        self.send_header("Content-Type", "application/octet-stream" if raw is not None else "application/json; charset=UTF-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def body(self) -> bytes:
        return self.rfile.read(int(self.headers.get("Content-Length") or 0))

    def error(self, code: int, message: str):
        self.reply(code, {"error": {"code": code, "message": message, "errors": [{"reason": "mock"}]}})

    def allowed(self) -> bool:
        if mode["broken"] or not (self.headers.get("Authorization") or "").startswith("Bearer mock-access"):
            self.error(401, "Invalid Credentials")
            return False
        return True

    @staticmethod
    def view(f: dict) -> dict:
        return {k: v for k, v in f.items() if k != "content"}

    def do_GET(self):
        u = urlsplit(self.path)
        q = {k: v[0] for k, v in parse_qs(u.query).items()}
        if u.path == "/o/oauth2/v2/auth":
            back = {"state": q.get("state", "")}
            if mode["deny"]:
                mode["deny"] = False
                back["error"] = "access_denied"
            else:
                back["code"] = "mock-code"
            return self.reply(302, headers={"Location": q["redirect_uri"] + "?" + urlencode(back)})
        if not self.allowed():
            return
        if u.path == "/drive/v3/about":
            return self.reply(200, {"user": {"emailAddress": "backup@example.com", "displayName": "Backup"}})
        if u.path == "/drive/v3/files":
            parent = re.match(r"'([^']+)' in parents", q.get("q", ""))
            with lock:
                found = [self.view(f) for f in files.values() if parent and parent.group(1) in f.get("parents", [])]
            return self.reply(200, {"files": sorted(found, key=lambda f: f["createdTime"], reverse=True)})
        m = re.match(r"^/drive/v3/files/([\w-]+)$", u.path)
        f = files.get(m.group(1)) if m else None
        if f is None:
            return self.error(404, "File not found")
        return self.reply(200, raw=f["content"]) if q.get("alt") == "media" else self.reply(200, self.view(f))

    def do_POST(self):
        u = urlsplit(self.path)
        raw = self.body()
        if u.path == "/_mock":
            mode.update({k: bool(v) for k, v in json.loads(raw or b"{}").items() if k in mode})
            return self.reply(200, mode)
        if u.path == "/token":
            q = {k: v[0] for k, v in parse_qs(raw.decode()).items()}
            out = {"access_token": f"mock-access-{int(time.time())}", "expires_in": 3600, "token_type": "Bearer"}
            if q.get("grant_type") == "authorization_code":
                if q.get("code") != "mock-code":
                    return self.reply(400, {"error": "invalid_grant"})
                out["refresh_token"] = "mock-refresh"
            return self.reply(200, out)
        if u.path == "/revoke":
            return self.reply(200, {})
        if not self.allowed():
            return
        meta = json.loads(raw or b"{}")
        if u.path == "/drive/v3/files":
            f = {"id": new_id("folder"), "name": meta.get("name", ""), "mimeType": meta.get("mimeType", FOLDER), "trashed": False, "createdTime": self.now()}
            with lock:
                files[f["id"]] = f
            return self.reply(200, {"id": f["id"]})
        if u.path == "/upload/drive/v3/files":
            session = new_id("up")
            with lock:
                uploads[session] = meta
            return self.reply(200, headers={"Location": f"{BASE}/_upload/{session}"})
        return self.error(404, "Not found")

    def do_PUT(self):
        meta = uploads.pop(self.path.rsplit("/", 1)[-1], None)
        content = self.body()
        if meta is None:
            return self.error(404, "Unknown upload")
        f = {"id": new_id("file"), "name": meta["name"], "parents": meta.get("parents", []), "size": str(len(content)), "trashed": False, "createdTime": self.now(), "content": content}
        with lock:
            files[f["id"]] = f
        return self.reply(200, self.view(f))

    def do_DELETE(self):
        if not self.allowed():
            return
        with lock:
            gone = files.pop(urlsplit(self.path).path.rsplit("/", 1)[-1], None)
        return self.reply(204) if gone else self.error(404, "File not found")

    @staticmethod
    def now() -> str:
        return datetime.now(timezone.utc).isoformat(timespec="milliseconds").replace("+00:00", "Z")


if __name__ == "__main__":
    print(f"google mock on {BASE}", flush=True)
    ThreadingHTTPServer(("127.0.0.1", PORT), Handler).serve_forever()
