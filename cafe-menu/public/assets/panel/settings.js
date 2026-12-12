// Café dashboard, part 2: design, café info, offers, QR codes, statistics, team and the user's own account.
export function installSettings(app, Vue, L, T, O) {
  const { ref, reactive, computed, watch, onMounted, onBeforeUnmount, nextTick } = Vue;
  const { useCafe, useGuard, canManage, nameOf } = O;

  const NoAccess = `<div class="content"><div class="card"><x-empty icon="lock" title="هذه الصفحة لصاحب الكافيه"/></div></div>`;

  /* ------------------------------------------------------------ design */
  const PageDesign = {
    setup() {
      const c = useCafe();
      const t = ref(null);
      const saved = ref(null);
      const frame = ref(null);
      const box = ref(null);
      const device = ref('phone');
      const wide = ref(innerWidth >= 1100);
      const showPrev = ref(false);
      const prevOn = ref(wide.value);
      const busy = ref(false);
      const scale = ref(0.4);
      // the logo in the menu header: with the name or alone, and its size (saved in the café settings)
      const brand = ref(null);
      const savedBrand = ref(null);
      const logoBusy = ref(false);
      watch(c.cafe, (cf) => {
        if (cf && !t.value) { t.value = L.clone(cf.theme_resolved); saved.value = L.clone(cf.theme_resolved); }
        if (cf && !brand.value) { brand.value = { mode: 'both', size: 'm', ...(cf.settings.brand || {}) }; savedBrand.value = { ...brand.value }; }
      }, { immediate: true });
      const themeDirty = computed(() => !!t.value && !L.same(T.forSave(t.value), T.forSave(saved.value)));
      const brandDirty = computed(() => !!brand.value && !L.same(brand.value, savedBrand.value));
      const dirty = computed(() => themeDirty.value || brandDirty.value);
      useGuard(() => dirty.value);
      const presets = computed(() => L.store.presets || {});
      const post = () => {
        const w = frame.value && frame.value.contentWindow;
        if (!w) return;
        if (t.value) w.postMessage(L.clone(T.message(t.value)), location.origin);
        if (brand.value) w.postMessage({ type: 'tawla:brand', brand: { ...brand.value } }, location.origin);
      };
      watch(t, post, { deep: true });
      watch(brand, post, { deep: true });
      const reloadPreview = () => {
        const w = frame.value && frame.value.contentWindow;
        if (w) w.postMessage({ type: 'tawla:reload' }, location.origin);
      };
      const logoAlpha = computed(() => { const l = c.cafe.value && c.cafe.value.logo; return !!(l && (l.edit && l.edit.alpha !== undefined ? l.edit.alpha : l.cutout || l.shape === 'circle')); });
      async function setLogo(m) {
        logoBusy.value = true;
        try {
          const j = await L.api.put('/api/cafes/' + c.cid + '/branding', { logo_media_id: m ? m.id : null });
          L.store.cafes[c.cid].logo = j.cafe.logo;
          reloadPreview();
          L.toast(m ? 'تم حفظ الشعار' : 'تمت إزالة الشعار');
        } catch (e) { L.fail(e); } finally { logoBusy.value = false; }
      }
      async function logoNew() {
        const [file] = await O.pickFiles();
        if (!file) return;
        const m = await L.openStudio({ cafeId: c.cid, kind: 'logo', file });
        if (m) setLogo(m);
      }
      async function logoEdit() {
        const m = await L.openStudio({ cafeId: c.cid, kind: 'logo', media: c.cafe.value.logo });
        if (m) { O.syncMedia(c.cid, m); reloadPreview(); L.toast('تم حفظ الشعار'); }
      }
      async function logoLib() {
        const m = await L.component(L.MediaPicker, { cafeId: c.cid, kind: 'logo' });
        if (m) setLogo(m);
      }
      async function logoRemove() {
        if (await L.confirmDlg({ title: 'إزالة الشعار من المنيو؟', text: 'تبقى الصورة في مكتبة الصور.', ok: 'إزالة', danger: true })) setLogo(null);
      }
      const src = computed(() => (c.cafe.value ? '/' + c.cafe.value.slug + '?preview=1' : ''));
      const applyPreset = (id) => { t.value = T.fromPreset(id, t.value); };
      const resetColors = () => { const p = presets.value[t.value.preset]; if (p) t.value.colors = { ...p.colors }; };
      const colorsCustom = computed(() => { const p = t.value && presets.value[t.value.preset]; return !!p && T.COLOR_KEYS.some((k) => t.value.colors[k] !== p.colors[k]); });
      function setHex(k, v) {
        const s = String(v).trim();
        const h = s.startsWith('#') ? s : '#' + s;
        if (T.hexOk(h)) t.value.colors[k] = h.toLowerCase();
      }
      async function save() {
        busy.value = true;
        try {
          if (themeDirty.value) {
            const j = await L.api.put('/api/cafes/' + c.cid + '/theme', { theme: T.forSave(t.value) });
            L.store.cafes[c.cid] = j.cafe;
            t.value = L.clone(j.cafe.theme_resolved);
            saved.value = L.clone(j.cafe.theme_resolved);
          }
          if (brandDirty.value) {
            const j = await L.api.put('/api/cafes/' + c.cid + '/info', { settings: { brand: brand.value } });
            L.store.cafes[c.cid] = j.cafe;
            if (L.store.me && L.store.me.cafe && L.store.me.cafe.id === c.cid) L.store.me.cafe = j.cafe;
            brand.value = { ...j.cafe.settings.brand };
            savedBrand.value = { ...j.cafe.settings.brand };
          }
          L.toast('تم حفظ التصميم');
        } catch (e) { L.fail(e); } finally { busy.value = false; }
      }
      const discard = () => { t.value = L.clone(saved.value); brand.value = { ...savedBrand.value }; };
      function fit() {
        if (box.value && box.value.clientWidth) scale.value = box.value.clientWidth / (device.value === 'desk' && wide.value ? 1440 : 390);
      }
      let ro = null;
      const onResize = () => { wide.value = innerWidth >= 1100; if (wide.value) prevOn.value = true; };
      onMounted(() => {
        addEventListener('resize', onResize);
        ro = new ResizeObserver(fit);
        watch(box, (el) => { if (el) { ro.observe(el); fit(); } }, { immediate: true });
      });
      onBeforeUnmount(() => { removeEventListener('resize', onResize); if (ro) ro.disconnect(); });
      watch([device, wide, showPrev], () => nextTick(fit));
      const openPreview = () => { prevOn.value = true; showPrev.value = true; };
      const motion = [{ value: 'full', label: 'كاملة' }, { value: 'calm', label: 'هادئة' }];
      return {
        ...c, t, frame, box, device, wide, showPrev, prevOn, busy, scale, dirty, presets, src, post, applyPreset, resetColors,
        colorsCustom, setHex, save, discard, openPreview, motion, T, fonts: L.boot.fonts || {}, manage: canManage(),
        brand, logoBusy, logoAlpha, logoNew, logoEdit, logoLib, logoRemove,
        brandModes: computed(() => [{ value: 'both', label: 'الشعار والاسم' }, { value: 'logo', label: 'الشعار فقط', disabled: !(c.cafe.value && c.cafe.value.logo) }]),
        brandSizes: [{ value: 's', label: 'صغير' }, { value: 'm', label: 'متوسط' }, { value: 'l', label: 'كبير' }],
      };
    },
    template: `<template v-if="!manage">${NoAccess}</template>
    <template v-else>
    <x-top title="التصميم"><button class="btn ghost sm prev-toggle" type="button" @click="openPreview"><x-icon name="eye"/>معاينة</button></x-top>
    <div class="content wide">
      <div v-if="!t" class="design-layout"><div class="skel" style="height:520px;border-radius:20px"></div></div>
      <div v-else class="design-layout">
        <div style="min-width:0">
          <div class="card">
            <div class="card-h"><h3>الشعار</h3></div>
            <div class="logo-strip" :class="{busy: logoBusy}" :style="{background: t.colors.bg, color: t.colors.accent}">
              <div class="ls-brand" :class="'sz-' + brand.size">
                <img v-if="cafe.logo" :src="cafe.logo.url_sm" :class="{solid: !logoAlpha}" alt="">
                <span v-if="!cafe.logo || brand.mode !== 'logo'" class="ls-name" :style="{fontFamily: fonts[t.fonts] && fonts[t.fonts].display_ar}">{{ cafe.name_ar || cafe.name_en }}</span>
              </div>
            </div>
            <div class="logo-actions">
              <button class="btn sm" type="button" :disabled="logoBusy" @click="logoNew"><x-icon name="upload"/>{{ cafe.logo ? 'شعار جديد' : 'رفع الشعار' }}</button>
              <button v-if="cafe.logo" class="btn ghost sm" type="button" :disabled="logoBusy" @click="logoEdit"><x-icon name="edit"/>تعديل الشعار</button>
              <button class="btn ghost sm" type="button" :disabled="logoBusy" @click="logoLib"><x-icon name="photo"/>من المكتبة</button>
              <button v-if="cafe.logo" class="btn danger-ghost sm" type="button" :disabled="logoBusy" @click="logoRemove"><x-icon name="trash"/>إزالة</button>
            </div>
            <p class="logo-hint">من «تعديل الشعار» تختار إبقاء خلفيته الأصلية أو جعلها شفافة.</p>
            <div class="switch-row"><div class="t"><b>أعلى المنيو</b></div><x-seg v-model="brand.mode" :options="brandModes"/></div>
            <div class="switch-row"><div class="t"><b>حجم الشعار</b></div><x-seg v-model="brand.size" :options="brandSizes"/></div>
          </div>
          <div class="card">
            <div class="card-h"><h3>الثيم</h3></div>
            <div class="presets">
              <button v-for="(p, id) in presets" :key="id" type="button" class="preset" :class="{on: t.preset === id}" @click="applyPreset(id)">
                <div class="sw" :style="{background: p.colors.bg}"><i :style="{backgroundImage: 'url(' + T.tableUrl(p.table) + ')'}"></i>
                  <div class="dots"><span :style="{background: p.colors.accent}"></span><span :style="{background: p.colors.button}"></span><span :style="{background: p.colors.text}"></span></div></div>
                <div class="nm">{{ p.name_ar }}</div>
              </button>
            </div>
          </div>
          <div class="card">
            <div class="card-h"><h3>الطاولة</h3></div>
            <div class="swatches">
              <button v-for="id in T.TABLES" :key="id" type="button" class="swatch-l" @click="t.table = id">
                <span class="swatch" :class="{on: t.table === id}" :style="{backgroundImage: 'url(' + T.tableUrl(id) + ')'}"></span>{{ T.NAMES.table[id] }}</button>
            </div>
          </div>
          <div class="card">
            <div class="card-h"><h3>الخلفية</h3></div>
            <div class="swatches">
              <button v-for="id in T.BACKDROPS" :key="id" type="button" class="swatch-l" @click="t.backdrop = id">
                <span class="swatch sq" :class="{on: t.backdrop === id}" :style="id === 'plain' ? {background: t.colors.bg} : {backgroundColor: t.colors.bg, backgroundImage: 'url(' + T.backdropUrl(id) + ')', backgroundBlendMode: T.isDark(t.colors.bg) ? 'soft-light' : 'multiply'}"></span>{{ T.NAMES.backdrop[id] }}</button>
            </div>
            <div class="slider light-range" style="margin-top:12px;grid-template-columns:110px 1fr 44px"><span style="color:var(--ink-2)">وضوح النقشة</span>
              <input type="range" min="0" max="100" step="1" v-model.number="t.texture" :disabled="t.backdrop === 'plain'"><output style="color:var(--muted)">{{ t.texture }}</output></div>
          </div>
          <div class="card">
            <div class="card-h"><h3>الخط</h3></div>
            <div class="fonts">
              <button v-for="id in T.FONTS" :key="id" type="button" class="font-card" :class="{on: t.fonts === id}" @click="t.fonts = id">
                <span class="ar" :style="{fontFamily: fonts[id] && fonts[id].display_ar}">قهوة مختصة</span>
                <span class="en" :style="{fontFamily: fonts[id] && fonts[id].display_en, fontStyle: fonts[id] && fonts[id].accent_style}">Specialty coffee</span>
                <small class="muted">{{ T.NAMES.fonts[id] }}</small>
              </button>
            </div>
          </div>
          <div class="card">
            <div class="card-h"><h3>الألوان</h3><button v-if="colorsCustom" class="btn link" type="button" @click="resetColors">ألوان الثيم</button></div>
            <div v-for="k in T.COLOR_KEYS" :key="k" class="color-row">
              <span>{{ T.NAMES.colors[k] }}</span>
              <input class="input" :value="t.colors[k]" maxlength="7" spellcheck="false" @change="setHex(k, $event.target.value)">
              <input type="color" :value="t.colors[k]" @input="t.colors[k] = $event.target.value" :aria-label="T.NAMES.colors[k]">
            </div>
          </div>
          <div class="card" style="padding-top:6px;padding-bottom:6px">
            <div class="switch-row"><div class="t"><b>مفارش تحت الأطباق</b></div><x-switch v-model="t.mats"/></div>
            <div class="switch-row"><div class="t"><b>قطعة وسط الطاولة</b></div><x-switch v-model="t.centre"/></div>
            <div class="switch-row"><div class="t"><b>الحركة</b></div><x-seg v-model="t.motion" :options="motion"/></div>
          </div>
          <div class="sticky-save">
            <button v-if="dirty" class="btn ghost" type="button" @click="discard">تراجع</button>
            <button class="btn primary" type="button" :disabled="busy || !dirty" @click="save"><x-spinner v-if="busy" sm/><x-icon v-else name="check"/>حفظ</button>
          </div>
        </div>
        <div class="preview-col" :class="{show: showPrev}">
          <div class="prev-bar">
            <x-seg v-if="wide" v-model="device" :options="[{value: 'phone', label: 'جوال', icon: 'phone'}, {value: 'desk', label: 'شاشة', icon: 'frame'}]"/>
            <a class="btn ghost sm" :href="cafe.url" target="_blank" rel="noopener"><x-icon name="external"/></a>
            <button v-if="showPrev" class="ibtn" type="button" @click="showPrev = false" aria-label="إغلاق" style="color:#fff"><x-icon name="x"/></button>
          </div>
          <div ref="box" class="preview-frame" :class="device === 'desk' && wide ? 'desk' : 'phone'">
            <iframe v-if="prevOn" ref="frame" :src="src" title="معاينة" @load="post" :style="{transform: 'scale(' + scale + ')'}"></iframe>
          </div>
        </div>
      </div>
    </div>
    </template>`,
  };

  /* ------------------------------------------------------------ café info */
  const ZONES = [['Asia/Gaza', 'غزة'], ['Asia/Hebron', 'الخليل'], ['Asia/Jerusalem', 'القدس'], ['Asia/Amman', 'عمّان'], ['Asia/Beirut', 'بيروت'], ['Asia/Damascus', 'دمشق'],
    ['Asia/Baghdad', 'بغداد'], ['Asia/Riyadh', 'الرياض'], ['Asia/Kuwait', 'الكويت'], ['Asia/Qatar', 'الدوحة'], ['Asia/Bahrain', 'المنامة'], ['Asia/Dubai', 'دبي'],
    ['Asia/Muscat', 'مسقط'], ['Asia/Aden', 'عدن'], ['Africa/Cairo', 'القاهرة'], ['Africa/Khartoum', 'الخرطوم'], ['Africa/Tripoli', 'طرابلس'], ['Africa/Tunis', 'تونس'],
    ['Africa/Algiers', 'الجزائر'], ['Africa/Casablanca', 'الدار البيضاء'], ['Europe/Istanbul', 'إسطنبول'], ['Europe/London', 'لندن'], ['Europe/Berlin', 'برلين'], ['America/New_York', 'نيويورك']];

  const PageInfo = {
    setup() {
      const c = useCafe({ fresh: true });
      const f = ref(null);
      const orig = ref('');
      const busy = ref(false);
      const brandBusy = ref('');
      const errs = reactive({});
      watch(c.cafe, (cf) => {
        if (cf && !f.value) {
          f.value = { name_ar: cf.name_ar, name_en: cf.name_en, settings: L.clone(cf.settings) };
          orig.value = JSON.stringify(f.value);
        }
      }, { immediate: true });
      const dirty = computed(() => !!f.value && JSON.stringify(f.value) !== orig.value);
      useGuard(() => dirty.value);
      const s = computed(() => f.value.settings);
      const zones = computed(() => {
        const z = ZONES.slice();
        const cur = f.value && f.value.settings.timezone;
        if (cur && !z.some((x) => x[0] === cur)) z.unshift([cur, cur]);
        return z;
      });
      const currencies = computed(() => Object.entries(L.store.currencies || {}).map(([code, v]) => ({ code, name: v[0], sym: v[1] })));
      function setCurrency(code) {
        const v = (L.store.currencies || {})[code];
        if (v) f.value.settings.currency = { code, symbol_ar: v[1], symbol_en: v[2], decimals: v[3], position: v[4] };
      }
      function toggleLang(l) {
        const st = f.value.settings;
        const has = st.languages.includes(l);
        if (has && st.languages.length === 1) return;
        st.languages = has ? st.languages.filter((x) => x !== l) : ['ar', 'en'].filter((x) => x === l || st.languages.includes(x));
        if (!st.languages.includes(st.default_lang)) st.default_lang = st.languages[0];
      }
      function copyHours() {
        const h = f.value.settings.hours;
        const first = L.DAYS.map((d) => h[d[0]]).find((x) => x && x.open) || h.sat;
        L.DAYS.forEach((d) => { h[d[0]] = { ...first }; });
      }
      async function save() {
        Object.keys(errs).forEach((k) => delete errs[k]);
        if (!f.value.name_ar.trim() && !f.value.name_en.trim()) { errs.name = 'اكتب اسم الكافيه'; L.toast(errs.name, 'err'); return; }
        busy.value = true;
        try {
          const j = await L.api.put('/api/cafes/' + c.cid + '/info', f.value);
          L.store.cafes[c.cid] = j.cafe;
          f.value = { name_ar: j.cafe.name_ar, name_en: j.cafe.name_en, settings: L.clone(j.cafe.settings) };
          orig.value = JSON.stringify(f.value);
          if (L.store.me && L.store.me.cafe && L.store.me.cafe.id === c.cid) L.store.me.cafe = j.cafe;
          L.toast('تم الحفظ');
        } catch (e) {
          if (e.fields && e.fields.name_ar) errs.name = e.message;
          L.fail(e);
        } finally { busy.value = false; }
      }
      const discard = () => { f.value = JSON.parse(orig.value); };
      async function setBrand(kind, m) {
        brandBusy.value = kind;
        try {
          const j = await L.api.put('/api/cafes/' + c.cid + '/branding', { [kind + '_media_id']: m ? m.id : null });
          const cf = L.store.cafes[c.cid];
          cf.logo = j.cafe.logo;
          cf.cover = j.cafe.cover;
          L.toast('تم الحفظ');
        } catch (e) { L.fail(e); } finally { brandBusy.value = ''; }
      }
      async function brandNew(kind) {
        const [file] = await O.pickFiles();
        if (!file) return;
        const m = await L.openStudio({ cafeId: c.cid, kind, file });
        if (m) setBrand(kind, m);
      }
      async function brandEdit(kind) {
        const cur = c.cafe.value[kind];
        const m = await L.openStudio({ cafeId: c.cid, kind, media: cur });
        if (m) { O.syncMedia(c.cid, m); }
      }
      function brandMenu(ev, kind) {
        const has = !!c.cafe.value[kind];
        L.openMenu(ev, [
          has ? { label: 'تعديل', icon: 'edit', action: () => brandEdit(kind) } : null,
          { label: has ? 'صورة جديدة' : 'رفع صورة', icon: 'upload', action: () => brandNew(kind) },
          { label: 'من المكتبة', icon: 'photo', action: async () => { const m = await L.component(L.MediaPicker, { cafeId: c.cid, kind }); if (m) setBrand(kind, m); } },
          has ? { sep: true } : null,
          has ? { label: 'إزالة', icon: 'trash', danger: true, action: () => setBrand(kind, null) } : null,
        ]);
      }
      const cta = [{ value: 'whatsapp', label: 'واتساب' }, { value: 'call', label: 'اتصال' }, { value: 'map', label: 'الموقع' }, { value: 'none', label: 'بدون' }];
      return {
        ...c, f, s, busy, brandBusy, errs, dirty, zones, currencies, setCurrency, toggleLang, copyHours, save, discard, brandMenu, brandNew, cta,
        DAYS: L.DAYS, manage: canManage(), defaultLangOpts: [{ value: 'ar', label: 'العربية' }, { value: 'en', label: 'English' }],
      };
    },
    template: `<template v-if="!manage">${NoAccess}</template>
    <template v-else>
    <x-top title="معلومات الكافيه"></x-top>
    <div class="content narrow">
      <div v-if="!f" class="stack"><div class="skel" style="height:220px;border-radius:20px"></div><div class="skel" style="height:320px;border-radius:20px"></div></div>
      <form v-else @submit.prevent="save" novalidate>
        <div class="card">
          <div class="brand-row">
            <div class="brand-logo" :class="{busy: brandBusy === 'logo'}" data-menu @click="brandMenu($event, 'logo')" role="button" tabindex="0" aria-label="الشعار">
              <img v-if="cafe.logo" :src="cafe.logo.url_sm" alt=""><x-icon v-else name="image"/></div>
            <div class="brand-cover" :class="{busy: brandBusy === 'cover'}" data-menu @click="brandMenu($event, 'cover')" role="button" tabindex="0" aria-label="صورة الغلاف">
              <img v-if="cafe.cover" :src="cafe.cover.url" alt=""><span v-else><x-icon name="photo"/>صورة الغلاف</span></div>
          </div>
          <div class="stack" style="margin-top:16px">
            <x-bi label="اسم الكافيه" v-model:ar="f.name_ar" v-model:en="f.name_en" :langs="['ar', 'en']" :max="80" :error="errs.name"/>
            <x-bi label="عبارة قصيرة" v-model:ar="s.tagline_ar" v-model:en="s.tagline_en" :langs="s.languages" :max="120"/>
            <x-bi label="نبذة" area :rows="3" v-model:ar="s.about_ar" v-model:en="s.about_en" :langs="s.languages" :max="1200"/>
          </div>
        </div>

        <div class="sec-title">التواصل</div>
        <div class="card">
          <div class="grid c2">
            <x-field label="الهاتف"><input class="input" type="tel" dir="ltr" v-model="s.contact.phone" autocomplete="tel" placeholder="+970…"></x-field>
            <x-field label="واتساب"><input class="input" type="tel" dir="ltr" v-model="s.contact.whatsapp" placeholder="+970…"></x-field>
            <x-field label="إنستغرام"><input class="input" dir="ltr" v-model="s.contact.instagram" placeholder="@" autocapitalize="none"></x-field>
            <x-field label="فيسبوك"><input class="input" dir="ltr" v-model="s.contact.facebook" placeholder="@" autocapitalize="none"></x-field>
            <x-field label="تيك توك"><input class="input" dir="ltr" v-model="s.contact.tiktok" placeholder="@" autocapitalize="none"></x-field>
            <x-field label="سناب شات"><input class="input" dir="ltr" v-model="s.contact.snapchat" placeholder="@" autocapitalize="none"></x-field>
            <x-field label="إكس"><input class="input" dir="ltr" v-model="s.contact.x" placeholder="@" autocapitalize="none"></x-field>
            <x-field label="البريد"><input class="input" type="email" dir="ltr" v-model="s.contact.email" autocapitalize="none"></x-field>
            <x-field label="الموقع الإلكتروني"><input class="input" type="url" dir="ltr" v-model="s.contact.website" placeholder="https://"></x-field>
          </div>
        </div>

        <div class="sec-title">العنوان</div>
        <div class="card"><div class="stack">
          <x-bi label="العنوان" v-model:ar="s.address_ar" v-model:en="s.address_en" :langs="s.languages" :max="200"/>
          <x-field label="رابط الخريطة"><input class="input" type="url" dir="ltr" v-model="s.map_url" placeholder="https://maps.google.com/…"></x-field>
        </div></div>

        <div class="sec-title row between"><span>ساعات العمل</span><button class="btn link" type="button" @click="copyHours"><x-icon name="copy"/>نفس الوقت لكل الأيام</button></div>
        <div class="card" style="padding-top:6px;padding-bottom:6px">
          <div v-for="d in DAYS" :key="d[0]" class="hours-row">
            <b style="font-weight:500">{{ d[1] }}</b>
            <x-switch sm v-model="s.hours[d[0]].open" :aria-label="d[1]"/>
            <div v-if="s.hours[d[0]].open" class="times"><input class="input" type="time" v-model="s.hours[d[0]].from" dir="ltr"><span class="muted">–</span><input class="input" type="time" v-model="s.hours[d[0]].to" dir="ltr"></div>
            <span v-else class="closed">مغلق</span>
          </div>
        </div>

        <div class="sec-title">الطلبات</div>
        <div class="card" style="padding-top:6px">
          <div class="switch-row"><div class="t"><b>سلة الطلبات</b><small>يرسل الزبون طلبه عبر واتساب</small></div><x-switch v-model="s.features.order"/></div>
          <div class="grid c2" style="margin-top:12px">
            <x-field label="رقم واتساب للطلبات"><input class="input" type="tel" dir="ltr" v-model="s.order_phone" :placeholder="s.contact.whatsapp || '+970…'"></x-field>
            <x-field label="عدد الطاولات"><input class="input num" type="number" min="1" max="300" inputmode="numeric" dir="ltr" v-model.number="s.tables"></x-field>
          </div>
          <x-field label="زر التواصل" style="margin-top:12px"><x-seg v-model="s.cta" :options="cta"/></x-field>
        </div>

        <div class="sec-title">واي فاي</div>
        <div class="card"><div class="grid c2">
          <x-field label="اسم الشبكة"><input class="input" dir="auto" v-model="s.wifi.name" maxlength="60" autocapitalize="none"></x-field>
          <x-field label="كلمة المرور"><input class="input" dir="ltr" v-model="s.wifi.password" maxlength="60" autocapitalize="none" spellcheck="false"></x-field>
        </div></div>

        <div class="sec-title">اللغة والعملة</div>
        <div class="card"><div class="stack">
          <x-field label="لغات المنيو"><div class="chips">
            <button type="button" class="chip" :class="{on: s.languages.includes('ar')}" @click="toggleLang('ar')">العربية</button>
            <button type="button" class="chip" :class="{on: s.languages.includes('en')}" @click="toggleLang('en')">English</button></div></x-field>
          <x-field v-if="s.languages.length > 1" label="اللغة الافتراضية"><x-seg v-model="s.default_lang" :options="defaultLangOpts"/></x-field>
          <div class="grid c2">
            <x-field label="العملة"><select class="select" :value="s.currency.code" @change="setCurrency($event.target.value)"><option v-for="cu in currencies" :key="cu.code" :value="cu.code">{{ cu.name }} ({{ cu.sym }})</option></select></x-field>
            <x-field label="المنطقة الزمنية"><select class="select" v-model="s.timezone"><option v-for="z in zones" :key="z[0]" :value="z[0]">{{ z[1] }}</option></select></x-field>
          </div>
        </div></div>

        <div class="sec-title">أقسام المنيو</div>
        <div class="card" style="padding-top:6px;padding-bottom:6px">
          <div class="switch-row"><div class="t"><b>اقتراح صنف مرافق</b></div><x-switch v-model="s.features.pairing"/></div>
          <div class="switch-row"><div class="t"><b>القائمة الكاملة</b></div><x-switch v-model="s.features.list"/></div>
          <div class="switch-row"><div class="t"><b>صفحة المعلومات</b></div><x-switch v-model="s.features.info"/></div>
        </div>

        <details class="card collapse" style="margin-top:14px">
          <summary><span class="grow">محركات البحث</span><x-icon name="down"/></summary>
          <div class="stack" style="margin-top:12px">
            <x-bi label="العنوان" v-model:ar="s.seo.title_ar" v-model:en="s.seo.title_en" :langs="s.languages" :max="70"/>
            <x-bi label="الوصف" area :rows="2" v-model:ar="s.seo.desc_ar" v-model:en="s.seo.desc_en" :langs="s.languages" :max="170"/>
          </div>
        </details>

        <div class="sticky-save">
          <button v-if="dirty" class="btn ghost" type="button" @click="discard">تراجع</button>
          <button class="btn primary" type="submit" :disabled="busy || !dirty"><x-spinner v-if="busy" sm/><x-icon v-else name="check"/>حفظ</button>
        </div>
      </form>
    </div>
    </template>`,
  };

  /* ------------------------------------------------------------ offers */
  const OfferDlg = {
    props: { cafeId: Number, offer: Object, langs: Array },
    emits: ['done', 'close'],
    setup(props, { emit }) {
      const o = props.offer;
      const f = reactive({ text_ar: o ? o.text_ar : '', text_en: o ? o.text_en : '', starts_at: (o && o.starts_at) || '', ends_at: (o && o.ends_at) || '', visible: o ? !!Number(o.visible) : true });
      const busy = ref(false);
      const err = ref('');
      async function save() {
        if (!f.text_ar.trim() && !f.text_en.trim()) { err.value = 'اكتب نص العرض'; return; }
        busy.value = true;
        try {
          const body = { ...f, starts_at: f.starts_at || null, ends_at: f.ends_at || null };
          if (o) await L.api.put('/api/offers/' + o.id, body); else await L.api.post('/api/cafes/' + props.cafeId + '/offers', body);
          emit('done', true);
        } catch (e) { err.value = e.message; } finally { busy.value = false; }
      }
      return { f, busy, err, save };
    },
    template: `<x-modal :title="offer ? 'تعديل العرض' : 'عرض جديد'" @close="$emit('close')">
      <form class="stack" @submit.prevent="save">
        <x-bi label="نص العرض" area :rows="2" v-model:ar="f.text_ar" v-model:en="f.text_en" :langs="langs" :max="160" :error="err"/>
        <div class="pair two">
          <x-field label="من"><input class="input" type="date" v-model="f.starts_at" dir="ltr"></x-field>
          <x-field label="إلى"><input class="input" type="date" v-model="f.ends_at" dir="ltr"></x-field>
        </div>
        <div class="switch-row"><div class="t"><b>ظاهر</b></div><x-switch v-model="f.visible"/></div>
      </form>
      <template #foot><button class="btn ghost" type="button" @click="$emit('close')">إلغاء</button>
        <button class="btn primary" type="button" :disabled="busy" @click="save"><x-spinner v-if="busy" sm/>حفظ</button></template>
    </x-modal>`,
  };

  const PageOffers = {
    setup() {
      const c = useCafe();
      const list = ref(null);
      async function load() {
        try { list.value = (await L.api.get('/api/cafes/' + c.cid + '/offers')).offers; } catch (e) { L.fail(e); list.value = []; }
      }
      onMounted(load);
      const today = L.todayIso();
      function state(o) {
        if (!Number(o.visible)) return { label: 'مخفي', cls: '' };
        if (o.starts_at && o.starts_at > today) return { label: 'يبدأ ' + L.shortDate(o.starts_at), cls: 'info' };
        if (o.ends_at && o.ends_at < today) return { label: 'انتهى', cls: 'warn' };
        return { label: 'فعّال', cls: 'ok' };
      }
      async function edit(o) {
        const r = await L.component(OfferDlg, { cafeId: c.cid, offer: o || null, langs: c.langs.value });
        if (r) { await load(); L.toast('تم الحفظ'); }
      }
      async function toggle(o) {
        try {
          await L.api.put('/api/offers/' + o.id, { ...o, visible: !Number(o.visible) });
          o.visible = Number(o.visible) ? 0 : 1;
        } catch (e) { L.fail(e); }
      }
      async function del(o) {
        if (!(await L.confirmDlg({ title: 'حذف العرض؟', ok: 'حذف', danger: true }))) return;
        try { await L.api.del('/api/offers/' + o.id); list.value = list.value.filter((x) => x.id !== o.id); } catch (e) { L.fail(e); }
      }
      const menuFor = (ev, o) => L.openMenu(ev, [
        { label: 'تعديل', icon: 'edit', action: () => edit(o) },
        { label: Number(o.visible) ? 'إخفاء' : 'إظهار', icon: Number(o.visible) ? 'eyeOff' : 'eye', action: () => toggle(o) },
        { sep: true },
        { label: 'حذف', icon: 'trash', danger: true, action: () => del(o) },
      ]);
      const range = (o) => (o.starts_at || o.ends_at ? [o.starts_at ? L.date(o.starts_at) : '', o.ends_at ? L.date(o.ends_at) : ''].filter(Boolean).join(' — ') : '');
      return { ...c, list, state, edit, menuFor, range };
    },
    template: `<x-top title="العروض"><button class="btn primary hide-m" type="button" @click="edit()"><x-icon name="plus"/>عرض جديد</button></x-top>
    <div class="content narrow">
      <div v-if="!list" class="skel" style="height:200px;border-radius:20px"></div>
      <div v-else-if="!list.length" class="card"><x-empty icon="sparkle" title="لا توجد عروض"><button class="btn primary" type="button" @click="edit()"><x-icon name="plus"/>عرض جديد</button></x-empty></div>
      <div v-else class="list">
        <div v-for="o in list" :key="o.id" class="li click" @click="edit(o)">
          <span class="thumb round" style="width:42px;height:42px"><x-icon name="sparkle"/></span>
          <div class="t"><b>{{ o.text_ar || o.text_en }}</b><small v-if="range(o)">{{ range(o) }}</small></div>
          <span class="badge" :class="state(o).cls">{{ state(o).label }}</span>
          <button class="ibtn sm" type="button" data-menu @click.stop="menuFor($event, o)" aria-label="خيارات"><x-icon name="more"/></button>
        </div>
      </div>
    </div>
    <button class="fab" type="button" @click="edit()"><x-icon name="plus"/>عرض جديد</button>`,
  };

  /* ------------------------------------------------------------ QR */
  function qrMake(text) {
    const q = window.qrcode;
    if (q.stringToBytesFuncs && q.stringToBytesFuncs['UTF-8']) q.stringToBytes = q.stringToBytesFuncs['UTF-8'];
    const qr = q(0, 'M');
    qr.addData(text);
    qr.make();
    return qr;
  }
  function qrSvg(text, color = '#1f1a16') {
    const qr = qrMake(text);
    const n = qr.getModuleCount();
    const m = 2;
    let d = '';
    for (let r = 0; r < n; r++) for (let col = 0; col < n; col++) if (qr.isDark(r, col)) d += 'M' + (col + m) + ' ' + (r + m) + 'h1v1h-1z';
    const s = n + m * 2;
    return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ' + s + ' ' + s + '" shape-rendering="crispEdges"><rect width="' + s + '" height="' + s + '" fill="#fff"/><path d="' + d + '" fill="' + color + '"/></svg>';
  }
  function qrPng(text, px = 1200) {
    const qr = qrMake(text);
    const n = qr.getModuleCount();
    const m = 3;
    const cell = Math.floor(px / (n + m * 2));
    const size = cell * (n + m * 2);
    const cv = document.createElement('canvas');
    cv.width = size;
    cv.height = size;
    const x = cv.getContext('2d');
    x.fillStyle = '#fff';
    x.fillRect(0, 0, size, size);
    x.fillStyle = '#1f1a16';
    for (let r = 0; r < n; r++) for (let col = 0; col < n; col++) if (qr.isDark(r, col)) x.fillRect((col + m) * cell, (r + m) * cell, cell, cell);
    return new Promise((res) => cv.toBlob(res, 'image/png'));
  }
  const wifiEsc = (s) => String(s).replace(/([\\;,:"])/g, '\\$1');

  const PageQR = {
    setup() {
      const c = useCafe();
      const ready = ref(false);
      const failed = ref(false);
      const mode = ref('one');
      const range = reactive({ from: 1, to: 10 });
      const cards = ref([]);
      onMounted(async () => { try { await L.loadScript(L.boot.qr); ready.value = true; } catch (e) { failed.value = true; } });
      watch(c.cafe, (cf) => { if (cf) range.to = Math.min(cf.settings.tables || 10, 100); }, { immediate: true });
      const svg = computed(() => (ready.value && c.cafe.value ? qrSvg(c.cafe.value.url) : ''));
      const wifi = computed(() => (c.cafe.value ? c.cafe.value.settings.wifi : null));
      const wifiText = computed(() => (wifi.value && wifi.value.name ? 'WIFI:T:' + (wifi.value.password ? 'WPA' : 'nopass') + ';S:' + wifiEsc(wifi.value.name) + ';' + (wifi.value.password ? 'P:' + wifiEsc(wifi.value.password) + ';' : '') + ';' : ''));
      const wifiSvg = computed(() => (ready.value && wifiText.value ? qrSvg(wifiText.value) : ''));
      async function png(text, name) { L.download(await qrPng(text), name); }
      const svgFile = (s, name) => L.download(new Blob([s], { type: 'image/svg+xml' }), name);
      async function print() {
        const cf = c.cafe.value;
        const from = Math.max(1, Math.min(999, Number(range.from) || 1));
        const to = Math.max(from, Math.min(from + 99, Number(range.to) || from));
        const list = [];
        if (mode.value === 'one') list.push({ n: 0, svg: qrSvg(cf.url) });
        else for (let i = from; i <= to; i++) list.push({ n: i, svg: qrSvg(cf.url + (cf.url.includes('?') ? '&' : '?') + 't=' + i) });
        cards.value = list;
        await nextTick();
        const imgs = [...document.querySelectorAll('.print-sheet img')];
        await Promise.all(imgs.map((im) => (im.complete ? null : new Promise((r) => { im.onload = r; im.onerror = r; }))));
        window.print();
      }
      return { ...c, ready, failed, mode, range, cards, svg, wifi, wifiText, wifiSvg, png, svgFile, print };
    },
    template: `<x-top title="رمز QR"></x-top>
    <div class="content">
      <div v-if="!cafe || (!ready && !failed)" class="skel" style="height:360px;border-radius:20px"></div>
      <div v-else class="grid c2" style="align-items:start">
        <div class="card qr-box">
          <div class="qr" v-html="svg"></div>
          <x-copy :value="cafe.url" style="width:100%"/>
          <div class="row wrap" style="justify-content:center">
            <button class="btn ghost sm" type="button" @click="png(cafe.url, cafe.slug + '-qr.png')"><x-icon name="download"/>PNG</button>
            <button class="btn ghost sm" type="button" @click="svgFile(svg, cafe.slug + '-qr.svg')"><x-icon name="download"/>SVG</button>
          </div>
        </div>
        <div class="stack">
          <div class="card">
            <div class="card-h"><h3>بطاقات الطاولات</h3></div>
            <div class="stack">
              <x-seg block v-model="mode" :options="[{value: 'one', label: 'بطاقة واحدة'}, {value: 'tables', label: 'لكل طاولة'}]"/>
              <div v-if="mode === 'tables'" class="pair two">
                <x-field label="من طاولة"><input class="input num" type="number" min="1" max="999" dir="ltr" v-model.number="range.from"></x-field>
                <x-field label="إلى طاولة"><input class="input num" type="number" min="1" max="999" dir="ltr" v-model.number="range.to"></x-field>
              </div>
              <button class="btn primary" type="button" @click="print"><x-icon name="print"/>طباعة</button>
            </div>
          </div>
          <div v-if="wifiSvg" class="card">
            <div class="card-h"><h3>واي فاي</h3><span class="muted ltr">{{ wifi.name }}</span></div>
            <div class="row" style="align-items:center;gap:16px">
              <div class="qr-mini" v-html="wifiSvg"></div>
              <button class="btn ghost sm" type="button" @click="png(wifiText, 'wifi-qr.png')"><x-icon name="download"/>PNG</button>
            </div>
          </div>
        </div>
      </div>
    </div>
    <teleport to="body">
      <div class="print-sheet" aria-hidden="true">
        <div v-for="k in cards" :key="k.n" class="qcard">
          <img v-if="cafe && cafe.logo" class="lg" :src="cafe.logo.url_sm" alt="">
          <div class="nm">{{ cafe && (cafe.name_ar || cafe.name_en) }}</div>
          <div class="qr" v-html="k.svg"></div>
          <div class="cta">امسح الرمز لعرض المنيو</div>
          <div v-if="k.n" class="tno">طاولة {{ k.n }}</div>
        </div>
      </div>
    </teleport>`,
  };

  /* ------------------------------------------------------------ stats */
  const PageStats = {
    setup() {
      const c = useCafe();
      const days = ref(30);
      const st = ref(null);
      async function load() {
        st.value = null;
        try { st.value = (await L.api.get('/api/cafes/' + c.cid + '/stats?days=' + days.value)).stats; } catch (e) { L.fail(e); }
      }
      onMounted(load);
      watch(days, load);
      const pct = (a, b) => (b ? Math.round((a / b) * 100) : 0);
      return { ...c, days, st, pct };
    },
    template: `<x-top title="الإحصائيات"><x-seg v-model="days" :options="[{value: 7, label: '٧ أيام'}, {value: 30, label: '٣٠ يوم'}, {value: 90, label: '٩٠ يوم'}]"/></x-top>
    <div class="content">
      <div class="grid c4">
        <div class="stat"><small><x-icon name="eye"/>المشاهدات</small><b>{{ st ? $L.num(st.totals.views) : '—' }}</b></div>
        <div class="stat"><small><x-icon name="users"/>الزوار</small><b>{{ st ? $L.num(st.totals.visitors) : '—' }}</b></div>
        <div class="stat"><small><x-icon name="qr"/>من رمز QR</small><b>{{ st ? $L.num(st.totals.qr) : '—' }}</b><span v-if="st" class="sub">{{ pct(st.totals.qr, st.totals.views) }}٪</span></div>
        <div class="stat"><small><x-icon name="phone"/>من الجوال</small><b>{{ st ? pct(st.totals.mobile, st.totals.views) + '٪' : '—' }}</b></div>
      </div>
      <div class="split" style="margin-top:14px">
        <div class="card">
          <div class="card-h"><h3>الزيارات</h3><span class="legend"><i class="l1"></i>مشاهدات<i class="l2"></i>زوار</span></div>
          <x-chart v-if="st" :series="st.series" :height="220"/><div v-else class="skel" style="height:220px"></div>
        </div>
        <div class="card">
          <div class="card-h"><h3>الأصناف الأكثر مشاهدة</h3></div>
          <div v-if="!st" class="skel" style="height:220px"></div>
          <x-empty v-else-if="!st.top.length" icon="chart" title="لا توجد بيانات بعد"/>
          <div v-else><div v-for="(t, i) in st.top" :key="t.id" class="bar-row"><span class="n">{{ i + 1 }}</span>
            <div class="t"><b>{{ t.name_ar || t.name_en }}</b><div class="bar"><i :style="{width: Math.max(4, t.views / st.top[0].views * 100) + '%'}"></i></div></div><span class="v">{{ $L.num(t.views) }}</span></div></div>
        </div>
      </div>
    </div>`,
  };

  /* ------------------------------------------------------------ team */
  const genPass = () => {
    const chars = 'abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    const a = new Uint32Array(12);
    crypto.getRandomValues(a);
    return [...a].map((v) => chars[v % chars.length]).join('');
  };
  L.genPass = genPass;

  // shows login details once, with copy and WhatsApp
  L.CredsDlg = {
    props: { title: String, url: String, username: String, password: String, phone: String },
    emits: ['done', 'close'],
    setup(props) {
      const text = computed(() => [props.url ? 'الرابط: ' + props.url : '', 'اسم المستخدم: ' + props.username, 'كلمة المرور: ' + props.password].filter(Boolean).join('\n'));
      return { text };
    },
    template: `<x-modal :title="title || 'بيانات الدخول'" @close="$emit('close')">
      <div class="cred">
        <div v-if="url" class="r"><span>الرابط</span><b>{{ url }}</b></div>
        <div class="r"><span>اسم المستخدم</span><b>{{ username }}</b></div>
        <div class="r"><span>كلمة المرور</span><b>{{ password }}</b></div>
      </div>
      <template #foot>
        <a class="btn ghost" :href="$L.waLink(phone || '', text)" target="_blank" rel="noopener"><x-icon name="whatsapp"/>واتساب</a>
        <button class="btn primary" type="button" @click="$L.copy(text)"><x-icon name="copy"/>نسخ</button>
      </template>
    </x-modal>`,
  };

  const EditorDlg = {
    props: { cafeId: Number },
    emits: ['done', 'close'],
    setup(props, { emit }) {
      const f = reactive({ name: '', username: '', phone: '', password: genPass() });
      const busy = ref(false);
      const errs = reactive({});
      async function save() {
        Object.keys(errs).forEach((k) => delete errs[k]);
        busy.value = true;
        try {
          await L.api.post('/api/cafes/' + props.cafeId + '/team', f);
          emit('done', { ...f });
        } catch (e) {
          const k = Object.keys(e.fields || {})[0];
          if (k) errs[k] = e.message; else L.fail(e);
        } finally { busy.value = false; }
      }
      return { f, busy, errs, save, regen: () => { f.password = genPass(); } };
    },
    template: `<x-modal title="مستخدم جديد" @close="$emit('close')">
      <form class="stack" @submit.prevent="save">
        <x-field label="الاسم" :error="errs.name"><input class="input" v-model="f.name" maxlength="80"></x-field>
        <x-field label="اسم المستخدم" :error="errs.username"><input class="input" v-model="f.username" dir="ltr" autocapitalize="none" spellcheck="false" maxlength="40"></x-field>
        <x-field label="الجوال"><input class="input" type="tel" v-model="f.phone" dir="ltr"></x-field>
        <x-field label="كلمة المرور" :error="errs.password"><div class="input-group"><input class="input" v-model="f.password" dir="ltr" spellcheck="false"><button type="button" class="ibtn" @click="regen" aria-label="توليد"><x-icon name="refresh"/></button></div></x-field>
        <button type="submit" hidden></button>
      </form>
      <template #foot><button class="btn ghost" type="button" @click="$emit('close')">إلغاء</button>
        <button class="btn primary" type="button" :disabled="busy" @click="save"><x-spinner v-if="busy" sm/>إضافة</button></template>
    </x-modal>`,
  };

  const PageTeam = {
    setup() {
      const c = useCafe();
      const list = ref(null);
      async function load() {
        try { list.value = (await L.api.get('/api/cafes/' + c.cid + '/team')).users; } catch (e) { L.fail(e); list.value = []; }
      }
      onMounted(() => { if (canManage()) load(); });
      async function add() {
        const r = await L.component(EditorDlg, { cafeId: c.cid });
        if (!r) return;
        await load();
        L.component(L.CredsDlg, { title: 'تمت الإضافة', url: location.origin + '/panel', username: r.username, password: r.password, phone: r.phone });
      }
      async function resetPass(u) {
        if (!(await L.confirmDlg({ title: 'كلمة مرور جديدة لـ ' + u.name + '؟', ok: 'تغيير' }))) return;
        const p = genPass();
        try {
          await L.api.post('/api/team/' + u.id + '/password', { password: p });
          L.component(L.CredsDlg, { title: 'كلمة المرور الجديدة', url: location.origin + '/panel', username: u.username, password: p, phone: u.phone });
        } catch (e) { L.fail(e); }
      }
      async function del(u) {
        if (!(await L.confirmDlg({ title: 'حذف ' + u.name + '؟', ok: 'حذف', danger: true }))) return;
        try { await L.api.del('/api/team/' + u.id); list.value = list.value.filter((x) => x.id !== u.id); } catch (e) { L.fail(e); }
      }
      const menuFor = (ev, u) => L.openMenu(ev, [
        { label: 'كلمة مرور جديدة', icon: 'key', action: () => resetPass(u) },
        { sep: true },
        { label: 'حذف', icon: 'trash', danger: true, action: () => del(u) },
      ]);
      return { ...c, list, add, menuFor, manage: canManage() };
    },
    template: `<template v-if="!manage">${NoAccess}</template>
    <template v-else>
    <x-top title="الفريق"><button class="btn primary hide-m" type="button" @click="add"><x-icon name="plus"/>مستخدم جديد</button></x-top>
    <div class="content narrow">
      <div v-if="!list" class="skel" style="height:160px;border-radius:20px"></div>
      <div v-else class="list">
        <div v-for="u in list" :key="u.id" class="li">
          <span class="avatar">{{ (u.name || u.username).charAt(0) }}</span>
          <div class="t"><b>{{ u.name }}</b><small class="ltr" style="text-align:start">{{ u.username }}</small></div>
          <span class="badge" :class="u.role === 'owner' ? 'dark' : ''">{{ u.role === 'owner' ? 'المالك' : 'محرر' }}</span>
          <button v-if="u.role === 'editor'" class="ibtn sm" type="button" data-menu @click="menuFor($event, u)" aria-label="خيارات"><x-icon name="more"/></button>
        </div>
      </div>
    </div>
    <button class="fab" type="button" @click="add"><x-icon name="plus"/>مستخدم جديد</button>
    </template>`,
  };

  /* ------------------------------------------------------------ account */
  const PageAccount = {
    setup() {
      const u = computed(() => L.store.me || {});
      const p = reactive({ name: u.value.name || '', phone: u.value.phone || '' });
      const pw = reactive({ current: '', password: '' });
      const busy = ref('');
      const errs = reactive({});
      async function saveProfile() {
        busy.value = 'p';
        try { await L.api.post('/api/auth/profile', p); L.store.me.name = p.name; L.store.me.phone = p.phone; L.toast('تم الحفظ'); } catch (e) { L.fail(e); } finally { busy.value = ''; }
      }
      async function savePass() {
        Object.keys(errs).forEach((k) => delete errs[k]);
        busy.value = 'w';
        try {
          await L.api.post('/api/auth/password', pw);
          pw.current = '';
          pw.password = '';
          L.toast('تم تغيير كلمة المرور');
        } catch (e) {
          const k = Object.keys(e.fields || {})[0];
          if (k) errs[k] = e.message; else L.fail(e);
        } finally { busy.value = ''; }
      }
      async function logout() {
        try { await L.api.post('/api/auth/logout'); } catch (e) { /* ignore */ }
        L.store.me = null;
        L.store.cafes = {};
        L.store.menus = {};
        try { await L.loadMe(); } catch (e) { /* ignore */ }
        L.navigate('/login', true);
      }
      const platform = computed(() => L.store.platform || {});
      return { u, p, pw, busy, errs, saveProfile, savePass, logout, platform };
    },
    template: `<x-top title="حسابي"></x-top>
    <div class="content narrow">
      <div class="card">
        <div class="row" style="margin-bottom:16px"><span class="avatar" style="width:48px;height:48px;font-size:18px">{{ (u.name || u.username || '?').charAt(0) }}</span>
          <div class="grow"><b>{{ u.name }}</b><div class="muted small ltr" style="text-align:start">{{ u.username }}</div></div></div>
        <form class="stack" @submit.prevent="saveProfile">
          <div class="grid c2">
            <x-field label="الاسم"><input class="input" v-model="p.name" maxlength="80"></x-field>
            <x-field label="الجوال"><input class="input" type="tel" v-model="p.phone" dir="ltr"></x-field>
          </div>
          <div class="form-actions" style="margin-top:0"><button class="btn ghost" :disabled="busy === 'p'"><x-spinner v-if="busy === 'p'" sm/>حفظ</button></div>
        </form>
      </div>
      <div class="card">
        <div class="card-h"><h3>كلمة المرور</h3></div>
        <form class="stack" @submit.prevent="savePass">
          <div class="grid c2">
            <x-field v-if="!u.impersonating" label="الحالية" :error="errs.current"><input class="input" type="password" v-model="pw.current" autocomplete="current-password" dir="ltr"></x-field>
            <x-field label="الجديدة" :error="errs.password"><input class="input" type="password" v-model="pw.password" autocomplete="new-password" dir="ltr" minlength="8"></x-field>
          </div>
          <div class="form-actions" style="margin-top:0"><button class="btn ghost" :disabled="busy === 'w' || !pw.password"><x-spinner v-if="busy === 'w'" sm/>تغيير</button></div>
        </form>
      </div>
      <div v-if="u.role !== 'super' && (platform.support_whatsapp || platform.support_phone)" class="card row">
        <x-icon name="whatsapp"/><b class="grow">الدعم</b>
        <a v-if="platform.support_whatsapp" class="btn ghost sm" :href="$L.waLink(platform.support_whatsapp)" target="_blank" rel="noopener">واتساب</a>
        <a v-if="platform.support_phone" class="btn ghost sm" :href="'tel:' + platform.support_phone">اتصال</a>
      </div>
      <button class="btn danger-ghost block" type="button" style="margin-top:14px" @click="logout"><x-icon name="logout"/>تسجيل الخروج</button>
    </div>`,
  };

  L.addRoute('/c/:cid/design', { name: 'design', comp: PageDesign, area: 'cafe', nav: 'design' });
  L.addRoute('/c/:cid/info', { name: 'info', comp: PageInfo, area: 'cafe', nav: 'info' });
  L.addRoute('/c/:cid/offers', { name: 'offers', comp: PageOffers, area: 'cafe', nav: 'offers' });
  L.addRoute('/c/:cid/qr', { name: 'qr', comp: PageQR, area: 'cafe', nav: 'qr' });
  L.addRoute('/c/:cid/stats', { name: 'stats', comp: PageStats, area: 'cafe', nav: 'stats' });
  L.addRoute('/c/:cid/team', { name: 'team', comp: PageTeam, area: 'cafe', nav: 'team' });
  L.addRoute('/account', { name: 'account', comp: PageAccount, area: 'account', nav: 'account' });

  return { qrSvg, qrPng, genPass };
}
