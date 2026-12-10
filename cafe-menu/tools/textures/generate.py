#!/usr/bin/env python3
"""Generates the table tops and backdrop textures used by the menu themes.

    python3 generate.py OUTPUT_DIR

Tables are round, baked with an alpha edge and a soft bevel.  Backdrops are
neutral grey so the page can tint them with any theme colour (CSS blend).
Deterministic: every run gives the same files.
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = sys.argv[1] if len(sys.argv) > 1 else "."
os.makedirs(OUT, exist_ok=True)


def noise(h, w, cells_y, cells_x, rng):
    """Smooth value noise in [0,1] (bicubic upsampled random grid)."""
    g = rng.random((max(2, cells_y), max(2, cells_x))).astype(np.float32)
    im = Image.fromarray((g * 255).astype(np.uint8), "L").resize((w, h), Image.BICUBIC)
    return np.asarray(im).astype(np.float32) / 255.0


def fbm(h, w, base, octaves, rng, aspect=(1, 1), gain=0.5):
    total = np.zeros((h, w), np.float32)
    amp, norm = 1.0, 0.0
    for o in range(octaves):
        cy = int(base * (2 ** o) * aspect[0])
        cx = int(base * (2 ** o) * aspect[1])
        total += amp * noise(h, w, cy, cx, rng)
        norm += amp
        amp *= gain
    return total / norm


def lerp_colors(t, stops):
    """t in [0,1] -> RGB using a list of (pos, (r,g,b))."""
    t = np.clip(t, 0, 1)
    out = np.zeros(t.shape + (3,), np.float32)
    for (p0, c0), (p1, c1) in zip(stops[:-1], stops[1:]):
        m = (t >= p0) & (t <= p1)
        k = ((t - p0) / max(p1 - p0, 1e-6))[m][:, None]
        out[m] = np.array(c0, np.float32) * (1 - k) + np.array(c1, np.float32) * k
    return out


def round_table(rgb, name, rim=(0.0, 0.0, 0.0), size=None):
    """Cut a disc, add bevel light/shadow and a soft centre sheen."""
    h, w, _ = rgb.shape
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    cx, cy, r = (w - 1) / 2, (h - 1) / 2, min(w, h) / 2 - 2
    dx, dy = (xx - cx) / r, (yy - cy) / r
    d = np.sqrt(dx * dx + dy * dy)
    # broad sheen and vignette
    sheen = np.clip(1 - np.sqrt((dx + 0.35) ** 2 + (dy + 0.45) ** 2) / 1.3, 0, 1) ** 2
    rgb = rgb * (0.88 + 0.12 * (1 - d ** 2).clip(0, 1))[..., None] + 255 * 0.07 * sheen[..., None]
    # bevel: last 1.6% of radius, lit from top-left
    edge = np.clip((d - 0.984) / 0.016, 0, 1)
    light = (-dx - dy) / np.sqrt(2)
    rgb = rgb * (1 - 0.45 * edge[..., None]) + (255 * 0.22 * edge * np.clip(light, 0, 1))[..., None]
    inner = np.clip(1 - abs(d - 0.978) / 0.006, 0, 1)
    rgb = rgb + (255 * 0.10 * inner * np.clip(light, 0, 1))[..., None] - (255 * 0.05 * inner * np.clip(-light, 0, 1))[..., None]
    alpha = np.clip((1 - d) * r + 0.5, 0, 1)
    img = np.dstack([np.clip(rgb, 0, 255), alpha * 255]).astype(np.uint8)
    im = Image.fromarray(img, "RGBA")
    if size:
        im = im.resize((size, size), Image.LANCZOS)
    im.save(os.path.join(OUT, f"table-{name}.webp"), "WEBP", quality=84, method=6)
    return im


def wood(name, stops, seed, planks=6, size=1800, rings=0.22, seams=0.28):
    """Quarter/flat-sawn boards: long fibre streaks, soft cathedral arches."""
    rng = np.random.default_rng(seed)
    S = size
    yy, xx = np.mgrid[0:S, 0:S].astype(np.float32) / S
    edges = np.linspace(0, 1, planks + 1)
    jitter = rng.uniform(-0.22, 0.22, planks + 1) / planks
    jitter[0] = jitter[-1] = 0
    edges = edges + jitter
    warp = fbm(S, S, 2, 5, rng, aspect=(0.5, 1.6))
    band = np.zeros((S, S), np.float32)
    tone = np.zeros((S, S), np.float32)
    for i in range(planks):
        m = (xx >= edges[i]) & (xx < edges[i + 1])
        cx = rng.uniform(edges[i], edges[i + 1])
        cy = rng.uniform(-1.2, 2.2)
        f = rng.uniform(9, 15)
        r = np.sqrt(((xx - cx) * 2.4) ** 2 + ((yy - cy) * 0.16) ** 2) * f + warp * 2.4 + rng.uniform(0, 1)
        g = r - np.floor(r)
        early = np.clip(g / 0.18, 0, 1) * np.clip((1 - g) / 0.55, 0, 1)
        band[m] = early[m]
        tone[m] = rng.uniform(-0.06, 0.06)
    streak = (0.55 * fbm(S, S, 3, 5, rng, aspect=(0.05, 22), gain=0.62)
              + 0.45 * fbm(S, S, 8, 3, rng, aspect=(0.08, 40)))
    pores = fbm(S, S, 30, 2, rng, aspect=(0.1, 9))
    large = fbm(S, S, 2, 3, rng)
    t = 0.50 * streak + rings * band + 0.10 * pores + 0.22 * (large - 0.5) + tone
    t = (t - np.percentile(t, 1)) / (np.percentile(t, 99) - np.percentile(t, 1))
    rgb = lerp_colors(t, stops)
    seam = np.zeros((S, S), np.float32)
    for e in edges[1:-1]:
        seam = np.maximum(seam, np.clip(1 - np.abs(xx - e) * S / 1.4, 0, 1))
    rgb *= (1 - seams * seam)[..., None]
    return round_table(rgb, name, size=1600)


def marble(name, base, vein, seed, dark=False, size=1800):
    rng = np.random.default_rng(seed)
    S = size
    yy, xx = np.mgrid[0:S, 0:S].astype(np.float32) / S
    turb = fbm(S, S, 3, 6, rng)
    v1 = np.abs(np.sin((xx * 1.2 + yy * 2.1) * 6.283 * 1.4 + turb * 9.0))
    v2 = np.abs(np.sin((xx * -1.7 + yy * 0.8) * 6.283 * 0.9 + fbm(S, S, 4, 6, rng) * 7.0))
    veins = np.exp(-v1 * 16) * 0.95 + np.exp(-v2 * 28) * 0.55
    cloud = fbm(S, S, 2, 5, rng)
    base = np.array(base, np.float32); vein = np.array(vein, np.float32)
    rgb = base * (0.94 + 0.10 * cloud[..., None])
    k = np.clip(veins, 0, 1)[..., None] * (0.85 if dark else 0.75)
    rgb = rgb * (1 - k) + vein * k
    rgb += (fbm(S, S, 60, 2, rng)[..., None] - 0.5) * (14 if dark else 10)
    return round_table(rgb, name, size=1600)


def slate(seed, size=1800):
    rng = np.random.default_rng(seed)
    S = size
    m = fbm(S, S, 2, 6, rng)
    layers = fbm(S, S, 4, 4, rng, aspect=(6, 0.3))
    grain = fbm(S, S, 90, 2, rng)
    t = 0.55 * m + 0.25 * layers + 0.2 * grain
    rgb = lerp_colors((t - t.min()) / (t.max() - t.min()),
                      [(0, (34, 37, 42)), (0.5, (52, 56, 63)), (1, (78, 83, 91))])
    return round_table(rgb, "slate", size=1600)


def terrazzo(seed, size=1800):
    rng = np.random.default_rng(seed)
    S = size * 2
    im = Image.new("RGB", (S, S), (233, 227, 216))
    d = ImageDraw.Draw(im)
    palette = [(190, 104, 74), (120, 120, 116), (40, 40, 40), (160, 170, 150), (214, 196, 170), (250, 248, 242)]
    for _ in range(2600):
        cx, cy = rng.uniform(0, S, 2)
        r = rng.choice([rng.uniform(6, 16), rng.uniform(16, 38)], p=[0.75, 0.25])
        n = rng.integers(5, 9)
        ang = np.sort(rng.uniform(0, 6.283, n))
        rad = r * rng.uniform(0.6, 1.0, n)
        pts = [(cx + rr * np.cos(a), cy + rr * np.sin(a)) for a, rr in zip(ang, rad)]
        d.polygon(pts, fill=tuple(int(c) for c in palette[rng.integers(0, len(palette))]))
    im = im.resize((size, size), Image.LANCZOS)
    rgb = np.asarray(im).astype(np.float32)
    rgb += (fbm(size, size, 120, 2, rng)[..., None] - 0.5) * 18
    return round_table(rgb, "terrazzo", size=1600)


def backdrop(name, kind, seed, w=1920, h=1280):
    rng = np.random.default_rng(seed)
    if kind == "linen":
        yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
        u, v = xx / w, yy / w
        warp = fbm(h, w, 2, 4, rng) - 0.5
        hgt = (fbm(h, w, 1, 4, rng, gain=0.45) - 0.5) * 0.6
        for _ in range(22):
            th = rng.uniform(0, np.pi)
            c = rng.uniform(-0.2, 1.4)
            wd = rng.uniform(0.018, 0.07)
            a = rng.uniform(0.25, 1.0) * rng.choice([-1, 1])
            curv = rng.uniform(-0.6, 0.6)
            d = u * np.cos(th) + v * np.sin(th) - c + warp * 0.12 + curv * (u * np.sin(th) - v * np.cos(th)) ** 2
            hgt += a * np.exp(-(d / wd) ** 2)
        hgt = Image.fromarray(((hgt - hgt.min()) / (np.ptp(hgt) + 1e-6) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(6))
        hgt = np.asarray(hgt).astype(np.float32) / 255.0
        gy, gx = np.gradient(hgt * 120)
        shade = np.tanh(-(gx * 0.8 + gy * 0.6) * 0.9) * 0.5
        weave = (np.sin(xx * np.pi / 1.5) * np.sin(yy * np.pi / 1.5)) * 0.5
        slub = (fbm(h, w, 16, 2, rng, aspect=(6, 0.25)) - 0.5) + (fbm(h, w, 16, 2, rng, aspect=(0.25, 6)) - 0.5)
        grain = fbm(h, w, 160, 1, rng) - 0.5
        t = 0.5 + shade * 0.85 + (hgt - 0.5) * 0.3 + weave * 0.035 + slub * 0.05 + grain * 0.05
    elif kind == "paper":
        fib = fbm(h, w, 30, 3, rng, aspect=(1, 3))
        t = 0.5 + (fbm(h, w, 2, 4, rng) - 0.5) * 0.16 + (fib - 0.5) * 0.10 + (fbm(h, w, 200, 1, rng) - 0.5) * 0.08
    elif kind == "concrete":
        t = 0.5 + (fbm(h, w, 3, 6, rng) - 0.5) * 0.35 + (fbm(h, w, 150, 2, rng) - 0.5) * 0.18
    else:  # velvet: very soft light falloff only
        t = 0.5 + (fbm(h, w, 2, 3, rng) - 0.5) * 0.25
    g = np.clip(t, 0, 1)
    Image.fromarray((g * 255).astype(np.uint8), "L").save(os.path.join(OUT, f"bg-{name}.webp"), "WEBP", quality=80, method=6)


if __name__ == "__main__":
    wood("walnut", [(0, (52, 31, 20)), (0.45, (84, 52, 33)), (0.8, (112, 73, 47)), (1, (140, 96, 64))], 7, rings=0.16)
    wood("espresso", [(0, (30, 19, 14)), (0.5, (52, 33, 23)), (1, (86, 57, 38))], 11)
    wood("oak", [(0, (150, 108, 66)), (0.5, (190, 146, 98)), (1, (222, 184, 136))], 21, planks=6)
    wood("ash", [(0, (196, 172, 140)), (0.5, (222, 204, 176)), (1, (240, 228, 208))], 31, planks=6, seams=0.2)
    marble("marble", (238, 236, 232), (120, 118, 116), 41)
    marble("marble-dark", (24, 24, 26), (196, 176, 132), 43, dark=True)
    slate(51)
    terrazzo(61)
    backdrop("linen", "linen", 71)
    backdrop("paper", "paper", 72)
    backdrop("concrete", "concrete", 73)
    backdrop("velvet", "velvet", 74)
    for f in sorted(os.listdir(OUT)):
        print(f, os.path.getsize(os.path.join(OUT, f)) // 1024, "KB")
