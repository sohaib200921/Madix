// Public café menu: rotating table, text panel, detail view, full list, info and order basket.
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
const D = JSON.parse($('#menu-data').textContent);
const B = JSON.parse($('#menu-boot').textContent);
const html = document.documentElement;
html.classList.remove('no-js');
html.classList.add('js');

/* ------------------------------------------------------------------ icons */
const ICON = {
  list: '<path d="M9 6h11M9 12h11M9 18h11M4.5 6h.01M4.5 12h.01M4.5 18h.01"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 7.6h.01"/>',
  bag: '<path d="M5 8h14l-1.2 11.2a2 2 0 0 1-2 1.8H8.2a2 2 0 0 1-2-1.8z"/><path d="M9 8V6.5a3 3 0 0 1 6 0V8"/>',
  close: '<path d="M6 6l12 12M18 6L6 18"/>',
  back: '<path d="M15 6l-6 6 6 6"/>',
  prev: '<path d="M19 12H5M11 6l-6 6 6 6"/>',
  next: '<path d="M5 12h14M13 6l6 6-6 6"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  minus: '<path d="M5 12h14"/>',
  search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/>',
  spin: '<path d="M20 12a8 8 0 1 1-2.3-5.6"/><path d="M20 4v4h-4"/>',
  phone: '<path d="M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z"/>',
  whatsapp: '<path d="M4 20l1.3-3.9A8 8 0 1 1 8 19.1z"/><path d="M9.2 9.4c.3 2 2.4 4.1 4.4 4.4l1.1-1.1 1.8.8-.3 1.5c-3.6.4-7.6-3.6-7.2-7.2l1.5-.3.8 1.8z"/>',
  instagram: '<rect x="3.5" y="3.5" width="17" height="17" rx="5"/><circle cx="12" cy="12" r="4"/><path d="M17.3 6.7h.01"/>',
  facebook: '<path d="M14 21v-7.5h2.6l.4-3H14V8.6c0-.9.3-1.5 1.6-1.5H17V4.4A20 20 0 0 0 14.8 4C12.6 4 11 5.4 11 7.9v2.6H8.5v3H11V21"/>',
  tiktok: '<path d="M14 3v11.5a3.5 3.5 0 1 1-3-3.46"/><path d="M14 3c.5 2.6 2.2 4 5 4.3"/>',
  snapchat: '<path d="M12 3.5c2.8 0 4.6 2 4.6 4.8v2.3l1.9-.4c.5 0 .7.6.3.9l-1.9 1.2c.6 1.7 1.9 3 3.6 3.5-.3.8-1.6 1-2.6 1.2-.2.6-.2 1.1-.6 1.2l-1.9-.2c-1 0-2 1.5-3.4 1.5s-2.4-1.5-3.4-1.5l-1.9.2c-.4-.1-.4-.6-.6-1.2-1-.2-2.3-.4-2.6-1.2 1.7-.5 3-1.8 3.6-3.5l-1.9-1.2c-.4-.3-.2-.9.3-.9l1.9.4V8.3c0-2.8 1.8-4.8 4.6-4.8z"/>',
  x: '<path d="M4 4l6.6 8.6L4.3 20h1.9l5.3-6.2L16.3 20H20l-7-9.1L19 4h-1.9l-4.9 5.7L7.8 4z"/>',
  web: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/>',
  mail: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M3 7l9 6 9-6"/>',
  pin: '<path d="M12 21s-7-6.2-7-11.5A7 7 0 0 1 19 9.5C19 14.8 12 21 12 21z"/><circle cx="12" cy="9.5" r="2.5"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  wifi: '<path d="M2.5 9a14 14 0 0 1 19 0M5.5 12.5a9.5 9.5 0 0 1 13 0M8.6 16a5 5 0 0 1 6.8 0"/><path d="M12 19.5h.01"/>',
  copy: '<rect x="8" y="8" width="12" height="12" rx="2"/><path d="M16 8V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h2"/>',
  check: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  edit: '<path d="M4 20h4L19 9l-4-4L4 16z"/><path d="M13.5 6.5l4 4"/>',
  sparkle: '<path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z"/>',
  star: '<path d="M12 4l2.4 5 5.4.6-4 3.7 1.1 5.4L12 16l-4.9 2.7 1.1-5.4-4-3.7 5.4-.6z"/>',
  flame: '<path d="M12 21c4 0 6.5-2.6 6.5-6.2 0-4.3-3.6-6.3-4.5-10.3-2.7 1.6-4.4 4.6-4 7.4-1.2-.5-2-1.6-2.3-2.8C6.4 10.6 5.5 12.6 5.5 14.8 5.5 18.4 8 21 12 21z"/>',
  leaf: '<path d="M5 19c0-8 5-13 14-14-1 9-6 14-14 14z"/><path d="M5 19l7-7"/>',
  snow: '<path d="M12 3v18M4.2 7.5l15.6 9M4.2 16.5l15.6-9"/>',
  cup: '<path d="M5 9h11v5a5 5 0 0 1-5 5h-1a5 5 0 0 1-5-5z"/><path d="M16 10h1.5a2.5 2.5 0 0 1 0 5H16"/><path d="M9 3.5c-.6.8-.6 1.7 0 2.5M12 3.5c-.6.8-.6 1.7 0 2.5"/>',
  heart: '<path d="M12 20s-7.5-4.4-7.5-10A4.3 4.3 0 0 1 12 7.4 4.3 4.3 0 0 1 19.5 10c0 5.6-7.5 10-7.5 10z"/>',
  nosugar: '<rect x="6" y="7" width="10" height="10" rx="1.5"/><path d="M4 4l16 16"/>',
  season: '<path d="M12 21V11M12 11c0-4 3-7 7-7 0 4-3 7-7 7zM12 14c0-3-2.4-5.5-6-5.5 0 3.3 2.6 5.5 6 5.5z"/>',
};
const icon = (n, cls = 'i') => `<svg class="${cls}" viewBox="0 0 24 24" aria-hidden="true">${ICON[n] || ''}</svg>`;

/* ------------------------------------------------------------------ text */
const TXT = {
  ar: {
    list: 'المنيو كامل', info: 'عن المكان', order: 'طلبي', add: 'أضف للطلب', added: 'أُضيف للطلب', details: 'التفاصيل',
    back: 'العودة للطاولة', soldout: 'غير متوفر حالياً', soldShort: 'نفذ', search: 'ابحث في المنيو', noResults: 'لا توجد نتائج',
    pairs: 'يُقدَّم مع', ingredients: 'المكونات', allergens: 'مسببات الحساسية', size: 'الحجم', notes: 'عن الحبوب',
    origin: 'المصدر', flavor: 'النكهة', roast: 'التحميص', roast_light: 'فاتح', roast_medium: 'متوسط', roast_dark: 'غامق',
    kcal: 'سعرة', caffeine: 'الكافيين', min: 'دقيقة', total: 'المجموع', table: 'رقم الطاولة', note: 'ملاحظات',
    sendWa: 'أرسل الطلب عبر واتساب', showWaiter: 'اعرض الطلب على النادل', empty: 'طلبك فارغ', newOrder: 'طلب جديد',
    open: 'مفتوح الآن', closed: 'مغلق الآن', closes: 'يغلق', opens: 'يفتح', hours: 'ساعات العمل', closedDay: 'مغلق',
    wifi: 'الواي فاي', network: 'الشبكة', password: 'كلمة المرور', copied: 'تم النسخ', contact: 'تواصل معنا',
    address: 'العنوان', map: 'الخريطة', call: 'اتصال', whatsapp: 'واتساب', website: 'الموقع', email: 'البريد',
    preview: 'معاينة — المنيو غير ظاهر للزبائن', edit: 'تعديل', soon: 'المنيو قيد التجهيز', of: 'من', items: 'صنف',
    qty: 'الكمية', remove: 'حذف', choose: 'اختر', close: 'إغلاق', prev: 'السابق', next: 'التالي', lang: 'English',
    days: { sat: 'السبت', sun: 'الأحد', mon: 'الاثنين', tue: 'الثلاثاء', wed: 'الأربعاء', thu: 'الخميس', fri: 'الجمعة' },
    tags: { new: 'جديد', popular: 'الأكثر طلباً', signature: 'توقيعنا', vegan: 'نباتي', sugar_free: 'بدون سكر', spicy: 'حار',
      hot: 'ساخن', cold: 'بارد', seasonal: 'موسمي' },
    alg: { milk: 'حليب', gluten: 'غلوتين', nuts: 'مكسرات', eggs: 'بيض', soy: 'صويا', sesame: 'سمسم', fish: 'سمك', caffeine: 'كافيين' },
  },
  en: {
    list: 'Full menu', info: 'About', order: 'My order', add: 'Add to order', added: 'Added to your order', details: 'Details',
    back: 'Back to the table', soldout: 'Currently unavailable', soldShort: 'Sold out', search: 'Search the menu', noResults: 'No results',
    pairs: 'Pairs with', ingredients: 'Ingredients', allergens: 'Allergens', size: 'Size', notes: 'About the beans',
    origin: 'Origin', flavor: 'Notes', roast: 'Roast', roast_light: 'Light', roast_medium: 'Medium', roast_dark: 'Dark',
    kcal: 'kcal', caffeine: 'Caffeine', min: 'min', total: 'Total', table: 'Table', note: 'Notes',
    sendWa: 'Send order on WhatsApp', showWaiter: 'Show order to the waiter', empty: 'Your order is empty', newOrder: 'New order',
    open: 'Open now', closed: 'Closed now', closes: 'Closes', opens: 'Opens', hours: 'Opening hours', closedDay: 'Closed',
    wifi: 'Wi-Fi', network: 'Network', password: 'Password', copied: 'Copied', contact: 'Contact',
    address: 'Address', map: 'Map', call: 'Call', whatsapp: 'WhatsApp', website: 'Website', email: 'Email',
    preview: 'Preview — not visible to customers', edit: 'Edit', soon: 'Menu coming soon', of: 'of', items: 'items',
    qty: 'Quantity', remove: 'Remove', choose: 'Choose', close: 'Close', prev: 'Previous', next: 'Next', lang: 'عربي',
    days: { sat: 'Saturday', sun: 'Sunday', mon: 'Monday', tue: 'Tuesday', wed: 'Wednesday', thu: 'Thursday', fri: 'Friday' },
    tags: { new: 'New', popular: 'Popular', signature: 'Signature', vegan: 'Vegan', sugar_free: 'Sugar-free', spicy: 'Spicy',
      hot: 'Hot', cold: 'Cold', seasonal: 'Seasonal' },
    alg: { milk: 'Milk', gluten: 'Gluten', nuts: 'Nuts', eggs: 'Eggs', soy: 'Soy', sesame: 'Sesame', fish: 'Fish', caffeine: 'Caffeine' },
  },
};
const TAG_ICON = { new: 'sparkle', popular: 'heart', signature: 'star', vegan: 'leaf', sugar_free: 'nosugar', spicy: 'flame',
  hot: 'cup', cold: 'snow', seasonal: 'season' };
const DAYS = ['sat', 'sun', 'mon', 'tue', 'wed', 'thu', 'fri'];

/* ------------------------------------------------------------------ helpers */
let L = (() => {
  const saved = (() => { try { return localStorage.getItem('tawla-lang'); } catch (e) { return null; } })();
  const q = new URLSearchParams(location.search).get('lang');
  if (q && D.languages.includes(q)) return q;
  if (saved && D.languages.includes(saved)) return saved;
  return B.lang;
})();
const t = (k) => TXT[L][k] ?? k;
const pick = (o) => (o ? (o[L] || o[L === 'ar' ? 'en' : 'ar'] || '') : '');
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const mod = (a, n) => ((a % n) + n) % n;
const calm = () => document.body.classList.contains('motion-calm') || matchMedia('(prefers-reduced-motion: reduce)').matches;
const store = {
  get(k) { try { return JSON.parse(localStorage.getItem(k)); } catch (e) { return null; } },
  set(k, v) { try { localStorage.setItem(k, JSON.stringify(v)); } catch (e) { /* private mode */ } },
};
function money(n) {
  if (n === null || n === undefined || n === '') return '';
  const c = D.currency;
  const whole = Math.abs(n - Math.round(n)) < 0.0005;
  const num = Number(n).toLocaleString('en-US', { minimumFractionDigits: whole ? 0 : c.decimals, maximumFractionDigits: whole ? 0 : c.decimals });
  const sym = L === 'ar' ? c.symbol_ar : c.symbol_en;
  return c.position === 'before' ? sym + num : num + ' ' + sym;
}
function titleHTML(name) {
  const w = String(name).trim().split(/\s+/);
  if (w.length < 2) return `<span>${esc(name)}</span>`;
  return `<span>${esc(w[0])}</span> <em>${esc(w.slice(1).join(' '))}</em>`;
}
function norm(s) {
  return String(s || '').toLowerCase().normalize('NFKD').replace(/[ً-ٰٟ̀-ͯ]/g, '')
    .replace(/[أإآٱ]/g, 'ا').replace(/ة/g, 'ه').replace(/ى/g, 'ي').replace(/ؤ/g, 'و').replace(/ئ/g, 'ي').replace(/ـ/g, '');
}
let toastTimer = null;
function toast(msg) {
  let el = $('.toast');
  if (!el) { el = document.createElement('div'); el.className = 'toast'; el.setAttribute('role', 'status'); document.body.appendChild(el); }
  el.textContent = msg;
  el.classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.remove('show'), 1800);
}

/* ------------------------------------------------------------------ data */
const itemsById = new Map(D.items.map((it) => [it.id, it]));
const cats = D.categories.map((c) => {
  const all = D.items.filter((it) => it.cat === c.id);
  return { ...c, all, table: all };
});
const order = { enabled: !!D.features.order, phone: String(D.order_phone || '').replace(/[^\d]/g, '') };

/* ------------------------------------------------------------------ state */
const S = {
  cat: 0, items: [], pos: 0, raw: 0, target: 0, vel: 0, base: 0,
  detail: false, sel: null, selFor: -1, shown: -1, interacted: false,
};
const G = { W: 0, H: 0, mode: 'side', R: 0, cx: 0, cy: 0, orbit: 0, plate: 0, focus: 180, s: -1, step: 45, zoom: null, top: 0, panelBox: null };
const SLOTS = 8;
const wrap = () => S.items.length >= SLOTS;

/* ------------------------------------------------------------------ DOM */
const root = $('#menu');
const body = document.body;
let el = {};

// the café's logo in the header: see-through logos are drawn as they are, others as a rounded badge
function logoImg(logo) {
  const sizes = Math.min(300, Math.round(60 * Math.max(0.1, logo.w / Math.max(1, logo.h))));
  return `<img class="brand-logo${logo.alpha ? '' : ' solid'}" src="${esc(logo.sm)}" srcset="${esc(logo.sm)} 320w, ${esc(logo.md)} 640w" sizes="${sizes}px" width="${logo.w}" height="${logo.h}" alt="">`;
}
// logo size and "logo only" (the name stays for screen readers)
function applyBrand() {
  const a = $('.brand', root);
  if (!a) return;
  const b = D.cafe.brand || {};
  a.classList.remove('sz-s', 'sz-m', 'sz-l');
  a.classList.add('sz-' + (['s', 'm', 'l'].includes(b.size) ? b.size : 'm'));
  a.classList.toggle('logo-only', !!D.cafe.logo && b.mode === 'logo');
}

function build() {
  const logo = D.cafe.logo;
  root.innerHTML = `
    ${D.offers.length ? `<div class="offers" role="note">${icon('sparkle')}<span class="t"></span><button class="x" type="button" aria-label="${esc(t('close'))}">${icon('close')}</button></div>` : ''}
    <header class="top">
      <a class="brand" href="${esc(location.pathname)}">
        ${logo ? logoImg(logo) : ''}
        <span class="brand-name"></span>
      </a>
      <nav class="cats" role="tablist"></nav>
      <div class="actions"></div>
    </header>
    <nav class="mcats" role="tablist"></nav>
    <section class="stage" aria-hidden="true">
      <div class="zoom">
        <div class="disc-shadow"></div>
        <img class="disc" alt="" draggable="false" src="${esc(B.textures.table)}">
        <div class="centre"></div>
        <div class="plates"></div>
      </div>
    </section>
    <section class="panel" aria-live="polite">
      <div class="scroll">
        <button class="back" type="button">${icon('back')}<span></span></button>
        <div class="fx kicker"></div>
        <h1 class="fx title"></h1>
        <div class="fx badges"></div>
        <p class="fx desc"></p>
        <div class="fx dt"></div>
        <div class="fx buy"></div>
        <div class="fx pairwrap"></div>
      </div>
    </section>
    <div class="ctrl">
      <button class="nav prev" type="button">${icon('prev')}</button>
      <button class="nav next" type="button">${icon('next')}</button>
      <span class="spin" aria-hidden="true">${icon('spin')}</span>
    </div>
    <div class="dsheet" role="dialog" aria-modal="false"><div class="grab"></div><div class="inner"></div></div>
    ${B.powered ? `<a class="foot-powered" href="${esc(B.powered.url)}" target="_blank" rel="noopener">${esc(B.powered.name)}</a>` : ''}
  `;
  el = {
    offers: $('.offers', root), brandName: $('.brand-name', root), cats: $('.cats', root), mcats: $('.mcats', root),
    actions: $('.actions', root), stage: $('.stage', root), zoom: $('.zoom', root), disc: $('.disc', root),
    discShadow: $('.disc-shadow', root), centre: $('.centre', root), plates: $('.plates', root), panel: $('.panel', root),
    scroll: $('.panel .scroll', root), back: $('.back', root), kicker: $('.kicker', root), title: $('.title', root),
    badges: $('.badges', root), desc: $('.desc', root), dt: $('.panel .dt', root), buy: $('.panel .buy', root),
    pair: $('.pairwrap', root), ctrl: $('.ctrl', root), prev: $('.nav.prev', root), next: $('.nav.next', root),
    dsheet: $('.dsheet', root), dinner: $('.dsheet .inner', root),
  };
  applyBrand();
  if (B.textures.backdrop) body.style.setProperty('--bd', `url("${B.textures.backdrop}")`);
  if (B.textures.mat) root.style.setProperty('--mat-tex', `url("${B.textures.mat}")`);
  if (D.offers.length) body.classList.add('has-offers');
  if (B.blocked && !B.preview) {
    const bar = document.createElement('div');
    bar.className = 'preview-bar';
    bar.textContent = t('preview');
    body.appendChild(bar);
    body.classList.add('has-preview-bar');
  }
  if (B.edit) {
    const a = document.createElement('a');
    a.className = 'edit-pill';
    a.href = '/panel';
    a.innerHTML = `${icon('edit')}<span>${esc(t('edit'))}</span>`;
    body.appendChild(a);
  }
  buildPlates();
  bind();
}

function renderChrome() {
  html.lang = L;
  html.dir = L === 'ar' ? 'rtl' : 'ltr';
  document.title = pick(D.cafe.name) + (pick(D.cafe.tagline) ? ' — ' + pick(D.cafe.tagline) : '');
  el.brandName.textContent = pick(D.cafe.name);
  const catBtns = cats.map((c, i) => `<button class="cat${i === S.cat ? ' on' : ''}" type="button" role="tab" aria-selected="${i === S.cat}" data-cat="${i}">${esc(pick(c.name))}</button>`).join('');
  el.cats.innerHTML = catBtns;
  el.mcats.innerHTML = catBtns;
  const acts = [];
  if (D.languages.length > 1) acts.push(`<button class="ibtn" type="button" data-act="lang" aria-label="${esc(t('lang'))}"><span class="lang">${L === 'ar' ? 'EN' : 'ع'}</span></button>`);
  if (D.features.list !== false) acts.push(`<button class="ibtn" type="button" data-act="list" aria-label="${esc(t('list'))}">${icon('list')}</button>`);
  if (D.features.info !== false) acts.push(`<button class="ibtn" type="button" data-act="info" aria-label="${esc(t('info'))}">${icon('info')}</button>`);
  if (order.enabled) {
    acts.push(`<button class="cta" type="button" data-act="cart">${icon('bag')}<span class="lbl-cta">${esc(t('order'))}</span><span class="n" hidden>0</span></button>`);
  } else {
    const c = D.cafe.contact || {};
    if (D.cta === 'whatsapp' && (c.whatsapp || c.phone)) acts.push(`<a class="cta" href="https://wa.me/${esc(String(c.whatsapp || c.phone).replace(/\D/g, ''))}" target="_blank" rel="noopener">${icon('whatsapp')}<span class="lbl-cta">${esc(t('whatsapp'))}</span></a>`);
    else if (D.cta === 'call' && c.phone) acts.push(`<a class="cta" href="tel:${esc(c.phone)}">${icon('phone')}<span class="lbl-cta">${esc(t('call'))}</span></a>`);
    else if (D.cta === 'map' && D.cafe.map_url) acts.push(`<a class="cta" href="${esc(D.cafe.map_url)}" target="_blank" rel="noopener">${icon('pin')}<span class="lbl-cta">${esc(t('map'))}</span></a>`);
  }
  el.actions.innerHTML = acts.join('');
  $('span', el.back).textContent = t('back');
  el.prev.setAttribute('aria-label', t('prev'));
  el.next.setAttribute('aria-label', t('next'));
  updateCartCount(false);
  startOffers();
}

/* ------------------------------------------------------------------ offers */
let offerTimer = null;
let offerIdx = 0;
function startOffers() {
  if (!el.offers) return;
  if (store.get('tawla-offers-hidden-' + D.cafe.id) === new Date().toDateString()) { hideOffers(); return; }
  const span = $('.t', el.offers);
  const show = () => { span.textContent = pick(D.offers[offerIdx % D.offers.length].text); };
  clearInterval(offerTimer);
  show();
  if (D.offers.length > 1) {
    offerTimer = setInterval(() => {
      span.classList.add('out');
      setTimeout(() => { offerIdx++; show(); span.classList.remove('out'); }, 380);
    }, 6000);
  }
}
function hideOffers() {
  if (!el.offers) return;
  clearInterval(offerTimer);
  el.offers.remove();
  el.offers = null;
  body.classList.remove('has-offers');
  layout();
}

/* ------------------------------------------------------------------ geometry */
function measure() {
  const W = root.clientWidth || innerWidth;
  const H = root.clientHeight || innerHeight;
  const rtl = L === 'ar';
  const side = W >= 820 && W / H >= 1.05;
  const top = (el.offers ? 30 : 0) + (body.classList.contains('has-preview-bar') ? 28 : 0);
  Object.assign(G, { W, H, top, mode: side ? 'side' : 'bottom', step: 45 });
  if (side) {
    // keep every plate below the header: the outer edge of the orbit is 0.86 R from the centre
    const hb = $('.top', root).getBoundingClientRect().bottom;
    let R = Math.max(Math.min(H * 0.56, W * 0.34), Math.min(260, H * 0.6));
    R = Math.min(R, Math.max(((H - hb) / 2 - 6) / 0.86, H * 0.5));
    G.R = R; G.orbit = R * 0.66; G.plate = R * 0.4;
    G.cy = hb + (H - hb) / 2;
    G.cx = rtl ? W * 0.19 : W - W * 0.19;
    G.focus = rtl ? 0 : 180;
    G.s = rtl ? 1 : -1;
  } else {
    // text on top, table below: the focused plate sits just under the text, the table edge never runs behind it
    const hb = $('.top', root).getBoundingClientRect().bottom;
    G.panelTop = hb + 54;
    const title = clamp(W * 0.086, 30, 52);
    const content = 258 + title * 1.3;
    const pMax = Math.min(W * 0.43, H * 0.3, 300);
    const p = clamp((H - 26 - G.panelTop - content) / 1.438, Math.min(112, pMax), pMax);
    G.plate = p; G.R = p / 0.44; G.orbit = G.R * 0.64;
    G.cx = W / 2;
    const fy = Math.min(G.panelTop + content + 8 + 0.818 * p, H - p * 0.62 - 18);
    G.cy = fy + G.orbit;
    G.focus = 270;
    G.s = rtl ? -1 : 1;
  }
}

function layout() {
  measure();
  root.classList.toggle('side', G.mode === 'side');
  root.classList.toggle('bottom', G.mode === 'bottom');
  const d = G.R * 2;
  for (const n of [el.disc, el.discShadow]) {
    n.style.width = n.style.height = d + 'px';
  }
  el.discShadow.style.transform = `translate(${G.cx - G.R}px, ${G.cy - G.R}px)`;
  const cs = G.R * 0.62;
  el.centre.style.width = el.centre.style.height = cs + 'px';
  el.centre.style.transform = `translate(${G.cx - cs / 2}px, ${G.cy - cs / 2}px)`;
  el.plates.style.setProperty('--p', G.plate + 'px');
  plates.forEach((p) => { p.im.sizes = p.sh.sizes = Math.round(G.plate * 1.15) + 'px'; });
  const headerBottom = $('.top', root).getBoundingClientRect().bottom;
  const rtl = L === 'ar';
  if (G.mode === 'side') {
    const start = clamp(G.W * 0.06, 20, 110);
    const tableEdge = rtl ? G.W - (G.cx + G.R) : G.cx - G.R;
    const pw = clamp(tableEdge - start - 28, 260, 600);
    el.panel.style.cssText = `--panel-w:${pw}px;`;
    el.panel.style.paddingTop = Math.round(headerBottom + 18) + 'px';
    if (el.ctrl.parentNode !== el.scroll) el.scroll.appendChild(el.ctrl);
    el.ctrl.style.top = '';
    el.ctrl.classList.remove('off');
    G.panelBox = { start, w: pw };
  } else {
    el.mcats.style.top = Math.round(headerBottom + 4) + 'px';
    const fy = G.cy - G.orbit;
    const h = Math.max(96, fy - G.plate / 2 - 14 - G.panelTop);
    el.panel.style.cssText = `top:${Math.round(G.panelTop)}px;height:${Math.round(h)}px;max-width:640px;margin:0 auto;`;
    if (el.ctrl.parentNode !== root) root.appendChild(el.ctrl);
    // arrows sit on the table just under the focused plate, only where there is room for them
    const ct = fy + G.plate / 2 + 14;
    el.ctrl.style.top = Math.round(ct) + 'px';
    el.ctrl.classList.toggle('off', ct + 46 > G.H - 10);
    G.panelBox = null;
  }
  render();
  fitPanel();
  applyZoom(true);
}
// if an item's text would run into the table (or past a short screen), drop the least important parts until it fits
function fitPanel() {
  const set = (n) => { for (let i = 1; i <= 5; i++) el.panel.classList.toggle('fit' + i, i <= n); };
  set(0);
  if (G.mode !== 'bottom' && S.detail) return;
  for (let n = 1; n <= 5 && el.scroll.scrollHeight > el.scroll.clientHeight + 2; n++) set(n);
}

/* ------------------------------------------------------------------ plates */
let plates = [];
function buildPlates() {
  el.plates.innerHTML = '';
  plates = [];
  for (let j = 0; j < SLOTS; j++) {
    const b = document.createElement('button');
    b.type = 'button';
    b.className = 'plate';
    b.tabIndex = -1;
    b.hidden = true;
    b.innerHTML = '<span class="lift"><span class="mat"></span><img class="sh" alt="" draggable="false" decoding="async"><img class="im" alt="" draggable="false" decoding="async"><span class="ph"><span></span></span><span class="so"></span></span>';
    el.plates.appendChild(b);
    plates.push({ el: b, im: $('.im', b), sh: $('.sh', b), ph: $('.ph span', b), so: $('.so', b), lift: $('.lift', b), k: null, item: null });
  }
}
function setPlateItem(p, it) {
  if (p.item === it) return;
  p.item = it;
  if (!it) { p.el.hidden = true; return; }
  p.el.hidden = false;
  const img = it.img;
  p.el.classList.toggle('noimg', !img);
  p.el.classList.toggle('photo', !!img && !img.cutout);
  p.el.classList.toggle('soldout', !it.available);
  p.so.textContent = t('soldShort');
  if (img) {
    const srcset = `${img.sm} 320w, ${img.md} 640w, ${img.lg} 1200w`;
    for (const n of [p.im, p.sh]) { n.srcset = srcset; n.src = img.md; }
    p.sh.style.display = img.shadow === false ? 'none' : '';
  } else {
    for (const n of [p.im, p.sh]) { n.removeAttribute('srcset'); n.removeAttribute('src'); }
    p.ph.textContent = pick(it.name).trim().charAt(0);
  }
}
function centerIndex() { return Math.round(S.pos); }
function currentIdx() { return S.items.length ? mod(centerIndex(), S.items.length) : -1; }
function render() {
  const n = S.items.length;
  const c = centerIndex();
  const lo = c - Math.floor(SLOTS / 2) + 1;
  const rad = Math.PI / 180;
  const fadeBack = n > SLOTS;
  const margin = G.plate * 0.7;
  for (let j = 0; j < SLOTS; j++) {
    const p = plates[j];
    const k = lo + mod(j - lo, SLOTS);
    let it = null;
    if (n) {
      if (wrap()) it = S.items[mod(k, n)];
      else if (k >= 0 && k < n) it = S.items[k];
    }
    setPlateItem(p, it);
    p.k = k;
    p.el.dataset.k = k;
    if (!it) continue;
    p.el.classList.toggle('dim', S.detail && k !== c);
    const rel = (k - S.pos) * G.step;
    const a = (G.focus + G.s * rel) * rad;
    const x = G.cx + G.orbit * Math.cos(a);
    const y = G.cy + G.orbit * Math.sin(a);
    p.el.style.transform = `translate3d(${x.toFixed(1)}px, ${y.toFixed(1)}px, 0)`;
    p.el.style.setProperty('--r', (G.s * rel).toFixed(2) + 'deg');
    let op = 1;
    if (fadeBack) op = clamp((158 - Math.abs(rel)) / 22, 0, 1);
    p.el.style.opacity = op < 1 ? op.toFixed(3) : '';
    const off = !G.zoom && (x < -margin || x > G.W + margin || y < -margin || y > G.H + margin);
    p.el.style.visibility = off || op === 0 ? 'hidden' : '';
  }
  el.disc.style.transform = `translate(${G.cx - G.R}px, ${G.cy - G.R}px) rotate(${(S.base - G.s * S.pos * G.step).toFixed(2)}deg)`;
  updatePanel();
}

/* ------------------------------------------------------------------ motion */
let raf = 0;
let last = 0;
function stopAnim() { if (raf) cancelAnimationFrame(raf); raf = 0; }
function settleTo(target, v0 = 0) {
  const n = S.items.length;
  if (!n) return;
  if (!wrap()) target = clamp(target, 0, n - 1);
  S.target = target;
  S.vel = v0;
  S.raw = S.pos;
  root.classList.add('moving');
  if (!raf) { last = performance.now(); raf = requestAnimationFrame(tick); }
}
function tick(ts) {
  const dt = Math.min(0.034, Math.max(0.001, (ts - last) / 1000));
  last = ts;
  const k = calm() ? 420 : 170;
  const c = 2 * Math.sqrt(k) * (calm() ? 1 : 0.9);
  const acc = -k * (S.pos - S.target) - c * S.vel;
  S.vel += acc * dt;
  S.pos += S.vel * dt;
  if (Math.abs(S.pos - S.target) < 0.0008 && Math.abs(S.vel) < 0.004) {
    S.pos = S.raw = S.target;
    S.vel = 0;
    raf = 0;
    render();
    root.classList.remove('moving');
    return;
  }
  render();
  raf = requestAnimationFrame(tick);
}
function go(delta) {
  if (!S.items.length) return;
  S.interacted = true;
  const base = raf ? S.target : Math.round(S.pos);
  settleTo(base + delta, 0);
}
function goToIndex(i) {
  const n = S.items.length;
  if (!n) return;
  if (!wrap()) { settleTo(i); return; }
  const cur = raf ? S.target : Math.round(S.pos);
  let d = mod(i - cur, n);
  if (d > n / 2) d -= n;
  settleTo(cur + d);
}
function bounded(p) {
  if (wrap() || !S.items.length) return p;
  const max = S.items.length - 1;
  const rb = (x) => (x * 0.55) / (1 + x * 1.6);
  if (p < 0) return -rb(-p);
  if (p > max) return max + rb(p - max);
  return p;
}

/* ------------------------------------------------------------------ categories */
let swapTimer = null;
function setCategory(i, opts = {}) {
  const same = i === S.cat && S.items.length;
  const c = cats[i];
  if (!c) return;
  const startIdx = opts.item ? Math.max(0, c.table.indexOf(opts.item)) : 0;
  $$('.cat', root).forEach((b) => {
    const on = +b.dataset.cat === i;
    b.classList.toggle('on', on);
    b.setAttribute('aria-selected', on);
    if (on && b.parentNode.scrollWidth > b.parentNode.clientWidth) {
      b.scrollIntoView({ block: 'nearest', inline: 'center', behavior: calm() ? 'auto' : 'smooth' });
    }
  });
  if (same) { if (opts.item) goToIndex(startIdx); if (opts.detail) setTimeout(() => openDetail(), calm() ? 50 : 420); return; }
  S.cat = i;
  const apply = () => {
    stopAnim();
    S.items = c.table;
    S.base += G.s * G.step * 1.5;
    if (!calm()) {
      el.disc.style.transition = 'transform .7s cubic-bezier(.25,.7,.2,1)';
      setTimeout(() => { el.disc.style.transition = ''; }, 720);
    }
    S.pos = S.raw = S.target = startIdx;
    S.vel = 0;
    S.sel = null;
    S.selFor = -1;
    plates.forEach((p) => { p.item = undefined; });
    S.shown = -1;
    root.classList.remove('swap-out');
    if (!calm()) {
      root.classList.add('swap-pre');
      plates.forEach((p) => { p.lift.style.setProperty('--d', (Math.abs(p.k - startIdx) * 0.06).toFixed(2) + 's'); });
    }
    render();
    updatePanel(true);
    if (!calm()) {
      void root.offsetWidth;
      root.classList.remove('swap-pre');
      setTimeout(() => plates.forEach((p) => p.lift.style.removeProperty('--d')), 900);
    }
    if (opts.detail) setTimeout(() => openDetail(), calm() ? 50 : 520);
  };
  clearTimeout(swapTimer);
  if (!S.items.length || calm()) { apply(); return; }
  plates.forEach((p) => { p.lift.style.setProperty('--d', (Math.abs(p.k - S.pos) * 0.04).toFixed(2) + 's'); });
  root.classList.add('swap-out');
  el.panel.querySelectorAll('.fx').forEach((n) => n.classList.add('out'));
  swapTimer = setTimeout(apply, 300);
}

/* ------------------------------------------------------------------ panel */
let panelTimer = null;
function updatePanel(force) {
  const idx = currentIdx();
  if (!force && idx === S.shown) return;
  const first = S.shown === -1;
  S.shown = idx;
  const fx = $$('.fx', el.panel);
  clearTimeout(panelTimer);
  if (first || calm()) { fillPanel(); fx.forEach((n) => n.classList.remove('out', 'pre')); return; }
  fx.forEach((n) => n.classList.add('out'));
  panelTimer = setTimeout(() => {
    fillPanel();
    fx.forEach((n) => { n.classList.remove('out'); n.classList.add('pre'); });
    void el.panel.offsetWidth;
    fx.forEach((n) => n.classList.remove('pre'));
  }, 170);
}
function current() { const i = currentIdx(); return i >= 0 ? S.items[i] : null; }
function priceHTML(it) {
  if (it.sizes && it.sizes.length) {
    return `<div class="price">${it.sizes.map((z) => `<span class="sz">${esc(pick(z.name))} <b>${esc(money(z.price))}</b></span>`).join('<span class="sep">·</span>')}</div>`;
  }
  if (it.price === null) return '';
  return `<div class="price"><b>${esc(money(it.price))}</b>${it.old_price ? `<s>${esc(money(it.old_price))}</s>` : ''}</div>`;
}
function badgesHTML(it) {
  return (it.tags || []).filter((x) => TXT[L].tags[x]).map((x) => `<span class="badge">${icon(TAG_ICON[x] || 'sparkle')}${esc(TXT[L].tags[x])}</span>`).join('');
}
function hasChoices(it) { return (it.sizes && it.sizes.length > 1) || (it.options && it.options.length); }
function fillPanel() {
  const it = current();
  const c = cats[S.cat];
  if (!it || !c) return;
  const n = S.items.length;
  const idx = currentIdx();
  el.kicker.innerHTML = `<span>${esc(pick(c.name))}</span><span class="k-num">${idx + 1} / ${n}</span>`
    + (n <= 12 ? `<span class="dash">${S.items.map((_, i) => `<i${i === idx ? ' class="on"' : ''}></i>`).join('')}</span>` : '');
  el.title.innerHTML = titleHTML(pick(it.name));
  el.badges.innerHTML = badgesHTML(it);
  el.badges.hidden = !el.badges.innerHTML;
  const d = pick(it.desc);
  el.desc.textContent = d;
  el.desc.hidden = !d;
  const detailHere = S.detail && G.mode === 'side';
  el.dt.innerHTML = detailHere ? detailHTML(it) : '';
  el.buy.innerHTML = detailHere ? buyHTML(it) : `${priceHTML(it)}${it.available
    ? (order.enabled ? `<button class="btn primary" type="button" data-act="${hasChoices(it) ? 'details' : 'quick-add'}">${icon('plus')}${esc(t('add'))}</button>` : '')
    + `<button class="btn ghost" type="button" data-act="details">${esc(t('details'))}</button>`
    : `<span class="soldtxt">${esc(t('soldout'))}</span><button class="btn ghost" type="button" data-act="details">${esc(t('details'))}</button>`}`;
  const pr = it.pairing && D.features.pairing !== false ? itemsById.get(it.pairing) : null;
  el.pair.innerHTML = pr && !detailHere ? `<button class="pair" type="button" data-pair="${pr.id}"><span class="sw"></span><span>${esc(t('pairs'))}</span><b>${esc(pick(pr.name))}</b></button>` : '';
  if (!wrap()) {
    el.prev.disabled = idx <= 0;
    el.next.disabled = idx >= n - 1;
  } else {
    el.prev.disabled = el.next.disabled = false;
  }
  fitPanel();
  if (S.detail && G.mode === 'bottom') fillSheet();
  if (S.detail) track(it.id);
}

/* ------------------------------------------------------------------ detail */
function ensureSel(it) {
  if (S.selFor === it.id && S.sel) return S.sel;
  const opts = {};
  (it.options || []).forEach((g) => { opts[g.id] = g.multi ? [] : (g.choices[0] ? [g.choices[0].id] : []); });
  S.sel = { size: it.sizes && it.sizes.length ? it.sizes[0].id : null, opts, qty: 1 };
  S.selFor = it.id;
  return S.sel;
}
function unitPrice(it, sel) {
  let p = it.price || 0;
  if (it.sizes && it.sizes.length) {
    const z = it.sizes.find((x) => x.id === sel.size) || it.sizes[0];
    p = z.price;
  }
  (it.options || []).forEach((g) => (sel.opts[g.id] || []).forEach((cid) => {
    const ch = g.choices.find((x) => x.id === cid);
    if (ch) p += ch.price || 0;
  }));
  return p;
}
function detailHTML(it) {
  const sel = ensureSel(it);
  const out = [];
  const ing = (it.ingredients && (it.ingredients[L] && it.ingredients[L].length ? it.ingredients[L] : it.ingredients[L === 'ar' ? 'en' : 'ar'])) || [];
  if (ing.length) out.push(`<div class="chips">${ing.map((x) => `<span class="chip">${esc(x)}</span>`).join('')}</div>`);
  const nt = it.notes || {};
  const rows = [[t('origin'), L === 'ar' ? nt.origin_ar || nt.origin_en : nt.origin_en || nt.origin_ar],
    [t('flavor'), L === 'ar' ? nt.flavor_ar || nt.flavor_en : nt.flavor_en || nt.flavor_ar],
    [t('roast'), nt.roast ? t('roast_' + nt.roast) : '']].filter((r) => r[1]);
  if (rows.length) out.push(`<div class="sec"><span class="lbl">${esc(t('notes'))}</span><dl class="notes">${rows.map((r) => `<dt>${esc(r[0])}</dt><dd>${esc(r[1])}</dd>`).join('')}</dl></div>`);
  if (it.sizes && it.sizes.length > 1) {
    out.push(`<div class="sec"><span class="lbl">${esc(t('size'))}</span><div class="opts" role="radiogroup">${it.sizes.map((z) => `<button type="button" class="opt${sel.size === z.id ? ' on' : ''}" role="radio" aria-checked="${sel.size === z.id}" data-size="${esc(z.id)}">${esc(pick(z.name))}<small>${esc(money(z.price))}</small></button>`).join('')}</div></div>`);
  }
  (it.options || []).forEach((g) => {
    out.push(`<div class="sec"><span class="lbl">${esc(pick(g.name))}</span><div class="opts" role="${g.multi ? 'group' : 'radiogroup'}">${g.choices.map((ch) => {
      const on = (sel.opts[g.id] || []).includes(ch.id);
      return `<button type="button" class="opt${on ? ' on' : ''}" role="${g.multi ? 'checkbox' : 'radio'}" aria-checked="${on}" data-g="${esc(g.id)}" data-c="${esc(ch.id)}">${esc(pick(ch.name))}${ch.price ? `<small>+${esc(money(ch.price))}</small>` : ''}</button>`;
    }).join('')}</div></div>`);
  });
  const meta = [];
  if (it.calories !== null && it.calories !== undefined) meta.push(`<span>${icon('flame')}${it.calories} ${esc(t('kcal'))}</span>`);
  if (it.caffeine !== null && it.caffeine !== undefined) meta.push(`<span>${esc(t('caffeine'))} <span class="beans">${[1, 2, 3].map((x) => `<i${x <= it.caffeine ? ' class="on"' : ''}></i>`).join('')}</span></span>`);
  if (it.prep) meta.push(`<span>${icon('clock')}${it.prep} ${esc(t('min'))}</span>`);
  if (meta.length) out.push(`<div class="sec meta">${meta.join('')}</div>`);
  if (it.allergens && it.allergens.length) {
    out.push(`<div class="sec"><span class="lbl">${esc(t('allergens'))}</span><div class="chips">${it.allergens.map((a) => `<span class="chip">${esc(TXT[L].alg[a] || a)}</span>`).join('')}</div></div>`);
  }
  const pr = it.pairing && D.features.pairing !== false ? itemsById.get(it.pairing) : null;
  if (pr) {
    out.push(`<div class="sec"><span class="lbl">${esc(t('pairs'))}</span><button type="button" class="pair-card" data-pair="${pr.id}">${pr.img ? `<img src="${esc(pr.img.sm)}" alt="">` : '<span class="pi"></span>'}<div><b>${esc(pick(pr.name))}</b><small>${esc(pr.sizes && pr.sizes.length ? money(pr.sizes[0].price) : money(pr.price))}</small></div></button></div>`);
  }
  return out.join('');
}
function buyHTML(it) {
  if (!it.available) return `${priceHTML(it)}<span class="soldtxt">${esc(t('soldout'))}</span>`;
  if (!order.enabled) return priceHTML(it);
  const sel = ensureSel(it);
  const total = unitPrice(it, sel) * sel.qty;
  return `<div class="qty"><button type="button" data-qty="-1" aria-label="-">${icon('minus')}</button><span>${sel.qty}</span><button type="button" data-qty="1" aria-label="+">${icon('plus')}</button></div>
    <button class="btn primary" type="button" data-act="add">${icon('plus')}${esc(t('add'))} · ${esc(money(total))}</button>`;
}
function fillSheet() {
  const it = current();
  if (!it) return;
  el.dinner.innerHTML = `
    <div class="kicker">${esc(pick(cats[S.cat].name))}</div>
    <h2 class="title">${titleHTML(pick(it.name))}</h2>
    ${badgesHTML(it) ? `<div class="badges">${badgesHTML(it)}</div>` : ''}
    ${pick(it.desc) ? `<p class="desc">${esc(pick(it.desc))}</p>` : ''}
    <div class="dt">${detailHTML(it)}</div>
    <div class="buy">${buyHTML(it)}</div>`;
  el.dinner.scrollTop = 0;
}
function refreshBuy() {
  const it = current();
  if (!it) return;
  if (G.mode === 'side') {
    el.dt.innerHTML = detailHTML(it);
    el.buy.innerHTML = buyHTML(it);
  } else {
    const st = el.dinner.scrollTop;
    fillSheet();
    el.dinner.scrollTop = st;
  }
}
function openDetail() {
  if (S.detail || !current()) return;
  S.detail = true;
  S.interacted = true;
  pushLayer('detail');
  root.classList.add('is-detail');
  render();
  if (G.mode === 'bottom') {
    fillSheet();
    el.dsheet.classList.add('open');
  }
  updatePanel(true);
  applyZoom();
}
function closeDetail() {
  if (!S.detail) return;
  S.detail = false;
  root.classList.remove('is-detail');
  el.dsheet.classList.remove('open');
  plates.forEach((p) => p.el.classList.remove('dim'));
  applyZoom();
  updatePanel(true);
}
function applyZoom(instant) {
  const z = el.zoom;
  if (!S.detail) {
    G.zoom = null;
    z.style.transform = '';
    plates.forEach((p) => { p.im.sizes = p.sh.sizes = Math.round(G.plate * 1.15) + 'px'; });
    return;
  }
  const a = G.focus * Math.PI / 180;
  const fx = G.cx + G.orbit * Math.cos(a);
  const fy = G.cy + G.orbit * Math.sin(a);
  let tx;
  let ty;
  let k;
  if (G.mode === 'side' && G.panelBox) {
    const rtl = L === 'ar';
    const panelEdge = G.panelBox.start + G.panelBox.w;
    const free = G.W - panelEdge;
    tx = rtl ? free / 2 : panelEdge + free / 2;
    ty = G.top + (G.H - G.top) / 2;
    k = clamp(Math.min((G.H - G.top) * 0.6, free * 0.66) / G.plate, 1.2, 2.4);
  } else {
    const headerBottom = $('.top', root).getBoundingClientRect().bottom;
    const sheetTop = G.H * 0.38;
    tx = G.W / 2;
    ty = (headerBottom + sheetTop) / 2;
    k = clamp(Math.min((sheetTop - headerBottom) * 0.9, G.W * 0.72) / G.plate, 1, 2.2);
  }
  G.zoom = { k, ox: tx - fx * k, oy: ty - fy * k };
  if (instant) z.style.transition = 'none';
  z.style.transform = `translate(${G.zoom.ox.toFixed(1)}px, ${G.zoom.oy.toFixed(1)}px) scale(${k.toFixed(3)})`;
  if (instant) { void z.offsetWidth; z.style.transition = ''; }
  const sizes = Math.round(G.plate * k * 1.1) + 'px';
  plates.forEach((p) => { if (Math.abs(p.k - S.pos) < 1.5) p.im.sizes = sizes; });
  render();
}
const tracked = new Set();
function track(id) {
  if (tracked.has(id) || B.preview || B.edit) return;
  tracked.add(id);
  try {
    fetch('/api/track', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ item: id }), keepalive: true, credentials: 'omit' }).catch(() => {});
  } catch (e) { /* ignore */ }
}
function jumpTo(id, detail) {
  const it = itemsById.get(id);
  if (!it) return;
  const ci = cats.findIndex((c) => c.table.includes(it));
  if (ci >= 0) {
    if (ci === S.cat) {
      goToIndex(S.items.indexOf(it));
      if (detail && !S.detail) setTimeout(() => openDetail(), calm() ? 30 : 380);
    } else {
      setCategory(ci, { item: it, detail });
    }
  }
}

/* ------------------------------------------------------------------ input */
let drag = null;
function pointerAngle(e) {
  const cx = G.zoom ? G.cx * G.zoom.k + G.zoom.ox : G.cx;
  const cy = G.zoom ? G.cy * G.zoom.k + G.zoom.oy : G.cy;
  return Math.atan2(e.clientY - cy, e.clientX - cx) * 180 / Math.PI;
}
function bind() {
  const st = el.stage;
  st.addEventListener('pointerdown', (e) => {
    if (e.button !== 0 || !S.items.length) return;
    stopAnim();
    el.disc.style.transition = '';
    const a = pointerAngle(e);
    drag = { id: e.pointerId, x: e.clientX, y: e.clientY, a, moved: false, t: performance.now(), plate: e.target.closest('.plate'), samples: [[performance.now(), S.pos]] };
    S.raw = S.pos;
    try { st.setPointerCapture(e.pointerId); } catch (err) { /* ignore */ }
  });
  st.addEventListener('pointermove', (e) => {
    if (!drag || e.pointerId !== drag.id) return;
    if (!drag.moved) {
      if (Math.hypot(e.clientX - drag.x, e.clientY - drag.y) < 7) return;
      drag.moved = true;
      S.interacted = true;
      st.classList.add('dragging');
      root.classList.add('moving');
      drag.a = pointerAngle(e);
      return;
    }
    const a = pointerAngle(e);
    let d = a - drag.a;
    if (d > 180) d -= 360;
    if (d < -180) d += 360;
    drag.a = a;
    S.raw -= d / (G.s * G.step);
    S.pos = bounded(S.raw);
    const now = performance.now();
    drag.samples.push([now, S.pos]);
    if (drag.samples.length > 8) drag.samples.shift();
    render();
  });
  const end = (e) => {
    if (!drag || e.pointerId !== drag.id) return;
    const d = drag;
    drag = null;
    st.classList.remove('dragging');
    if (!d.moved) {
      const rounded = Math.abs(S.pos - Math.round(S.pos)) < 0.001;
      if (d.plate && !d.plate.hidden) {
        const k = +d.plate.dataset.k;
        if (k === centerIndex()) {
          if (!rounded) settleTo(k); else root.classList.remove('moving');
          openDetail();
        } else {
          settleTo(k);
        }
      } else {
        if (!rounded) settleTo(Math.round(S.pos)); else root.classList.remove('moving');
        if (S.detail && G.mode === 'side') closeTop();
      }
      return;
    }
    const now = performance.now();
    const s0 = d.samples.find((s) => now - s[0] < 110) || d.samples[0];
    const dt = Math.max(0.016, (now - s0[0]) / 1000);
    const v = (S.pos - s0[1]) / dt;
    let target = Math.round(S.pos + clamp(v * 0.16, -3, 3));
    if (target === Math.round(S.pos) && Math.abs(v) > 1.2) target = Math.round(S.pos) + Math.sign(v);
    settleTo(target, clamp(v, -12, 12));
  };
  st.addEventListener('pointerup', end);
  st.addEventListener('pointercancel', end);

  let wheel = null;
  root.addEventListener('wheel', (e) => {
    if (!S.items.length) return;
    if (e.target.closest('.dsheet')) return;
    const sc = e.target.closest('.scroll');
    if (sc && S.detail && sc.scrollHeight > sc.clientHeight + 2) return;
    e.preventDefault();
    const unit = e.deltaMode === 1 ? 33 : e.deltaMode === 2 ? G.H : 1;
    const horizontal = Math.abs(e.deltaX) > Math.abs(e.deltaY);
    const delta = (horizontal ? e.deltaX * (L === 'ar' ? -1 : 1) : e.deltaY) * unit;
    if (!wheel) { stopAnim(); wheel = { start: S.pos, acc: 0, timer: 0 }; S.interacted = true; root.classList.add('moving'); }
    wheel.acc += delta;
    S.raw = wheel.start + wheel.acc * 0.0045;
    S.pos = bounded(S.raw);
    render();
    clearTimeout(wheel.timer);
    wheel.timer = setTimeout(() => {
      const dir = Math.sign(wheel.acc);
      const p = S.pos;
      const target = dir > 0 ? Math.ceil(p - 0.12) : Math.floor(p + 0.12);
      wheel = null;
      settleTo(target);
    }, 130);
  }, { passive: false });

  document.addEventListener('keydown', (e) => {
    if (e.target.closest('input, textarea, select') || e.metaKey || e.ctrlKey || e.altKey) return;
    if (e.key === 'Escape') { if (layers.length) { e.preventDefault(); closeTop(); } return; }
    if (layers.some((l) => l !== 'detail')) return;
    const rtl = L === 'ar';
    const map = { ArrowDown: 1, ArrowUp: -1, ArrowRight: rtl ? -1 : 1, ArrowLeft: rtl ? 1 : -1 };
    if (map[e.key] !== undefined) { e.preventDefault(); go(map[e.key]); return; }
    if (e.key === 'PageDown') { e.preventDefault(); setCategory(mod(S.cat + 1, cats.length)); return; }
    if (e.key === 'PageUp') { e.preventDefault(); setCategory(mod(S.cat - 1, cats.length)); return; }
    if (e.key === 'Home') { e.preventDefault(); goToIndex(0); return; }
    if (e.key === 'End') { e.preventDefault(); goToIndex(S.items.length - 1); return; }
    if ((e.key === 'Enter' || e.key === ' ') && !e.target.closest('button, a')) { e.preventDefault(); openDetail(); }
  });

  root.addEventListener('click', (e) => {
    const b = e.target.closest('button, a');
    if (!b || b.closest('.stage')) return;
    if (b.dataset.cat !== undefined) { S.interacted = true; if (S.detail) closeTop(); setCategory(+b.dataset.cat); return; }
    if (b.dataset.pair) { jumpTo(+b.dataset.pair, S.detail); return; }
    if (b.dataset.size !== undefined) { ensureSel(current()).size = b.dataset.size; refreshBuy(); return; }
    if (b.dataset.g !== undefined) { toggleOpt(b.dataset.g, b.dataset.c); return; }
    if (b.dataset.qty) { const s = ensureSel(current()); s.qty = clamp(s.qty + +b.dataset.qty, 1, 50); refreshBuy(); return; }
    if (b === el.prev) { go(-1); return; }
    if (b === el.next) { go(1); return; }
    if (b === el.back) { closeTop(); return; }
    if (b.classList.contains('x') && b.closest('.offers')) {
      store.set('tawla-offers-hidden-' + D.cafe.id, new Date().toDateString());
      hideOffers();
      return;
    }
    const act = b.dataset.act;
    if (!act) return;
    if (act === 'lang') setLang(L === 'ar' ? 'en' : 'ar');
    else if (act === 'list') openSheet('list');
    else if (act === 'info') openSheet('info');
    else if (act === 'cart') openSheet('cart');
    else if (act === 'details') openDetail();
    else if (act === 'quick-add') { const it = current(); ensureSel(it); addToCart(it, S.sel); }
    else if (act === 'add') { const it = current(); addToCart(it, ensureSel(it)); }
  });

  // drag the mobile detail sheet down to close it
  let sd = null;
  const grab = $('.grab', el.dsheet);
  grab.addEventListener('pointerdown', (e) => { sd = { y: e.clientY, id: e.pointerId }; grab.setPointerCapture(e.pointerId); el.dsheet.style.transition = 'none'; });
  grab.addEventListener('pointermove', (e) => { if (sd && e.pointerId === sd.id) el.dsheet.style.transform = `translateY(${Math.max(0, e.clientY - sd.y)}px)`; });
  const sdEnd = (e) => {
    if (!sd || e.pointerId !== sd.id) return;
    const dy = e.clientY - sd.y;
    sd = null;
    el.dsheet.style.transition = '';
    el.dsheet.style.transform = '';
    if (dy > 70) closeTop();
  };
  grab.addEventListener('pointerup', sdEnd);
  grab.addEventListener('pointercancel', sdEnd);

  let rz = 0;
  addEventListener('resize', () => { cancelAnimationFrame(rz); rz = requestAnimationFrame(layout); });
  addEventListener('popstate', () => { const top = layers.pop(); if (top) closeLayer(top); afterClose(); });

  // horizontal swipes over the text panel turn the table too (phones)
  let sw = null;
  el.panel.addEventListener('pointerdown', (e) => { if (G.mode === 'bottom' && !e.target.closest('button, a')) sw = { x: e.clientX, y: e.clientY, id: e.pointerId }; });
  el.panel.addEventListener('pointerup', (e) => {
    if (!sw || e.pointerId !== sw.id) return;
    const dx = e.clientX - sw.x;
    const dy = e.clientY - sw.y;
    sw = null;
    if (Math.abs(dx) > 50 && Math.abs(dx) > Math.abs(dy) * 1.5) go((dx < 0) === (L !== 'ar') ? 1 : -1);
  });
  el.panel.addEventListener('pointercancel', () => { sw = null; });
}
function toggleOpt(gid, cid) {
  const it = current();
  const sel = ensureSel(it);
  const g = (it.options || []).find((x) => x.id === gid);
  if (!g) return;
  const cur = sel.opts[gid] || [];
  if (g.multi) sel.opts[gid] = cur.includes(cid) ? cur.filter((x) => x !== cid) : [...cur, cid];
  else sel.opts[gid] = [cid];
  refreshBuy();
}

/* ------------------------------------------------------------------ layers & history */
const layers = [];
let pendingJump = null;
function pushLayer(name) {
  layers.push(name);
  try { history.pushState({ tawla: layers.length }, ''); } catch (e) { /* ignore */ }
}
function closeTop() {
  if (!layers.length) return;
  if (history.state && history.state.tawla) history.back();
  else { closeLayer(layers.pop()); afterClose(); }
}
function afterClose() {
  if (pendingJump === null) return;
  const id = pendingJump;
  pendingJump = null;
  setTimeout(() => jumpTo(id, true), 40);
}
function closeLayer(name) {
  if (name === 'detail') closeDetail();
  else if (name === 'waiter') $('.waiter') && $('.waiter').classList.remove('open');
  else closeSheet(name);
}

/* ------------------------------------------------------------------ sheets */
let scrim = null;
const sheets = {};
let lastFocus = null;
function sheetEl(name) {
  if (sheets[name]) return sheets[name];
  if (!scrim) {
    scrim = document.createElement('div');
    scrim.className = 'scrim';
    scrim.addEventListener('click', () => closeTop());
    document.body.appendChild(scrim);
  }
  const s = document.createElement('section');
  s.className = 'sheet sheet-' + name;
  s.setAttribute('role', 'dialog');
  s.setAttribute('aria-modal', 'true');
  s.innerHTML = '<div class="sh-head"><h2></h2><button class="ibtn x" type="button">' + icon('close') + '</button></div><div class="sh-body"></div><div class="sh-foot" hidden></div>';
  $('.x', s).addEventListener('click', () => closeTop());
  document.body.appendChild(s);
  sheets[name] = s;
  return s;
}
function openSheet(name, opts = {}) {
  const s = sheetEl(name);
  lastFocus = document.activeElement;
  if (layers.includes(name)) return;
  pushLayer(name);
  fillSheetContent(name, opts);
  scrim.classList.add('open');
  s.classList.add('open');
  setTimeout(() => { const f = name === 'list' && G.mode === 'side' ? $('input', s) : $('.x', s); if (f) f.focus({ preventScroll: true }); }, 60);
}
function closeSheet(name) {
  const s = sheets[name];
  if (!s) return;
  s.classList.remove('open');
  if (!layers.some((l) => sheets[l])) scrim.classList.remove('open');
  if (lastFocus && lastFocus.focus) lastFocus.focus({ preventScroll: true });
}
function fillSheetContent(name, opts) {
  const s = sheets[name];
  const head = $('h2', s);
  const bd = $('.sh-body', s);
  const ft = $('.sh-foot', s);
  $('.x', s).setAttribute('aria-label', t('close'));
  ft.hidden = true;
  if (name === 'list') { head.textContent = pick(D.cafe.name); renderList(bd, opts); }
  if (name === 'info') { head.textContent = t('info'); renderInfo(bd); }
  if (name === 'cart') { head.textContent = t('order'); renderCart(bd, ft); }
}

/* list */
function listRow(it, q) {
  const img = it.img;
  const mark = (txt) => {
    const s = esc(txt);
    if (!q) return s;
    const i = norm(txt).indexOf(q);
    return i < 0 || norm(txt).length !== txt.length ? s : esc(txt.slice(0, i)) + '<mark>' + esc(txt.slice(i, i + q.length)) + '</mark>' + esc(txt.slice(i + q.length));
  };
  const price = it.sizes && it.sizes.length ? money(it.sizes[0].price) : money(it.price);
  return `<button type="button" class="lrow${it.available ? '' : ' sold'}" data-id="${it.id}">
    ${img ? `<img class="th${img.cutout ? '' : ' photo'}" src="${esc(img.sm)}" alt="" loading="lazy">` : `<span class="th ph2">${esc(pick(it.name).charAt(0))}</span>`}
    <span class="tx"><b>${mark(pick(it.name))}</b>${pick(it.desc) ? `<span>${mark(pick(it.desc))}</span>` : ''}</span>
    <span class="pr">${esc(it.available ? price : t('soldShort'))}${it.available && it.old_price ? `<s>${esc(money(it.old_price))}</s>` : ''}</span></button>`;
}
function renderList(bd, opts = {}) {
  bd.innerHTML = `<div class="search"><label>${icon('search')}<input type="search" enterkeyhint="search" autocomplete="off" placeholder="${esc(t('search'))}" aria-label="${esc(t('search'))}"></label></div>
    <div class="lcats">${cats.map((c, i) => `<button type="button" class="cat" data-jump="${i}">${esc(pick(c.name))}</button>`).join('')}</div>
    <div class="lres"></div>`;
  const res = $('.lres', bd);
  const input = $('input', bd);
  const draw = () => {
    const q = norm(input.value.trim());
    let html2 = '';
    cats.forEach((c, i) => {
      const rows = c.all.filter((it) => !q || norm(pick(it.name) + ' ' + pick(it.desc) + ' ' + it.name.ar + ' ' + it.name.en).includes(q));
      if (rows.length) html2 += `<section class="lsec" id="lsec-${i}"><h3>${esc(pick(c.name))}<small>${rows.length}</small></h3>${rows.map((it) => listRow(it, q)).join('')}</section>`;
    });
    res.innerHTML = html2 || `<p class="empty">${esc(t('noResults'))}</p>`;
    $('.lcats', bd).hidden = !!q;
  };
  draw();
  input.addEventListener('input', draw);
  bd.onclick = (e) => {
    const j = e.target.closest('[data-jump]');
    if (j) { const sec = $('#lsec-' + j.dataset.jump, bd); if (sec) bd.scrollTo({ top: sec.offsetTop - 70, behavior: calm() ? 'auto' : 'smooth' }); return; }
    const r = e.target.closest('.lrow');
    if (!r) return;
    pendingJump = +r.dataset.id;
    closeTop();
  };
  if (opts.focusId) setTimeout(() => { const r = $(`.lrow[data-id="${opts.focusId}"]`, bd); if (r) r.scrollIntoView({ block: 'center' }); }, 80);
}
/* info */
function nowAt(tz) {
  try {
    const parts = new Intl.DateTimeFormat('en-US', { timeZone: tz, weekday: 'short', hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }).formatToParts(new Date());
    const g = (tp) => (parts.find((p) => p.type === tp) || {}).value;
    const wd = { Sat: 'sat', Sun: 'sun', Mon: 'mon', Tue: 'tue', Wed: 'wed', Thu: 'thu', Fri: 'fri' }[g('weekday')];
    return { day: wd, min: (+g('hour') % 24) * 60 + +g('minute') };
  } catch (e) {
    const d = new Date();
    return { day: ['sun', 'mon', 'tue', 'wed', 'thu', 'fri', 'sat'][d.getDay()], min: d.getHours() * 60 + d.getMinutes() };
  }
}
const toMin = (s) => { const [h, m] = String(s || '0:0').split(':').map(Number); return h * 60 + m; };
function fmtTime(s) {
  const [h, m] = String(s).split(':').map(Number);
  if (L === 'en') return `${((h + 11) % 12) + 1}:${String(m).padStart(2, '0')} ${h < 12 ? 'am' : 'pm'}`;
  return `${((h + 11) % 12) + 1}:${String(m).padStart(2, '0')} ${h < 12 ? 'ص' : 'م'}`;
}
function openState() {
  const hrs = D.cafe.hours || {};
  const now = nowAt(D.cafe.timezone);
  const di = DAYS.indexOf(now.day);
  const today = hrs[now.day];
  const prev = hrs[DAYS[mod(di - 1, 7)]];
  if (prev && prev.open && toMin(prev.to) <= toMin(prev.from) && now.min < toMin(prev.to)) return { open: true, until: prev.to, day: now.day };
  if (today && today.open) {
    const f = toMin(today.from);
    const tt = toMin(today.to);
    const overnight = tt <= f;
    if (now.min >= f && (overnight || now.min < tt)) return { open: true, until: today.to, day: now.day };
    if (now.min < f) return { open: false, next: today.from, day: now.day };
  }
  for (let i = 1; i <= 7; i++) {
    const d = hrs[DAYS[mod(di + i, 7)]];
    if (d && d.open) return { open: false, next: d.from, nextDay: i === 1 ? null : DAYS[mod(di + i, 7)], day: now.day };
  }
  return { open: false, day: now.day };
}
function renderInfo(bd) {
  const c = D.cafe;
  const st = openState();
  const ct = c.contact || {};
  const links = [];
  if (ct.phone) links.push(['phone', `tel:${ct.phone}`, t('call')]);
  if (ct.whatsapp) links.push(['whatsapp', `https://wa.me/${String(ct.whatsapp).replace(/\D/g, '')}`, t('whatsapp')]);
  if (ct.instagram) links.push(['instagram', `https://instagram.com/${ct.instagram}`, '@' + ct.instagram]);
  if (ct.facebook) links.push(['facebook', `https://facebook.com/${ct.facebook}`, 'Facebook']);
  if (ct.tiktok) links.push(['tiktok', `https://www.tiktok.com/@${ct.tiktok}`, 'TikTok']);
  if (ct.snapchat) links.push(['snapchat', `https://www.snapchat.com/add/${ct.snapchat}`, 'Snapchat']);
  if (ct.x) links.push(['x', `https://x.com/${ct.x}`, 'X']);
  if (ct.website) links.push(['web', ct.website, t('website')]);
  if (ct.email) links.push(['mail', `mailto:${ct.email}`, t('email')]);
  const statusTxt = st.open ? `${t('open')} · ${t('closes')} ${fmtTime(st.until)}` : `${t('closed')}${st.next ? ` · ${t('opens')} ${st.nextDay ? TXT[L].days[st.nextDay] + ' ' : ''}${fmtTime(st.next)}` : ''}`;
  bd.innerHTML = `
    ${c.cover ? `<div class="cover" style="background-image:url('${esc(c.cover.md)}')"></div>` : ''}
    ${pick(c.tagline) ? `<p class="about" style="color:var(--text)">${esc(pick(c.tagline))}</p>` : ''}
    ${pick(c.about) ? `<p class="about">${esc(pick(c.about))}</p>` : ''}
    <div class="status${st.open ? ' open' : ''}"><i></i>${esc(statusTxt)}</div>
    <span class="lbl">${esc(t('hours'))}</span>
    <table class="hours"><tbody>${DAYS.map((d) => {
      const h = (c.hours || {})[d] || {};
      return `<tr${d === st.day ? ' class="today"' : ''}><td>${esc(TXT[L].days[d])}</td><td>${h.open ? `${esc(fmtTime(h.from))} – ${esc(fmtTime(h.to))}` : esc(t('closedDay'))}</td></tr>`;
    }).join('')}</tbody></table>
    ${pick(c.address) || c.map_url ? `<div class="sec"><span class="lbl">${esc(t('address'))}</span>${pick(c.address) ? `<div class="addr">${icon('pin')}<span>${esc(pick(c.address))}</span></div>` : ''}${c.map_url ? `<a class="btn ghost" href="${esc(c.map_url)}" target="_blank" rel="noopener">${icon('pin')}${esc(t('map'))}</a>` : ''}</div>` : ''}
    ${c.wifi ? `<div class="sec"><span class="lbl">${esc(t('wifi'))}</span><div class="wifi">${icon('wifi')}<div><small>${esc(t('network'))}</small><b>${esc(c.wifi.name)}</b>${c.wifi.password ? `<small>${esc(t('password'))}</small><b>${esc(c.wifi.password)}</b>` : ''}</div>${c.wifi.password ? `<button class="ibtn" type="button" data-copy="${esc(c.wifi.password)}" aria-label="${esc(t('copied'))}">${icon('copy')}</button>` : ''}</div></div>` : ''}
    ${links.length ? `<div class="sec"><span class="lbl">${esc(t('contact'))}</span><div class="links">${links.map(([ic, href, label]) => `<a href="${esc(href)}" ${href.startsWith('http') ? 'target="_blank" rel="noopener"' : ''}>${icon(ic)}<span dir="auto">${esc(label)}</span></a>`).join('')}</div></div>` : ''}
    ${B.powered ? `<a class="powered" href="${esc(B.powered.url)}" target="_blank" rel="noopener">${esc(B.powered.name)}</a>` : ''}`;
  bd.onclick = (e) => {
    const b = e.target.closest('[data-copy]');
    if (!b) return;
    const v = b.dataset.copy;
    const done = () => { b.innerHTML = icon('check'); toast(t('copied')); setTimeout(() => { b.innerHTML = icon('copy'); }, 1600); };
    if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(v).then(done, done);
    else done();
  };
}

/* ------------------------------------------------------------------ cart */
const CART_KEY = 'tawla-cart-' + D.cafe.id;
let cart = (() => {
  const c = store.get(CART_KEY);
  if (!c || !Array.isArray(c.lines) || Date.now() - (c.ts || 0) > 12 * 3600 * 1000) return [];
  return c.lines.filter((l) => itemsById.has(l.id) && itemsById.get(l.id).available);
})();
let tableNo = B.table || (store.get(CART_KEY + '-table') || '');
let orderNote = '';
function saveCart() { store.set(CART_KEY, { ts: Date.now(), lines: cart }); }
function lineKey(l) { return [l.id, l.size || '', Object.keys(l.opts || {}).sort().map((g) => g + ':' + (l.opts[g] || []).slice().sort().join('+')).join('|')].join('/'); }
function addToCart(it, sel) {
  if (!it || !it.available || !order.enabled) return;
  const line = { id: it.id, size: sel.size, opts: JSON.parse(JSON.stringify(sel.opts)), qty: sel.qty };
  const k = lineKey(line);
  const ex = cart.find((l) => lineKey(l) === k);
  if (ex) ex.qty = clamp(ex.qty + line.qty, 1, 99);
  else cart.push(line);
  saveCart();
  updateCartCount(true);
  toast(t('added'));
  if (S.detail) { S.sel.qty = 1; refreshBuy(); }
}
function lineInfo(l) {
  const it = itemsById.get(l.id);
  const parts = [];
  if (it.sizes && it.sizes.length > 1) { const z = it.sizes.find((x) => x.id === l.size); if (z) parts.push(pick(z.name)); }
  (it.options || []).forEach((g) => (l.opts[g.id] || []).forEach((cid) => { const ch = g.choices.find((x) => x.id === cid); if (ch) parts.push(pick(ch.name)); }));
  return { it, parts, unit: unitPrice(it, { size: l.size, opts: l.opts }) };
}
function cartTotal() { return cart.reduce((s, l) => s + lineInfo(l).unit * l.qty, 0); }
function updateCartCount(bump) {
  const b = $('.cta[data-act="cart"]', root);
  if (!b) return;
  const n = cart.reduce((s, l) => s + l.qty, 0);
  const badge = $('.n', b);
  badge.textContent = n;
  badge.hidden = n === 0;
  if (bump) { b.classList.remove('bump'); void b.offsetWidth; b.classList.add('bump'); }
}
function renderCart(bd, ft) {
  if (!cart.length) {
    bd.innerHTML = `<p class="empty">${icon('bag')}<br>${esc(t('empty'))}</p>`;
    ft.hidden = true;
    return;
  }
  const tables = Math.max(1, D.tables || 0);
  bd.innerHTML = cart.map((l, i) => {
    const { it, parts, unit } = lineInfo(l);
    return `<div class="crow">${it.img ? `<img src="${esc(it.img.sm)}" alt="">` : '<span class="pi"></span>'}
      <div class="tx"><b>${esc(pick(it.name))}</b>${parts.length ? `<small>${esc(parts.join('، '))}</small>` : ''}<small>${esc(money(unit * l.qty))}</small></div>
      <div class="qty"><button type="button" data-line="${i}" data-d="-1" aria-label="-">${icon(l.qty > 1 ? 'minus' : 'close')}</button><span>${l.qty}</span><button type="button" data-line="${i}" data-d="1" aria-label="+">${icon('plus')}</button></div></div>`;
  }).join('') + `
    <label class="field">${esc(t('table'))}<select data-f="table"><option value="">—</option>${Array.from({ length: tables }, (_, i) => `<option${String(tableNo) === String(i + 1) ? ' selected' : ''}>${i + 1}</option>`).join('')}</select></label>
    <label class="field">${esc(t('note'))}<textarea data-f="note" rows="2" maxlength="300">${esc(orderNote)}</textarea></label>`;
  ft.hidden = false;
  ft.innerHTML = `<div class="total"><span>${esc(t('total'))}</span><b>${esc(money(cartTotal()))}</b></div>
    ${order.phone ? `<a class="btn primary block wa" href="#" data-send="wa">${icon('whatsapp')}${esc(t('sendWa'))}</a>` : ''}
    <button class="btn ${order.phone ? 'ghost' : 'primary'} block" type="button" data-send="waiter">${esc(t('showWaiter'))}</button>`;
  bd.onclick = (e) => {
    const b = e.target.closest('[data-line]');
    if (!b) return;
    const l = cart[+b.dataset.line];
    l.qty += +b.dataset.d;
    if (l.qty <= 0) cart.splice(+b.dataset.line, 1);
    saveCart();
    updateCartCount(false);
    renderCart(bd, ft);
  };
  bd.oninput = (e) => {
    if (e.target.dataset.f === 'note') orderNote = e.target.value;
    if (e.target.dataset.f === 'table') { tableNo = e.target.value; store.set(CART_KEY + '-table', tableNo); }
  };
  bd.onchange = bd.oninput;
  ft.onclick = (e) => {
    const b = e.target.closest('[data-send]');
    if (!b) return;
    e.preventDefault();
    if (b.dataset.send === 'wa') window.open(`https://wa.me/${order.phone}?text=${encodeURIComponent(orderText())}`, '_blank', 'noopener');
    else showWaiter();
  };
}
function orderText() {
  const lines = [`${t('newOrder')} — ${pick(D.cafe.name)}`];
  if (tableNo) lines.push(`${t('table')}: ${tableNo}`);
  lines.push('');
  cart.forEach((l) => {
    const { it, parts, unit } = lineInfo(l);
    lines.push(`• ${l.qty}× ${pick(it.name)}${parts.length ? ` (${parts.join('، ')})` : ''} — ${money(unit * l.qty)}`);
  });
  lines.push('', `${t('total')}: ${money(cartTotal())}`);
  if (orderNote.trim()) lines.push(`${t('note')}: ${orderNote.trim()}`);
  return lines.join('\n');
}
function showWaiter() {
  let w = $('.waiter');
  if (!w) {
    w = document.createElement('section');
    w.className = 'waiter';
    w.setAttribute('role', 'dialog');
    document.body.appendChild(w);
    w.addEventListener('click', (e) => { if (e.target.closest('.x')) closeTop(); });
  }
  w.innerHTML = `<button class="ibtn x" type="button" style="position:absolute;top:calc(16px + env(safe-area-inset-top));inset-inline-end:16px" aria-label="${esc(t('close'))}">${icon('close')}</button>
    <h2>${esc(pick(D.cafe.name))}</h2>${tableNo ? `<div class="tno">${esc(t('table'))} ${esc(tableNo)}</div>` : '<div class="tno"></div>'}
    <ul>${cart.map((l) => { const { it, parts } = lineInfo(l); return `<li><b>${l.qty}×</b> ${esc(pick(it.name))}${parts.length ? `<small>${esc(parts.join('، '))}</small>` : ''}</li>`; }).join('')}</ul>
    ${orderNote.trim() ? `<p class="about">${esc(orderNote.trim())}</p>` : ''}
    <div class="total"><span>${esc(t('total'))}</span><b>${esc(money(cartTotal()))}</b></div>`;
  pushLayer('waiter');
  w.classList.add('open');
}

/* ------------------------------------------------------------------ language */
function setLang(l) {
  if (l === L || !D.languages.includes(l)) return;
  L = l;
  store.set('tawla-lang', l);
  try { localStorage.setItem('tawla-lang', l); } catch (e) { /* ignore */ }
  renderChrome();
  plates.forEach((p) => { p.item = undefined; });
  layout();
  updatePanel(true);
  Object.keys(sheets).forEach((n) => { if (layers.includes(n)) fillSheetContent(n, {}); });
}

/* ------------------------------------------------------------------ dashboard preview */
if (B.preview) {
  addEventListener('message', (e) => {
    if (e.origin !== location.origin || !e.data || typeof e.data !== 'object') return;
    const m = e.data;
    if (m.type === 'tawla:theme' && m.vars) {
      Object.entries(m.vars).forEach(([k, v]) => html.style.setProperty(k, v));
      const th = m.theme || {};
      body.className = body.className.replace(/\b(fonts|bd|motion)-\S+/g, '').replace(/\b(has-mats|has-centre|is-dark|is-light)\b/g, '').trim();
      body.classList.add('fonts-' + th.fonts, 'bd-' + th.backdrop, 'motion-' + th.motion, m.dark ? 'is-dark' : 'is-light');
      if (th.mats) body.classList.add('has-mats');
      if (th.centre) body.classList.add('has-centre');
      if (m.tableUrl) el.disc.src = m.tableUrl;
      body.style.setProperty('--bd', m.backdropUrl ? `url("${m.backdropUrl}")` : 'none');
    }
    if (m.type === 'tawla:brand' && m.brand && typeof m.brand === 'object' && el.brandName) {
      D.cafe.brand = { mode: m.brand.mode === 'logo' ? 'logo' : 'both', size: ['s', 'm', 'l'].includes(m.brand.size) ? m.brand.size : 'm' };
      applyBrand();
      layout();
    }
    if (m.type === 'tawla:reload') location.reload();
  });
}

/* ------------------------------------------------------------------ start */
function start() {
  if (!cats.length) {
    root.innerHTML = `<div class="coming"><div>${D.cafe.logo ? `<img class="coming-logo${D.cafe.logo.alpha ? '' : ' solid'}" src="${esc(D.cafe.logo.md)}" alt="">` : ''}<h1>${esc(pick(D.cafe.name))}</h1><p>${esc(t('soon'))}</p></div></div>`;
    html.lang = L;
    html.dir = L === 'ar' ? 'rtl' : 'ltr';
    return;
  }
  build();
  renderChrome();
  S.items = cats[0].table;
  layout();
  updatePanel(true);
  const nudgeKey = 'tawla-nudge-' + D.cafe.id;
  if (!calm() && !sessionStorage.getItem(nudgeKey) && S.items.length > 1) {
    setTimeout(() => {
      if (S.interacted || drag || raf) return;
      try { sessionStorage.setItem(nudgeKey, '1'); } catch (e) { /* ignore */ }
      settleTo(0.28);
      setTimeout(() => { if (!S.interacted && !drag) settleTo(0); }, 520);
    }, 1400);
  }
}
start();
