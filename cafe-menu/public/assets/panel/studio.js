// Image studio: pick a photo (phone camera or gallery), keep or remove its background, crop, straighten,
// enhance and touch up the cut-out edges. Sends the final image, the original and the mask to the server.
// The crop model is shared with tools/demo/render.py:
//   crop = {x, y, zoom, rotate}: x, y = centre of the crop in the source (0..1); zoom = fit size / crop size.
export function installStudio(app, Vue, L) {
  const { ref, reactive, computed, watch, onMounted, onBeforeUnmount, nextTick, markRaw } = Vue;

  const MAX_SRC = 2400;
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
      const st = reactive({
        step: 'pick', busy: '', progress: 0, tab: props.kind === 'cover' ? 'crop' : 'bg',
        cutout: false, shape: props.kind === 'logo' ? 'original' : props.kind === 'cover' ? 'original' : 'circle',
        crop: { x: 0.5, y: 0.5, zoom: 1, rotate: 0 }, flip: false, adjust: emptyAdjust(), shadow: true,
        brush: { mode: 'erase', size: 34 }, strokes: [], hasMask: false, srcChanged: false, dirty: false, W: 0, H: 0, err: '',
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
        if (st.shape === 'original' && st.W) return st.W / st.H;
        return 1;
      });
      const minZoom = computed(() => (st.cutout || props.kind === 'logo' ? 0.5 : 1));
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
        c.zoom = Math.min(6, Math.max(minZoom.value, c.zoom));
        if (!st.W) return;
        const { lw, lh } = cropDims();
        if (!st.cutout && props.kind !== 'logo' && !c.rotate) {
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
        if (!fast) sharpen(d, w, h, st.adjust.sharpness);
        adjustPixels(d, st.adjust);
        let ma = null;
        if (st.cutout && R.mask) {
          const mc = canvas(w, h);
          const mx = mc.getContext('2d', { willReadFrequently: true });
          drawXf(mx, R.mask, w, h);
          ma = mx.getImageData(0, 0, w, h).data;
        }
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
      watch(() => [st.adjust, st.crop, st.flip, st.shape, st.cutout, st.shadow], () => { st.dirty = true; paint(true); }, { deep: true });

      /* ---------- loading */
      async function useFile(file) {
        if (!file) return;
        if (!/^image\//.test(file.type || 'image/')) { L.toast('اختر ملف صورة', 'err'); return; }
        st.busy = 'load';
        try {
          const img = await fileImg(file);
          setSource(toCanvas(img, MAX_SRC));
          R.baseMask = null; R.mask = null; st.hasMask = false; st.strokes = [];
          st.cutout = false;
          st.crop = { x: 0.5, y: 0.5, zoom: 1, rotate: 0 };
          st.flip = false;
          st.adjust = emptyAdjust();
          st.srcChanged = true;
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
        try {
          let img;
          try { img = await loadImg(m.original + (m.original.includes('?') ? '&' : '?') + 't=' + Date.now()); } catch (e) { img = await loadImg(m.url_lg); }
          setSource(toCanvas(img, MAX_SRC));
          const e = m.edit || {};
          st.shape = props.kind === 'item' ? (m.cutout ? 'square' : 'circle') : (e.shape || m.shape || st.shape);
          st.cutout = !!m.cutout;
          if (m.cutout && m.mask) {
            const mi = await loadImg(m.mask + (m.mask.includes('?') ? '&' : '?') + 't=' + Date.now());
            R.baseMask = alphaMask(mi, st.W, st.H);
            st.hasMask = true;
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
          st.busy = '';
        }
      }
      const num = (v, d) => (typeof v === 'number' && isFinite(v) ? v : d);

      /* ---------- background */
      async function setCutout(on) {
        if (on === st.cutout) return;
        if (!on) {
          st.cutout = false;
          if (props.kind === 'item') st.shape = 'circle';
          clampCrop();
          return;
        }
        if (!bgOk.value) { L.toast('إزالة الخلفية غير متاحة حالياً', 'err'); return; }
        if (!st.hasMask) {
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
            autoCentre();
          } catch (e) {
            L.toast(e.message || 'تعذّرت إزالة الخلفية', 'err', 4000);
            st.busy = '';
            return;
          }
          st.busy = '';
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
        if (st.cutout && st.hasMask) autoCentre();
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
          const alpha = st.cutout || st.shape === 'circle';
          const [fb, fname] = await encode(out, alpha);
          const fd = new FormData();
          fd.append('final', fb, fname);
          if (st.srcChanged || !props.media) fd.append('original', await blob(R.src, 'image/jpeg', 0.9), 'original.jpg');
          if (st.cutout && R.mask) fd.append('mask', await blob(greyFromAlpha(R.mask), 'image/png'), 'mask.png');
          const r4 = (v) => Math.round(v * 10000) / 10000;
          fd.append('edit', JSON.stringify({
            cutout: st.cutout, shape: st.shape, flip: st.flip, shadow: st.shadow, adjust: st.adjust,
            crop: { x: r4(st.crop.x), y: r4(st.crop.y), zoom: r4(st.crop.zoom), rotate: r4(st.crop.rotate) },
          }));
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
        save, close, pick, onFile, onDrop, clampCrop,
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
          <div ref="stageEl" class="stage-box" :class="{checker: kind !== 'item'}" :style="[stageBg, {aspectRatio: String(aspect)}]"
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

          <div v-if="st.tab === 'bg'">
            <x-seg block :model-value="st.cutout" @update:model-value="setCutout" :options="[{value: false, label: 'الأصلية'}, {value: true, label: 'إزالة الخلفية', icon: 'magic', disabled: !bgOk}]"/>
            <div v-if="!bgOk" class="note" style="margin-top:8px">إزالة الخلفية غير متاحة على السيرفر حالياً</div>
            <div v-if="st.cutout && kind === 'item'" class="studio-row" style="justify-content:space-between">
              <span class="note">الظل</span><x-switch v-model="st.shadow" sm/>
            </div>
            <div v-if="shapes.length" class="studio-row"><x-seg block v-model="st.shape" :options="shapes" style="width:100%"/></div>
          </div>

          <div v-else-if="st.tab === 'crop'">
            <div v-if="shapes.length" style="margin-bottom:10px"><x-seg block v-model="st.shape" :options="shapes"/></div>
            <div class="slider"><span>التكبير</span><input type="range" min="0.5" max="6" step="0.01" v-model.number="st.crop.zoom" @input="clampCrop"><output>{{ st.crop.zoom.toFixed(1) }}×</output></div>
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
