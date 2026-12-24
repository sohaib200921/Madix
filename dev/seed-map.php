<?php
declare(strict_types=1);

/*
 * Local test data for the network map (server 2.9.0 app tools): subscribers around their site, three plain routers
 * and links between them. Development only: it replaces the plain routers and their links. Run after dev/seed.php.
 *   php dev/seed-map.php /srv/madix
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
$pdo = Tenant::pdo($t);
$rows = static fn (string $sql): array => $pdo->query($sql)->fetchAll(PDO::FETCH_ASSOC);

$sites = [];
foreach ($rows('SELECT id, lat, lng FROM sites WHERE lat IS NOT NULL') as $s) {
    $sites[(int) $s['id']] = [(float) $s['lat'], (float) $s['lng']];
}
$n = 0;
$put = $pdo->prepare('UPDATE subscribers SET lat = ?, lng = ? WHERE id = ?');
foreach ($rows('SELECT id, site_id FROM subscribers ORDER BY id') as $s) {
    [$lat, $lng] = $sites[(int) $s['site_id']] ?? reset($sites);
    // حلقة حول البرج من 250 إلى 900 متر
    $a = mt_rand(0, 628) / 100;
    $r = mt_rand(250, 900) / 111320;
    $put->execute([round($lat + sin($a) * $r, 7), round($lng + cos($a) * $r / cos(deg2rad($lat)), 7), (int) $s['id']]);
    $n++;
}

$pdo->exec('DELETE FROM map_links');
$pdo->exec('DELETE FROM map_nodes');
$now = date('Y-m-d H:i:s');
$nodes = [];
$add = $pdo->prepare('INSERT INTO map_nodes (name, lat, lng, created_at, updated_at) VALUES (?, ?, ?, ?, ?)');
foreach ([['راوتر السوق', 31.5178, 34.4545], ['راوتر المدرسة', 31.5262, 34.4532], ['راوتر الميناء', 31.5222, 34.4322]] as [$name, $lat, $lng]) {
    $add->execute([$name, $lat, $lng, $now, $now]);
    $nodes[] = (int) $pdo->lastInsertId();
}
$link = $pdo->prepare('INSERT INTO map_links (a_type, a_id, b_type, b_id, type, capacity, label, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)');
foreach ([['site', 1, 'node', $nodes[1], 'cable', null, null], ['router', 7, 'node', $nodes[0], 'cable', '1 Gbps', 'كابل السوق'], ['site', 1, 'router', 7, 'fiber', '1 Gbps', null], ['site', 1, 'node', $nodes[2], 'other', null, null]] as $row) {
    $link->execute([...$row, $now]);
}
echo "subscribers on the map: $n, plain routers: " . count($nodes) . "\n";
