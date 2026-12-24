<?php
declare(strict_types=1);

/*
 * Local test data for the 2.8.0 pages of the first network (galaxy-net): internet lines, link quality, device logins,
 * bills, commissions, safe network, network paths, follow-up centre. Times are relative to now, so run it again to refresh.
 * Development only: it replaces the rows of these tables. Run after dev/seed.php.
 *   php dev/seed-fleet.php /srv/madix
 */

if (PHP_SAPI !== 'cli' || !is_dir(getenv('MADIX_STATE') ?: '/srv/madix-dev')) {
    fwrite(STDERR, "local development server only\n");
    exit(1);
}
$root = $argv[1] ?? '/srv/madix';
require $root . '/app/bootstrap.php';

use App\Core\DB;
use App\Core\Platform;
use App\Core\Tenant;

Platform::boot();
mt_srand(20261224);
$t = DB::row("SELECT * FROM tenants WHERE slug = 'galaxy-net'") ?: exit("run dev/seed.php first\n");

// الميزات التي تُفعَّل تدريجياً تعمل على كل الشبكات محلياً
if ((string) DB::value("SELECT stage FROM release_events ORDER BY id DESC LIMIT 1") !== 'all') {
    DB::insert('release_events', ['version' => APP_VERSION, 'stage' => 'all', 'networks' => '[]', 'reason' => 'local', 'created_at' => date('Y-m-d H:i:s')]);
}

$pdo = Tenant::pdo($t);
$now = time();
$at = static fn (int $ago): string => date('Y-m-d H:i:s', $now - $ago);
$day = static fn (int $days): string => date('Y-m-d', strtotime(($days >= 0 ? '+' : '') . $days . ' days', $now));

/** إدخال صفوف كثيرة دفعة واحدة */
$fill = static function (string $table, array $rows) use ($pdo): void {
    foreach (array_chunk($rows, 400) as $chunk) {
        $cols = array_keys($chunk[0]);
        $marks = '(' . implode(',', array_fill(0, count($cols), '?')) . ')';
        $pdo->prepare("INSERT INTO $table (`" . implode('`,`', $cols) . '`) VALUES ' . implode(',', array_fill(0, count($chunk), $marks)))
            ->execute(array_merge(...array_map('array_values', $chunk)));
    }
};
$clear = static function (string ...$tables) use ($pdo): void {
    foreach ($tables as $x) {
        $pdo->exec("DELETE FROM $x");
        $pdo->exec("ALTER TABLE $x AUTO_INCREMENT = 1");
    }
};
$set = static function (array $values) use ($pdo, $at): void {
    foreach ($values as $k => $v) {
        $pdo->prepare('REPLACE INTO settings (`key`, `value`, updated_at) VALUES (?, ?, ?)')->execute([$k, (string) $v, $at(0)]);
    }
};
/** حمل يومي: منخفض فجراً وذروته مساءً */
$load = static fn (int $time): float => 0.28 + 0.72 * max(0, sin((((int) date('G', $time) * 60 + (int) date('i', $time)) / 1440 - 0.32) * M_PI * 1.28)) ** 1.4;

$routers = $pdo->query('SELECT id FROM routers ORDER BY id')->fetchAll(PDO::FETCH_COLUMN);
$owner = (int) $pdo->query('SELECT id FROM employees WHERE is_owner = 1 ORDER BY id LIMIT 1')->fetchColumn();

// قراءات الأجهزة لآخر ساعة وربع: لوحة التحكم ومسارات الشبكة تقرآنها حية
$pdo->prepare('DELETE FROM router_metrics WHERE created_at > ?')->execute([$at(4500)]);
$rows = [];
foreach ($pdo->query('SELECT id, status, rx_bps, tx_bps, active_hotspot, active_ppp, cpu_load FROM routers')->fetchAll(PDO::FETCH_ASSOC) as $r) {
    $on = $r['status'] === 'online';
    $rx = (int) $r['rx_bps'] ?: 40_000_000 * (int) $r['id'];
    $tx = (int) $r['tx_bps'] ?: 7_000_000 * (int) $r['id'];
    for ($s = 4500; $s >= 0; $s -= 60) {
        $live = $on || $s > 2700;
        $wave = 0.85 + 0.15 * sin($s / 420 + (int) $r['id']);
        $rows[] = ['router_id' => $r['id'], 'created_at' => $at($s), 'online' => $live ? 1 : 0, 'cpu_load' => $live ? max(4, (int) $r['cpu_load'] + mt_rand(-4, 4)) : null,
            'memory_used_pct' => $live ? 41 : null, 'active_hotspot' => $live ? max(0, (int) ((int) $r['active_hotspot'] * $wave)) : 0,
            'active_ppp' => $live ? (int) $r['active_ppp'] : 0, 'rx_bps' => $live ? (int) ($rx * $wave) : 0, 'tx_bps' => $live ? (int) ($tx * $wave) : 0];
    }
    $pdo->prepare('UPDATE routers SET rx_bps = ?, tx_bps = ?, last_seen_at = ?, status_changed_at = ? WHERE id = ?')
        ->execute([$on ? $rx : 0, $on ? $tx : 0, $on ? $at(20) : $at(2700), $on ? $at(86400 * 9) : $at(2700), $r['id']]);
}
$fill('router_metrics', $rows);

// خطوط الإنترنت: يعمل، ضعيف، يعمل بحصة، منقطع، موقوف
$clear('internet_lines', 'line_samples', 'line_usage');
$lines = [
    ['فايبر المركز', 'شركة الاتصالات', 1, 'ether1', '10.0.0.1', '1.1.1.1', 1, 500, 250, 1800, null, 1, 1, 'up', 86400 * 6, 1, 318_000_000, 42_000_000, 8.4, 0],
    ['فايبر احتياطي', 'مدى', 1, 'ether2', '10.0.1.1', '9.9.9.9', 2, 200, 100, 900, null, 1, 1, 'degraded', 2100, 1, 61_000_000, 9_400_000, 164.2, 6.5],
    ['خط تل الهوى', 'شركة الاتصالات', 2, 'pppoe-out1', null, '8.8.8.8', 1, 300, 60, 1100, 60000, 0, 1, 'up', 86400 * 21, 1, 214_000_000, 31_000_000, 12.9, 0],
    ['وصلة النصيرات', null, 4, 'sfp1', '10.0.4.1', '208.67.222.222', 1, 150, 50, 650, null, 0, 1, 'down', 2700, 0, 0, 0, null, 100],
    ['خط التجارب', 'مدى', 5, 'ether3', null, '8.8.4.4', 3, null, null, null, null, 0, 0, null, null, null, null, null, null, null],
];
foreach ($lines as $i => [$name, $provider, $router, $iface, $gw, $ip, $prio, $down, $up, $cost, $quota, $fail, $active, $state, $since, $run, $rx, $tx, $rtt, $loss]) {
    $fill('internet_lines', [['router_id' => $router, 'name' => $name, 'provider' => $provider, 'interface' => $iface, 'gateway' => $gw, 'check_ip' => $ip,
        'priority' => $prio, 'down_mbps' => $down, 'up_mbps' => $up, 'monthly_cost' => $cost, 'quota_gb' => $quota, 'failover' => $fail, 'is_active' => $active,
        'state' => $state, 'state_changed_at' => $since ? $at($since) : null, 'running' => $run, 'rx_bps' => $rx, 'tx_bps' => $tx, 'rtt' => $rtt, 'loss' => $loss,
        'last_checked_at' => $active ? $at($state === 'down' ? 40 : 25) : null, 'last_error' => $state === 'down' ? 'تعذّر الاتصال بالجهاز.' : null,
        'applied_at' => $fail ? $at(86400 * 3) : null, 'created_by' => $owner, 'created_at' => $at(86400 * 60), 'updated_at' => $at(3600)]]);
    if (!$active) {
        continue;
    }
    $id = $i + 1;
    $samples = [];
    $peak = max(1, (int) $rx ?: 96_000_000);
    foreach ([[30 * 86400, 86400, 1800], [86400, 0, 300]] as [$from, $to, $step]) {
        for ($s = $from; $s > $to; $s -= $step) {
            $dead = ($state === 'down' && $s <= 2700) || ($id === 2 && $s > 40000 && $s < 47000);
            $weak = $state === 'degraded' && $s <= 2100;
            $l = $load($now - $s) * (0.9 + mt_rand(0, 20) / 100);
            $samples[] = ['line_id' => $id, 'created_at' => $at($s), 'rx_bps' => $dead ? 0 : (int) ($peak * $l), 'tx_bps' => $dead ? 0 : (int) ($peak * $l * 0.14),
                'rtt' => $dead ? null : round(($weak ? 150 : 7 + $id * 2) + mt_rand(0, 60) / 10, 2), 'loss' => $dead ? 100 : ($weak ? 6.5 : (mt_rand(0, 40) === 0 ? 2.5 : 0)),
                'state' => $dead ? 'down' : ($weak ? 'degraded' : 'up')];
        }
    }
    $fill('line_samples', $samples);
    $usage = [];
    for ($d = 34; $d >= 0; $d--) {
        $share = $d === 0 ? ((int) date('G') + 1) / 24 : 1;
        $bytes = $peak / 8 * 86400 * 0.42 * (0.85 + mt_rand(0, 30) / 100) * $share;
        $usage[] = ['line_id' => $id, 'day' => $day(-$d), 'rx_bytes' => (int) $bytes, 'tx_bytes' => (int) ($bytes * 0.13)];
    }
    $fill('line_usage', $usage);
}
$set(['lines.alerts' => 1, 'lines.sms' => 0]);

// جودة الروابط: جيد لاسلكي، متراجع، فايبر، لم يُقرأ
$clear('link_monitors', 'link_samples');
$links = [
    ['المركز ← تل الهوى', 2, 1, '10.77.1.2', 'wlan1', '64:D1:54:0A:11:02', 'good', 86400 * 4, null, -61, 34, 92, '270Mbps-40MHz/2S/SGI', 2.1, 0],
    ['المركز ← النصر', 3, 1, '10.77.1.3', 'wlan2', '64:D1:54:0A:11:03', 'degraded', 5400, 'الإشارة -81 dBm، الفقد 9%', -81, 13, 58, '65Mbps-20MHz/1S', 41.6, 9],
    ['فايبر تل الهوى ← النصيرات', 4, 2, '10.77.2.4', null, null, 'good', 86400 * 12, null, null, null, null, null, 1.2, 0],
    ['وصلة جديدة', null, 5, '10.77.5.9', null, null, 'unknown', null, null, null, null, null, null, null, null],
];
foreach ($links as $i => [$name, $site, $router, $ip, $iface, $mac, $state, $since, $why, $signal, $snr, $ccq, $rate, $rtt, $loss]) {
    $fill('link_monitors', [['name' => $name, 'site_id' => $site, 'router_id' => $router, 'address' => $ip, 'interface' => $iface, 'remote_mac' => $mac, 'state' => $state,
        'state_changed_at' => $since ? $at($since) : null, 'reasons' => $why, 'last_checked_at' => $rtt !== null ? $at(70) : null, 'last_signal' => $signal, 'last_snr' => $snr,
        'last_ccq' => $ccq, 'last_rate' => $rate, 'last_rtt' => $rtt, 'last_loss' => $loss, 'created_at' => $at(86400 * 30), 'updated_at' => $at(3600)]]);
    if ($rtt === null) {
        continue;
    }
    $samples = [];
    foreach ([[7 * 86400, 86400, 1200], [86400, 0, 300]] as [$from, $to, $step]) {
        for ($s = $from; $s > $to; $s -= $step) {
            $bad = $state === 'degraded' && $s <= 5400;
            $samples[] = ['monitor_id' => $i + 1, 'created_at' => $at($s), 'signal' => $signal === null ? null : ($bad ? $signal : -62 - $i * 6) + mt_rand(-2, 2),
                'snr' => $snr, 'ccq' => $ccq, 'rtt' => round(($bad ? $rtt : 2 + $i) + mt_rand(0, 14) / 10, 2), 'rtt_max' => round(($bad ? $rtt * 2 : 6 + $i) + mt_rand(0, 40) / 10, 2),
                'loss' => $bad ? 6 + mt_rand(0, 6) : 0, 'bad' => $bad ? 1 : 0];
        }
    }
    $fill('link_samples', $samples);
}

// الدخول إلى الأجهزة: عناوين داخلية وعناوين مخصّصة للأمثلة (RFC 5737)
$clear('router_logins', 'login_known');
$fill('login_known', [
    ['address' => '10.77.0.2', 'note' => 'مكتب الإدارة', 'created_by' => $owner, 'created_at' => $at(86400 * 40)],
    ['address' => '192.0.2.0/24', 'note' => 'شبكة الفرع', 'created_by' => $owner, 'created_at' => $at(86400 * 12)],
]);
$logins = [[600, 1, 'admin', '10.77.0.2', 'winbox', 1, 0, 1], [3900, 2, 'admin', '203.0.113.45', 'ssh', 0, 0, 37], [7300, 3, 'support', '198.51.100.17', 'winbox', 1, 1, 1],
    [12000, 1, 'madix', '10.77.0.2', 'api', 1, 0, 1], [30000, 5, 'root', '203.0.113.99', 'telnet', 0, 0, 212]];
for ($k = 0; $k < 34; $k++) {
    $logins[] = [90000 + $k * 14300, $routers[$k % count($routers)], $k % 5 === 0 ? 'support' : 'admin', $k % 7 === 0 ? '192.0.2.' . (10 + $k) : '10.77.0.2', ['winbox', 'web', 'ssh'][$k % 3], 1, 0, 1];
}
usort($logins, static fn ($a, $b) => $b[0] <=> $a[0]);
$fill('router_logins', array_map(static fn ($l) => ['router_id' => $l[1], 'created_at' => $at($l[0]), 'user' => $l[2], 'address' => $l[3], 'via' => $l[4], 'ok' => $l[5], 'strange' => $l[6], 'attempts' => $l[7]], $logins));
$set(['login_watch.enabled' => 1, 'login_watch.fail_limit' => 5, 'login_watch.sms' => 0]);

// الفواتير والعقود: متأخرة، قريبة، مدفوعة، عقد قارب على الانتهاء، موقوفة
$clear('recurring_bills');
$month = date('Y-m');
$dom = (int) date('j');
$bill = static fn (array $b): array => $b + ['site_id' => null, 'starts_on' => date('Y-m-01', strtotime('-7 months')), 'auto_add' => 0, 'remind_days' => 3, 'party' => null, 'phone' => null,
    'ends_on' => null, 'expiry_days' => 30, 'notes' => null, 'is_active' => 1, 'paid_month' => null, 'created_by' => $owner, 'created_at' => $at(86400 * 200), 'updated_at' => $at(86400)];
foreach ([
    ['name' => 'إيجار موقع البرج الرئيسي', 'category' => 'rent', 'amount' => 1200, 'due_day' => max(1, $dom - 3), 'site_id' => 1, 'party' => 'مالك المبنى', 'phone' => '0590000001', 'ends_on' => $day(18)],
    ['name' => 'اشتراك فايبر المركز', 'category' => 'provider', 'amount' => 1800, 'due_day' => min(28, $dom + 2), 'party' => 'شركة الاتصالات', 'auto_add' => 1],
    ['name' => 'رواتب الفنيين', 'category' => 'salaries', 'amount' => 5400, 'due_day' => 1, 'paid_month' => $month],
    ['name' => 'سولار المولدات', 'category' => 'fuel', 'amount' => 760.5, 'due_day' => 28, 'site_id' => 3],
    ['name' => 'صيانة دورية للبطاريات', 'category' => 'batteries', 'amount' => 350, 'due_day' => 15, 'is_active' => 0],
] as $b) {
    $fill('recurring_bills', [$bill($b)]);
}

// العمولات والأهداف
$clear('commission_settlements');
foreach ([1 => 0.1, 2 => 0.3, 3 => 1.5, 4 => 5] as $id => $v) {
    $pdo->prepare('UPDATE categories SET commission = ? WHERE id = ?')->execute([$v, $id]);
}
foreach ([1 => [60, 0], 2 => [400, 0], 3 => [null, 0], 4 => [null, 1]] as $id => [$target, $off]) {
    $pdo->prepare('UPDATE distributors SET target_cards = ?, commission_off = ? WHERE id = ?')->execute([$target, $off, $id]);
}
$set(['commission.target' => 150, 'commission.bonus' => 50]);
$prev = date('Y-m', strtotime('first day of last month'));
$fill('commission_settlements', [['distributor_id' => 1, 'month' => $prev, 'cards' => 84, 'commission' => 62.4, 'bonus' => 50, 'amount' => 112.4, 'created_by' => $owner, 'created_at' => $at(86400 * 4)]]);

// الشبكة الآمنة
$clear('router_filters');
$fill('router_filters', [
    ['router_id' => 1, 'enabled' => 1, 'dirty' => 0, 'applied_at' => $at(86400 * 2), 'apply_error' => null, 'warning' => null, 'checked_at' => $at(300), 'redirected' => 1_284_930, 'listed' => 214],
    ['router_id' => 2, 'enabled' => 1, 'dirty' => 1, 'applied_at' => null, 'apply_error' => 'تعذّر الاتصال بالجهاز.', 'warning' => null, 'checked_at' => $at(700), 'redirected' => null, 'listed' => null],
    ['router_id' => 5, 'enabled' => 0, 'dirty' => 0, 'applied_at' => null, 'apply_error' => null, 'warning' => null, 'checked_at' => null, 'redirected' => null, 'listed' => null],
]);
$set(['filter.provider' => 'cloudflare', 'filter.scope' => 'network', 'filter.gambling' => 1, 'filter.block' => "example.com\nexample.net", 'filter.force' => 0]);

// مسارات الشبكة: المركز مصدر التغذية، والأبراج تتغذى منه بالتتابع
$clear('metro_profiles', 'site_links');
$fill('site_links', [
    ['site_a' => 1, 'site_b' => 2, 'type' => 'wireless', 'capacity' => '500 Mbps', 'label' => 'المركز - تل الهوى', 'created_at' => $at(86400 * 90)],
    ['site_a' => 1, 'site_b' => 3, 'type' => 'wireless', 'capacity' => '300 Mbps', 'label' => 'المركز - النصر', 'created_at' => $at(86400 * 90)],
    ['site_a' => 2, 'site_b' => 4, 'type' => 'fiber', 'capacity' => '1 Gbps', 'label' => 'تل الهوى - النصيرات', 'created_at' => $at(86400 * 80)],
    ['site_a' => 3, 'site_b' => 2, 'type' => 'wireless', 'capacity' => '150 Mbps', 'label' => 'النصر - تل الهوى', 'created_at' => $at(86400 * 70)],
]);
$profile = static fn (int $site, ?int $link, ?int $backup, int $source, float $mbps): array => ['site_id' => $site,
    'router_id' => (int) $pdo->query("SELECT id FROM routers WHERE site_id = $site ORDER BY id LIMIT 1")->fetchColumn(),
    'primary_link' => $link, 'backup_link' => $backup, 'is_source' => $source, 'down_mbps' => $mbps, 'recorded_at' => $at(86400 * 20)];
$fill('metro_profiles', [$profile(1, null, null, 1, 500), $profile(2, 1, 4, 0, 300), $profile(3, 2, null, 0, 150), $profile(4, 3, null, 0, 120)]);

// مركز المتابعة: بلاغات انقطاع النصيرات ومهمته، وتعويضات انقطاع سابق، واختبارات الاستعادة
$clear('service_complaints', 'incident_jobs', 'outage_compensations', 'restore_checks');
$outages = $pdo->query('SELECT id FROM outages ORDER BY id')->fetchAll(PDO::FETCH_COLUMN);
$subs = $pdo->query('SELECT id FROM subscribers ORDER BY id LIMIT 8')->fetchAll(PDO::FETCH_COLUMN);
if ($outages) {
    $pdo->prepare('UPDATE outages SET started_at = ? WHERE id = ?')->execute([$at(2700), $outages[0]]);
    $fill('service_complaints', array_map(static fn ($k) => ['subscriber_id' => $subs[$k] ?? null, 'outage_id' => $outages[0], 'body' => ['انقطع الإنترنت كله', 'لا يوجد اتصال منذ العصر', 'السرعة صفر'][$k],
        'reported_at' => $at(2400 - $k * 300), 'closed_at' => $k === 2 ? $at(900) : null, 'author_id' => $owner, 'receipt' => bin2hex(random_bytes(16))], [0, 1, 2]));
    $task = $pdo->query("SELECT id FROM maintenance_tasks WHERE status = 'in_progress' LIMIT 1")->fetchColumn();
    $fill('incident_jobs', [['outage_id' => $outages[0], 'task_id' => $task ?: null, 'labour_cost' => 120]]);
    if (isset($outages[1])) {
        $fill('outage_compensations', array_map(static fn ($id) => ['outage_id' => $outages[1], 'subscriber_id' => $id, 'days' => 1, 'old_expires_at' => $at(-86400 * 5), 'new_expires_at' => $at(-86400 * 6), 'created_at' => $at(40000)], array_slice($subs, 0, 4)));
    }
}
$fill('restore_checks', [
    ['archive' => 'madix-galaxy-net-1.zip', 'started_at' => $at(86400 * 16), 'finished_at' => $at(86400 * 16 - 21), 'duration_ms' => 20840, 'stage' => 'ok', 'tables_checked' => 74, 'employee_id' => $owner],
    ['archive' => 'madix-galaxy-net-2.zip', 'started_at' => $at(86400 * 9), 'finished_at' => $at(86400 * 9 - 6), 'duration_ms' => 6120, 'stage' => 'restore', 'tables_checked' => 0, 'employee_id' => $owner],
    ['archive' => 'madix-galaxy-net-3.zip', 'started_at' => $at(86400 * 2), 'finished_at' => $at(86400 * 2 - 24), 'duration_ms' => 23510, 'stage' => 'ok', 'tables_checked' => 74, 'employee_id' => $owner],
]);

foreach (glob($root . '/storage/cache/*') ?: [] as $f) {
    if (is_file($f)) {
        @unlink($f);
    }
}
echo "fleet demo data ready\n";
