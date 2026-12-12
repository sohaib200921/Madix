<?php
declare(strict_types=1);

/** Cafe settings, menu data for the public page, creation, cloning and deletion. */
final class Cafe
{
    public const DAYS = ['sat', 'sun', 'mon', 'tue', 'wed', 'thu', 'fri'];
    public const ALLERGENS = ['milk', 'gluten', 'nuts', 'eggs', 'soy', 'sesame', 'fish', 'caffeine'];
    public const TAGS = ['new', 'popular', 'signature', 'vegan', 'sugar_free', 'spicy', 'hot', 'cold', 'seasonal'];

    public static function defaultSettings(): array
    {
        $hours = [];
        foreach (self::DAYS as $d) {
            $hours[$d] = ['open' => true, 'from' => '08:00', 'to' => '23:00'];
        }
        return [
            'tagline_ar' => '', 'tagline_en' => '', 'about_ar' => '', 'about_en' => '',
            'currency' => Money::settings(['code' => Settings::get('default_currency')]),
            'languages' => ['ar', 'en'], 'default_lang' => 'ar',
            'contact' => ['phone' => '', 'whatsapp' => '', 'instagram' => '', 'facebook' => '', 'tiktok' => '',
                'snapchat' => '', 'x' => '', 'website' => '', 'email' => ''],
            'address_ar' => '', 'address_en' => '', 'map_url' => '',
            'hours' => $hours, 'timezone' => (string) App::cfg('timezone', 'Asia/Gaza'),
            'wifi' => ['name' => '', 'password' => ''],
            'features' => ['order' => true, 'pairing' => true, 'list' => true, 'info' => true],
            'cta' => 'whatsapp', 'order_phone' => '', 'tables' => 20,
            'seo' => ['title_ar' => '', 'title_en' => '', 'desc_ar' => '', 'desc_en' => ''],
            // menu header: logo with the name, or the logo alone; s / m / l logo height
            'brand' => ['mode' => 'both', 'size' => 'm'],
            // QR code look (dashboard downloads and table cards)
            'qr' => ['style' => 'rounded', 'color' => 'theme', 'logo' => 'centre', 'frame' => true],
        ];
    }

    /** Validates a settings document coming from the dashboard. */
    public static function cleanSettings(array $in, array $current): array
    {
        $d = self::defaultSettings();
        $cur = array_replace_recursive($d, $current);
        $s = $cur;
        foreach (['tagline_ar', 'tagline_en'] as $k) {
            if (array_key_exists($k, $in)) {
                $s[$k] = V::str($in[$k], 120);
            }
        }
        foreach (['about_ar', 'about_en'] as $k) {
            if (array_key_exists($k, $in)) {
                $s[$k] = V::text($in[$k], 1200);
            }
        }
        foreach (['address_ar', 'address_en'] as $k) {
            if (array_key_exists($k, $in)) {
                $s[$k] = V::str($in[$k], 200);
            }
        }
        if (array_key_exists('map_url', $in)) {
            $s['map_url'] = V::url($in['map_url']);
        }
        if (isset($in['currency']) && is_array($in['currency'])) {
            $s['currency'] = Money::settings($in['currency']);
        }
        if (isset($in['languages']) && is_array($in['languages'])) {
            $langs = array_values(array_intersect(['ar', 'en'], $in['languages']));
            $s['languages'] = $langs ?: ['ar'];
        }
        if (array_key_exists('default_lang', $in)) {
            $s['default_lang'] = V::enum($in['default_lang'], ['ar', 'en'], 'ar');
        }
        if (!in_array($s['default_lang'], $s['languages'], true)) {
            $s['default_lang'] = $s['languages'][0];
        }
        if (isset($in['contact']) && is_array($in['contact'])) {
            $c = $in['contact'];
            $s['contact'] = [
                'phone' => V::phone($c['phone'] ?? ''), 'whatsapp' => V::phone($c['whatsapp'] ?? ''),
                'instagram' => V::handle($c['instagram'] ?? ''), 'facebook' => V::handle($c['facebook'] ?? ''),
                'tiktok' => V::handle($c['tiktok'] ?? ''), 'snapchat' => V::handle($c['snapchat'] ?? ''),
                'x' => V::handle($c['x'] ?? ''), 'website' => V::url($c['website'] ?? ''),
                'email' => filter_var(V::str($c['email'] ?? '', 120), FILTER_VALIDATE_EMAIL) ?: '',
            ];
        }
        if (isset($in['hours']) && is_array($in['hours'])) {
            foreach (self::DAYS as $day) {
                $h = is_array($in['hours'][$day] ?? null) ? $in['hours'][$day] : [];
                $s['hours'][$day] = [
                    'open' => V::bool($h['open'] ?? false),
                    'from' => V::time($h['from'] ?? '', '08:00'),
                    'to'   => V::time($h['to'] ?? '', '23:00'),
                ];
            }
        }
        if (array_key_exists('timezone', $in)) {
            $tz = V::str($in['timezone'], 60);
            $s['timezone'] = in_array($tz, timezone_identifiers_list(), true) ? $tz : $cur['timezone'];
        }
        if (isset($in['wifi']) && is_array($in['wifi'])) {
            $s['wifi'] = ['name' => V::str($in['wifi']['name'] ?? '', 60), 'password' => V::str($in['wifi']['password'] ?? '', 60)];
        }
        if (isset($in['features']) && is_array($in['features'])) {
            foreach (array_keys($d['features']) as $f) {
                if (array_key_exists($f, $in['features'])) {
                    $s['features'][$f] = V::bool($in['features'][$f]);
                }
            }
        }
        if (array_key_exists('cta', $in)) {
            $s['cta'] = V::enum($in['cta'], ['whatsapp', 'call', 'map', 'none'], 'whatsapp');
        }
        if (array_key_exists('order_phone', $in)) {
            $s['order_phone'] = V::phone($in['order_phone']);
        }
        if (array_key_exists('tables', $in)) {
            $s['tables'] = V::int($in['tables'], 1, 300, 20);
        }
        if (isset($in['brand']) && is_array($in['brand'])) {
            $s['brand'] = [
                'mode' => V::enum($in['brand']['mode'] ?? 'both', ['both', 'logo'], 'both'),
                'size' => V::enum($in['brand']['size'] ?? 'm', ['s', 'm', 'l'], 'm'),
            ];
        }
        if (isset($in['qr']) && is_array($in['qr'])) {
            $q = $in['qr'];
            $color = (string) ($q['color'] ?? 'theme');
            $s['qr'] = [
                'style' => V::enum($q['style'] ?? 'rounded', ['square', 'rounded', 'dots'], 'rounded'),
                'color' => $color === 'theme' || preg_match('/^#[0-9a-f]{6}$/i', $color) ? strtolower($color) : 'theme',
                'logo' => V::enum($q['logo'] ?? 'centre', ['centre', 'below', 'none'], 'centre'),
                'frame' => V::bool($q['frame'] ?? true),
            ];
        }
        if (isset($in['seo']) && is_array($in['seo'])) {
            foreach (['title_ar', 'title_en'] as $k) {
                $s['seo'][$k] = V::str($in['seo'][$k] ?? '', 70);
            }
            foreach (['desc_ar', 'desc_en'] as $k) {
                $s['seo'][$k] = V::str($in['seo'][$k] ?? '', 170);
            }
        }
        return $s;
    }

    public static function settings(array $cafe): array
    {
        return array_replace_recursive(self::defaultSettings(), App::decode($cafe['settings']));
    }

    public static function theme(array $cafe): array
    {
        return Themes::resolve(App::decode($cafe['theme']), (string) Settings::get('default_theme'));
    }

    /** Cleans the JSON "data" of an item. */
    public static function cleanItemData(array $in, int $cafeId): array
    {
        $sizes = [];
        foreach (array_slice(is_array($in['sizes'] ?? null) ? $in['sizes'] : [], 0, 6) as $sz) {
            if (!is_array($sz)) {
                continue;
            }
            $na = V::str($sz['name_ar'] ?? '', 30);
            $ne = V::str($sz['name_en'] ?? '', 30);
            $price = V::money($sz['price'] ?? null);
            if (($na === '' && $ne === '') || $price === null) {
                continue;
            }
            $sizes[] = ['id' => V::id($sz['id'] ?? null), 'name_ar' => $na, 'name_en' => $ne, 'price' => $price];
        }
        $options = [];
        foreach (array_slice(is_array($in['options'] ?? null) ? $in['options'] : [], 0, 6) as $g) {
            if (!is_array($g)) {
                continue;
            }
            $choices = [];
            foreach (array_slice(is_array($g['choices'] ?? null) ? $g['choices'] : [], 0, 12) as $c) {
                if (!is_array($c)) {
                    continue;
                }
                $na = V::str($c['name_ar'] ?? '', 40);
                $ne = V::str($c['name_en'] ?? '', 40);
                if ($na === '' && $ne === '') {
                    continue;
                }
                $choices[] = ['id' => V::id($c['id'] ?? null), 'name_ar' => $na, 'name_en' => $ne,
                    'price' => V::money($c['price'] ?? 0) ?? 0.0];
            }
            $na = V::str($g['name_ar'] ?? '', 40);
            $ne = V::str($g['name_en'] ?? '', 40);
            if (!$choices || ($na === '' && $ne === '')) {
                continue;
            }
            $options[] = ['id' => V::id($g['id'] ?? null), 'name_ar' => $na, 'name_en' => $ne,
                'multi' => V::bool($g['multi'] ?? false), 'choices' => $choices];
        }
        $notes = is_array($in['notes'] ?? null) ? $in['notes'] : [];
        $pairing = V::int($in['pairing_id'] ?? null, 1);
        if ($pairing && !Db::val('SELECT 1 FROM items WHERE id = ? AND cafe_id = ?', [$pairing, $cafeId])) {
            $pairing = null;
        }
        return [
            'sizes' => $sizes,
            'options' => $options,
            'ingredients_ar' => V::strList($in['ingredients_ar'] ?? [], 12, 40),
            'ingredients_en' => V::strList($in['ingredients_en'] ?? [], 12, 40),
            'notes' => [
                'origin_ar' => V::str($notes['origin_ar'] ?? '', 60), 'origin_en' => V::str($notes['origin_en'] ?? '', 60),
                'flavor_ar' => V::str($notes['flavor_ar'] ?? '', 120), 'flavor_en' => V::str($notes['flavor_en'] ?? '', 120),
                'roast' => V::enum($notes['roast'] ?? '', ['', 'light', 'medium', 'dark'], ''),
            ],
            'allergens' => array_values(array_intersect(self::ALLERGENS, is_array($in['allergens'] ?? null) ? $in['allergens'] : [])),
            'tags' => array_values(array_intersect(self::TAGS, is_array($in['tags'] ?? null) ? $in['tags'] : [])),
            'calories' => V::int($in['calories'] ?? null, 0, 5000),
            'caffeine' => V::int($in['caffeine'] ?? null, 0, 3),
            'prep' => V::int($in['prep'] ?? null, 0, 180),
            'pairing_id' => $pairing,
        ];
    }

    public static function mediaMap(int $cafeId): array
    {
        $map = [];
        foreach (Db::all('SELECT * FROM media WHERE cafe_id = ?', [$cafeId]) as $m) {
            $map[(int) $m['id']] = $m;
        }
        return $map;
    }

    /** Full menu (dashboard view, everything included). */
    public static function adminMenu(int $cafeId): array
    {
        $media = self::mediaMap($cafeId);
        $cats = Db::all('SELECT * FROM categories WHERE cafe_id = ? ORDER BY sort, id', [$cafeId]);
        $items = Db::all('SELECT * FROM items WHERE cafe_id = ? ORDER BY sort, id', [$cafeId]);
        $since = date('Y-m-d', strtotime('-30 days'));
        $views = [];
        foreach (Db::all('SELECT item_id, SUM(views) v FROM item_stats WHERE cafe_id = ? AND day >= ? GROUP BY item_id', [$cafeId, $since]) as $r) {
            $views[(int) $r['item_id']] = (int) $r['v'];
        }
        return [
            'categories' => array_map(static fn ($c) => self::categoryOut($c), $cats),
            'items' => array_map(static fn ($i) => self::itemOut($i, $media, $views[(int) $i['id']] ?? 0), $items),
        ];
    }

    public static function categoryOut(array $c): array
    {
        return [
            'id' => (int) $c['id'], 'name_ar' => $c['name_ar'], 'name_en' => $c['name_en'],
            'desc_ar' => $c['desc_ar'], 'desc_en' => $c['desc_en'], 'icon' => $c['icon'],
            'sort' => (int) $c['sort'], 'visible' => (bool) $c['visible'],
        ];
    }

    public static function itemOut(array $i, array $media, int $views = 0): array
    {
        $m = $i['media_id'] ? ($media[(int) $i['media_id']] ?? null) : null;
        return [
            'id' => (int) $i['id'], 'category_id' => (int) $i['category_id'],
            'name_ar' => $i['name_ar'], 'name_en' => $i['name_en'], 'desc_ar' => $i['desc_ar'], 'desc_en' => $i['desc_en'],
            'price' => $i['price'] !== null ? (float) $i['price'] : null,
            'old_price' => $i['old_price'] !== null ? (float) $i['old_price'] : null,
            'data' => App::decode($i['data']), 'media' => Images::publicMedia($m),
            'sort' => (int) $i['sort'], 'visible' => (bool) $i['visible'], 'available' => (bool) $i['available'],
            'featured' => (bool) $i['featured'], 'views' => $views,
        ];
    }

    public static function cafeOut(array $c, bool $admin = false): array
    {
        $logo = $c['logo_media_id'] ? Db::one('SELECT * FROM media WHERE id = ?', [$c['logo_media_id']]) : null;
        $cover = $c['cover_media_id'] ? Db::one('SELECT * FROM media WHERE id = ?', [$c['cover_media_id']]) : null;
        $out = [
            'id' => (int) $c['id'], 'slug' => $c['slug'], 'name_ar' => $c['name_ar'], 'name_en' => $c['name_en'],
            'status' => $c['status'], 'published' => (bool) $c['published'], 'domain' => Domains::out(Domains::forCafe((int) $c['id'])),
            'expires_at' => $c['expires_at'], 'settings' => self::settings($c),
            'theme' => App::decode($c['theme']), 'theme_resolved' => self::theme($c),
            'logo' => Images::publicMedia($logo), 'cover' => Images::publicMedia($cover),
            'url' => self::publicUrl($c), 'platform_url' => self::platformUrl($c), 'created_at' => $c['created_at'], 'updated_at' => $c['updated_at'],
        ];
        if ($admin) {
            $out['notes'] = $c['notes'];
        }
        return $out;
    }

    /** The menu's address: the café's own (sub)domain once it works, otherwise its link on the platform. */
    public static function publicUrl(array $c): string
    {
        $host = Domains::activeHost((int) $c['id']);
        return $host !== null ? 'https://' . $host . '/' : self::platformUrl($c);
    }

    /** The café's link on the platform (always works; leads to its own domain when it has one). */
    public static function platformUrl(array $c): string
    {
        return App::baseUrl() . '/' . $c['slug'];
    }

    public static function isExpired(array $c): bool
    {
        return !empty($c['expires_at']) && $c['expires_at'] < App::today();
    }

    /** Is the public menu reachable? Returns null when yes, or a reason. */
    public static function blockedReason(array $c): ?string
    {
        if ($c['status'] !== 'active') {
            return 'suspended';
        }
        if (self::isExpired($c)) {
            return 'expired';
        }
        if (!$c['published']) {
            return 'unpublished';
        }
        return null;
    }

    public static function uniqueSlug(string $base): string
    {
        $base = V::slug($base) ?: 'cafe';
        if (!V::validSlug($base)) {
            $base = 'cafe-' . $base;
            $base = substr(trim($base, '-'), 0, 36);
        }
        $slug = $base;
        $n = 2;
        while (Db::val('SELECT 1 FROM cafes WHERE slug = ?', [$slug]) || !V::validSlug($slug)) {
            $slug = substr($base, 0, 34) . '-' . $n++;
        }
        return $slug;
    }

    public static function create(array $data): int
    {
        $now = App::now();
        return Db::insert('cafes', [
            'slug' => $data['slug'], 'name_ar' => $data['name_ar'], 'name_en' => $data['name_en'],
            'status' => 'active', 'published' => 1,
            'expires_at' => $data['expires_at'], 'settings' => App::json($data['settings'] ?? self::defaultSettings()),
            'theme' => App::json($data['theme'] ?? ['preset' => Settings::get('default_theme')]),
            'notes' => $data['notes'] ?? '', 'created_at' => $now, 'updated_at' => $now,
        ]);
    }

    /** Deletes a cafe with its users, menu, media files and statistics. */
    public static function delete(int $cafeId): void
    {
        $dir = App::uploads((string) $cafeId);
        Db::tx(static function () use ($cafeId) {
            Db::exec('DELETE FROM stats_daily WHERE cafe_id = ?', [$cafeId]);
            Db::exec('DELETE FROM item_stats WHERE cafe_id = ?', [$cafeId]);
            Db::exec('DELETE FROM items WHERE cafe_id = ?', [$cafeId]);
            Db::exec('DELETE FROM cafes WHERE id = ?', [$cafeId]);
        });
        if (is_dir($dir)) {
            self::rmTree($dir);
        }
    }

    public static function rmTree(string $dir): void
    {
        if (!is_dir($dir)) {
            return;
        }
        $it = new RecursiveIteratorIterator(new RecursiveDirectoryIterator($dir, FilesystemIterator::SKIP_DOTS),
            RecursiveIteratorIterator::CHILD_FIRST);
        foreach ($it as $f) {
            $f->isDir() ? @rmdir($f->getPathname()) : @unlink($f->getPathname());
        }
        @rmdir($dir);
    }

    /** Copies the menu (categories, items, media, offers, theme, settings) of one cafe into another. */
    public static function copyMenu(int $fromId, int $toId): void
    {
        $mediaMap = [];
        foreach (Db::all('SELECT * FROM media WHERE cafe_id = ?', [$fromId]) as $m) {
            $src = App::uploads($m['dir']);
            $ver = (int) $m['ver'];
            $final = $src . '/1200.' . $ver . '.webp';
            if (!is_file($final)) {
                continue;
            }
            $orig = Images::origFile($src, $ver);
            $mask = $src . '/mask.' . $ver . '.png';
            $edit = App::decode($m['edit']);
            $edit['cutout'] = (bool) $m['cutout'];
            $edit['shape'] = $m['shape'];
            $new = Images::importFile($toId, $m['kind'], $final, $orig, $m['cutout'] && is_file($mask) ? $mask : null, $edit);
            $mediaMap[(int) $m['id']] = (int) $new['id'];
        }
        Db::tx(static function () use ($fromId, $toId, $mediaMap) {
            $now = App::now();
            $catMap = [];
            foreach (Db::all('SELECT * FROM categories WHERE cafe_id = ? ORDER BY sort, id', [$fromId]) as $c) {
                $old = (int) $c['id'];
                unset($c['id']);
                $c['cafe_id'] = $toId;
                $c['created_at'] = $c['updated_at'] = $now;
                $catMap[$old] = Db::insert('categories', $c);
            }
            $itemMap = [];
            $pairings = [];
            foreach (Db::all('SELECT * FROM items WHERE cafe_id = ? ORDER BY sort, id', [$fromId]) as $i) {
                $old = (int) $i['id'];
                unset($i['id']);
                $i['cafe_id'] = $toId;
                $i['category_id'] = $catMap[(int) $i['category_id']] ?? null;
                if (!$i['category_id']) {
                    continue;
                }
                $i['media_id'] = $i['media_id'] ? ($mediaMap[(int) $i['media_id']] ?? null) : null;
                $i['created_at'] = $i['updated_at'] = $now;
                $itemMap[$old] = Db::insert('items', $i);
                $d = App::decode($i['data']);
                if (!empty($d['pairing_id'])) {
                    $pairings[$itemMap[$old]] = (int) $d['pairing_id'];
                }
            }
            foreach ($pairings as $newId => $oldPair) {
                $row = Db::one('SELECT data FROM items WHERE id = ?', [$newId]);
                $d = App::decode($row['data']);
                $d['pairing_id'] = $itemMap[$oldPair] ?? null;
                Db::update('items', ['data' => App::json($d)], 'id = ?', [$newId]);
            }
            foreach (Db::all('SELECT * FROM offers WHERE cafe_id = ?', [$fromId]) as $o) {
                unset($o['id']);
                $o['cafe_id'] = $toId;
                $o['created_at'] = $o['updated_at'] = $now;
                Db::insert('offers', $o);
            }
            $from = Db::one('SELECT logo_media_id, cover_media_id FROM cafes WHERE id = ?', [$fromId]);
            Db::update('cafes', [
                'logo_media_id' => $from['logo_media_id'] ? ($mediaMap[(int) $from['logo_media_id']] ?? null) : null,
                'cover_media_id' => $from['cover_media_id'] ? ($mediaMap[(int) $from['cover_media_id']] ?? null) : null,
            ], 'id = ?', [$toId]);
        });
    }
}
