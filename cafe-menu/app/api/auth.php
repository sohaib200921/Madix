<?php
declare(strict_types=1);

/** Login, session info and the signed-in user's own account. */
return static function (Router $r): void {
    $me = static function (): array {
        $u = Auth::user();
        $s = Settings::all();
        $out = [
            'csrf' => Auth::csrf(),
            'user' => $u ? Auth::publicUser($u) : null,
            'impersonating' => Auth::impersonator() !== null,
            'platform' => [
                'name_ar' => $s['name_ar'], 'name_en' => $s['name_en'], 'logo_url' => $s['logo_url'],
                'support_phone' => $s['support_phone'], 'support_whatsapp' => $s['support_whatsapp'],
            ],
            'version' => APP_VERSION,
            // the API's times are this clock's ("Y-m-d H:i:s"): the panel reads them in this zone
            'clock' => ['tz' => date_default_timezone_get(), 'offset' => (int) date('Z')],
            'base_url' => App::baseUrl(),
            'max_upload_mb' => (int) App::cfg('max_upload_mb', 20),
        ];
        if ($u) {
            $out['bg_available'] = BgRemove::status()['available'];
            $out['presets'] = Themes::presets();
            $out['currencies'] = Money::currencies();
            if ($u['cafe_id']) {
                $cafe = Db::one('SELECT * FROM cafes WHERE id = ?', [$u['cafe_id']]);
                $out['cafe'] = $cafe ? Cafe::cafeOut($cafe) : null;
            }
        }
        return $out;
    };

    $r->get('/api/auth/me', static function () use ($me) {
        Http::ok($me());
    });

    $r->post('/api/auth/login', static function () use ($me) {
        Auth::checkCsrf();
        $u = Auth::login(V::str(Http::input('username'), 60), (string) Http::input('password', ''));
        Http::ok($me());
    });

    $r->post('/api/auth/logout', static function () {
        Auth::checkCsrf();
        Auth::logout();
        Http::ok();
    });

    $r->post('/api/auth/stop-impersonating', static function () use ($me) {
        Auth::checkCsrf();
        if (!Auth::stopImpersonating()) {
            throw new HttpError('لا توجد جلسة دخول بالنيابة', 400);
        }
        Http::ok($me());
    });

    $r->post('/api/auth/password', static function () {
        Auth::checkCsrf();
        $u = Auth::require();
        if (Auth::impersonator() === null && !password_verify((string) Http::input('current', ''), (string) $u['password_hash'])) {
            throw new HttpError('كلمة المرور الحالية غير صحيحة', 422, ['current' => 'wrong']);
        }
        $p = (string) Http::input('password', '');
        Auth::checkPasswordStrength($p);
        $hash = Auth::hash($p);
        Db::update('users', ['password_hash' => $hash, 'updated_at' => App::now()], 'id = ?', [$u['id']]);
        $u['password_hash'] = $hash;
        if (Auth::impersonator() === null) {
            Auth::refreshPasswordVersion($u);
        }
        Audit::log('password_changed', $u['username'], $u['cafe_id'] ? (int) $u['cafe_id'] : null);
        Http::ok();
    });

    $r->post('/api/auth/profile', static function () {
        Auth::checkCsrf();
        $u = Auth::require();
        $name = V::str(Http::input('name'), 80);
        if ($name === '') {
            throw new HttpError('الاسم مطلوب', 422, ['name' => 'required']);
        }
        Db::update('users', ['name' => $name, 'phone' => V::phone(Http::input('phone')), 'updated_at' => App::now()], 'id = ?', [$u['id']]);
        Http::ok();
    });
};
