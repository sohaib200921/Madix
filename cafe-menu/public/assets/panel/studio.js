// Image studio: pick a photo (phone camera or gallery), keep or remove its background, crop, straighten,
// enhance and touch up the cut-out edges. Sends the final image, the original and the mask to the server.
// The crop model is shared with tools/demo/render.py:
//   crop = {x, y, zoom, rotate}: x, y = centre of the crop in the source (0..1); zoom = fit size / crop size.
export function installStudio(app, Vue, L) {
  const { ref, reactive, computed, watch, onMounted, onBeforeUnmount, nextTick, markRaw } = Vue;

  const MAX_SRC = 2400;
  const MAX_LOGO = 1600; // logos are drawn small; a smaller source keeps the colour key quick on phones
  const OUT = 1200;
  const ADJ_KEYS = ['exposure', 'brightness', 'contrast', 'saturation', 'warmth', 'sharpness'];
  const ADJ_LABEL = { exposure: 'الإضاءة', brightness: 'السطوع', contrast: 'التباين', saturation: 'التشبع', warmth: 'الدفء', sharpness: 'الحدّة' };
  const emptyAdjust = () => ({ exposure: 0, brightness: 0, contrast: 0, saturation: 0, warmth: 0, sharpness: 0 });

  /* ------------------------------------------------------------ canvas helpers */
  const canvas = (w, h) => { const c = document.createElement('canvas'); c.width = Math.max(1, Math.round(w)); c.height = Math.max(1, Math.round(h)); return c; };
  function loadImg(src) {
    return new Promise((res, rej) => {
      const im = new Image();
      im.decoding = 'async';
      im.onload = () => res(im);
      im.onerror = () => rej(new Error('img'));
      im.src = src;
    });
  }
  async function fileImg(file) {
    const url = URL.createObjectURL(file);
    try { return await loadImg(url); } finally { setTimeout(() => URL.revokeObjectURL(url), 1000); }
  }
  function toCanvas(img, max) {
    const w = img.naturalWidth || img.width;
    const h = img.naturalHeight || img.height;
    const s = Math.min(1, max / Math.max(w, h));
    const c = canvas(w * s, h * s);
    const x = c.getContext('2d');
    x.imageSmoothingQuality = 'high';
    x.drawImage(img, 0, 0, c.width, c.height);
    return c;
  }
  function rotate90(src) {
    const c = canvas(src.height, src.width);
    const x = c.getContext('2d');
    x.translate(c.width, 0);
    x.rotate(Math.PI / 2);
    x.drawImage(src, 0, 0);
    return c;
  }
  // grey mask image (white = keep) -> canvas whose alpha is the mask
  function alphaMask(img, W, H) {
    const c = canvas(W, H);
    const x = c.getContext('2d', { willReadFrequently: true });
    x.imageSmoothingQuality = 'high';
    x.drawImage(img, 0, 0, W, H);
    const id = x.getImageData(0, 0, W, H);
    const d = id.data;
    for (let p = 0; p < d.length; p += 4) { d[p + 3] = d[p]; d[p] = d[p + 1] = d[p + 2] = 0; }
    x.putImageData(id, 0, 0);
    return c;
  }
  function greyFromAlpha(mask) {
    const c = canvas(mask.width, mask.height);
    const x = c.getContext('2d', { willReadFrequently: true });
    x.drawImage(mask, 0, 0);
    const id = x.getImageData(0, 0, c.width, c.height);
    const d = id.data;
    for (let p = 0; p < d.length; p += 4) { const a = d[p + 3]; d[p] = d[p + 1] = d[p + 2] = a; d[p + 3] = 255; }
    x.putImageData(id, 0, 0);
    return c;
  }
  const blob = (c, type, q) => new Promise((res) => c.toBlob((b) => res(b), type, q));
  async function encode(c, alpha) {
    const w = await blob(c, 'image/webp', 0.93);
    if (w && w.type === 'image/webp') return [w, 'final.webp'];
    return alpha ? [await blob(c, 'image/png'), 'final.png'] : [await blob(c, 'image/jpeg', 0.93), 'final.jpg'];
  }

  // Gaussian kernel (sigma 1.2), same as the demo renderer
  const KERNEL = (() => { const k = []; let s = 0; for (let i = -3; i <= 3; i++) { const v = Math.exp(-(i * i) / (2 * 1.44)); k.push(v); s += v; } return k.map((v) => v / s); })();
  function sharpen(d, w, h, amount) {
    if (amount <= 0) return;
    const k = (amount / 100) * 1.5;
    const n = w * h;
    const tmp = new Float32Array(n * 3);
    const bl = new Float32Array(n * 3);
    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        let r = 0; let g = 0; let b = 0;
        for (let i = -3; i <= 3; i++) {
          const xx = x + i < 0 ? 0 : x + i >= w ? w - 1 : x + i;
          const p = (y * w + xx) * 4;
          const kv = KERNEL[i + 3];
          r += d[p] * kv; g += d[p + 1] * kv; b += d[p + 2] * kv;
        }
        const q = (y * w + x) * 3;
        tmp[q] = r; tmp[q + 1] = g; tmp[q + 2] = b;
      }
    }
    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        let r = 0; let g = 0; let b = 0;
        for (let i = -3; i <= 3; i++) {
          const yy = y + i < 0 ? 0 : y + i >= h ? h - 1 : y + i;
          const q = (yy * w + x) * 3;
          const kv = KERNEL[i + 3];
          r += tmp[q] * kv; g += tmp[q + 1] * kv; b += tmp[q + 2] * kv;
        }
        const q = (y * w + x) * 3;
        bl[q] = r; bl[q + 1] = g; bl[q + 2] = b;
      }
    }
    for (let i = 0, p = 0; i < n; i++, p += 4) {
      const q = i * 3;
      d[p] = d[p] + (d[p] - bl[q]) * k;
      d[p + 1] = d[p + 1] + (d[p + 1] - bl[q + 1]) * k;
      d[p + 2] = d[p + 2] + (d[p + 2] - bl[q + 2]) * k;
    }
  }
  function adjustPixels(d, a) {
    const e = a.exposure; const b = a.brightness; const c = a.contrast; const s = a.saturation; const w = a.warmth;
    if (!e && !b && !c && !s && !w) return;
    const em = Math.pow(2, e / 100); const bb = b * 0.6;
    const cc = c * 1.28; const f = (259 * (cc + 255)) / (255 * (259 - cc));
    const sf = 1 + s / 100; const ww = w * 0.25;
    for (let p = 0; p < d.length; p += 4) {
      let r = d[p]; let g = d[p + 1]; let bl = d[p + 2];
      if (e) { r *= em; g *= em; bl *= em; }
      if (b) { r += bb; g += bb; bl += bb; }
      if (c) { r = f * (r - 128) + 128; g = f * (g - 128) + 128; bl = f * (bl - 128) + 128; }
      if (s) { const l = 0.2126 * r + 0.7152 * g + 0.0722 * bl; r = l + (r - l) * sf; g = l + (g - l) * sf; bl = l + (bl - l) * sf; }
      if (w) { r += ww; bl -= ww; }
      d[p] = r; d[p + 1] = g; d[p + 2] = bl;
    }
  }

  /* ------------------------------------------------------------ logo background */
  const hexRgb = (h) => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const rgbHex = (r, g, b) => '#' + [r, g, b].map((v) => Math.max(0, Math.min(255, Math.round(v))).toString(16).padStart(2, '0')).join('');
  // colour difference 0..1 (weighted RGB, close to how the eye sees it)
  function colorDist(r1, g1, b1, r2, g2, b2) {
    const rm = (r1 + r2) / 2; const dr = r1 - r2; const dg = g1 - g2; const db = b1 - b2;
    return Math.sqrt((2 + rm / 256) * dr * dr + 4 * dg * dg + (2 + (255 - rm) / 256) * db * db) / 764.83;
  }
  // does the picture have transparent parts (a PNG logo)?
  function hasAlpha(c) {
    const s = Math.min(1, 400 / Math.max(c.width, c.height));
    const t = canvas(c.width * s, c.height * s);
    const x = t.getContext('2d', { willReadFrequently: true });
    x.drawImage(c, 0, 0, t.width, t.height);
    const d = x.getImageData(0, 0, t.width, t.height).data;
    let n = 0;
    for (let p = 3; p < d.length; p += 4) if (d[p] < 250 && ++n > 24) return true;
    return false;
  }
  // the colour around the edge of the picture (the logo's background), and how much of the edge has it
  function borderColor(c) {
    const s = Math.min(1, 600 / Math.max(c.width, c.height));
    const w = Math.max(2, Math.round(c.width * s)); const h = Math.max(2, Math.round(c.height * s));
    const t = canvas(w, h);
    const x = t.getContext('2d', { willReadFrequently: true });
    x.drawImage(c, 0, 0, w, h);
    const d = x.getImageData(0, 0, w, h).data;
    const px = [];
    for (let i = 0; i < w; i++) px.push(i, (h - 1) * w + i);
    for (let j = 1; j < h - 1; j++) px.push(j * w, j * w + w - 1);
    const buckets = new Map();
    for (const i of px) {
      const p = i * 4;
      if (d[p + 3] < 200) continue;
      const k = ((d[p] >> 4) << 8) | ((d[p + 1] >> 4) << 4) | (d[p + 2] >> 4);
      buckets.set(k, (buckets.get(k) || 0) + 1);
    }
    let bestK = -1; let bestN = 0;
    for (const [k, n] of buckets) if (n > bestN) { bestN = n; bestK = k; }
    if (bestK < 0) return { hex: '#ffffff', share: 0 };
    const cr = ((bestK >> 8) & 15) * 16 + 8; const cg = ((bestK >> 4) & 15) * 16 + 8; const cb = (bestK & 15) * 16 + 8;
    let n = 0; let sr = 0; let sg = 0; let sb = 0;
    for (const i of px) {
      const p = i * 4;
      if (d[p + 3] < 200 || colorDist(d[p], d[p + 1], d[p + 2], cr, cg, cb) > 0.09) continue;
      n++; sr += d[p]; sg += d[p + 1]; sb += d[p + 2];
    }
    return n ? { hex: rgbHex(sr / n, sg / n, sb / n), share: n / px.length } : { hex: rgbHex(cr, cg, cb), share: 0 };
  }
  // transparency mask (alpha channel) that removes one background colour.
  // all = false: only the background connected to the picture's edge; true: that colour inside the logo too.
  // Edge pixels next to the background get a partial alpha (colour-to-alpha), so the logo keeps smooth edges
  // without a light or dark fringe; the colour itself is taken out of those pixels in render().
  function keyMask(src, key) {
    const W = src.width; const H = src.height; const n = W * H;
    const d = src.getContext('2d', { willReadFrequently: true }).getImageData(0, 0, W, H).data;
    const [br, bgc, bb] = hexRgb(key.bg);
    const t0 = 0.015 + (key.tol / 100) * 0.4;
    const bg = new Uint8Array(n); // 1 = background colour
    for (let i = 0, p = 0; i < n; i++, p += 4) {
      if (d[p + 3] < 8 || colorDist(d[p], d[p + 1], d[p + 2], br, bgc, bb) < t0) bg[i] = 1;
    }
    if (!key.all) {
      // keep only the background reachable from the edge
      const seen = new Uint8Array(n);
      const q = new Int32Array(n);
      let head = 0; let tail = 0;
      const push = (i) => { if (bg[i] && !seen[i]) { seen[i] = 1; q[tail++] = i; } };
      for (let x = 0; x < W; x++) { push(x); push((H - 1) * W + x); }
      for (let y = 0; y < H; y++) { push(y * W); push(y * W + W - 1); }
      while (head < tail) {
        const i = q[head++]; const x = i % W;
        if (x > 0) push(i - 1);
        if (x < W - 1) push(i + 1);
        if (i >= W) push(i - W);
        if (i < n - W) push(i + W);
      }
      for (let i = 0; i < n; i++) bg[i] = seen[i];
    }
    // pixels within 2 px of the background: the logo's anti-aliased edge
    let near = bg;
    for (let pass = 0; pass < 2; pass++) {
      const nx = new Uint8Array(n);
      for (let y = 0; y < H; y++) {
        const row = y * W;
        for (let x = 0; x < W; x++) {
          const i = row + x;
          nx[i] = near[i] || (x > 0 && near[i - 1]) || (x < W - 1 && near[i + 1]) || (y > 0 && near[i - W]) || (y < H - 1 && near[i + W]) ? 1 : 0;
        }
      }
      near = nx;
    }
    const ch = (p, q) => (p > q ? (p - q) / (255 - q || 1) : p < q ? (q - p) / (q || 1) : 0);
    const out = canvas(W, H);
    const ox = out.getContext('2d');
    const id = ox.createImageData(W, H);
    const m = id.data;
    for (let i = 0, p = 0; i < n; i++, p += 4) {
      let a = 255;
      if (bg[i]) a = 0;
      else if (near[i]) a = Math.round(Math.min(1, Math.max(ch(d[p], br), ch(d[p + 1], bgc), ch(d[p + 2], bb)) * 1.08) * 255);
      m[p + 3] = Math.min(a, d[p + 3]);
    }
    ox.putImageData(id, 0, 0);
    return out;
  }
  // takes the removed background colour out of semi-transparent edge pixels: P = a·F + (1 − a)·B  →  F
  function unmix(d, ma, b) {
    for (let p = 0; p < d.length; p += 4) {
      const a = ma[p + 3];
      if (a === 0 || a === 255) continue;
      const f = a / 255;
      d[p] = (d[p] - (1 - f) * b[0]) / f;
      d[p + 1] = (d[p + 1] - (1 - f) * b[1]) / f;
      d[p + 2] = (d[p + 2] - (1 - f) * b[2]) / f;
    }
  }
  // mask that keeps the picture's own transparency (alpha channel only)
  function alphaOf(src) {
    const c = canvas(src.width, src.height);
    const x = c.getContext('2d');
    x.drawImage(src, 0, 0);
    x.globalCompositeOperation = 'source-in';
    x.fillStyle = '#000';
    x.fillRect(0, 0, c.width, c.height);
    return c;
  }
  // box around the visible part of a mask, in mask pixels (null when everything is transparent)
  function contentBox(mask) {
    const s = Math.min(1, 512 / Math.max(mask.width, mask.height));
    const w = Math.max(1, Math.round(mask.width * s)); const h = Math.max(1, Math.round(mask.height * s));
    const c = canvas(w, h);
    const x = c.getContext('2d', { willReadFrequently: true });
    x.drawImage(mask, 0, 0, w, h);
    const d = x.getImageData(0, 0, w, h).data;
    let x0 = w; let y0 = h; let x1 = -1; let y1 = -1;
    for (let yy = 0; yy < h; yy++) {
      for (let xx = 0; xx < w; xx++) {
        if (d[(yy * w + xx) * 4 + 3] > 24) { if (xx < x0) x0 = xx; if (xx > x1) x1 = xx; if (yy < y0) y0 = yy; if (yy > y1) y1 = yy; }
      }
    }
    if (x1 < 0) return null;
    return { x0: x0 / s, y0: y0 / s, x1: (x1 + 1) / s, y1: (y1 + 1) / s };
  }

  /* ------------------------------------------------------------ component */
  const Studio = {
    props: {
      cafeId: Number,
      kind: { type: String, default: 'item' }, // item | logo | cover
      media: { type: Object, default: null }, // re-edit an existing photo
      file: { type: Object, default: null }, // start from this File
      table: { type: String, default: '' }, // table texture shown behind cut-outs
    },
    emits: ['done', 'close'],
    setup(props, { emit }) {
      const isLogo = props.kind === 'logo';
      const st = reactive({
        step: 'pick', busy: '', progress: 0, tab: props.kind === 'cover' ? 'crop' : 'bg',
        cutout: false, shape: isLogo ? 'original' : props.kind === 'cover' ? 'original' : 'circle',
        crop: { x: 0.5, y: 0.5, zoom: 1, rotate: 0 }, flip: false, adjust: emptyAdjust(), shadow: true,
        brush: { mode: 'erase', size: 34 }, strokes: [], hasMask: false, srcChanged: false, dirty: false, W: 0, H: 0, err: '',
        // logos: how the background was removed (key = one colour, ai = the model, alpha = the file was already transparent),
        // the colour key, trimming to the visible part (ar = its proportions) and the stage background for checking
        method: 'key', key: { bg: '#ffffff', tol: 30, all: true }, keyShare: 1, srcAlpha: false, trim: true, ar: null,
        picking: false, view: 'checker',
      });
      const R = { src: null, baseMask: null, mask: null, work: null, workMask: null }; // canvases (not reactive)
      const stageEl = ref(null);
      const cv = ref(null);
      const fileEl = ref(null);
      const cursor = reactive({ show: false, x: 0, y: 0 });
      const bgOk = computed(() => L.store.bgAvailable);
      const canCut = computed(() => props.kind !== 'cover');
      const aspect = computed(() => {
        if (props.kind === 'cover') return 16 / 9;
        if (st.shape === 'original' && st.W) return isLogo && st.ar ? st.ar : st.W / st.H;
        return 1;
      });
      const minZoom = computed(() => (st.cutout || isLogo ? 0.5 : 1));
      const maxZoom = computed(() => (isLogo ? 12 : 6));
      const menuBg = computed(() => {
        const c = L.store.cafes && L.store.cafes[props.cafeId];
        return (c && c.theme_resolved && c.theme_resolved.colors && c.theme_resolved.colors.bg) || '#16120e';
      });
      // the logo shows through: a cut-out, or a file that was already transparent
      const seeThrough = computed(() => isLogo && st.cutout && st.hasMask);
      const title = computed(() => (props.kind === 'logo' ? 'الشعار' : props.kind === 'cover' ? 'صورة الغلاف' : 'صورة الصنف'));
      const shapes = computed(() => (props.kind === 'logo'
        ? [{ value: 'original', label: 'كما هو', icon: 'frame' }, { value: 'square', label: 'مربع', icon: 'square' }, { value: 'circle', label: 'دائري', icon: 'circle' }]
        : []));
      const tabs = computed(() => {
        const t = [];
        if (canCut.value) t.push({ id: 'bg', label: 'الخلفية', icon: 'layers' });
        t.push({ id: 'crop', label: 'القص', icon: 'crop' });
        t.push({ id: 'adjust', label: 'التحسين', icon: 'sun' });
        if (st.cutout && st.hasMask) t.push({ id: 'refine', label: 'الحواف', icon: 'brush' });
        return t;
      });
      const stageBg = computed(() => {
        if (props.kind === 'item') return { backgroundImage: `url("${props.table || L.boot.tex.table.walnut}")` };
        if (isLogo && st.view === 'menu') return { background: menuBg.value };
        return {};
      });

      /* ---------- geometry */
      function cropDims() {
        const W = st.W; const H = st.H; const ar = aspect.value;
        let lw; let lh;
        if (W / H > ar) { lh = H; lw = H * ar; } else { lw = W; lh = W / ar; }
        return { lw: lw / st.crop.zoom, lh: lh / st.crop.zoom };
      }
      function outSize(max) {
        const ar = aspect.value;
        return ar >= 1 ? { w: max, h: Math.round(max / ar) } : { w: Math.round(max * ar), h: max };
      }
      function xf(ow) {
        const { lw } = cropDims();
        return { cx: st.crop.x * st.W, cy: st.crop.y * st.H, sc: lw / ow, a: (st.crop.rotate * Math.PI) / 180 };
      }
      function drawXf(ctx, img, ow, oh) {
        const g = xf(ow);
        ctx.save();
        ctx.translate(ow / 2, oh / 2);
        if (st.flip) ctx.scale(-1, 1);
        ctx.rotate(g.a);
        ctx.scale(1 / g.sc, 1 / g.sc);
        ctx.translate(-g.cx, -g.cy);
        ctx.imageSmoothingQuality = 'high';
        ctx.drawImage(img, 0, 0);
        ctx.restore();
      }
      // output pixel -> source pixel
      function toSrc(ox, oy, ow, oh) {
        const g = xf(ow);
        let dx = ox - ow / 2; const dy = oy - oh / 2;
        if (st.flip) dx = -dx;
        const c = Math.cos(-g.a); const s = Math.sin(-g.a);
        return [g.cx + (dx * c - dy * s) * g.sc, g.cy + (dx * s + dy * c) * g.sc];
      }
      function clampCrop() {
        const c = st.crop;
        c.zoom = Math.min(maxZoom.value, Math.max(minZoom.value, c.zoom));
        if (!st.W) return;
        const { lw, lh } = cropDims();
        if (!st.cutout && !isLogo && !c.rotate) {
          const hx = Math.min(0.5, lw / st.W / 2); const hy = Math.min(0.5, lh / st.H / 2);
          c.x = Math.min(1 - hx, Math.max(hx, c.x));
          c.y = Math.min(1 - hy, Math.max(hy, c.y));
        } else {
          c.x = Math.min(1, Math.max(0, c.x));
          c.y = Math.min(1, Math.max(0, c.y));
        }
      }

      /* ---------- mask */
      function rebuildMask() {
        if (!R.baseMask) { R.mask = null; return; }
        const m = canvas(st.W, st.H);
        const x = m.getContext('2d');
        x.drawImage(R.baseMask, 0, 0);
        x.lineCap = 'round';
        x.lineJoin = 'round';
        for (const s of st.strokes) paintStroke(x, s);
        R.mask = m;
      }
      function paintStroke(x, s) {
        x.globalCompositeOperation = s.mode === 'erase' ? 'destination-out' : 'source-over';
        x.strokeStyle = '#000';
        x.fillStyle = '#000';
        x.lineWidth = s.r * 2;
        if (s.pts.length === 1) {
          x.beginPath(); x.arc(s.pts[0][0], s.pts[0][1], s.r, 0, Math.PI * 2); x.fill();
        } else {
          x.beginPath();
          x.moveTo(s.pts[0][0], s.pts[0][1]);
          for (let i = 1; i < s.pts.length; i++) x.lineTo(s.pts[i][0], s.pts[i][1]);
          x.stroke();
        }
        x.globalCompositeOperation = 'source-over';
      }

      /* ---------- rendering */
      // renders the edited image into a new canvas of the output size (or a preview size)
      function render(max, fast) {
        const { w, h } = outSize(max);
        const out = canvas(w, h);
        const ctx = out.getContext('2d', { willReadFrequently: true });
        drawXf(ctx, R.src, w, h);
        const id = ctx.getImageData(0, 0, w, h);
        const d = id.data;
        let ma = null;
        if (st.cutout && R.mask) {
          const mc = canvas(w, h);
          const mx = mc.getContext('2d', { willReadFrequently: true });
          drawXf(mx, R.mask, w, h);
          ma = mx.getImageData(0, 0, w, h).data;
        }
        // a removed background colour leaves no fringe on the logo's soft edge
        if (ma && isLogo && st.method === 'key') unmix(d, ma, hexRgb(st.key.bg));
        if (!fast) sharpen(d, w, h, st.adjust.sharpness);
        adjustPixels(d, st.adjust);
        const circle = st.shape === 'circle';
        const r0 = Math.min(w, h) / 2;
        for (let y = 0, p = 0; y < h; y++) {
          for (let x = 0; x < w; x++, p += 4) {
            let a = ma ? ma[p + 3] : d[p + 3];
            if (circle) {
              const rr = Math.hypot(x - w / 2 + 0.5, y - h / 2 + 0.5);
              const f = r0 - rr;
              a = f <= 0 ? 0 : f >= 1 ? a : a * f;
            }
            d[p + 3] = a;
          }
        }
        ctx.putImageData(id, 0, 0);
        return out;
      }
      let raf = 0;
      let idle = 0;
      function paint(fast = false) {
        cancelAnimationFrame(raf);
        raf = requestAnimationFrame(() => {
          const c = cv.value;
          if (!c || !R.src) return;
          const box = stageEl.value.getBoundingClientRect();
          const dpr = Math.min(2, window.devicePixelRatio || 1);
          const pw = Math.round(box.width * dpr); const ph = Math.round(box.height * dpr);
          if (c.width !== pw || c.height !== ph) { c.width = pw; c.height = ph; }
          const size = Math.min(fast ? 520 : 900, Math.max(pw, ph));
          const img = render(size, fast);
          const x = c.getContext('2d');
          x.clearRect(0, 0, pw, ph);
          x.save();
          if (props.kind === 'item' && st.cutout && st.shadow) {
            x.shadowColor = 'rgba(0,0,0,.5)';
            x.shadowBlur = pw * 0.05;
            x.shadowOffsetX = pw * 0.03;
            x.shadowOffsetY = pw * 0.05;
          }
          x.drawImage(img, 0, 0, pw, ph);
          x.restore();
          if (props.kind === 'item' && !st.cutout) {
            // the menu shows photos as round plates with a light rim
            x.beginPath();
            x.arc(pw / 2, ph / 2, pw / 2 - pw * 0.014, 0, Math.PI * 2);
            x.lineWidth = pw * 0.028;
            x.strokeStyle = '#f4f0ea';
            x.stroke();
          }
          if (fast) { clearTimeout(idle); idle = setTimeout(() => paint(false), 180); }
        });
      }
      watch(() => [st.adjust, st.crop, st.flip, st.shape, st.cutout, st.shadow, st.ar], () => { st.dirty = true; paint(true); }, { deep: true });

      /* ---------- logo background */
      // frames the visible part of a see-through logo with a small margin; "as is" logos take its proportions
      function fitContent() {
        const b = R.mask ? contentBox(R.mask) : null;
        if (!b) { st.ar = null; st.crop = { x: 0.5, y: 0.5, zoom: 1, rotate: 0 }; return; }
        const bw = b.x1 - b.x0; const bh = b.y1 - b.y0;
        const pad = Math.max(bw, bh) * 0.04;
        const c = { x: (b.x0 + b.x1) / 2 / st.W, y: (b.y0 + b.y1) / 2 / st.H, zoom: 1, rotate: 0 };
        if (st.shape === 'original') {
          st.ar = Math.round(Math.min(10, Math.max(0.1, (bw + pad * 2) / (bh + pad * 2))) * 10000) / 10000;
          const lw = st.W / st.H > st.ar ? st.H * st.ar : st.W;
          c.zoom = lw / (bw + pad * 2);
        } else {
          const side = st.shape === 'circle' ? Math.hypot(bw, bh) * 1.03 : Math.max(bw, bh) + pad * 2;
          c.zoom = Math.min(st.W, st.H) / side;
        }
        st.crop = c;
        clampCrop();
      }
      function untrim() {
        st.ar = null;
        st.crop = { x: 0.5, y: 0.5, zoom: 1, rotate: 0 };
      }
      function applyKey() {
        R.baseMask = keyMask(R.src, st.key);
        st.strokes = [];
        st.hasMask = true;
        rebuildMask();
      }
      async function aiMask() {
        st.busy = 'bg';
        try {
          const s = Math.min(1, 1280 / Math.max(st.W, st.H));
          const small = canvas(st.W * s, st.H * s);
          const sx = small.getContext('2d');
          sx.imageSmoothingQuality = 'high';
          sx.drawImage(R.src, 0, 0, small.width, small.height);
          const fd = new FormData();
          fd.append('image', await blob(small, 'image/jpeg', 0.9), 'image.jpg');
          const res = await fetch(`/api/cafes/${props.cafeId}/bg-mask`, { method: 'POST', body: fd, headers: { 'X-CSRF-Token': L.store.csrf }, credentials: 'same-origin' });
          if (!res.ok) {
            let msg = 'تعذّرت إزالة الخلفية';
            try { msg = (await res.json()).error || msg; } catch (e) { /* not json */ }
            throw new Error(msg);
          }
          const url = URL.createObjectURL(await res.blob());
          const mi = await loadImg(url);
          URL.revokeObjectURL(url);
          R.baseMask = alphaMask(mi, st.W, st.H);
          st.strokes = [];
          st.hasMask = true;
          rebuildMask();
          return true;
        } catch (e) {
          L.toast(e.message || 'تعذّرت إزالة الخلفية', 'err', 4000);
          return false;
        } finally {
          st.busy = '';
        }
      }
      // logo: keep the original background, or make it see-through
      async function setLogoCutout(on) {
        if (on === st.cutout) return;
        if (!on) {
          st.cutout = false;
          untrim();
          paint();
          return;
        }
        if (st.method === 'ai' && bgOk.value) {
          if (!(await aiMask())) return;
        } else {
          st.method = 'key';
          applyKey();
        }
        st.cutout = true;
        if (st.trim) fitContent();
        paint();
      }
      async function setMethod(m) {
        if (m === st.method || st.busy) return;
        if (m === 'ai') {
          if (!bgOk.value) { L.toast('إزالة الخلفية بالذكاء الاصطناعي غير متاحة حالياً', 'err'); return; }
          if (!(await aiMask())) return;
        } else {
          applyKey();
        }
        st.method = m;
        st.dirty = true;
        if (st.trim) fitContent();
        paint();
      }
      let keyTimer = 0;
      let restoring = false; // re-opening a saved logo: keep its saved mask and framing
      watch(() => [st.key.bg, st.key.tol, st.key.all], () => {
        if (!isLogo || restoring || !st.cutout || st.method !== 'key' || !R.src) return;
        clearTimeout(keyTimer);
        keyTimer = setTimeout(() => { applyKey(); if (st.trim) fitContent(); st.dirty = true; paint(); }, 140);
      });
      watch(() => st.trim, (on) => {
        if (restoring || !seeThrough.value) return;
        if (on) fitContent(); else untrim();
      });
      watch(() => st.shape, () => {
        if (!isLogo || restoring) return;
        if (seeThrough.value && st.trim) fitContent();
        else if (st.shape !== 'original') st.ar = null;
      });
      // the picker: the next tap on the picture chooses the background colour
      function pickAt(p) {
        const o = outSize(OUT);
        const [sx, sy] = toSrc(p.x / p.w * o.w, p.y / p.h * o.h, o.w, o.h);
        const x = Math.max(0, Math.min(st.W - 3, Math.round(sx) - 1)); const y = Math.max(0, Math.min(st.H - 3, Math.round(sy) - 1));
        const d = R.src.getContext('2d', { willReadFrequently: true }).getImageData(x, y, 3, 3).data;
        let r = 0; let g = 0; let b = 0;
        for (let i = 0; i < d.length; i += 4) { r += d[i]; g += d[i + 1]; b += d[i + 2]; }
        st.key.bg = rgbHex(r / 9, g / 9, b / 9);
        st.picking = false;
      }
      // a new logo file: transparent files stay transparent, others start with their own background
      function prepareLogo() {
        st.srcAlpha = hasAlpha(R.src);
        const bc = borderColor(R.src);
        st.key = { bg: bc.hex, tol: 30, all: true };
        st.keyShare = bc.share;
        st.method = st.srcAlpha ? 'alpha' : 'key';
        st.ar = null;
        st.trim = true;
        if (st.srcAlpha) {
          R.baseMask = alphaOf(R.src);
          st.hasMask = true;
          st.cutout = true;
          rebuildMask();
          fitContent();
        }
      }

      /* ---------- loading */
      async function useFile(file) {
        if (!file) return;
        if (!/^image\//.test(file.type || 'image/')) { L.toast('اختر ملف صورة', 'err'); return; }
        st.busy = 'load';
        try {
          const img = await fileImg(file);
          setSource(toCanvas(img, isLogo ? MAX_LOGO : MAX_SRC));
          R.baseMask = null; R.mask = null; st.hasMask = false; st.strokes = [];
          st.cutout = false;
          st.crop = { x: 0.5, y: 0.5, zoom: 1, rotate: 0 };
          st.flip = false;
          st.adjust = emptyAdjust();
          st.srcChanged = true;
          if (isLogo) prepareLogo();
          st.step = 'edit';
          st.tab = canCut.value ? 'bg' : 'crop';
          await nextTick();
          paint();
        } catch (e) {
          L.toast('تعذّرت قراءة الصورة، جرّب صورة أخرى', 'err');
        } finally {
          st.busy = '';
        }
      }
      function setSource(c) { R.src = c; st.W = c.width; st.H = c.height; }
      async function useMedia(m) {
        st.busy = 'load';
        st.step = 'edit';
        restoring = true;
        try {
          let img;
          try { img = await loadImg(m.original + (m.original.includes('?') ? '&' : '?') + 't=' + Date.now()); } catch (e) { img = await loadImg(m.url_lg); }
          setSource(toCanvas(img, isLogo ? MAX_LOGO : MAX_SRC));
          const e = m.edit || {};
          st.shape = props.kind === 'item' ? (m.cutout ? 'square' : 'circle') : (e.shape || m.shape || st.shape);
          st.cutout = !!m.cutout;
          if (isLogo) {
            st.srcAlpha = hasAlpha(R.src);
            const bc = borderColor(R.src);
            const k = e.key || {};
            st.key = { bg: /^#[0-9a-f]{6}$/i.test(k.bg || '') ? k.bg : bc.hex, tol: num(k.tol, 30), all: k.all !== false };
            st.keyShare = bc.share;
            st.method = ['ai', 'key', 'alpha'].includes(e.method) ? e.method : (st.srcAlpha ? 'alpha' : m.cutout ? 'ai' : 'key');
            st.trim = e.trim !== false;
            st.ar = st.shape === 'original' && num(e.ar, 0) > 0 ? e.ar : null;
          }
          if (m.cutout && m.mask) {
            const mi = await loadImg(m.mask + (m.mask.includes('?') ? '&' : '?') + 't=' + Date.now());
            R.baseMask = alphaMask(mi, st.W, st.H);
            st.hasMask = true;
            rebuildMask();
          } else if (isLogo && st.srcAlpha) {
            // a transparent logo saved before its transparency was kept as a cut-out
            R.baseMask = alphaOf(R.src);
            st.hasMask = true;
            st.cutout = true;
            st.method = 'alpha';
            rebuildMask();
          }
          const c = e.crop || {};
          st.crop = { x: num(c.x, 0.5), y: num(c.y, 0.5), zoom: num(c.zoom, 1), rotate: num(c.rotate, 0) };
          st.flip = !!e.flip;
          st.shadow = e.shadow !== false;
          const a = emptyAdjust();
          ADJ_KEYS.forEach((k) => { a[k] = Math.round(num((e.adjust || {})[k], 0)); });
          st.adjust = a;
          st.srcChanged = false;
          st.tab = canCut.value ? 'bg' : 'crop';
          await nextTick();
          st.dirty = false;
          paint();
        } catch (err) {
          L.toast('تعذّر فتح الصورة', 'err');
          emit('close');
        } finally {
          restoring = false;
          st.busy = '';
        }
      }
      const num = (v, d) => (typeof v === 'number' && isFinite(v) ? v : d);

      /* ---------- background */
      async function setCutout(on) {
        if (isLogo) { await setLogoCutout(on); return; }
        if (on === st.cutout) return;
        if (!on) {
          st.cutout = false;
          if (props.kind === 'item') st.shape = 'circle';
          clampCrop();
          return;
        }
        if (!bgOk.value) { L.toast('إزالة الخلفية غير متاحة حالياً', 'err'); return; }
        if (!st.hasMask) {
          if (!(await aiMask())) return;
          autoCentre();
        }
        st.cutout = true;
        if (props.kind === 'item') st.shape = 'square';
        clampCrop();
      }
      // centre the cut-out object and leave a small margin around it
      function autoCentre() {
        if (!R.baseMask) return;
        const s = Math.min(1, 256 / Math.max(st.W, st.H));
        const w = Math.max(1, Math.round(st.W * s)); const h = Math.max(1, Math.round(st.H * s));
        const c = canvas(w, h);
        const x = c.getContext('2d', { willReadFrequently: true });
        x.drawImage(R.baseMask, 0, 0, w, h);
        const d = x.getImageData(0, 0, w, h).data;
        let x0 = w; let y0 = h; let x1 = -1; let y1 = -1;
        for (let yy = 0; yy < h; yy++) {
          for (let xx = 0; xx < w; xx++) {
            if (d[(yy * w + xx) * 4 + 3] > 110) { if (xx < x0) x0 = xx; if (xx > x1) x1 = xx; if (yy < y0) y0 = yy; if (yy > y1) y1 = yy; }
          }
        }
        if (x1 < 0) return;
        const bw = (x1 - x0 + 1) / s; const bh = (y1 - y0 + 1) / s;
        const side = Math.max(bw, bh) / 0.86;
        st.crop.x = ((x0 + x1 + 1) / 2) / w;
        st.crop.y = ((y0 + y1 + 1) / 2) / h;
        st.crop.zoom = Math.min(6, Math.max(0.5, Math.min(st.W, st.H) / side));
        st.crop.rotate = 0;
      }

      /* ---------- tools */
      function turn90() {
        R.src = rotate90(R.src);
        if (R.baseMask) R.baseMask = rotate90(R.baseMask);
        // strokes are in source coordinates: rotate them too (x, y) -> (H - y, x)
        const H = st.H;
        st.strokes = st.strokes.map((s) => ({ ...s, pts: s.pts.map(([px, py]) => [H - py, px]) }));
        const { x, y } = st.crop;
        st.W = R.src.width; st.H = R.src.height;
        st.crop.x = 1 - y; st.crop.y = x;
        st.srcChanged = true;
        rebuildMask();
        if (isLogo && seeThrough.value && st.trim) fitContent();
        else if (isLogo && st.ar) st.ar = Math.round((1 / st.ar) * 10000) / 10000;
        clampCrop();
        paint();
      }
      function autoEnhance() {
        const img = render(160, true);
        const x = img.getContext('2d', { willReadFrequently: true });
        const d = x.getImageData(0, 0, img.width, img.height).data;
        const lum = [];
        let sr = 0; let sb = 0; let ss = 0; let n = 0;
        for (let p = 0; p < d.length; p += 4) {
          if (d[p + 3] < 128) continue;
          const r = d[p] / 255; const g = d[p + 1] / 255; const b = d[p + 2] / 255;
          lum.push(0.2126 * r + 0.7152 * g + 0.0722 * b);
          const mx = Math.max(r, g, b); const mn = Math.min(r, g, b);
          ss += mx ? (mx - mn) / mx : 0;
          sr += r; sb += b; n++;
        }
        if (!n) return;
        lum.sort((a, b) => a - b);
        const q = (f) => lum[Math.min(lum.length - 1, Math.floor(f * lum.length))];
        const mean = lum.reduce((a, b) => a + b, 0) / n;
        const range = q(0.98) - q(0.02);
        const a = { ...st.adjust };
        // the edits are relative to the current values, so start from zero
        ADJ_KEYS.forEach((k) => { a[k] = 0; });
        a.exposure = Math.round(Math.max(-45, Math.min(55, Math.log2(0.52 / Math.max(0.05, mean)) * 60)));
        a.contrast = Math.round(Math.max(0, Math.min(28, (0.86 - range) * 70)));
        const sat = ss / n;
        a.saturation = sat < 0.22 ? 16 : sat < 0.4 ? 10 : 4;
        const cast = (sb - sr) / n;
        a.warmth = Math.round(Math.max(0, Math.min(18, cast * 120 + 4)));
        a.sharpness = 24;
        st.adjust = a;
      }
      const resetAdjust = () => { st.adjust = emptyAdjust(); };
      function resetCrop() {
        if (isLogo) {
          if (seeThrough.value && st.trim) fitContent(); else untrim();
        } else if (st.cutout && st.hasMask) autoCentre();
        else st.crop = { x: 0.5, y: 0.5, zoom: 1, rotate: 0 };
        st.flip = false;
      }
      function undoStroke() { st.strokes.pop(); rebuildMask(); paint(true); }
      function clearStrokes() { st.strokes = []; rebuildMask(); paint(true); }

      /* ---------- pointer on the stage: pan / pinch / wheel, or paint the mask */
      const ptrs = new Map();
      let gest = null;
      function local(e) {
        const b = stageEl.value.getBoundingClientRect();
        return { x: e.clientX - b.left, y: e.clientY - b.top, w: b.width, h: b.height };
      }
      function onDown(e) {
        if (st.step !== 'edit' || st.busy || !R.src) return;
        if (st.picking) { pickAt(local(e)); return; }
        stageEl.value.setPointerCapture(e.pointerId);
        ptrs.set(e.pointerId, local(e));
        if (st.tab === 'refine') {
          if (ptrs.size > 1) return;
          const p = local(e);
          const sp = toSrc(p.x / p.w * outSize(OUT).w, p.y / p.h * outSize(OUT).h, outSize(OUT).w, outSize(OUT).h);
          const g = xf(outSize(OUT).w);
          const r = (st.brush.size / p.w) * outSize(OUT).w * g.sc / 2;
          gest = { kind: 'paint', stroke: { mode: st.brush.mode, r, pts: [sp] } };
          st.strokes.push(gest.stroke);
          const x = R.mask.getContext('2d');
          x.lineCap = 'round'; x.lineJoin = 'round';
          paintStroke(x, gest.stroke);
          paint(true);
          return;
        }
        if (ptrs.size === 1) gest = { kind: 'pan', last: local(e) };
        else if (ptrs.size === 2) {
          const [a, b] = [...ptrs.values()];
          gest = { kind: 'pinch', d0: Math.hypot(a.x - b.x, a.y - b.y), z0: st.crop.zoom };
        }
      }
      function onMove(e) {
        if (st.tab === 'refine') {
          const p = local(e);
          cursor.show = true; cursor.x = p.x; cursor.y = p.y;
        }
        if (!ptrs.has(e.pointerId) || !gest) return;
        const p = local(e);
        ptrs.set(e.pointerId, p);
        if (gest.kind === 'paint') {
          const o = outSize(OUT);
          const sp = toSrc(p.x / p.w * o.w, p.y / p.h * o.h, o.w, o.h);
          const pts = gest.stroke.pts;
          const last = pts[pts.length - 1];
          if (Math.hypot(sp[0] - last[0], sp[1] - last[1]) < gest.stroke.r * 0.25) return;
          pts.push(sp);
          const x = R.mask.getContext('2d');
          x.lineCap = 'round'; x.lineJoin = 'round';
          paintStroke(x, { ...gest.stroke, pts: [last, sp] });
          paint(true);
        } else if (gest.kind === 'pan' && ptrs.size === 1) {
          const o = outSize(OUT);
          const dx = (p.x - gest.last.x) / p.w * o.w;
          const dy = (p.y - gest.last.y) / p.h * o.h;
          const c = toSrc(o.w / 2 - dx, o.h / 2 - dy, o.w, o.h);
          st.crop.x = c[0] / st.W;
          st.crop.y = c[1] / st.H;
          clampCrop();
          gest.last = p;
        } else if (gest.kind === 'pinch' && ptrs.size === 2) {
          const [a, b] = [...ptrs.values()];
          const d = Math.hypot(a.x - b.x, a.y - b.y);
          st.crop.zoom = gest.z0 * (d / Math.max(10, gest.d0));
          clampCrop();
        }
      }
      function onUp(e) {
        ptrs.delete(e.pointerId);
        if (gest && gest.kind === 'paint') { gest = null; paint(false); return; }
        if (ptrs.size === 1) gest = { kind: 'pan', last: [...ptrs.values()][0] };
        else if (!ptrs.size) gest = null;
      }
      function onWheel(e) {
        if (st.step !== 'edit' || st.tab === 'refine' || !R.src) return;
        e.preventDefault();
        st.crop.zoom *= Math.exp(-e.deltaY * 0.0015);
        clampCrop();
      }

      /* ---------- save */
      async function save() {
        if (!R.src || st.busy) return;
        st.busy = 'save';
        st.progress = 0;
        try {
          await new Promise((r) => setTimeout(r, 30));
          const out = render(OUT, false);
          // a see-through result is never saved as JPEG (Safari cannot encode WebP)
          const alpha = st.cutout || st.shape === 'circle' || (isLogo && st.srcAlpha);
          const [fb, fname] = await encode(out, alpha);
          const fd = new FormData();
          fd.append('final', fb, fname);
          if (st.srcChanged || !props.media) {
            // a transparent original stays PNG, so editing it again keeps its transparency
            if (isLogo && st.srcAlpha) fd.append('original', await blob(R.src, 'image/png'), 'original.png');
            else fd.append('original', await blob(R.src, 'image/jpeg', 0.9), 'original.jpg');
          }
          if (st.cutout && R.mask) fd.append('mask', await blob(greyFromAlpha(R.mask), 'image/png'), 'mask.png');
          const r4 = (v) => Math.round(v * 10000) / 10000;
          const edit = {
            cutout: st.cutout, shape: st.shape, flip: st.flip, shadow: st.shadow, adjust: st.adjust,
            crop: { x: r4(st.crop.x), y: r4(st.crop.y), zoom: r4(st.crop.zoom), rotate: r4(st.crop.rotate) },
          };
          if (isLogo) {
            edit.method = st.method;
            edit.trim = st.trim;
            if (st.method === 'key') edit.key = { bg: st.key.bg, tol: st.key.tol, all: st.key.all };
            if (st.shape === 'original' && st.ar) edit.ar = r4(st.ar);
          }
          fd.append('edit', JSON.stringify(edit));
          fd.append('kind', props.kind);
          const url = props.media ? `/api/media/${props.media.id}` : `/api/cafes/${props.cafeId}/media`;
          const j = await L.api.upload(url, fd, (p) => { st.progress = p; });
          emit('done', j.media);
        } catch (e) {
          L.fail(e);
        } finally {
          st.busy = '';
        }
      }
      async function close() {
        if (st.dirty && st.step === 'edit' && !(await L.confirmDlg({ title: 'تجاهل التعديلات على الصورة؟', ok: 'تجاهل', danger: true }))) return;
        emit('close');
      }
      function pick() { fileEl.value && fileEl.value.click(); }
      function onFile(e) { const f = e.target.files && e.target.files[0]; e.target.value = ''; useFile(f); }
      function onDrop(e) { e.preventDefault(); const f = e.dataTransfer.files && e.dataTransfer.files[0]; useFile(f); }

      let ro = null;
      const onKey = (e) => { if (e.key === 'Escape') close(); };
      onMounted(() => {
        document.body.style.overflow = 'hidden';
        document.addEventListener('keydown', onKey);
        if (props.media) useMedia(props.media);
        else if (props.file) useFile(props.file);
        ro = new ResizeObserver(() => paint());
        nextTick(() => { if (stageEl.value) ro.observe(stageEl.value); });
        watch(stageEl, (el) => { if (el) { ro.observe(el); paint(); } });
      });
      onBeforeUnmount(() => {
        document.body.style.overflow = '';
        document.removeEventListener('keydown', onKey);
        if (ro) ro.disconnect();
        cancelAnimationFrame(raf);
        clearTimeout(idle);
      });

      const busyText = computed(() => ({ load: '', bg: 'جاري إزالة الخلفية…', save: st.progress > 0 && st.progress < 1 ? `جاري الرفع ${Math.round(st.progress * 100)}٪` : 'جاري الحفظ…' }[st.busy] || ''));
      return {
        st, stageEl, cv, fileEl, cursor, bgOk, canCut, aspect, title, shapes, tabs, stageBg, busyText, ADJ_KEYS, ADJ_LABEL,
        setCutout, turn90, autoEnhance, resetAdjust, resetCrop, undoStroke, clearStrokes, onDown, onMove, onUp, onWheel,
        save, close, pick, onFile, onDrop, clampCrop, setMethod, seeThrough, maxZoom,
      };
    },
    template: `<div class="studio" role="dialog" aria-modal="true" @dragover.prevent @drop="onDrop">
      <div class="studio-top">
        <button class="ibtn" type="button" @click="close" aria-label="إغلاق"><x-icon name="x"/></button>
        <h2>{{ title }}</h2>
        <button class="ibtn" type="button" v-if="st.step === 'edit'" @click="pick" aria-label="صورة أخرى"><x-icon name="image"/></button>
        <span v-else style="width:40px"></span>
      </div>
      <input ref="fileEl" type="file" accept="image/*" hidden @change="onFile">
      <div v-if="st.step === 'pick'" class="studio-body" style="align-items:center;justify-content:center">
        <div class="pick">
          <div v-if="st.busy" class="spinner" style="border-color:rgba(255,255,255,.2);border-top-color:#fff"></div>
          <template v-else>
            <x-icon name="photo" :size="54"/>
            <button class="btn light lg" type="button" @click="pick"><x-icon name="upload"/>اختر صورة</button>
          </template>
        </div>
      </div>
      <div v-else class="studio-body">
        <div class="stage-wrap">
          <div ref="stageEl" class="stage-box" :class="{checker: kind !== 'item' && !(kind === 'logo' && st.view === 'menu'), picking: st.picking}" :style="[stageBg, {aspectRatio: String(aspect)}]"
            @pointerdown="onDown" @pointermove="onMove" @pointerup="onUp" @pointercancel="onUp" @pointerleave="cursor.show = false" @wheel="onWheel">
            <canvas ref="cv"></canvas>
            <div v-if="st.tab === 'refine' && cursor.show" class="brush-cursor" :style="{left: cursor.x + 'px', top: cursor.y + 'px', width: st.brush.size + 'px', height: st.brush.size + 'px'}"></div>
            <div v-if="st.busy" class="busy"><div><div class="spinner"></div><div>{{ busyText }}</div></div></div>
          </div>
        </div>
        <div class="studio-panel">
          <div class="studio-tabs">
            <button v-for="t in tabs" :key="t.id" type="button" :class="{on: st.tab === t.id}" @click="st.tab = t.id"><x-icon :name="t.icon"/>{{ t.label }}</button>
          </div>

          <div v-if="st.tab === 'bg' && kind === 'logo'">
            <div v-if="st.srcAlpha" class="note-ok"><x-icon name="check"/>الشعار بخلفية شفافة</div>
            <x-seg v-else block :model-value="st.cutout" @update:model-value="setCutout" :options="[{value: false, label: 'الخلفية الأصلية'}, {value: true, label: 'خلفية شفافة', icon: 'magic'}]"/>
            <template v-if="st.cutout && !st.srcAlpha">
              <div class="studio-row"><x-seg block :model-value="st.method" @update:model-value="setMethod" :options="[{value: 'key', label: 'إزالة لون الخلفية'}, {value: 'ai', label: 'ذكاء اصطناعي', icon: 'magic', disabled: !bgOk}]" style="width:100%"/></div>
              <template v-if="st.method === 'key'">
                <div class="studio-row">
                  <label class="key-swatch" :style="{background: st.key.bg}" title="لون الخلفية"><input type="color" :value="st.key.bg" @input="st.key.bg = $event.target.value" aria-label="لون الخلفية"></label>
                  <button class="btn ghost sm" :class="{on: st.picking}" type="button" @click="st.picking = !st.picking"><x-icon name="picker"/>اختر اللون من الصورة</button>
                </div>
                <div v-if="st.picking" class="note" style="margin-top:6px">اضغط على الخلفية في الصورة</div>
                <div class="slider" style="margin-top:6px"><span>قوة الإزالة</span><input type="range" min="0" max="100" step="1" v-model.number="st.key.tol"><output>{{ st.key.tol }}</output></div>
                <div class="studio-row" style="justify-content:space-between"><span class="note">إزالة اللون من داخل الشعار أيضاً</span><x-switch v-model="st.key.all" sm/></div>
                <div v-if="st.keyShare < 0.6" class="note" style="margin-top:6px">خلفية الشعار ليست بلون واحد{{ bgOk ? '، جرّب الذكاء الاصطناعي' : '' }}</div>
              </template>
            </template>
            <div v-if="seeThrough" class="studio-row" style="justify-content:space-between"><span class="note">قص الفراغ حول الشعار</span><x-switch v-model="st.trim" sm/></div>
            <div class="studio-row"><x-seg block v-model="st.shape" :options="shapes" style="width:100%"/></div>
            <div class="studio-row" style="justify-content:space-between"><span class="note">المعاينة</span><x-seg v-model="st.view" :options="[{value: 'checker', label: 'شفاف'}, {value: 'menu', label: 'على المنيو'}]"/></div>
          </div>

          <div v-else-if="st.tab === 'bg'">
            <x-seg block :model-value="st.cutout" @update:model-value="setCutout" :options="[{value: false, label: 'الأصلية'}, {value: true, label: 'إزالة الخلفية', icon: 'magic', disabled: !bgOk}]"/>
            <div v-if="!bgOk" class="note" style="margin-top:8px">إزالة الخلفية غير متاحة على السيرفر حالياً</div>
            <div v-if="st.cutout && kind === 'item'" class="studio-row" style="justify-content:space-between">
              <span class="note">الظل</span><x-switch v-model="st.shadow" sm/>
            </div>
            <div v-if="shapes.length" class="studio-row"><x-seg block v-model="st.shape" :options="shapes" style="width:100%"/></div>
          </div>

          <div v-else-if="st.tab === 'crop'">
            <div v-if="shapes.length" style="margin-bottom:10px"><x-seg block v-model="st.shape" :options="shapes"/></div>
            <div class="slider"><span>التكبير</span><input type="range" min="0.5" :max="maxZoom" step="0.01" v-model.number="st.crop.zoom" @input="clampCrop"><output>{{ st.crop.zoom.toFixed(1) }}×</output></div>
            <div class="slider"><span>الاستقامة</span><input type="range" min="-45" max="45" step="0.5" v-model.number="st.crop.rotate"><output>{{ st.crop.rotate }}°</output></div>
            <div class="studio-row">
              <button class="btn ghost sm" type="button" @click="turn90"><x-icon name="rotate"/>تدوير</button>
              <button class="btn ghost sm" type="button" @click="st.flip = !st.flip"><x-icon name="flip"/>قلب</button>
              <button class="btn ghost sm" type="button" @click="resetCrop"><x-icon name="refresh"/>إعادة</button>
            </div>
          </div>

          <div v-else-if="st.tab === 'adjust'">
            <div class="studio-row" style="margin:0 0 8px">
              <button class="btn light sm" type="button" @click="autoEnhance"><x-icon name="magic"/>تحسين تلقائي</button>
              <button class="btn ghost sm" type="button" @click="resetAdjust"><x-icon name="refresh"/>إعادة</button>
            </div>
            <div v-for="k in ADJ_KEYS" :key="k" class="slider">
              <span>{{ ADJ_LABEL[k] }}</span>
              <input type="range" :min="k === 'sharpness' ? 0 : -100" max="100" step="1" v-model.number="st.adjust[k]">
              <output>{{ st.adjust[k] > 0 ? '+' : '' }}{{ st.adjust[k] }}</output>
            </div>
          </div>

          <div v-else-if="st.tab === 'refine'">
            <x-seg block v-model="st.brush.mode" :options="[{value: 'erase', label: 'مسح', icon: 'eraser'}, {value: 'restore', label: 'استرجاع', icon: 'brush'}]"/>
            <div class="slider" style="margin-top:8px"><span>حجم الفرشاة</span><input type="range" min="8" max="90" step="1" v-model.number="st.brush.size"><output>{{ st.brush.size }}</output></div>
            <div class="studio-row">
              <button class="btn ghost sm" type="button" :disabled="!st.strokes.length" @click="undoStroke"><x-icon name="undo"/>تراجع</button>
              <button class="btn ghost sm" type="button" :disabled="!st.strokes.length" @click="clearStrokes"><x-icon name="refresh"/>إعادة</button>
            </div>
          </div>

          <div class="studio-foot">
            <button class="btn ghost" type="button" @click="close">إلغاء</button>
            <button class="btn light" type="button" :disabled="!!st.busy" @click="save"><x-icon name="check"/>حفظ</button>
          </div>
        </div>
      </div>
    </div>`,
  };

  L.Studio = markRaw(Studio);
  // opens the studio; resolves with the saved media, or null
  L.openStudio = (props) => L.component(Studio, props);
}
