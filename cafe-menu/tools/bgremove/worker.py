#!/usr/bin/env python3
"""Background removal worker for the cafe menu platform.

Runs an ONNX salient-object model on CPU and returns an 8-bit mask (white =
keep) of the same size as the input image.  Two ways to use it:

  one-off:  worker.py --model isnet-general-use --models-dir DIR --in a.jpg --out mask.png
  service:  worker.py --serve --port 8765 --models-dir DIR --model isnet-general-use

The service listens on 127.0.0.1 only.  Endpoints:
  GET  /health             -> {"ok": true, "model": default, "loaded": model in memory or null,
                               "installed": [models whose file is present]}
  POST /mask               body = image bytes  -> image/png (L mode mask)
                           X-Model: name picks an installed model (default otherwise)
Environment: BGREMOVE_TOKEN (required X-Token), BGREMOVE_PRELOAD=0 (load the model on the first
request), BGREMOVE_IDLE=600 (free the model after that many seconds without requests).
Only onnxruntime, numpy and Pillow are needed.
"""
import argparse
import io
import json
import os
import sys
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

import numpy as np
from PIL import Image, ImageFilter, ImageOps

MODELS = {
    # name: (file, input size, mean, std, activation)
    "isnet-general-use": ("isnet-general-use.onnx", 1024, (0.485, 0.456, 0.406), (1.0, 1.0, 1.0), None),
    "birefnet-general-lite": ("BiRefNet-general-bb_swin_v1_tiny-epoch_232.onnx", 1024,
                              (0.485, 0.456, 0.406), (0.229, 0.224, 0.225), "sigmoid"),
    "u2net": ("u2net.onnx", 320, (0.485, 0.456, 0.406), (0.229, 0.224, 0.225), None),
    "silueta": ("silueta.onnx", 320, (0.485, 0.456, 0.406), (0.229, 0.224, 0.225), None),
    "u2netp": ("u2netp.onnx", 320, (0.485, 0.456, 0.406), (0.229, 0.224, 0.225), None),
}
MAX_SIDE = 4096          # larger uploads are reduced before anything else
MAX_BODY = 30 * 1024 * 1024


class Remover:
    """Keeps one model in memory; a request may ask for any installed model (the previous one is freed)."""

    def __init__(self, models_dir, name, threads=0):
        if name not in MODELS:
            raise ValueError("unknown model: %s" % name)
        self.models_dir = models_dir
        self.name = name            # default model
        self.threads = threads
        self.session = None
        self.loaded = None          # model now in memory
        self.used = 0.0             # time of the last request
        self.lock = threading.Lock()

    def path(self, name=None):
        return os.path.join(self.models_dir, MODELS[name or self.name][0])

    def installed(self):
        return [n for n in sorted(MODELS) if os.path.isfile(self.path(n))]

    def pick(self, name):
        """The model asked for when it is installed, otherwise the default one."""
        if name and name in MODELS and os.path.isfile(self.path(name)):
            return name
        return self.name

    def _session(self, name):
        # called with self.lock held
        if self.session is None or self.loaded != name:
            self.session = None     # free the old model before loading another
            self.loaded = None
            import onnxruntime as ort
            opts = ort.SessionOptions()
            if self.threads:
                opts.intra_op_num_threads = self.threads
            opts.inter_op_num_threads = 1
            opts.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
            self.session = ort.InferenceSession(self.path(name), sess_options=opts,
                                                providers=["CPUExecutionProvider"])
            self.loaded = name
        return self.session

    def load(self):
        with self.lock:
            self.used = time.time()
            return self._session(self.name)

    def unload_idle(self, idle):
        """Free the model when no request came for `idle` seconds (memory goes back to the server)."""
        with self.lock:
            if self.session is not None and time.time() - self.used > idle:
                self.session = None
                self.loaded = None
                return True
        return False

    def mask(self, img, name=None):
        """img: PIL image in any mode. Returns an L-mode mask, same size."""
        return self.mask_with(img, name)[0]

    def mask_with(self, img, name=None):
        """Returns (mask, model used)."""
        name = self.pick(name)
        _, size, mean, std, act = MODELS[name]
        img = ImageOps.exif_transpose(img)
        if img.mode in ("RGBA", "LA") or (img.mode == "P" and "transparency" in img.info):
            rgba = img.convert("RGBA")
            base = Image.new("RGB", rgba.size, (255, 255, 255))
            base.paste(rgba, mask=rgba.split()[3])
            img = base
        else:
            img = img.convert("RGB")
        w, h = img.size
        small = img.resize((size, size), Image.LANCZOS)
        a = np.asarray(small).astype(np.float32)
        a = a / max(float(a.max()), 1e-6)
        a = (a - np.array(mean, dtype=np.float32)) / np.array(std, dtype=np.float32)
        a = a.transpose(2, 0, 1)[None].astype(np.float32)
        with self.lock:
            sess = self._session(name)
            out = sess.run(None, {sess.get_inputs()[0].name: a})[0]
            self.used = time.time()
        pred = out[0, 0].astype(np.float32)
        if act == "sigmoid":
            pred = 1.0 / (1.0 + np.exp(-pred))
        lo, hi = float(pred.min()), float(pred.max())
        pred = (pred - lo) / max(hi - lo, 1e-6)
        m = Image.fromarray(np.clip(pred * 255.0, 0, 255).astype(np.uint8), "L")
        return m.resize((w, h), Image.LANCZOS), name


def clean_mask(m, strength=1.0):
    """Remove faint haze and tiny islands while keeping soft edges."""
    a = np.asarray(m).astype(np.float32) / 255.0
    lo, hi = 0.08 * strength, 1.0 - 0.10 * strength
    a = np.clip((a - lo) / max(hi - lo, 1e-6), 0.0, 1.0)
    out = Image.fromarray((a * 255).astype(np.uint8), "L")
    out = out.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.MaxFilter(3))
    return out.filter(ImageFilter.GaussianBlur(0.6))


def open_image(data):
    img = Image.open(io.BytesIO(data))
    img.load()
    if max(img.size) > MAX_SIDE:
        img.thumbnail((MAX_SIDE, MAX_SIDE), Image.LANCZOS)
    return img


def png_bytes(m):
    buf = io.BytesIO()
    m.save(buf, "PNG", optimize=False, compress_level=6)
    return buf.getvalue()


def serve(remover, host, port, token):
    class Handler(BaseHTTPRequestHandler):
        server_version = "bgremove/1"

        def log_message(self, fmt, *args):
            sys.stderr.write("%s %s\n" % (time.strftime("%Y-%m-%d %H:%M:%S"), fmt % args))

        def _auth(self):
            return not token or self.headers.get("X-Token", "") == token

        def _json(self, code, obj):
            body = json.dumps(obj).encode()
            self.send_response(code)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def do_GET(self):
            if self.path.split("?")[0] != "/health":
                return self._json(404, {"ok": False, "error": "not found"})
            self._json(200, {"ok": True, "model": remover.name, "loaded": remover.loaded,
                             "installed": remover.installed(), "file": os.path.exists(remover.path())})

        def do_POST(self):
            if self.path.split("?")[0] != "/mask":
                return self._json(404, {"ok": False, "error": "not found"})
            if not self._auth():
                return self._json(403, {"ok": False, "error": "forbidden"})
            try:
                n = int(self.headers.get("Content-Length", "0"))
            except ValueError:
                n = 0
            if n <= 0 or n > MAX_BODY:
                return self._json(413, {"ok": False, "error": "bad size"})
            data = self.rfile.read(n)
            try:
                t = time.time()
                m, used = remover.mask_with(open_image(data), self.headers.get("X-Model", "").strip())
                if self.headers.get("X-Clean", "1") != "0":
                    m = clean_mask(m)
                body = png_bytes(m)
                self.send_response(200)
                self.send_header("Content-Type", "image/png")
                self.send_header("Content-Length", str(len(body)))
                self.send_header("X-Model", used)
                self.send_header("X-Took", "%.2f" % (time.time() - t))
                self.end_headers()
                self.wfile.write(body)
            except Exception as e:  # bad image or model failure
                self._json(422, {"ok": False, "error": str(e)[:200]})

    httpd = ThreadingHTTPServer((host, port), Handler)
    httpd.daemon_threads = True
    if os.environ.get("BGREMOVE_PRELOAD", "1") == "1":
        remover.load()
    idle = int(os.environ.get("BGREMOVE_IDLE", "0") or 0)
    if idle > 0:
        def sweep():
            while True:
                time.sleep(min(60, idle))
                if remover.unload_idle(idle):
                    import gc
                    gc.collect()
                    sys.stderr.write("model unloaded after %d s without requests\n" % idle)
        threading.Thread(target=sweep, daemon=True).start()
    sys.stderr.write("bgremove listening on %s:%d model=%s\n" % (host, port, remover.name))
    httpd.serve_forever()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--models-dir", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), "models"))
    ap.add_argument("--model", default="isnet-general-use", choices=sorted(MODELS))
    ap.add_argument("--threads", type=int, default=0)
    ap.add_argument("--serve", action="store_true")
    ap.add_argument("--host", default="127.0.0.1")
    ap.add_argument("--port", type=int, default=8765)
    ap.add_argument("--token", default=os.environ.get("BGREMOVE_TOKEN", ""))
    ap.add_argument("--in", dest="inp")
    ap.add_argument("--out")
    ap.add_argument("--raw", action="store_true", help="skip mask clean-up")
    args = ap.parse_args()
    r = Remover(args.models_dir, args.model, args.threads)
    if args.serve:
        if args.host not in ("127.0.0.1", "::1", "localhost"):
            sys.exit("refusing to listen on a public address")
        serve(r, args.host, args.port, args.token)
        return
    if not args.inp or not args.out:
        ap.error("--in and --out are required unless --serve is given")
    with open(args.inp, "rb") as f:
        m = r.mask(open_image(f.read()))
    if not args.raw:
        m = clean_mask(m)
    m.save(args.out, "PNG")


if __name__ == "__main__":
    main()
