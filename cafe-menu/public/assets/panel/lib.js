// Dashboard core: API client, store, router, dialogs, toasts, icons and formatting helpers.
export function createLib(Vue, boot) {
  const { reactive, markRaw } = Vue;

  /* ---------------------------------------------------------------- icons */
  const ICONS = {
    home: '<path d="M4 10.5L12 4l8 6.5V20a1 1 0 0 1-1 1h-5v-6h-4v6H5a1 1 0 0 1-1-1z"/>',
    menu: '<path d="M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01"/>',
    photo: '<rect x="3" y="4" width="18" height="16" rx="3"/><circle cx="9" cy="10" r="2"/><path d="M21 16l-5-5-8 8"/>',
    palette: '<path d="M12 3a9 9 0 1 0 0 18c1.1 0 1.8-.8 1.8-1.8 0-.5-.2-.9-.5-1.2-.3-.3-.5-.7-.5-1.2 0-1 .8-1.8 1.8-1.8H17a4 4 0 0 0 4-4C21 6.6 17 3 12 3z"/><circle cx="7.5" cy="11" r="1.2"/><circle cx="10.5" cy="7.5" r="1.2"/><circle cx="15" cy="7.5" r="1.2"/>',
    store: '<path d="M4 9l1.5-5h13L20 9"/><path d="M4 9v1a2.7 2.7 0 0 0 5.3 0 2.7 2.7 0 0 0 5.4 0 2.7 2.7 0 0 0 5.3 0V9"/><path d="M5.5 12.5V20h13v-7.5"/><path d="M10 20v-4h4v4"/>',
    tag: '<path d="M3 12V4h8l10 10-8 8z"/><circle cx="7.5" cy="8.5" r="1.4"/>',
    qr: '<rect x="4" y="4" width="6" height="6" rx="1"/><rect x="14" y="4" width="6" height="6" rx="1"/><rect x="4" y="14" width="6" height="6" rx="1"/><path d="M14 14h2v2h-2zM18 14h2M14 18h2M18 18h2v2M16 16h2v2"/>',
    chart: '<path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/>',
    users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20a6.5 6.5 0 0 1 13 0"/><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8M18 14a6 6 0 0 1 3.5 6"/>',
    user: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
    logout: '<path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3"/><path d="M10 17l-5-5 5-5M5 12h11"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    minus: '<path d="M5 12h14"/>',
    edit: '<path d="M4 20h4L19 9l-4-4L4 16z"/><path d="M13.5 6.5l4 4"/>',
    trash: '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/>',
    copy: '<rect x="8" y="8" width="12" height="12" rx="2"/><path d="M16 8V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h2"/>',
    eye: '<path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
    eyeOff: '<path d="M3 3l18 18"/><path d="M10.6 5.1A10 10 0 0 1 12 5c6.4 0 10 7 10 7a17 17 0 0 1-3.2 4M6.6 6.6C3.9 8.4 2 12 2 12s3.6 7 10 7a9.6 9.6 0 0 0 5.4-1.6"/><path d="M9.9 9.9a3 3 0 0 0 4.2 4.2"/>',
    check: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
    x: '<path d="M6 6l12 12M18 6L6 18"/>',
    more: '<circle cx="5" cy="12" r="1.3"/><circle cx="12" cy="12" r="1.3"/><circle cx="19" cy="12" r="1.3"/>',
    drag: '<circle cx="9" cy="6" r="1.2"/><circle cx="15" cy="6" r="1.2"/><circle cx="9" cy="12" r="1.2"/><circle cx="15" cy="12" r="1.2"/><circle cx="9" cy="18" r="1.2"/><circle cx="15" cy="18" r="1.2"/>',
    search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/>',
    upload: '<path d="M12 16V4M7 9l5-5 5 5"/><path d="M4 16v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3"/>',
    download: '<path d="M12 4v12M7 11l5 5 5-5"/><path d="M4 16v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3"/>',
    image: '<rect x="3" y="3" width="18" height="18" rx="4"/><circle cx="9" cy="9" r="2"/><path d="M21 15l-4.5-4.5L6 21"/>',
    magic: '<path d="M5 19L17 7M14 4l1 2 2 1-2 1-1 2-1-2-2-1 2-1zM19 11l.7 1.3L21 13l-1.3.7L19 15l-.7-1.3L17 13l1.3-.7zM8 3l.6 1.4L10 5l-1.4.6L8 7l-.6-1.4L6 5l1.4-.6z"/>',
    crop: '<path d="M6 2v14a2 2 0 0 0 2 2h14"/><path d="M2 6h14a2 2 0 0 1 2 2v14"/>',
    sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>',
    sliders: '<path d="M4 6h10M18 6h2M4 12h4M12 12h8M4 18h12M20 18h0"/><circle cx="16" cy="6" r="2"/><circle cx="10" cy="12" r="2"/><circle cx="18" cy="18" r="2"/>',
    brush: '<path d="M14.5 4.5l5 5L11 18l-5-5z"/><path d="M6 13c-2 0-3 1.5-3 3.5S2 20 2 20s3 .5 5-1 2-3 2-3"/>',
    eraser: '<path d="M8 20h12M5.5 15.5l9-9a2 2 0 0 1 2.8 0l1.2 1.2a2 2 0 0 1 0 2.8L11 18H8z"/><path d="M9 12l4.5 4.5"/>',
    rotate: '<path d="M20 12a8 8 0 1 1-2.3-5.6"/><path d="M20 4v4h-4"/>',
    rotateL: '<path d="M4 12a8 8 0 1 0 2.3-5.6"/><path d="M4 4v4h4"/>',
    flip: '<path d="M12 3v18M8 7L3 12l5 5zM16 7l5 5-5 5z"/>',
    undo: '<path d="M9 14L4 9l5-5"/><path d="M4 9h11a5 5 0 0 1 0 10h-3"/>',
    external: '<path d="M14 4h6v6M20 4l-9 9"/><path d="M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/>',
    link: '<path d="M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1"/><path d="M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1"/>',
    settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>',
    server: '<rect x="3" y="4" width="18" height="7" rx="2"/><rect x="3" y="13" width="18" height="7" rx="2"/><path d="M7 7.5h.01M7 16.5h.01"/>',
    file: '<path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"/><path d="M14 3v5h5M9 13h6M9 17h4"/>',
    archive: '<rect x="3" y="4" width="18" height="5" rx="1.5"/><path d="M5 9v10a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V9M10 13h4"/>',
    shield: '<path d="M12 3l8 3v6c0 4.5-3.4 8.2-8 9-4.6-.8-8-4.5-8-9V6z"/><path d="M9 12l2 2 4-4"/>',
    calendar: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/>',
    clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
    phone: '<path d="M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z"/>',
    whatsapp: '<path d="M4 20l1.3-3.9A8 8 0 1 1 8 19.1z"/><path d="M9.2 9.4c.3 2 2.4 4.1 4.4 4.4l1.1-1.1 1.8.8-.3 1.5c-3.6.4-7.6-3.6-7.2-7.2l1.5-.3.8 1.8z"/>',
    globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/>',
    wifi: '<path d="M2.5 9a14 14 0 0 1 19 0M5.5 12.5a9.5 9.5 0 0 1 13 0M8.6 16a5 5 0 0 1 6.8 0"/><path d="M12 19.5h.01"/>',
    down: '<path d="M6 9l6 6 6-6"/>',
    back: '<path d="M15 6l-6 6 6 6"/>',
    fwd: '<path d="M9 6l6 6-6 6"/>',
    refresh: '<path d="M20 11a8 8 0 0 0-14.6-4.5M4 4v4h4"/><path d="M4 13a8 8 0 0 0 14.6 4.5M20 20v-4h-4"/>',
    lock: '<rect x="4" y="10" width="16" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/>',
    key: '<circle cx="8" cy="15" r="4"/><path d="M11 12l9-9M17 6l3 3M14 9l2 2"/>',
    warn: '<path d="M12 4l9 16H3z"/><path d="M12 10v4M12 17h.01"/>',
    sparkle: '<path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z"/>',
    cup: '<path d="M5 9h11v5a5 5 0 0 1-5 5h-1a5 5 0 0 1-5-5z"/><path d="M16 10h1.5a2.5 2.5 0 0 1 0 5H16"/><path d="M9 3.5c-.6.8-.6 1.7 0 2.5M12 3.5c-.6.8-.6 1.7 0 2.5"/>',
    print: '<path d="M7 9V3h10v6"/><rect x="3" y="9" width="18" height="8" rx="2"/><path d="M7 14h10v7H7z"/>',
    swap: '<path d="M7 4L3 8l4 4M3 8h14M17 20l4-4-4-4M21 16H7"/>',
    folder: '<path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>',
    bolt: '<path d="M13 3L4 14h7l-1 7 9-11h-7z"/>',
    layers: '<path d="M12 3l9 5-9 5-9-5z"/><path d="M3 13l9 5 9-5"/>',
    table: '<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="2.5"/>',
    circle: '<circle cx="12" cy="12" r="8"/>',
    square: '<rect x="4" y="4" width="16" height="16" rx="3"/>',
    frame: '<rect x="3" y="6" width="18" height="12" rx="2"/>',
    send: '<path d="M21 3L10 14M21 3l-7 18-4-7-7-4z"/>',
    pause: '<rect x="6" y="5" width="4" height="14" rx="1"/><rect x="14" y="5" width="4" height="14" rx="1"/>',
    play: '<path d="M7 4l13 8-13 8z"/>',
    mask: '<circle cx="12" cy="12" r="9"/><path d="M12 3v18"/><path d="M12 7h4M12 11h6M12 15h5"/>',
    picker: '<path d="M14.6 5.4l4 4"/><path d="M16.4 3.6a1.8 1.8 0 0 1 2.6 0l1.4 1.4a1.8 1.8 0 0 1 0 2.6l-2.2 2.2-4-4z"/><path d="M13.6 8.4L5.5 16.5 4 20l3.5-1.5 8.1-8.1"/>',
  };
  const icon = (n, cls = 'i') => `<svg class="${cls}" viewBox="0 0 24 24" aria-hidden="true">${ICONS[n] || ''}</svg>`;

  /* ---------------------------------------------------------------- store */
  const store = reactive({
    ready: false, me: null, csrf: '', platform: {}, presets: {}, currencies: {}, bgAvailable: false,
    maxUploadMb: 20, dirty: false, cafes: {}, menus: {}, offline: false,
  });

  /* ---------------------------------------------------------------- toasts */
  const toasts = reactive([]);
  let toastId = 0;
  function toast(msg, type = 'ok', ms = 2600) {
    const id = ++toastId;
    toasts.push({ id, msg, type });
    setTimeout(() => { const i = toasts.findIndex((t) => t.id === id); if (i >= 0) toasts.splice(i, 1); }, ms);
  }

  /* ---------------------------------------------------------------- dialogs */
  // Every dialog is an object rendered by the root; resolve() closes it.
  const dialogs = reactive([]);
  function openDialog(def) {
    return new Promise((resolve) => {
      const d = reactive({ ...def, id: ++toastId, resolve: null });
      d.resolve = (v) => {
        const i = dialogs.indexOf(d);
        if (i >= 0) dialogs.splice(i, 1);
        resolve(v);
      };
      dialogs.push(d);
    });
  }
  const confirmDlg = (o) => openDialog({ type: 'confirm', title: o.title, text: o.text || '', ok: o.ok || 'تأكيد', danger: !!o.danger, input: o.input || null });
  const promptDlg = (o) => openDialog({ type: 'prompt', title: o.title, text: o.text || '', ok: o.ok || 'حفظ', value: o.value || '', placeholder: o.placeholder || '', inputType: o.inputType || 'text', danger: !!o.danger });
  const component = (comp, props = {}, opts = {}) => openDialog({ type: 'component', comp: markRaw(comp), props, ...opts });

  /* ---------------------------------------------------------------- api */
  class ApiError extends Error {
    constructor(msg, status, fields) { super(msg); this.status = status; this.fields = fields || {}; }
  }
  async function req(method, url, data, opts = {}) {
    const headers = { Accept: 'application/json' };
    let body;
    if (data instanceof FormData) body = data;
    else if (data !== undefined) { headers['Content-Type'] = 'application/json'; body = JSON.stringify(data); }
    if (method !== 'GET') headers['X-CSRF-Token'] = store.csrf;
    let res;
    try {
      res = await fetch(url, { method, headers, body, credentials: 'same-origin', cache: 'no-store' });
    } catch (e) {
      throw new ApiError('تعذّر الاتصال بالسيرفر، تحقّق من الإنترنت', 0);
    }
    if (opts.raw && res.ok) return res;
    let j = null;
    try { j = await res.json(); } catch (e) { /* not json */ }
    if (!res.ok || !j || j.ok === false) {
      const err = new ApiError((j && j.error) || (res.status === 413 ? 'حجم الملف أكبر من المسموح' : 'حدث خطأ غير متوقع'), res.status, j && j.fields);
      if (res.status === 401 && !opts.quiet) { store.me = null; navigate('/login', true); }
      throw err;
    }
    return j;
  }
  // multipart upload with progress (XMLHttpRequest)
  function upload(url, form, onProgress) {
    return new Promise((resolve, reject) => {
      const x = new XMLHttpRequest();
      x.open('POST', url);
      x.setRequestHeader('X-CSRF-Token', store.csrf);
      x.setRequestHeader('Accept', 'application/json');
      x.responseType = 'json';
      if (onProgress) x.upload.onprogress = (e) => { if (e.lengthComputable) onProgress(e.loaded / e.total); };
      x.onload = () => {
        const j = x.response;
        if (x.status >= 200 && x.status < 300 && j && j.ok !== false) resolve(j);
        else reject(new ApiError((j && j.error) || (x.status === 413 ? 'حجم الملف أكبر من المسموح' : 'فشل الرفع'), x.status, j && j.fields));
      };
      x.onerror = () => reject(new ApiError('تعذّر الاتصال بالسيرفر، تحقّق من الإنترنت', 0));
      x.send(form);
    });
  }
  const api = {
    get: (u, o) => req('GET', u, undefined, o),
    post: (u, d, o) => req('POST', u, d === undefined ? {} : d, o),
    put: (u, d, o) => req('PUT', u, d === undefined ? {} : d, o),
    patch: (u, d, o) => req('PATCH', u, d === undefined ? {} : d, o),
    del: (u, d, o) => req('DELETE', u, d === undefined ? {} : d, o),
    upload,
    blob: async (u) => (await req('GET', u, undefined, { raw: true })).blob(),
  };
  function fail(e) {
    if (e && e.status === 401) return;
    toast((e && e.message) || 'حدث خطأ غير متوقع', 'err', 3800);
  }

  async function loadMe() {
    const j = await api.get('/api/auth/me', { quiet: true });
    applyMe(j);
    return j;
  }
  function applyMe(j) {
    setClock(j.clock);
    store.csrf = j.csrf;
    store.me = j.user ? { ...j.user, impersonating: !!j.impersonating, cafe: j.cafe || null } : null;
    store.platform = j.platform || {};
    if (j.presets) store.presets = j.presets;
    if (j.currencies) store.currencies = j.currencies;
    store.bgAvailable = !!j.bg_available;
    store.maxUploadMb = j.max_upload_mb || 20;
  }

  /* ---------------------------------------------------------------- router */
  const route = reactive({ path: '/', query: {}, params: {}, name: '', key: 0 });
  const routes = [];
  function addRoute(pattern, def) {
    const keys = [];
    const re = new RegExp('^' + pattern.replace(/\//g, '\\/').replace(/:(\w+)/g, (_, k) => { keys.push(k); return '([^/]+)'; }) + '\\/?$');
    routes.push({ pattern, re, keys, ...def });
  }
  function resolvePath(path) {
    for (const r of routes) {
      const m = r.re.exec(path);
      if (m) {
        const params = {};
        r.keys.forEach((k, i) => { params[k] = decodeURIComponent(m[i + 1]); });
        return { r, params };
      }
    }
    return null;
  }
  function readLocation() {
    const p = location.pathname.replace(/^\/panel/, '') || '/';
    route.path = p;
    route.query = Object.fromEntries(new URLSearchParams(location.search));
    const hit = resolvePath(p);
    route.params = hit ? hit.params : {};
    route.name = hit ? hit.r.name : 'notfound';
    route.def = hit ? markRaw(hit.r) : null;
    route.key++;
  }
  let guard = null; // async () => true to continue
  function setGuard(fn) { guard = fn; }
  async function navigate(path, replace = false) {
    if (guard && !(await guard())) return false;
    const url = '/panel' + (path === '/' ? '' : path);
    if (url === location.pathname + location.search && !replace) { readLocation(); return true; }
    history[replace ? 'replaceState' : 'pushState']({}, '', url);
    readLocation();
    window.scrollTo(0, 0);
    return true;
  }
  addEventListener('popstate', async () => {
    if (guard && !(await guard())) {
      history.pushState({}, '', '/panel' + route.path);
      return;
    }
    readLocation();
  });
  // intercept clicks on internal links: <a href="/panel/...">
  document.addEventListener('click', (e) => {
    const a = e.target.closest('a[href]');
    if (!a || a.target === '_blank' || e.metaKey || e.ctrlKey || e.shiftKey || e.button !== 0) return;
    const href = a.getAttribute('href');
    if (!href.startsWith('/panel')) return;
    e.preventDefault();
    navigate(href.replace(/^\/panel/, '') || '/');
  });

  /* ---------------------------------------------------------------- formatting */
  const LOC = 'ar-u-nu-latn';
  const nf = new Intl.NumberFormat('en-US');
  const num = (n) => nf.format(n || 0);
  function money(n, cur) {
    if (n === null || n === undefined || n === '') return '';
    const c = cur || { symbol_ar: '₪', decimals: 0, position: 'after' };
    const whole = Math.abs(n - Math.round(n)) < 0.0005;
    const s = Number(n).toLocaleString('en-US', { minimumFractionDigits: whole ? 0 : c.decimals, maximumFractionDigits: whole ? 0 : c.decimals });
    return c.position === 'before' ? c.symbol_ar + s : s + ' ' + c.symbol_ar;
  }
  /* Times from the API are the server's wall clock ("Y-m-d H:i:s" in clock.tz), whatever zone the browser is in.
     Until /api/auth/me tells the server's zone, the browser's own is assumed. */
  const clock = { tz: '', offset: -new Date().getTimezoneOffset() * 60, parts: null };
  function setClock(c) {
    if (!c) return;
    if (Number.isFinite(c.offset)) clock.offset = c.offset;
    try {
      clock.parts = c.tz ? new Intl.DateTimeFormat('en-US', { timeZone: c.tz, hourCycle: 'h23', year: 'numeric', month: 'numeric', day: 'numeric', hour: 'numeric', minute: 'numeric', second: 'numeric' }) : null;
      clock.tz = c.tz || '';
    } catch (e) { clock.parts = null; clock.tz = ''; }
  }
  // seconds east of UTC in the server's zone at the instant t (daylight saving included)
  function zoneOffset(t) {
    if (!clock.parts) return clock.offset;
    const p = {};
    clock.parts.formatToParts(new Date(t)).forEach((x) => { p[x.type] = +x.value; });
    return Math.round((Date.UTC(p.year, p.month - 1, p.day, p.hour % 24, p.minute, p.second) - Math.floor(t / 1000) * 1000) / 1000);
  }
  const DT = /^(\d{4})-(\d{2})-(\d{2})(?:[ T](\d{2}):(\d{2})(?::(\d{2}))?)?$/;
  function parseDate(s) {
    if (!s) return null;
    const m = DT.exec(String(s));
    if (!m) return new Date(String(s));
    // a calendar date: noon UTC, the same day in every zone
    if (m[4] === undefined) return new Date(Date.UTC(+m[1], m[2] - 1, +m[3], 12));
    const wall = Date.UTC(+m[1], m[2] - 1, +m[3], +m[4], +m[5], +(m[6] || 0));
    return new Date(wall - zoneOffset(wall - clock.offset * 1000) * 1000);
  }
  // a calendar date ("Y-m-d") is shown as written; a time in the server's zone
  const isDay = (s) => /^\d{4}-\d{2}-\d{2}$/.test(String(s));
  const fmt = (s, o) => new Intl.DateTimeFormat(LOC, isDay(s) ? { ...o, timeZone: 'UTC' } : clock.tz ? { ...o, timeZone: clock.tz } : o);
  function date(s, withTime = false) {
    const d = parseDate(s);
    if (!d || isNaN(d)) return '—';
    const o = { day: 'numeric', month: 'long', year: 'numeric' };
    if (withTime && !isDay(s)) Object.assign(o, { hour: 'numeric', minute: '2-digit' });
    return fmt(s, o).format(d);
  }
  const shortDate = (s) => { const d = parseDate(s); return d && !isNaN(d) ? fmt(s, { day: 'numeric', month: 'short' }).format(d) : ''; };
  function ago(s) {
    const d = parseDate(s);
    if (!d || isNaN(d)) return '—';
    const diff = (d.getTime() - Date.now()) / 1000;
    const rtf = new Intl.RelativeTimeFormat(LOC, { numeric: 'auto' });
    const a = Math.abs(diff);
    if (a < 60) return rtf.format(Math.round(diff), 'second');
    if (a < 3600) return rtf.format(Math.round(diff / 60), 'minute');
    if (a < 86400) return rtf.format(Math.round(diff / 3600), 'hour');
    if (a < 86400 * 30) return rtf.format(Math.round(diff / 86400), 'day');
    return date(s);
  }
  function bytes(n) {
    if (!n && n !== 0) return '—';
    const u = ['B', 'KB', 'MB', 'GB', 'TB'];
    let i = 0;
    let v = n;
    while (v >= 1024 && i < u.length - 1) { v /= 1024; i++; }
    return (i ? v.toFixed(v < 10 ? 1 : 0) : v) + ' ' + u[i];
  }
  // the server's date today, and that date some months on ("Y-m-d")
  const serverWall = () => new Date(Date.now() + zoneOffset(Date.now()) * 1000);
  const todayIso = () => serverWall().toISOString().slice(0, 10);
  const monthsFromToday = (n) => { const d = serverWall(); d.setUTCMonth(d.getUTCMonth() + n); return d.toISOString().slice(0, 10); };

  /* ---------------------------------------------------------------- misc */
  const clone = (o) => (o === undefined ? undefined : JSON.parse(JSON.stringify(o)));
  const same = (a, b) => JSON.stringify(a) === JSON.stringify(b);
  function debounce(fn, ms) { let t; return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); }; }
  async function copy(text, msg = 'تم النسخ') {
    try {
      await navigator.clipboard.writeText(text);
    } catch (e) {
      const ta = document.createElement('textarea');
      ta.value = text;
      ta.style.position = 'fixed';
      ta.style.opacity = '0';
      document.body.appendChild(ta);
      ta.select();
      try { document.execCommand('copy'); } catch (e2) { /* ignore */ }
      ta.remove();
    }
    toast(msg);
  }
  const scripts = {};
  function loadScript(src) {
    if (!scripts[src]) {
      scripts[src] = new Promise((res, rej) => {
        const s = document.createElement('script');
        s.src = src;
        s.onload = res;
        s.onerror = () => { delete scripts[src]; rej(new Error('load ' + src)); };
        document.head.appendChild(s);
      });
    }
    return scripts[src];
  }
  const slugify = (s) => String(s || '').toLowerCase().normalize('NFKD').replace(/[̀-ͯ]/g, '').replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 40);
  const pick = (o, base) => (o ? o[base + '_ar'] || o[base + '_en'] || '' : '');
  const toArabicDigits = (s) => String(s).replace(/[٠-٩]/g, (d) => '٠١٢٣٤٥٦٧٨٩'.indexOf(d)).replace(/[۰-۹]/g, (d) => '۰۱۲۳۴۵۶۷۸۹'.indexOf(d));
  function waLink(phone, text) {
    const p = String(phone || '').replace(/\D/g, '');
    return 'https://wa.me/' + p + (text ? '?text=' + encodeURIComponent(text) : '');
  }
  function download(blob, name) {
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = name;
    document.body.appendChild(a);
    a.click();
    setTimeout(() => { URL.revokeObjectURL(a.href); a.remove(); }, 1000);
  }
  const TAGS = [['new', 'جديد', 'sparkle'], ['popular', 'الأكثر طلباً', 'chart'], ['signature', 'توقيعنا', 'sparkle'], ['vegan', 'نباتي', 'sparkle'],
    ['sugar_free', 'بدون سكر', 'sparkle'], ['spicy', 'حار', 'sparkle'], ['hot', 'ساخن', 'cup'], ['cold', 'بارد', 'cup'], ['seasonal', 'موسمي', 'calendar']];
  const ALLERGENS = [['milk', 'حليب'], ['gluten', 'غلوتين'], ['nuts', 'مكسرات'], ['eggs', 'بيض'], ['soy', 'صويا'], ['sesame', 'سمسم'], ['fish', 'سمك'], ['caffeine', 'كافيين']];
  const DAYS = [['sat', 'السبت'], ['sun', 'الأحد'], ['mon', 'الاثنين'], ['tue', 'الثلاثاء'], ['wed', 'الأربعاء'], ['thu', 'الخميس'], ['fri', 'الجمعة']];

  return {
    ICONS, icon, store, toasts, toast, dialogs, openDialog, confirmDlg, promptDlg, component, api, ApiError, fail, loadMe, applyMe,
    route, addRoute, readLocation, navigate, setGuard, num, money, date, shortDate, ago, bytes, todayIso, monthsFromToday, parseDate,
    clone, same, debounce, copy, loadScript, slugify, pick, toArabicDigits, waLink, download, TAGS, ALLERGENS, DAYS, boot,
  };
}
