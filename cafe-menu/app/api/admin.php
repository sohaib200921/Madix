<?php
declare(strict_types=1);

/** Super admin API: cafes, users, platform settings, system, logs and backups. */
return static function (Router $r): void {
    $cafeRow = static function (int $id): array {
        $c = Db::one('SELECT * FROM cafes WHERE id = ?', [$id]);
        if (!$c) {
            throw new HttpError('الكافيه غير موجود', 404);
        }
        return $c;
    };
    $sendFile = static function (string $path, string $name, string $type, bool $delete = false): void {
        if (!headers_sent()) {
            header('Content-Type: ' . $type);
            header('Content-Length: ' . filesize($path));
            header('Content-Disposition: attachment; filename="' . preg_replace('/[^A-Za-z0-9._\-]/', '_', $name) . '"');
            header('Cache-Control: no-store');
            header('X-Content-Type-Options: nosniff');
        }
        readfile($path);
        if ($delete) {
            @unlink($path);
        }
    };
    $dirSize = static function (string $dir): int {
        if (!is_dir($dir)) {
            return 0;
        }
        $n = 0;
        $it = new RecursiveIteratorIterator(new RecursiveDirectoryIterator($dir, FilesystemIterator::SKIP_DOTS));
        foreach ($it as $f) {
            if ($f->isFile()) {
                $n += $f->getSize();
            }
        }
        return $n;
    };
    $usernameFor = static function (string $base): string {
        $base = preg_replace('/[^a-z0-9]/', '', strtolower($base)) ?: 'owner';
        $base = substr($base, 0, 30);
        if (strlen($base) < 3) {
            $base .= 'owner';
        }
        $u = $base;
        $n = 2;
        while (Db::val('SELECT 1 FROM users WHERE username = ?', [$u])) {
            $u = $base . $n++;
        }
        return $u;
    };
    $cafeSummary = static function (array $c, array $owners, array $views, array $counts, array $domains): array {
        $o = $owners[(int) $c['id']] ?? null;
        $daysLeft = $c['expires_at'] ? (int) floor((strtotime($c['expires_at']) - strtotime(App::today())) / 86400) : null;
        return [
            'id' => (int) $c['id'], 'slug' => $c['slug'], 'name_ar' => $c['name_ar'], 'name_en' => $c['name_en'],
            'status' => $c['status'], 'published' => (bool) $c['published'], 'domain' => $domains[(int) $c['id']] ?? null,
            'expires_at' => $c['expires_at'], 'days_left' => $daysLeft, 'expired' => Cafe::isExpired($c),
            'url' => Cafe::publicUrl($c), 'notes' => $c['notes'],
            'owner' => $o ? ['id' => (int) $o['id'], 'name' => $o['name'], 'username' => $o['username'], 'phone' => $o['phone'],
                'last_login_at' => $o['last_login_at']] : null,
            'views_30' => $views[(int) $c['id']] ?? 0, 'items' => $counts[(int) $c['id']] ?? 0,
            'preset' => App::decode($c['theme'])['preset'] ?? null,
            'created_at' => $c['created_at'], 'updated_at' => $c['updated_at'],
        ];
    };
    $loadSummaries = static function (?int $onlyId = null) use ($cafeSummary): array {
        $owners = [];
        foreach (Db::all("SELECT * FROM users WHERE role = 'owner' ORDER BY id") as $u) {
            $owners[(int) $u['cafe_id']] ??= $u;
        }
        $views = [];
        $since = date('Y-m-d', strtotime('-29 days'));
        foreach (Db::all('SELECT cafe_id, SUM(views) v FROM stats_daily WHERE day >= ? GROUP BY cafe_id', [$since]) as $v) {
            $views[(int) $v['cafe_id']] = (int) $v['v'];
        }
        $counts = [];
        foreach (Db::all('SELECT cafe_id, COUNT(*) n FROM items GROUP BY cafe_id') as $v) {
            $counts[(int) $v['cafe_id']] = (int) $v['n'];
        }
        $domains = [];
        foreach (Db::all('SELECT * FROM domains') as $d) {
            $domains[(int) $d['cafe_id']] = Domains::out($d);
        }
        $rows = $onlyId ? Db::all('SELECT * FROM cafes WHERE id = ?', [$onlyId]) : Db::all('SELECT * FROM cafes ORDER BY id DESC');
        return array_map(static fn ($c) => $cafeSummary($c, $owners, $views, $counts, $domains), $rows);
    };

    // ---- overview ------------------------------------------------------------
    $r->get('/api/admin/overview', static function () use ($loadSummaries) {
        Auth::requireSuper();
        $cafes = $loadSummaries();
        $warn = (int) Settings::get('expiry_warn_days');
        $today = App::today();
        $series = [];
        $rows = [];
        foreach (Db::all('SELECT day, SUM(views) v, SUM(visitors) u FROM stats_daily WHERE day >= ? GROUP BY day',
            [date('Y-m-d', strtotime('-29 days'))]) as $x) {
            $rows[$x['day']] = $x;
        }
        for ($i = 29; $i >= 0; $i--) {
            $d = date('Y-m-d', strtotime('-' . $i . ' days'));
            $series[] = ['day' => $d, 'views' => (int) ($rows[$d]['v'] ?? 0), 'visitors' => (int) ($rows[$d]['u'] ?? 0)];
        }
        $active = array_filter($cafes, static fn ($c) => $c['status'] === 'active' && !$c['expired']);
        $expiring = array_values(array_filter($cafes, static fn ($c) => $c['status'] === 'active' && $c['days_left'] !== null
            && $c['days_left'] >= 0 && $c['days_left'] <= $warn));
        usort($expiring, static fn ($a, $b) => $a['days_left'] <=> $b['days_left']);
        $top = $cafes;
        usort($top, static fn ($a, $b) => $b['views_30'] <=> $a['views_30']);
        Http::ok([
            'counts' => [
                'cafes' => count($cafes), 'active' => count($active),
                'suspended' => count(array_filter($cafes, static fn ($c) => $c['status'] === 'suspended')),
                'expired' => count(array_filter($cafes, static fn ($c) => $c['expired'])),
                'items' => (int) Db::val('SELECT COUNT(*) FROM items'),
                'views_today' => (int) Db::val('SELECT COALESCE(SUM(views), 0) FROM stats_daily WHERE day = ?', [$today]),
                'views_30' => array_sum(array_column($series, 'views')),
                'visitors_30' => array_sum(array_column($series, 'visitors')),
            ],
            'series' => $series,
            'expiring' => array_slice($expiring, 0, 8),
            'expired' => array_values(array_slice(array_filter($cafes, static fn ($c) => $c['expired'] && $c['status'] === 'active'), 0, 8)),
            'top' => array_slice(array_values(array_filter($top, static fn ($c) => $c['views_30'] > 0)), 0, 6),
            'recent' => array_slice($cafes, 0, 5),
            'bg' => BgRemove::status(),
        ]);
    });

    // ---- cafes ---------------------------------------------------------------
    $r->get('/api/admin/cafes', static function () use ($loadSummaries) {
        Auth::requireSuper();
        Http::ok(['cafes' => $loadSummaries(), 'templates' => Backup::templates()]);
    });

    $r->post('/api/admin/cafes', static function () use ($usernameFor) {
        Auth::checkCsrf();
        Auth::requireSuper();
        $in = Http::body();
        $nameAr = V::str($in['name_ar'] ?? '', 80);
        $nameEn = V::str($in['name_en'] ?? '', 80);
        if ($nameAr === '' && $nameEn === '') {
            throw new HttpError('اسم الكافيه مطلوب', 422, ['name_ar' => 'required']);
        }
        $slugIn = V::slug($in['slug'] ?? '');
        if ($slugIn !== '') {
            if (!V::validSlug($slugIn)) {
                throw new HttpError('الرابط غير صالح', 422, ['slug' => 'invalid']);
            }
            if (Db::val('SELECT 1 FROM cafes WHERE slug = ?', [$slugIn])) {
                throw new HttpError('الرابط مستعمل لكافيه آخر', 422, ['slug' => 'taken']);
            }
            $slug = $slugIn;
        } else {
            $slug = Cafe::uniqueSlug($nameEn !== '' ? $nameEn : 'cafe');
        }
        // the café's own address, checked before anything is created
        $domainPlan = Domains::plan(null, is_array($in['domain'] ?? null) ? $in['domain'] : []);
        $owner = is_array($in['owner'] ?? null) ? $in['owner'] : [];
        $ownerName = V::str($owner['name'] ?? '', 80) ?: ($nameAr ?: $nameEn);
        $rawUser = trim((string) ($owner['username'] ?? ''));
        $username = $rawUser !== '' ? V::username($rawUser) : $usernameFor($slug);
        if ($username === '') {
            throw new HttpError('اسم المستخدم: أحرف إنجليزية وأرقام فقط (3 أحرف على الأقل)', 422, ['username' => 'invalid']);
        }
        if (Db::val('SELECT 1 FROM users WHERE username = ?', [$username])) {
            throw new HttpError('اسم المستخدم مستعمل', 422, ['username' => 'taken']);
        }
        $password = (string) ($owner['password'] ?? '');
        if ($password === '') {
            $password = Auth::generatePassword(10);
        }
        Auth::checkPasswordStrength($password);
        $phone = V::phone($owner['phone'] ?? '');
        $template = (string) ($in['template'] ?? 'empty');
        $cloneId = V::int($in['clone_id'] ?? null, 1);
        if ($template === 'clone' && (!$cloneId || !Db::val('SELECT 1 FROM cafes WHERE id = ?', [$cloneId]))) {
            throw new HttpError('اختر الكافيه المراد نسخه', 422, ['clone_id' => 'required']);
        }
        if (!in_array($template, ['empty', 'clone'], true) && !array_key_exists($template, Backup::templates())) {
            $template = 'empty';
        }
        $settings = Cafe::defaultSettings();
        $settings['currency'] = Money::settings(['code' => (string) ($in['currency'] ?? Settings::get('default_currency'))]);
        if ($phone !== '') {
            $settings['contact']['phone'] = $phone;
            $settings['contact']['whatsapp'] = $phone;
        }
        $preset = (string) ($in['preset'] ?? '');
        $theme = Themes::sanitizeForSave(['preset' => array_key_exists($preset, Themes::presets()) ? $preset : Settings::get('default_theme')]);

        $cafeId = Db::tx(static function () use ($slug, $nameAr, $nameEn, $in, $settings, $theme, $ownerName, $username, $phone, $password) {
            $id = Cafe::create([
                'slug' => $slug, 'name_ar' => $nameAr, 'name_en' => $nameEn,
                'expires_at' => V::date($in['expires_at'] ?? null), 'settings' => $settings, 'theme' => $theme,
                'notes' => V::text($in['notes'] ?? '', 2000),
            ]);
            Db::insert('users', ['role' => 'owner', 'cafe_id' => $id, 'name' => $ownerName, 'username' => $username,
                'phone' => $phone, 'password_hash' => Auth::hash($password), 'status' => 'active',
                'created_at' => App::now(), 'updated_at' => App::now()]);
            return $id;
        });
        try {
            if ($template === 'clone') {
                Cafe::copyMenu((int) $cloneId, $cafeId);
            } elseif ($template !== 'empty') {
                $override = ['currency' => $settings['currency']];
                if ($phone !== '') {
                    $override['contact'] = $settings['contact'];
                }
                Backup::applyTemplate($cafeId, $template, $override);
                if ($preset !== '' && array_key_exists($preset, Themes::presets())) {
                    Db::update('cafes', ['theme' => App::json($theme)], 'id = ?', [$cafeId]);
                }
            }
        } catch (Throwable $e) {
            Cafe::delete($cafeId);
            throw $e;
        }
        if (array_key_exists('published', $in) && !V::bool($in['published'])) {
            Db::update('cafes', ['published' => 0], 'id = ?', [$cafeId]);
        }
        Audit::log('cafe_created', $slug, $cafeId);
        if ($domainPlan !== null) {
            Domains::apply($cafeId, $domainPlan);
        }
        $cafe = Db::one('SELECT * FROM cafes WHERE id = ?', [$cafeId]);
        Http::ok(['cafe' => Cafe::cafeOut($cafe, true), 'credentials' => ['username' => $username, 'password' => $password,
            'url' => App::baseUrl() . '/panel', 'menu' => Cafe::publicUrl($cafe)]]);
    });

    $r->get('/api/admin/cafes/{id}', static function ($a) use ($cafeRow, $loadSummaries) {
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        $users = Db::all('SELECT * FROM users WHERE cafe_id = ? ORDER BY role, id', [$c['id']]);
        Http::ok([
            'cafe' => Cafe::cafeOut($c, true), 'summary' => $loadSummaries((int) $c['id'])[0], 'domains' => Domains::context(),
            'users' => array_map([Auth::class, 'publicUser'], $users),
            'stats' => Stats::forCafe((int) $c['id'], 30),
            'counts' => [
                'categories' => (int) Db::val('SELECT COUNT(*) FROM categories WHERE cafe_id = ?', [$c['id']]),
                'items' => (int) Db::val('SELECT COUNT(*) FROM items WHERE cafe_id = ?', [$c['id']]),
                'media' => (int) Db::val('SELECT COUNT(*) FROM media WHERE cafe_id = ?', [$c['id']]),
                'bytes' => (int) Db::val('SELECT COALESCE(SUM(bytes), 0) FROM media WHERE cafe_id = ?', [$c['id']]),
            ],
            'log' => Db::all('SELECT a.action, a.detail, a.created_at, u.name user_name FROM audit_log a LEFT JOIN users u ON u.id = a.user_id
                              WHERE a.cafe_id = ? ORDER BY a.id DESC LIMIT 30', [$c['id']]),
        ]);
    });

    $r->put('/api/admin/cafes/{id}', static function ($a) use ($cafeRow) {
        Auth::checkCsrf();
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        $in = Http::body();
        $row = [];
        if (array_key_exists('name_ar', $in) || array_key_exists('name_en', $in)) {
            $row['name_ar'] = V::str($in['name_ar'] ?? $c['name_ar'], 80);
            $row['name_en'] = V::str($in['name_en'] ?? $c['name_en'], 80);
            if ($row['name_ar'] === '' && $row['name_en'] === '') {
                throw new HttpError('اسم الكافيه مطلوب', 422, ['name_ar' => 'required']);
            }
        }
        if (array_key_exists('slug', $in)) {
            $slug = V::slug($in['slug']);
            if (!V::validSlug($slug)) {
                throw new HttpError('الرابط غير صالح', 422, ['slug' => 'invalid']);
            }
            if (Db::val('SELECT 1 FROM cafes WHERE slug = ? AND id <> ?', [$slug, $c['id']])) {
                throw new HttpError('الرابط مستعمل لكافيه آخر', 422, ['slug' => 'taken']);
            }
            $row['slug'] = $slug;
        }
        if (array_key_exists('status', $in)) {
            $row['status'] = V::enum($in['status'], ['active', 'suspended'], $c['status']);
        }
        if (array_key_exists('expires_at', $in)) {
            $row['expires_at'] = V::date($in['expires_at']);
        }
        if (array_key_exists('notes', $in)) {
            $row['notes'] = V::text($in['notes'], 2000);
        }
        if (array_key_exists('published', $in)) {
            $row['published'] = V::bool($in['published']) ? 1 : 0;
        }
        if ($row) {
            $row['updated_at'] = App::now();
            Db::update('cafes', $row, 'id = ?', [$c['id']]);
            Audit::log('cafe_updated', implode(', ', array_diff(array_keys($row), ['updated_at'])), (int) $c['id']);
        }
        Http::ok(['cafe' => Cafe::cafeOut(Db::one('SELECT * FROM cafes WHERE id = ?', [$c['id']]), true)]);
    });

    $r->post('/api/admin/cafes/{id}/extend', static function ($a) use ($cafeRow) {
        Auth::checkCsrf();
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        $months = V::int(Http::input('months'), 0, 60, 0);
        $days = V::int(Http::input('days'), 0, 3650, 0);
        if (!$months && !$days) {
            throw new HttpError('حدد مدة التمديد', 422);
        }
        $from = ($c['expires_at'] && $c['expires_at'] > App::today()) ? $c['expires_at'] : App::today();
        $d = new DateTimeImmutable($from);
        if ($months) {
            $d = $d->modify('+' . $months . ' months');
        }
        if ($days) {
            $d = $d->modify('+' . $days . ' days');
        }
        Db::update('cafes', ['expires_at' => $d->format('Y-m-d'), 'updated_at' => App::now()], 'id = ?', [$c['id']]);
        Audit::log('cafe_extended', $d->format('Y-m-d'), (int) $c['id']);
        Http::ok(['expires_at' => $d->format('Y-m-d')]);
    });

    $r->delete('/api/admin/cafes/{id}', static function ($a) use ($cafeRow) {
        Auth::checkCsrf();
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        if (strtolower((string) Http::input('confirm', '')) !== strtolower((string) $c['slug'])) {
            throw new HttpError('اكتب رابط الكافيه للتأكيد', 422, ['confirm' => 'mismatch']);
        }
        $hadDomain = Domains::forCafe((int) $c['id']) !== null;
        Cafe::delete((int) $c['id']);
        if ($hadDomain) {
            Domains::changed();
        }
        Audit::log('cafe_deleted', $c['slug'] . ' — ' . ($c['name_ar'] ?: $c['name_en']));
        Http::ok();
    });

    // ---- café address (subdomain or own domain) -------------------------------
    $domainReply = static function (int $cafeId): void {
        $c = Db::one('SELECT * FROM cafes WHERE id = ?', [$cafeId]);
        Http::ok(['cafe' => Cafe::cafeOut($c, true), 'domains' => Domains::context()]);
    };

    $r->get('/api/admin/cafes/{id}/domain', static function ($a) use ($cafeRow) {
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        Http::ok(['domain' => Domains::out(Domains::forCafe((int) $c['id'])), 'url' => Cafe::publicUrl($c), 'domains' => Domains::context()]);
    });

    $r->put('/api/admin/cafes/{id}/domain', static function ($a) use ($cafeRow, $domainReply) {
        Auth::checkCsrf();
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        Domains::apply((int) $c['id'], Domains::plan((int) $c['id'], Http::body()));
        $domainReply((int) $c['id']);
    });

    $r->post('/api/admin/cafes/{id}/domain/check', static function ($a) use ($cafeRow, $domainReply) {
        Auth::checkCsrf();
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        Domains::recheck((int) $c['id']);
        $domainReply((int) $c['id']);
    });

    $r->post('/api/admin/cafes/{id}/domain/activate', static function ($a) use ($cafeRow, $domainReply) {
        Auth::checkCsrf();
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        Domains::activateByHand((int) $c['id']);
        $domainReply((int) $c['id']);
    });

    $r->get('/api/admin/domains', static function () {
        Auth::requireSuper();
        Http::ok(['domains' => Domains::context()]);
    });

    $r->post('/api/admin/cafes/{id}/impersonate', static function ($a) use ($cafeRow) {
        Auth::checkCsrf();
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        $owner = Db::one("SELECT * FROM users WHERE cafe_id = ? AND role = 'owner' AND status = 'active' ORDER BY id LIMIT 1", [$c['id']]);
        if (!$owner) {
            throw new HttpError('لا يوجد حساب صاحب كافيه فعّال', 422);
        }
        Audit::log('impersonate', $owner['username'], (int) $c['id']);
        Auth::impersonate($owner);
        Http::ok(['csrf' => Auth::csrf()]);
    });

    $r->post('/api/admin/cafes/{id}/owner-password', static function ($a) use ($cafeRow) {
        Auth::checkCsrf();
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        $owner = Db::one("SELECT * FROM users WHERE cafe_id = ? AND role = 'owner' ORDER BY id LIMIT 1", [$c['id']]);
        if (!$owner) {
            throw new HttpError('لا يوجد حساب صاحب كافيه', 422);
        }
        $p = (string) Http::input('password', '') ?: Auth::generatePassword(10);
        Auth::checkPasswordStrength($p);
        Db::update('users', ['password_hash' => Auth::hash($p), 'updated_at' => App::now()], 'id = ?', [$owner['id']]);
        Audit::log('owner_password_reset', $owner['username'], (int) $c['id']);
        Http::ok(['username' => $owner['username'], 'password' => $p]);
    });

    $r->get('/api/admin/cafes/{id}/export', static function ($a) use ($cafeRow, $sendFile) {
        Auth::requireSuper();
        $c = $cafeRow($a['id']);
        if (!class_exists('ZipArchive')) {
            throw new HttpError('امتداد ZIP غير مثبت على السيرفر', 500);
        }
        $path = Backup::exportCafe((int) $c['id']);
        Audit::log('cafe_exported', $c['slug'], (int) $c['id']);
        $sendFile($path, 'cafe-' . $c['slug'] . '-' . date('Ymd') . '.zip', 'application/zip', true);
    });

    $r->post('/api/admin/cafes/import', static function () {
        Auth::checkCsrf();
        Auth::requireSuper();
        if (!class_exists('ZipArchive')) {
            throw new HttpError('امتداد ZIP غير مثبت على السيرفر', 500);
        }
        $f = $_FILES['file'] ?? null;
        if (!$f || ($f['error'] ?? 1) !== UPLOAD_ERR_OK || !is_uploaded_file((string) $f['tmp_name'])) {
            throw new HttpError('لم يصل الملف', 422);
        }
        $nameAr = V::str($_POST['name_ar'] ?? '', 80);
        $nameEn = V::str($_POST['name_en'] ?? '', 80);
        $slugIn = V::slug($_POST['slug'] ?? '');
        if ($slugIn !== '' && (!V::validSlug($slugIn) || Db::val('SELECT 1 FROM cafes WHERE slug = ?', [$slugIn]))) {
            throw new HttpError('الرابط غير صالح أو مستعمل', 422, ['slug' => 'invalid']);
        }
        $slug = $slugIn ?: Cafe::uniqueSlug($nameEn ?: 'cafe');
        $id = Backup::importCafe((string) $f['tmp_name'], $slug, ['name_ar' => $nameAr, 'name_en' => $nameEn]);
        Audit::log('cafe_imported', $slug, $id);
        Http::ok(['id' => $id, 'slug' => $slug]);
    });

    // ---- users ---------------------------------------------------------------
    $r->get('/api/admin/users', static function () {
        Auth::requireSuper();
        $rows = Db::all('SELECT u.*, c.name_ar cafe_name_ar, c.name_en cafe_name_en, c.slug cafe_slug FROM users u
                         LEFT JOIN cafes c ON c.id = u.cafe_id ORDER BY (u.role = \'super\') DESC, u.id DESC');
        Http::ok(['users' => array_map(static fn ($u) => Auth::publicUser($u) + [
            'cafe_name' => $u['cafe_name_ar'] ?: $u['cafe_name_en'], 'cafe_slug' => $u['cafe_slug']], $rows)]);
    });

    $r->post('/api/admin/users', static function () {
        Auth::checkCsrf();
        Auth::requireSuper();
        $role = V::enum(Http::input('role'), ['super', 'owner', 'editor'], '');
        if ($role === '') {
            throw new HttpError('اختر نوع الحساب', 422, ['role' => 'required']);
        }
        $cafeId = null;
        if ($role !== 'super') {
            $cafeId = V::int(Http::input('cafe_id'), 1);
            if (!$cafeId || !Db::val('SELECT 1 FROM cafes WHERE id = ?', [$cafeId])) {
                throw new HttpError('اختر الكافيه', 422, ['cafe_id' => 'required']);
            }
        }
        $name = V::str(Http::input('name'), 80);
        $username = V::username(Http::input('username'));
        if ($name === '') {
            throw new HttpError('الاسم مطلوب', 422, ['name' => 'required']);
        }
        if ($username === '') {
            throw new HttpError('اسم المستخدم: أحرف إنجليزية وأرقام فقط (3 أحرف على الأقل)', 422, ['username' => 'invalid']);
        }
        if (Db::val('SELECT 1 FROM users WHERE username = ?', [$username])) {
            throw new HttpError('اسم المستخدم مستعمل', 422, ['username' => 'taken']);
        }
        $p = (string) Http::input('password', '') ?: Auth::generatePassword(10);
        Auth::checkPasswordStrength($p);
        $id = Db::insert('users', ['role' => $role, 'cafe_id' => $cafeId, 'name' => $name, 'username' => $username,
            'phone' => V::phone(Http::input('phone')), 'password_hash' => Auth::hash($p), 'status' => 'active',
            'created_at' => App::now(), 'updated_at' => App::now()]);
        Audit::log('user_created', $role . ': ' . $username, $cafeId);
        Http::ok(['id' => $id, 'username' => $username, 'password' => $p]);
    });

    $r->put('/api/admin/users/{id}', static function ($a) {
        Auth::checkCsrf();
        $me = Auth::requireSuper();
        $u = Db::one('SELECT * FROM users WHERE id = ?', [$a['id']]);
        if (!$u) {
            throw new HttpError('المستخدم غير موجود', 404);
        }
        $in = Http::body();
        $row = [];
        if (array_key_exists('name', $in)) {
            $row['name'] = V::str($in['name'], 80);
            if ($row['name'] === '') {
                throw new HttpError('الاسم مطلوب', 422, ['name' => 'required']);
            }
        }
        if (array_key_exists('phone', $in)) {
            $row['phone'] = V::phone($in['phone']);
        }
        if (array_key_exists('username', $in)) {
            $un = V::username($in['username']);
            if ($un === '') {
                throw new HttpError('اسم المستخدم غير صالح', 422, ['username' => 'invalid']);
            }
            if (Db::val('SELECT 1 FROM users WHERE username = ? AND id <> ?', [$un, $u['id']])) {
                throw new HttpError('اسم المستخدم مستعمل', 422, ['username' => 'taken']);
            }
            $row['username'] = $un;
        }
        if (array_key_exists('status', $in)) {
            $st = V::enum($in['status'], ['active', 'disabled'], $u['status']);
            if ($st === 'disabled' && (int) $u['id'] === (int) $me['id']) {
                throw new HttpError('لا يمكنك إيقاف حسابك', 422);
            }
            $row['status'] = $st;
        }
        if ($row) {
            $row['updated_at'] = App::now();
            Db::update('users', $row, 'id = ?', [$u['id']]);
            Audit::log('user_updated', $u['username'], $u['cafe_id'] ? (int) $u['cafe_id'] : null);
        }
        Http::ok();
    });

    $r->post('/api/admin/users/{id}/password', static function ($a) {
        Auth::checkCsrf();
        $me = Auth::requireSuper();
        $u = Db::one('SELECT * FROM users WHERE id = ?', [$a['id']]);
        if (!$u) {
            throw new HttpError('المستخدم غير موجود', 404);
        }
        $p = (string) Http::input('password', '') ?: Auth::generatePassword(10);
        Auth::checkPasswordStrength($p);
        $hash = Auth::hash($p);
        Db::update('users', ['password_hash' => $hash, 'updated_at' => App::now()], 'id = ?', [$u['id']]);
        if ((int) $u['id'] === (int) $me['id']) {
            $u['password_hash'] = $hash;
            Auth::refreshPasswordVersion($u);
        }
        Audit::log('password_reset', $u['username'], $u['cafe_id'] ? (int) $u['cafe_id'] : null);
        Http::ok(['username' => $u['username'], 'password' => $p]);
    });

    $r->delete('/api/admin/users/{id}', static function ($a) {
        Auth::checkCsrf();
        $me = Auth::requireSuper();
        $u = Db::one('SELECT * FROM users WHERE id = ?', [$a['id']]);
        if (!$u) {
            throw new HttpError('المستخدم غير موجود', 404);
        }
        if ((int) $u['id'] === (int) $me['id']) {
            throw new HttpError('لا يمكنك حذف حسابك', 422);
        }
        if ($u['role'] === 'super' && (int) Db::val("SELECT COUNT(*) FROM users WHERE role = 'super' AND status = 'active'") <= 1) {
            throw new HttpError('يجب أن يبقى مسؤول واحد على الأقل', 422);
        }
        Db::exec('DELETE FROM users WHERE id = ?', [$u['id']]);
        Audit::log('user_deleted', $u['username'], $u['cafe_id'] ? (int) $u['cafe_id'] : null);
        Http::ok();
    });

    // ---- platform settings ---------------------------------------------------
    $r->get('/api/admin/settings', static function () {
        Auth::requireSuper();
        $bg = BgRemove::status();
        Http::ok(['settings' => Settings::all(), 'presets' => Themes::presets(), 'currencies' => Money::currencies(),
            'models' => BgRemove::MODELS, 'installed' => $bg['installed'], 'bg_mode' => $bg['mode']]);
    });

    $r->put('/api/admin/settings', static function () {
        Auth::checkCsrf();
        Auth::requireSuper();
        $s = Settings::save(is_array(Http::input('settings')) ? Http::input('settings') : []);
        Audit::log('settings_saved');
        Http::ok(['settings' => $s]);
    });

    $r->post('/api/admin/settings/logo', static function () {
        Auth::checkCsrf();
        Auth::requireSuper();
        if (V::bool($_POST['remove'] ?? false)) {
            Settings::setLogo('');
            Http::ok(['logo_url' => '']);
            return;
        }
        $url = Images::platformLogo();
        Settings::setLogo($url);
        Http::ok(['logo_url' => $url]);
    });

    // ---- system --------------------------------------------------------------
    $r->get('/api/admin/system', static function () use ($dirSize) {
        Auth::requireSuper();
        $gd = function_exists('gd_info') ? gd_info() : [];
        $dbFile = Db::path();
        $dbBytes = (is_file($dbFile) ? filesize($dbFile) : 0) + (is_file($dbFile . '-wal') ? filesize($dbFile . '-wal') : 0);
        $checks = [
            ['key' => 'php', 'label' => 'PHP ' . PHP_VERSION, 'ok' => PHP_VERSION_ID >= 80000],
            ['key' => 'sqlite', 'label' => 'SQLite ' . Db::val('SELECT sqlite_version()'), 'ok' => true],
            ['key' => 'gd', 'label' => 'GD', 'ok' => !empty($gd)],
            ['key' => 'webp', 'label' => 'WebP', 'ok' => function_exists('imagewebp') && !empty($gd['WebP Support'])],
            ['key' => 'zip', 'label' => 'ZIP', 'ok' => class_exists('ZipArchive')],
            ['key' => 'curl', 'label' => 'cURL', 'ok' => function_exists('curl_init')],
            ['key' => 'fileinfo', 'label' => 'Fileinfo', 'ok' => class_exists('finfo')],
            ['key' => 'mbstring', 'label' => 'mbstring', 'ok' => function_exists('mb_substr')],
            ['key' => 'https', 'label' => 'HTTPS', 'ok' => Http::isHttps()],
            ['key' => 'storage', 'label' => 'storage', 'ok' => is_writable(App::storage()) && is_writable(App::storage('db'))],
            ['key' => 'uploads', 'label' => 'uploads', 'ok' => is_dir(App::uploads()) ? is_writable(App::uploads()) : is_writable(dirname(App::uploads()))],
        ];
        // the disk that holds the data (database, photos, backups)
        $free = @disk_free_space(App::storage());
        $total = @disk_total_space(App::storage());
        Http::ok([
            'version' => APP_VERSION, 'php' => PHP_VERSION, 'sapi' => PHP_SAPI, 'timezone' => date_default_timezone_get(),
            'server_time' => App::now(), 'checks' => $checks, 'bg' => BgRemove::status(),
            'limits' => ['upload_max_filesize' => ini_get('upload_max_filesize'), 'post_max_size' => ini_get('post_max_size'),
                'memory_limit' => ini_get('memory_limit'), 'max_execution_time' => ini_get('max_execution_time'),
                'app_max_upload_mb' => (int) App::cfg('max_upload_mb', 20)],
            'disk' => ['free' => $free !== false ? (int) $free : null, 'total' => $total !== false ? (int) $total : null],
            'sizes' => ['db' => $dbBytes, 'uploads' => $dirSize(App::uploads()), 'backups' => $dirSize(Backup::dir())],
            'counts' => [
                'cafes' => (int) Db::val('SELECT COUNT(*) FROM cafes'), 'users' => (int) Db::val('SELECT COUNT(*) FROM users'),
                'items' => (int) Db::val('SELECT COUNT(*) FROM items'), 'media' => (int) Db::val('SELECT COUNT(*) FROM media'),
            ],
        ]);
    });

    $r->get('/api/admin/logs', static function () {
        Auth::requireSuper();
        $page = max(1, (int) (Http::query('page') ?? 1));
        $where = [];
        $params = [];
        $cafe = V::int(Http::query('cafe_id'), 1);
        if ($cafe) {
            $where[] = 'a.cafe_id = ?';
            $params[] = $cafe;
        }
        $q = V::str(Http::query('q') ?? '', 60);
        if ($q !== '') {
            $where[] = '(a.action LIKE ? OR a.detail LIKE ? OR u.username LIKE ?)';
            array_push($params, '%' . $q . '%', '%' . $q . '%', '%' . $q . '%');
        }
        $sqlWhere = $where ? 'WHERE ' . implode(' AND ', $where) : '';
        $total = (int) Db::val("SELECT COUNT(*) FROM audit_log a LEFT JOIN users u ON u.id = a.user_id $sqlWhere", $params);
        $rows = Db::all("SELECT a.id, a.action, a.detail, a.ip, a.created_at, a.cafe_id, u.name user_name, u.username,
                                c.name_ar cafe_name_ar, c.name_en cafe_name_en
                         FROM audit_log a LEFT JOIN users u ON u.id = a.user_id LEFT JOIN cafes c ON c.id = a.cafe_id
                         $sqlWhere ORDER BY a.id DESC LIMIT 50 OFFSET " . (($page - 1) * 50), $params);
        Http::ok(['logs' => $rows, 'total' => $total, 'page' => $page, 'pages' => max(1, (int) ceil($total / 50))]);
    });

    // ---- backups -------------------------------------------------------------
    $r->get('/api/admin/backups', static function () {
        Auth::requireSuper();
        Http::ok(['backups' => Backup::list()]);
    });

    $r->post('/api/admin/backups', static function () {
        Auth::checkCsrf();
        Auth::requireSuper();
        $b = Backup::create();
        Audit::log('backup_created', $b['name']);
        Http::ok(['backup' => $b, 'backups' => Backup::list()]);
    });

    $r->get('/api/admin/backups/{name}', static function ($a) use ($sendFile) {
        Auth::requireSuper();
        $p = Backup::path((string) $a['name']);
        if (!$p) {
            throw new HttpError('غير موجود', 404);
        }
        $sendFile($p, basename($p), 'application/zip');
    });

    $r->delete('/api/admin/backups/{name}', static function ($a) {
        Auth::checkCsrf();
        Auth::requireSuper();
        $p = Backup::path((string) $a['name']);
        if (!$p) {
            throw new HttpError('غير موجود', 404);
        }
        unlink($p);
        Audit::log('backup_deleted', basename($p));
        Http::ok(['backups' => Backup::list()]);
    });
};
