<?php
declare(strict_types=1);

/** Sessions, login, roles, CSRF and cafe-level access checks. */
final class Auth
{
    private const SESSION_DAYS = 30;
    private static bool $started = false;
    private static ?array $user = null;
    private static bool $loaded = false;

    public static function start(): void
    {
        if (self::$started) {
            return;
        }
        $life = self::SESSION_DAYS * 86400;
        ini_set('session.use_strict_mode', '1');
        ini_set('session.use_only_cookies', '1');
        ini_set('session.gc_maxlifetime', (string) $life);
        ini_set('session.gc_probability', '0');
        session_save_path(App::storage('sessions'));
        session_name((string) App::cfg('session_name', 'cmsid'));
        session_set_cookie_params([
            'lifetime' => $life,
            'path'     => '/',
            'secure'   => Http::isHttps(),
            'httponly' => true,
            'samesite' => 'Lax',
        ]);
        session_start();
        self::$started = true;
        if (empty($_SESSION['csrf'])) {
            $_SESSION['csrf'] = App::randomHex(24);
        }
    }

    public static function hasSessionCookie(): bool
    {
        return !empty($_COOKIE[(string) App::cfg('session_name', 'cmsid')]);
    }

    public static function csrf(): string
    {
        self::start();
        return (string) $_SESSION['csrf'];
    }

    /** Every state-changing API call must carry the token and come from this site. */
    public static function checkCsrf(): void
    {
        self::start();
        $sent = (string) ($_SERVER['HTTP_X_CSRF_TOKEN'] ?? '');
        if ($sent === '' || !hash_equals((string) $_SESSION['csrf'], $sent)) {
            throw new HttpError('انتهت صلاحية الصفحة، أعد تحميلها', 419);
        }
        $site = (string) ($_SERVER['HTTP_SEC_FETCH_SITE'] ?? '');
        if ($site !== '' && !in_array($site, ['same-origin', 'none'], true)) {
            throw new HttpError('طلب غير مسموح', 403);
        }
    }

    public static function user(): ?array
    {
        if (self::$loaded) {
            return self::$user;
        }
        self::$loaded = true;
        if (!self::hasSessionCookie()) {
            return null;
        }
        self::start();
        $uid = (int) ($_SESSION['uid'] ?? 0);
        if ($uid <= 0) {
            return null;
        }
        $u = Db::one("SELECT * FROM users WHERE id = ? AND status = 'active'", [$uid]);
        if (!$u || (int) ($_SESSION['pwv'] ?? 0) !== self::passwordVersion($u)) {
            unset($_SESSION['uid'], $_SESSION['impersonator']);
            return null;
        }
        if ($u['role'] !== 'super' && $u['cafe_id']) {
            $cafe = Db::one('SELECT status FROM cafes WHERE id = ?', [$u['cafe_id']]);
            if (!$cafe) {
                return null;
            }
        }
        self::$user = $u;
        return $u;
    }

    /** Changes when the password changes, so other sessions are signed out. */
    private static function passwordVersion(array $u): int
    {
        return (int) sprintf('%u', crc32((string) $u['password_hash']));
    }

    public static function require(): array
    {
        $u = self::user();
        if (!$u) {
            throw new HttpError('سجّل الدخول أولاً', 401);
        }
        return $u;
    }

    public static function requireSuper(): array
    {
        $u = self::require();
        if ($u['role'] !== 'super') {
            throw new HttpError('غير مسموح', 403);
        }
        return $u;
    }

    /**
     * Access to one cafe. $perm: 'view' | 'menu' (editors allowed) | 'manage' (owner/super only).
     * Returns the cafe row.
     */
    public static function cafe(int $cafeId, string $perm = 'view'): array
    {
        $u = self::require();
        $cafe = Db::one('SELECT * FROM cafes WHERE id = ?', [$cafeId]);
        if (!$cafe) {
            throw new HttpError('الكافيه غير موجود', 404);
        }
        if ($u['role'] === 'super') {
            return $cafe;
        }
        if ((int) $u['cafe_id'] !== $cafeId) {
            throw new HttpError('غير مسموح', 403);
        }
        if ($perm === 'manage' && $u['role'] !== 'owner') {
            throw new HttpError('هذه الصلاحية لصاحب الكافيه فقط', 403);
        }
        return $cafe;
    }

    public static function login(string $username, string $password): array
    {
        self::start();
        $ip = Http::ip();
        $username = strtolower(trim($username));
        $since = date('Y-m-d H:i:s', time() - 15 * 60);
        $byIp = (int) Db::val('SELECT COUNT(*) FROM login_attempts WHERE ip = ? AND ok = 0 AND created_at > ?', [$ip, $since]);
        $byUser = (int) Db::val('SELECT COUNT(*) FROM login_attempts WHERE username = ? AND ok = 0 AND created_at > ?', [$username, $since]);
        if ($byIp >= 10 || $byUser >= 6) {
            throw new HttpError('محاولات كثيرة، حاول بعد 15 دقيقة', 429);
        }
        $u = $username !== '' ? Db::one('SELECT * FROM users WHERE username = ?', [$username]) : null;
        $ok = $u && password_verify($password, (string) $u['password_hash']);
        if (!$ok) {
            // constant-ish time for unknown users
            if (!$u) {
                password_verify($password, '$2y$10$abcdefghijklmnopqrstuuJ8rYk1u7lJ8a9xR3Jm0pWmYkq2Gm3XK');
            }
        }
        Db::insert('login_attempts', ['ip' => $ip, 'username' => $username, 'ok' => $ok ? 1 : 0, 'created_at' => App::now()]);
        if (!$ok) {
            throw new HttpError('اسم المستخدم أو كلمة المرور غير صحيحة', 401);
        }
        if ($u['status'] !== 'active') {
            throw new HttpError('هذا الحساب موقوف', 403);
        }
        if (password_needs_rehash((string) $u['password_hash'], PASSWORD_DEFAULT)) {
            $hash = password_hash($password, PASSWORD_DEFAULT);
            Db::update('users', ['password_hash' => $hash], 'id = ?', [$u['id']]);
            $u['password_hash'] = $hash;
        }
        session_regenerate_id(true);
        $_SESSION = ['csrf' => App::randomHex(24), 'uid' => (int) $u['id'], 'pwv' => self::passwordVersion($u)];
        Db::update('users', ['last_login_at' => App::now()], 'id = ?', [$u['id']]);
        self::$user = $u;
        self::$loaded = true;
        Audit::log('login', '', $u['cafe_id'] ? (int) $u['cafe_id'] : null);
        self::cleanup();
        return $u;
    }

    public static function logout(): void
    {
        self::start();
        $_SESSION = [];
        if (ini_get('session.use_cookies')) {
            $p = session_get_cookie_params();
            setcookie(session_name(), '', ['expires' => time() - 42000, 'path' => $p['path'],
                'secure' => $p['secure'], 'httponly' => true, 'samesite' => 'Lax']);
        }
        session_destroy();
        self::$user = null;
    }

    /** Super admin acts as a cafe owner; the original admin is remembered. */
    public static function impersonate(array $target): void
    {
        $admin = self::requireSuper();
        session_regenerate_id(true);
        $_SESSION['impersonator'] = (int) $admin['id'];
        $_SESSION['uid'] = (int) $target['id'];
        $_SESSION['pwv'] = self::passwordVersion($target);
        $_SESSION['csrf'] = App::randomHex(24);
        self::$user = $target;
    }

    public static function stopImpersonating(): bool
    {
        self::start();
        $adminId = (int) ($_SESSION['impersonator'] ?? 0);
        if ($adminId <= 0) {
            return false;
        }
        $admin = Db::one("SELECT * FROM users WHERE id = ? AND role = 'super' AND status = 'active'", [$adminId]);
        if (!$admin) {
            self::logout();
            return false;
        }
        session_regenerate_id(true);
        $_SESSION = ['csrf' => App::randomHex(24), 'uid' => (int) $admin['id'], 'pwv' => self::passwordVersion($admin)];
        self::$user = $admin;
        return true;
    }

    public static function impersonator(): ?int
    {
        return self::hasSessionCookie() && !empty($_SESSION['impersonator']) ? (int) $_SESSION['impersonator'] : null;
    }

    /** Re-binds the current session after the user changed their own password. */
    public static function refreshPasswordVersion(array $u): void
    {
        self::start();
        $_SESSION['pwv'] = self::passwordVersion($u);
    }

    public static function hash(string $password): string
    {
        return password_hash($password, PASSWORD_DEFAULT);
    }

    public static function checkPasswordStrength(string $p): void
    {
        if (mb_strlen($p) < 8) {
            throw new HttpError('كلمة المرور يجب أن تكون 8 أحرف على الأقل', 422, ['password' => 'short']);
        }
        if (mb_strlen($p) > 200) {
            throw new HttpError('كلمة المرور طويلة جداً', 422, ['password' => 'long']);
        }
    }

    public static function generatePassword(int $len = 12): string
    {
        $chars = 'abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789';
        $out = '';
        for ($i = 0; $i < $len; $i++) {
            $out .= $chars[random_int(0, strlen($chars) - 1)];
        }
        return $out;
    }

    /** Housekeeping: old sessions and login attempts. */
    private static function cleanup(): void
    {
        if (random_int(1, 40) !== 1) {
            return;
        }
        Db::exec('DELETE FROM login_attempts WHERE created_at < ?', [date('Y-m-d H:i:s', time() - 7 * 86400)]);
        $limit = time() - self::SESSION_DAYS * 86400;
        foreach (glob(App::storage('sessions') . '/sess_*') ?: [] as $f) {
            if (@filemtime($f) < $limit) {
                @unlink($f);
            }
        }
    }

    /** Public view of a user (never the hash). */
    public static function publicUser(array $u): array
    {
        return [
            'id' => (int) $u['id'], 'role' => $u['role'], 'name' => $u['name'], 'username' => $u['username'],
            'phone' => $u['phone'], 'cafe_id' => $u['cafe_id'] !== null ? (int) $u['cafe_id'] : null,
            'status' => $u['status'], 'last_login_at' => $u['last_login_at'], 'created_at' => $u['created_at'],
        ];
    }
}
