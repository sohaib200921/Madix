<?php
declare(strict_types=1);

/** HTML pages: public menu, dashboard shell, landing, first-run setup. */
final class Pages
{
    public static function handle(string $path, string $method): void
    {
        if ($method !== 'GET' && $method !== 'HEAD') {
            throw new HttpError('Method not allowed', 405);
        }
        if ($path === '/robots.txt') {
            self::robots();
            return;
        }
        if ($path === '/favicon.ico') {
            Http::redirect(App::asset('img/favicon.svg'), 301);
            return;
        }
        $setup = Setup::needed();
        if ($path === '/setup') {
            if (!$setup) {
                Http::redirect('/panel');
                return;
            }
            Setup::key();
            Http::securityHeaders('panel');
            header('Cache-Control: no-store');
            View::page('setup', ['csrf' => Auth::csrf()]);
            return;
        }
        if ($setup) {
            Http::redirect('/setup');
            return;
        }
        if ($path === '/sitemap.xml') {
            self::sitemap();
            return;
        }
        $host = Http::host();
        $byDomain = $host !== '' ? Db::one('SELECT * FROM cafes WHERE custom_domain = ?', [$host]) : null;
        if ($path === '/') {
            if ($byDomain) {
                self::menu($byDomain);
            } elseif (Settings::get('landing')) {
                self::landing();
            } else {
                Http::redirect('/panel');
            }
            return;
        }
        if ($path === '/panel' || strncmp($path, '/panel/', 7) === 0) {
            Http::securityHeaders('panel');
            header('Cache-Control: no-store');
            View::page('app', []);
            return;
        }
        if (in_array($path, ['/login', '/admin', '/dashboard'], true)) {
            Http::redirect('/panel');
            return;
        }
        if (preg_match('~^/([A-Za-z0-9\-]{1,40})$~', $path, $m)) {
            $cafe = Db::one('SELECT * FROM cafes WHERE slug = ?', [strtolower($m[1])]);
            if ($cafe) {
                self::menu($cafe);
                return;
            }
        }
        throw new HttpError('الصفحة غير موجودة', 404);
    }

    public static function menu(array $cafe): void
    {
        $u = Auth::hasSessionCookie() ? Auth::user() : null;
        $canEdit = $u !== null && ($u['role'] === 'super' || (int) $u['cafe_id'] === (int) $cafe['id']);
        $blocked = Cafe::blockedReason($cafe);
        Http::securityHeaders('menu');
        if ($blocked !== null && !$canEdit) {
            header('X-Robots-Tag: noindex');
            header('Cache-Control: no-store');
            View::page('unavailable', ['cafe' => $cafe], $blocked === 'unpublished' ? 404 : 503);
            return;
        }
        $data = Menu::data($cafe);
        $preview = $canEdit && isset($_GET['preview']);
        if (!$preview && $blocked === null) {
            Stats::hit((int) $cafe['id'], isset($_GET['qr']) || isset($_GET['t']));
        }
        if ($blocked !== null || $preview) {
            header('X-Robots-Tag: noindex');
        }
        header('Cache-Control: no-cache, private');
        $q = (string) ($_GET['lang'] ?? '');
        $lang = in_array($q, $data['languages'], true) ? $q : $data['default_lang'];
        View::page('menu', [
            'cafe' => $cafe, 'data' => $data, 'lang' => $lang, 'preview' => $preview, 'blocked' => $blocked,
            'canEdit' => $canEdit && !$preview, 'table' => V::int($_GET['t'] ?? null, 1, 999),
        ]);
    }

    private static function landing(): void
    {
        Http::securityHeaders('menu');
        header('Cache-Control: no-cache');
        $demo = Db::one("SELECT * FROM cafes WHERE slug = 'demo' AND status = 'active' AND published = 1");
        View::page('landing', ['settings' => Settings::all(), 'demo' => $demo]);
    }

    private static function robots(): void
    {
        header('Content-Type: text/plain; charset=utf-8');
        echo "User-agent: *\nDisallow: /panel\nDisallow: /api/\nDisallow: /setup\nSitemap: " . App::baseUrl() . "/sitemap.xml\n";
    }

    private static function sitemap(): void
    {
        header('Content-Type: application/xml; charset=utf-8');
        $out = '<?xml version="1.0" encoding="UTF-8"?>' . "\n" . '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">' . "\n";
        foreach (Db::all("SELECT slug, updated_at, expires_at, custom_domain FROM cafes WHERE status = 'active' AND published = 1") as $c) {
            if (Cafe::isExpired($c) || !empty($c['custom_domain'])) {
                continue;
            }
            $out .= '<url><loc>' . App::e(App::baseUrl() . '/' . $c['slug']) . '</loc><lastmod>'
                . substr((string) $c['updated_at'], 0, 10) . '</lastmod></url>' . "\n";
        }
        echo $out . '</urlset>';
    }
}
