<?php
declare(strict_types=1);
// Offline regression tests. Run in a fresh CLI process, passing the unpacked server directory.
namespace App\Core {
    final class Settings {
        public static array $data = [];
        public static function get($k, $d = null) { return self::$data[$k] ?? $d; }
        public static function bool($k) { return (bool) self::get($k); }
        public static function int($k, $d = 0) { return (int) self::get($k, $d); }
        public static function set($k, $v) { self::$data[$k] = $v; }
        public static function setMany($values) { foreach ($values as $k => $v) self::set($k, $v); }
    }
    final class Auth {
        public static string $permission = '';
        public static function can(string $p): bool { return $p === self::$permission; }
    }
}
namespace App\Services {
    final class Telegram {
        public static array $fail = [], $calls = [], $targets = ['101','202'];
        public static function enabled() { return (bool)self::$targets; }
        public static function chats() { return self::$targets; }
        public static function token() { return 'test'; }
        public static function send($to, $msg) {
            self::$calls[] = [$to, $msg];
            return !in_array($to, self::$fail, true);
        }
        public static function sendDocument($token, $chat, $path, $name, $caption) {
            if (!is_file($path)) throw new \Exception('no file');
            return ['ok' => self::send($chat, $name)];
        }
        public static function explain($r) { return 'simulated delivery error'; }
    }
    final class Digest {
        public static function telegram($title, $from, $to, $smart = false) { return $from . '/' . $to; }
    }
    final class MonthlyReport {
        public static bool $broken = false;
        public static function lastMonth($now) { return date('Y-m', strtotime('first day of last month', $now)); }
        public static function write($month, $path, $lang, $now) {
            if (self::$broken) throw new \Exception('simulated PDF render error');
            file_put_contents($path, 'TEST ONLY');
        }
        public static function caption(...$args) {return '';}
        public static function fileName($month) {return $month . '.pdf';}
    }
}
namespace {
    use App\Core\{Audit,Auth,Settings,Response,Lang,I18n};
    use App\Services\{AssistantActions,TelegramBot as Bot,Telegram as T,MonthlyReport as M};
    define('BASE_PATH', $argv[1] ?? '');
    define('STORAGE_PATH', sys_get_temp_dir().'/madix-regression-'.bin2hex(random_bytes(5)));
    date_default_timezone_set('Asia/Gaza');
    spl_autoload_register(static function ($class) {
        $p = BASE_PATH.'/app/'.str_replace('\\','/',substr($class,4)).'.php';
        if (is_file($p)) require $p;
    });
    require BASE_PATH.'/app/helpers.php';
    set_error_handler(static function ($n,$s,$f,$l) {
        if (error_reporting() & $n) throw new Exception("$s ($f:$l)");
    });
    function check(bool $ok, string $label): void {
        if (!$ok) throw new Exception("FAILED: $label");
        echo "PASS $label\n";
    }
    $t = strtotime('2026-12-01 09:00');
    $pdf = 'telegram.monthly_pdf';
    $last = 'telegram.last_monthly_pdf';
    Settings::$data = [$pdf=>true];
    check(Bot::scheduled($t-1) === [] && !T::$calls, 'not early');
    M::$broken = true;
    check(Bot::scheduled($t) === [] && !Settings::get($last) && !T::$calls, 'render failure not marked');
    M::$broken = false;
    check(Bot::scheduled($t+299) === [] && !T::$calls, 'retry throttle');
    T::$fail = ['202'];
    check(Bot::scheduled($t+300) === [] && !Settings::get($last) && count(T::$calls) === 2, 'partial');
    T::$fail = [];
    check(Bot::scheduled($t+1200) === ['monthly_pdf'] && Settings::get($last) === '2026-12', 'retry confirmed');
    check(T::$calls === [['101','2026-11.pdf'],['202','2026-11.pdf'],['202','2026-11.pdf']], 'no duplicate to successful chat');
    check(Bot::scheduled($t+1500) === [] && count(T::$calls) === 3, 'no repeat after completion');
    T::$fail = ['101'];
    check(!Bot::sendMonthlyPdf('2026-10',$t)['ok'] && count(T::$calls) === 5, 'manual partial');
    Settings::$data = [$pdf=>true];
    T::$calls = [];
    T::$fail = T::$targets;
    check(Bot::scheduled($t) === [] && !Settings::get($last), 'all deliveries failed');
    T::$targets = ['202'];
    T::$fail = [];
    check(Bot::scheduled($t+86400) === ['monthly_pdf'] && count(T::$calls) === 3 && T::$calls[2][0]==='202', 'next day respects removal');
    check(Bot::scheduled(strtotime('2027-01-01 09:00')) === ['monthly_pdf'] && T::$calls[3][1]==='2026-12.pdf','year boundary');
    Settings::$data = [];
    check(Bot::scheduled($t) === [] && count(T::$calls)===4,'disabled jobs');
    Settings::$data = ['telegram.report_daily'=>true,'telegram.report_weekly'=>true,'telegram.report_monthly'=>true,'telegram.weekly_day'=>2];
    T::$fail = ['202'];
    $late = strtotime('2026-12-01 23:59');
    check(Bot::scheduled($late)===[] && !Settings::get('telegram.last_daily') && !Settings::get('telegram.last_weekly') && !Settings::get('telegram.last_monthly'), 'text reports failed');
    T::$fail = [];
    check(Bot::scheduled($late+300)===['daily','weekly','monthly'] && array_slice(T::$calls,4,3)===array_slice(T::$calls,7,3),'text retry across midnight');
    check(Bot::scheduled($late+600)===[],'text jobs not duplicated');
    Settings::$data = ['telegram.report_weekly'=>true,'telegram.weekly_day'=>0];
    T::$fail = ['202'];
    $sunday = strtotime('2026-12-06 23:00');
    check(Bot::scheduled($sunday) === [], 'weekly delivery failure');
    T::$fail = [];
    check(Bot::scheduled(strtotime('2026-12-08 11:00')) === ['weekly']
        && end(T::$calls)[1] === '2026-11-30/2026-12-06', 'preserve weekly interval beyond Sunday');
    check(Bot::scheduled(strtotime('2026-12-13 22:00')) === ['weekly'], 'next weekly period');
    Auth::$permission = 'routers.control';
    check(!AssistantActions::allowed('router_reboot'), 'control alone does not allow reboot');
    Auth::$permission = 'routers.reboot';
    check(AssistantActions::allowed('router_reboot'), 'reboot grant');
    Lang::set('en');
    $name='باقة يومية <عائلة> "A"';
    $msg='توليد 10 كرت من باقة '.$name;
    $html=I18n::response(new Response(Audit::summary('cards.generate',$msg,true)))->body;
    check(str_contains($html, e($name)) && !str_contains($html,'<عائلة>') && str_contains($html,'Generated 10 cards'), 'English HTML escaped original name');
    $json=I18n::response(Response::json(['summary'=>Audit::summary('cards.generate',$msg)]))->body;
    check(str_contains(json_decode($json,true)['summary'],$name),'English JSON original name');
    Lang::set('ar');
    check(Audit::summary('cards.generate',$msg)===$msg && Audit::summary('cards.generate',$msg,true)===e($msg),'Arabic unchanged');
    check(!glob(STORAGE_PATH.'/tmp/*'), 'no report residue');
    foreach (glob(STORAGE_PATH.'/logs/*') as $f) unlink($f);
    foreach (['/tmp','/logs',''] as $sub) if (is_dir(STORAGE_PATH.$sub)) rmdir(STORAGE_PATH.$sub);
    echo "DONE\n";
}
