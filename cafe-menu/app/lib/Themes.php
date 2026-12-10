<?php
declare(strict_types=1);

/** Theme presets and the sanitised theme of a cafe, turned into CSS variables. */
final class Themes
{
    public const TABLES = ['walnut', 'espresso', 'oak', 'ash', 'marble', 'marble-dark', 'slate', 'terrazzo'];
    public const BACKDROPS = ['linen', 'paper', 'concrete', 'velvet', 'plain'];
    public const FONTS = ['classic', 'modern', 'elegant', 'calligraphy'];
    public const COLOR_KEYS = ['bg', 'text', 'muted', 'accent', 'button', 'button_text', 'chip'];

    public static function presets(): array
    {
        return [
            'walnut' => [
                'name_ar' => 'الأصلي — خشب الجوز', 'name_en' => 'Original walnut', 'dark' => true,
                'colors' => ['bg' => '#14161c', 'text' => '#f3eee6', 'muted' => '#a9a49b', 'accent' => '#dcb46e',
                    'button' => '#f2d6b8', 'button_text' => '#1a1410', 'chip' => '#20232a'],
                'table' => 'walnut', 'backdrop' => 'linen', 'fonts' => 'classic', 'mats' => true,
            ],
            'espresso' => [
                'name_ar' => 'إسبريسو', 'name_en' => 'Espresso', 'dark' => true,
                'colors' => ['bg' => '#17110d', 'text' => '#f4ebe1', 'muted' => '#b4a595', 'accent' => '#d08e5b',
                    'button' => '#d08e5b', 'button_text' => '#1b120c', 'chip' => '#241a14'],
                'table' => 'espresso', 'backdrop' => 'linen', 'fonts' => 'elegant', 'mats' => true,
            ],
            'latte' => [
                'name_ar' => 'لاتيه', 'name_en' => 'Latte', 'dark' => false,
                'colors' => ['bg' => '#efe6da', 'text' => '#2c1f16', 'muted' => '#7d6b5c', 'accent' => '#a8692f',
                    'button' => '#2c1f16', 'button_text' => '#f6efe6', 'chip' => '#e6dccd'],
                'table' => 'oak', 'backdrop' => 'paper', 'fonts' => 'classic', 'mats' => false,
            ],
            'marble' => [
                'name_ar' => 'رخام وذهب', 'name_en' => 'Marble & gold', 'dark' => true,
                'colors' => ['bg' => '#0f1714', 'text' => '#f1ede4', 'muted' => '#a3aaa2', 'accent' => '#cfa960',
                    'button' => '#cfa960', 'button_text' => '#111a16', 'chip' => '#18221e'],
                'table' => 'marble', 'backdrop' => 'velvet', 'fonts' => 'elegant', 'mats' => false,
            ],
            'midnight' => [
                'name_ar' => 'منتصف الليل', 'name_en' => 'Midnight', 'dark' => true,
                'colors' => ['bg' => '#0c1322', 'text' => '#eef1f6', 'muted' => '#98a3b6', 'accent' => '#e9d2a4',
                    'button' => '#e9d2a4', 'button_text' => '#0c1322', 'chip' => '#141d2f'],
                'table' => 'slate', 'backdrop' => 'linen', 'fonts' => 'modern', 'mats' => false,
            ],
            'noir' => [
                'name_ar' => 'نوار', 'name_en' => 'Noir', 'dark' => true,
                'colors' => ['bg' => '#0b0b0c', 'text' => '#f2f2f0', 'muted' => '#9c9c98', 'accent' => '#d9c7a1',
                    'button' => '#f2f2f0', 'button_text' => '#0b0b0c', 'chip' => '#18181a'],
                'table' => 'marble-dark', 'backdrop' => 'concrete', 'fonts' => 'modern', 'mats' => false,
            ],
            'terracotta' => [
                'name_ar' => 'تيراكوتا', 'name_en' => 'Terracotta', 'dark' => false,
                'colors' => ['bg' => '#ecdcca', 'text' => '#3a2219', 'muted' => '#86685a', 'accent' => '#b24f35',
                    'button' => '#b24f35', 'button_text' => '#fbf3ea', 'chip' => '#e3d0bb'],
                'table' => 'terrazzo', 'backdrop' => 'concrete', 'fonts' => 'calligraphy', 'mats' => false,
            ],
            'matcha' => [
                'name_ar' => 'ماتشا', 'name_en' => 'Matcha', 'dark' => false,
                'colors' => ['bg' => '#e5e9de', 'text' => '#1f2b1e', 'muted' => '#667264', 'accent' => '#47693f',
                    'button' => '#2f4a2b', 'button_text' => '#f1f4ec', 'chip' => '#d9dfd1'],
                'table' => 'ash', 'backdrop' => 'paper', 'fonts' => 'modern', 'mats' => false,
            ],
            'rose' => [
                'name_ar' => 'وردي', 'name_en' => 'Rose', 'dark' => false,
                'colors' => ['bg' => '#f3e5e1', 'text' => '#3b1a20', 'muted' => '#8c6870', 'accent' => '#8e2c3d',
                    'button' => '#8e2c3d', 'button_text' => '#fdf2f0', 'chip' => '#ebd7d2'],
                'table' => 'marble', 'backdrop' => 'paper', 'fonts' => 'elegant', 'mats' => false,
            ],
        ];
    }

    public static function fontStacks(): array
    {
        $body = "'IBM Plex Sans Arabic', system-ui, -apple-system, 'Segoe UI', Tahoma, sans-serif";
        return [
            'classic'     => ['display_ar' => "'Amiri', 'Times New Roman', serif", 'display_en' => "'Instrument Serif', Georgia, serif",
                'body' => $body, 'accent_style' => 'italic'],
            'modern'      => ['display_ar' => "'Reem Kufi', 'Readex Pro', sans-serif", 'display_en' => "'Outfit', 'Readex Pro', sans-serif",
                'body' => "'Readex Pro', system-ui, sans-serif", 'accent_style' => 'normal'],
            'elegant'     => ['display_ar' => "'El Messiri', 'Amiri', serif", 'display_en' => "'Cormorant Garamond', Georgia, serif",
                'body' => $body, 'accent_style' => 'italic'],
            'calligraphy' => ['display_ar' => "'Aref Ruqaa', 'Amiri', serif", 'display_en' => "'Playfair Display', Georgia, serif",
                'body' => "'Tajawal', system-ui, sans-serif", 'accent_style' => 'italic'],
        ];
    }

    /** Merges a stored theme over its preset and validates every field. */
    public static function resolve(array $theme, ?string $fallback = null): array
    {
        $presets = self::presets();
        $pid = (string) ($theme['preset'] ?? '');
        if (!isset($presets[$pid])) {
            $pid = isset($presets[$fallback ?? '']) ? (string) $fallback : 'walnut';
        }
        $p = $presets[$pid];
        $colors = [];
        foreach (self::COLOR_KEYS as $k) {
            $colors[$k] = V::color($theme['colors'][$k] ?? null, $p['colors'][$k]);
        }
        return [
            'preset'   => $pid,
            'colors'   => $colors,
            'table'    => V::enum($theme['table'] ?? null, self::TABLES, $p['table']),
            'backdrop' => V::enum($theme['backdrop'] ?? null, self::BACKDROPS, $p['backdrop']),
            'fonts'    => V::enum($theme['fonts'] ?? null, self::FONTS, $p['fonts']),
            'mats'     => array_key_exists('mats', $theme) ? V::bool($theme['mats']) : $p['mats'],
            'centre'   => array_key_exists('centre', $theme) ? V::bool($theme['centre']) : true,
            'motion'   => V::enum($theme['motion'] ?? null, ['full', 'calm'], 'full'),
            'texture'  => V::int($theme['texture'] ?? null, 0, 100, 70),
        ];
    }

    /** Theme as sent to clients: when the user customised colours we keep them; otherwise preset values. */
    public static function sanitizeForSave(array $in): array
    {
        $r = self::resolve($in);
        $p = self::presets()[$r['preset']];
        $out = ['preset' => $r['preset']];
        foreach (['table', 'backdrop', 'fonts', 'mats', 'centre', 'motion', 'texture'] as $k) {
            $out[$k] = $r[$k];
        }
        $custom = [];
        foreach ($r['colors'] as $k => $v) {
            if ($v !== $p['colors'][$k]) {
                $custom[$k] = $v;
            }
        }
        if ($custom) {
            $out['colors'] = $custom;
        }
        return $out;
    }

    public static function isDark(string $hex): bool
    {
        [$r, $g, $b] = self::rgb($hex);
        return (0.2126 * $r + 0.7152 * $g + 0.0722 * $b) / 255 < 0.5;
    }

    public static function rgb(string $hex): array
    {
        $h = ltrim($hex, '#');
        return [hexdec(substr($h, 0, 2)), hexdec(substr($h, 2, 2)), hexdec(substr($h, 4, 2))];
    }

    public static function cssVars(array $t): string
    {
        $c = $t['colors'];
        $f = self::fontStacks()[$t['fonts']];
        $dark = self::isDark($c['bg']);
        [$r, $g, $b] = self::rgb($c['text']);
        [$ar, $ag, $ab] = self::rgb($c['accent']);
        $vars = [
            '--bg' => $c['bg'], '--text' => $c['text'], '--muted' => $c['muted'], '--accent' => $c['accent'],
            '--btn' => $c['button'], '--btn-text' => $c['button_text'], '--chip' => $c['chip'],
            '--line' => "rgba($r,$g,$b,.16)", '--line-strong' => "rgba($r,$g,$b,.32)",
            '--soft' => "rgba($r,$g,$b,.07)", '--accent-soft' => "rgba($ar,$ag,$ab,.16)",
            '--font-display-ar' => $f['display_ar'], '--font-display-en' => $f['display_en'],
            '--font-body' => $f['body'], '--accent-style' => $f['accent_style'],
            '--tex-opacity' => (string) round(($t['texture'] / 100) * ($dark ? 1 : 0.8), 2),
            '--scheme' => $dark ? 'dark' : 'light',
        ];
        $out = '';
        foreach ($vars as $k => $v) {
            $out .= $k . ':' . $v . ';';
        }
        return $out;
    }
}
