<?php
declare(strict_types=1);

/** Endpoints used by the public menu and by the first-run setup page. */
return static function (Router $r): void {
    $r->post('/api/track', static function () {
        $site = (string) ($_SERVER['HTTP_SEC_FETCH_SITE'] ?? '');
        if ($site !== '' && $site !== 'same-origin') {
            throw new HttpError('غير مسموح', 403);
        }
        $item = V::int(Http::input('item'), 1);
        if ($item && !Auth::hasSessionCookie()) {
            $ok = Db::val('SELECT 1 FROM items i JOIN cafes c ON c.id = i.cafe_id
                           WHERE i.id = ? AND i.visible = 1 AND c.published = 1 AND c.status = ?', [$item, 'active']);
            if ($ok) {
                Stats::itemView($item);
            }
        }
        http_response_code(204);
    });

    $r->post('/api/setup', static function () {
        Auth::checkCsrf();
        if (!Setup::needed()) {
            throw new HttpError('تم الإعداد مسبقاً', 409);
        }
        $ip = Http::ip();
        $since = date('Y-m-d H:i:s', time() - 15 * 60);
        if ((int) Db::val("SELECT COUNT(*) FROM login_attempts WHERE ip = ? AND username = '#setup' AND ok = 0 AND created_at > ?", [$ip, $since]) >= 8) {
            throw new HttpError('محاولات كثيرة، حاول بعد 15 دقيقة', 429);
        }
        if (!hash_equals(strtoupper(Setup::key()), strtoupper(trim((string) Http::input('key', ''))))) {
            Db::insert('login_attempts', ['ip' => $ip, 'username' => '#setup', 'ok' => 0, 'created_at' => App::now()]);
            throw new HttpError('مفتاح الإعداد غير صحيح', 422, ['key' => 'wrong']);
        }
        $id = Setup::createAdmin((string) Http::input('name', ''), (string) Http::input('username', ''), (string) Http::input('password', ''));
        @unlink(Setup::keyFile());
        Auth::login(V::str(Http::input('username'), 60), (string) Http::input('password', ''));
        Audit::log('setup_completed', '');
        Http::ok(['id' => $id]);
    });
};
