// Café dashboard, part 1: shared helpers, login, home, menu, item editor and photo library.
// Used by owners, their editors, and the platform admin when managing a café (/panel/c/:cid/...).
export function installOwner(app, Vue, L, T) {
  const { ref, reactive, computed, watch, onMounted, onBeforeUnmount } = Vue;

  /* ------------------------------------------------------------ shared */
  const me = () => L.store.me || {};
  const canManage = () => ['owner', 'super'].includes(me().role);
  const uid = () => Math.random().toString(36).slice(2, 10);
  const nameOf = (o) => (o ? o.name_ar || o.name_en || '' : '');

  function homePath() {
    const u = L.store.me;
    if (!u) return '/login';
    return u.role === 'super' ? '/admin' : '/c/' + u.cafe_id;
  }

  async function loadCafe(cid, force = false) {
    if (!force && L.store.cafes[cid]) return L.store.cafes[cid];
    const j = await L.api.get('/api/cafes/' + cid);
    L.store.cafes[cid] = j.cafe;
    return L.store.cafes[cid];
  }
  async function loadMenu(cid, force = false) {
    if (!force && L.store.menus[cid]) return L.store.menus[cid];
    const j = await L.api.get('/api/cafes/' + cid + '/menu');
    L.store.menus[cid] = { categories: j.categories, items: j.items };
    return L.store.menus[cid];
  }

  function useCafe(opts = {}) {
    const cid = Number(L.route.params.cid);
    const cafe = computed(() => L.store.cafes[cid] || null);
    const menu = computed(() => L.store.menus[cid] || null);
    const failed = ref(false);
    onMounted(async () => {
      try {
        await Promise.all([loadCafe(cid, !!opts.fresh), opts.menu ? loadMenu(cid, !!opts.freshMenu) : null]);
      } catch (e) {
        failed.value = true;
        L.fail(e);
      }
    });
    const cur = computed(() => (cafe.value ? cafe.value.settings.currency : null));
    const langs = computed(() => (cafe.value ? cafe.value.settings.languages : ['ar']));
    const table = computed(() => (cafe.value ? T.tableUrl(cafe.value.theme_resolved.table) : ''));
    return { cid, cafe, menu, failed, cur, langs, table, base: '/c/' + cid };
  }

  // asks before leaving a page with unsaved changes
  function useGuard(isDirty) {
    const onUnload = (e) => { if (isDirty()) { e.preventDefault(); e.returnValue = ''; } };
    onMounted(() => {
      L.setGuard(async () => !isDirty() || L.confirmDlg({ title: 'تجاهل التعديلات غير المحفوظة؟', ok: 'تجاهل', danger: true }));
      addEventListener('beforeunload', onUnload);
    });
    onBeforeUnmount(() => {
      L.setGuard(null);
      removeEventListener('beforeunload', onUnload);
    });
  }

  // keeps every copy of a photo in the store up to date after an edit or a delete
  function syncMedia(cid, m, removed = false) {
    const menu = L.store.menus[cid];
    if (menu) menu.items.forEach((i) => { if (i.media && i.media.id === m.id) i.media = removed ? null : m; });
    const cf = L.store.cafes[cid];
    if (cf) ['logo', 'cover'].forEach((k) => { if (cf[k] && cf[k].id === m.id) cf[k] = removed ? null : m; });
  }

  // opens the phone's photo picker (camera or gallery)
  let picker = null;
  function pickFiles(multiple = false) {
    return new Promise((resolve) => {
      if (picker) picker.remove();
      const inp = document.createElement('input');
      inp.type = 'file';
      inp.accept = 'image/*';
      inp.multiple = multiple;
      inp.style.cssText = 'position:fixed;top:-200px;left:0;width:1px;height:1px;opacity:0';
      const done = (files) => { resolve(files); inp.remove(); if (picker === inp) picker = null; };
      inp.addEventListener('change', () => done([...(inp.files || [])]));
      inp.addEventListener('cancel', () => done([]));
      document.body.appendChild(inp);
      picker = inp;
      inp.click();
    });
  }

  function priceText(it, cur) {
    const sizes = (it.data && it.data.sizes) || [];
    if (sizes.length) {
      const min = Math.min(...sizes.map((s) => Number(s.price) || 0));
      return (sizes.length > 1 ? 'من ' : '') + L.money(min, cur);
    }
    return it.price === null || it.price === undefined ? '—' : L.money(it.price, cur);
  }
  const norm = (s) => String(s || '').toLowerCase().replace(/[إأآ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه').replace(/[ً-ْـ]/g, '');
  const toggleIn = (arr, v) => { const i = arr.indexOf(v); if (i >= 0) arr.splice(i, 1); else arr.push(v); };

  // Sortable list whose DOM is restored after each drop, so Vue stays the only owner of the DOM
  function sortable(el, onMove) {
    return window.Sortable.create(el, {
      handle: '.handle', animation: 160, ghostClass: 'sortable-ghost', chosenClass: 'sortable-chosen',
      onStart: (e) => { e.item._next = e.item.nextSibling; },
      onEnd: (e) => {
        e.from.insertBefore(e.item, e.item._next);
        if (e.oldIndex !== e.newIndex) onMove(e.oldIndex, e.newIndex);
      },
    });
  }
  const moved = (list, from, to) => { const a = list.slice(); const [x] = a.splice(from, 1); a.splice(to, 0, x); return a; };

  Object.assign(L, { homePath, loadCafe, loadMenu, syncMedia, pickFiles, canManage, nameOf });

  /* ------------------------------------------------------------ login */
  const PageLogin = {
    setup() {
      const f = reactive({ username: '', password: '' });
      const busy = ref(false);
      const err = ref('');
      const show = ref(false);
      async function submit() {
        if (!f.username.trim() || !f.password) { err.value = 'أدخل اسم المستخدم وكلمة المرور'; return; }
        busy.value = true;
        err.value = '';
        try {
          const j = await L.api.post('/api/auth/login', { username: f.username.trim(), password: f.password }, { quiet: true });
          L.applyMe(j);
          if (j.cafe) L.store.cafes[j.cafe.id] = j.cafe;
          const next = L.route.query.next;
          L.navigate(next && next.startsWith('/') && !next.startsWith('//') ? next : homePath(), true);
        } catch (e) {
          err.value = e.message;
        } finally {
          busy.value = false;
        }
      }
      const platform = computed(() => L.store.platform || {});
      return { f, busy, err, show, submit, platform, art: L.boot.tex.table.walnut };
    },
    template: `<div class="auth">
      <div class="auth-form">
        <form class="auth-card" @submit.prevent="submit" novalidate>
          <div class="logo"><img v-if="platform.logo_url" :src="platform.logo_url" alt=""><span v-else class="mark"><x-icon name="cup"/></span><b>{{ platform.name_ar }}</b></div>
          <h1>تسجيل الدخول</h1>
          <div v-if="err" class="err-box" role="alert">{{ err }}</div>
          <div class="stack">
            <x-field label="اسم المستخدم"><input class="input" v-model="f.username" autocomplete="username" autocapitalize="none" autocorrect="off" spellcheck="false" dir="ltr" autofocus></x-field>
            <x-field label="كلمة المرور">
              <div class="input-group"><input class="input" :type="show ? 'text' : 'password'" v-model="f.password" autocomplete="current-password" dir="ltr">
                <button type="button" class="ibtn" @click="show = !show" :aria-label="show ? 'إخفاء' : 'إظهار'"><x-icon :name="show ? 'eyeOff' : 'eye'"/></button></div>
            </x-field>
            <button class="btn primary lg block" :disabled="busy"><x-spinner v-if="busy" sm/>دخول</button>
          </div>
        </form>
      </div>
      <div class="auth-art" aria-hidden="true"><div class="tbl-disc" :style="{backgroundImage: 'url(' + art + ')'}"></div><div class="cap"><b>{{ platform.name_ar }}</b></div></div>
    </div>`,
  };

  /* ------------------------------------------------------------ home */
  const PageHome = {
    setup() {
      const c = useCafe({ fresh: true, menu: true });
      const stats = ref(null);
      const busy = ref(false);
      onMounted(async () => {
        try { stats.value = (await L.api.get('/api/cafes/' + c.cid + '/stats?days=7')).stats; } catch (e) { stats.value = { totals: { views: 0, visitors: 0, mobile: 0, qr: 0 }, series: [], top: [] }; }
      });
      const days = computed(() => {
        const e = c.cafe.value && c.cafe.value.expires_at;
        return e ? Math.ceil((L.parseDate(e + ' 23:59:59') - Date.now()) / 86400000) : null;
      });
      const todo = computed(() => {
        const cf = c.cafe.value;
        const m = c.menu.value;
        if (!cf || !m) return [];
        const t = [];
        if (!m.categories.length || !m.items.length) t.push({ icon: 'plus', label: 'أضف أول صنف', to: c.base + '/menu' + (m.categories.length ? '/item/new' : '') });
        const noPhoto = m.items.filter((i) => !i.media).length;
        if (m.items.length && noPhoto) t.push({ icon: 'photo', label: 'أصناف بدون صورة', n: noPhoto, to: c.base + '/menu' });
        if (canManage()) {
          if (!cf.logo) t.push({ icon: 'image', label: 'أضف الشعار', to: c.base + '/info' });
          const ct = cf.settings.contact;
          if (!ct.phone && !ct.whatsapp) t.push({ icon: 'phone', label: 'أضف رقم التواصل', to: c.base + '/info' });
        }
        return t;
      });
      const counts = computed(() => {
        const m = c.menu.value;
        return m ? { items: m.items.length, cats: m.categories.length, sold: m.items.filter((i) => !i.available).length } : null;
      });
      async function setPublished(v) {
        busy.value = true;
        try {
          await L.api.put('/api/cafes/' + c.cid + '/publish', { published: v });
          c.cafe.value.published = v;
          L.toast(v ? 'المنيو منشور' : 'تم إيقاف النشر');
        } catch (e) { L.fail(e); } finally { busy.value = false; }
      }
      async function share() {
        const cf = c.cafe.value;
        if (navigator.share) { try { await navigator.share({ title: nameOf(cf), url: cf.url }); return; } catch (e) { if (e && e.name === 'AbortError') return; } }
        L.copy(cf.url, 'تم نسخ الرابط');
      }
      const mobilePct = computed(() => { const t = stats.value && stats.value.totals; return t && t.views ? Math.round((t.mobile / t.views) * 100) : 0; });
      return { ...c, stats, busy, days, todo, counts, setPublished, share, mobilePct, manage: canManage(), support: computed(() => L.store.platform.support_whatsapp || L.store.platform.support_phone) };
    },
    template: `<x-top :title="cafe ? (cafe.name_ar || cafe.name_en) : ''">
      <a v-if="cafe" class="btn ghost sm" :href="cafe.url" target="_blank" rel="noopener"><x-icon name="external"/>المنيو</a>
    </x-top>
    <div class="content">
      <div v-if="!cafe" class="stack"><div class="skel" style="height:120px;border-radius:20px"></div><div class="grid c4"><div v-for="n in 4" :key="n" class="skel" style="height:92px;border-radius:20px"></div></div></div>
      <template v-else>
        <div v-if="days !== null && days <= 14" class="alert" :class="{danger: days < 0}">
          <x-icon name="calendar"/><span class="grow">{{ days < 0 ? 'انتهى الاشتراك' : days === 0 ? 'ينتهي الاشتراك اليوم' : 'ينتهي الاشتراك خلال ' + days + ' يوم' }}</span>
          <a v-if="support" class="btn sm ghost" :href="$L.waLink(support, 'تجديد اشتراك ' + (cafe.name_ar || cafe.name_en))" target="_blank" rel="noopener"><x-icon name="whatsapp"/>تجديد</a>
        </div>
        <div class="card hero">
          <div class="row">
            <span class="state" :class="{on: cafe.published}"></span>
            <div class="grow"><b>{{ cafe.published ? 'المنيو منشور' : 'المنيو غير منشور' }}</b></div>
            <x-switch v-if="manage" :model-value="cafe.published" :disabled="busy" @update:model-value="setPublished" aria-label="النشر"/>
          </div>
          <x-copy :value="cafe.url"/>
          <div class="row wrap">
            <a :href="'/panel' + base + '/qr'" class="btn soft sm"><x-icon name="qr"/>رمز QR</a>
            <button class="btn soft sm" type="button" @click="share"><x-icon name="send"/>مشاركة</button>
            <a :href="cafe.url" target="_blank" rel="noopener" class="btn soft sm"><x-icon name="eye"/>معاينة</a>
          </div>
        </div>

        <div class="sec-title">آخر ٧ أيام</div>
        <div class="grid c4">
          <div class="stat"><small><x-icon name="eye"/>المشاهدات</small><b>{{ stats ? $L.num(stats.totals.views) : '—' }}</b></div>
          <div class="stat"><small><x-icon name="users"/>الزوار</small><b>{{ stats ? $L.num(stats.totals.visitors) : '—' }}</b></div>
          <div class="stat"><small><x-icon name="qr"/>من رمز QR</small><b>{{ stats ? $L.num(stats.totals.qr) : '—' }}</b></div>
          <div class="stat"><small><x-icon name="phone"/>من الجوال</small><b>{{ stats ? mobilePct + '٪' : '—' }}</b></div>
        </div>

        <div class="split" style="margin-top:14px">
          <div class="card">
            <div class="card-h"><h3>الزيارات</h3><a class="btn link" :href="'/panel' + base + '/stats'">التفاصيل</a></div>
            <x-chart v-if="stats" :series="stats.series"/>
            <div v-else class="skel" style="height:180px"></div>
          </div>
          <div class="stack" style="align-content:start">
            <div v-if="todo.length" class="list">
              <a v-for="t in todo" :key="t.label" class="li" :href="'/panel' + t.to"><span class="thumb round" style="width:40px;height:40px"><x-icon :name="t.icon"/></span>
                <div class="t"><b>{{ t.label }}</b></div><span v-if="t.n" class="badge warn">{{ t.n }}</span><x-icon name="fwd" class="flip-rtl"/></a>
            </div>
            <div v-if="counts" class="card">
              <div class="card-h"><h3>المنيو</h3><a class="btn link" :href="'/panel' + base + '/menu'">إدارة</a></div>
              <div class="grid c3" style="grid-template-columns:repeat(3,1fr)">
                <div class="mini"><b>{{ counts.cats }}</b><small>قسم</small></div>
                <div class="mini"><b>{{ counts.items }}</b><small>صنف</small></div>
                <div class="mini"><b>{{ counts.sold }}</b><small>نفد</small></div>
              </div>
            </div>
            <div v-if="stats && stats.top.length" class="card">
              <div class="card-h"><h3>الأكثر مشاهدة</h3></div>
              <div v-for="(t, i) in stats.top.slice(0, 5)" :key="t.id" class="bar-row"><span class="n">{{ i + 1 }}</span><div class="t"><b>{{ t.name_ar || t.name_en }}</b>
                <div class="bar"><i :style="{width: Math.max(4, t.views / stats.top[0].views * 100) + '%'}"></i></div></div><span class="v">{{ $L.num(t.views) }}</span></div>
            </div>
          </div>
        </div>
      </template>
    </div>`,
  };

  /* ------------------------------------------------------------ dialogs used by the menu page */
  const CatDlg = {
    props: { cafeId: Number, cat: Object, langs: Array },
    emits: ['done', 'close'],
    setup(props, { emit }) {
      const k = props.cat;
      const f = reactive({ name_ar: k ? k.name_ar : '', name_en: k ? k.name_en : '', desc_ar: k ? k.desc_ar : '', desc_en: k ? k.desc_en : '', icon: k ? k.icon : '', visible: k ? k.visible : true });
      const busy = ref(false);
      const err = ref('');
      async function save() {
        if (!f.name_ar.trim() && !f.name_en.trim()) { err.value = 'اكتب اسم القسم'; return; }
        busy.value = true;
        try {
          const j = k ? await L.api.put('/api/categories/' + k.id, f) : await L.api.post('/api/cafes/' + props.cafeId + '/categories', f);
          emit('done', j.category);
        } catch (e) { err.value = e.message; } finally { busy.value = false; }
      }
      return { f, busy, err, save };
    },
    template: `<x-modal :title="cat ? 'تعديل القسم' : 'قسم جديد'" @close="$emit('close')">
      <form class="stack" @submit.prevent="save">
        <x-bi label="الاسم" v-model:ar="f.name_ar" v-model:en="f.name_en" :langs="langs" :max="60" :error="err"/>
        <x-bi label="وصف قصير" v-model:ar="f.desc_ar" v-model:en="f.desc_en" :langs="langs" :max="200"/>
        <div class="switch-row"><div class="t"><b>ظاهر في المنيو</b></div><x-switch v-model="f.visible"/></div>
        <button type="submit" hidden></button>
      </form>
      <template #foot><button class="btn ghost" type="button" @click="$emit('close')">إلغاء</button>
        <button class="btn primary" type="button" :disabled="busy" @click="save"><x-spinner v-if="busy" sm/>حفظ</button></template>
    </x-modal>`,
  };

  const CatOrderDlg = {
    props: { cafeId: Number, cats: Array },
    emits: ['done', 'close'],
    setup(props, { emit }) {
      const list = ref(props.cats.slice());
      const el = ref(null);
      const busy = ref(false);
      let s = null;
      onMounted(async () => {
        try { await L.loadScript(L.boot.sortable); } catch (e) { L.fail(e); return; }
        if (el.value) s = sortable(el.value, (a, b) => { list.value = moved(list.value, a, b); });
      });
      onBeforeUnmount(() => { if (s) s.destroy(); });
      async function save() {
        busy.value = true;
        try {
          await L.api.post('/api/cafes/' + props.cafeId + '/categories/order', { ids: list.value.map((k) => k.id) });
          list.value.forEach((k, i) => { k.sort = i + 1; });
          emit('done', true);
        } catch (e) { L.fail(e); } finally { busy.value = false; }
      }
      return { list, el, busy, save };
    },
    template: `<x-modal title="ترتيب الأقسام" @close="$emit('close')">
      <div ref="el" class="list cat-list"><div v-for="k in list" :key="k.id" class="li"><span class="handle"><x-icon name="drag"/></span><div class="t"><b>{{ k.name_ar || k.name_en }}</b></div></div></div>
      <template #foot><button class="btn ghost" type="button" @click="$emit('close')">إلغاء</button>
        <button class="btn primary" type="button" :disabled="busy" @click="save"><x-spinner v-if="busy" sm/>حفظ</button></template>
    </x-modal>`,
  };

  const PickCatDlg = {
    props: { cats: Array, exclude: Number },
    emits: ['done', 'close'],
    template: `<x-modal title="نقل إلى قسم" @close="$emit('close')">
      <div class="list"><button v-for="k in cats" :key="k.id" type="button" class="li" :disabled="k.id === exclude" :style="k.id === exclude ? 'opacity:.45' : ''" @click="$emit('done', k.id)">
        <div class="t"><b>{{ k.name_ar || k.name_en }}</b></div><x-icon name="fwd" class="flip-rtl"/></button></div>
    </x-modal>`,
  };

  const PriceDlg = {
    props: { cur: Object },
    emits: ['done', 'close'],
    setup(props, { emit }) {
      const mode = ref('price_percent');
      const dir = ref(1);
      const val = ref('');
      const ok = () => {
        const n = Number(L.toArabicDigits(String(val.value)).replace(/[٫,]/g, '.'));
        if (!n || n < 0) return;
        emit('done', { action: mode.value, value: n * dir.value });
      };
      return { mode, dir, val, ok };
    },
    template: `<x-modal title="تعديل السعر" @close="$emit('close')">
      <div class="stack">
        <x-seg block v-model="dir" :options="[{value: 1, label: 'زيادة', icon: 'plus'}, {value: -1, label: 'تخفيض', icon: 'minus'}]"/>
        <x-seg block v-model="mode" :options="[{value: 'price_percent', label: 'نسبة'}, {value: 'price_add', label: 'مبلغ'}]"/>
        <div class="input-group"><input class="input num" v-model="val" inputmode="decimal" dir="ltr" placeholder="0" autofocus @keydown.enter.prevent="ok"><span class="addon">{{ mode === 'price_percent' ? '%' : (cur ? cur.symbol_ar : '') }}</span></div>
      </div>
      <template #foot><button class="btn ghost" type="button" @click="$emit('close')">إلغاء</button><button class="btn primary" type="button" @click="ok">تطبيق</button></template>
    </x-modal>`,
  };

  /* ------------------------------------------------------------ menu */
  const lastCat = {};
  const PageMenu = {
    setup() {
      const c = useCafe({ menu: true });
      const q = ref('');
      const selCat = ref(lastCat[c.cid] || 0);
      const selecting = ref(false);
      const sel = ref([]);
      const catEl = ref(null);
      const listEl = ref(null);
      const ready = ref(false);
      const byOrder = (a, b) => a.sort - b.sort || a.id - b.id;
      const cats = computed(() => (c.menu.value ? c.menu.value.categories.slice().sort(byOrder) : []));
      watch(cats, (list) => { if (list.length && !list.some((k) => k.id === selCat.value)) selCat.value = list[0].id; }, { immediate: true });
      watch(selCat, (v) => { lastCat[c.cid] = v; sel.value = []; });
      const cat = computed(() => cats.value.find((k) => k.id === selCat.value) || null);
      const count = (id) => c.menu.value.items.filter((i) => i.category_id === id).length;
      const catName = (id) => nameOf(cats.value.find((k) => k.id === id));
      const searching = computed(() => q.value.trim() !== '');
      const shown = computed(() => {
        const m = c.menu.value;
        if (!m) return [];
        if (searching.value) {
          const s = norm(q.value.trim());
          return m.items.filter((i) => norm(i.name_ar + ' ' + i.name_en + ' ' + i.desc_ar + ' ' + i.desc_en).includes(s));
        }
        return m.items.filter((i) => i.category_id === selCat.value).sort(byOrder);
      });

      /* drag to reorder */
      let sCats = null;
      let sItems = null;
      async function moveItem(a, b) {
        const list = moved(shown.value, a, b);
        list.forEach((x, i) => { x.sort = i + 1; });
        try { await L.api.post('/api/cafes/' + c.cid + '/items/order', { category_id: selCat.value, ids: list.map((x) => x.id) }); } catch (e) { L.fail(e); }
      }
      async function moveCat(a, b) {
        const list = moved(cats.value, a, b);
        list.forEach((k, i) => { k.sort = i + 1; });
        try { await L.api.post('/api/cafes/' + c.cid + '/categories/order', { ids: list.map((k) => k.id) }); } catch (e) { L.fail(e); }
      }
      function initSort() {
        if (!ready.value) return;
        if (catEl.value !== (sCats && sCats.el)) { if (sCats) sCats.destroy(); sCats = catEl.value ? sortable(catEl.value, moveCat) : null; }
        if (listEl.value !== (sItems && sItems.el)) { if (sItems) sItems.destroy(); sItems = listEl.value ? sortable(listEl.value, moveItem) : null; }
        if (sItems) sItems.option('disabled', searching.value || selecting.value);
      }
      watch([ready, catEl, listEl, searching, selecting], initSort, { flush: 'post' });
      onMounted(async () => { try { await L.loadScript(L.boot.sortable); ready.value = true; } catch (e) { /* drag disabled */ } });
      onBeforeUnmount(() => { if (sCats) sCats.destroy(); if (sItems) sItems.destroy(); });

      /* categories */
      async function editCat(k) {
        const r = await L.component(CatDlg, { cafeId: c.cid, cat: k || null, langs: c.langs.value });
        if (!r) return;
        if (k) Object.assign(k, r);
        else { c.menu.value.categories.push(r); selCat.value = r.id; }
        L.toast('تم الحفظ');
      }
      async function toggleCat(k) {
        try {
          const j = await L.api.put('/api/categories/' + k.id, { ...k, visible: !k.visible });
          Object.assign(k, j.category);
        } catch (e) { L.fail(e); }
      }
      async function delCat(k) {
        const n = count(k.id);
        const ok = await L.confirmDlg({ title: 'حذف قسم «' + nameOf(k) + '»؟', text: n ? 'سيُحذف معه ' + n + ' من الأصناف.' : '', ok: 'حذف', danger: true });
        if (!ok) return;
        try {
          await L.api.del('/api/categories/' + k.id);
          const m = c.menu.value;
          m.items = m.items.filter((i) => i.category_id !== k.id);
          m.categories = m.categories.filter((x) => x.id !== k.id);
          L.toast('تم الحذف');
        } catch (e) { L.fail(e); }
      }
      const orderCats = () => L.component(CatOrderDlg, { cafeId: c.cid, cats: cats.value });
      function catMenu(ev, k) {
        L.openMenu(ev, [
          { label: 'تعديل', icon: 'edit', action: () => editCat(k) },
          { label: k.visible ? 'إخفاء' : 'إظهار', icon: k.visible ? 'eyeOff' : 'eye', action: () => toggleCat(k) },
          innerWidth < 1000 && cats.value.length > 1 ? { label: 'ترتيب الأقسام', icon: 'swap', action: orderCats } : null,
          { sep: true },
          { label: 'حذف', icon: 'trash', danger: true, action: () => delCat(k) },
        ]);
      }
      function chip(ev, k) {
        if (k.id === selCat.value) catMenu(ev, k);
        else selCat.value = k.id;
      }

      /* items */
      const open = (it) => L.navigate(c.base + '/menu/item/' + it.id);
      const addItem = () => L.navigate(c.base + '/menu/item/new' + (selCat.value ? '?cat=' + selCat.value : ''));
      async function patch(it, data) {
        const prev = {};
        Object.keys(data).forEach((k) => { prev[k] = it[k]; });
        Object.assign(it, data);
        try { await L.api.patch('/api/items/' + it.id, data); } catch (e) { Object.assign(it, prev); L.fail(e); }
      }
      async function photo(it) {
        let m;
        if (it.media) m = await L.openStudio({ cafeId: c.cid, kind: 'item', media: it.media, table: c.table.value });
        else {
          const [file] = await pickFiles();
          if (!file) return;
          m = await L.openStudio({ cafeId: c.cid, kind: 'item', file, table: c.table.value });
        }
        if (!m) return;
        if (it.media && it.media.id === m.id) { syncMedia(c.cid, m); L.toast('تم حفظ الصورة'); return; }
        try {
          const j = await L.api.patch('/api/items/' + it.id, { media_id: m.id });
          Object.assign(it, j.item);
          L.toast('تم حفظ الصورة');
        } catch (e) { L.fail(e); }
      }
      async function duplicate(it) {
        try {
          const j = await L.api.post('/api/items/' + it.id + '/duplicate');
          c.menu.value.items.forEach((x) => { if (x.category_id === it.category_id && x.sort > it.sort) x.sort++; });
          c.menu.value.items.push(j.item);
          L.toast('تم النسخ');
        } catch (e) { L.fail(e); }
      }
      async function del(it) {
        if (!(await L.confirmDlg({ title: 'حذف «' + nameOf(it) + '»؟', ok: 'حذف', danger: true }))) return;
        try {
          await L.api.del('/api/items/' + it.id);
          const m = c.menu.value;
          m.items = m.items.filter((x) => x.id !== it.id);
          L.toast('تم الحذف');
        } catch (e) { L.fail(e); }
      }
      function itemMenu(ev, it) {
        L.openMenu(ev, [
          { label: 'تعديل', icon: 'edit', action: () => open(it) },
          { label: it.media ? 'تعديل الصورة' : 'إضافة صورة', icon: 'photo', action: () => photo(it) },
          { label: 'نسخ', icon: 'copy', action: () => duplicate(it) },
          { label: it.visible ? 'إخفاء من المنيو' : 'إظهار في المنيو', icon: it.visible ? 'eyeOff' : 'eye', action: () => patch(it, { visible: !it.visible }) },
          { sep: true },
          { label: 'حذف', icon: 'trash', danger: true, action: () => del(it) },
        ]);
      }

      /* selection and bulk actions */
      function startSelect() { selecting.value = !selecting.value; sel.value = []; }
      const toggleSel = (id) => toggleIn(sel.value, id);
      const allSel = computed(() => shown.value.length > 0 && shown.value.every((i) => sel.value.includes(i.id)));
      const selectAll = () => { sel.value = allSel.value ? [] : shown.value.map((i) => i.id); };
      async function bulk(action, value) {
        const ids = sel.value.slice();
        if (!ids.length) return;
        if (action === 'delete' && !(await L.confirmDlg({ title: 'حذف الأصناف المحددة (' + ids.length + ')؟', ok: 'حذف', danger: true }))) return;
        try {
          const j = await L.api.post('/api/cafes/' + c.cid + '/items/bulk', { ids, action, value: value === undefined ? null : value });
          L.store.menus[c.cid] = { categories: j.categories, items: j.items };
          sel.value = [];
          if (action === 'delete' || action === 'move') selecting.value = false;
          L.toast('تم');
        } catch (e) { L.fail(e); }
      }
      async function bulkMove() { const id = await L.component(PickCatDlg, { cats: cats.value, exclude: searching.value ? 0 : selCat.value }); if (id) bulk('move', id); }
      async function bulkPrice() { const v = await L.component(PriceDlg, { cur: c.cur.value }); if (v) bulk(v.action, v.value); }

      return {
        ...c, q, selCat, selecting, sel, catEl, listEl, cats, cat, count, catName, searching, shown, editCat, catMenu, chip, open, addItem,
        patch, photo, itemMenu, startSelect, toggleSel, allSel, selectAll, bulk, bulkMove, bulkPrice, price: (it) => priceText(it, c.cur.value),
      };
    },
    template: `<x-top title="المنيو">
      <button v-if="menu && cats.length" class="btn primary hide-m" type="button" @click="addItem"><x-icon name="plus"/>صنف جديد</button>
    </x-top>
    <div class="content wide">
      <div v-if="!menu" class="menu-layout"><div class="skel hide-m" style="height:320px;border-radius:20px"></div><div class="skel" style="height:420px;border-radius:20px"></div></div>
      <div v-else-if="!cats.length" class="card"><x-empty icon="menu" title="المنيو فارغ"><button class="btn primary" type="button" @click="editCat()"><x-icon name="plus"/>أضف أول قسم</button></x-empty></div>
      <div v-else class="menu-layout">
        <aside class="cat-side hide-m">
          <div class="card-h"><h3>الأقسام</h3><button class="ibtn sm" type="button" @click="editCat()" aria-label="قسم جديد"><x-icon name="plus"/></button></div>
          <div ref="catEl" class="list cat-list">
            <div v-for="k in cats" :key="k.id" class="li" :class="{on: k.id === selCat && !searching, hid: !k.visible}" @click="selCat = k.id; q = ''">
              <span class="handle" @click.stop><x-icon name="drag"/></span>
              <div class="t"><b>{{ k.name_ar || k.name_en }}</b><small>{{ count(k.id) }} صنف<template v-if="!k.visible"> · مخفي</template></small></div>
              <button class="ibtn sm" type="button" data-menu @click.stop="catMenu($event, k)" aria-label="خيارات"><x-icon name="more"/></button>
            </div>
          </div>
        </aside>
        <section style="min-width:0">
          <div class="cat-chips hide-d">
            <button v-for="k in cats" :key="k.id" type="button" class="chip" :class="{on: k.id === selCat && !searching}" data-menu @click="chip($event, k)">
              <x-icon v-if="!k.visible" name="eyeOff"/>{{ k.name_ar || k.name_en }}<small>{{ count(k.id) }}</small><x-icon v-if="k.id === selCat && !searching" name="down"/></button>
            <button type="button" class="chip" @click="editCat()" aria-label="قسم جديد"><x-icon name="plus"/></button>
          </div>
          <div class="toolbar">
            <div class="search"><x-icon name="search"/><input class="input" v-model="q" type="search" placeholder="بحث" enterkeyhint="search"></div>
            <button class="btn" :class="selecting ? 'primary' : 'ghost'" type="button" @click="startSelect"><x-icon name="check"/><span class="hide-m">تحديد</span></button>
          </div>
          <div v-if="!searching && cat" class="card-h hide-m"><h2>{{ cat.name_ar || cat.name_en }}</h2><span v-if="!cat.visible" class="badge">مخفي</span></div>
          <div v-show="shown.length" ref="listEl" class="list">
            <div v-for="it in shown" :key="it.id" class="item-row" :class="{hid: !it.visible, sold: !it.available}">
              <span v-if="!searching && !selecting" class="handle"><x-icon name="drag"/></span>
              <button v-if="selecting" type="button" class="sel" :class="{on: sel.includes(it.id)}" @click="toggleSel(it.id)" :aria-pressed="sel.includes(it.id)"><x-icon name="check"/></button>
              <x-thumb :media="it.media" :name="it.name_ar || it.name_en" @click="selecting ? toggleSel(it.id) : photo(it)"/>
              <div class="t" @click="selecting ? toggleSel(it.id) : open(it)">
                <b>{{ it.name_ar || it.name_en }}</b>
                <small><span class="p">{{ price(it) }}</span><span v-if="!it.visible" class="badge">مخفي</span><span v-if="!it.available" class="badge warn">نفد</span><span v-if="searching">{{ catName(it.category_id) }}</span></small>
              </div>
              <span class="price">{{ price(it) }}</span>
              <div class="end" v-if="!selecting">
                <x-switch sm :model-value="it.available" @update:model-value="patch(it, {available: $event})" :title="it.available ? 'متوفر' : 'نفد'"/>
                <button class="ibtn sm" type="button" data-menu @click="itemMenu($event, it)" aria-label="خيارات"><x-icon name="more"/></button>
              </div>
            </div>
          </div>
          <div v-if="!shown.length" class="card"><x-empty :icon="searching ? 'search' : 'cup'" :title="searching ? 'لا نتائج' : 'لا أصناف في هذا القسم'">
            <button v-if="!searching" class="btn primary" type="button" @click="addItem"><x-icon name="plus"/>صنف جديد</button></x-empty></div>
          <div v-if="selecting" class="bulk">
            <button class="btn" type="button" @click="selectAll"><x-icon :name="allSel ? 'x' : 'check'"/>{{ allSel ? 'إلغاء الكل' : 'الكل' }}</button>
            <b>{{ sel.length }} محدد</b>
            <template v-if="sel.length">
              <button class="btn" type="button" @click="bulk('available')"><x-icon name="check"/>متوفر</button>
              <button class="btn" type="button" @click="bulk('unavailable')"><x-icon name="pause"/>نفد</button>
              <button class="btn" type="button" @click="bulk('show')"><x-icon name="eye"/>إظهار</button>
              <button class="btn" type="button" @click="bulk('hide')"><x-icon name="eyeOff"/>إخفاء</button>
              <button class="btn" type="button" @click="bulkMove"><x-icon name="folder"/>نقل</button>
              <button class="btn" type="button" @click="bulkPrice"><x-icon name="tag"/>السعر</button>
              <button class="btn" type="button" @click="bulk('delete')"><x-icon name="trash"/>حذف</button>
            </template>
            <button class="btn" type="button" @click="startSelect" aria-label="إغلاق"><x-icon name="x"/></button>
          </div>
        </section>
      </div>
    </div>
    <button v-if="menu && cats.length && !selecting" class="fab" type="button" @click="addItem"><x-icon name="plus"/>صنف جديد</button>`,
  };

  /* ------------------------------------------------------------ item editor */
  const blankData = () => ({
    sizes: [], options: [], ingredients_ar: [], ingredients_en: [],
    notes: { origin_ar: '', origin_en: '', flavor_ar: '', flavor_en: '', roast: '' },
    allergens: [], tags: [], calories: null, caffeine: null, prep: null, pairing_id: null,
  });
  function normData(d) {
    const b = blankData();
    const x = d && typeof d === 'object' && !Array.isArray(d) ? d : {};
    const arr = (v) => (Array.isArray(v) ? v : []);
    return {
      ...b, ...x, notes: { ...b.notes, ...(x.notes && typeof x.notes === 'object' ? x.notes : {}) },
      sizes: arr(x.sizes), options: arr(x.options).map((g) => ({ ...g, choices: arr(g.choices) })),
      ingredients_ar: arr(x.ingredients_ar), ingredients_en: arr(x.ingredients_en), allergens: arr(x.allergens), tags: arr(x.tags),
    };
  }
  const PageItem = {
    setup() {
      const c = useCafe({ menu: true });
      const iid = L.route.params.iid;
      const isNew = iid === 'new';
      const f = ref(null);
      const orig = ref('');
      const missing = ref(false);
      const busy = ref(false);
      const errs = reactive({});
      const snap = () => JSON.stringify({ ...f.value, media: f.value.media ? f.value.media.id : null });
      function init() {
        const m = c.menu.value;
        if (!m || f.value) return;
        if (isNew) {
          const want = Number(L.route.query.cat) || lastCat[c.cid] || 0;
          const catId = m.categories.some((k) => k.id === want) ? want : (m.categories[0] ? m.categories[0].id : 0);
          f.value = { id: 0, category_id: catId, name_ar: '', name_en: '', desc_ar: '', desc_en: '', price: null, old_price: null, visible: true, available: true, media: null, data: blankData() };
        } else {
          const it = m.items.find((x) => x.id === Number(iid));
          if (!it) { missing.value = true; return; }
          f.value = { ...L.clone(it), data: normData(L.clone(it.data)) };
        }
        orig.value = snap();
      }
      watch(() => c.menu.value, init, { immediate: true });
      const dirty = computed(() => !!f.value && snap() !== orig.value);
      useGuard(() => dirty.value);

      const cats = computed(() => (c.menu.value ? c.menu.value.categories.slice().sort((a, b) => a.sort - b.sort || a.id - b.id) : []));
      const itemsOf = (id) => c.menu.value.items.filter((x) => x.category_id === id).sort((a, b) => a.sort - b.sort || a.id - b.id);
      const two = computed(() => c.langs.value.length > 1);
      const hasAr = computed(() => c.langs.value.includes('ar'));
      const hasEn = computed(() => c.langs.value.includes('en'));

      const useSizes = computed({
        get: () => f.value.data.sizes.length > 0,
        set: (v) => {
          const d = f.value.data;
          if (v) d.sizes = [{ id: uid(), name_ar: 'صغير', name_en: 'Small', price: f.value.price }, { id: uid(), name_ar: 'كبير', name_en: 'Large', price: null }];
          else { if (f.value.price === null && d.sizes[0]) f.value.price = d.sizes[0].price; d.sizes = []; }
        },
      });
      const addSize = () => f.value.data.sizes.push({ id: uid(), name_ar: '', name_en: '', price: null });
      const addGroup = () => f.value.data.options.push({ id: uid(), name_ar: '', name_en: '', multi: false, choices: [{ id: uid(), name_ar: '', name_en: '', price: 0 }] });
      const addChoice = (g) => g.choices.push({ id: uid(), name_ar: '', name_en: '', price: 0 });
      const rm = (arr, i) => arr.splice(i, 1);

      async function addPhoto() {
        const [file] = await pickFiles();
        if (!file) return;
        const m = await L.openStudio({ cafeId: c.cid, kind: 'item', file, table: c.table.value });
        if (m) f.value.media = m;
      }
      async function editPhoto() {
        const m = await L.openStudio({ cafeId: c.cid, kind: 'item', media: f.value.media, table: c.table.value });
        if (m) { f.value.media = m; syncMedia(c.cid, m); }
      }
      async function libPhoto() {
        const m = await L.component(L.MediaPicker, { cafeId: c.cid });
        if (m) f.value.media = m;
      }
      function photoMenu(ev) {
        L.openMenu(ev, [
          { label: 'صورة جديدة', icon: 'upload', action: addPhoto },
          { label: 'من المكتبة', icon: 'photo', action: libPhoto },
          { sep: true },
          { label: 'إزالة الصورة', icon: 'trash', danger: true, action: () => { f.value.media = null; } },
        ]);
      }

      function validate() {
        Object.keys(errs).forEach((k) => delete errs[k]);
        const v = f.value;
        const d = v.data;
        const named = (o) => String(o.name_ar || '').trim() || String(o.name_en || '').trim();
        if (!named(v)) errs.name = 'اكتب اسم الصنف';
        if (!v.category_id) errs.cat = 'اختر القسم';
        d.sizes = d.sizes.filter((s) => named(s) || s.price !== null);
        if (d.sizes.some((s) => !named(s) || s.price === null)) errs.sizes = 'أكمل اسم وسعر كل حجم';
        d.options.forEach((g) => { g.choices = g.choices.filter((ch) => named(ch)); });
        d.options = d.options.filter((g) => named(g) || g.choices.length);
        if (d.options.some((g) => !named(g) || !g.choices.length)) errs.options = 'أكمل اسم المجموعة وخياراتها';
        if (!d.sizes.length && v.old_price !== null && (v.price === null || v.old_price <= v.price)) errs.old = 'السعر قبل الخصم يجب أن يكون أعلى من السعر';
        return Object.keys(errs).length === 0;
      }
      async function save() {
        if (busy.value) return;
        if (!validate()) { L.toast(Object.values(errs)[0], 'err'); return; }
        busy.value = true;
        const v = f.value;
        const sized = v.data.sizes.length > 0;
        const body = {
          category_id: v.category_id, name_ar: v.name_ar, name_en: v.name_en, desc_ar: v.desc_ar, desc_en: v.desc_en,
          price: sized ? null : v.price, old_price: sized ? null : v.old_price, visible: v.visible, available: v.available,
          featured: true, media_id: v.media ? v.media.id : null, data: v.data,
        };
        try {
          const j = isNew ? await L.api.post('/api/cafes/' + c.cid + '/items', body) : await L.api.put('/api/items/' + v.id, body);
          const items = c.menu.value.items;
          const i = items.findIndex((x) => x.id === j.item.id);
          if (i >= 0) items.splice(i, 1, j.item); else items.push(j.item);
          lastCat[c.cid] = j.item.category_id;
          orig.value = snap();
          L.toast('تم الحفظ');
          L.navigate(c.base + '/menu');
        } catch (e) {
          if (e.fields && e.fields.name_ar) errs.name = e.message;
          if (e.fields && e.fields.category_id) errs.cat = e.message;
          L.fail(e);
        } finally { busy.value = false; }
      }
      async function del() {
        if (!(await L.confirmDlg({ title: 'حذف هذا الصنف؟', ok: 'حذف', danger: true }))) return;
        try {
          await L.api.del('/api/items/' + f.value.id);
          const m = c.menu.value;
          m.items = m.items.filter((x) => x.id !== f.value.id);
          orig.value = snap();
          L.toast('تم الحذف');
          L.navigate(c.base + '/menu');
        } catch (e) { L.fail(e); }
      }
      const caffeine = [{ value: null, label: '—' }, { value: 0, label: 'بدون' }, { value: 1, label: 'خفيف' }, { value: 2, label: 'متوسط' }, { value: 3, label: 'عالي' }];
      const roast = [{ value: '', label: '—' }, { value: 'light', label: 'فاتح' }, { value: 'medium', label: 'متوسط' }, { value: 'dark', label: 'غامق' }];
      return {
        ...c, isNew, f, missing, busy, errs, dirty, cats, itemsOf, two, hasAr, hasEn, useSizes, addSize, addGroup, addChoice, rm,
        addPhoto, editPhoto, libPhoto, photoMenu, save, del, toggleIn, caffeine, roast, TAGS: L.TAGS, ALLERGENS: L.ALLERGENS,
      };
    },
    template: `<x-top :title="isNew ? 'صنف جديد' : 'تعديل الصنف'" :back="'/c/' + cid + '/menu'"></x-top>
    <div class="content">
      <x-empty v-if="missing" icon="cup" title="الصنف غير موجود"><a class="btn ghost" :href="'/panel' + base + '/menu'">المنيو</a></x-empty>
      <div v-else-if="!f" class="editor-grid"><div class="skel" style="aspect-ratio:1;border-radius:22px"></div><div class="skel" style="height:420px;border-radius:20px"></div></div>
      <form v-else class="editor-grid" @submit.prevent="save" novalidate>
        <div class="aside">
          <div class="photo-tile" :class="{has: f.media, photo: f.media && !f.media.cutout}" :style="f.media ? {backgroundImage: 'url(' + table + ')'} : null" @click="f.media ? editPhoto() : addPhoto()" role="button" tabindex="0" aria-label="الصورة">
            <img v-if="f.media" :src="f.media.url" alt="">
            <div v-else class="add"><x-icon name="upload"/><span>إضافة صورة</span></div>
          </div>
          <div class="photo-actions">
            <template v-if="f.media">
              <button class="btn ghost sm" type="button" @click="editPhoto"><x-icon name="edit"/>تعديل</button>
              <button class="btn ghost sm" type="button" data-menu @click="photoMenu($event)"><x-icon name="swap"/>تغيير</button>
            </template>
            <button v-else class="btn ghost sm" type="button" @click="libPhoto"><x-icon name="photo"/>من المكتبة</button>
          </div>
          <div class="card" style="margin-top:14px;padding:4px 16px">
            <div class="switch-row"><div class="t"><b>ظاهر في المنيو</b></div><x-switch v-model="f.visible"/></div>
            <div class="switch-row"><div class="t"><b>متوفر</b></div><x-switch v-model="f.available"/></div>
          </div>
        </div>

        <div style="min-width:0">
          <div class="card">
            <div class="stack">
              <x-bi label="الاسم" v-model:ar="f.name_ar" v-model:en="f.name_en" :langs="langs" :max="80" :error="errs.name"/>
              <x-bi label="الوصف" area :rows="3" v-model:ar="f.desc_ar" v-model:en="f.desc_en" :langs="langs" :max="600"/>
              <x-field label="القسم" :error="errs.cat">
                <select class="select" v-model="f.category_id" :class="{bad: errs.cat}"><option v-for="k in cats" :key="k.id" :value="k.id">{{ k.name_ar || k.name_en }}</option></select>
              </x-field>
              <div class="switch-row" style="padding:4px 0"><div class="t"><b>أحجام متعددة</b></div><x-switch v-model="useSizes"/></div>
              <div v-if="!useSizes" class="pair two">
                <x-field label="السعر"><x-price v-model="f.price" :cur="cur"/></x-field>
                <x-field label="قبل الخصم" :error="errs.old"><x-price v-model="f.old_price" :cur="cur" :bad="!!errs.old" placeholder="—"/></x-field>
              </div>
              <div v-else>
                <div v-for="(s, i) in f.data.sizes" :key="s.id" class="line-row" :class="{'one-lang': !two}">
                  <input v-if="hasAr" class="input" v-model="s.name_ar" maxlength="30" dir="rtl" placeholder="الحجم">
                  <input v-if="hasEn" class="input en" v-model="s.name_en" maxlength="30" dir="ltr" placeholder="Size">
                  <x-price v-model="s.price" :cur="cur"/>
                  <button class="ibtn sm danger" type="button" @click="rm(f.data.sizes, i)" aria-label="حذف"><x-icon name="trash"/></button>
                </div>
                <small v-if="errs.sizes" class="err" style="color:var(--danger);font-size:12.5px">{{ errs.sizes }}</small>
                <button v-if="f.data.sizes.length < 6" class="btn soft sm" type="button" @click="addSize"><x-icon name="plus"/>حجم</button>
              </div>
            </div>
          </div>

          <div class="card">
            <div class="card-h"><h3>الإضافات</h3><button v-if="f.data.options.length < 6" class="btn soft sm" type="button" @click="addGroup"><x-icon name="plus"/>مجموعة</button></div>
            <p v-if="!f.data.options.length" class="muted small">مثل: نوع الحليب، الإضافات، درجة السكر</p>
            <div v-for="(g, gi) in f.data.options" :key="g.id" class="sub-card">
              <div class="row" style="margin-bottom:8px;align-items:flex-start">
                <div class="pair grow" :class="{two: two}">
                  <input v-if="hasAr" class="input" v-model="g.name_ar" maxlength="40" dir="rtl" placeholder="اسم المجموعة">
                  <input v-if="hasEn" class="input" v-model="g.name_en" maxlength="40" dir="ltr" placeholder="Group name">
                </div>
                <button class="ibtn sm danger" type="button" @click="rm(f.data.options, gi)" aria-label="حذف"><x-icon name="trash"/></button>
              </div>
              <div v-for="(ch, ci) in g.choices" :key="ch.id" class="line-row" :class="{'one-lang': !two}">
                <input v-if="hasAr" class="input" v-model="ch.name_ar" maxlength="40" dir="rtl" placeholder="خيار">
                <input v-if="hasEn" class="input en" v-model="ch.name_en" maxlength="40" dir="ltr" placeholder="Choice">
                <x-price v-model="ch.price" :cur="cur" placeholder="+0"/>
                <button class="ibtn sm" type="button" @click="rm(g.choices, ci)" aria-label="حذف"><x-icon name="x"/></button>
              </div>
              <div class="row between wrap">
                <button v-if="g.choices.length < 12" class="btn soft sm" type="button" @click="addChoice(g)"><x-icon name="plus"/>خيار</button>
                <x-switch sm v-model="g.multi" label="اختيار أكثر من واحد"/>
              </div>
            </div>
            <small v-if="errs.options" class="err" style="color:var(--danger);font-size:12.5px">{{ errs.options }}</small>
          </div>

          <div class="card">
            <div class="card-h"><h3>التفاصيل</h3></div>
            <div class="stack">
              <x-field label="الوسوم"><div class="chips"><button v-for="t in TAGS" :key="t[0]" type="button" class="chip" :class="{on: f.data.tags.includes(t[0])}" @click="toggleIn(f.data.tags, t[0])">{{ t[1] }}</button></div></x-field>
              <x-field label="المكونات" :lang="two ? 'ع' : ''" v-if="hasAr"><x-tags v-model="f.data.ingredients_ar" placeholder="اكتب واضغط إدخال"/></x-field>
              <x-field label="المكونات" :lang="two ? 'EN' : ''" v-if="hasEn"><x-tags v-model="f.data.ingredients_en" dir="ltr" placeholder="Type and press Enter"/></x-field>
              <x-field label="مسببات الحساسية"><div class="chips"><button v-for="a in ALLERGENS" :key="a[0]" type="button" class="chip" :class="{on: f.data.allergens.includes(a[0])}" @click="toggleIn(f.data.allergens, a[0])">{{ a[1] }}</button></div></x-field>
              <div class="grid c3">
                <x-field label="السعرات"><div class="input-group"><input class="input num" type="number" min="0" max="5000" inputmode="numeric" dir="ltr" v-model.number="f.data.calories"><span class="addon">kcal</span></div></x-field>
                <x-field label="وقت التحضير"><div class="input-group"><input class="input num" type="number" min="0" max="180" inputmode="numeric" dir="ltr" v-model.number="f.data.prep"><span class="addon">دقيقة</span></div></x-field>
              </div>
              <x-field label="الكافيين"><x-seg v-model="f.data.caffeine" :options="caffeine"/></x-field>
              <x-field label="يُقدَّم مع">
                <select class="select" v-model="f.data.pairing_id">
                  <option :value="null">—</option>
                  <optgroup v-for="k in cats" :key="k.id" :label="k.name_ar || k.name_en"><option v-for="x in itemsOf(k.id)" :key="x.id" :value="x.id" :disabled="x.id === f.id">{{ x.name_ar || x.name_en }}</option></optgroup>
                </select>
              </x-field>
            </div>
          </div>

          <details class="card collapse" :open="!!(f.data.notes.origin_ar || f.data.notes.origin_en || f.data.notes.flavor_ar || f.data.notes.flavor_en || f.data.notes.roast)">
            <summary><span class="grow">ملاحظات القهوة</span><x-icon name="down"/></summary>
            <div class="stack" style="margin-top:12px">
              <x-bi label="المنشأ" v-model:ar="f.data.notes.origin_ar" v-model:en="f.data.notes.origin_en" :langs="langs" :max="60"/>
              <x-bi label="النكهات" v-model:ar="f.data.notes.flavor_ar" v-model:en="f.data.notes.flavor_en" :langs="langs" :max="120"/>
              <x-field label="درجة التحميص"><x-seg v-model="f.data.notes.roast" :options="roast"/></x-field>
            </div>
          </details>

          <div class="sticky-save">
            <button v-if="!isNew" class="btn danger-ghost" type="button" @click="del" style="margin-inline-end:auto"><x-icon name="trash"/><span class="hide-m">حذف</span></button>
            <a class="btn ghost" :href="'/panel' + base + '/menu'">إلغاء</a>
            <button class="btn primary" type="submit" :disabled="busy"><x-spinner v-if="busy" sm/><x-icon v-else name="check"/>حفظ</button>
          </div>
        </div>
      </form>
    </div>`,
  };

  /* ------------------------------------------------------------ photo library */
  const PagePhotos = {
    setup() {
      const c = useCafe();
      const list = ref(null);
      const filter = ref('all');
      async function load() {
        try { list.value = (await L.api.get('/api/cafes/' + c.cid + '/media')).media; } catch (e) { L.fail(e); list.value = []; }
      }
      onMounted(load);
      const unused = computed(() => (list.value || []).filter((m) => !m.used).length);
      const shown = computed(() => (list.value || []).filter((m) => filter.value === 'all' || !m.used));
      async function upload() {
        const files = await pickFiles(true);
        for (const file of files) {
          const m = await L.openStudio({ cafeId: c.cid, kind: 'item', file, table: c.table.value });
          if (m) list.value.unshift({ ...m, used: false });
        }
      }
      async function edit(m) {
        const r = await L.openStudio({ cafeId: c.cid, kind: m.kind, media: m, table: c.table.value });
        if (!r) return;
        const i = list.value.findIndex((x) => x.id === r.id);
        if (i >= 0) list.value.splice(i, 1, { ...r, used: m.used });
        syncMedia(c.cid, r);
      }
      async function remove(m) {
        if (!(await L.confirmDlg({ title: 'حذف الصورة؟', text: m.used ? 'الصورة مستخدمة في المنيو وستُزال منه.' : '', ok: 'حذف', danger: true }))) return;
        try {
          await L.api.del('/api/media/' + m.id + (m.used ? '?force=1' : ''));
          list.value = list.value.filter((x) => x.id !== m.id);
          syncMedia(c.cid, m, true);
          L.toast('تم الحذف');
        } catch (e) { L.fail(e); }
      }
      async function save(m) {
        try { L.download(await L.api.blob(m.url_lg), 'photo-' + m.id + '.webp'); } catch (e) { L.fail(e); }
      }
      function cellMenu(ev, m) {
        L.openMenu(ev, [
          { label: 'تعديل', icon: 'edit', action: () => edit(m) },
          { label: 'تنزيل', icon: 'download', action: () => save(m) },
          { sep: true },
          { label: 'حذف', icon: 'trash', danger: true, action: () => remove(m) },
        ]);
      }
      const kindLabel = { logo: 'شعار', cover: 'غلاف' };
      return { ...c, list, filter, unused, shown, upload, cellMenu, kindLabel };
    },
    template: `<x-top title="الصور">
      <button class="btn primary hide-m" type="button" @click="upload"><x-icon name="upload"/>رفع صور</button>
    </x-top>
    <div class="content">
      <div v-if="list && unused && unused < list.length" class="toolbar"><x-seg v-model="filter" :options="[{value: 'all', label: 'الكل'}, {value: 'unused', label: 'غير مستخدمة (' + unused + ')'}]"/></div>
      <div v-if="!list" class="media-grid"><div v-for="n in 12" :key="n" class="media-cell skel"></div></div>
      <div v-else-if="!list.length" class="card"><x-empty icon="photo" title="لا توجد صور بعد"><button class="btn primary" type="button" @click="upload"><x-icon name="upload"/>رفع صور</button></x-empty></div>
      <div v-else class="media-grid">
        <button v-for="m in shown" :key="m.id" type="button" class="media-cell" :class="{photo: !m.cutout && m.kind === 'item', checker: m.cutout || m.kind !== 'item'}" data-menu @click="cellMenu($event, m)">
          <img :src="m.url_sm" alt="" loading="lazy">
          <span v-if="kindLabel[m.kind]" class="badge dark">{{ kindLabel[m.kind] }}</span>
          <span v-else-if="!m.used" class="badge">غير مستخدمة</span>
        </button>
      </div>
    </div>
    <button class="fab" type="button" @click="upload"><x-icon name="upload"/>رفع صور</button>`,
  };

  L.addRoute('/login', { name: 'login', comp: PageLogin, public: true, bare: true });
  L.addRoute('/c/:cid', { name: 'home', comp: PageHome, area: 'cafe', nav: 'home' });
  L.addRoute('/c/:cid/menu', { name: 'menu', comp: PageMenu, area: 'cafe', nav: 'menu' });
  L.addRoute('/c/:cid/menu/item/:iid', { name: 'item', comp: PageItem, area: 'cafe', nav: 'menu', noTabs: true });
  L.addRoute('/c/:cid/photos', { name: 'photos', comp: PagePhotos, area: 'cafe', nav: 'photos' });

  return { useCafe, useGuard, loadCafe, loadMenu, syncMedia, pickFiles, priceText, canManage, nameOf, uid, sortable, moved, toggleIn };
}
