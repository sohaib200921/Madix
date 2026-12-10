<?php
declare(strict_types=1);

/** Request and response helpers. */
final class Http
{
    private static ?array $body = null;

    public static function method(): string
    {
        return strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET');
    }

    public static function path(): string
    {
        $p = parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH);
        $p = is_string($p) ? rawurldecode($p) : '/';
        $p = '/' . trim($p, '/');
        return $p;
    }

    public static function isApi(): bool
    {
        return strncmp(self::path(), '/api/', 5) === 0;
    }

    public static function isHttps(): bool
    {
        if (!empty($_SERVER['HTTPS']) && strtolower((string) $_SERVER['HTTPS']) !== 'off') {
            return true;
        }
        if ((int) ($_SERVER['SERVER_PORT'] ?? 0) === 443) {
            return true;
        }
        if (self::fromTrustedProxy()) {
            return strtolower((string) ($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '')) === 'https';
        }
        return false;
    }

    private static function fromTrustedProxy(): bool
    {
        $remote = (string) ($_SERVER['REMOTE_ADDR'] ?? '');
        return $remote !== '' && in_array($remote, (array) App::cfg('trusted_proxies', []), true);
    }

    public static function ip(): string
    {
        $ip = (string) ($_SERVER['REMOTE_ADDR'] ?? '0.0.0.0');
        if (self::fromTrustedProxy() && !empty($_SERVER['HTTP_X_FORWARDED_FOR'])) {
            $parts = array_map('trim', explode(',', (string) $_SERVER['HTTP_X_FORWARDED_FOR']));
            $cand = end($parts);
            if (filter_var($cand, FILTER_VALIDATE_IP)) {
                $ip = $cand;
            }
        }
        return $ip;
    }

    public static function host(): string
    {
        $h = strtolower((string) ($_SERVER['HTTP_HOST'] ?? ''));
        $h = preg_replace('/:\d+$/', '', $h);
        return preg_match('/^[a-z0-9.\-]+$/', (string) $h) ? (string) $h : '';
    }

    public static function userAgent(): string
    {
        return substr((string) ($_SERVER['HTTP_USER_AGENT'] ?? ''), 0, 400);
    }

    /** JSON request body as an array (max 2 MB). */
    public static function body(): array
    {
        if (self::$body === null) {
            $raw = file_get_contents('php://input', false, null, 0, 2 * 1024 * 1024 + 1);
            if ($raw !== false && strlen($raw) > 2 * 1024 * 1024) {
                throw new HttpError('الطلب كبير جداً', 413);
            }
            $data = $raw ? json_decode($raw, true) : [];
            if ($raw && !is_array($data)) {
                $data = $_POST;
            }
            self::$body = is_array($data) ? $data : [];
        }
        return self::$body;
    }

    public static function input(string $key, $default = null)
    {
        $b = self::body();
        return array_key_exists($key, $b) ? $b[$key] : ($_POST[$key] ?? $default);
    }

    public static function query(string $key, $default = null)
    {
        return isset($_GET[$key]) && !is_array($_GET[$key]) ? (string) $_GET[$key] : $default;
    }

    public static function json($data, int $status = 200): void
    {
        if (!headers_sent()) {
            http_response_code($status);
            header('Content-Type: application/json; charset=utf-8');
            header('Cache-Control: no-store');
            header('X-Content-Type-Options: nosniff');
        }
        echo App::json($data);
    }

    public static function ok(array $data = []): void
    {
        self::json(['ok' => true] + $data);
    }

    public static function fail(string $message, int $status = 400, array $fields = []): void
    {
        throw new HttpError($message, $status, $fields);
    }

    public static function securityHeaders(string $kind): void
    {
        header('X-Content-Type-Options: nosniff');
        header('Referrer-Policy: strict-origin-when-cross-origin');
        header('Permissions-Policy: camera=(), microphone=(), geolocation=()');
        if ($kind === 'panel') {
            header('X-Frame-Options: SAMEORIGIN');
            header("Content-Security-Policy: default-src 'self'; img-src 'self' data: blob:; "
                . "style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-eval'; connect-src 'self'; "
                . "font-src 'self'; frame-src 'self'; frame-ancestors 'self'; base-uri 'self'; form-action 'self'");
        } elseif ($kind === 'menu') {
            header("Content-Security-Policy: default-src 'self'; img-src 'self' data: blob:; "
                . "style-src 'self' 'unsafe-inline'; script-src 'self'; connect-src 'self'; font-src 'self'; "
                . "base-uri 'self'; form-action 'self'");
        } else {
            header('X-Frame-Options: SAMEORIGIN');
        }
    }

    public static function redirect(string $to, int $code = 302): void
    {
        header('Location: ' . $to, true, $code);
    }

    public static function isMobileUa(): bool
    {
        return (bool) preg_match('/Mobile|Android|iPhone|iPod|IEMobile|Opera Mini/i', self::userAgent());
    }

    public static function isBot(): bool
    {
        $ua = self::userAgent();
        return $ua === '' || (bool) preg_match(
            '/bot|crawl|spider|slurp|preview|facebookexternalhit|whatsapp|telegram|discord|curl|wget|python|headless|lighthouse/i', $ua);
    }
}
