// Dashboard entry: loads Vue and the dashboard modules, then mounts the shell (side bar, tab bar, banners) and the pages.
const bootEl = document.getElementById('boot');
const boot = JSON.parse(bootEl.textContent);

function fatal() {
  const root = document.getElementById('app');
  root.innerHTML = '<div class="boot"><div style="text-align:center;display:grid;gap:14px;justify-items:center">'
    + '<span>تعذّر تحميل لوحة التحكم</span><button class="btn primary" type="button">إعادة المحاولة</button></div></div>';
  root.querySelector('button').addEventListener('click', () => location.reload());
}

async function main() {
  const v = '?v=' + encodeURIComponent(boot.pv || boot.v || '1');
  const Vue = await import(boot.vue);
  const [lib, ui, studio, theme, owner, settings, admin] = await Promise.all([
    import('./lib.js' + v), import('./ui.js' + v), import('./studio.js' + v), import('./theme.js' + v),
    import('./owner.js' + v), import('./settings.js' + v), import('./admin.js' + v),
  ]);
  const { ref, computed, watch, onMounted, onBeforeUnmount } = Vue;
  const L = lib.createLib(Vue, boot);
  const T = theme.createTheme(L);

  const Shell = {
    setup() {
      const route = L.route;
      const store = L.store;
      const moreOpen = ref(false);
      const offline = ref(!navigator.onLine);
      const def = computed(() => route.def);
      const me = computed(() => store.me);
      const isSuper = computed(() => !!me.value && me.value.role === 'super');
      const impersonating = computed(() => !!me.value && !!me.value.impersonating);
      const manage = computed(() => !!me.value && ['owner', 'super'].includes(me.value.role));
      const cid = computed(() => (route.params.cid ? Number(route.params.cid) : (me.value && me.value.cafe_id) || null));
      const cafe = computed(() => {
        if (!cid.value) return null;
        if (store.cafes[cid.value]) return store.cafes[cid.value];
        return me.value && me.value.cafe && me.value.cafe.id === cid.value ? me.value.cafe : null;
      });
      const area = computed(() => (def.value ? def.value.area : ''));
      const inCafe = computed(() => area.value === 'cafe' || (area.value === 'account' && !isSuper.value && !!cid.value));
      const bare = computed(() => !!(def.value && def.value.bare));
      const current = computed(() => (def.value ? def.value.nav : ''));

      const cafeNav = computed(() => {
        const b = '/panel/c/' + cid.value;
        return [
          { id: 'home', label: 'الرئيسية', icon: 'home', to: b },
          { id: 'menu', label: 'المنيو', icon: 'menu', to: b + '/menu' },
          { id: 'photos', label: 'الصور', icon: 'photo', to: b + '/photos' },
          manage.value && { id: 'design', label: 'التصميم', icon: 'palette', to: b + '/design' },
          manage.value && { id: 'info', label: 'معلومات الكافيه', short: 'المعلومات', icon: 'store', to: b + '/info' },
          { id: 'offers', label: 'العروض', icon: 'sparkle', to: b + '/offers' },
          { id: 'qr', label: 'رمز QR', icon: 'qr', to: b + '/qr' },
          { id: 'stats', label: 'الإحصائيات', icon: 'chart', to: b + '/stats' },
          manage.value && { id: 'team', label: 'الفريق', icon: 'users', to: b + '/team' },
        ].filter(Boolean);
      });
      const adminNav = [
        { id: 'overview', label: 'نظرة عامة', short: 'الرئيسية', icon: 'home', to: '/panel/admin' },
        { id: 'cafes', label: 'الكافيهات', icon: 'store', to: '/panel/admin/cafes' },
        { id: 'users', label: 'المستخدمون', icon: 'users', to: '/panel/admin/users' },
        { id: 'settings', label: 'الإعدادات', icon: 'settings', to: '/panel/admin/settings' },
        { id: 'system', label: 'النظام', icon: 'server', to: '/panel/admin/system' },
        { id: 'logs', label: 'سجل النشاط', icon: 'file', to: '/panel/admin/logs' },
        { id: 'backups', label: 'النسخ الاحتياطية', icon: 'archive', to: '/panel/admin/backups' },
      ];
      const nav = computed(() => (inCafe.value ? cafeNav.value : isSuper.value ? adminNav : []));
      const tabs = computed(() => {
        const n = nav.value;
        if (inCafe.value) {
          const pick = ['home', 'menu', 'photos', manage.value ? 'design' : 'offers'];
          return pick.map((id) => n.find((x) => x.id === id)).filter(Boolean);
        }
        return n.slice(0, 4);
      });
      const more = computed(() => nav.value.filter((x) => !tabs.value.includes(x)));
      const inMore = computed(() => !tabs.value.some((t) => t.id === current.value));
      const noTabs = computed(() => !!(def.value && def.value.noTabs));

      // who may open which page
      const target = computed(() => {
        const d = def.value;
        if (!store.ready) return null;
        if (!me.value) return d && d.public ? null : '/login' + (route.path && route.path !== '/' && route.path !== '/login' ? '?next=' + encodeURIComponent(route.path) : '');
        if (route.path === '/' || route.name === 'login') return L.homePath();
        if (!d) return null;
        if (d.superOnly && !isSuper.value) return L.homePath();
        if (d.area === 'cafe' && !isSuper.value && Number(route.params.cid) !== Number(me.value.cafe_id)) return L.homePath();
        return null;
      });
      watch(target, (t) => { if (t) L.navigate(t, true); }, { immediate: true });
      const allowed = computed(() => store.ready && !target.value && !!def.value);
      const notFound = computed(() => store.ready && !target.value && !def.value);
      watch(() => route.key, () => { moreOpen.value = false; });

      // tab title
      watch([current, cafe, () => store.platform.name_ar], () => {
        const item = nav.value.find((x) => x.id === current.value);
        const parts = [item ? item.label : '', inCafe.value && cafe.value ? cafe.value.name_ar || cafe.value.name_en : '', store.platform.name_ar || ''];
        document.title = parts.filter(Boolean).join(' — ') || 'لوحة التحكم';
      }, { immediate: true });

      const blocked = computed(() => {
        const c = cafe.value;
        if (!inCafe.value || !c || isSuper.value) return '';
        if (c.status === 'suspended') return 'المنيو متوقف: الحساب موقوف';
        if (c.expires_at && c.expires_at < L.todayIso()) return 'المنيو متوقف: انتهى الاشتراك';
        return '';
      });
      const support = computed(() => store.platform.support_whatsapp || store.platform.support_phone || '');

      async function logout() {
        try { await L.api.post('/api/auth/logout'); } catch (e) { /* ignore */ }
        store.me = null;
        store.cafes = {};
        store.menus = {};
        try { await L.loadMe(); } catch (e) { /* ignore */ }
        L.navigate('/login', true);
      }
      L.logout = logout;
      async function stopImpersonating() {
        const back = cid.value;
        try {
          const j = await L.api.post('/api/auth/stop-impersonating');
          L.applyMe(j);
          store.cafes = {};
          store.menus = {};
          L.navigate(back ? '/admin/cafes/' + back : '/admin', true);
        } catch (e) { L.fail(e); }
      }
      const onOnline = () => { offline.value = false; };
      const onOffline = () => { offline.value = true; };
      onMounted(() => { addEventListener('online', onOnline); addEventListener('offline', onOffline); });
      onBeforeUnmount(() => { removeEventListener('online', onOnline); removeEventListener('offline', onOffline); });

      const initial = (s) => String(s || '?').trim().charAt(0);
      const roleName = computed(() => (me.value ? { super: 'مسؤول المنصة', owner: 'صاحب الكافيه', editor: 'محرر' }[me.value.role] : ''));
      return {
        route, store, def, me, isSuper, impersonating, cid, cafe, inCafe, bare, current, nav, tabs, more, inMore, noTabs, moreOpen,
        allowed, notFound, blocked, support, offline, logout, stopImpersonating, initial, roleName, home: computed(() => L.homePath()),
      };
    },
    template: `<div v-if="!store.ready" class="boot"><span class="spinner"></span></div>
    <template v-else-if="bare"><component v-if="allowed" :is="def.comp" :key="route.path"/></template>
    <div v-else class="shell" :class="{'no-tabs': noTabs}">
      <aside class="side" v-if="me">
        <div class="side-brand">
          <img v-if="store.platform.logo_url" :src="store.platform.logo_url" alt="">
          <span v-else class="mark"><x-icon name="cup"/></span>
          <div><b>{{ store.platform.name_ar }}</b><small>لوحة التحكم</small></div>
        </div>
        <template v-if="inCafe && cafe">
          <a v-if="isSuper" class="side-back" :href="'/panel/admin/cafes/' + cid"><x-icon name="fwd"/>كل الكافيهات</a>
          <div class="side-cafe">
            <img v-if="cafe.logo" :src="cafe.logo.url_sm" alt=""><span v-else class="ph">{{ initial(cafe.name_ar || cafe.name_en) }}</span>
            <div style="min-width:0"><b class="ellipsis" style="display:block">{{ cafe.name_ar || cafe.name_en }}</b><small class="ltr ellipsis" style="display:block;text-align:start">/{{ cafe.slug }}</small></div>
          </div>
        </template>
        <nav class="nav">
          <a v-for="n in nav" :key="n.id" :href="n.to" :class="{on: n.id === current}" :aria-current="n.id === current ? 'page' : null"><x-icon :name="n.icon"/>{{ n.label }}</a>
        </nav>
        <div class="side-foot">
          <a class="avatar" href="/panel/account" :aria-label="'حسابي'">{{ initial(me.name || me.username) }}</a>
          <a class="grow" href="/panel/account" style="min-width:0"><b class="ellipsis" style="display:block;font-size:14px;font-weight:500">{{ me.name }}</b><small class="muted" style="font-size:12px">{{ roleName }}</small></a>
          <button class="ibtn sm" type="button" @click="logout" aria-label="تسجيل الخروج" title="تسجيل الخروج"><x-icon name="logout"/></button>
        </div>
      </aside>
      <main class="main">
        <div v-if="offline" class="banner"><x-icon name="wifi"/>لا يوجد اتصال بالإنترنت</div>
        <div v-if="impersonating" class="banner info"><x-icon name="user"/><span>أنت داخل حساب {{ me.name }}</span><button class="btn sm primary" type="button" @click="stopImpersonating">رجوع للوحة المسؤول</button></div>
        <div v-else-if="isSuper && inCafe && cafe" class="banner info"><x-icon name="store"/><span class="ellipsis">تدير: {{ cafe.name_ar || cafe.name_en }}</span><a class="btn sm ghost" :href="'/panel/admin/cafes/' + cid">إعدادات الاشتراك</a></div>
        <div v-if="blocked" class="banner"><x-icon name="warn"/><span>{{ blocked }}</span><a v-if="support" class="btn sm ghost" :href="$L.waLink(support)" target="_blank" rel="noopener"><x-icon name="whatsapp"/>الدعم</a></div>
        <component v-if="allowed" :is="def.comp" :key="route.path"/>
        <div v-else-if="notFound" class="content"><div class="card"><x-empty icon="warn" title="الصفحة غير موجودة"><a class="btn ghost" :href="'/panel' + home">الرئيسية</a></x-empty></div></div>
      </main>
      <nav v-if="me && !noTabs && nav.length" class="tabbar">
        <a v-for="t in tabs" :key="t.id" :href="t.to" :class="{on: t.id === current}"><x-icon :name="t.icon"/><span>{{ t.short || t.label }}</span></a>
        <button type="button" :class="{on: inMore || moreOpen}" @click="moreOpen = true"><x-icon name="more"/><span>المزيد</span></button>
      </nav>
      <x-modal v-if="moreOpen" title="المزيد" @close="moreOpen = false">
        <div v-if="inCafe && cafe" class="side-cafe" style="margin:0 0 12px">
          <img v-if="cafe.logo" :src="cafe.logo.url_sm" alt=""><span v-else class="ph">{{ initial(cafe.name_ar || cafe.name_en) }}</span>
          <div style="min-width:0"><b>{{ cafe.name_ar || cafe.name_en }}</b><small class="ltr" style="display:block;text-align:start">/{{ cafe.slug }}</small></div>
        </div>
        <div class="list">
          <a v-for="n in more" :key="n.id" class="li" :href="n.to" :class="{on: n.id === current}"><x-icon :name="n.icon"/><div class="t"><b>{{ n.label }}</b></div><x-icon name="fwd" class="flip-rtl"/></a>
          <a v-if="isSuper && inCafe" class="li" href="/panel/admin/cafes"><x-icon name="store"/><div class="t"><b>كل الكافيهات</b></div><x-icon name="fwd" class="flip-rtl"/></a>
          <a class="li" href="/panel/account"><x-icon name="user"/><div class="t"><b>حسابي</b><small>{{ me.name }}</small></div><x-icon name="fwd" class="flip-rtl"/></a>
          <button class="li" type="button" @click="logout" style="color:var(--danger)"><x-icon name="logout"/><div class="t"><b>تسجيل الخروج</b></div></button>
        </div>
      </x-modal>
    </div>
    <x-dialogs/><x-popmenu/><x-toasts/>`,
  };

  const app = Vue.createApp(Shell);
  ui.installUI(app, Vue, L);
  studio.installStudio(app, Vue, L);
  const O = owner.installOwner(app, Vue, L, T);
  settings.installSettings(app, Vue, L, T, O);
  admin.installAdmin(app, Vue, L, T, O);
  app.config.errorHandler = (err) => { console.error(err); L.toast('حدث خطأ غير متوقع', 'err'); };

  try {
    await L.loadMe();
  } catch (e) {
    fatal();
    return;
  }
  if (L.store.me && L.store.me.cafe) L.store.cafes[L.store.me.cafe.id] = L.store.me.cafe;
  L.readLocation();
  L.store.ready = true;
  app.mount('#app');
}

main().catch((e) => { console.error(e); fatal(); });
