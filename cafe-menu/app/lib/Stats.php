<?php
declare(strict_types=1);

final class Stats
{
    /** Counts one public menu view (bots and logged-in previews are skipped). */
    public static function hit(int $cafeId, bool $fromQr): void
    {
        if (Http::isBot() || Auth::hasSessionCookie()) {
            return;
        }
        $day = App::today();
        $cookie = 'cmv' . $cafeId;
        $newVisitor = ($_COOKIE[$cookie] ?? '') !== $day;
        if ($newVisitor && !headers_sent()) {
            setcookie($cookie, $day, ['expires' => strtotime('tomorrow') + 3600, 'path' => '/',
                'secure' => Http::isHttps(), 'httponly' => true, 'samesite' => 'Lax']);
        }
        try {
            Db::exec('INSERT INTO stats_daily(cafe_id, day, views, visitors, mobile, qr) VALUES(?, ?, 1, ?, ?, ?)
                      ON CONFLICT(cafe_id, day) DO UPDATE SET views = views + 1, visitors = visitors + excluded.visitors,
                      mobile = mobile + excluded.mobile, qr = qr + excluded.qr',
                [$cafeId, $day, $newVisitor ? 1 : 0, Http::isMobileUa() ? 1 : 0, $fromQr ? 1 : 0]);
        } catch (Throwable $e) {
            App::log('stats: ' . $e->getMessage());
        }
    }

    public static function itemView(int $itemId): void
    {
        if (Http::isBot()) {
            return;
        }
        $row = Db::one('SELECT i.cafe_id FROM items i JOIN cafes c ON c.id = i.cafe_id WHERE i.id = ? AND c.status = ?', [$itemId, 'active']);
        if (!$row) {
            return;
        }
        Db::exec('INSERT INTO item_stats(cafe_id, item_id, day, views) VALUES(?, ?, ?, 1)
                  ON CONFLICT(item_id, day) DO UPDATE SET views = views + 1', [(int) $row['cafe_id'], $itemId, App::today()]);
    }

    public static function forCafe(int $cafeId, int $days): array
    {
        $days = max(7, min(365, $days));
        $since = date('Y-m-d', strtotime('-' . ($days - 1) . ' days'));
        $rows = [];
        foreach (Db::all('SELECT * FROM stats_daily WHERE cafe_id = ? AND day >= ? ORDER BY day', [$cafeId, $since]) as $r) {
            $rows[$r['day']] = $r;
        }
        $series = [];
        $tot = ['views' => 0, 'visitors' => 0, 'mobile' => 0, 'qr' => 0];
        for ($i = $days - 1; $i >= 0; $i--) {
            $d = date('Y-m-d', strtotime('-' . $i . ' days'));
            $r = $rows[$d] ?? ['views' => 0, 'visitors' => 0, 'mobile' => 0, 'qr' => 0];
            $series[] = ['day' => $d, 'views' => (int) $r['views'], 'visitors' => (int) $r['visitors']];
            foreach ($tot as $k => $_) {
                $tot[$k] += (int) $r[$k];
            }
        }
        $top = Db::all('SELECT s.item_id, SUM(s.views) views, i.name_ar, i.name_en FROM item_stats s
                        JOIN items i ON i.id = s.item_id WHERE s.cafe_id = ? AND s.day >= ?
                        GROUP BY s.item_id ORDER BY views DESC LIMIT 10', [$cafeId, $since]);
        return ['days' => $days, 'series' => $series, 'totals' => $tot,
            'top' => array_map(static fn ($t) => ['id' => (int) $t['item_id'], 'name_ar' => $t['name_ar'],
                'name_en' => $t['name_en'], 'views' => (int) $t['views']], $top)];
    }
}
