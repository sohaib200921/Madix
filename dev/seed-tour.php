<?php
declare(strict_types=1);

/*
 * Local data that the app's picture tour needs beyond the other seeds: the last day of router readings, a fake Telegram
 * bot and Google client (both answered by the mocks), SMS batches, live usage, a long outage, numbered devices, the
 * cards of the last sale and two passkeys.
 * Development only. Run after dev/seed-fleet.php and dev/seed-map.php, and again right before a tour: live usage counts for
 * a quarter of an hour only.
 *   php dev/seed-tour.php /srv/madix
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
mt_srand(11);
$t = DB::row("SELECT * FROM tenants WHERE slug = 'galaxy-net'") ?: exit("run dev/seed.php first\n");
$pdo = Tenant::pdo($t);
$now = time();
$at = static fn (int $hours): string => date('Y-m-d H:i:s', $now - $hours * 3600);
$count = static fn (string $table): int => (int) $pdo->query("SELECT COUNT(*) FROM $table")->fetchColumn();

// ---- آخر 25 ساعة من قراءات الأجهزة: ذروة المساء وهدوء الفجر، وتنتهي بعدد المتصلين الآن
$pdo->prepare('DELETE FROM router_metrics WHERE created_at > ?')->execute([$at(26)]);
$live = $pdo->query("SELECT id, rx_bps rx, tx_bps tx FROM routers WHERE status = 'online' ORDER BY id")->fetchAll(PDO::FETCH_ASSOC);
$shape = static function (int $time): float {
    $h = (int) date('G', $time) + (int) date('i', $time) / 60;
    $d = min(abs($h - 21), 24 - abs($h - 21));
    return 0.42 + 0.95 * exp(-($d ** 2) / 26) + 0.55 * exp(-(($h - 13.2) ** 2) / 16);
};
$add = $pdo->prepare('INSERT INTO router_metrics (router_id, created_at, online, cpu_load, active_hotspot, active_ppp, rx_bps, tx_bps) VALUES (?,?,1,?,?,?,?,?)');
$n = 0;
for ($s = 25 * 3600; $s > 0; $s -= 300) {
    $k = $shape($now - $s) / $shape($now);
    $wave = $k * (1 + 0.07 * sin($s / 900) + mt_rand(-3, 3) / 100);
    foreach ($live as $i => $r) {
        $part = static fn (float $all): int => (int) floor($all / count($live) * $wave + mt_rand(0, 99) / 100);
        $add->execute([$r['id'], date('Y-m-d H:i:s', $now - $s), 18 + $i * 5 + mt_rand(-3, 3), $part(36), $part(4), (int) ($r['rx'] * $wave), (int) ($r['tx'] * $wave)]);
        $n++;
    }
}
echo "readings: $n\n";

// ---- حسابات وهمية يجيب عنها المحاكيان على 127.0.0.1
Platform::setSettings([
    'gdrive.client_id' => '123456789012-localmock.apps.googleusercontent.com',
    'gdrive.client_secret' => Platform::seal('GOCSPX-local-mock-secret-0000'),
]);
$set = $pdo->prepare('INSERT INTO settings (`key`, `value`) VALUES (?, ?) ON DUPLICATE KEY UPDATE `value` = VALUES(`value`)');
foreach ([
    'notify.telegram_token' => '123456789:LOCALMOCKLOCALMOCKLOCALMOCKLOCALMOC', 'notify.telegram_chat' => '123456789',
    'notify.telegram_enabled' => '1', 'telegram.actions' => '1',
] as $key => $value) {
    $set->execute([$key, $value]);
}
echo "telegram and drive: local mocks\n";

// ---- رسائل SMS: دفعة تمّت وفيها فشل، وتذكير آلي، ودفعة تنتظر
if (!$count('sms_messages')) {
    $m = $pdo->prepare('INSERT INTO sms_messages (kind, audience, body, personalized, segments, recipients, sent, failed, status, employee_id, created_at, finished_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)');
    $m->execute(['manual', 'كل المشتركين', 'عزيزي المشترك، سيتم إجراء صيانة على الشبكة يوم الجمعة من الساعة 2 حتى 4 فجراً.', 0, 2, 4, 3, 1, 'done', 1, $at(5), $at(5)]);
    $id = (int) $pdo->lastInsertId();
    $r = $pdo->prepare('INSERT INTO sms_recipients (message_id, subscriber_id, name, phone, status, code, updated_at) VALUES (?,?,?,?,?,?,?)');
    foreach ([1, 2, 3, 4] as $s) {
        $r->execute([$id, $s, "مشترك تجريبي $s", "059000001$s", $s === 4 ? 'failed' : 'sent', $s === 4 ? -115 : null, $at(5)]);
    }
    $m->execute(['auto', 'تذكير قبل الانتهاء', 'عزيزي المشترك، ينتهي اشتراكك بعد 3 أيام.', 1, 1, 1, 1, 0, 'done', null, $at(30), $at(30)]);
    $m->execute(['manual', 'الفعّالون', 'عرض خاص: جدّد اشتراكك هذا الأسبوع واحصل على 5 أيام إضافية.', 0, 1, 18, 0, 0, 'queued', 1, $at(1), null]);
}
echo 'sms: ', $count('sms_messages'), "\n";

// ---- الاستهلاك الآن: جلسات مفتوحة بسرعات متفاوتة (يعدّها الخادم حية ربع ساعة)، وثانيها مقيّد السرعة
$open = $pdo->query('SELECT id, card_id, subscriber_id, username FROM sessions WHERE stopped_at IS NULL ORDER BY id')->fetchAll(PDO::FETCH_ASSOC);
$rate = $pdo->prepare('UPDATE sessions SET updated_at = ?, rate_down = ?, rate_up = ?, heavy_since = ? WHERE id = ?');
foreach ($open as $i => $s) {
    $down = (int) (26e6 / ($i + 1) ** 0.7);
    $rate->execute([$at(0), $down, intdiv($down, 9), $i === 0 ? $at(1) : null, $s['id']]);
}
$pdo->exec("DELETE FROM speed_caps WHERE reason = 'بيانات تجريبية'");
if (isset($open[1])) {
    $kind = $open[1]['subscriber_id'] ? 'subscriber' : 'card';
    $pdo->prepare('INSERT INTO speed_caps (kind, ref_id, username, rate_down, rate_up, reason, auto, ends_at, created_by, created_at) VALUES (?,?,?,?,?,?,0,?,1,?)')
        ->execute([$kind, $open[1][$kind . '_id'], $open[1]['username'], '2M', '1M', 'بيانات تجريبية', $at(-6), $at(0)]);
}
echo 'live sessions: ', count($open), "\n";

// ---- انقطاع دام أكثر من يوم وانتهى: مشتركوه يستحقون التعويض
$set->execute(['outages.comp_enabled', '1']);
$ended = $pdo->query('SELECT id FROM outages WHERE ended_at IS NOT NULL AND compensated_at IS NULL ORDER BY id LIMIT 1')->fetchColumn();
$pdo->prepare('UPDATE outages SET started_at = ?, ended_at = ? WHERE id = ?')->execute([$at(31), $at(5), $ended]);

// ---- أجهزة مرقّمة على أول الأصناف: عند مشترك، وفي موقع، وفي المخزن، ومعطّل
if (!$count('inventory_units')) {
    $items = $pdo->query('SELECT id FROM inventory_items ORDER BY id')->fetchAll(PDO::FETCH_COLUMN) ?: exit("no stock items: run dev/seed-fleet.php first\n");
    $site = $pdo->query('SELECT MIN(id) FROM sites')->fetchColumn() ?: null;
    $sub = $pdo->query('SELECT MIN(id) FROM subscribers')->fetchColumn() ?: null;
    $u = $pdo->prepare('INSERT INTO inventory_units (item_id, serial, mac, status, site_id, subscriber_id, installed_at, notes, created_at) VALUES (?,?,?,?,?,?,?,?,?)');
    $old = $at(40 * 24);
    $u->execute([$items[4] ?? $items[0], 'UBNT-5AC-20417', '68:D7:9A:11:20:41', 'installed', $site, null, $old, 'على سطح البرج، اتجاه الشمال', $old]);
    $u->execute([$items[0], 'TPL-C6-88120', '50:C7:BF:88:12:00', 'installed', null, $sub, $old, null, $old]);
    $u->execute([$items[0], 'TPL-C6-88121', '50:C7:BF:88:12:01', 'stock', null, null, null, null, $at(0)]);
    $u->execute([$items[0], 'TPL-C6-88122', '50:C7:BF:88:12:02', 'faulty', null, null, null, 'لا يعمل منفذ WAN', $at(0)]);
}
echo 'numbered devices: ', $count('inventory_units'), "\n";

// ---- كروت آخر عملية مكتملة، فتظهر في صفحتها مع الطباعة والتصدير
$sale = $pdo->query("SELECT id, category_id, quantity FROM sales WHERE status = 'completed' AND quantity > 1 ORDER BY id DESC LIMIT 1")->fetch(PDO::FETCH_ASSOC);
if ($sale && !$pdo->query('SELECT COUNT(*) FROM cards WHERE sale_id = ' . (int) $sale['id'])->fetchColumn()) {
    $pdo->prepare("UPDATE cards SET sale_id = ? WHERE category_id = ? AND status = 'sold' AND sale_id IS NULL AND first_login_at IS NULL ORDER BY id LIMIT " . (int) $sale['quantity'])
        ->execute([$sale['id'], $sale['category_id']]);
}
echo 'cards of sale ', $sale['id'] ?? '-', ': ', $sale ? (int) $pdo->query('SELECT COUNT(*) FROM cards WHERE sale_id = ' . (int) $sale['id'])->fetchColumn() : 0, "\n";

// ---- مفتاحا مرور لصاحب الشبكة: محفوظ في حسابه، وعلى هاتف واحد
$owner = (int) $pdo->query("SELECT id FROM employees WHERE username = 'owner1'")->fetchColumn();
if (!$pdo->query('SELECT COUNT(*) FROM employee_passkeys WHERE employee_id = ' . $owner)->fetchColumn()) {
    $k = $pdo->prepare('INSERT INTO employee_passkeys (employee_id, credential_hash, credential_id, public_key, name, synced, created_at, last_used_at) VALUES (?,?,?,?,?,?,?,?)');
    foreach ([['Samsung SM-S928B', 1, $at(20 * 24), $at(3)], ['Xiaomi 13T', 0, $at(9 * 24), null]] as $i => [$name, $synced, $made, $used]) {
        $k->execute([$owner, hash('sha256', "demo-$i"), "demo-$i", '-', $name, $synced, $made, $used]);
    }
}
// صفحة المصروفات تفتح على الشهر الحالي: مصروف فيه في أي شهر شُغّلت
if (!$pdo->query("SELECT COUNT(*) FROM expenses WHERE description = 'سولار للمولد' AND spent_on >= DATE_FORMAT(CURDATE(), '%Y-%m-01')")->fetchColumn()) {
    $pdo->prepare('INSERT INTO expenses (category, amount, spent_on, description, created_by, created_at) VALUES (?,?,CURDATE(),?,?,NOW())')->execute(['fuel', 180, 'سولار للمولد', $owner]);
}
echo 'expenses: ', $count('expenses'), "\n";
echo 'passkeys: ', $count('employee_passkeys'), "\n";

// ---- مهمة تنتظر على جهاز المختبر، فيظهر «حذف المعلّقة». موعدها بعيد فلا تُنفَّذ
$lab = (int) $pdo->query("SELECT id FROM routers WHERE host = '127.0.0.1' ORDER BY id DESC LIMIT 1")->fetchColumn();
if ($lab && !$pdo->query("SELECT COUNT(*) FROM router_tasks WHERE status = 'pending' AND router_id = $lab")->fetchColumn()) {
    $pdo->prepare("INSERT INTO router_tasks (router_id, action, target, payload, status, attempts, run_after, created_at) VALUES (?, 'card_remove', 'card:12', '{}', 'pending', 0, '2030-01-01 00:00:00', ?)")
        ->execute([$lab, $at(1)]);
}
echo 'waiting tasks on the lab router: ', $lab ? (int) $pdo->query("SELECT COUNT(*) FROM router_tasks WHERE status = 'pending' AND router_id = $lab")->fetchColumn() : 0, "\n";
