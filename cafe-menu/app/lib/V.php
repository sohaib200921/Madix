<?php
declare(strict_types=1);

/** Input validation and normalisation. Every API handler goes through these. */
final class V
{
    public const RESERVED_SLUGS = [
        'api', 'admin', 'panel', 'dashboard', 'login', 'logout', 'assets', 'uploads', 'setup', 'install',
        'static', 'favicon.ico', 'robots.txt', 'sitemap.xml', 'manifest.json', 'www', 'mail', 'menu', 'app',
        'help', 'support', 'about', 'privacy', 'terms', 'new', 'edit', 'qr', 'health',
    ];

    /** Single-line text: trims, drops control characters, caps length. */
    public static function str($v, int $max = 200): string
    {
        if (is_array($v) || is_object($v)) {
            return '';
        }
        $s = (string) ($v ?? '');
        if (!mb_check_encoding($s, 'UTF-8')) {
            $s = mb_convert_encoding($s, 'UTF-8', 'UTF-8');
        }
        $s = preg_replace('/[\x00-\x1F\x7F\x{200B}\x{FEFF}]+/u', ' ', $s) ?? '';
        $s = trim(preg_replace('/\s+/u', ' ', $s) ?? '');
        return mb_substr($s, 0, $max);
    }

    /** Multi-line text: keeps line breaks (max 3 in a row). */
    public static function text($v, int $max = 2000): string
    {
        if (is_array($v) || is_object($v)) {
            return '';
        }
        $s = str_replace(["\r\n", "\r"], "\n", (string) ($v ?? ''));
        if (!mb_check_encoding($s, 'UTF-8')) {
            $s = mb_convert_encoding($s, 'UTF-8', 'UTF-8');
        }
        $s = preg_replace('/[\x00-\x09\x0B-\x1F\x7F\x{200B}\x{FEFF}]+/u', ' ', $s) ?? '';
        $s = preg_replace('/[ \t]+/u', ' ', $s) ?? '';
        $s = preg_replace("/\n{3,}/", "\n\n", $s) ?? '';
        return mb_substr(trim($s), 0, $max);
    }

    public static function int($v, int $min = PHP_INT_MIN, int $max = PHP_INT_MAX, ?int $default = null): ?int
    {
        if ($v === null || $v === '' || is_array($v) || !is_numeric($v)) {
            return $default;
        }
        $i = (int) round((float) $v);
        return max($min, min($max, $i));
    }

    /** Price-like number: >= 0, max 3 decimals; null when empty. */
    public static function money($v): ?float
    {
        if ($v === null || $v === '' || is_array($v)) {
            return null;
        }
        $s = str_replace(['٫', ','], '.', strtr((string) $v, ['٠' => '0', '١' => '1', '٢' => '2', '٣' => '3',
            '٤' => '4', '٥' => '5', '٦' => '6', '٧' => '7', '٨' => '8', '٩' => '9']));
        if (!is_numeric($s)) {
            return null;
        }
        $f = round((float) $s, 3);
        return ($f < 0 || $f > 100000000) ? null : $f;
    }

    public static function bool($v): bool
    {
        return $v === true || $v === 1 || $v === '1' || $v === 'true' || $v === 'on';
    }

    public static function enum($v, array $allowed, $default)
    {
        return in_array($v, $allowed, true) ? $v : $default;
    }

    public static function color($v, string $default): string
    {
        $v = is_string($v) ? strtolower(trim($v)) : '';
        return preg_match('/^#[0-9a-f]{6}$/', $v) ? $v : $default;
    }

    public static function slug($v): string
    {
        $s = strtolower(self::str($v, 60));
        $s = preg_replace('/[^a-z0-9\-]+/', '-', $s) ?? '';
        return trim(preg_replace('/-+/', '-', $s) ?? '', '-');
    }

    public static function validSlug(string $s): bool
    {
        return (bool) preg_match('/^[a-z0-9](?:[a-z0-9\-]{0,38}[a-z0-9])?$/', $s)
            && !in_array($s, self::RESERVED_SLUGS, true);
    }

    public static function username($v): string
    {
        $s = strtolower(self::str($v, 40));
        return preg_match('/^[a-z0-9._\-]{3,40}$/', $s) ? $s : '';
    }

    /** Phone for links: digits only with optional leading +. */
    public static function phone($v): string
    {
        $s = strtr(self::str($v, 30), ['٠' => '0', '١' => '1', '٢' => '2', '٣' => '3', '٤' => '4',
            '٥' => '5', '٦' => '6', '٧' => '7', '٨' => '8', '٩' => '9']);
        $plus = strncmp(ltrim($s), '+', 1) === 0;
        $digits = preg_replace('/\D+/', '', $s) ?? '';
        if ($digits === '' || strlen($digits) < 6 || strlen($digits) > 16) {
            return '';
        }
        return ($plus ? '+' : '') . $digits;
    }

    public static function url($v): string
    {
        $s = self::str($v, 500);
        if ($s === '') {
            return '';
        }
        if (!preg_match('~^https?://~i', $s)) {
            $s = 'https://' . $s;
        }
        $parts = parse_url($s);
        if (!$parts || empty($parts['host']) || !in_array(strtolower($parts['scheme'] ?? ''), ['http', 'https'], true)) {
            return '';
        }
        return $s;
    }

    /** Social handle or URL -> handle without @ (letters, digits, . _ -). */
    public static function handle($v): string
    {
        $s = self::str($v, 200);
        if (preg_match('~^(?:https?://)?(?:www\.)?[^/]+/(?:@)?([A-Za-z0-9._\-]+)~', $s, $m)) {
            $s = $m[1];
        }
        $s = ltrim($s, '@');
        return preg_match('/^[A-Za-z0-9._\-]{1,60}$/', $s) ? $s : '';
    }

    public static function date($v): ?string
    {
        $s = self::str($v, 10);
        if (!preg_match('/^\d{4}-\d{2}-\d{2}$/', $s)) {
            return null;
        }
        [$y, $m, $d] = array_map('intval', explode('-', $s));
        return checkdate($m, $d, $y) ? $s : null;
    }

    public static function time($v, string $default): string
    {
        $s = self::str($v, 5);
        return preg_match('/^([01]\d|2[0-3]):[0-5]\d$/', $s) ? $s : $default;
    }

    public static function domain($v): string
    {
        $s = strtolower(self::str($v, 190));
        $s = preg_replace('~^https?://~', '', $s) ?? '';
        $s = trim(explode('/', $s)[0]);
        return preg_match('/^(?=.{4,190}$)([a-z0-9](?:[a-z0-9\-]{0,61}[a-z0-9])?\.)+[a-z]{2,}$/', $s) ? $s : '';
    }

    /** List of short strings (chips such as ingredients). */
    public static function strList($v, int $maxItems = 20, int $maxLen = 40): array
    {
        if (!is_array($v)) {
            return [];
        }
        $out = [];
        foreach ($v as $x) {
            $s = self::str($x, $maxLen);
            if ($s !== '' && !in_array($s, $out, true)) {
                $out[] = $s;
            }
            if (count($out) >= $maxItems) {
                break;
            }
        }
        return $out;
    }

    public static function id($v): string
    {
        $s = is_string($v) ? $v : '';
        return preg_match('/^[A-Za-z0-9_\-]{1,24}$/', $s) ? $s : substr(App::randomHex(5), 0, 8);
    }
}
