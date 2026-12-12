// Platform admin: overview, cafés (create, manage, extend, suspend, impersonate, export, delete), users,
// platform settings, system health, activity log and backups.
export function installAdmin(app, Vue, L, T, O) {
  const { ref, reactive, computed, watch, onMounted } = Vue;
  const nameOf = O.nameOf;

  const ACTIONS = {
    login: 'تسجيل دخول', setup_completed: 'تثبيت المنصة', cafe_created: 'إنشاء كافيه', cafe_updated: 'تعديل بيانات الكافيه', cafe_deleted: 'حذف كافيه',
    cafe_extended: 'تمديد الاشتراك', cafe_exported: 'تصدير كافيه', cafe_imported: 'استيراد كافيه', impersonate: 'دخول بالنيابة',
    owner_password_reset: 'كلمة مرور جديدة للمالك', password_reset: 'كلمة مرور جديدة', password_changed: 'تغيير كلمة المرور',
    user_created: 'مستخدم جديد', user_updated: 'تعديل مستخدم', user_deleted: 'حذف مستخدم', settings_saved: 'إعدادات المنصة',
    backup_created: 'نسخة احتياطية', backup_deleted: 'حذف نسخة احتياطية', cafe_info: 'معلومات الكافيه', cafe_theme: 'تعديل التصميم',
    published: 'نشر المنيو', unpublished: 'إيقاف النشر', item_created: 'صنف جديد', item_deleted: 'حذف صنف', category_deleted: 'حذف قسم',
    editor_added: 'إضافة محرر', editor_removed: 'حذف محرر',
    domain_set: 'عنوان المنيو', domain_removed: 'إلغاء عنوان المنيو', domain_active: 'تفعيل عنوان المنيو', domain_manual: 'تفعيل يدوي للعنوان',
  };
  const actionLabel = (a) => ACTIONS[a] || (String(a).startsWith('bulk_') ? 'تعديل جماعي' : a);
  L.actionLabel = actionLabel;

  // subscription badge of a café summary
  function subBadge(c) {
    if (c.status === 'suspended') return { cls: 'danger', label: 'موقوف' };
    if (c.expired) return { cls: 'danger', label: 'منتهي' };
    if (c.days_left === null || c.days_left === undefined) return { cls: 'ok', label: 'بدون انتهاء' };
    if (c.days_left <= 14) return { cls: 'warn', label: c.days_left === 0 ? 'ينتهي اليوم' : 'باقي ' + c.days_left + ' يوم' };
    return { cls: 'ok', label: 'حتى ' + L.shortDate(c.expires_at) };
  }
  const addMonths = (months) => {
    const d = new Date();
    d.setMonth(d.getMonth() + months);
    return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
  };

  /* ------------------------------------------------------------ overview */
  const AdminHome = {
    setup() {
      const d = ref(null);
      onMounted(async () => { try { d.value = await L.api.get('/api/admin/overview'); } catch (e) { L.fail(e); } });
      async function extend(c, months) {
        try {
          const j = await L.api.post('/api/admin/cafes/' + c.id + '/extend', { months });
          c.expires_at = j.expires_at;
          d.value.expiring = d.value.expiring.filter((x) => x.id !== c.id);
          d.value.expired = d.value.expired.filter((x) => x.id !== c.id);
          L.toast('تم التمديد حتى ' + L.date(j.expires_at));
        } catch (e) { L.fail(e); }
      }
      return { d, extend, subBadge };
    },
    template: `<x-top title="نظرة عامة"><a class="btn primary" href="/panel/admin/cafes/new"><x-icon name="plus"/><span>كافيه جديد</span></a></x-top>
    <div class="content">
      <div v-if="!d" class="grid c4"><div v-for="n in 4" :key="n" class="skel" style="height:92px;border-radius:20px"></div></div>
      <template v-else>
        <div v-if="!d.bg.available" class="alert"><x-icon name="warn"/><span class="grow">خدمة إزالة الخلفية غير متاحة</span><a class="btn sm ghost" href="/panel/admin/system">التفاصيل</a></div>
        <div class="grid c4">
          <div class="stat"><small><x-icon name="store"/>الكافيهات</small><b>{{ d.counts.cafes }}</b><span class="sub">{{ d.counts.active }} فعّال</span></div>
          <div class="stat"><small><x-icon name="calendar"/>منتهية أو موقوفة</small><b>{{ d.counts.expired + d.counts.suspended }}</b></div>
          <div class="stat"><small><x-icon name="eye"/>مشاهدات اليوم</small><b>{{ $L.num(d.counts.views_today) }}</b></div>
          <div class="stat"><small><x-icon name="chart"/>آخر ٣٠ يوم</small><b>{{ $L.num(d.counts.views_30) }}</b><span class="sub">{{ $L.num(d.counts.visitors_30) }} زائر</span></div>
        </div>
        <div class="split" style="margin-top:14px">
          <div class="stack" style="align-content:start">
            <div class="card"><div class="card-h"><h3>الزيارات</h3></div><x-chart :series="d.series"/></div>
            <div class="card flush">
              <div class="card-h" style="padding:16px 18px 0"><h3>أحدث الكافيهات</h3><a class="btn link" href="/panel/admin/cafes">الكل</a></div>
              <x-empty v-if="!d.recent.length" icon="store" title="لا توجد كافيهات بعد"><a class="btn primary" href="/panel/admin/cafes/new"><x-icon name="plus"/>كافيه جديد</a></x-empty>
              <a v-for="c in d.recent" :key="c.id" class="li" :href="'/panel/admin/cafes/' + c.id">
                <span class="avatar">{{ (c.name_ar || c.name_en).charAt(0) }}</span>
                <div class="t"><b>{{ c.name_ar || c.name_en }}</b><small class="ltr" style="text-align:start">/{{ c.slug }}</small></div>
                <span class="badge" :class="subBadge(c).cls">{{ subBadge(c).label }}</span>
              </a>
            </div>
          </div>
          <div class="stack" style="align-content:start">
            <div v-if="d.expired.length || d.expiring.length" class="card flush">
              <div class="card-h" style="padding:16px 18px 0"><h3>الاشتراكات</h3></div>
              <div v-for="c in d.expired.concat(d.expiring)" :key="c.id" class="li">
                <div class="t"><a :href="'/panel/admin/cafes/' + c.id"><b>{{ c.name_ar || c.name_en }}</b></a><small><span class="badge" :class="subBadge(c).cls">{{ subBadge(c).label }}</span></small></div>
                <button class="btn soft sm" type="button" @click="extend(c, 1)">+ شهر</button>
                <a v-if="c.owner && c.owner.phone" class="ibtn sm" :href="$L.waLink(c.owner.phone)" target="_blank" rel="noopener" aria-label="واتساب"><x-icon name="whatsapp"/></a>
              </div>
            </div>
            <div v-if="d.top.length" class="card">
              <div class="card-h"><h3>الأكثر زيارة</h3></div>
              <div v-for="(c, i) in d.top" :key="c.id" class="bar-row"><span class="n">{{ i + 1 }}</span><div class="t"><b>{{ c.name_ar || c.name_en }}</b>
                <div class="bar"><i :style="{width: Math.max(4, c.views_30 / d.top[0].views_30 * 100) + '%'}"></i></div></div><span class="v">{{ $L.num(c.views_30) }}</span></div>
            </div>
          </div>
        </div>
      </template>
    </div>`,
  };

  /* ------------------------------------------------------------ cafés list */
  const AdminCafes = {
    setup() {
      const list = ref(null);
      const q = ref('');
      const filter = ref('all');
      async function load() {
        try { list.value = (await L.api.get('/api/admin/cafes')).cafes; } catch (e) { L.fail(e); list.value = []; }
      }
      onMounted(load);
      const counts = computed(() => {
        const l = list.value || [];
        return {
          active: l.filter((c) => c.status === 'active' && !c.expired).length,
          soon: l.filter((c) => c.status === 'active' && !c.expired && c.days_left !== null && c.days_left <= 14).length,
          off: l.filter((c) => c.status === 'suspended' || c.expired).length,
        };
      });
      const shown = computed(() => {
        const s = q.value.trim().toLowerCase();
        return (list.value || []).filter((c) => {
          if (filter.value === 'active' && !(c.status === 'active' && !c.expired)) return false;
          if (filter.value === 'soon' && !(c.status === 'active' && !c.expired && c.days_left !== null && c.days_left <= 14)) return false;
          if (filter.value === 'off' && !(c.status === 'suspended' || c.expired)) return false;
          if (!s) return true;
          return [c.name_ar, c.name_en, c.slug, c.domain && c.domain.host, c.domain && c.domain.display, c.owner && c.owner.username, c.owner && c.owner.phone, c.owner && c.owner.name]
            .some((v) => String(v || '').toLowerCase().includes(s));
        });
      });
      const filters = computed(() => [
        { value: 'all', label: 'الكل' },
        { value: 'active', label: 'فعّال (' + counts.value.active + ')' },
        counts.value.soon ? { value: 'soon', label: 'ينتهي قريباً (' + counts.value.soon + ')' } : null,
        counts.value.off ? { value: 'off', label: 'منتهي أو موقوف (' + counts.value.off + ')' } : null,
      ].filter(Boolean));
      async function importZip() {
        const inp = document.createElement('input');
        inp.type = 'file';
        inp.accept = '.zip,application/zip';
        inp.onchange = async () => {
          const f = inp.files && inp.files[0];
          if (!f) return;
          const fd = new FormData();
          fd.append('file', f);
          try {
            L.toast('جاري الاستيراد…', 'ok', 6000);
            const j = await L.api.upload('/api/admin/cafes/import', fd);
            L.toast('تم الاستيراد');
            L.navigate('/admin/cafes/' + j.id);
          } catch (e) { L.fail(e); }
        };
        inp.click();
      }
      return { list, q, filter, filters, shown, subBadge, importZip };
    },
    template: `<x-top title="الكافيهات">
      <button class="btn ghost hide-m" type="button" @click="importZip"><x-icon name="upload"/>استيراد</button>
      <a class="btn primary" href="/panel/admin/cafes/new"><x-icon name="plus"/><span>كافيه جديد</span></a>
    </x-top>
    <div class="content">
      <div class="toolbar">
        <div class="search"><x-icon name="search"/><input class="input" v-model="q" type="search" placeholder="بحث بالاسم أو الرابط أو رقم المالك"></div>
        <x-seg v-model="filter" :options="filters"/>
      </div>
      <div v-if="!list" class="skel" style="height:300px;border-radius:20px"></div>
      <div v-else-if="!list.length" class="card"><x-empty icon="store" title="لا توجد كافيهات بعد"><a class="btn primary" href="/panel/admin/cafes/new"><x-icon name="plus"/>كافيه جديد</a></x-empty></div>
      <div v-else-if="!shown.length" class="card"><x-empty icon="search" title="لا نتائج"/></div>
      <div v-else class="list">
        <a v-for="c in shown" :key="c.id" class="li" :href="'/panel/admin/cafes/' + c.id">
          <span class="avatar">{{ (c.name_ar || c.name_en).charAt(0) }}</span>
          <div class="t"><b>{{ c.name_ar || c.name_en }}</b>
            <small><span class="ltr">{{ c.domain ? c.domain.display : '/' + c.slug }}</span><template v-if="c.owner"> · {{ c.owner.name }}</template></small></div>
          <span class="muted small hide-m" style="min-width:90px">{{ c.items }} صنف · {{ $L.num(c.views_30) }} زيارة</span>
          <span v-if="!c.published" class="badge hide-m">غير منشور</span>
          <span class="badge" :class="subBadge(c).cls">{{ subBadge(c).label }}</span>
        </a>
      </div>
    </div>`,
  };

  /* ------------------------------------------------------------ café address (subdomain or own domain) */
  const STAGE_TEXT = {
    dns: 'بانتظار ربط النطاق بالسيرفر (DNS)',
    cert: 'جاري إصدار شهادة الأمان (HTTPS)',
    conflict: 'النطاق مستخدم لموقع آخر على هذا السيرفر',
    server: 'تعذّر تجهيز الموقع على السيرفر، ستُعاد المحاولة',
  };
  function domainBadge(d) {
    if (!d) return null;
    if (d.state === 'active') return d.stage ? { cls: 'info', label: 'يعمل · جاري التحديث' } : { cls: 'ok', label: 'يعمل' };
    if (d.state === 'error') return { cls: 'danger', label: d.stage === 'cert' ? 'تعذّرت شهادة الأمان' : d.stage === 'conflict' ? 'مستخدم لموقع آخر' : 'خطأ' };
    return { cls: 'warn', label: d.stage === 'cert' ? 'جاري إصدار الشهادة' : 'بانتظار DNS' };
  }
  L.domainBadge = domainBadge;
  const dotsIn = (h) => (String(h).match(/\./g) || []).length;
  // form values for a stored address
  function domainForm(d, ctx, slug) {
    const bases = (ctx && ctx.bases) || [];
    const f = { type: 'path', label: slug || '', base: bases[0] || '', host: '', www: true };
    if (!d) return f;
    if (d.kind === 'sub') {
      const b = bases.find((x) => d.host.endsWith('.' + x) && !d.host.slice(0, -x.length - 1).includes('.'));
      if (b) return { ...f, type: 'sub', label: d.host.slice(0, -b.length - 1), base: b };
    }
    return { ...f, type: 'custom', host: d.display || d.host, www: !!d.www };
  }
  // what the server stores for a form (to tell whether it changed)
  const domainKey = (f) => (f.type === 'sub' ? 'sub:' + f.label + '.' + f.base : f.type === 'custom' ? 'custom:' + f.host.trim().toLowerCase() + ':' + !!f.www : 'path');

  app.component('x-domain-pick', {
    props: { modelValue: Object, ctx: Object, errs: Object },
    emits: ['update:modelValue'],
    setup(props, { emit }) {
      const set = (k, v) => {
        const n = { ...props.modelValue, [k]: v };
        // a root domain (cafe.com) usually wants www too; a subdomain (menu.cafe.com) does not
        if (k === 'host' && !n.wwwTouched) n.www = dotsIn(String(v).replace(/^\s*https?:\/\//i, '').replace(/[/?#].*$/, '').replace(/^www\./i, '')) <= 1;
        if (k === 'www') n.wwwTouched = true;
        emit('update:modelValue', n);
      };
      const bases = computed(() => (props.ctx && props.ctx.bases) || []);
      const types = computed(() => [
        { value: 'path', label: 'رابط المنصة' },
        { value: 'sub', label: 'نطاق فرعي', disabled: !bases.value.length },
        { value: 'custom', label: 'نطاق خاص' },
      ]);
      const hostShown = computed(() => String(props.modelValue.host || '').trim().replace(/^https?:\/\//i, '').replace(/[/?#].*$/, '').replace(/^www\./i, '').toLowerCase());
      return { set, bases, types, hostShown };
    },
    template: `<div class="dom-pick">
      <x-seg block :model-value="modelValue.type" @update:model-value="set('type', $event)" :options="types"/>
      <template v-if="modelValue.type === 'sub'">
        <div class="dom-sub" dir="ltr">
          <input class="input" :class="{bad: errs && errs.label}" :value="modelValue.label" @input="set('label', $event.target.value.toLowerCase().replace(/[^a-z0-9-]/g, ''))"
            placeholder="bayt" autocapitalize="none" spellcheck="false" maxlength="63" aria-label="اسم النطاق الفرعي">
          <span class="sep">.</span>
          <select class="select" :value="modelValue.base" @change="set('base', $event.target.value)" aria-label="النطاق"><option v-for="b in bases" :key="b" :value="b">{{ b }}</option></select>
        </div>
        <small v-if="errs && (errs.label || errs.base)" class="err">{{ errs.label || errs.base }}</small>
      </template>
      <template v-else-if="modelValue.type === 'custom'">
        <input class="input" :class="{bad: errs && errs.host}" dir="ltr" :value="modelValue.host" @input="set('host', $event.target.value)"
          placeholder="baytalbunn.com" autocapitalize="none" spellcheck="false" maxlength="253" aria-label="النطاق">
        <small v-if="errs && errs.host" class="err">{{ errs.host }}</small>
        <div class="switch-row"><div class="t"><b dir="ltr">www.{{ hostShown || 'domain.com' }}</b><small>يعمل أيضاً ويحوّل إلى النطاق</small></div>
          <x-switch :model-value="modelValue.www" @update:model-value="set('www', $event)"/></div>
      </template>
      <p v-else class="muted small" style="margin:8px 0 0">المنيو على رابط المنصة فقط.</p>
    </div>`,
  });

  // DNS records the café (or the admin) adds at the domain company
  const DnsHelp = {
    props: { d: Object, ctx: Object },
    setup(props) {
      const rows = computed(() => {
        const ips = (props.ctx && props.ctx.ips) || [];
        const out = [];
        const names = [props.d.host].concat(props.d.www ? ['www.' + props.d.host] : []);
        for (const n of names) {
          ips.filter((x) => !x.includes(':')).forEach((ip) => out.push({ type: 'A', name: n, value: ip, ip: true }));
          ips.filter((x) => x.includes(':')).forEach((ip) => out.push({ type: 'AAAA', name: n, value: ip, ip: true }));
          if (!ips.length) out.push({ type: 'A', name: n, value: 'عنوان IP للسيرفر', ip: false });
        }
        return out;
      });
      const wildcard = computed(() => (props.d.kind === 'sub' ? '*.' + props.d.host.slice(props.d.host.indexOf('.') + 1) : ''));
      return { rows, wildcard };
    },
    template: `<div class="dns-help">
      <p>أضف هذه السجلات في إعدادات DNS لدى الشركة المسجّل عندها النطاق:</p>
      <div class="dns-table" dir="ltr">
        <div class="dns-row head"><span>Type</span><span>Name</span><span>Value</span></div>
        <div v-for="r in rows" :key="r.type + r.name + r.value" class="dns-row">
          <span data-l="Type">{{ r.type }}</span>
          <span data-l="Name" class="v"><bdi>{{ r.name }}</bdi><button class="ibtn sm" type="button" @click="$L.copy(r.name)" aria-label="نسخ الاسم"><x-icon name="copy"/></button></span>
          <span data-l="Value" class="v"><bdi>{{ r.value }}</bdi><button v-if="r.ip" class="ibtn sm" type="button" @click="$L.copy(r.value)" aria-label="نسخ القيمة"><x-icon name="copy"/></button></span>
        </div>
      </div>
      <p v-if="d.kind === 'custom'" class="muted small">إذا طلبت الشركة اسم المضيف (Host) فقط: اكتب <b dir="ltr">@</b> للنطاق نفسه و<b dir="ltr">www</b> لـ www.</p>
      <p v-if="wildcard" class="muted small">أو سجل واحد لكل الكافيهات: <b dir="ltr">{{ wildcard }}</b> بنفس القيمة.</p>
      <p class="muted small">مع Cloudflare: اجعل السجل «DNS only» (السحابة رمادية) حتى تصدر الشهادة.</p>
    </div>`,
  };

  const DomainCard = {
    components: { DnsHelp },
    props: { cafeId: Number, slug: String, platformUrl: String },
    emits: ['changed', 'dirty'],
    setup(props, { emit }) {
      const d = ref(null);
      const ctx = ref(null);
      const f = ref(null);
      const orig = ref('');
      const busy = ref('');
      const errs = reactive({});
      const loaded = ref(false);
      const now = ref(Date.now());
      const dirty = computed(() => !!f.value && domainKey(f.value) !== orig.value);
      let timer = 0;
      let since = Date.now();
      let fetched = Date.now();
      watch(dirty, (v) => emit('dirty', v));
      function take(j, resetForm) {
        fetched = Date.now();
        d.value = j.domain;
        ctx.value = j.domains;
        if (resetForm || !dirty.value) { f.value = domainForm(j.domain, j.domains, props.slug); orig.value = domainKey(f.value); }
        loaded.value = true;
        schedule();
      }
      async function load(quiet) {
        try { take(await L.api.get('/api/admin/cafes/' + props.cafeId + '/domain', { quiet: !!quiet }), false); } catch (e) { if (!quiet) L.fail(e); }
      }
      // while the server helper works on the address, show its progress
      function schedule() {
        clearTimeout(timer);
        const v = d.value;
        if (!v || !ctx.value || !ctx.value.worker || (v.state === 'active' && !v.stage) || v.stage === 'conflict') return;
        const wait = Date.now() - since < 180000 ? 5000 : 20000;
        timer = setTimeout(() => { if (!document.hidden) load(true); else schedule(); }, wait);
      }
      const tick = setInterval(() => { now.value = Date.now(); }, 15000);
      onMounted(() => load(false));
      Vue.onBeforeUnmount(() => { clearTimeout(timer); clearInterval(tick); });
      async function save() {
        Object.keys(errs).forEach((k) => delete errs[k]);
        if (f.value.type === 'custom' && !f.value.host.trim()) { errs.host = 'اكتب النطاق'; return; }
        if (f.value.type === 'sub' && !f.value.label) { errs.label = 'اكتب اسم النطاق الفرعي'; return; }
        if (f.value.type === 'path' && d.value && !(await L.confirmDlg({ title: 'إلغاء عنوان «' + d.value.display + '»؟', text: 'سيعمل المنيو على رابط المنصة فقط.', ok: 'إلغاء العنوان', danger: true }))) return;
        busy.value = 'save';
        try {
          const j = await L.api.put('/api/admin/cafes/' + props.cafeId + '/domain', { type: f.value.type, label: f.value.label, base: f.value.base, host: f.value.host, www: !!f.value.www });
          since = Date.now();
          take({ domain: j.cafe.domain, domains: j.domains }, true);
          emit('changed', j.cafe);
          L.toast(j.cafe.domain ? 'تم حفظ العنوان' : 'المنيو على رابط المنصة فقط');
        } catch (e) {
          Object.keys(e.fields || {}).forEach((k) => { errs[k] = e.message; });
          L.fail(e);
        } finally { busy.value = ''; }
      }
      async function check() {
        busy.value = 'check';
        try {
          const j = await L.api.post('/api/admin/cafes/' + props.cafeId + '/domain/check');
          since = Date.now();
          take({ domain: j.cafe.domain, domains: j.domains }, false);
          L.toast(ctx.value.worker ? 'سيتم الفحص خلال لحظات' : 'تم الطلب');
        } catch (e) { L.fail(e); } finally { busy.value = ''; }
      }
      async function manual() {
        if (!(await L.confirmDlg({ title: 'تفعيل «' + d.value.display + '» يدوياً؟', text: 'استعمله فقط إذا كان النطاق يفتح المنيو بـ HTTPS فعلاً (DNS والشهادة مضبوطان بدون خدمة الربط).', ok: 'تفعيل' }))) return;
        busy.value = 'manual';
        try {
          const j = await L.api.post('/api/admin/cafes/' + props.cafeId + '/domain/activate');
          take({ domain: j.cafe.domain, domains: j.domains }, false);
          emit('changed', j.cafe);
          L.toast('تم التفعيل');
        } catch (e) { L.fail(e); } finally { busy.value = ''; }
      }
      const badge = computed(() => domainBadge(d.value));
      const stageText = computed(() => (d.value ? STAGE_TEXT[d.value.stage] || STAGE_TEXT.dns : ''));
      // where a name points, read against this server's addresses
      function pointsTo(list, name) {
        if (list === '-') return name + ' لا يشير إلى أي عنوان بعد';
        const all = list.split(/\s+/).filter(Boolean);
        const mine = (ctx.value && ctx.value.ips) || [];
        const others = all.filter((ip) => !mine.includes(ip));
        if (others.length && others.length < all.length) {
          return name + ' يشير إلى هذا السيرفر، وإلى عناوين أخرى أيضاً: ' + others.join('، ') + ' — احذف هذه السجلات الزائدة (A أو AAAA) من إعدادات DNS';
        }
        return name + ' يشير الآن إلى: ' + all.join('، ');
      }
      const detail = computed(() => {
        const v = d.value;
        if (!v || !v.message) return '';
        if (v.stage === 'dns' && v.message.startsWith('www=')) return 'النطاق يعمل، لكن ' + pointsTo(v.message.slice(4), 'www.' + v.host);
        if (v.stage === 'dns') return pointsTo(v.message, 'النطاق');
        if (v.stage === 'conflict') return 'الاسم مستعمل في إعدادات موقع آخر على السيرفر (' + v.message + ')';
        return v.message;
      });
      const nextText = computed(() => {
        const v = d.value;
        if (!v || v.next_in === null || v.next_in === undefined || !ctx.value || !ctx.value.worker) return '';
        const mins = Math.round((v.next_in * 1000 - (now.value - fetched)) / 60000);
        return mins <= 0 ? 'الفحص خلال لحظات' : mins < 60 ? 'الفحص التالي بعد ' + mins + ' دقيقة' : 'الفحص التالي بعد ' + Math.round(mins / 60) + ' ساعة';
      });
      const platformShown = computed(() => String(props.platformUrl || '').replace(/^https?:\/\//, ''));
      return { d, ctx, f, busy, errs, loaded, dirty, save, check, manual, badge, stageText, detail, nextText, platformShown };
    },
    template: `<div class="card">
      <div class="card-h"><h3>عنوان المنيو</h3><span v-if="badge" class="badge" :class="badge.cls">{{ badge.label }}</span></div>
      <div v-if="!loaded" class="skel" style="height:120px;border-radius:14px"></div>
      <template v-else>
        <div class="dom-now">
          <div v-if="d" class="dom-line lead"><x-icon name="globe"/><a :href="d.url" target="_blank" rel="noopener" dir="ltr">{{ d.display }}</a><small v-if="d.www" class="muted" dir="ltr">+ www</small></div>
          <div class="dom-line"><x-icon name="link"/><span dir="ltr">{{ platformShown }}</span><small class="muted">{{ d ? 'يحوّل إلى العنوان' + (d.state === 'active' ? '' : ' بعد تفعيله') : 'رابط المنصة' }}</small></div>
        </div>
        <div v-if="d && (d.state !== 'active' || d.message)" class="dom-state" :class="d.state">
          <b>{{ d.state === 'active' ? 'تحديث العنوان: ' + stageText : stageText }}</b>
          <p v-if="detail" class="small" dir="auto">{{ detail }}</p>
          <dns-help v-if="d.state !== 'active' && (d.stage === 'dns' || !ctx.worker)" :d="d" :ctx="ctx"/>
          <div class="row wrap" style="margin-top:10px">
            <button class="btn soft sm" type="button" :disabled="!!busy" @click="check"><x-spinner v-if="busy === 'check'" sm/><x-icon v-else name="refresh"/>تحقق الآن</button>
            <button v-if="!ctx.worker && d.state !== 'active'" class="btn ghost sm" type="button" :disabled="!!busy" @click="manual"><x-icon name="check"/>تفعيل يدوي</button>
            <span v-if="nextText" class="muted small">{{ nextText }}</span>
          </div>
          <p v-if="!ctx.worker" class="muted small" style="margin-top:8px">خدمة ربط النطاقات لا تعمل على هذا السيرفر: ثبّت المنصة بسكربت التثبيت ليُربط النطاق وتصدر شهادته تلقائياً، أو اضبط DNS وHTTPS بنفسك ثم اضغط «تفعيل يدوي».</p>
        </div>
        <x-domain-pick v-model="f" :ctx="ctx" :errs="errs"/>
        <div class="form-actions"><button class="btn primary" type="button" :disabled="!dirty || !!busy" @click="save"><x-spinner v-if="busy === 'save'" sm/>حفظ العنوان</button></div>
      </template>
    </div>`,
  };

  /* ------------------------------------------------------------ new café */
  const AdminCafeNew = {
    setup() {
      const tpl = ref({});
      const cafes = ref([]);
      const f = reactive({
        name_ar: '', name_en: '', slug: '', template: 'empty', clone_id: null, preset: '', currency: '', expiry: 12, expires_at: addMonths(12),
        notes: '', owner: { name: '', phone: '', username: '', password: L.genPass() },
        domain: { type: 'path', label: '', base: '', host: '', www: true },
      });
      const dctx = ref(null);
      const slugTouched = ref(false);
      const busy = ref(false);
      const errs = reactive({});
      onMounted(async () => {
        try {
          const [a, s, dm] = await Promise.all([L.api.get('/api/admin/cafes'), L.api.get('/api/admin/settings'), L.api.get('/api/admin/domains')]);
          dctx.value = dm.domains;
          f.domain.base = (dm.domains.bases || [])[0] || '';
          tpl.value = a.templates || {};
          cafes.value = a.cafes || [];
          if (tpl.value.demo) f.template = 'demo';
          f.preset = s.settings.default_theme;
          f.currency = s.settings.default_currency;
        } catch (e) { L.fail(e); }
      });
      watch(() => f.name_en, (v) => { if (!slugTouched.value) f.slug = L.slugify(v); });
      // the subdomain follows the link until it is typed by hand
      let labelAuto = '';
      watch(() => f.slug, (v) => { if (f.domain.label === labelAuto) { f.domain.label = String(v || '').toLowerCase().replace(/[^a-z0-9-]/g, ''); labelAuto = f.domain.label; } });
      watch(() => f.expiry, (m) => { if (m > 0) f.expires_at = addMonths(m); else if (m === 0) f.expires_at = ''; });
      const templates = computed(() => {
        const o = Object.entries(tpl.value).map(([k, v]) => ({ value: k, label: v.name_ar + ' (' + v.items + ')' }));
        o.push({ value: 'empty', label: 'فارغ' });
        if (cafes.value.length) o.push({ value: 'clone', label: 'نسخ كافيه' });
        return o;
      });
      const presets = computed(() => L.store.presets || {});
      const currencies = computed(() => Object.entries(L.store.currencies || {}).map(([code, v]) => ({ code, name: v[0], sym: v[1] })));
      const expiries = [{ value: 1, label: 'شهر' }, { value: 3, label: '٣ أشهر' }, { value: 6, label: '٦ أشهر' }, { value: 12, label: 'سنة' }, { value: -1, label: 'تاريخ' }, { value: 0, label: 'بدون' }];
      async function create() {
        Object.keys(errs).forEach((k) => delete errs[k]);
        if (!f.name_ar.trim() && !f.name_en.trim()) { errs.name_ar = 'اكتب اسم الكافيه'; return; }
        busy.value = true;
        try {
          const body = { ...f, owner: { ...f.owner }, expires_at: f.expiry === 0 ? null : f.expires_at || null,
            domain: { type: f.domain.type, label: f.domain.label, base: f.domain.base, host: f.domain.host, www: !!f.domain.www } };
          delete body.expiry;
          const j = await L.api.post('/api/admin/cafes', body);
          const cr = j.credentials;
          L.navigate('/admin/cafes/' + j.cafe.id, true);
          L.component(L.CredsDlg, {
            title: 'تم إنشاء الكافيه', url: cr.url, username: cr.username, password: cr.password, phone: f.owner.phone,
          });
        } catch (e) {
          const k = Object.keys(e.fields || {})[0];
          if (k) errs[k] = e.message;
          L.fail(e);
        } finally { busy.value = false; }
      }
      const base = location.origin + '/';
      return { f, dctx, slugTouched, busy, errs, templates, presets, currencies, expiries, create, cafes, base, T, regen: () => { f.owner.password = L.genPass(); } };
    },
    template: `<x-top title="كافيه جديد" back="/admin/cafes"></x-top>
    <div class="content narrow">
      <form @submit.prevent="create" novalidate>
        <div class="card"><div class="stack">
          <x-bi label="اسم الكافيه" v-model:ar="f.name_ar" v-model:en="f.name_en" :max="80" :error="errs.name_ar"/>
          <x-field label="رابط المنيو" :error="errs.slug">
            <div class="input-group" dir="ltr"><span class="addon">{{ base }}</span><input class="input" v-model="f.slug" @input="slugTouched = true" dir="ltr" autocapitalize="none" spellcheck="false" placeholder="my-cafe"></div>
          </x-field>
        </div></div>

        <div class="sec-title">صاحب الكافيه</div>
        <div class="card"><div class="grid c2">
          <x-field label="الاسم"><input class="input" v-model="f.owner.name" maxlength="80"></x-field>
          <x-field label="الجوال"><input class="input" type="tel" v-model="f.owner.phone" dir="ltr" placeholder="+970…"></x-field>
          <x-field label="اسم المستخدم" :error="errs.username"><input class="input" v-model="f.owner.username" dir="ltr" autocapitalize="none" spellcheck="false" :placeholder="f.slug.replace(/[^a-z0-9]/g, '') || 'owner'"></x-field>
          <x-field label="كلمة المرور" :error="errs.password"><div class="input-group"><input class="input" v-model="f.owner.password" dir="ltr" spellcheck="false"><button type="button" class="ibtn" @click="regen" aria-label="توليد"><x-icon name="refresh"/></button></div></x-field>
        </div></div>

        <div class="sec-title">المحتوى</div>
        <div class="card"><div class="stack">
          <x-seg block v-model="f.template" :options="templates"/>
          <x-field v-if="f.template === 'clone'" label="الكافيه المنسوخ" :error="errs.clone_id"><select class="select" v-model="f.clone_id"><option :value="null" disabled>—</option><option v-for="c in cafes" :key="c.id" :value="c.id">{{ c.name_ar || c.name_en }}</option></select></x-field>
          <div class="grid c2">
            <x-field label="العملة"><select class="select" v-model="f.currency"><option v-for="cu in currencies" :key="cu.code" :value="cu.code">{{ cu.name }} ({{ cu.sym }})</option></select></x-field>
          </div>
        </div></div>

        <div class="sec-title">الثيم</div>
        <div class="presets">
          <button v-for="(p, id) in presets" :key="id" type="button" class="preset" :class="{on: f.preset === id}" @click="f.preset = id">
            <div class="sw" :style="{background: p.colors.bg}"><i :style="{backgroundImage: 'url(' + T.tableUrl(p.table) + ')'}"></i>
              <div class="dots"><span :style="{background: p.colors.accent}"></span><span :style="{background: p.colors.button}"></span><span :style="{background: p.colors.text}"></span></div></div>
            <div class="nm">{{ p.name_ar }}</div>
          </button>
        </div>

        <div class="sec-title">الاشتراك</div>
        <div class="card"><div class="stack">
          <x-seg v-model="f.expiry" :options="expiries"/>
          <x-field v-if="f.expiry !== 0" label="ينتهي في"><input class="input" type="date" v-model="f.expires_at" dir="ltr" :readonly="f.expiry > 0" @focus="f.expiry = -1"></x-field>
        </div></div>

        <details class="card collapse" style="margin-top:14px">
          <summary><span class="grow">خيارات إضافية</span><x-icon name="down"/></summary>
          <div class="stack" style="margin-top:12px">
            <div class="field"><span>عنوان المنيو</span><x-domain-pick v-model="f.domain" :ctx="dctx" :errs="errs"/></div>
            <x-field label="ملاحظات"><textarea class="textarea" v-model="f.notes" rows="3" maxlength="2000"></textarea></x-field>
          </div>
        </details>

        <div class="sticky-save">
          <a class="btn ghost" href="/panel/admin/cafes">إلغاء</a>
          <button class="btn primary" type="submit" :disabled="busy"><x-spinner v-if="busy" sm/><x-icon v-else name="check"/>إنشاء</button>
        </div>
      </form>
    </div>`,
  };

  /* ------------------------------------------------------------ café detail */
  const ExtendDlg = {
    props: { current: String },
    emits: ['done', 'close'],
    setup(props, { emit }) {
      const date = ref(props.current || L.todayIso());
      return { date, pick: (months) => emit('done', { months }), set: () => emit('done', { date: date.value }) };
    },
    template: `<x-modal title="تمديد الاشتراك" @close="$emit('close')">
      <div class="grid c2" style="grid-template-columns:repeat(2,1fr)">
        <button class="btn soft" type="button" @click="pick(1)">شهر</button><button class="btn soft" type="button" @click="pick(3)">٣ أشهر</button>
        <button class="btn soft" type="button" @click="pick(6)">٦ أشهر</button><button class="btn soft" type="button" @click="pick(12)">سنة</button>
      </div>
      <div class="sec-title">أو حتى تاريخ</div>
      <div class="row"><input class="input" type="date" v-model="date" dir="ltr"><button class="btn primary" type="button" @click="set">حفظ</button></div>
    </x-modal>`,
  };

  const AdminCafe = {
    components: { DomainCard },
    setup() {
      const id = Number(L.route.params.id);
      const d = ref(null);
      const f = ref(null);
      const orig = ref('');
      const busy = ref('');
      const errs = reactive({});
      async function load() {
        try {
          d.value = await L.api.get('/api/admin/cafes/' + id);
          const c = d.value.cafe;
          f.value = { name_ar: c.name_ar, name_en: c.name_en, slug: c.slug, notes: c.notes || '' };
          orig.value = JSON.stringify(f.value);
          L.store.cafes[id] = c;
        } catch (e) { L.fail(e); if (e.status === 404) L.navigate('/admin/cafes', true); }
      }
      onMounted(load);
      const dirty = computed(() => !!f.value && JSON.stringify(f.value) !== orig.value);
      const domainDirty = ref(false);
      O.useGuard(() => dirty.value || domainDirty.value);
      const cafe = computed(() => d.value && d.value.cafe);
      const sum = computed(() => d.value && d.value.summary);
      async function put(body, msg) {
        try {
          const j = await L.api.put('/api/admin/cafes/' + id, body);
          d.value.cafe = j.cafe;
          L.store.cafes[id] = j.cafe;
          Object.assign(d.value.summary, { status: j.cafe.status, published: j.cafe.published, expires_at: j.cafe.expires_at, slug: j.cafe.slug, url: j.cafe.url });
          if (msg) L.toast(msg);
          return j;
        } catch (e) {
          const k = Object.keys(e.fields || {})[0];
          if (k) errs[k] = e.message;
          L.fail(e);
          return null;
        }
      }
      async function saveInfo() {
        Object.keys(errs).forEach((k) => delete errs[k]);
        busy.value = 'info';
        const j = await put(f.value, 'تم الحفظ');
        if (j) { f.value = { name_ar: j.cafe.name_ar, name_en: j.cafe.name_en, slug: j.cafe.slug, notes: j.cafe.notes || '' }; orig.value = JSON.stringify(f.value); }
        busy.value = '';
      }
      async function setStatus(active) {
        if (!active && !(await L.confirmDlg({ title: 'إيقاف الكافيه؟', text: 'سيتوقف المنيو عن الظهور للزبائن.', ok: 'إيقاف', danger: true }))) return;
        await put({ status: active ? 'active' : 'suspended' }, active ? 'تم التفعيل' : 'تم الإيقاف');
      }
      const setPublished = (v) => put({ published: v }, v ? 'المنيو منشور' : 'تم إيقاف النشر');
      async function extend() {
        const r = await L.component(ExtendDlg, { current: cafe.value.expires_at });
        if (!r) return;
        if (r.months) {
          try {
            const j = await L.api.post('/api/admin/cafes/' + id + '/extend', { months: r.months });
            cafe.value.expires_at = j.expires_at;
            await load();
            L.toast('تم التمديد حتى ' + L.date(j.expires_at));
          } catch (e) { L.fail(e); }
        } else if (r.date) {
          if (await put({ expires_at: r.date }, 'تم الحفظ')) await load();
        }
      }
      async function noExpiry() { if (await put({ expires_at: null }, 'تم الحفظ')) await load(); }
      async function impersonate() {
        try {
          await L.api.post('/api/admin/cafes/' + id + '/impersonate');
          L.store.cafes = {};
          L.store.menus = {};
          await L.loadMe();
          L.navigate('/c/' + id, true);
        } catch (e) { L.fail(e); }
      }
      async function ownerPassword() {
        if (!(await L.confirmDlg({ title: 'كلمة مرور جديدة لصاحب الكافيه؟', ok: 'تغيير' }))) return;
        try {
          const j = await L.api.post('/api/admin/cafes/' + id + '/owner-password', {});
          const owner = d.value.users.find((u) => u.role === 'owner');
          L.component(L.CredsDlg, { title: 'كلمة المرور الجديدة', url: location.origin + '/panel', username: j.username, password: j.password, phone: owner ? owner.phone : '' });
        } catch (e) { L.fail(e); }
      }
      async function userPassword(u) {
        if (!(await L.confirmDlg({ title: 'كلمة مرور جديدة لـ ' + u.name + '؟', ok: 'تغيير' }))) return;
        try {
          const j = await L.api.post('/api/admin/users/' + u.id + '/password', {});
          L.component(L.CredsDlg, { title: 'كلمة المرور الجديدة', url: location.origin + '/panel', username: j.username, password: j.password, phone: u.phone });
        } catch (e) { L.fail(e); }
      }
      async function exportZip() {
        try {
          L.toast('جاري التجهيز…');
          L.download(await L.api.blob('/api/admin/cafes/' + id + '/export'), 'cafe-' + cafe.value.slug + '.zip');
        } catch (e) { L.fail(e); }
      }
      async function remove() {
        const ok = await L.confirmDlg({ title: 'حذف «' + nameOf(cafe.value) + '» نهائياً؟', text: 'سيُحذف المنيو والصور والحسابات. اكتب رابط الكافيه للتأكيد:', ok: 'حذف نهائي', danger: true, input: { match: cafe.value.slug } });
        if (!ok) return;
        try {
          await L.api.del('/api/admin/cafes/' + id, { confirm: cafe.value.slug });
          delete L.store.cafes[id];
          delete L.store.menus[id];
          orig.value = JSON.stringify(f.value);
          L.toast('تم الحذف');
          L.navigate('/admin/cafes', true);
        } catch (e) { L.fail(e); }
      }
      function more(ev) {
        L.openMenu(ev, [
          { label: 'كلمة مرور جديدة للمالك', icon: 'key', action: ownerPassword },
          { label: 'تصدير (ZIP)', icon: 'download', action: exportZip },
          cafe.value.expires_at ? { label: 'إلغاء تاريخ الانتهاء', icon: 'calendar', action: noExpiry } : null,
          { sep: true },
          { label: 'حذف الكافيه', icon: 'trash', danger: true, action: remove },
        ]);
      }
      // a new or removed address changes the menu's link
      function domainChanged(c) {
        d.value.cafe = c;
        L.store.cafes[id] = c;
        Object.assign(d.value.summary, { url: c.url, domain: c.domain });
      }
      return { id, d, f, busy, errs, dirty, domainDirty, cafe, sum, saveInfo, setStatus, setPublished, extend, impersonate, userPassword, more, subBadge, actionLabel, domainChanged };
    },
    template: `<x-top :title="cafe ? (cafe.name_ar || cafe.name_en) : ''" back="/admin/cafes">
      <button v-if="cafe" class="ibtn" type="button" data-menu @click="more($event)" aria-label="خيارات"><x-icon name="more"/></button>
    </x-top>
    <div class="content">
      <div v-if="!d" class="stack"><div class="skel" style="height:140px;border-radius:20px"></div><div class="skel" style="height:300px;border-radius:20px"></div></div>
      <template v-else>
        <div class="card hero">
          <div class="row wrap">
            <span class="badge" :class="subBadge(sum).cls">{{ subBadge(sum).label }}</span>
            <span class="badge" :class="cafe.published ? 'ok' : ''">{{ cafe.published ? 'منشور' : 'غير منشور' }}</span>
            <span class="grow"></span>
          </div>
          <x-copy :value="cafe.url"/>
          <div class="row wrap">
            <a class="btn primary sm" :href="'/panel/c/' + id"><x-icon name="menu"/>إدارة المنيو</a>
            <button class="btn ghost sm" type="button" @click="impersonate"><x-icon name="user"/>دخول كصاحب الكافيه</button>
            <a class="btn ghost sm" :href="cafe.url" target="_blank" rel="noopener"><x-icon name="external"/>المنيو</a>
          </div>
        </div>

        <div class="grid c2" style="margin-top:14px;align-items:start">
          <div class="stack">
            <div class="card">
              <div class="card-h"><h3>الاشتراك</h3><button class="btn soft sm" type="button" @click="extend"><x-icon name="calendar"/>تمديد</button></div>
              <div class="kv"><span>ينتهي في</span><b>{{ cafe.expires_at ? $L.date(cafe.expires_at) : 'بدون انتهاء' }}</b></div>
              <div class="kv"><span>تاريخ الإنشاء</span><b>{{ $L.date(cafe.created_at) }}</b></div>
              <div class="switch-row"><div class="t"><b>الكافيه فعّال</b></div><x-switch :model-value="cafe.status === 'active'" @update:model-value="setStatus"/></div>
              <div class="switch-row"><div class="t"><b>المنيو منشور</b></div><x-switch :model-value="cafe.published" @update:model-value="setPublished"/></div>
            </div>

            <form class="card" @submit.prevent="saveInfo">
              <div class="card-h"><h3>البيانات</h3></div>
              <div class="stack">
                <x-bi label="الاسم" v-model:ar="f.name_ar" v-model:en="f.name_en" :max="80" :error="errs.name_ar"/>
                <x-field label="الرابط" :error="errs.slug"><input class="input" v-model="f.slug" dir="ltr" autocapitalize="none" spellcheck="false"></x-field>
                <x-field label="ملاحظات"><textarea class="textarea" v-model="f.notes" rows="3" maxlength="2000"></textarea></x-field>
              </div>
              <div class="form-actions"><button class="btn primary" :disabled="!dirty || busy === 'info'"><x-spinner v-if="busy === 'info'" sm/>حفظ</button></div>
            </form>

            <domain-card :cafe-id="id" :slug="cafe.slug" :platform-url="cafe.platform_url" @changed="domainChanged" @dirty="domainDirty = $event"/>
          </div>

          <div class="stack">
            <div class="card flush">
              <div class="card-h" style="padding:16px 18px 0"><h3>الحسابات</h3></div>
              <div v-for="u in d.users" :key="u.id" class="li">
                <span class="avatar">{{ (u.name || u.username).charAt(0) }}</span>
                <div class="t"><b>{{ u.name }}</b><small><span class="ltr">{{ u.username }}</span><template v-if="u.last_login_at"> · {{ $L.ago(u.last_login_at) }}</template></small></div>
                <span class="badge" :class="u.role === 'owner' ? 'dark' : ''">{{ u.role === 'owner' ? 'المالك' : 'محرر' }}</span>
                <a v-if="u.phone" class="ibtn sm" :href="$L.waLink(u.phone)" target="_blank" rel="noopener" aria-label="واتساب"><x-icon name="whatsapp"/></a>
                <button class="ibtn sm" type="button" @click="userPassword(u)" aria-label="كلمة مرور جديدة"><x-icon name="key"/></button>
              </div>
            </div>
            <div class="card">
              <div class="card-h"><h3>آخر ٣٠ يوم</h3><span class="muted small">{{ $L.num(d.stats.totals.views) }} مشاهدة · {{ $L.num(d.stats.totals.visitors) }} زائر</span></div>
              <x-chart :series="d.stats.series" :height="150"/>
              <div class="grid c4" style="grid-template-columns:repeat(4,1fr);margin-top:12px">
                <div class="mini"><b>{{ d.counts.categories }}</b><small>قسم</small></div>
                <div class="mini"><b>{{ d.counts.items }}</b><small>صنف</small></div>
                <div class="mini"><b>{{ d.counts.media }}</b><small>صورة</small></div>
                <div class="mini"><b class="ltr">{{ $L.bytes(d.counts.bytes) }}</b><small>المساحة</small></div>
              </div>
            </div>
            <div v-if="d.log.length" class="card flush">
              <div class="card-h" style="padding:16px 18px 0"><h3>النشاط</h3></div>
              <div v-for="(l, i) in d.log.slice(0, 12)" :key="i" class="li" style="min-height:52px">
                <div class="t"><b>{{ actionLabel(l.action) }}</b><small>{{ [l.user_name, l.detail].filter(Boolean).join(' · ') }}</small></div>
                <span class="muted small">{{ $L.ago(l.created_at) }}</span>
              </div>
            </div>
          </div>
        </div>
      </template>
    </div>`,
  };

  /* ------------------------------------------------------------ users */
  const UserDlg = {
    props: { user: Object, cafes: Array },
    emits: ['done', 'close'],
    setup(props, { emit }) {
      const u = props.user;
      const f = reactive(u ? { name: u.name, username: u.username, phone: u.phone || '', status: u.status } : { role: 'owner', cafe_id: null, name: '', username: '', phone: '', password: L.genPass() });
      const busy = ref(false);
      const errs = reactive({});
      async function save() {
        Object.keys(errs).forEach((k) => delete errs[k]);
        busy.value = true;
        try {
          if (u) { await L.api.put('/api/admin/users/' + u.id, f); emit('done', { edited: true }); }
          else { const j = await L.api.post('/api/admin/users', f); emit('done', { created: true, username: j.username, password: j.password, phone: f.phone }); }
        } catch (e) {
          const k = Object.keys(e.fields || {})[0];
          if (k) errs[k] = e.message; else L.fail(e);
        } finally { busy.value = false; }
      }
      const roles = [{ value: 'owner', label: 'صاحب كافيه' }, { value: 'editor', label: 'محرر' }, { value: 'super', label: 'مسؤول' }];
      return { f, busy, errs, save, roles, regen: () => { f.password = L.genPass(); } };
    },
    template: `<x-modal :title="user ? 'تعديل المستخدم' : 'مستخدم جديد'" @close="$emit('close')">
      <form class="stack" @submit.prevent="save">
        <template v-if="!user">
          <x-seg block v-model="f.role" :options="roles"/>
          <x-field v-if="f.role !== 'super'" label="الكافيه" :error="errs.cafe_id"><select class="select" v-model="f.cafe_id"><option :value="null" disabled>—</option><option v-for="c in cafes" :key="c.id" :value="c.id">{{ c.name_ar || c.name_en }}</option></select></x-field>
        </template>
        <x-field label="الاسم" :error="errs.name"><input class="input" v-model="f.name" maxlength="80"></x-field>
        <x-field label="اسم المستخدم" :error="errs.username"><input class="input" v-model="f.username" dir="ltr" autocapitalize="none" spellcheck="false"></x-field>
        <x-field label="الجوال"><input class="input" type="tel" v-model="f.phone" dir="ltr"></x-field>
        <x-field v-if="!user" label="كلمة المرور" :error="errs.password"><div class="input-group"><input class="input" v-model="f.password" dir="ltr" spellcheck="false"><button type="button" class="ibtn" @click="regen" aria-label="توليد"><x-icon name="refresh"/></button></div></x-field>
        <div v-if="user" class="switch-row"><div class="t"><b>الحساب فعّال</b></div><x-switch :model-value="f.status === 'active'" @update:model-value="f.status = $event ? 'active' : 'disabled'"/></div>
        <button type="submit" hidden></button>
      </form>
      <template #foot><button class="btn ghost" type="button" @click="$emit('close')">إلغاء</button>
        <button class="btn primary" type="button" :disabled="busy" @click="save"><x-spinner v-if="busy" sm/>حفظ</button></template>
    </x-modal>`,
  };

  const ROLE = { super: ['مسؤول', 'dark'], owner: ['صاحب كافيه', 'info'], editor: ['محرر', ''] };
  const AdminUsers = {
    setup() {
      const list = ref(null);
      const cafes = ref([]);
      const q = ref('');
      async function load() {
        try {
          const [a, b] = await Promise.all([L.api.get('/api/admin/users'), L.api.get('/api/admin/cafes')]);
          list.value = a.users;
          cafes.value = b.cafes;
        } catch (e) { L.fail(e); list.value = []; }
      }
      onMounted(load);
      const shown = computed(() => {
        const s = q.value.trim().toLowerCase();
        return (list.value || []).filter((u) => !s || [u.name, u.username, u.phone, u.cafe_name].some((v) => String(v || '').toLowerCase().includes(s)));
      });
      async function add() {
        const r = await L.component(UserDlg, { cafes: cafes.value });
        if (!r) return;
        await load();
        L.component(L.CredsDlg, { title: 'تمت الإضافة', url: location.origin + '/panel', username: r.username, password: r.password, phone: r.phone });
      }
      async function edit(u) { const r = await L.component(UserDlg, { user: u, cafes: cafes.value }); if (r) { await load(); L.toast('تم الحفظ'); } }
      async function pass(u) {
        if (!(await L.confirmDlg({ title: 'كلمة مرور جديدة لـ ' + u.name + '؟', ok: 'تغيير' }))) return;
        try {
          const j = await L.api.post('/api/admin/users/' + u.id + '/password', {});
          L.component(L.CredsDlg, { title: 'كلمة المرور الجديدة', url: location.origin + '/panel', username: j.username, password: j.password, phone: u.phone });
        } catch (e) { L.fail(e); }
      }
      async function del(u) {
        if (!(await L.confirmDlg({ title: 'حذف ' + u.name + '؟', ok: 'حذف', danger: true }))) return;
        try { await L.api.del('/api/admin/users/' + u.id); list.value = list.value.filter((x) => x.id !== u.id); } catch (e) { L.fail(e); }
      }
      const menuFor = (ev, u) => L.openMenu(ev, [
        { label: 'تعديل', icon: 'edit', action: () => edit(u) },
        { label: 'كلمة مرور جديدة', icon: 'key', action: () => pass(u) },
        u.cafe_id ? { label: 'فتح الكافيه', icon: 'store', action: () => L.navigate('/admin/cafes/' + u.cafe_id) } : null,
        u.id !== (L.store.me && L.store.me.id) ? { sep: true } : null,
        u.id !== (L.store.me && L.store.me.id) ? { label: 'حذف', icon: 'trash', danger: true, action: () => del(u) } : null,
      ]);
      return { list, q, shown, add, menuFor, ROLE };
    },
    template: `<x-top title="المستخدمون"><button class="btn primary" type="button" @click="add"><x-icon name="plus"/><span>مستخدم جديد</span></button></x-top>
    <div class="content">
      <div class="toolbar"><div class="search"><x-icon name="search"/><input class="input" v-model="q" type="search" placeholder="بحث"></div></div>
      <div v-if="!list" class="skel" style="height:300px;border-radius:20px"></div>
      <div v-else class="list">
        <div v-for="u in shown" :key="u.id" class="li">
          <span class="avatar">{{ (u.name || u.username).charAt(0) }}</span>
          <div class="t"><b>{{ u.name }}<span v-if="u.status !== 'active'" class="badge danger" style="margin-inline-start:6px">موقوف</span></b>
            <small><span class="ltr">{{ u.username }}</span><template v-if="u.cafe_name"> · {{ u.cafe_name }}</template></small></div>
          <span class="badge hide-m" :class="ROLE[u.role][1]">{{ ROLE[u.role][0] }}</span>
          <span class="muted small hide-m" style="min-width:84px;text-align:end">{{ u.last_login_at ? $L.ago(u.last_login_at) : '—' }}</span>
          <button class="ibtn sm" type="button" data-menu @click="menuFor($event, u)" aria-label="خيارات"><x-icon name="more"/></button>
        </div>
      </div>
    </div>`,
  };

  /* ------------------------------------------------------------ platform settings */
  const AdminSettings = {
    setup() {
      const f = ref(null);
      const orig = ref('');
      const models = ref([]);
      const installed = ref([]);
      const bgMode = ref('');
      const busy = ref('');
      const platformHost = ref('');
      const newDomain = ref('');
      const domainErr = ref('');
      onMounted(async () => {
        try {
          const [j, dm] = await Promise.all([L.api.get('/api/admin/settings'), L.api.get('/api/admin/domains')]);
          f.value = j.settings;
          orig.value = JSON.stringify(j.settings);
          models.value = j.models || [];
          installed.value = j.installed || [];
          bgMode.value = j.bg_mode || '';
          platformHost.value = dm.domains.platform || '';
        } catch (e) { L.fail(e); }
      });
      // the admin's domains: cafés can get a subdomain of each
      function addDomain() {
        domainErr.value = '';
        const h = newDomain.value.trim().toLowerCase().replace(/^https?:\/\//, '').replace(/[/?#].*$/, '').replace(/\.$/, '');
        if (!h) return;
        if (!/^([a-z0-9\u0600-\u06ff](?:[a-z0-9\u0600-\u06ff-]{0,61}[a-z0-9\u0600-\u06ff])?\.)+[a-z\u0600-\u06ff]{2,}$/.test(h) && !/^([a-z0-9-]+\.)+xn--[a-z0-9-]+$/.test(h)) { domainErr.value = 'اكتب النطاق بشكل صحيح، مثل example.com'; return; }
        if (h === platformHost.value || f.value.domains.includes(h)) { domainErr.value = 'النطاق موجود في القائمة'; return; }
        if (f.value.domains.length >= 20) { domainErr.value = 'الحد ٢٠ نطاقاً'; return; }
        f.value.domains.push(h);
        newDomain.value = '';
      }
      const removeDomain = (h) => { f.value.domains = f.value.domains.filter((x) => x !== h); };
      const dirty = computed(() => !!f.value && JSON.stringify(f.value) !== orig.value);
      O.useGuard(() => dirty.value);
      async function save() {
        busy.value = 'save';
        try {
          const j = await L.api.put('/api/admin/settings', { settings: f.value });
          f.value = j.settings;
          orig.value = JSON.stringify(j.settings);
          Object.assign(L.store.platform, { name_ar: j.settings.name_ar, name_en: j.settings.name_en, support_phone: j.settings.support_phone, support_whatsapp: j.settings.support_whatsapp });
          L.toast('تم الحفظ');
        } catch (e) { L.fail(e); } finally { busy.value = ''; }
      }
      async function logo() {
        const [file] = await O.pickFiles();
        if (!file) return;
        busy.value = 'logo';
        try {
          const img = await new Promise((res, rej) => { const u = URL.createObjectURL(file); const im = new Image(); im.onload = () => { URL.revokeObjectURL(u); res(im); }; im.onerror = rej; im.src = u; });
          const s = Math.min(1, 512 / Math.max(img.naturalWidth, img.naturalHeight));
          const cv = document.createElement('canvas');
          cv.width = Math.round(img.naturalWidth * s);
          cv.height = Math.round(img.naturalHeight * s);
          cv.getContext('2d').drawImage(img, 0, 0, cv.width, cv.height);
          const b = await new Promise((r) => cv.toBlob(r, 'image/png'));
          const fd = new FormData();
          fd.append('final', b, 'logo.png');
          const j = await L.api.upload('/api/admin/settings/logo', fd);
          f.value.logo_url = j.logo_url;
          orig.value = JSON.stringify({ ...JSON.parse(orig.value), logo_url: j.logo_url });
          L.store.platform.logo_url = j.logo_url;
          L.toast('تم الحفظ');
        } catch (e) { L.fail(e); } finally { busy.value = ''; }
      }
      async function removeLogo() {
        const fd = new FormData();
        fd.append('remove', '1');
        try {
          await L.api.upload('/api/admin/settings/logo', fd);
          f.value.logo_url = '';
          orig.value = JSON.stringify({ ...JSON.parse(orig.value), logo_url: '' });
          L.store.platform.logo_url = '';
        } catch (e) { L.fail(e); }
      }
      const presets = computed(() => L.store.presets || {});
      const currencies = computed(() => Object.entries(L.store.currencies || {}).map(([code, v]) => ({ code, name: v[0], sym: v[1] })));
      const MODEL_NAMES = { silueta: 'Silueta (سريع وخفيف)', u2net: 'U²-Net (دقيق)', 'isnet-general-use': 'IS-Net (دقة عالية)', 'birefnet-general-lite': 'BiRefNet Lite (الأدق)', u2netp: 'U²-Net P (الأخف)' };
      // a model can be chosen once its file is on the server
      const modelOk = (m) => installed.value.includes(m);
      return { f, models, installed, bgMode, modelOk, busy, dirty, save, logo, removeLogo, presets, currencies, MODEL_NAMES, T, platformHost, newDomain, domainErr, addDomain, removeDomain };
    },
    template: `<x-top title="إعدادات المنصة"></x-top>
    <div class="content narrow">
      <div v-if="!f" class="skel" style="height:400px;border-radius:20px"></div>
      <form v-else @submit.prevent="save">
        <div class="card">
          <div class="row" style="margin-bottom:14px">
            <div class="brand-logo" data-menu @click="logo" role="button" tabindex="0" aria-label="الشعار" :class="{busy: busy === 'logo'}"><img v-if="f.logo_url" :src="f.logo_url" alt=""><x-icon v-else name="image"/></div>
            <div class="grow"><b>{{ f.name_ar }}</b><div class="muted small">{{ f.tagline_ar }}</div></div>
            <button v-if="f.logo_url" class="btn link" type="button" @click="removeLogo">إزالة</button>
          </div>
          <div class="stack">
            <x-bi label="اسم المنصة" v-model:ar="f.name_ar" v-model:en="f.name_en" :max="160"/>
            <x-bi label="العبارة" v-model:ar="f.tagline_ar" v-model:en="f.tagline_en" :max="160"/>
            <div class="grid c2">
              <x-field label="هاتف الدعم"><input class="input" type="tel" v-model="f.support_phone" dir="ltr"></x-field>
              <x-field label="واتساب الدعم"><input class="input" type="tel" v-model="f.support_whatsapp" dir="ltr"></x-field>
            </div>
          </div>
        </div>
        <div class="sec-title">الكافيهات الجديدة</div>
        <div class="card"><div class="stack">
          <div class="grid c2">
            <x-field label="الثيم الافتراضي"><select class="select" v-model="f.default_theme"><option v-for="(p, id) in presets" :key="id" :value="id">{{ p.name_ar }}</option></select></x-field>
            <x-field label="العملة الافتراضية"><select class="select" v-model="f.default_currency"><option v-for="cu in currencies" :key="cu.code" :value="cu.code">{{ cu.name }} ({{ cu.sym }})</option></select></x-field>
            <x-field label="تنبيه قبل انتهاء الاشتراك"><div class="input-group"><input class="input num" type="number" min="1" max="365" v-model.number="f.expiry_warn_days" dir="ltr"><span class="addon">يوم</span></div></x-field>
            <x-field label="نموذج إزالة الخلفية" :hint="bgMode === 'none' ? 'خدمة إزالة الخلفية غير مثبّتة على السيرفر' : (models.some((m) => !modelOk(m)) ? 'لإضافة نموذج: tawla ai add اسم-النموذج' : '')"><select class="select" v-model="f.bg_model"><option v-for="m in models" :key="m" :value="m" :disabled="!modelOk(m) && m !== f.bg_model">{{ (MODEL_NAMES[m] || m) + (modelOk(m) ? '' : ' — غير مثبّت') }}</option></select></x-field>
          </div>
        </div></div>
        <div class="sec-title">نطاقاتي</div>
        <div class="card"><div class="stack">
          <p class="muted small" style="margin:0">يمكن إعطاء أي كافيه نطاقاً فرعياً من هذه النطاقات (مثل <span dir="ltr">bayt.{{ platformHost || f.domains[0] || 'example.com' }}</span>). أضف في DNS لكل نطاق سجلاً عاماً <span dir="ltr">*.domain</span> يشير إلى عنوان السيرفر.</p>
          <div class="chips">
            <span v-if="platformHost" class="chip locked" dir="ltr"><x-icon name="lock"/>{{ platformHost }}</span>
            <span v-for="h in f.domains" :key="h" class="chip" dir="ltr">{{ h }}<button type="button" class="x" @click="removeDomain(h)" :aria-label="'حذف ' + h"><x-icon name="x"/></button></span>
          </div>
          <div class="input-group"><input class="input" v-model="newDomain" dir="ltr" placeholder="example.com" autocapitalize="none" spellcheck="false" @keydown.enter.prevent="addDomain"><button class="btn soft" type="button" @click="addDomain"><x-icon name="plus"/>إضافة</button></div>
          <small v-if="domainErr" class="err">{{ domainErr }}</small>
        </div></div>
        <div class="card" style="padding-top:6px;padding-bottom:6px;margin-top:14px">
          <div class="switch-row"><div class="t"><b>إظهار اسم المنصة أسفل المنيو</b></div><x-switch v-model="f.powered_by"/></div>
          <div class="switch-row"><div class="t"><b>الصفحة الرئيسية للمنصة</b></div><x-switch v-model="f.landing"/></div>
        </div>
        <div class="sticky-save"><button class="btn primary" :disabled="!dirty || busy === 'save'"><x-spinner v-if="busy === 'save'" sm/><x-icon v-else name="check"/>حفظ</button></div>
      </form>
    </div>`,
  };

  /* ------------------------------------------------------------ system */
  const AdminSystem = {
    setup() {
      const d = ref(null);
      const load = async () => { d.value = null; try { d.value = await L.api.get('/api/admin/system'); } catch (e) { L.fail(e); } };
      onMounted(load);
      const usedPct = computed(() => (d.value && d.value.disk.total ? Math.round(((d.value.disk.total - d.value.disk.free) / d.value.disk.total) * 100) : 0));
      return { d, load, usedPct };
    },
    template: `<x-top title="النظام"><button class="ibtn" type="button" @click="load" aria-label="تحديث"><x-icon name="refresh"/></button></x-top>
    <div class="content">
      <div v-if="!d" class="skel" style="height:300px;border-radius:20px"></div>
      <template v-else>
        <div class="grid c4">
          <div class="stat"><small><x-icon name="store"/>الكافيهات</small><b>{{ d.counts.cafes }}</b></div>
          <div class="stat"><small><x-icon name="users"/>المستخدمون</small><b>{{ d.counts.users }}</b></div>
          <div class="stat"><small><x-icon name="cup"/>الأصناف</small><b>{{ d.counts.items }}</b></div>
          <div class="stat"><small><x-icon name="photo"/>الصور</small><b>{{ d.counts.media }}</b></div>
        </div>
        <div class="grid c2" style="margin-top:14px;align-items:start">
          <div class="card">
            <div class="card-h"><h3>الفحوصات</h3><span class="muted small ltr">v{{ d.version }}</span></div>
            <div v-for="c in d.checks" :key="c.key" class="kv"><span class="ltr" style="text-align:start">{{ c.label }}</span><b><span class="badge" :class="c.ok ? 'ok' : 'danger'"><x-icon :name="c.ok ? 'check' : 'x'" :size="14"/>{{ c.ok ? 'سليم' : 'مشكلة' }}</span></b></div>
          </div>
          <div class="stack">
            <div class="card">
              <div class="card-h"><h3>إزالة الخلفية</h3><span class="badge" :class="d.bg.available ? 'ok' : 'danger'">{{ d.bg.available ? 'متاحة' : 'غير متاحة' }}</span></div>
              <div class="kv"><span>الطريقة</span><b class="ltr">{{ d.bg.mode }}</b></div>
              <div v-if="d.bg.model" class="kv"><span>النموذج</span><b class="ltr">{{ d.bg.model }}</b></div>
            </div>
            <div class="card">
              <div class="card-h"><h3>التخزين</h3></div>
              <div v-if="d.disk.total" style="margin-bottom:10px"><div class="bar-row" style="padding:0"><div class="t"><div class="bar" style="height:8px"><i :style="{width: usedPct + '%'}"></i></div></div><span class="v">{{ usedPct }}٪</span></div>
                <div class="muted small">متاح {{ $L.bytes(d.disk.free) }} من {{ $L.bytes(d.disk.total) }}</div></div>
              <div class="kv"><span>قاعدة البيانات</span><b class="ltr">{{ $L.bytes(d.sizes.db) }}</b></div>
              <div class="kv"><span>الصور</span><b class="ltr">{{ $L.bytes(d.sizes.uploads) }}</b></div>
              <div class="kv"><span>النسخ الاحتياطية</span><b class="ltr">{{ $L.bytes(d.sizes.backups) }}</b></div>
            </div>
            <div class="card">
              <div class="card-h"><h3>الخادم</h3></div>
              <div class="kv"><span>PHP</span><b class="ltr">{{ d.php }} ({{ d.sapi }})</b></div>
              <div class="kv"><span>المنطقة الزمنية</span><b class="ltr">{{ d.timezone }}</b></div>
              <div class="kv"><span>وقت الخادم</span><b class="ltr">{{ d.server_time }}</b></div>
              <div class="kv"><span>حجم الرفع</span><b class="ltr">{{ d.limits.upload_max_filesize }} / {{ d.limits.post_max_size }}</b></div>
              <div class="kv"><span>الذاكرة</span><b class="ltr">{{ d.limits.memory_limit }}</b></div>
            </div>
          </div>
        </div>
      </template>
    </div>`,
  };

  /* ------------------------------------------------------------ activity log */
  const AdminLogs = {
    setup() {
      const d = ref(null);
      const q = ref('');
      const page = ref(1);
      async function load() {
        try { d.value = await L.api.get('/api/admin/logs?page=' + page.value + (q.value.trim() ? '&q=' + encodeURIComponent(q.value.trim()) : '')); } catch (e) { L.fail(e); }
      }
      onMounted(load);
      watch(page, load);
      watch(q, L.debounce(() => { if (page.value !== 1) page.value = 1; else load(); }, 350));
      return { d, q, page, actionLabel };
    },
    template: `<x-top title="سجل النشاط"></x-top>
    <div class="content">
      <div class="toolbar"><div class="search"><x-icon name="search"/><input class="input" v-model="q" type="search" placeholder="بحث"></div></div>
      <div v-if="!d" class="skel" style="height:300px;border-radius:20px"></div>
      <div v-else-if="!d.logs.length" class="card"><x-empty icon="file" title="لا يوجد نشاط"/></div>
      <div v-else class="list">
        <div v-for="l in d.logs" :key="l.id" class="li" style="min-height:56px">
          <div class="t"><b>{{ actionLabel(l.action) }}<span v-if="l.cafe_name_ar || l.cafe_name_en" class="muted" style="font-weight:400"> · {{ l.cafe_name_ar || l.cafe_name_en }}</span></b>
            <small>{{ [l.user_name || l.username, l.detail].filter(Boolean).join(' · ') }}</small></div>
          <span class="muted small" style="text-align:end">{{ $L.ago(l.created_at) }}<br><span class="ltr hide-m">{{ l.ip }}</span></span>
        </div>
      </div>
      <div v-if="d && d.pages > 1" class="row" style="justify-content:center;margin-top:14px">
        <button class="btn ghost sm" type="button" :disabled="page <= 1" @click="page--"><x-icon name="fwd"/>السابق</button>
        <span class="muted small">{{ page }} / {{ d.pages }}</span>
        <button class="btn ghost sm" type="button" :disabled="page >= d.pages" @click="page++">التالي<x-icon name="back"/></button>
      </div>
    </div>`,
  };

  /* ------------------------------------------------------------ backups */
  const AdminBackups = {
    setup() {
      const list = ref(null);
      const busy = ref(false);
      onMounted(async () => { try { list.value = (await L.api.get('/api/admin/backups')).backups; } catch (e) { L.fail(e); list.value = []; } });
      async function create() {
        busy.value = true;
        try { list.value = (await L.api.post('/api/admin/backups')).backups; L.toast('تم إنشاء النسخة'); } catch (e) { L.fail(e); } finally { busy.value = false; }
      }
      async function dl(b) { try { L.download(await L.api.blob('/api/admin/backups/' + encodeURIComponent(b.name)), b.name); } catch (e) { L.fail(e); } }
      async function del(b) {
        if (!(await L.confirmDlg({ title: 'حذف النسخة؟', ok: 'حذف', danger: true }))) return;
        try { list.value = (await L.api.del('/api/admin/backups/' + encodeURIComponent(b.name))).backups; } catch (e) { L.fail(e); }
      }
      return { list, busy, create, dl, del };
    },
    template: `<x-top title="النسخ الاحتياطية"><button class="btn primary" type="button" :disabled="busy" @click="create"><x-spinner v-if="busy" sm/><x-icon v-else name="plus"/><span>نسخة جديدة</span></button></x-top>
    <div class="content narrow">
      <div v-if="!list" class="skel" style="height:200px;border-radius:20px"></div>
      <div v-else-if="!list.length" class="card"><x-empty icon="archive" title="لا توجد نسخ"/></div>
      <div v-else class="list">
        <div v-for="b in list" :key="b.name" class="li">
          <span class="thumb round" style="width:42px;height:42px"><x-icon name="archive"/></span>
          <div class="t"><b class="ltr" style="text-align:start">{{ b.name }}</b><small>{{ $L.date(b.created_at, true) }} · <span class="ltr">{{ $L.bytes(b.size) }}</span></small></div>
          <button class="ibtn sm" type="button" @click="dl(b)" aria-label="تنزيل"><x-icon name="download"/></button>
          <button class="ibtn sm danger" type="button" @click="del(b)" aria-label="حذف"><x-icon name="trash"/></button>
        </div>
      </div>
    </div>`,
  };

  L.addRoute('/admin', { name: 'admin', comp: AdminHome, area: 'admin', nav: 'overview', superOnly: true });
  L.addRoute('/admin/cafes', { name: 'admin-cafes', comp: AdminCafes, area: 'admin', nav: 'cafes', superOnly: true });
  L.addRoute('/admin/cafes/new', { name: 'admin-cafe-new', comp: AdminCafeNew, area: 'admin', nav: 'cafes', superOnly: true, noTabs: true });
  L.addRoute('/admin/cafes/:id', { name: 'admin-cafe', comp: AdminCafe, area: 'admin', nav: 'cafes', superOnly: true });
  L.addRoute('/admin/users', { name: 'admin-users', comp: AdminUsers, area: 'admin', nav: 'users', superOnly: true });
  L.addRoute('/admin/settings', { name: 'admin-settings', comp: AdminSettings, area: 'admin', nav: 'settings', superOnly: true });
  L.addRoute('/admin/system', { name: 'admin-system', comp: AdminSystem, area: 'admin', nav: 'system', superOnly: true });
  L.addRoute('/admin/logs', { name: 'admin-logs', comp: AdminLogs, area: 'admin', nav: 'logs', superOnly: true });
  L.addRoute('/admin/backups', { name: 'admin-backups', comp: AdminBackups, area: 'admin', nav: 'backups', superOnly: true });
}
