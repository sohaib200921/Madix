// Shared dashboard components (registered globally).
export function installUI(app, Vue, L) {
  const { ref, reactive, computed, watch, onMounted, onBeforeUnmount, nextTick, h } = Vue;

  app.config.globalProperties.$L = L;
  app.config.globalProperties.$icon = L.icon;

  app.component('x-icon', {
    props: { name: String, size: { type: Number, default: 0 } },
    template: '<svg class="i" viewBox="0 0 24 24" aria-hidden="true" :style="size ? {width: size + \'px\', height: size + \'px\'} : null" v-html="$L.ICONS[name] || \'\'"></svg>',
  });

  app.component('x-spinner', { props: { sm: Boolean }, template: '<span class="spinner" :class="{sm}"></span>' });

  app.component('x-top', {
    props: { title: String, back: [String, Boolean] },
    setup(props) {
      const goBack = () => {
        if (typeof props.back === 'string') L.navigate(props.back);
        else history.back();
      };
      return { goBack };
    },
    template: `<header class="topbar">
      <button v-if="back" class="back" type="button" @click="goBack" aria-label="رجوع"><x-icon name="back"/></button>
      <h1>{{ title }}</h1>
      <slot/>
    </header>`,
  });

  app.component('x-switch', {
    props: { modelValue: Boolean, label: String, sm: Boolean, disabled: Boolean },
    emits: ['update:modelValue', 'change'],
    template: `<label class="switch" :class="{sm}"><input type="checkbox" :checked="modelValue" :disabled="disabled"
      @change="$emit('update:modelValue', $event.target.checked); $emit('change', $event.target.checked)"><span class="tr"></span><span v-if="label">{{ label }}</span></label>`,
  });

  app.component('x-seg', {
    props: { modelValue: [String, Number, Boolean], options: Array, block: Boolean },
    emits: ['update:modelValue'],
    template: `<div class="seg" :class="{block}" role="radiogroup">
      <button v-for="o in options" :key="String(o.value)" type="button" role="radio" :aria-checked="o.value === modelValue"
        :class="{on: o.value === modelValue}" :disabled="o.disabled" @click="$emit('update:modelValue', o.value)">
        <x-icon v-if="o.icon" :name="o.icon"/>{{ o.label }}</button></div>`,
  });

  app.component('x-field', {
    props: { label: String, error: String, hint: String, lang: String },
    template: `<label class="field"><span v-if="label">{{ label }}<i v-if="lang" class="lang-tag">{{ lang }}</i></span><slot/>
      <small v-if="error" class="err">{{ error }}</small><small v-else-if="hint" class="hint">{{ hint }}</small></label>`,
  });

  // Arabic / English pair of inputs (English only when the café uses it)
  app.component('x-bi', {
    props: { label: String, ar: String, en: String, langs: { type: Array, default: () => ['ar', 'en'] }, area: Boolean, max: Number, rows: { type: Number, default: 3 }, error: String },
    emits: ['update:ar', 'update:en'],
    template: `<div class="field">
      <span v-if="label">{{ label }}</span>
      <div class="pair" :class="{two: langs.includes('ar') && langs.includes('en') && !area}">
        <template v-if="langs.includes('ar')">
          <textarea v-if="area" class="textarea" :class="{bad: error}" dir="rtl" :rows="rows" :maxlength="max" :value="ar" @input="$emit('update:ar', $event.target.value)" :placeholder="langs.includes('en') ? 'عربي' : ''"></textarea>
          <input v-else class="input" :class="{bad: error}" dir="rtl" :maxlength="max" :value="ar" @input="$emit('update:ar', $event.target.value)" :placeholder="langs.includes('en') ? 'عربي' : ''">
        </template>
        <template v-if="langs.includes('en')">
          <textarea v-if="area" class="textarea" dir="ltr" :rows="rows" :maxlength="max" :value="en" @input="$emit('update:en', $event.target.value)" placeholder="English"></textarea>
          <input v-else class="input" dir="ltr" :maxlength="max" :value="en" @input="$emit('update:en', $event.target.value)" placeholder="English">
        </template>
      </div>
      <small v-if="error" class="err">{{ error }}</small>
    </div>`,
  });

  // Price input: accepts Arabic digits and a comma as decimal point
  app.component('x-price', {
    props: { modelValue: [Number, String, null], placeholder: String, cur: Object, bad: Boolean },
    emits: ['update:modelValue'],
    setup(props, { emit }) {
      const text = ref(props.modelValue === null || props.modelValue === undefined ? '' : String(props.modelValue));
      watch(() => props.modelValue, (v) => {
        const cur = text.value === '' ? null : Number(L.toArabicDigits(text.value).replace(',', '.'));
        if (v !== cur) text.value = v === null || v === undefined ? '' : String(v);
      });
      const onInput = (e) => {
        text.value = e.target.value;
        const s = L.toArabicDigits(e.target.value).replace(/[٫,]/g, '.').replace(/[^\d.]/g, '');
        emit('update:modelValue', s === '' || isNaN(Number(s)) ? null : Number(s));
      };
      const sym = computed(() => (props.cur ? props.cur.symbol_ar : ''));
      return { text, onInput, sym };
    },
    template: `<div class="input-group" :class="{bad}"><input class="input num" inputmode="decimal" dir="ltr" :value="text" @input="onInput" :placeholder="placeholder || '0'"><span v-if="sym" class="addon">{{ sym }}</span></div>`,
  });

  app.component('x-tags', {
    props: { modelValue: { type: Array, default: () => [] }, placeholder: String, dir: { type: String, default: 'rtl' }, max: { type: Number, default: 12 } },
    emits: ['update:modelValue'],
    setup(props, { emit }) {
      const text = ref('');
      const add = () => {
        const parts = text.value.split(/[,،\n]/).map((s) => s.trim()).filter(Boolean);
        if (!parts.length) return;
        const next = [...props.modelValue];
        parts.forEach((p) => { if (!next.includes(p) && next.length < props.max) next.push(p.slice(0, 40)); });
        emit('update:modelValue', next);
        text.value = '';
      };
      const remove = (i) => { const next = [...props.modelValue]; next.splice(i, 1); emit('update:modelValue', next); };
      const onKey = (e) => {
        if (e.key === 'Enter' || e.key === ',' || e.key === '،') { e.preventDefault(); add(); }
        else if (e.key === 'Backspace' && !text.value && props.modelValue.length) remove(props.modelValue.length - 1);
      };
      return { text, add, remove, onKey };
    },
    template: `<div class="tag-input" :dir="dir">
      <span v-for="(t, i) in modelValue" :key="t" class="chip">{{ t }}<button type="button" class="x" @click="remove(i)" aria-label="حذف"><x-icon name="x" :size="14"/></button></span>
      <input v-model="text" @keydown="onKey" @blur="add" :placeholder="modelValue.length ? '' : placeholder" enterkeyhint="done">
    </div>`,
  });

  app.component('x-empty', {
    props: { icon: { type: String, default: 'layers' }, title: String, text: String },
    template: '<div class="empty"><x-icon :name="icon"/><b v-if="title">{{ title }}</b><p v-if="text">{{ text }}</p><slot/></div>',
  });

  app.component('x-thumb', {
    props: { media: Object, name: String, round: Boolean, size: Number },
    template: `<span class="thumb" :class="{photo: media && !media.cutout, round}" :style="size ? {width: size + 'px', height: size + 'px'} : null">
      <img v-if="media" :src="media.url_sm" alt="" loading="lazy"><span v-else class="ph">{{ (name || '').trim().charAt(0) }}</span></span>`,
  });

  // Line chart of daily views/visitors
  app.component('x-chart', {
    props: { series: { type: Array, default: () => [] }, height: { type: Number, default: 180 } },
    setup(props) {
      const W = 640; // labels use the page direction (rtl): "end" puts the text to the right of x
      const geo = computed(() => {
        const s = props.series || [];
        const H = props.height;
        const pad = { t: 12, r: 8, b: 26, l: 8 };
        const max = Math.max(4, ...s.map((x) => Math.max(x.views || 0, x.visitors || 0)));
        const nice = Math.ceil(max / 4) * 4;
        const n = Math.max(1, s.length - 1);
        const X = (i) => pad.l + ((W - pad.l - pad.r) * i) / n;
        const Y = (v) => pad.t + (H - pad.t - pad.b) * (1 - v / nice);
        const line = (k) => s.map((p, i) => (i ? 'L' : 'M') + X(i).toFixed(1) + ' ' + Y(p[k] || 0).toFixed(1)).join(' ');
        const area = s.length ? line('views') + ` L${X(s.length - 1).toFixed(1)} ${Y(0)} L${X(0).toFixed(1)} ${Y(0)} Z` : '';
        const grid = [0, 0.25, 0.5, 0.75, 1].map((f) => ({ y: Y(nice * f), v: Math.round(nice * f) }));
        const step = Math.max(1, Math.ceil(s.length / 6));
        const labels = s.map((p, i) => ({ i, x: X(i), t: L.shortDate(p.day), a: i === 0 ? 'end' : i === s.length - 1 ? 'start' : 'middle' }))
          .filter((l) => (l.i % step === 0 && l.i < s.length - Math.ceil(step / 2)) || l.i === s.length - 1);
        return { H, W, views: line('views'), visitors: line('visitors'), area, grid, labels };
      });
      return { geo };
    },
    template: `<svg class="chart" :viewBox="'0 0 ' + geo.W + ' ' + geo.H" preserveAspectRatio="none" role="img">
      <g v-for="g in geo.grid" :key="g.y"><line :x1="0" :x2="geo.W" :y1="g.y" :y2="g.y" stroke="#ebe5dc" stroke-width="1"/></g>
      <path :d="geo.area" fill="rgba(168,115,63,.12)"/>
      <path :d="geo.views" fill="none" stroke="#a8733f" stroke-width="2.2" stroke-linejoin="round" vector-effect="non-scaling-stroke"/>
      <path :d="geo.visitors" fill="none" stroke="#2a201a" stroke-width="1.6" stroke-dasharray="4 4" stroke-linejoin="round" vector-effect="non-scaling-stroke"/>
      <text v-for="l in geo.labels" :key="l.i" :x="l.x" :y="geo.H - 6" font-size="11" fill="#8b8279" :text-anchor="l.a">{{ l.t }}</text>
    </svg>`,
  });

  /* ---------------------------------------------------------------- popover menu */
  const pop = reactive({ open: false, items: [], x: 0, y: 0, up: false });
  L.openMenu = (ev, items) => {
    const r = (ev.currentTarget || ev.target).getBoundingClientRect();
    pop.items = items.filter(Boolean);
    const estH = pop.items.length * 42 + 12;
    pop.up = r.bottom + estH > innerHeight - 10;
    pop.y = pop.up ? Math.max(10, r.top - estH - 4) : r.bottom + 4;
    const rtl = document.documentElement.dir === 'rtl';
    pop.x = rtl ? Math.max(10, r.left) : Math.min(innerWidth - 210, r.right - 200);
    pop.open = true;
  };
  app.component('x-popmenu', {
    setup() {
      const el = ref(null);
      const close = () => { pop.open = false; };
      const run = (it) => { close(); if (it.action) it.action(); };
      const onDoc = (e) => { if (pop.open && el.value && !el.value.contains(e.target) && !e.target.closest('[data-menu]')) close(); };
      const onKey = (e) => { if (e.key === 'Escape') close(); };
      onMounted(() => { document.addEventListener('pointerdown', onDoc, true); document.addEventListener('keydown', onKey); addEventListener('scroll', close, true); addEventListener('resize', close); });
      onBeforeUnmount(() => { document.removeEventListener('pointerdown', onDoc, true); document.removeEventListener('keydown', onKey); removeEventListener('scroll', close, true); removeEventListener('resize', close); });
      return { pop, el, run };
    },
    template: `<div v-if="pop.open" ref="el" class="menu-pop" :style="{top: pop.y + 'px', left: pop.x + 'px'}" role="menu">
      <template v-for="(it, i) in pop.items" :key="i"><hr v-if="it.sep"><button v-else type="button" role="menuitem" :class="{danger: it.danger}" @click="run(it)"><x-icon :name="it.icon || 'fwd'"/>{{ it.label }}</button></template>
    </div>`,
  });

  /* ---------------------------------------------------------------- dialogs */
  app.component('x-modal', {
    props: { title: String, wide: Boolean, xwide: Boolean, noClose: Boolean },
    emits: ['close'],
    setup(props, { emit }) {
      const onKey = (e) => { if (e.key === 'Escape' && !props.noClose) emit('close'); };
      onMounted(() => { document.addEventListener('keydown', onKey); document.body.style.overflow = 'hidden'; });
      onBeforeUnmount(() => { document.removeEventListener('keydown', onKey); if (!document.querySelector('.ov ~ .ov, .studio')) document.body.style.overflow = ''; });
      return {};
    },
    template: `<div class="ov" role="dialog" aria-modal="true"><div class="ov-bg" @click="!noClose && $emit('close')"></div>
      <div class="dlg" :class="{wide, xwide}">
        <div class="dlg-h"><h2>{{ title }}</h2><button v-if="!noClose" class="ibtn sm" type="button" @click="$emit('close')" aria-label="إغلاق"><x-icon name="x"/></button></div>
        <div class="dlg-b"><slot/></div>
        <div v-if="$slots.foot" class="dlg-f"><slot name="foot"/></div>
      </div></div>`,
  });

  app.component('x-dialogs', {
    setup() {
      const vals = reactive({});
      const okDisabled = (d) => d.type === 'confirm' && d.input && String(vals[d.id] || '').trim().toLowerCase() !== String(d.input.match).toLowerCase();
      const submit = (d) => {
        if (d.type === 'prompt') d.resolve(vals[d.id] ?? d.value);
        else if (!okDisabled(d)) d.resolve(true);
      };
      const cancel = (d) => d.resolve(d.type === 'prompt' ? null : false);
      watch(() => L.dialogs.length, () => { L.dialogs.forEach((d) => { if (d.type === 'prompt' && vals[d.id] === undefined) vals[d.id] = d.value; }); });
      return { dialogs: L.dialogs, vals, submit, cancel, okDisabled };
    },
    template: `<template v-for="d in dialogs" :key="d.id">
      <component v-if="d.type === 'component'" :is="d.comp" v-bind="d.props" @done="d.resolve($event)" @close="d.resolve(null)"/>
      <x-modal v-else :title="d.title" @close="cancel(d)">
        <p v-if="d.text" style="white-space:pre-line;color:var(--ink-2)">{{ d.text }}</p>
        <form v-if="d.type === 'prompt' || d.input" @submit.prevent="submit(d)" style="margin-top:12px">
          <input class="input" v-model="vals[d.id]" :type="d.inputType || 'text'" :placeholder="d.placeholder || (d.input && d.input.match)" autofocus dir="auto">
        </form>
        <template #foot>
          <button class="btn ghost" type="button" @click="cancel(d)">إلغاء</button>
          <button class="btn" :class="d.danger ? 'danger' : 'primary'" type="button" :disabled="okDisabled(d)" @click="submit(d)">{{ d.ok }}</button>
        </template>
      </x-modal>
    </template>`,
  });

  app.component('x-toasts', {
    setup() { return { toasts: L.toasts }; },
    template: `<div class="toasts" aria-live="polite"><div v-for="t in toasts" :key="t.id" class="toast" :class="{err: t.type === 'err'}"><x-icon :name="t.type === 'err' ? 'warn' : 'check'"/>{{ t.msg }}</div></div>`,
  });

  // Copyable value row
  app.component('x-copy', {
    props: { value: String, label: String },
    template: `<div class="link-box"><span>{{ label || value }}</span><button class="ibtn sm" type="button" @click="$L.copy(value)" aria-label="نسخ"><x-icon name="copy"/></button></div>`,
  });

  // Media picker: choose an existing photo of the café
  L.MediaPicker = {
    props: { cafeId: Number, kind: { type: String, default: 'item' } },
    emits: ['done', 'close'],
    setup(props) {
      const list = ref(null);
      onMounted(async () => {
        try { list.value = (await L.api.get(`/api/cafes/${props.cafeId}/media`)).media; } catch (e) { L.fail(e); list.value = []; }
      });
      return { list };
    },
    template: `<x-modal title="اختر صورة" wide @close="$emit('close')">
      <div v-if="!list" class="media-grid"><div v-for="n in 8" :key="n" class="media-cell skel"></div></div>
      <x-empty v-else-if="!list.length" icon="photo" title="لا توجد صور بعد"/>
      <div v-else class="media-grid">
        <button v-for="m in list" :key="m.id" type="button" class="media-cell" :class="{photo: !m.cutout, checker: m.cutout}" @click="$emit('done', m)">
          <img :src="m.url_sm" alt="" loading="lazy">
        </button>
      </div>
    </x-modal>`,
  };
}
