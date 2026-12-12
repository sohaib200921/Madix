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
        // a café's own address (subdomain or domain) shows only that café's menu
        $host = Http::host();
        $site = Domains::site($host);
        if ($site !== null) {
            self::cafeSite($site, $path);
            return;
        }
        if (Domains::foreignHost($host)) {
            header('Cache-Control: no-store');
            throw new HttpError('هذا العنوان غير مربوط بأي منيو', 404);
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
        if ($path === '/') {
            if (Settings::get('landing')) {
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
                // the platform link leads to the café's own address once it works (QR codes made before keep working);
                // not for the dashboard's preview, which stays on the platform
                $own = Domains::activeHost((int) $cafe['id']);
                if ($own !== null && !isset($_GET['preview'])) {
                    $qs = (string) ($_SERVER['QUERY_STRING'] ?? '');
                    header('Cache-Control: no-store');
                    Http::redirect('https://' . $own . '/' . ($qs !== '' ? '?' . $qs : ''), 302);
                    return;
                }
                self::menu($cafe);
                return;
            }
        }
        throw new HttpError('الصفحة غير موجودة', 404);
    }

    /** Requests on a café's own address. */
    private static function cafeSite(array $site, string $path): void
    {
        $cafe = $site['cafe'];
        $own = (string) $site['domain']['host'];
        if (Http::host() !== $own) {
            // www.cafe.com → cafe.com
            $qs = (string) ($_SERVER['QUERY_STRING'] ?? '');
            Http::redirect((Http::isHttps() ? 'https' : 'http') . '://' . $own . $path . ($qs !== '' ? '?' . $qs : ''), 301);
            return;
        }
        if ($path === '/') {
            self::menu($cafe);
            return;
        }
        if ($path === '/robots.txt') {
            header('Content-Type: text/plain; charset=utf-8');
            echo "User-agent: *\nDisallow: /api/\nSitemap: " . (Http::isHttps() ? 'https' : 'http') . '://' . $own . "/sitemap.xml\n";
            return;
        }
        if ($path === '/sitemap.xml') {
            header('Content-Type: application/xml; charset=utf-8');
            $url = (Http::isHttps() ? 'https' : 'http') . '://' . $own . '/';
            $live = $cafe['status'] === 'active' && (int) $cafe['published'] === 1 && !Cafe::isExpired($cafe);
            echo '<?xml version="1.0" encoding="UTF-8"?>' . "\n" . '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">' . "\n"
                . ($live ? '<url><loc>' . App::e($url) . '</loc><lastmod>' . substr((string) $cafe['updated_at'], 0, 10) . '</lastmod></url>' . "\n" : '')
                . '</urlset>';
            return;
        }
        if ($path === '/favicon.ico') {
            $logo = $cafe['logo_media_id'] ? Db::one('SELECT * FROM media WHERE id = ?', [$cafe['logo_media_id']]) : null;
            Http::redirect($logo ? (string) Images::url($logo, 320) : App::asset('img/favicon.svg'), 302);
            return;
        }
        $platform = Domains::platformHost();
        if ($platform !== '' && preg_match('~^/(panel|login|admin|dashboard|setup)(/|$)~', $path)) {
            Http::redirect(App::baseUrl() . '/panel', 302);
            return;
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
        foreach (Db::all("SELECT id, slug, updated_at, expires_at FROM cafes WHERE status = 'active' AND published = 1") as $c) {
            // a café with its own address lists itself in that address's sitemap
            if (Cafe::isExpired($c) || Domains::activeHost((int) $c['id']) !== null) {
                continue;
            }
            $out .= '<url><loc>' . App::e(App::baseUrl() . '/' . $c['slug']) . '</loc><lastmod>'
                . substr((string) $c['updated_at'], 0, 10) . '</lastmod></url>' . "\n";
        }
        echo $out . '</urlset>';
    }
}
