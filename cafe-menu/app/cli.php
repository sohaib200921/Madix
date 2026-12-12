<?php
declare(strict_types=1);

/**
 * Command line tasks (run as the web server user):
 *   php app/cli.php create-admin <username> [--name=NAME] [--password=PASS]    (or the password in TAWLA_PASSWORD)
 *   php app/cli.php reset-password <username> [--password=PASS]
 *   php app/cli.php demo [--slug=demo] [--owner=demo] [--password=PASS]
 *   php app/cli.php backup
 *   php app/cli.php status
 *   php app/cli.php domains                                  café addresses and their state
 * Used by the server's address helper (tools/server/tawla-domains):
 *   php app/cli.php domains-queue                            addresses due for work: id host www state stage (tab separated)
 *   php app/cli.php domains-hosts                            every address the server should serve: id host www manual state stage
 *   php app/cli.php domains-report <id> <result> [detail]    active | dns | cert | conflict | failed
 */
if (PHP_SAPI !== 'cli') {
    http_response_code(404);
    exit;
}
require __DIR__ . '/bootstrap.php';
restore_exception_handler();

$args = array_slice($argv, 1);
$cmd = array_shift($args) ?? '';
$opts = [];
$pos = [];
foreach ($args as $a) {
    if (preg_match('/^--([a-z\-]+)=(.*)$/s', $a, $m)) {
        $opts[$m[1]] = $m[2];
    } else {
        $pos[] = $a;
    }
}
$out = static function (string $s): void {
    fwrite(STDOUT, $s . "\n");
};
$fail = static function (string $s): void {
    fwrite(STDERR, $s . "\n");
    exit(1);
};

try {
    switch ($cmd) {
        case 'create-admin':
            $username = $pos[0] ?? '';
            // the password: --password=…, or TAWLA_PASSWORD (kept out of the process list), or a new one
            $password = $opts['password'] ?? ((string) getenv('TAWLA_PASSWORD') ?: Auth::generatePassword(12));
            Setup::createAdmin($opts['name'] ?? 'Admin', $username, $password);
            @unlink(Setup::keyFile());
            $out('username: ' . V::username($username));
            $out('password: ' . $password);
            break;

        case 'reset-password':
            $u = Db::one('SELECT * FROM users WHERE username = ?', [V::username($pos[0] ?? '')]);
            if (!$u) {
                $fail('user not found');
            }
            $password = $opts['password'] ?? ((string) getenv('TAWLA_PASSWORD') ?: Auth::generatePassword(12));
            Auth::checkPasswordStrength($password);
            Db::update('users', ['password_hash' => Auth::hash($password), 'status' => 'active', 'updated_at' => App::now()], 'id = ?', [$u['id']]);
            Db::exec('DELETE FROM login_attempts WHERE username = ?', [$u['username']]);
            $out('username: ' . $u['username']);
            $out('password: ' . $password);
            break;

        case 'demo':
            $slug = V::slug($opts['slug'] ?? 'demo');
            if (!V::validSlug($slug) && $slug !== 'demo') {
                $fail('invalid slug');
            }
            if (Db::val('SELECT 1 FROM cafes WHERE slug = ?', [$slug])) {
                $fail('a cafe with this slug already exists');
            }
            $owner = V::username($opts['owner'] ?? $slug) ?: 'demo';
            if (Db::val('SELECT 1 FROM users WHERE username = ?', [$owner])) {
                $fail('username already exists: ' . $owner);
            }
            $password = $opts['password'] ?? Auth::generatePassword(10);
            $tpl = json_decode((string) file_get_contents(APP_ROOT . '/app/templates/demo/template.json'), true);
            $id = Cafe::create(['slug' => $slug, 'name_ar' => (string) ($tpl['cafe']['name_ar'] ?? 'كافيه'),
                'name_en' => (string) ($tpl['cafe']['name_en'] ?? 'Café'), 'expires_at' => null]);
            Db::insert('users', ['role' => 'owner', 'cafe_id' => $id, 'name' => 'Demo', 'username' => $owner, 'phone' => '',
                'password_hash' => Auth::hash($password), 'status' => 'active', 'created_at' => App::now(), 'updated_at' => App::now()]);
            Backup::applyTemplate($id, 'demo');
            $out('menu: ' . App::baseUrl() . '/' . $slug);
            $out('username: ' . $owner);
            $out('password: ' . $password);
            break;

        case 'backup':
            $b = Backup::create();
            $out(Backup::dir() . '/' . $b['name'] . ' (' . round($b['size'] / 1048576, 1) . ' MB)');
            break;

        case 'status':
            $out('version: ' . APP_VERSION);
            $out('php: ' . PHP_VERSION);
            $out('setup needed: ' . (Setup::needed() ? 'yes' : 'no'));
            $out('cafes: ' . Db::val('SELECT COUNT(*) FROM cafes'));
            $out('background removal: ' . json_encode(BgRemove::status()));
            $out('addresses: ' . Db::val('SELECT COUNT(*) FROM domains') . ' (working: ' . Db::val("SELECT COUNT(*) FROM domains WHERE state = 'active'") . ')');
            break;

        case 'domains':
            $rows = Db::all('SELECT d.*, c.slug FROM domains d JOIN cafes c ON c.id = d.cafe_id ORDER BY d.id');
            if (!$rows) {
                $out('no café addresses');
            }
            foreach ($rows as $d) {
                $out(sprintf('%-40s %-16s %-8s %-9s %s', $d['host'] . ((int) $d['www'] ? ' (+www)' : ''), $d['slug'], $d['state'],
                    $d['stage'] ?: '-', $d['message']));
            }
            break;

        case 'domains-queue':
            foreach (Domains::queue() as $d) {
                $out(implode("\t", [(int) $d['id'], $d['host'], (int) $d['www'], $d['state'], $d['stage'] ?: '-']));
            }
            break;

        case 'domains-hosts':
            foreach (Domains::hosts() as $d) {
                $out(implode("\t", [(int) $d['id'], $d['host'], (int) $d['www'], (int) $d['manual'], $d['state'], $d['stage'] ?: '-']));
            }
            break;

        case 'domains-report':
            $result = (string) ($pos[1] ?? '');
            if (!in_array($result, ['active', 'dns', 'cert', 'conflict', 'failed'], true)) {
                $fail('usage: domains-report <id> active|dns|cert|conflict|failed [detail]');
            }
            if (!Domains::report((int) ($pos[0] ?? 0), $result, implode(' ', array_slice($pos, 2)))) {
                $fail('no such address');
            }
            break;

        default:
            $out("commands: create-admin, reset-password, demo, backup, status, domains");
            exit($cmd === '' ? 0 : 1);
    }
} catch (HttpError $e) {
    $fail($e->getMessage());
} catch (Throwable $e) {
    $fail(get_class($e) . ': ' . $e->getMessage());
}
