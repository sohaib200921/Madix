<?php
declare(strict_types=1);

/** Full backups (database + uploads) and single-cafe export/import packages. */
final class Backup
{
    public static function dir(): string
    {
        return App::storage('backups');
    }

    public static function list(): array
    {
        $out = [];
        foreach (glob(self::dir() . '/*.zip') ?: [] as $f) {
            $out[] = ['name' => basename($f), 'size' => filesize($f), 'created_at' => date('Y-m-d H:i:s', filemtime($f))];
        }
        usort($out, static fn ($a, $b) => strcmp($b['name'], $a['name']));
        return $out;
    }

    public static function create(): array
    {
        if (!class_exists('ZipArchive')) {
            throw new HttpError('امتداد ZIP غير مثبت على السيرفر', 500);
        }
        @set_time_limit(600);
        $name = 'backup-' . date('Ymd-His') . '.zip';
        $path = self::dir() . '/' . $name;
        $db = App::storage('tmp/backup-' . App::randomHex(4) . '.sqlite');
        Db::snapshot($db);
        $zip = new ZipArchive();
        if ($zip->open($path, ZipArchive::CREATE | ZipArchive::EXCL) !== true) {
            throw new HttpError('تعذّر إنشاء النسخة الاحتياطية', 500);
        }
        $zip->addFile($db, 'database.sqlite');
        $root = App::uploads();
        if (is_dir($root)) {
            $it = new RecursiveIteratorIterator(new RecursiveDirectoryIterator($root, FilesystemIterator::SKIP_DOTS));
            foreach ($it as $f) {
                if ($f->isFile() && $f->getFilename()[0] !== '.') {
                    $zip->addFile($f->getPathname(), 'uploads/' . substr($f->getPathname(), strlen($root) + 1));
                }
            }
        }
        $zip->addFromString('backup.json', App::json(['app' => 'cafe-menu', 'version' => APP_VERSION, 'created_at' => App::now()]));
        $zip->close();
        @unlink($db);
        self::prune(14);
        return ['name' => $name, 'size' => filesize($path)];
    }

    public static function prune(int $keep): void
    {
        $files = glob(self::dir() . '/backup-*.zip') ?: [];
        rsort($files);
        foreach (array_slice($files, $keep) as $f) {
            @unlink($f);
        }
    }

    public static function path(string $name): ?string
    {
        if (!preg_match('/^[a-z0-9\-]+\.zip$/', $name)) {
            return null;
        }
        $p = self::dir() . '/' . $name;
        return is_file($p) ? $p : null;
    }

    /** Package with the cafe's menu, settings, theme and images. */
    public static function exportCafe(int $cafeId): string
    {
        $cafe = Db::one('SELECT * FROM cafes WHERE id = ?', [$cafeId]);
        if (!$cafe) {
            throw new HttpError('الكافيه غير موجود', 404);
        }
        $data = [
            'format' => 'cafe-menu-export', 'version' => 1, 'exported_at' => App::now(),
            'cafe' => array_intersect_key($cafe, array_flip(['slug', 'name_ar', 'name_en', 'settings', 'theme', 'logo_media_id', 'cover_media_id'])),
            'categories' => Db::all('SELECT * FROM categories WHERE cafe_id = ? ORDER BY sort, id', [$cafeId]),
            'items' => Db::all('SELECT * FROM items WHERE cafe_id = ? ORDER BY sort, id', [$cafeId]),
            'offers' => Db::all('SELECT * FROM offers WHERE cafe_id = ?', [$cafeId]),
            'media' => Db::all('SELECT * FROM media WHERE cafe_id = ?', [$cafeId]),
        ];
        $path = App::storage('tmp/export-' . $cafe['slug'] . '-' . App::randomHex(4) . '.zip');
        $zip = new ZipArchive();
        $zip->open($path, ZipArchive::CREATE | ZipArchive::OVERWRITE);
        $zip->addFromString('cafe.json', App::json($data));
        foreach ($data['media'] as $m) {
            $dir = App::uploads($m['dir']);
            foreach (glob($dir . '/*.' . (int) $m['ver'] . '.*') ?: [] as $f) {
                $zip->addFile($f, 'media/' . $m['id'] . '/' . preg_replace('/\.\d+\./', '.', basename($f)));
            }
        }
        $zip->close();
        return $path;
    }

    /** Creates a new cafe from an export package. Returns the new cafe id. */
    public static function importCafe(string $zipPath, string $slug, array $names): int
    {
        $zip = new ZipArchive();
        if ($zip->open($zipPath) !== true) {
            throw new HttpError('ملف غير صالح', 422);
        }
        $json = $zip->getFromName('cafe.json');
        $data = $json ? json_decode($json, true) : null;
        if (!is_array($data) || ($data['format'] ?? '') !== 'cafe-menu-export') {
            $zip->close();
            throw new HttpError('هذا ليس ملف تصدير كافيه', 422);
        }
        $tmp = App::storage('tmp/import-' . App::randomHex(6));
        mkdir($tmp, 0775, true);
        $cafeId = 0;
        try {
            for ($i = 0; $i < $zip->numFiles; $i++) {
                $n = (string) $zip->getNameIndex($i);
                if (preg_match('~^media/(\d+)/(1200|orig|mask)\.(webp|jpg|png)$~', $n, $mm)) {
                    @mkdir($tmp . '/' . $mm[1], 0775, true);
                    file_put_contents($tmp . '/' . $mm[1] . '/' . $mm[2] . '.' . $mm[3], (string) $zip->getFromIndex($i));
                }
            }
            $zip->close();
            $src = (array) ($data['cafe'] ?? []);
            $cafeId = Cafe::create([
                'slug' => $slug, 'name_ar' => ($names['name_ar'] ?? '') ?: V::str($src['name_ar'] ?? '', 80),
                'name_en' => ($names['name_en'] ?? '') ?: V::str($src['name_en'] ?? '', 80), 'custom_domain' => null,
                'expires_at' => $names['expires_at'] ?? null,
            ]);
            self::importInto($cafeId, $data, $tmp, true);
            return $cafeId;
        } catch (Throwable $e) {
            if ($cafeId) {
                Cafe::delete($cafeId);
            }
            throw $e;
        } finally {
            Cafe::rmTree($tmp);
        }
    }

    /**
     * Adds the menu of an export document to an existing cafe.
     * $mediaDir holds one folder per exported media id with 1200.webp, orig.jpg (or orig.png) and mask.png.
     */
    public static function importInto(int $cafeId, array $data, string $mediaDir, bool $withLook, array $settingsOverride = []): void
    {
        $src = (array) ($data['cafe'] ?? []);
        $mediaMap = [];
        foreach ((array) ($data['media'] ?? []) as $m) {
            $d = $mediaDir . '/' . (int) ($m['id'] ?? 0);
            if (!is_file($d . '/1200.webp')) {
                continue;
            }
            $edit = App::decode(is_string($m['edit'] ?? null) ? $m['edit'] : App::json($m['edit'] ?? []));
            $edit['cutout'] = !empty($m['cutout']);
            $edit['shape'] = (string) ($m['shape'] ?? 'square');
            $new = Images::importFile($cafeId, V::enum($m['kind'] ?? 'item', ['item', 'logo', 'cover'], 'item'),
                $d . '/1200.webp', is_file($d . '/orig.png') ? $d . '/orig.png' : (is_file($d . '/orig.jpg') ? $d . '/orig.jpg' : null),
                is_file($d . '/mask.png') ? $d . '/mask.png' : null, $edit);
            $mediaMap[(int) $m['id']] = (int) $new['id'];
        }
        $asArray = static fn ($v): array => is_array($v) ? $v : App::decode(is_string($v) ? $v : '{}');
        Db::tx(static function () use ($data, $cafeId, $mediaMap, $src, $withLook, $settingsOverride, $asArray) {
            $now = App::now();
            $catMap = [];
            $base = (int) Db::val('SELECT COALESCE(MAX(sort), 0) FROM categories WHERE cafe_id = ?', [$cafeId]);
            foreach ((array) ($data['categories'] ?? []) as $n => $c) {
                $catMap[(int) $c['id']] = Db::insert('categories', [
                    'cafe_id' => $cafeId, 'name_ar' => V::str($c['name_ar'] ?? '', 60), 'name_en' => V::str($c['name_en'] ?? '', 60),
                    'desc_ar' => V::str($c['desc_ar'] ?? '', 200), 'desc_en' => V::str($c['desc_en'] ?? '', 200),
                    'icon' => V::str($c['icon'] ?? '', 30), 'sort' => $base + (int) ($c['sort'] ?? $n + 1),
                    'visible' => !array_key_exists('visible', $c) || !empty($c['visible']) ? 1 : 0, 'created_at' => $now, 'updated_at' => $now,
                ]);
            }
            $itemMap = [];
            $pairs = [];
            foreach ((array) ($data['items'] ?? []) as $n => $it) {
                $cid = $catMap[(int) ($it['category_id'] ?? 0)] ?? null;
                if (!$cid) {
                    continue;
                }
                $d = $asArray($it['data'] ?? []);
                $pair = (int) ($d['pairing_id'] ?? 0);
                $d['pairing_id'] = null;
                $flag = static fn (string $k): int => !array_key_exists($k, $it) || !empty($it[$k]) ? 1 : 0;
                $newId = Db::insert('items', [
                    'cafe_id' => $cafeId, 'category_id' => $cid, 'name_ar' => V::str($it['name_ar'] ?? '', 80),
                    'name_en' => V::str($it['name_en'] ?? '', 80), 'desc_ar' => V::text($it['desc_ar'] ?? '', 600),
                    'desc_en' => V::text($it['desc_en'] ?? '', 600), 'price' => V::money($it['price'] ?? null),
                    'old_price' => V::money($it['old_price'] ?? null), 'data' => App::json(Cafe::cleanItemData($d, $cafeId)),
                    'media_id' => !empty($it['media_id']) ? ($mediaMap[(int) $it['media_id']] ?? null) : null,
                    'sort' => (int) ($it['sort'] ?? $n + 1), 'visible' => $flag('visible'),
                    'available' => $flag('available'), 'featured' => $flag('featured'),
                    'created_at' => $now, 'updated_at' => $now,
                ]);
                $itemMap[(int) $it['id']] = $newId;
                if ($pair) {
                    $pairs[$newId] = $pair;
                }
            }
            foreach ($pairs as $newId => $old) {
                if (isset($itemMap[$old])) {
                    $row = Db::one('SELECT data FROM items WHERE id = ?', [$newId]);
                    $d = App::decode($row['data']);
                    $d['pairing_id'] = $itemMap[$old];
                    Db::update('items', ['data' => App::json($d)], 'id = ?', [$newId]);
                }
            }
            foreach ((array) ($data['offers'] ?? []) as $o) {
                Db::insert('offers', [
                    'cafe_id' => $cafeId, 'text_ar' => V::str($o['text_ar'] ?? '', 160), 'text_en' => V::str($o['text_en'] ?? '', 160),
                    'starts_at' => V::date($o['starts_at'] ?? null), 'ends_at' => V::date($o['ends_at'] ?? null),
                    'visible' => !array_key_exists('visible', $o) || !empty($o['visible']) ? 1 : 0, 'sort' => (int) ($o['sort'] ?? 0),
                    'created_at' => $now, 'updated_at' => $now,
                ]);
            }
            $row = [];
            foreach (['logo_media_id', 'cover_media_id'] as $k) {
                if (!empty($src[$k]) && isset($mediaMap[(int) $src[$k]])) {
                    $row[$k] = $mediaMap[(int) $src[$k]];
                }
            }
            if ($withLook) {
                $cafe = Db::one('SELECT settings FROM cafes WHERE id = ?', [$cafeId]);
                $settings = Cafe::cleanSettings($asArray($src['settings'] ?? []), App::decode($cafe['settings']));
                if ($settingsOverride) {
                    $settings = Cafe::cleanSettings($settingsOverride, $settings);
                }
                $row['settings'] = App::json($settings);
                $row['theme'] = App::json(Themes::sanitizeForSave($asArray($src['theme'] ?? [])));
            }
            $row['updated_at'] = $now;
            Db::update('cafes', $row, 'id = ?', [$cafeId]);
        });
    }

    /** Ready-made menus in app/templates/{name}/ (template.json + media/{id}/...). */
    public static function templates(): array
    {
        $out = [];
        foreach (glob(APP_ROOT . '/app/templates/*/template.json') ?: [] as $f) {
            $d = json_decode((string) file_get_contents($f), true);
            if (is_array($d)) {
                $out[basename(dirname($f))] = ['name_ar' => (string) ($d['title_ar'] ?? basename(dirname($f))),
                    'name_en' => (string) ($d['title_en'] ?? basename(dirname($f))), 'items' => count((array) ($d['items'] ?? []))];
            }
        }
        return $out;
    }

    public static function applyTemplate(int $cafeId, string $name, array $settingsOverride = []): void
    {
        if (!preg_match('/^[a-z0-9\-]+$/', $name)) {
            throw new HttpError('قالب غير معروف', 422);
        }
        $dir = APP_ROOT . '/app/templates/' . $name;
        $data = is_file($dir . '/template.json') ? json_decode((string) file_get_contents($dir . '/template.json'), true) : null;
        if (!is_array($data)) {
            throw new HttpError('قالب غير معروف', 422);
        }
        self::importInto($cafeId, $data, $dir . '/media', true, $settingsOverride);
    }
}
