"""Renders a final image from orig.jpg + mask.png + edit settings (same model as the dashboard editor)."""
import sys, os, json, math
import numpy as np
from PIL import Image, ImageFilter, ImageDraw

CUT = '.'  # folder with one sub-folder per photo; set by the caller

def adjust(rgb, adj):
    """rgb float32 HxWx3 in 0..255. Same formulas as panel/editor.js."""
    e = adj.get('exposure', 0); b = adj.get('brightness', 0); c = adj.get('contrast', 0)
    s = adj.get('saturation', 0); w = adj.get('warmth', 0)
    if e: rgb = rgb * (2 ** (e / 100.0))
    if b: rgb = rgb + b * 0.6
    if c:
        cc = c * 1.28
        f = (259 * (cc + 255)) / (255 * (259 - cc))
        rgb = f * (rgb - 128) + 128
    if s:
        lum = (0.2126 * rgb[..., 0] + 0.7152 * rgb[..., 1] + 0.0722 * rgb[..., 2])[..., None]
        rgb = lum + (rgb - lum) * (1 + s / 100.0)
    if w:
        rgb[..., 0] += w * 0.25; rgb[..., 2] -= w * 0.25
    return np.clip(rgb, 0, 255)

def sharpen(img, amount):
    if amount <= 0: return img
    k = amount / 100.0
    blur = img.filter(ImageFilter.GaussianBlur(1.2))
    a = np.asarray(img, dtype=np.float32); bl = np.asarray(blur, dtype=np.float32)
    return Image.fromarray(np.clip(a + (a - bl) * k * 1.5, 0, 255).astype(np.uint8))

def render(name, edit, size=1200):
    d = CUT + '/' + name
    src = Image.open(d + '/orig.jpg').convert('RGB')
    W, H = src.size
    cr = edit['crop']
    side = min(W, H) / cr['zoom']
    cx, cy = cr['x'] * W, cr['y'] * H
    box = (cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2)
    rgba = src.convert('RGBA')
    if edit.get('cutout'):
        m = Image.open(d + '/mask.png').convert('L').resize((W, H), Image.BILINEAR)
        rgba.putalpha(m)
    # transform: output pixel -> source (supports areas outside the image)
    sc = side / size
    out = rgba.transform((size, size), Image.AFFINE, (sc, 0, box[0], 0, sc, box[1]), resample=Image.BICUBIC, fillcolor=(0, 0, 0, 0))
    out = sharpen(out.convert('RGB'), edit['adjust'].get('sharpness', 0)).convert('RGBA') if edit['adjust'].get('sharpness', 0) > 0 else out
    if edit.get('cutout'):
        alpha = rgba.transform((size, size), Image.AFFINE, (sc, 0, box[0], 0, sc, box[1]), resample=Image.BICUBIC, fillcolor=(0, 0, 0, 0)).getchannel('A')
        out.putalpha(alpha)
    arr = np.asarray(out, dtype=np.float32)
    rgb = adjust(arr[..., :3].copy(), edit['adjust'])
    a = arr[..., 3]
    if edit.get('shape') == 'circle':
        yy, xx = np.mgrid[0:size, 0:size]
        r = np.hypot(xx - size / 2 + .5, yy - size / 2 + .5)
        a = a * np.clip(size / 2 - r, 0, 1)
    res = np.dstack([rgb, a]).astype(np.uint8)
    return Image.fromarray(res, 'RGBA')
