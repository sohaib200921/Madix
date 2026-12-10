// Theme helpers for the design editor and its live preview. Mirrors app/lib/Themes.php (resolve, cssVars).
export function createTheme(L) {
  const COLOR_KEYS = ['bg', 'text', 'muted', 'accent', 'button', 'button_text', 'chip'];
  const TABLES = L.boot.tables || ['walnut', 'espresso', 'oak', 'ash', 'marble', 'marble-dark', 'slate', 'terrazzo'];
  const BACKDROPS = L.boot.backdrops || ['linen', 'paper', 'concrete', 'velvet', 'plain'];
  const FONTS = ['classic', 'modern', 'elegant', 'calligraphy'];
  const NAMES = {
    table: { walnut: 'جوز', espresso: 'إسبريسو', oak: 'سنديان', ash: 'دردار', marble: 'رخام', 'marble-dark': 'رخام داكن', slate: 'أردواز', terrazzo: 'تيرازو' },
    backdrop: { linen: 'كتان', paper: 'ورق', concrete: 'إسمنت', velvet: 'مخمل', plain: 'سادة' },
    fonts: { classic: 'كلاسيكي', modern: 'عصري', elegant: 'أنيق', calligraphy: 'رقعة' },
    colors: { bg: 'الخلفية', text: 'النص', muted: 'النص الثانوي', accent: 'اللون المميز', button: 'الأزرار', button_text: 'نص الأزرار', chip: 'البطاقات' },
  };

  const hexOk = (v) => typeof v === 'string' && /^#[0-9a-f]{6}$/i.test(v.trim());
  const color = (v, d) => (hexOk(v) ? v.trim().toLowerCase() : d);
  const presets = () => L.store.presets || {};

  function resolve(theme, fallback) {
    const all = presets();
    const t = theme || {};
    let pid = t.preset;
    if (!all[pid]) pid = all[fallback] ? fallback : 'walnut';
    const p = all[pid] || { colors: {}, table: 'walnut', backdrop: 'linen', fonts: 'classic', mats: true };
    const colors = {};
    COLOR_KEYS.forEach((k) => { colors[k] = color((t.colors || {})[k], p.colors[k]); });
    const en = (v, list, d) => (list.includes(v) ? v : d);
    const tex = Number.isFinite(Number(t.texture)) && t.texture !== '' && t.texture !== null ? Math.max(0, Math.min(100, Math.round(Number(t.texture)))) : 70;
    return {
      preset: pid,
      colors,
      table: en(t.table, TABLES, p.table),
      backdrop: en(t.backdrop, BACKDROPS, p.backdrop),
      fonts: en(t.fonts, FONTS, p.fonts),
      mats: 'mats' in t ? !!t.mats : !!p.mats,
      centre: 'centre' in t ? !!t.centre : true,
      motion: en(t.motion, ['full', 'calm'], 'full'),
      texture: tex,
    };
  }

  const rgb = (hex) => { const h = hex.replace('#', ''); return [parseInt(h.slice(0, 2), 16), parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16)]; };
  const isDark = (hex) => { const [r, g, b] = rgb(hex); return (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255 < 0.5; };

  function cssVars(t) {
    const c = t.colors;
    const f = (L.boot.fonts || {})[t.fonts] || {};
    const dark = isDark(c.bg);
    const [r, g, b] = rgb(c.text);
    const [ar, ag, ab] = rgb(c.accent);
    return {
      '--bg': c.bg, '--text': c.text, '--muted': c.muted, '--accent': c.accent,
      '--btn': c.button, '--btn-text': c.button_text, '--chip': c.chip,
      '--line': `rgba(${r},${g},${b},.16)`, '--line-strong': `rgba(${r},${g},${b},.32)`,
      '--soft': `rgba(${r},${g},${b},.07)`, '--accent-soft': `rgba(${ar},${ag},${ab},.16)`,
      '--font-display-ar': f.display_ar, '--font-display-en': f.display_en,
      '--font-body': f.body, '--accent-style': f.accent_style,
      '--tex-opacity': String(Math.round((t.texture / 100) * (dark ? 1 : 0.8) * 100) / 100),
      '--scheme': dark ? 'dark' : 'light',
    };
  }

  // What the server stores: the preset plus only the colours that differ from it
  function forSave(t) {
    const r = resolve(t);
    const p = presets()[r.preset] || { colors: {} };
    const out = { preset: r.preset, table: r.table, backdrop: r.backdrop, fonts: r.fonts, mats: r.mats, centre: r.centre, motion: r.motion, texture: r.texture };
    const custom = {};
    COLOR_KEYS.forEach((k) => { if (r.colors[k] !== p.colors[k]) custom[k] = r.colors[k]; });
    if (Object.keys(custom).length) out.colors = custom;
    return out;
  }

  // Applying a preset brings its colours, table, backdrop, fonts and mats
  function fromPreset(pid, keep) {
    const p = presets()[pid];
    if (!p) return resolve(keep);
    return resolve({ preset: pid, table: p.table, backdrop: p.backdrop, fonts: p.fonts, mats: p.mats, centre: keep ? keep.centre : true, motion: keep ? keep.motion : 'full', texture: keep ? keep.texture : 70 });
  }

  const tex = L.boot.tex || { table: {}, backdrop: {} };
  const tableUrl = (id) => tex.table[id] || '';
  const backdropUrl = (id) => (id === 'plain' ? '' : tex.backdrop[id] || '');

  function message(t) {
    return {
      type: 'tawla:theme', vars: cssVars(t), dark: isDark(t.colors.bg),
      theme: { fonts: t.fonts, backdrop: t.backdrop, motion: t.motion, mats: t.mats, centre: t.centre },
      tableUrl: tableUrl(t.table), backdropUrl: backdropUrl(t.backdrop),
    };
  }

  return { COLOR_KEYS, TABLES, BACKDROPS, FONTS, NAMES, resolve, cssVars, isDark, forSave, fromPreset, tableUrl, backdropUrl, message, hexOk };
}
