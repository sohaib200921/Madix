<?php
declare(strict_types=1);

/** Builds the public menu document (only visible, published data). */
final class Menu
{
    public static function data(array $cafe): array
    {
        $id = (int) $cafe['id'];
        $s = Cafe::settings($cafe);
        $media = Cafe::mediaMap($id);
        $cats = Db::all('SELECT * FROM categories WHERE cafe_id = ? AND visible = 1 ORDER BY sort, id', [$id]);
        $catIds = [];
        foreach ($cats as $c) {
            $catIds[(int) $c['id']] = true;
        }
        $rows = [];
        foreach (Db::all('SELECT * FROM items WHERE cafe_id = ? AND visible = 1 ORDER BY sort, id', [$id]) as $i) {
            if (isset($catIds[(int) $i['category_id']])) {
                $rows[(int) $i['id']] = $i;
            }
        }
        $items = [];
        $counts = [];
        foreach ($rows as $i) {
            $d = App::decode($i['data']);
            $pair = (int) ($d['pairing_id'] ?? 0);
            $m = $i['media_id'] ? ($media[(int) $i['media_id']] ?? null) : null;
            $counts[(int) $i['category_id']] = ($counts[(int) $i['category_id']] ?? 0) + 1;
            $items[] = [
                'id' => (int) $i['id'], 'cat' => (int) $i['category_id'],
                'name' => ['ar' => $i['name_ar'], 'en' => $i['name_en']],
                'desc' => ['ar' => $i['desc_ar'], 'en' => $i['desc_en']],
                'price' => $i['price'] !== null ? (float) $i['price'] : null,
                'old_price' => $i['old_price'] !== null ? (float) $i['old_price'] : null,
                'sizes' => array_map(static fn ($z) => ['id' => $z['id'], 'name' => ['ar' => $z['name_ar'], 'en' => $z['name_en']],
                    'price' => (float) $z['price']], $d['sizes'] ?? []),
                'options' => array_map(static fn ($g) => ['id' => $g['id'], 'name' => ['ar' => $g['name_ar'], 'en' => $g['name_en']],
                    'multi' => (bool) $g['multi'], 'choices' => array_map(static fn ($c) => ['id' => $c['id'],
                        'name' => ['ar' => $c['name_ar'], 'en' => $c['name_en']], 'price' => (float) $c['price']], $g['choices'])],
                    $d['options'] ?? []),
                'ingredients' => ['ar' => $d['ingredients_ar'] ?? [], 'en' => $d['ingredients_en'] ?? []],
                'notes' => $d['notes'] ?? [],
                'allergens' => $d['allergens'] ?? [], 'tags' => $d['tags'] ?? [],
                'calories' => $d['calories'] ?? null, 'caffeine' => $d['caffeine'] ?? null, 'prep' => $d['prep'] ?? null,
                'pairing' => ($pair && isset($rows[$pair])) ? $pair : null,
                'img' => $m ? [
                    'sm' => Images::url($m, 320), 'md' => Images::url($m, 640), 'lg' => Images::url($m, 1200),
                    'cutout' => (bool) $m['cutout'], 'shape' => $m['shape'], 'w' => (int) $m['width'], 'h' => (int) $m['height'],
                    'shadow' => (bool) (App::decode($m['edit'])['shadow'] ?? true),
                ] : null,
                'available' => (bool) $i['available'], 'table' => (bool) $i['featured'],
            ];
        }
        $categories = [];
        foreach ($cats as $c) {
            if (empty($counts[(int) $c['id']])) {
                continue;
            }
            $categories[] = ['id' => (int) $c['id'], 'name' => ['ar' => $c['name_ar'], 'en' => $c['name_en']],
                'desc' => ['ar' => $c['desc_ar'], 'en' => $c['desc_en']], 'icon' => $c['icon']];
        }
        $today = self::localToday($s['timezone']);
        $offers = [];
        foreach (Db::all('SELECT * FROM offers WHERE cafe_id = ? AND visible = 1 ORDER BY sort, id', [$id]) as $o) {
            if (($o['starts_at'] && $o['starts_at'] > $today) || ($o['ends_at'] && $o['ends_at'] < $today)) {
                continue;
            }
            $offers[] = ['id' => (int) $o['id'], 'text' => ['ar' => $o['text_ar'], 'en' => $o['text_en']]];
        }
        $logo = $cafe['logo_media_id'] ? ($media[(int) $cafe['logo_media_id']] ?? null) : null;
        $cover = $cafe['cover_media_id'] ? ($media[(int) $cafe['cover_media_id']] ?? null) : null;
        $wifi = ($s['wifi']['name'] ?? '') !== '' ? $s['wifi'] : null;
        return [
            'cafe' => [
                'id' => $id, 'slug' => $cafe['slug'],
                'name' => ['ar' => $cafe['name_ar'], 'en' => $cafe['name_en']],
                'tagline' => ['ar' => $s['tagline_ar'], 'en' => $s['tagline_en']],
                'about' => ['ar' => $s['about_ar'], 'en' => $s['about_en']],
                'address' => ['ar' => $s['address_ar'], 'en' => $s['address_en']],
                'map_url' => $s['map_url'], 'contact' => array_filter($s['contact'], static fn ($v) => $v !== ''),
                'hours' => $s['hours'], 'timezone' => $s['timezone'], 'wifi' => $wifi,
                'logo' => $logo ? ['sm' => Images::url($logo, 320), 'md' => Images::url($logo, 640), 'cutout' => (bool) $logo['cutout'],
                    'shape' => $logo['shape'], 'w' => (int) $logo['width'], 'h' => (int) $logo['height'],
                    'alpha' => (bool) (App::decode($logo['edit'])['alpha'] ?? ($logo['cutout'] || $logo['shape'] === 'circle'))] : null,
                'brand' => $s['brand'],
                'cover' => $cover ? ['md' => Images::url($cover, 640), 'lg' => Images::url($cover, 1200)] : null,
            ],
            'languages' => $s['languages'], 'default_lang' => $s['default_lang'],
            'currency' => $s['currency'], 'features' => $s['features'], 'cta' => $s['cta'],
            'order_phone' => $s['order_phone'] ?: ($s['contact']['whatsapp'] ?: $s['contact']['phone']),
            'tables' => (int) $s['tables'],
            'theme' => Cafe::theme($cafe),
            'categories' => $categories, 'items' => $items, 'offers' => $offers,
        ];
    }

    public static function localToday(string $tz): string
    {
        try {
            return (new DateTimeImmutable('now', new DateTimeZone($tz)))->format('Y-m-d');
        } catch (Throwable $e) {
            return App::today();
        }
    }

    /** Name in the requested language, falling back to the other one. */
    public static function pick(array $pair, string $lang): string
    {
        $other = $lang === 'ar' ? 'en' : 'ar';
        return (string) (($pair[$lang] ?? '') !== '' ? $pair[$lang] : ($pair[$other] ?? ''));
    }
}
