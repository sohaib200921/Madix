"""Local mock of the messages endpoint for testing the assistant flow (no external calls)."""
import json
from http.server import BaseHTTPRequestHandler, HTTPServer

def reply_for(text: str) -> str:
    t = text
    if "جدد" in t or "تجديد" in t:
        return 'اشتراك محمد علي (sub1002) ينتهي قريباً، جهّزت التجديد لفترة واحدة.\n<<ACTION {"type":"renew","username":"sub1002","periods":1,"paid":0}>>'
    if "ولّد" in t or "ولد" in t or "توليد" in t:
        return 'جهّزت توليد الكروت.\n<<ACTION {"type":"generate","category":"","quantity":20}>>'
    if "رسالة" in t:
        return 'هذا نص مقترح:\n<<ACTION {"type":"sms","text":"عزيزنا {الاسم}، ينتهي اشتراكك في {الباقة} بتاريخ {تاريخ_الانتهاء}. {الشبكة}"}>>'
    if "مصروف" in t:
        return 'جهّزت تسجيل المصروف.\n<<ACTION {"type":"expense","category":"fuel","amount":35,"description":"وقود المولد"}>>'
    if "أوقف" in t or "ايقاف" in t or "إيقاف" in t:
        return 'جهّزت الإيقاف.\n<<ACTION {"type":"suspend","username":"sub1002","reason":"عدم الدفع"}>>\n<<ACTION {"type":"router_reboot","router":""}>>'
    if "أمر" in t:
        return '<<ACTION {"type":"routeros","router":"","command":"/ip/hotspot/active/print"}>>'
    return "لديك 20 مشتركاً، منهم 15 نشطون و3 منتهون. أكثر الموزعين ديناً: متجر النور (450 ₪).\nالمبيعات اليوم: 12 كرتاً بإجمالي 60 ₪."

# Rows the smart import gets for a notebook photo: one full row, a plan the server does not know, and a row without a name
ROWS = [
    {"name": "مشترك تجريبي 1", "phone": "0590000001", "username": "", "password": "", "plan": "منزلي 20 ميجا", "expires": "2027-01-20", "address": "الشارع الأول", "notes": ""},
    {"name": "مشترك تجريبي 2", "phone": "0590000002", "username": "demo2", "password": "", "plan": "ذهبية قديمة", "expires": "", "address": "", "notes": "دفع نصف المبلغ"},
    {"name": "", "phone": "0590000003", "username": "", "password": "", "plan": "", "expires": "", "address": "", "notes": ""},
]

class H(BaseHTTPRequestHandler):
    def do_POST(self):
        n = int(self.headers.get("Content-Length", "0"))
        body = json.loads(self.rfile.read(n) or b"{}")
        msgs = body.get("messages") or []
        last = next((m.get("content", "") for m in reversed(msgs) if m.get("role") == "user"), "")
        if isinstance(last, list):
            last = " ".join(b.get("text", "") for b in last if isinstance(b, dict))
        system = json.dumps(body.get("system") or "", ensure_ascii=False)
        text = json.dumps({"rows": ROWS}, ensure_ascii=False) if '\\"rows\\"' in system else reply_for(last)
        out = {"id": "msg_local", "type": "message", "role": "assistant", "model": body.get("model", "local"),
               "content": [{"type": "text", "text": text}], "stop_reason": "end_turn",
               "usage": {"input_tokens": 100, "output_tokens": 40}}
        data = json.dumps(out, ensure_ascii=False).encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)
    def log_message(self, *a):
        pass

HTTPServer(("127.0.0.1", 8099), H).serve_forever()
