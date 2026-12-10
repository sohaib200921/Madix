<?php
declare(strict_types=1);

/** First run: creates the first super admin. Protected by a key stored on the server. */
final class Setup
{
    public static function needed(): bool
    {
        return !Db::val("SELECT 1 FROM users WHERE role = 'super' LIMIT 1");
    }

    public static function keyFile(): string
    {
        return App::storage('setup-key.txt');
    }

    /** Key from config, or a random one written to storage/setup-key.txt. */
    public static function key(): string
    {
        $cfg = (string) App::cfg('setup_key', '');
        if ($cfg !== '') {
            return $cfg;
        }
        $f = self::keyFile();
        if (!is_file($f)) {
            $chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
            $k = '';
            for ($i = 0; $i < 12; $i++) {
                $k .= $chars[random_int(0, strlen($chars) - 1)];
            }
            file_put_contents($f, $k . "\n", LOCK_EX);
            @chmod($f, 0600);
        }
        return trim((string) file_get_contents($f));
    }

    public static function createAdmin(string $name, string $username, string $password): int
    {
        $name = V::str($name, 80);
        $u = V::username($username);
        if ($name === '') {
            throw new HttpError('الاسم مطلوب', 422, ['name' => 'required']);
        }
        if ($u === '') {
            throw new HttpError('اسم المستخدم: أحرف إنجليزية وأرقام فقط (3 أحرف على الأقل)', 422, ['username' => 'invalid']);
        }
        if (Db::val('SELECT 1 FROM users WHERE username = ?', [$u])) {
            throw new HttpError('اسم المستخدم مستعمل', 422, ['username' => 'taken']);
        }
        Auth::checkPasswordStrength($password);
        return Db::insert('users', ['role' => 'super', 'cafe_id' => null, 'name' => $name, 'username' => $u, 'phone' => '',
            'password_hash' => Auth::hash($password), 'status' => 'active', 'created_at' => App::now(), 'updated_at' => App::now()]);
    }
}
