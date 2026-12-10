<?php
declare(strict_types=1);

/** Configuration, paths, error handling and small shared helpers. */
final class App
{
    private static array $cfg = [];

    public static function init(array $config): void
    {
        $defaults = [
            'storage'       => APP_ROOT . '/storage',
            'uploads'       => APP_ROOT . '/public/uploads',
            'uploads_url'   => '/uploads',
            'base_url'      => '',
            'timezone'      => 'Asia/Gaza',
            'debug'         => false,
            'session_name'  => 'cmsid',
            'max_upload_mb' => 20,
            'trusted_proxies' => [],
            'bgremove'      => [
                'url'        => 'http://127.0.0.1:8765',
                'token'      => '',
                'python'     => '',
                'script'     => APP_ROOT . '/tools/bgremove/worker.py',
                'models_dir' => APP_ROOT . '/tools/bgremove/models',
                'model'      => 'silueta',
            ],
        ];
        foreach ($defaults as $k => $v) {
            if (!array_key_exists($k, $config)) {
                $config[$k] = $v;
            } elseif (is_array($v) && is_array($config[$k])) {
                $config[$k] += $v;
            }
        }
        self::$cfg = $config;
        date_default_timezone_set((string) $config['timezone']);
        mb_internal_encoding('UTF-8');
        ini_set('display_errors', $config['debug'] ? '1' : '0');
        error_reporting(E_ALL);
        set_error_handler(static function (int $no, string $msg, string $file, int $line): bool {
            if (!(error_reporting() & $no)) {
                return false;
            }
            throw new ErrorException($msg, 0, $no, $file, $line);
        });
        set_exception_handler([self::class, 'onException']);
        foreach (['db', 'sessions', 'logs', 'backups', 'tmp'] as $d) {
            $p = self::storage($d);
            if (!is_dir($p)) {
                @mkdir($p, 0775, true);
            }
        }
    }

    public static function cfg(string $key, $default = null)
    {
        return self::$cfg[$key] ?? $default;
    }

    public static function storage(string $sub = ''): string
    {
        return rtrim((string) self::$cfg['storage'], '/') . ($sub !== '' ? '/' . $sub : '');
    }

    public static function uploads(string $sub = ''): string
    {
        return rtrim((string) self::$cfg['uploads'], '/') . ($sub !== '' ? '/' . ltrim($sub, '/') : '');
    }

    public static function uploadsUrl(string $sub = ''): string
    {
        return rtrim((string) self::$cfg['uploads_url'], '/') . '/' . ltrim($sub, '/');
    }

    /** Absolute base URL (scheme + host), from config or the current request. */
    public static function baseUrl(): string
    {
        $b = (string) self::$cfg['base_url'];
        if ($b !== '') {
            return rtrim($b, '/');
        }
        $host = $_SERVER['HTTP_HOST'] ?? 'localhost';
        if (!preg_match('/^[A-Za-z0-9.\-:\[\]]+$/', $host)) {
            $host = 'localhost';
        }
        return (Http::isHttps() ? 'https' : 'http') . '://' . $host;
    }

    public static function log(string $msg): void
    {
        $line = '[' . date('Y-m-d H:i:s') . '] ' . $msg . "\n";
        @file_put_contents(self::storage('logs/app.log'), $line, FILE_APPEND | LOCK_EX);
    }

    public static function onException(Throwable $e): void
    {
        if ($e instanceof HttpError) {
            if (Http::isApi()) {
                Http::json(['ok' => false, 'error' => $e->getMessage(), 'fields' => $e->fields], $e->status);
            } else {
                View::page('error', ['code' => $e->status, 'message' => $e->getMessage()], $e->status);
            }
            return;
        }
        self::log(get_class($e) . ': ' . $e->getMessage() . ' @ ' . $e->getFile() . ':' . $e->getLine());
        if (!headers_sent()) {
            http_response_code(500);
        }
        $msg = self::$cfg['debug'] ? $e->getMessage() : 'حدث خطأ غير متوقع';
        if (Http::isApi()) {
            Http::json(['ok' => false, 'error' => $msg], 500);
            return;
        }
        View::page('error', ['code' => 500, 'message' => $msg]);
    }

    public static function now(): string
    {
        return date('Y-m-d H:i:s');
    }

    public static function today(): string
    {
        return date('Y-m-d');
    }

    public static function randomHex(int $bytes = 16): string
    {
        return bin2hex(random_bytes($bytes));
    }

    public static function json($value): string
    {
        return json_encode($value, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES | JSON_INVALID_UTF8_SUBSTITUTE);
    }

    public static function decode(?string $json, array $default = []): array
    {
        if ($json === null || $json === '') {
            return $default;
        }
        $v = json_decode($json, true);
        return is_array($v) ? $v : $default;
    }

    public static function e($v): string
    {
        return htmlspecialchars((string) $v, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
    }

    /** Asset URL with a cache-busting version from the file's modification time. */
    public static function asset(string $path): string
    {
        $file = APP_ROOT . '/public/assets/' . ltrim($path, '/');
        $v = is_file($file) ? (string) filemtime($file) : APP_VERSION;
        return '/assets/' . ltrim($path, '/') . '?v=' . $v;
    }
}

/** An error with an HTTP status that is safe to show to the client. */
final class HttpError extends RuntimeException
{
    public int $status;
    public array $fields;

    public function __construct(string $message, int $status = 400, array $fields = [])
    {
        parent::__construct($message);
        $this->status = $status;
        $this->fields = $fields;
    }
}
