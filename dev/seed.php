<?php
declare(strict_types=1);

/*
 * Local test data for the MADIX NEXUS mobile app.
 * Creates three networks on the platform and fills the first with realistic data.
 *   php /srv/madix-tools/seed.php /srv/madix
 */

if (PHP_SAPI !== 'cli') {
    exit(1);
}
$root = $argv[1] ?? '/srv/madix';
require $root . '/app/bootstrap.php';

use App\Core\DB;
use App\Core\Platform;
use App\Core\Tenant;
use App\Platform\TenantProvisioner;

Platform::boot();
Platform::migrate();
mt_srand(20261205);

function tenant(string $slug, string $name, string $owner, string $user, string $pass, string $status = 'active'): array
{
    $t = DB::row('SELECT * FROM tenants WHERE slug = ?', [$slug]);
    if (!$t) {
        $t = TenantProvisioner::create([
            'slug' => $slug, 'name' => $name, 'owner_name' => $owner, 'username' => $user, 'password' => $pass,
            'phone' => '0599' . mt_rand(100000, 999999), 'status' => $status,
        ]);
        DB::update('tenants', ['status' => $status, 'paid_until' => date('Y-m-d H:i:s', time() + 200 * 86400), 'activated_at' => date('Y-m-d H:i:s')], 'id = ?', [$t['id']]);
        $t = DB::row('SELECT * FROM tenants WHERE id = ?', [$t['id']]);
        echo "created $slug\n";
    }
    return $t;
}

$galaxy = tenant('galaxy-net', 'شبكة المجرة', 'مدير النظام', 'owner1', 'Owner12345');
$nour = tenant('nour-net', 'شبكة النور', 'محمد خالد', 'owner2', 'Owner12345');
$sky = tenant('sky-net', 'شبكة السماء', 'سامر يوسف', 'owner3', 'Owner12345');

/** the same username and password in two unrelated networks (the app asks which network) */
function employee(PDO $pdo, string $name, string $user, string $pass, bool $owner, string $preset, array $perms = [], string $scope = 'all'): int
{
    $id = $pdo->query('SELECT id FROM employees WHERE username = ' . $pdo->quote($user))->fetchColumn();
    if ($id) {
        return (int) $id;
    }
    $pdo->prepare('INSERT INTO employees (name, username, password_hash, phone, is_owner, role_preset, router_scope, status, theme, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)')
        ->execute([$name, $user, password_hash($pass, PASSWORD_DEFAULT), '0598' . mt_rand(100000, 999999), $owner ? 1 : 0, $preset, $scope, 'active', 'light', date('Y-m-d H:i:s')]);
    $id = (int) $pdo->lastInsertId();
    foreach ($perms as $p) {
        $pdo->prepare('INSERT INTO employee_permissions (employee_id, permission) VALUES (?, ?)')->execute([$id, $p]);
    }
    return $id;
}

/**
 * Hot Spot page ads, subscribers linked to the Telegram bot, and accepted logins from cards in use.
 * Safe to run again: each part is added once (also on networks seeded before these parts existed).
 */
function extras(PDO $pg): void
{
    $now = time();
    $ts = static fn (int $t): string => date('Y-m-d H:i:s', $t);
    $day = static fn (int $d): string => date('Y-m-d', $now + $d * 86400);
    $ins = static function (string $table, array $row) use ($pg): void {
        $cols = array_keys($row);
        $pg->prepare('INSERT INTO `' . $table . '` (`' . implode('`, `', $cols) . '`) VALUES (' . implode(', ', array_fill(0, count($cols), '?')) . ')')
            ->execute(array_values($row));
    };
    $routers = array_map('intval', $pg->query('SELECT id FROM routers ORDER BY id')->fetchAll(PDO::FETCH_COLUMN));
    if ((int) $pg->query('SELECT COUNT(*) FROM hotspot_ads')->fetchColumn() === 0) {
        foreach ([
            ['باقة الأسبوع بسعر خاص', 'أسبوع كامل بسرعة عالية حتى نهاية الشهر.', 'الشبكة', null, null, null, null, 1, 10, 1840, 96],
            ['خضار وفواكه طازجة يومياً', 'توصيل مجاني داخل الحي للطلبات الكبيرة.', 'سوق الحي', null, '0599000111', null, $day(20), 1, 20, 920, 41],
            ['افتتاح فرع جديد', 'خصم على كل الإكسسوارات في أسبوع الافتتاح.', 'متجر الإلكترونيات', 'https://example.com/', '0599000222', $day(5), $day(12), 1, 30, 0, 0],
            ['عروض الصيف', 'اشترك شهراً واحصل على أسبوع مجاناً.', 'الشبكة', null, null, $day(-60), $day(-10), 1, 40, 3100, 160],
            ['صيانة أجهزة الجوال', 'فحص مجاني للجهاز مع كل صيانة.', 'مركز الصيانة', null, '0599000333', null, null, 0, 50, 410, 12],
        ] as $k => [$title, $body, $by, $link, $phone, $from, $to, $on, $sort, $views, $clicks]) {
            $ins('hotspot_ads', ['title' => $title, 'body' => $body, 'advertiser' => $by, 'link' => $link, 'phone' => $phone,
                'routers' => $k === 1 && count($routers) > 1 ? $routers[0] . ',' . $routers[1] : null, 'starts_on' => $from, 'ends_on' => $to,
                'is_active' => $on, 'sort' => $sort, 'views' => $views, 'clicks' => $clicks, 'created_by' => 1, 'created_at' => $ts($now - (40 - $k) * 86400)]);
        }
    }
    if ((int) $pg->query('SELECT COUNT(*) FROM telegram_links')->fetchColumn() === 0) {
        foreach ($pg->query('SELECT id FROM subscribers ORDER BY id LIMIT 3')->fetchAll(PDO::FETCH_COLUMN) as $k => $sid) {
            $ins('telegram_links', ['chat_id' => (string) (510000100 + $k * 7919), 'subscriber_id' => (int) $sid, 'linked_at' => $ts($now - ($k + 1) * 4 * 86400)]);
        }
    }
    if ((int) $pg->query("SELECT COUNT(*) FROM login_log WHERE result = 'accept'")->fetchColumn() === 0) {
        $cards = $pg->query("SELECT id, username, last_mac, last_ip, last_router_id FROM cards WHERE status = 'active' AND last_mac IS NOT NULL ORDER BY id LIMIT 16")->fetchAll(PDO::FETCH_ASSOC);
        foreach ($cards as $k => $c) {
            $reject = [4 => 'in_use', 9 => 'mac_mismatch', 13 => 'wrong_password'][$k] ?? null;
            $ins('login_log', ['created_at' => $ts($now - 300 - $k * 2400), 'router_id' => $c['last_router_id'], 'source' => $k % 5 === 0 ? 'router' : 'portal',
                'event' => 'login', 'login' => $c['username'], 'mac' => $c['last_mac'], 'ip' => $c['last_ip'],
                'result' => $reject ? 'reject' : 'accept', 'reason' => $reject, 'card_id' => (int) $c['id']]);
        }
    }
}

/**
 * Platform features inside the network: plans and bank accounts, a payment history with invoices, transfer requests
 * with receipts, support tickets, an announcement, and subscriber chats on the platform WhatsApp bot.
 * Safe to run again: each part is added once.
 */
function platform(array $tenant, PDO $pg): void
{
    $now = time();
    $ts = static fn (int $t): string => date('Y-m-d H:i:s', $t);
    $tid = (int) $tenant['id'];
    Platform::setSettings(['bot.enabled' => '1', 'billing.invoice_note' => 'شكراً لاشتراكك. الفاتورة صادرة إلكترونياً ولا تحتاج إلى توقيع.']);
    if ((int) Platform::value('SELECT COUNT(*) FROM platform_plans') === 0) {
        foreach ([
            ['الأساسية', 'للشبكات الصغيرة', 60, 1, 2, 300, 3, 0, "كروت Hot Spot وطباعتها\nتقارير المبيعات", 0],
            ['المحترفة', 'الأنسب لأغلب الشبكات', 150, 3, 6, 1500, 10, 200, "كل ما في الأساسية\nالمساعد الذكي\nخريطة الشبكة والكوابل", 1],
            ['السنوية', 'سنة كاملة بسعر أقل', 500, 12, null, null, null, 500, "كل ما في المحترفة\nدعم فني بأولوية", 0],
        ] as $k => [$name, $tag, $price, $months, $routers, $subs, $emps, $ai, $features, $featured]) {
            Platform::insert('platform_plans', ['name' => $name, 'tagline' => $tag, 'price' => $price, 'months' => $months, 'max_routers' => $routers,
                'max_subscribers' => $subs, 'max_employees' => $emps, 'ai_messages' => $ai, 'features' => $features, 'is_public' => 1,
                'is_featured' => $featured, 'is_active' => 1, 'sort' => $k, 'created_at' => $ts($now - 90 * 86400)]);
        }
        foreach ([['بنك فلسطين', 'منصة الشبكات', '0123-456789-001', 'فرع غزة الرئيسي'], ['محفظة جوال باي', 'منصة الشبكات', '0599 000 444', '']] as $k => [$label, $holder, $number, $details]) {
            Platform::insert('bank_accounts', ['label' => $label, 'holder' => $holder, 'number' => $number, 'details' => $details ?: null, 'is_active' => 1, 'sort' => $k, 'created_at' => $ts($now - 90 * 86400)]);
        }
    }
    $plan = Platform::row("SELECT * FROM platform_plans WHERE name = 'المحترفة'");
    if ($plan && empty($tenant['plan_id'])) {
        Platform::update('tenants', ['plan_id' => $plan['id']], 'id = ?', [$tid]);
    }
    if ($plan && (int) Platform::value('SELECT COUNT(*) FROM tenant_payments WHERE tenant_id = ?', [$tid]) === 0) {
        foreach ([[-185, 150, 3, 'نقداً'], [-95, 150, 3, 'تحويل بنكي']] as [$d, $amount, $months, $method]) {
            $at = $ts($now + $d * 86400);
            $pid = Platform::insert('tenant_payments', ['tenant_id' => $tid, 'tenant_name' => $tenant['name'], 'amount' => $amount, 'currency' => '₪', 'months' => $months,
                'paid_until' => $ts($now + ($d + $months * 30) * 86400), 'method' => $method, 'admin_name' => 'فريق المنصة', 'created_at' => $at, 'plan_name' => $plan['name']]);
            Platform::update('tenant_payments', ['invoice_no' => App\Platform\Billing::invoiceNo($pid, $at)], 'id = ?', [$pid]);
        }
        $bank = Platform::row('SELECT * FROM bank_accounts ORDER BY sort, id');
        foreach ([['approved', -96, null], ['rejected', -20, 'المبلغ لا يطابق سعر الباقة.']] as [$status, $d, $note]) {
            $file = bin2hex(random_bytes(16)) . '.png';
            $img = imagecreatetruecolor(480, 640);
            imagefill($img, 0, 0, imagecolorallocate($img, 248, 250, 252));
            imagefilledrectangle($img, 0, 0, 480, 90, imagecolorallocate($img, 36, 83, 214));
            foreach ([150, 210, 270, 330, 390] as $y) {
                imagefilledrectangle($img, 40, $y, 440, $y + 18, imagecolorallocate($img, 203, 213, 225));
            }
            imagepng($img, App\Platform\Billing::receiptsDir() . '/' . $file);
            Platform::insert('transfer_requests', ['tenant_id' => $tid, 'tenant_name' => $tenant['name'], 'plan_id' => $plan['id'], 'plan_name' => $plan['name'], 'months' => 3,
                'amount' => $status === 'approved' ? 150 : 120, 'currency' => '₪', 'bank_account_id' => $bank['id'] ?? null, 'bank_label' => $bank['label'] ?? null,
                'reference' => (string) (880000 + -$d), 'sender_name' => 'مدير النظام', 'file' => $file, 'status' => $status, 'admin_note' => $note,
                'admin_name' => 'فريق المنصة', 'submitted_by' => 'مدير النظام', 'reviewed_at' => $ts($now + ($d + 1) * 86400), 'created_at' => $ts($now + $d * 86400)]);
        }
    }
    if ((int) Platform::value('SELECT COUNT(*) FROM support_tickets WHERE tenant_id = ?', [$tid]) === 0) {
        foreach ([
            ['تعذّر نشر صفحة الدخول على جهاز MikroTik', 'technical', 'answered', 1, 2, [
                ['tenant', 'مدير النظام', 'عند نشر صفحة الدخول على جهاز البرج الرئيسي تظهر رسالة فشل الاتصال.', 7400],
                ['admin', 'فريق الدعم', 'تأكد أن منفذ API مفتوح على الجهاز، ثم أعد النشر من صفحة Hot Spot.', 3600]]],
            ['سؤال عن الترقية إلى الباقة السنوية', 'billing', 'closed', 0, 9, [
                ['tenant', 'مدير النظام', 'هل يُحتسب المتبقي من باقتي الحالية عند الترقية؟', 9 * 86400],
                ['admin', 'فريق الدعم', 'نعم، تُضاف المدة الجديدة إلى نهاية اشتراكك الحالي.', 8 * 86400]]],
        ] as [$subject, $cat, $status, $unread, $age, $msgs]) {
            $id = Platform::insert('support_tickets', ['tenant_id' => $tid, 'subject' => $subject, 'category' => $cat, 'status' => $status, 'opened_by' => 'مدير النظام',
                'admin_unread' => 0, 'tenant_unread' => $unread, 'last_message_at' => $ts($now - $msgs[1][3]), 'created_at' => $ts($now - $msgs[0][3]),
                'closed_at' => $status === 'closed' ? $ts($now - 7 * 86400) : null]);
            foreach ($msgs as [$sender, $name, $body, $ago]) {
                Platform::insert('support_messages', ['ticket_id' => $id, 'sender' => $sender, 'sender_name' => $name, 'body' => $body, 'created_at' => $ts($now - $ago)]);
            }
        }
        Platform::insert('platform_announcements', ['title' => 'تحديث جديد للتطبيق', 'body' => 'أصبح الاشتراك والدعم ورسائل المشتركين متاحة من تطبيق الجوال.', 'level' => 'success',
            'audience' => 'all', 'is_active' => 1, 'admin_name' => 'فريق المنصة', 'created_at' => $ts($now - 3600)]);
    }
    if ((int) Platform::value('SELECT COUNT(*) FROM platform_bot_chats WHERE tenant_id = ?', [$tid]) === 0) {
        $subs = $pg->query('SELECT id, full_name, phone FROM subscribers ORDER BY id LIMIT 3')->fetchAll(PDO::FETCH_ASSOC);
        foreach ([
            [0, 'network', 'human', 1, 'open', 2, 900, [['user', 'السرعة ضعيفة جداً منذ الصباح، هل يوجد عطل؟', 1500], ['bot', 'أعتذر عن ذلك. لا يظهر عطل عام في منطقتك، سأحوّل رسالتك لصاحب الشبكة ليتابعها معك.', 1450], ['note', 'حوّلها المساعد الآلي لصاحب الشبكة.', 1440], ['user', 'شكراً، أنتظر الرد', 900]]],
            [1, 'network', 'bot', 0, 'open', 0, 7200, [['user', 'متى ينتهي اشتراكي؟', 7300], ['bot', 'ينتهي اشتراكك بعد 12 يوماً، ويمكنك التجديد من أي نقطة بيع.', 7200]]],
            [2, 'network', 'human', 0, 'open', 0, 2 * 86400, [['user', 'أريد تغيير باقتي إلى باقة أسرع', 2 * 86400 + 300], ['staff', 'أهلاً بك، سنغيّر الباقة عند التجديد القادم.', 2 * 86400]]],
        ] as [$k, $handler, $mode, $needs, $status, $unread, $lastAgo, $msgs]) {
            $s = $subs[$k] ?? null;
            $phone = $s['phone'] ?? ('0599' . (300000 + $k));
            $intl = '970' . ltrim(preg_replace('/\D/', '', (string) $phone), '0');
            $last = end($msgs);
            // the second chat came from the website chat (a reply there needs no WhatsApp account, so it works locally)
            $id = Platform::insert('platform_bot_chats', ['channel' => $k === 1 ? 'web' : 'whatsapp', 'external_id' => $k === 1 ? 'web-' . bin2hex(random_bytes(8)) : $intl, 'name' => 'مشترك واتساب', 'phone' => $phone, 'kind' => 'subscriber',
                'tenant_id' => $tid, 'subscriber_id' => $s['id'] ?? null, 'handler' => $handler, 'mode' => $mode, 'needs_human' => $needs, 'status' => $status, 'unread' => $unread,
                'assigned_to' => $mode === 'human' ? 'مدير النظام' : null, 'meta' => $s ? json_encode(['id' => ['subs' => [['t' => $tid, 's' => (int) $s['id']]]]]) : null,
                'last_message' => mb_substr($last[1], 0, 255), 'last_at' => $ts($now - $lastAgo), 'last_inbound_at' => $ts($now - $msgs[0][2]), 'created_at' => $ts($now - $msgs[0][2])]);
            foreach ($msgs as [$role, $body, $ago]) {
                Platform::insert('platform_bot_messages', ['chat_id' => $id, 'role' => $role, 'body' => $body, 'sender' => $role === 'staff' ? 'مدير النظام' : null,
                    'side' => $role === 'staff' ? 'network' : null, 'created_at' => $ts($now - $ago)]);
            }
        }
    }
}

$pg = Tenant::pdo($galaxy);
$pn = Tenant::pdo($nour);
$ps = Tenant::pdo($sky);
employee($pn, 'مستخدم مشترك', 'shared', 'Shared12345', false, 'manager');
employee($ps, 'مستخدم مشترك', 'shared', 'Shared12345', false, 'manager');

// a cashier with a few permissions only (the app hides what the account may not see)
employee($pg, 'أحمد البائع', 'cashier', 'Cashier12345', false, 'custom', [
    'dashboard.view', 'cards.view', 'check.use', 'sales.view', 'sales.create', 'categories.view', 'distributors.view',
]);
employee($pg, 'خالد الفني', 'tech', 'Tech12345', false, 'technician', [
    'dashboard.view', 'routers.view', 'routers.reboot', 'sessions.view', 'sessions.disconnect', 'maintenance.work', 'alerts.view', 'power.view', 'outages.view',
]);

if ((int) $pg->query('SELECT COUNT(*) FROM routers')->fetchColumn() > 0) {
    extras($pg);
    platform($galaxy, $pg);
    echo "galaxy-net already seeded\n";
    exit(0);
}

$now = time();
$ts = static fn (int $t): string => date('Y-m-d H:i:s', $t);
$ins = static function (PDO $pdo, string $table, array $row): int {
    $cols = array_keys($row);
    $pdo->prepare('INSERT INTO `' . $table . '` (`' . implode('`, `', $cols) . '`) VALUES (' . implode(', ', array_fill(0, count($cols), '?')) . ')')
        ->execute(array_values($row));
    return (int) $pdo->lastInsertId();
};

$pg->beginTransaction();

// ------------------------------------------------------------------ areas and sites
$areas = [];
foreach (['الرمال', 'تل الهوى', 'الشيخ رضوان', 'النصيرات', 'خانيونس'] as $a) {
    $areas[] = $ins($pg, 'areas', ['name' => $a, 'created_at' => $ts($now - 90 * 86400)]);
}
$sites = [];
foreach ([['برج الرمال', 31.5240, 34.4430], ['برج تل الهوى', 31.5050, 34.4440], ['برج الشيخ رضوان', 31.5300, 34.4620], ['برج النصيرات', 31.4470, 34.3930]] as $i => [$n, $lat, $lng]) {
    $sites[] = $ins($pg, 'sites', ['name' => $n, 'type' => 'tower', 'area_id' => $areas[$i], 'lat' => $lat, 'lng' => $lng, 'height_m' => 18 + $i * 4, 'created_at' => $ts($now - 80 * 86400)]);
}

// ------------------------------------------------------------------ MikroTik routers
$routerDefs = [
    ['الرمال الرئيسي', 'online', 23, 'RB4011iGS+', '7.16.2', 13.2, 0],
    ['تل الهوى', 'online', 41, 'hAP ax³', '7.15.3', 12.6, 1],
    ['الشيخ رضوان', 'online', 67, 'CCR2004-1G-12S+2XS', '7.16.1', 12.1, 2],
    ['النصيرات', 'offline', null, 'RB5009UG+S+IN', '7.14.3', 11.4, 3],
    ['خانيونس الشرقي', 'online', 12, 'hEX S', '6.49.17', null, 4],
    ['مخيم الشاطئ', 'online', 35, 'RB3011UiAS', '7.12.1', 12.9, 0],
];
$routers = [];
foreach ($routerDefs as $i => [$name, $status, $cpu, $board, $ver, $volt, $ai]) {
    $online = $status === 'online';
    $routers[] = $ins($pg, 'routers', [
        'name' => $name, 'area_id' => $areas[$ai], 'site_id' => $sites[$i % 4], 'host' => '10.77.0.' . (10 + $i), 'api_port' => 8728, 'api_ssl' => 0,
        'api_username' => 'madix', 'api_password' => 'x', 'router_key' => bin2hex(random_bytes(16)), 'wan_interface' => 'ether1', 'is_active' => 1,
        'status' => $status, 'status_changed_at' => $ts($now - ($online ? 86400 * (2 + $i) : 2700)), 'last_seen_at' => $ts($online ? $now - 30 : $now - 2700),
        'last_error' => $online ? null : 'انتهت مهلة الاتصال بجهاز MikroTik',
        'identity' => 'MikroTik-' . ($i + 1), 'board_name' => $board, 'model' => $board, 'serial_number' => strtoupper(bin2hex(random_bytes(6))), 'version' => $ver,
        'ros_major' => (int) $ver, 'architecture' => $i % 2 ? 'arm64' : 'tile', 'uptime_seconds' => $online ? 86400 * (2 + $i) + 3600 * $i : null,
        'cpu_load' => $cpu, 'cpu_count' => 4, 'memory_total' => 1073741824, 'memory_free' => (int) (1073741824 * (0.35 + $i * 0.07)),
        'hdd_total' => 134217728, 'hdd_free' => 67108864, 'temperature' => 41 + $i * 3, 'voltage' => $volt,
        'active_hotspot' => $online ? 40 + $i * 13 : 0, 'active_ppp' => $online ? 5 + $i * 2 : 0, 'rx_bps' => $online ? 60000000 + $i * 9000000 : 0, 'tx_bps' => $online ? 9000000 + $i * 1500000 : 0,
        'voltage_warn' => $volt !== null ? 12.2 : null, 'voltage_crit' => $volt !== null ? 11.6 : null, 'power_state' => $volt !== null && $volt < 11.6 ? 'crit' : ($volt !== null && $volt < 12.2 ? 'warn' : 'ok'),
        'created_at' => $ts($now - 70 * 86400),
    ]);
}
// metrics and battery history (24 hours, every 10 minutes)
foreach ($routers as $i => $rid) {
    for ($t = $now - 86400; $t <= $now; $t += 600) {
        $h = (int) date('G', $t);
        $wave = 0.5 + 0.5 * sin(($h - 15) / 24 * 2 * M_PI);
        $online = !($i === 3 && $t > $now - 2700);
        $ins($pg, 'router_metrics', [
            'router_id' => $rid, 'created_at' => $ts($t), 'online' => $online ? 1 : 0, 'cpu_load' => $online ? (int) (10 + 60 * $wave + mt_rand(0, 8)) : null,
            'memory_used_pct' => 40 + mt_rand(0, 15), 'active_hotspot' => $online ? (int) (20 + 70 * $wave + $i * 5) : 0, 'active_ppp' => $online ? 4 + $i : 0,
            'rx_bps' => $online ? (int) (20e6 + 80e6 * $wave) : 0, 'tx_bps' => $online ? (int) (3e6 + 9e6 * $wave) : 0,
        ]);
        if ($routerDefs[$i][5] !== null) {
            $sun = max(0, sin(($h - 6) / 12 * M_PI));
            $ins($pg, 'router_power', ['router_id' => $rid, 'created_at' => $ts($t), 'voltage' => round(12.0 + 1.3 * $sun - ($i === 3 ? ($t - ($now - 86400)) / 86400 * 0.9 : 0) + mt_rand(-5, 5) / 100, 2), 'temperature' => 38 + mt_rand(0, 9)]);
        }
    }
}

// ------------------------------------------------------------------ card packages and cards
$cats = [];
foreach ([['ساعة واحدة', 1, '#2563eb', 3600, 86400, null, '4M', '1M'], ['يوم كامل', 3, '#0d9488', 86400, 86400, 3221225472, '6M', '2M'],
          ['أسبوع', 15, '#7c3aed', null, 7 * 86400, 21474836480, '8M', '2M'], ['شهر', 50, '#db2777', null, 30 * 86400, null, '10M', '3M']] as $i => [$n, $p, $c, $time, $valid, $data, $down, $up]) {
    $cats[] = $ins($pg, 'categories', ['name' => $n, 'price' => $p, 'color' => $c, 'time_limit' => $time, 'validity' => $valid, 'data_limit' => $data,
        'rate_down' => $down, 'rate_up' => $up, 'shared_users' => 1, 'is_active' => 1, 'is_custom' => 0, 'sort' => $i, 'show_on_hotspot' => 1, 'created_at' => $ts($now - 60 * 86400)]);
}
$dists = [];
foreach ([['بقالة أبو سمير', 12.5], ['مكتبة النور', 8.0], ['سوبرماركت الأمل', 0.0], ['محل الشروق', -15.0]] as [$n, $bal]) {
    $dists[] = $ins($pg, 'distributors', ['name' => $n, 'phone' => '0597' . mt_rand(100000, 999999), 'area_id' => $areas[mt_rand(0, 4)], 'discount_percent' => 10, 'balance' => $bal, 'is_active' => 1, 'created_at' => $ts($now - 50 * 86400)]);
}
$cardIds = [];
$serial = 100000;
foreach ($cats as $ci => $cat) {
    $bid = $ins($pg, 'batches', ['name' => 'دفعة ' . ($ci + 1) . ' — ' . date('Y/m/d', $now - (20 - $ci) * 86400), 'category_id' => $cat, 'source' => 'generated', 'quantity' => 60, 'created_by' => 1, 'created_at' => $ts($now - (20 - $ci) * 86400)]);
    for ($k = 0; $k < 60; $k++) {
        $serial++;
        $state = $k < 22 ? 'new' : ($k < 38 ? 'sold' : ($k < 52 ? 'active' : 'expired'));
        $first = in_array($state, ['active', 'expired'], true) ? $now - mt_rand(3600, 6 * 86400) : null;
        $row = [
            'batch_id' => $bid, 'category_id' => $cat, 'username' => (string) (40000000 + $serial * 7), 'password' => (string) mt_rand(1000, 9999),
            'short_code' => $k % 3 === 0 ? (string) mt_rand(1000, 9999) . $k : null, 'status' => $state, 'is_disabled' => $k === 40 ? 1 : 0,
            'disabled_reason' => $k === 40 ? 'إيقاف يدوي' : null, 'distributor_id' => $state !== 'new' ? $dists[$k % 4] : null,
            'sold_at' => $state !== 'new' ? $ts($now - mt_rand(86400, 10 * 86400)) : null, 'sale_price' => $state !== 'new' ? [1, 3, 15, 50][$ci] : null,
            'first_login_at' => $first !== null ? $ts($first) : null, 'last_login_at' => $first !== null ? $ts(min($now, $first + mt_rand(600, 7200))) : null,
            'expires_at' => $first !== null ? $ts($state === 'expired' ? $now - mt_rand(600, 86400) : $now + mt_rand(3600, 5 * 86400)) : null,
            'ended_at' => $state === 'expired' ? $ts($now - mt_rand(600, 86400)) : null,
            'used_seconds' => $first !== null ? mt_rand(300, 7200) : 0, 'used_bytes_in' => $first !== null ? mt_rand(50, 900) * 1048576 : 0, 'used_bytes_out' => $first !== null ? mt_rand(5, 90) * 1048576 : 0,
            'last_mac' => $first !== null ? sprintf('A4:%02X:%02X:%02X:%02X:%02X', mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255)) : null,
            'last_ip' => $first !== null ? '10.10.' . mt_rand(1, 20) . '.' . mt_rand(2, 250) : null, 'last_router_id' => $first !== null ? $routers[mt_rand(0, 5)] : null,
            'created_at' => $ts($now - (20 - $ci) * 86400),
        ];
        $cardIds[] = [$ins($pg, 'cards', $row), $row];
    }
}

// ------------------------------------------------------------------ subscription plans and subscribers
$plans = [];
foreach ([['منزلي 10 ميجا', 'hotspot', 60, 30, '10M', '3M'], ['منزلي 20 ميجا', 'hotspot', 90, 30, '20M', '5M'], ['PPPoE أعمال', 'ppp', 150, 30, '40M', '10M']] as $i => [$n, $svc, $price, $days, $down, $up]) {
    $plans[] = $ins($pg, 'plans', ['name' => $n, 'service' => $svc, 'price' => $price, 'duration_days' => $days, 'rate_down' => $down, 'rate_up' => $up, 'shared_users' => 1, 'is_active' => 1, 'sort' => $i, 'created_at' => $ts($now - 60 * 86400)]);
}
$names = ['أحمد محمود', 'محمد علي', 'سارة خليل', 'يوسف حسن', 'ليلى إبراهيم', 'خالد عمر', 'منى يوسف', 'عمر سعيد', 'رنا عبد الله', 'طارق جمال',
          'هبة ناصر', 'إياد سليم', 'نور الهدى', 'باسل كمال', 'دعاء فؤاد', 'سامي زياد', 'آية مصطفى', 'وسيم رياض', 'جنى حسام', 'مازن فارس'];
$subs = [];
foreach ($names as $i => $n) {
    $exp = match (true) {
        $i < 11 => $now + mt_rand(4, 28) * 86400,
        $i < 14 => $now + mt_rand(3600, 2 * 86400),
        $i < 18 => $now - mt_rand(1, 20) * 86400,
        default => null,
    };
    $status = $i === 17 ? 'suspended' : 'active';
    $plan = $plans[$i % 3];
    $sid = $ins($pg, 'subscribers', [
        'full_name' => $n, 'phone' => '059' . mt_rand(1000000, 9999999), 'address' => 'غزة — ' . ['الرمال', 'تل الهوى', 'الشيخ رضوان', 'النصيرات', 'خانيونس'][$i % 5],
        'area_id' => $areas[$i % 5], 'router_id' => $routers[$i % 6], 'site_id' => $sites[$i % 4], 'username' => 'sub' . (1001 + $i), 'password' => (string) mt_rand(100000, 999999),
        'plan_id' => $plan, 'status' => $status, 'suspend_reason' => $status === 'suspended' ? 'عدم الدفع' : null, 'expires_at' => $exp !== null ? $ts($exp) : null,
        'balance' => [0, 0, 30, -20, 0, 60, 0, 0, 15, 0][$i % 10], 'last_online_at' => $ts($now - mt_rand(60, 86400 * 3)),
        'last_mac' => sprintf('B8:%02X:%02X:%02X:%02X:%02X', mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255)),
        'last_ip' => '10.20.' . mt_rand(1, 9) . '.' . mt_rand(2, 250), 'created_by' => 1, 'created_at' => $ts($now - mt_rand(20, 200) * 86400),
    ]);
    $subs[] = $sid;
    if ($exp !== null) {
        for ($m = 0; $m < 3; $m++) {
            $from = $exp - (3 - $m) * 30 * 86400;
            $ins($pg, 'subscriber_transactions', ['subscriber_id' => $sid, 'type' => 'renewal', 'amount' => [60, 90, 150][$i % 3], 'plan_id' => $plan, 'period_from' => $ts($from), 'period_to' => $ts($from + 30 * 86400), 'method' => 'cash', 'employee_id' => 1, 'created_at' => $ts(max($now - 89 * 86400, $from))]);
            $ins($pg, 'subscriber_transactions', ['subscriber_id' => $sid, 'type' => 'payment', 'amount' => [60, 90, 150][$i % 3], 'method' => $m % 2 ? 'transfer' : 'cash', 'employee_id' => 1, 'created_at' => $ts(max($now - 89 * 86400, $from + 3600))]);
        }
    }
}

// ------------------------------------------------------------------ sales (last 30 days)
for ($d = 29; $d >= 0; $d--) {
    $n = mt_rand(2, 6);
    for ($k = 0; $k < $n; $k++) {
        $ci = mt_rand(0, 3);
        $qty = [10, 5, 2, 1][$ci] * mt_rand(1, 3);
        $unit = [1, 3, 15, 50][$ci];
        $total = round($qty * $unit * 0.9, 2);
        $ins($pg, 'sales', ['type' => $k % 2 ? 'distributor' : 'direct', 'distributor_id' => $k % 2 ? $dists[mt_rand(0, 3)] : null, 'category_id' => $cats[$ci], 'quantity' => $qty, 'unit_price' => $unit,
            'discount_percent' => 10, 'total' => $total, 'paid' => $k % 3 ? $total : round($total / 2, 2), 'customer_name' => $k % 2 ? null : 'زبون مباشر', 'status' => $d === 3 && $k === 0 ? 'cancelled' : 'completed',
            'employee_id' => 1, 'created_at' => $ts($now - $d * 86400 - mt_rand(0, 36000))]);
    }
}
foreach ($dists as $i => $did) {
    $ins($pg, 'distributor_payments', ['distributor_id' => $did, 'amount' => 20 + $i * 15, 'method' => 'cash', 'employee_id' => 1, 'created_at' => $ts($now - mt_rand(1, 9) * 86400)]);
}

// ------------------------------------------------------------------ online sessions and devices
$hosts = ['Galaxy-A54', 'iPhone-13', 'Redmi-Note-12', 'HUAWEI-P30', 'DESKTOP-7Q2', 'OPPO-A78', 'iPad', 'Infinix-HOT', 'Samsung-TV', 'LAPTOP-AHMAD'];
foreach ($cardIds as $k => [$cid, $row]) {
    if ($row['status'] !== 'active' || $k % 2) {
        continue;
    }
    $mac = $row['last_mac'];
    $rid = $row['last_router_id'];
    $pg->prepare('INSERT IGNORE INTO devices (mac, hostname, last_ip, router_id, first_seen, last_seen) VALUES (?, ?, ?, ?, ?, ?)')
        ->execute([$mac, $hosts[$k % 10], $row['last_ip'], $rid, $ts($now - 5 * 86400), $ts($now - 30)]);
    $ins($pg, 'sessions', ['router_id' => $rid, 'service' => 'hotspot', 'username' => $row['username'], 'card_id' => $cid, 'mac' => $mac, 'ip' => $row['last_ip'], 'login_by' => 'http-chap',
        'started_at' => $ts($now - mt_rand(120, 9000)), 'updated_at' => $ts($now - 20), 'uptime' => mt_rand(120, 9000), 'bytes_in' => mt_rand(20, 700) * 1048576, 'bytes_out' => mt_rand(2, 60) * 1048576,
        'rate_down' => mt_rand(200, 9000) * 1000, 'rate_up' => mt_rand(50, 1500) * 1000]);
}
foreach (array_slice($subs, 0, 9) as $k => $sid) {
    $mac = sprintf('C0:%02X:%02X:%02X:%02X:%02X', mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255));
    $pg->prepare('INSERT IGNORE INTO devices (mac, hostname, last_ip, router_id, first_seen, last_seen) VALUES (?, ?, ?, ?, ?, ?)')->execute([$mac, $hosts[($k + 3) % 10], '10.20.1.' . (10 + $k), $routers[$k % 6], $ts($now - 9 * 86400), $ts($now - 40)]);
    $ins($pg, 'sessions', ['router_id' => $routers[$k % 6], 'service' => $k % 3 === 2 ? 'ppp' : 'hotspot', 'username' => 'sub' . (1001 + $k), 'subscriber_id' => $sid, 'mac' => $mac, 'ip' => '10.20.1.' . (10 + $k),
        'started_at' => $ts($now - mt_rand(600, 40000)), 'updated_at' => $ts($now - 15), 'uptime' => mt_rand(600, 40000), 'bytes_in' => mt_rand(100, 4000) * 1048576, 'bytes_out' => mt_rand(10, 400) * 1048576,
        'rate_down' => mt_rand(500, 15000) * 1000, 'rate_up' => mt_rand(100, 3000) * 1000]);
}
$ins($pg, 'blocked_macs', ['mac' => 'DE:AD:BE:EF:00:01', 'reason' => 'محاولات دخول متكررة', 'created_by' => 1, 'created_at' => $ts($now - 3 * 86400)]);
// wrong card numbers typed on the Hot Spot page
for ($k = 0; $k < 12; $k++) {
    $ins($pg, 'login_log', ['created_at' => $ts($now - mt_rand(60, 80000)), 'router_id' => $routers[$k % 6], 'source' => 'portal', 'event' => 'login', 'login' => (string) mt_rand(10000000, 99999999),
        'mac' => sprintf('F0:%02X:%02X:%02X:%02X:%02X', mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255), mt_rand(0, 255), $k), 'ip' => '10.10.5.' . (20 + $k), 'result' => 'reject', 'reason' => 'not_found']);
}

// ------------------------------------------------------------------ alerts
foreach ([
    ['router_down', 'danger', 'انقطع جهاز MikroTik: النصيرات', 'لا يستجيب منذ 45 دقيقة.', $routers[3], 0, $now - 2700],
    ['power', 'warning', 'بطارية برج الشيخ رضوان تنخفض', 'الجهد 12.1V، متوقع أن تفصل خلال نحو ساعتين.', $routers[2], 0, $now - 5400],
    ['low_stock', 'warning', 'كروت باقة «ساعة واحدة» قاربت على النفاد', 'المتبقي 22 كرتاً.', null, 0, $now - 9000],
    ['expiring', 'info', '3 مشتركين ينتهي اشتراكهم خلال يومين', null, null, 1, $now - 30000],
    ['router_up', 'info', 'عاد جهاز MikroTik: تل الهوى', 'عاد بعد انقطاع 12 دقيقة.', $routers[1], 1, $now - 86400],
] as [$type, $level, $title, $msg, $rid, $read, $t]) {
    $ins($pg, 'alerts', ['type' => $type, 'level' => $level, 'title' => $title, 'message' => $msg, 'router_id' => $rid, 'is_read' => $read, 'created_at' => $ts($t)]);
}

// ------------------------------------------------------------------ inventory
foreach ([['راوتر TP-Link Archer C6', 'router', 'piece', 14, 5, 95], ['كابل شبكة CAT6 (متر)', 'cable', 'meter', 420, 100, 1.2], ['موزع PoE 24V', 'power', 'piece', 3, 4, 18],
          ['بطارية 100Ah', 'power', 'piece', 6, 2, 420], ['Ubiquiti LiteBeam 5AC', 'antenna', 'piece', 9, 3, 260]] as [$n, $c, $u, $q, $min, $cost]) {
    $iid = $ins($pg, 'inventory_items', ['name' => $n, 'category' => $c, 'unit' => $u, 'sku' => 'SKU-' . mt_rand(1000, 9999), 'track_serial' => 0, 'quantity' => $q, 'min_qty' => $min, 'unit_cost' => $cost, 'is_active' => 1, 'created_at' => $ts($now - 40 * 86400)]);
    $ins($pg, 'inventory_movements', ['item_id' => $iid, 'type' => 'in', 'qty' => $q + 4, 'balance' => $q + 4, 'unit_cost' => $cost, 'notes' => 'رصيد افتتاحي', 'employee_id' => 1, 'created_at' => $ts($now - 40 * 86400)]);
    $ins($pg, 'inventory_movements', ['item_id' => $iid, 'type' => 'out', 'qty' => 4, 'balance' => $q, 'subscriber_id' => $subs[mt_rand(0, 19)], 'notes' => 'تركيب', 'employee_id' => 1, 'created_at' => $ts($now - mt_rand(1, 20) * 86400)]);
}

// ------------------------------------------------------------------ outages, maintenance, expenses, partners
$ins($pg, 'outages', ['router_id' => $routers[3], 'area_id' => $areas[3], 'title' => 'انقطاع النصيرات', 'cause' => 'power', 'source' => 'auto', 'started_at' => $ts($now - 2700), 'affected' => 64, 'created_at' => $ts($now - 2700)]);
$ins($pg, 'outages', ['router_id' => $routers[1], 'area_id' => $areas[1], 'title' => 'انقطاع تل الهوى', 'cause' => 'fault', 'source' => 'auto', 'started_at' => $ts($now - 86400 - 720), 'ended_at' => $ts($now - 86400), 'affected' => 51, 'created_at' => $ts($now - 86400 - 720)]);
$ins($pg, 'outages', ['router_id' => null, 'area_id' => $areas[0], 'title' => 'صيانة البرج الرئيسي', 'cause' => 'maintenance', 'source' => 'manual', 'started_at' => $ts($now - 6 * 86400), 'ended_at' => $ts($now - 6 * 86400 + 5400), 'affected' => 120, 'created_by' => 1, 'created_at' => $ts($now - 6 * 86400)]);
foreach ([['تركيب راوتر لمشترك جديد', 'install', 'high', 'new', 1, $now + 86400], ['إصلاح رابط تل الهوى', 'repair', 'urgent', 'in_progress', 3, $now - 86400], ['صيانة دورية لبطاريات البرج', 'maintenance', 'normal', 'new', 3, $now + 4 * 86400],
          ['تبديل كابل الرمال', 'repair', 'normal', 'done', 3, $now - 3 * 86400]] as [$title, $type, $prio, $st, $assignee, $due]) {
    $ins($pg, 'maintenance_tasks', ['title' => $title, 'type' => $type, 'priority' => $prio, 'status' => $st, 'assignee_id' => $assignee, 'site_id' => $sites[mt_rand(0, 3)], 'router_id' => $routers[mt_rand(0, 5)],
        'location' => 'غزة', 'description' => 'تفاصيل المهمة ' . $title, 'due_on' => date('Y-m-d', $due), 'started_at' => $st !== 'new' ? $ts($now - 2 * 86400) : null, 'done_at' => $st === 'done' ? $ts($now - 86400) : null,
        'created_by' => 1, 'created_at' => $ts($now - 5 * 86400)]);
}
foreach ([['fuel', 180, 'سولار للمولد'], ['rent', 300, 'إيجار سطح برج الرمال'], ['provider', 1200, 'فاتورة المزوّد'], ['salaries', 900, 'راتب الفني'], ['equipment', 260, 'Ubiquiti LiteBeam']] as $k => [$c, $a, $desc]) {
    $ins($pg, 'expenses', ['category' => $c, 'amount' => $a, 'spent_on' => date('Y-m-d', $now - $k * 3 * 86400), 'description' => $desc, 'created_by' => 1, 'created_at' => $ts($now - $k * 3 * 86400)]);
}
$ins($pg, 'partners', ['name' => 'مدير النظام', 'share' => 60, 'created_at' => $ts($now - 30 * 86400)]);
$ins($pg, 'partners', ['name' => 'محمود سالم', 'share' => 40, 'created_at' => $ts($now - 30 * 86400)]);

// ------------------------------------------------------------------ audit log
foreach (['تسجيل دخول', 'توليد 60 كرت — باقة شهر', 'تجديد اشتراك أحمد محمود', 'بيع 10 كروت — بقالة أبو سمير', 'فصل المتصل 40000707'] as $k => $s) {
    $ins($pg, 'audit_log', ['employee_id' => 1, 'action' => ['auth.login', 'cards.generate', 'subscriber.renew', 'sale.create', 'session.disconnect'][$k], 'summary' => $s, 'ip' => '127.0.0.1', 'created_at' => $ts($now - $k * 5000)]);
}

extras($pg);
$pg->commit();
platform($galaxy, $pg);
echo "galaxy-net seeded: " . count($routers) . " routers, " . count($cardIds) . " cards, " . count($subs) . " subscribers\n";
