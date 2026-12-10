<?php
declare(strict_types=1);

/** Cafe dashboard API: owner, editors and the super admin (any cafe). */
return static function (Router $r): void {
    $touch = static function (int $cafeId): void {
        Db::update('cafes', ['updated_at' => App::now()], 'id = ?', [$cafeId]);
    };
    $category = static function (int $id, string $perm = 'menu'): array {
        $c = Db::one('SELECT * FROM categories WHERE id = ?', [$id]);
        if (!$c) {
            throw new HttpError('القسم غير موجود', 404);
        }
        Auth::cafe((int) $c['cafe_id'], $perm);
        return $c;
    };
    $item = static function (int $id, string $perm = 'menu'): array {
        $i = Db::one('SELECT * FROM items WHERE id = ?', [$id]);
        if (!$i) {
            throw new HttpError('الصنف غير موجود', 404);
        }
        Auth::cafe((int) $i['cafe_id'], $perm);
        return $i;
    };
    $media = static function (int $id, string $perm = 'menu'): array {
        $m = Db::one('SELECT * FROM media WHERE id = ?', [$id]);
        if (!$m) {
            throw new HttpError('الصورة غير موجودة', 404);
        }
        Auth::cafe((int) $m['cafe_id'], $perm);
        return $m;
    };
    $categoryFields = static function (array $in): array {
        $row = [
            'name_ar' => V::str($in['name_ar'] ?? '', 60), 'name_en' => V::str($in['name_en'] ?? '', 60),
            'desc_ar' => V::str($in['desc_ar'] ?? '', 200), 'desc_en' => V::str($in['desc_en'] ?? '', 200),
            'icon' => V::str($in['icon'] ?? '', 30), 'visible' => V::bool($in['visible'] ?? true) ? 1 : 0,
        ];
        if ($row['name_ar'] === '' && $row['name_en'] === '') {
            throw new HttpError('اسم القسم مطلوب', 422, ['name_ar' => 'required']);
        }
        return $row;
    };
    $itemFields = static function (array $in, int $cafeId): array {
        $row = [
            'name_ar' => V::str($in['name_ar'] ?? '', 80), 'name_en' => V::str($in['name_en'] ?? '', 80),
            'desc_ar' => V::text($in['desc_ar'] ?? '', 600), 'desc_en' => V::text($in['desc_en'] ?? '', 600),
            'price' => V::money($in['price'] ?? null), 'old_price' => V::money($in['old_price'] ?? null),
            'visible' => V::bool($in['visible'] ?? true) ? 1 : 0, 'available' => V::bool($in['available'] ?? true) ? 1 : 0,
            'featured' => V::bool($in['featured'] ?? true) ? 1 : 0, // featured = shown on the table
            'data' => App::json(Cafe::cleanItemData(is_array($in['data'] ?? null) ? $in['data'] : [], $cafeId)),
        ];
        if ($row['name_ar'] === '' && $row['name_en'] === '') {
            throw new HttpError('اسم الصنف مطلوب', 422, ['name_ar' => 'required']);
        }
        if ($row['old_price'] !== null && ($row['price'] === null || $row['old_price'] <= $row['price'])) {
            $row['old_price'] = null;
        }
        $cid = V::int($in['category_id'] ?? null, 1);
        if (!$cid || !Db::val('SELECT 1 FROM categories WHERE id = ? AND cafe_id = ?', [$cid, $cafeId])) {
            throw new HttpError('اختر القسم', 422, ['category_id' => 'required']);
        }
        $row['category_id'] = $cid;
        $mid = V::int($in['media_id'] ?? null, 1);
        if ($mid && !Db::val('SELECT 1 FROM media WHERE id = ? AND cafe_id = ?', [$mid, $cafeId])) {
            $mid = null;
        }
        $row['media_id'] = $mid;
        return $row;
    };

    // ---- cafe ----------------------------------------------------------------
    $r->get('/api/cafes/{id}', static function ($a) {
        $cafe = Auth::cafe($a['id'], 'view');
        $u = Auth::user();
        Http::ok(['cafe' => Cafe::cafeOut($cafe, $u['role'] === 'super')]);
    });

    $r->put('/api/cafes/{id}/info', static function ($a) use ($touch) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'manage');
        $in = Http::body();
        $nameAr = V::str($in['name_ar'] ?? $cafe['name_ar'], 80);
        $nameEn = V::str($in['name_en'] ?? $cafe['name_en'], 80);
        if ($nameAr === '' && $nameEn === '') {
            throw new HttpError('اسم الكافيه مطلوب', 422, ['name_ar' => 'required']);
        }
        $settings = Cafe::cleanSettings(is_array($in['settings'] ?? null) ? $in['settings'] : [], App::decode($cafe['settings']));
        Db::update('cafes', ['name_ar' => $nameAr, 'name_en' => $nameEn, 'settings' => App::json($settings)], 'id = ?', [$cafe['id']]);
        $touch((int) $cafe['id']);
        Audit::log('cafe_info', '', (int) $cafe['id']);
        Http::ok(['cafe' => Cafe::cafeOut(Db::one('SELECT * FROM cafes WHERE id = ?', [$cafe['id']]))]);
    });

    $r->put('/api/cafes/{id}/theme', static function ($a) use ($touch) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'manage');
        $theme = Themes::sanitizeForSave(is_array(Http::input('theme')) ? Http::input('theme') : []);
        Db::update('cafes', ['theme' => App::json($theme)], 'id = ?', [$cafe['id']]);
        $touch((int) $cafe['id']);
        Audit::log('cafe_theme', $theme['preset'], (int) $cafe['id']);
        Http::ok(['cafe' => Cafe::cafeOut(Db::one('SELECT * FROM cafes WHERE id = ?', [$cafe['id']]))]);
    });

    $r->put('/api/cafes/{id}/branding', static function ($a) use ($touch) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'manage');
        $row = [];
        foreach (['logo_media_id', 'cover_media_id'] as $k) {
            if (array_key_exists($k, Http::body())) {
                $mid = V::int(Http::input($k), 1);
                $row[$k] = ($mid && Db::val('SELECT 1 FROM media WHERE id = ? AND cafe_id = ?', [$mid, $cafe['id']])) ? $mid : null;
            }
        }
        Db::update('cafes', $row, 'id = ?', [$cafe['id']]);
        $touch((int) $cafe['id']);
        Http::ok(['cafe' => Cafe::cafeOut(Db::one('SELECT * FROM cafes WHERE id = ?', [$cafe['id']]))]);
    });

    $r->put('/api/cafes/{id}/publish', static function ($a) use ($touch) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'manage');
        $pub = V::bool(Http::input('published'));
        Db::update('cafes', ['published' => $pub ? 1 : 0], 'id = ?', [$cafe['id']]);
        $touch((int) $cafe['id']);
        Audit::log($pub ? 'published' : 'unpublished', '', (int) $cafe['id']);
        Http::ok(['published' => $pub]);
    });

    // ---- menu ----------------------------------------------------------------
    $r->get('/api/cafes/{id}/menu', static function ($a) {
        $cafe = Auth::cafe($a['id'], 'view');
        Http::ok(Cafe::adminMenu((int) $cafe['id']));
    });

    $r->post('/api/cafes/{id}/categories', static function ($a) use ($categoryFields, $touch) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'menu');
        if ((int) Db::val('SELECT COUNT(*) FROM categories WHERE cafe_id = ?', [$cafe['id']]) >= 60) {
            throw new HttpError('وصلت للحد الأقصى من الأقسام', 422);
        }
        $row = $categoryFields(Http::body());
        $row += ['cafe_id' => $cafe['id'], 'sort' => (int) Db::val('SELECT COALESCE(MAX(sort), 0) + 1 FROM categories WHERE cafe_id = ?', [$cafe['id']]),
            'created_at' => App::now(), 'updated_at' => App::now()];
        $id = Db::insert('categories', $row);
        $touch((int) $cafe['id']);
        Http::ok(['category' => Cafe::categoryOut(Db::one('SELECT * FROM categories WHERE id = ?', [$id]))]);
    });

    $r->put('/api/categories/{id}', static function ($a) use ($category, $categoryFields, $touch) {
        Auth::checkCsrf();
        $c = $category($a['id']);
        $row = $categoryFields(Http::body()) + ['updated_at' => App::now()];
        Db::update('categories', $row, 'id = ?', [$c['id']]);
        $touch((int) $c['cafe_id']);
        Http::ok(['category' => Cafe::categoryOut(Db::one('SELECT * FROM categories WHERE id = ?', [$c['id']]))]);
    });

    $r->delete('/api/categories/{id}', static function ($a) use ($category, $touch) {
        Auth::checkCsrf();
        $c = $category($a['id']);
        Db::tx(static function () use ($c) {
            Db::exec('DELETE FROM items WHERE category_id = ?', [$c['id']]);
            Db::exec('DELETE FROM categories WHERE id = ?', [$c['id']]);
        });
        $touch((int) $c['cafe_id']);
        Audit::log('category_deleted', $c['name_ar'] ?: $c['name_en'], (int) $c['cafe_id']);
        Http::ok();
    });

    $r->post('/api/cafes/{id}/categories/order', static function ($a) use ($touch) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'menu');
        $ids = array_values(array_filter(array_map('intval', (array) Http::input('ids', []))));
        Db::tx(static function () use ($ids, $cafe) {
            foreach ($ids as $pos => $cid) {
                Db::exec('UPDATE categories SET sort = ? WHERE id = ? AND cafe_id = ?', [$pos + 1, $cid, $cafe['id']]);
            }
        });
        $touch((int) $cafe['id']);
        Http::ok();
    });

    $r->post('/api/cafes/{id}/items', static function ($a) use ($itemFields, $touch) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'menu');
        if ((int) Db::val('SELECT COUNT(*) FROM items WHERE cafe_id = ?', [$cafe['id']]) >= 600) {
            throw new HttpError('وصلت للحد الأقصى من الأصناف', 422);
        }
        $row = $itemFields(Http::body(), (int) $cafe['id']);
        $row += ['cafe_id' => $cafe['id'], 'sort' => (int) Db::val('SELECT COALESCE(MAX(sort), 0) + 1 FROM items WHERE category_id = ?', [$row['category_id']]),
            'created_at' => App::now(), 'updated_at' => App::now()];
        $id = Db::insert('items', $row);
        $touch((int) $cafe['id']);
        Audit::log('item_created', $row['name_ar'] ?: $row['name_en'], (int) $cafe['id']);
        Http::ok(['item' => Cafe::itemOut(Db::one('SELECT * FROM items WHERE id = ?', [$id]), Cafe::mediaMap((int) $cafe['id']))]);
    });

    $r->put('/api/items/{id}', static function ($a) use ($item, $itemFields, $touch) {
        Auth::checkCsrf();
        $i = $item($a['id']);
        $row = $itemFields(Http::body(), (int) $i['cafe_id']) + ['updated_at' => App::now()];
        if ((int) $row['category_id'] !== (int) $i['category_id']) {
            $row['sort'] = (int) Db::val('SELECT COALESCE(MAX(sort), 0) + 1 FROM items WHERE category_id = ?', [$row['category_id']]);
        }
        Db::update('items', $row, 'id = ?', [$i['id']]);
        $touch((int) $i['cafe_id']);
        Http::ok(['item' => Cafe::itemOut(Db::one('SELECT * FROM items WHERE id = ?', [$i['id']]), Cafe::mediaMap((int) $i['cafe_id']))]);
    });

    $r->patch('/api/items/{id}', static function ($a) use ($item, $touch) {
        Auth::checkCsrf();
        $i = $item($a['id']);
        $in = Http::body();
        $row = [];
        foreach (['visible', 'available', 'featured'] as $k) {
            if (array_key_exists($k, $in)) {
                $row[$k] = V::bool($in[$k]) ? 1 : 0;
            }
        }
        if (array_key_exists('price', $in)) {
            $row['price'] = V::money($in['price']);
            if ($i['old_price'] !== null && ($row['price'] === null || (float) $i['old_price'] <= $row['price'])) {
                $row['old_price'] = null;
            }
        }
        if (array_key_exists('media_id', $in)) {
            $mid = V::int($in['media_id'], 1);
            $row['media_id'] = ($mid && Db::val('SELECT 1 FROM media WHERE id = ? AND cafe_id = ?', [$mid, $i['cafe_id']])) ? $mid : null;
        }
        if ($row) {
            $row['updated_at'] = App::now();
            Db::update('items', $row, 'id = ?', [$i['id']]);
            $touch((int) $i['cafe_id']);
        }
        Http::ok(['item' => Cafe::itemOut(Db::one('SELECT * FROM items WHERE id = ?', [$i['id']]), Cafe::mediaMap((int) $i['cafe_id']))]);
    });

    $r->delete('/api/items/{id}', static function ($a) use ($item, $touch) {
        Auth::checkCsrf();
        $i = $item($a['id']);
        Db::tx(static function () use ($i) {
            Db::exec('DELETE FROM items WHERE id = ?', [$i['id']]);
            Db::exec('DELETE FROM item_stats WHERE item_id = ?', [$i['id']]);
            foreach (Db::all("SELECT id, data FROM items WHERE cafe_id = ? AND data LIKE '%pairing_id%'", [$i['cafe_id']]) as $o) {
                $d = App::decode($o['data']);
                if ((int) ($d['pairing_id'] ?? 0) === (int) $i['id']) {
                    $d['pairing_id'] = null;
                    Db::update('items', ['data' => App::json($d)], 'id = ?', [$o['id']]);
                }
            }
        });
        $touch((int) $i['cafe_id']);
        Audit::log('item_deleted', $i['name_ar'] ?: $i['name_en'], (int) $i['cafe_id']);
        Http::ok();
    });

    $r->post('/api/items/{id}/duplicate', static function ($a) use ($item, $touch) {
        Auth::checkCsrf();
        $i = $item($a['id']);
        $copy = $i;
        unset($copy['id']);
        $copy['name_ar'] = $i['name_ar'] !== '' ? mb_substr($i['name_ar'] . ' (نسخة)', 0, 80) : '';
        $copy['name_en'] = $i['name_en'] !== '' ? mb_substr($i['name_en'] . ' (copy)', 0, 80) : '';
        $copy['sort'] = (int) $i['sort'] + 1;
        $copy['created_at'] = $copy['updated_at'] = App::now();
        Db::exec('UPDATE items SET sort = sort + 1 WHERE category_id = ? AND sort > ?', [$i['category_id'], $i['sort']]);
        $id = Db::insert('items', $copy);
        $touch((int) $i['cafe_id']);
        Http::ok(['item' => Cafe::itemOut(Db::one('SELECT * FROM items WHERE id = ?', [$id]), Cafe::mediaMap((int) $i['cafe_id']))]);
    });

    $r->post('/api/cafes/{id}/items/order', static function ($a) use ($touch) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'menu');
        $cid = V::int(Http::input('category_id'), 1);
        if (!$cid || !Db::val('SELECT 1 FROM categories WHERE id = ? AND cafe_id = ?', [$cid, $cafe['id']])) {
            throw new HttpError('القسم غير موجود', 404);
        }
        $ids = array_values(array_filter(array_map('intval', (array) Http::input('ids', []))));
        Db::tx(static function () use ($ids, $cid, $cafe) {
            foreach ($ids as $pos => $iid) {
                Db::exec('UPDATE items SET sort = ?, category_id = ? WHERE id = ? AND cafe_id = ?', [$pos + 1, $cid, $iid, $cafe['id']]);
            }
        });
        $touch((int) $cafe['id']);
        Http::ok();
    });

    $r->post('/api/cafes/{id}/items/bulk', static function ($a) use ($touch) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'menu');
        $ids = array_values(array_filter(array_map('intval', (array) Http::input('ids', []))));
        $action = (string) Http::input('action', '');
        $value = Http::input('value');
        if (!$ids) {
            throw new HttpError('اختر أصنافاً أولاً', 422);
        }
        $in = implode(',', array_fill(0, count($ids), '?'));
        $params = array_merge($ids, [$cafe['id']]);
        $dec = (int) (Cafe::settings($cafe)['currency']['decimals'] ?? 2);
        Db::tx(static function () use ($action, $value, $in, $params, $dec, $ids, $cafe) {
            switch ($action) {
                case 'show':
                case 'hide':
                    Db::exec("UPDATE items SET visible = ? WHERE id IN ($in) AND cafe_id = ?", array_merge([$action === 'show' ? 1 : 0], $params));
                    break;
                case 'available':
                case 'unavailable':
                    Db::exec("UPDATE items SET available = ? WHERE id IN ($in) AND cafe_id = ?", array_merge([$action === 'available' ? 1 : 0], $params));
                    break;
                case 'delete':
                    Db::exec("DELETE FROM items WHERE id IN ($in) AND cafe_id = ?", $params);
                    break;
                case 'move':
                    $cid = V::int($value, 1);
                    if (!$cid || !Db::val('SELECT 1 FROM categories WHERE id = ? AND cafe_id = ?', [$cid, $cafe['id']])) {
                        throw new HttpError('القسم غير موجود', 422);
                    }
                    Db::exec("UPDATE items SET category_id = ? WHERE id IN ($in) AND cafe_id = ?", array_merge([$cid], $params));
                    break;
                case 'price_percent':
                case 'price_add':
                    $v = is_numeric($value) ? (float) $value : null;
                    if ($v === null || abs($v) > ($action === 'price_percent' ? 500 : 1000000)) {
                        throw new HttpError('قيمة غير صالحة', 422);
                    }
                    foreach (Db::all("SELECT id, price, data FROM items WHERE id IN ($in) AND cafe_id = ?", $params) as $row) {
                        $f = static fn (?float $p) => $p === null ? null : max(0, round($action === 'price_percent' ? $p * (1 + $v / 100) : $p + $v, $dec));
                        $d = App::decode($row['data']);
                        foreach ($d['sizes'] ?? [] as $k => $sz) {
                            $d['sizes'][$k]['price'] = $f((float) $sz['price']);
                        }
                        Db::update('items', ['price' => $f($row['price'] !== null ? (float) $row['price'] : null), 'old_price' => null,
                            'data' => App::json($d), 'updated_at' => App::now()], 'id = ?', [$row['id']]);
                    }
                    break;
                default:
                    throw new HttpError('إجراء غير معروف', 422);
            }
        });
        $touch((int) $cafe['id']);
        Audit::log('bulk_' . $action, count($ids) . ' أصناف', (int) $cafe['id']);
        Http::ok(Cafe::adminMenu((int) $cafe['id']));
    });

    // ---- media ---------------------------------------------------------------
    $r->get('/api/cafes/{id}/media', static function ($a) {
        $cafe = Auth::cafe($a['id'], 'view');
        $used = [];
        foreach (Db::all('SELECT media_id FROM items WHERE cafe_id = ? AND media_id IS NOT NULL', [$cafe['id']]) as $u) {
            $used[(int) $u['media_id']] = true;
        }
        foreach ([$cafe['logo_media_id'], $cafe['cover_media_id']] as $x) {
            if ($x) {
                $used[(int) $x] = true;
            }
        }
        $list = [];
        foreach (Db::all('SELECT * FROM media WHERE cafe_id = ? ORDER BY id DESC', [$cafe['id']]) as $m) {
            $list[] = Images::publicMedia($m) + ['used' => isset($used[(int) $m['id']])];
        }
        Http::ok(['media' => $list]);
    });

    $r->post('/api/cafes/{id}/media', static function ($a) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'menu');
        $count = (int) Db::val('SELECT COUNT(*) FROM media WHERE cafe_id = ?', [$cafe['id']]);
        if ($count >= 1000) {
            throw new HttpError('وصلت للحد الأقصى من الصور', 422);
        }
        $edit = App::decode((string) ($_POST['edit'] ?? '{}'));
        $kind = V::enum($_POST['kind'] ?? 'item', ['item', 'logo', 'cover'], 'item');
        $m = Images::save((int) $cafe['id'], $kind, $edit);
        Http::ok(['media' => Images::publicMedia($m)]);
    });

    $r->post('/api/media/{id}', static function ($a) use ($media, $touch) {
        Auth::checkCsrf();
        $m = $media($a['id']);
        $edit = App::decode((string) ($_POST['edit'] ?? '{}'));
        $m = Images::save((int) $m['cafe_id'], (string) $m['kind'], $edit, $m);
        $touch((int) $m['cafe_id']);
        Http::ok(['media' => Images::publicMedia($m)]);
    });

    $r->delete('/api/media/{id}', static function ($a) use ($media) {
        Auth::checkCsrf();
        $m = $media($a['id']);
        $inUse = (int) Db::val('SELECT COUNT(*) FROM items WHERE media_id = ?', [$m['id']])
            + (int) Db::val('SELECT COUNT(*) FROM cafes WHERE logo_media_id = ? OR cover_media_id = ?', [$m['id'], $m['id']]);
        if ($inUse && !V::bool(Http::query('force'))) {
            throw new HttpError('الصورة مستخدمة في المنيو', 409);
        }
        Db::exec('UPDATE items SET media_id = NULL WHERE media_id = ?', [$m['id']]);
        Db::exec('UPDATE cafes SET logo_media_id = NULL WHERE logo_media_id = ?', [$m['id']]);
        Db::exec('UPDATE cafes SET cover_media_id = NULL WHERE cover_media_id = ?', [$m['id']]);
        Images::delete($m);
        Http::ok();
    });

    $r->post('/api/cafes/{id}/bg-mask', static function ($a) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'menu');
        $f = $_FILES['image'] ?? null;
        if (!$f || ($f['error'] ?? 1) !== UPLOAD_ERR_OK || !is_uploaded_file((string) $f['tmp_name'])) {
            throw new HttpError('لم تصل الصورة', 422);
        }
        if ((int) $f['size'] > 15 * 1024 * 1024) {
            throw new HttpError('حجم الصورة أكبر من المسموح', 422);
        }
        $mime = (new finfo(FILEINFO_MIME_TYPE))->file((string) $f['tmp_name']);
        if (!in_array($mime, ['image/jpeg', 'image/png', 'image/webp'], true)) {
            throw new HttpError('نوع الصورة غير مدعوم', 422);
        }
        $key = 'bg_rate_' . Auth::user()['id'];
        $win = App::decode((string) Db::meta($key, '[]'));
        $now = time();
        $win = array_values(array_filter($win, static fn ($t) => $t > $now - 60));
        if (count($win) >= 20) {
            throw new HttpError('طلبات كثيرة، انتظر دقيقة', 429);
        }
        $win[] = $now;
        Db::setMeta($key, App::json($win));
        $png = BgRemove::mask((string) $f['tmp_name']);
        header('Content-Type: image/png');
        header('Cache-Control: no-store');
        header('Content-Length: ' . strlen($png));
        echo $png;
    });

    // ---- offers --------------------------------------------------------------
    $offerFields = static function (array $in): array {
        $row = [
            'text_ar' => V::str($in['text_ar'] ?? '', 160), 'text_en' => V::str($in['text_en'] ?? '', 160),
            'starts_at' => V::date($in['starts_at'] ?? null), 'ends_at' => V::date($in['ends_at'] ?? null),
            'visible' => V::bool($in['visible'] ?? true) ? 1 : 0,
        ];
        if ($row['text_ar'] === '' && $row['text_en'] === '') {
            throw new HttpError('نص العرض مطلوب', 422, ['text_ar' => 'required']);
        }
        if ($row['starts_at'] && $row['ends_at'] && $row['ends_at'] < $row['starts_at']) {
            throw new HttpError('تاريخ النهاية قبل البداية', 422, ['ends_at' => 'invalid']);
        }
        return $row;
    };
    $r->get('/api/cafes/{id}/offers', static function ($a) {
        $cafe = Auth::cafe($a['id'], 'view');
        Http::ok(['offers' => Db::all('SELECT id, text_ar, text_en, starts_at, ends_at, visible, sort FROM offers WHERE cafe_id = ? ORDER BY sort, id', [$cafe['id']])]);
    });
    $r->post('/api/cafes/{id}/offers', static function ($a) use ($offerFields, $touch) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'menu');
        if ((int) Db::val('SELECT COUNT(*) FROM offers WHERE cafe_id = ?', [$cafe['id']]) >= 30) {
            throw new HttpError('وصلت للحد الأقصى من العروض', 422);
        }
        $row = $offerFields(Http::body()) + ['cafe_id' => $cafe['id'], 'sort' => 0, 'created_at' => App::now(), 'updated_at' => App::now()];
        $id = Db::insert('offers', $row);
        $touch((int) $cafe['id']);
        Http::ok(['id' => $id]);
    });
    $r->put('/api/offers/{id}', static function ($a) use ($offerFields, $touch) {
        Auth::checkCsrf();
        $o = Db::one('SELECT * FROM offers WHERE id = ?', [$a['id']]);
        if (!$o) {
            throw new HttpError('العرض غير موجود', 404);
        }
        Auth::cafe((int) $o['cafe_id'], 'menu');
        Db::update('offers', $offerFields(Http::body()) + ['updated_at' => App::now()], 'id = ?', [$o['id']]);
        $touch((int) $o['cafe_id']);
        Http::ok();
    });
    $r->delete('/api/offers/{id}', static function ($a) use ($touch) {
        Auth::checkCsrf();
        $o = Db::one('SELECT * FROM offers WHERE id = ?', [$a['id']]);
        if (!$o) {
            throw new HttpError('العرض غير موجود', 404);
        }
        Auth::cafe((int) $o['cafe_id'], 'menu');
        Db::exec('DELETE FROM offers WHERE id = ?', [$o['id']]);
        $touch((int) $o['cafe_id']);
        Http::ok();
    });

    // ---- stats ---------------------------------------------------------------
    $r->get('/api/cafes/{id}/stats', static function ($a) {
        $cafe = Auth::cafe($a['id'], 'view');
        Http::ok(['stats' => Stats::forCafe((int) $cafe['id'], (int) (Http::query('days') ?? 30))]);
    });

    // ---- team (owner manages editors) ---------------------------------------
    $r->get('/api/cafes/{id}/team', static function ($a) {
        $cafe = Auth::cafe($a['id'], 'manage');
        $users = Db::all('SELECT * FROM users WHERE cafe_id = ? ORDER BY role, id', [$cafe['id']]);
        Http::ok(['users' => array_map([Auth::class, 'publicUser'], $users)]);
    });
    $r->post('/api/cafes/{id}/team', static function ($a) {
        Auth::checkCsrf();
        $cafe = Auth::cafe($a['id'], 'manage');
        if ((int) Db::val('SELECT COUNT(*) FROM users WHERE cafe_id = ?', [$cafe['id']]) >= 15) {
            throw new HttpError('وصلت للحد الأقصى من المستخدمين', 422);
        }
        $name = V::str(Http::input('name'), 80);
        $username = V::username(Http::input('username'));
        $password = (string) Http::input('password', '');
        if ($name === '') {
            throw new HttpError('الاسم مطلوب', 422, ['name' => 'required']);
        }
        if ($username === '') {
            throw new HttpError('اسم المستخدم: أحرف إنجليزية وأرقام فقط (3 أحرف على الأقل)', 422, ['username' => 'invalid']);
        }
        if (Db::val('SELECT 1 FROM users WHERE username = ?', [$username])) {
            throw new HttpError('اسم المستخدم مستعمل', 422, ['username' => 'taken']);
        }
        Auth::checkPasswordStrength($password);
        Db::insert('users', ['role' => 'editor', 'cafe_id' => $cafe['id'], 'name' => $name, 'username' => $username,
            'phone' => V::phone(Http::input('phone')), 'password_hash' => Auth::hash($password), 'status' => 'active',
            'created_at' => App::now(), 'updated_at' => App::now()]);
        Audit::log('editor_added', $username, (int) $cafe['id']);
        Http::ok();
    });
    $r->delete('/api/team/{uid}', static function ($a) {
        Auth::checkCsrf();
        $u = Db::one('SELECT * FROM users WHERE id = ?', [$a['uid']]);
        if (!$u || $u['role'] !== 'editor') {
            throw new HttpError('المستخدم غير موجود', 404);
        }
        Auth::cafe((int) $u['cafe_id'], 'manage');
        Db::exec('DELETE FROM users WHERE id = ?', [$u['id']]);
        Audit::log('editor_removed', $u['username'], (int) $u['cafe_id']);
        Http::ok();
    });
    $r->post('/api/team/{uid}/password', static function ($a) {
        Auth::checkCsrf();
        $u = Db::one('SELECT * FROM users WHERE id = ?', [$a['uid']]);
        if (!$u || $u['role'] !== 'editor') {
            throw new HttpError('المستخدم غير موجود', 404);
        }
        Auth::cafe((int) $u['cafe_id'], 'manage');
        $p = (string) Http::input('password', '');
        Auth::checkPasswordStrength($p);
        Db::update('users', ['password_hash' => Auth::hash($p), 'updated_at' => App::now()], 'id = ?', [$u['id']]);
        Http::ok();
    });
};
