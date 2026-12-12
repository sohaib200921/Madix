<?php
declare(strict_types=1);

/**
 * Café web addresses. Every café keeps its link on the platform (menu.example.com/bayt); the admin can also give it
 *   - a subdomain of one of the platform's domains: bayt.menu.example.com
 *   - the café's own domain: baytalbunn.com (with www.baytalbunn.com too, which leads to it)
 *
 * On a server set up with the installer, a root helper (tools/server/tawla-domains) asks for the addresses to work on
 * with `php app/cli.php domains-queue`, checks that each one reaches this server, gets its HTTPS certificate, adds
 * its web server site and reports back with `domains-report`. A removed address (its row is deleted) is taken off the
 * server by the same helper. Without the helper, the admin turns an address on by hand once DNS and HTTPS work.
 */
final class Domains
{
    /** Subdomain names kept for the platform and for common services. */
    public const RESERVED = ['www', 'mail', 'email', 'smtp', 'imap', 'pop', 'pop3', 'ftp', 'sftp', 'ssh', 'vpn', 'ns', 'ns1', 'ns2', 'ns3', 'ns4',
        'mx', 'admin', 'administrator', 'panel', 'api', 'app', 'dashboard', 'login', 'setup', 'cpanel', 'whm', 'webmail', 'webdisk',
        'autodiscover', 'autoconfig', 'static', 'assets', 'cdn', 'uploads', 'status', 'root', 'server', 'host', 'localhost', 'support'];

    /** States: pending (waits for DNS or the certificate) · active · error (retried later). */
    public const STATES = ['pending', 'active', 'error'];

    private static ?array $active = null;
    private static array $byHost = [];

    /* ------------------------------------------------------------------ names */

    /** Lower-case ASCII host (an Arabic domain becomes punycode), without scheme, path, port or final dot; '' when not valid. */
    public static function normalize(string $raw): string
    {
        $s = trim(mb_strtolower($raw, 'UTF-8'));
        $s = (string) preg_replace('~^[a-z][a-z0-9+.\-]*://~', '', $s);
        $s = (string) (preg_split('~[/?#\s\\\\]~', $s)[0] ?? '');
        if (strpos($s, '@') !== false) {
            return '';
        }
        $s = (string) preg_replace('/:\d{1,5}$/', '', $s);
        $s = rtrim($s, '.');
        if ($s === '') {
            return '';
        }
        if (preg_match('/[^\x21-\x7e]/', $s)) {
            if (!function_exists('idn_to_ascii')) {
                return '';
            }
            $a = idn_to_ascii($s, IDNA_NONTRANSITIONAL_TO_ASCII, INTL_IDNA_VARIANT_UTS46);
            if (!is_string($a)) {
                return '';
            }
            $s = strtolower($a);
        }
        return self::validHost($s) ? $s : '';
    }

    /** A DNS host name of at least two labels with a real top-level domain (never an IP address). */
    public static function validHost(string $h): bool
    {
        if (strlen($h) < 4 || strlen($h) > 253) {
            return false;
        }
        $labels = explode('.', $h);
        if (count($labels) < 2) {
            return false;
        }
        foreach ($labels as $l) {
            if (!preg_match('/^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$/', $l)) {
                return false;
            }
        }
        return (bool) preg_match('/^(?:[a-z]{2,63}|xn--[a-z0-9-]{1,59})$/', (string) end($labels));
    }

    /** A subdomain name: English letters, digits and hyphens; '' when not valid. */
    public static function label(string $raw): string
    {
        $s = strtolower(trim($raw));
        return preg_match('/^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$/', $s) ? $s : '';
    }

    /** The host as people read it (an Arabic domain in Arabic letters). */
    public static function display(string $host): string
    {
        if (strpos($host, 'xn--') !== false && function_exists('idn_to_utf8')) {
            $u = idn_to_utf8($host, IDNA_NONTRANSITIONAL_TO_UNICODE, INTL_IDNA_VARIANT_UTS46);
            if (is_string($u) && $u !== '') {
                return $u;
            }
        }
        return $host;
    }

    /** The platform's own host (from base_url), '' when it is not set. */
    public static function platformHost(): string
    {
        $b = (string) App::cfg('base_url', '');
        return $b !== '' ? strtolower((string) parse_url($b, PHP_URL_HOST)) : '';
    }

    /** Domains under which cafés can get a subdomain: the platform's host, then the admin's own list. */
    public static function bases(): array
    {
        $list = [];
        $p = self::platformHost();
        if ($p !== '' && self::validHost($p)) {
            $list[] = $p;
        }
        foreach ((array) (Settings::get('domains') ?? []) as $d) {
            if (is_string($d) && self::validHost($d) && !in_array($d, $list, true)) {
                $list[] = $d;
            }
        }
        return $list;
    }

    /** Cleans the admin's list of domains (settings page). */
    public static function cleanBases($v): array
    {
        $out = [];
        $p = self::platformHost();
        foreach (is_array($v) ? $v : [] as $x) {
            $h = self::normalize((string) $x);
            if ($h !== '' && $h !== $p && !in_array($h, $out, true)) {
                $out[] = $h;
            }
            if (count($out) >= 20) {
                break;
            }
        }
        return $out;
    }

    /** Public IP addresses of this server (set by the installer), for the DNS instructions. */
    public static function serverIps(): array
    {
        $ips = array_values(array_filter((array) App::cfg('server_ips', []), static fn ($ip) => is_string($ip) && filter_var($ip, FILTER_VALIDATE_IP)));
        if (!$ips) {
            $a = (string) ($_SERVER['SERVER_ADDR'] ?? '');
            if (filter_var($a, FILTER_VALIDATE_IP, FILTER_FLAG_NO_PRIV_RANGE | FILTER_FLAG_NO_RES_RANGE)) {
                $ips[] = $a;
            }
        }
        return $ips;
    }

    /** Has the server helper asked for work in the last 10 minutes? */
    public static function workerSeen(): bool
    {
        $t = (string) Db::meta('domains_worker_at', '');
        return $t !== '' && strtotime($t) >= time() - 600;
    }

    /* ------------------------------------------------------------------ lookups */

    public static function forCafe(int $cafeId): ?array
    {
        return Db::one('SELECT * FROM domains WHERE cafe_id = ?', [$cafeId]);
    }

    /** Working (active) address of a café, null when it has none: one query per request for all cafés. */
    public static function activeHost(int $cafeId): ?string
    {
        if (self::$active === null) {
            self::$active = [];
            foreach (Db::all("SELECT cafe_id, host FROM domains WHERE state = 'active'") as $r) {
                self::$active[(int) $r['cafe_id']] = (string) $r['host'];
            }
        }
        return self::$active[$cafeId] ?? null;
    }

    /** The café behind a request host (its address, or the www form of it): ['cafe' => …, 'domain' => …] or null. */
    public static function site(string $host): ?array
    {
        if ($host === '' || $host === self::platformHost() || !self::validHost($host)) {
            return null;
        }
        if (!array_key_exists($host, self::$byHost)) {
            $d = Db::one('SELECT * FROM domains WHERE host = ?', [$host]);
            if (!$d && strncmp($host, 'www.', 4) === 0) {
                $d = Db::one('SELECT * FROM domains WHERE host = ? AND www = 1', [substr($host, 4)]);
            }
            $c = $d ? Db::one('SELECT * FROM cafes WHERE id = ?', [$d['cafe_id']]) : null;
            self::$byHost[$host] = $c ? ['cafe' => $c, 'domain' => $d] : null;
        }
        return self::$byHost[$host];
    }

    /** A request for a real domain that is neither the platform nor a café address (a stale or wrong DNS record). */
    public static function foreignHost(string $host): bool
    {
        $p = self::platformHost();
        return $p !== '' && $host !== '' && $host !== $p && self::validHost($host) && self::site($host) === null;
    }

    /** What the panels show about an address. */
    public static function out(?array $d): ?array
    {
        if (!$d) {
            return null;
        }
        return [
            'host' => $d['host'], 'display' => self::display((string) $d['host']), 'kind' => $d['kind'], 'www' => (bool) $d['www'],
            'state' => $d['state'], 'stage' => $d['stage'], 'message' => $d['message'], 'manual' => (bool) $d['manual'],
            'tries' => (int) $d['tries'], 'next_at' => $d['next_at'], 'checked_at' => $d['checked_at'], 'active_at' => $d['active_at'],
            'next_in' => $d['next_at'] ? max(0, (int) strtotime((string) $d['next_at']) - time()) : null,
            'created_at' => $d['created_at'], 'url' => 'https://' . $d['host'] . '/',
        ];
    }

    /** Everything the admin's address form needs. */
    public static function context(): array
    {
        return ['bases' => self::bases(), 'platform' => self::platformHost(), 'ips' => self::serverIps(), 'worker' => self::workerSeen()];
    }

    /* ------------------------------------------------------------------ changes */

    /**
     * Checks an address request for a café (null = new café) and returns what to store, or null for "platform link only".
     * $in: type path | sub | custom; label + base for a subdomain; host + www for the café's own domain.
     */
    public static function plan(?int $cafeId, array $in): ?array
    {
        $type = V::enum($in['type'] ?? 'path', ['path', 'sub', 'custom'], 'path');
        if ($type === 'path') {
            return null;
        }
        $www = false;
        if ($type === 'sub') {
            $label = self::label((string) ($in['label'] ?? ''));
            if ($label === '') {
                throw new HttpError('اكتب اسم النطاق الفرعي بأحرف إنجليزية وأرقام (ويمكن الشرطة -)', 422, ['label' => 'invalid']);
            }
            if (in_array($label, self::RESERVED, true)) {
                throw new HttpError('هذا الاسم محجوز للمنصة، اختر اسماً آخر', 422, ['label' => 'reserved']);
            }
            $base = strtolower(trim((string) ($in['base'] ?? '')));
            if (!in_array($base, self::bases(), true)) {
                throw new HttpError('اختر أحد نطاقاتك', 422, ['base' => 'invalid']);
            }
            $host = $label . '.' . $base;
            if (!self::validHost($host)) {
                throw new HttpError('الاسم طويل جداً', 422, ['label' => 'invalid']);
            }
            $kind = 'sub';
            $field = 'label';
        } else {
            $raw = (string) ($in['host'] ?? '');
            $host = self::normalize($raw);
            if ($host === '') {
                throw new HttpError('اكتب النطاق بشكل صحيح، مثل baytalbunn.com', 422, ['host' => 'invalid']);
            }
            $www = V::bool($in['www'] ?? false);
            // "www.cafe.com" means the café's domain is cafe.com, reached with or without www
            if (strncmp($host, 'www.', 4) === 0 && substr_count($host, '.') >= 2) {
                $host = substr($host, 4);
                $www = true;
            }
            $kind = 'custom';
            foreach (self::bases() as $b) {
                if ($host === $b) {
                    throw new HttpError('هذا نطاق المنصة نفسها، اختر «نطاق فرعي» أو نطاقاً آخر', 422, ['host' => 'platform']);
                }
                if (substr($host, -strlen($b) - 1) === '.' . $b) {
                    $kind = 'sub'; // a subdomain of the platform's domains typed by hand
                    $first = explode('.', $host)[0];
                    if (in_array($first, self::RESERVED, true) && substr_count(substr($host, 0, -strlen($b) - 1), '.') === 0) {
                        throw new HttpError('هذا الاسم محجوز للمنصة، اختر اسماً آخر', 422, ['host' => 'reserved']);
                    }
                    $www = false;
                }
            }
            $field = 'host';
        }
        $names = [$host];
        if ($www) {
            $names[] = 'www.' . $host;
        }
        if (in_array(self::platformHost(), $names, true)) {
            throw new HttpError('هذا نطاق المنصة نفسها', 422, [$field => 'platform']);
        }
        foreach (Db::all('SELECT cafe_id, host, www FROM domains') as $o) {
            if ($cafeId !== null && (int) $o['cafe_id'] === $cafeId) {
                continue;
            }
            $theirs = [(string) $o['host']];
            if ((int) $o['www']) {
                $theirs[] = 'www.' . $o['host'];
            }
            if (array_intersect($names, $theirs)) {
                throw new HttpError('هذا النطاق مستعمل لكافيه آخر', 422, [$field => 'taken']);
            }
        }
        return ['host' => $host, 'kind' => $kind, 'www' => $www];
    }

    /** Stores a café's address (a checked plan, or null to keep only the platform link). Returns the stored row. */
    public static function apply(int $cafeId, ?array $plan): ?array
    {
        $cur = self::forCafe($cafeId);
        $now = App::now();
        if ($plan === null) {
            if ($cur) {
                Db::exec('DELETE FROM domains WHERE id = ?', [$cur['id']]);
                Audit::log('domain_removed', (string) $cur['host'], $cafeId);
                self::changed();
            }
            return null;
        }
        if ($cur && $cur['host'] === $plan['host'] && (int) $cur['www'] === (int) $plan['www'] && $cur['kind'] === $plan['kind']) {
            return $cur;
        }
        if ($cur && $cur['host'] === $plan['host']) {
            // only "www" changed: a working address keeps working while its certificate gets the new names
            $row = ['www' => $plan['www'] ? 1 : 0, 'kind' => $plan['kind'], 'stage' => 'cert', 'message' => '', 'tries' => 0,
                'next_at' => $now, 'updated_at' => $now];
            if ($cur['state'] !== 'active') {
                $row['state'] = 'pending';
                $row['stage'] = 'dns';
            }
            Db::update('domains', $row, 'id = ?', [$cur['id']]);
        } else {
            Db::tx(static function () use ($cur, $cafeId, $plan, $now) {
                if ($cur) {
                    Db::exec('DELETE FROM domains WHERE id = ?', [$cur['id']]);
                }
                Db::insert('domains', ['cafe_id' => $cafeId, 'host' => $plan['host'], 'kind' => $plan['kind'], 'www' => $plan['www'] ? 1 : 0,
                    'state' => 'pending', 'stage' => 'dns', 'message' => '', 'tries' => 0, 'next_at' => $now, 'manual' => 0,
                    'created_at' => $now, 'updated_at' => $now]);
            });
        }
        Audit::log('domain_set', $plan['host'], $cafeId);
        self::changed();
        return self::forCafe($cafeId);
    }

    /** "Check now": the helper looks at the address on its next run (within a minute, at once on the installer's server). */
    public static function recheck(int $cafeId): ?array
    {
        $d = self::forCafe($cafeId);
        if ($d) {
            $row = ['next_at' => App::now(), 'manual' => 0, 'updated_at' => App::now()];
            if ($d['state'] === 'active' && (int) $d['manual']) {
                // a hand-made address handed over to the helper: it sets up the site and certificate
                $row += ['state' => 'pending', 'stage' => 'dns'];
            } elseif ($d['state'] === 'active') {
                $row['stage'] = 'cert';
            }
            Db::update('domains', $row, 'id = ?', [$d['id']]);
            self::changed();
        }
        return self::forCafe($cafeId);
    }

    /** The admin confirms the address works (DNS and HTTPS set up without the helper). */
    public static function activateByHand(int $cafeId): ?array
    {
        $d = self::forCafe($cafeId);
        if ($d) {
            Db::update('domains', ['state' => 'active', 'stage' => '', 'message' => '', 'manual' => 1, 'next_at' => null,
                'active_at' => $d['active_at'] ?: App::now(), 'updated_at' => App::now()], 'id = ?', [$d['id']]);
            Audit::log('domain_manual', (string) $d['host'], $cafeId);
            self::changed();
        }
        return self::forCafe($cafeId);
    }

    /** Forgets cached lookups and wakes the server helper (it watches this file). */
    public static function changed(): void
    {
        self::$active = null;
        self::$byHost = [];
        $f = App::storage('run/domains.trigger');
        if (!is_dir(dirname($f))) {
            @mkdir(dirname($f), 0770, true);
        }
        @file_put_contents($f, (string) time());
    }

    /* ------------------------------------------------------------------ the server helper */

    /** Addresses due for work (the helper's heartbeat too). */
    public static function queue(int $limit = 8): array
    {
        Db::setMeta('domains_worker_at', App::now());
        return Db::all('SELECT * FROM domains WHERE manual = 0 AND next_at IS NOT NULL AND next_at <= ? ORDER BY next_at, id LIMIT ' . max(1, $limit), [App::now()]);
    }

    /** Every address the server should serve (the helper removes the sites of all others). */
    public static function hosts(): array
    {
        return Db::all('SELECT id, host, www, manual, state, stage FROM domains ORDER BY id');
    }

    /**
     * Result of the helper's work on an address.
     *  active   site and certificate are ready
     *  dns      the address does not reach this server yet ($detail: what it points to)
     *  cert     the certificate could not be issued ($detail: the reason from Let's Encrypt)
     *  conflict another site on this server already answers for the address
     *  failed   the web server rejected the site settings (nothing changed on the server)
     */
    public static function report(int $id, string $result, string $detail = ''): bool
    {
        $d = Db::one('SELECT * FROM domains WHERE id = ?', [$id]);
        if (!$d) {
            return false;
        }
        $now = time();
        $at = static fn (int $sec) => date('Y-m-d H:i:s', $now + $sec);
        $detail = mb_substr(trim((string) preg_replace('/[\x00-\x1f\x7f]+/u', ' ', $detail)), 0, 300);
        $tries = (int) $d['tries'] + 1;
        $active = $d['state'] === 'active';
        // updated_at stays: it is when the admin last changed the address (the DNS wait grows from there)
        $row = ['checked_at' => App::now()];
        switch ($result) {
            case 'active':
                $row += ['state' => 'active', 'stage' => '', 'message' => '', 'tries' => 0, 'next_at' => null, 'active_at' => $d['active_at'] ?: App::now()];
                if (!$active) {
                    Audit::log('domain_active', (string) $d['host'], (int) $d['cafe_id']);
                }
                break;
            case 'dns':
                // quick checks while someone is setting up DNS, then less often
                $age = $now - (int) strtotime((string) $d['updated_at']);
                $wait = $age < 900 ? 60 : ($age < 7200 ? 300 : ($age < 172800 ? 1800 : 21600));
                $row += ['stage' => 'dns', 'message' => $detail, 'tries' => $tries, 'next_at' => $at($wait)];
                if (!$active) {
                    $row['state'] = 'pending';
                }
                break;
            case 'cert':
                // Let's Encrypt allows only a few failed tries an hour for a name
                $wait = $tries <= 1 ? 900 : ($tries === 2 ? 3600 : 21600);
                $row += ['stage' => 'cert', 'message' => $detail, 'tries' => $tries, 'next_at' => $at($wait)];
                if (!$active) {
                    $row['state'] = 'error';
                }
                break;
            case 'conflict':
                // another site on the server answers to this name: the café's address does not work, even if it did.
                // Looked at again every hour: once the other site lets the name go, the address is set up by itself.
                $row += ['state' => 'error', 'stage' => 'conflict', 'message' => $detail, 'tries' => $tries, 'next_at' => $at(3600)];
                break;
            default:
                $row += ['stage' => 'server', 'message' => $detail, 'tries' => $tries, 'next_at' => $at($tries <= 2 ? 600 : 3600)];
                if (!$active) {
                    $row['state'] = 'error';
                }
        }
        Db::update('domains', $row, 'id = ?', [$id]);
        self::$active = null;
        self::$byHost = [];
        return true;
    }
}
