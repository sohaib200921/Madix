<?php
declare(strict_types=1);

/** Platform-wide settings (owned by the super admin), stored as one JSON document. */
final class Settings
{
    private static ?array $cache = null;

    public static function defaults(): array
    {
        return [
            'name_ar'          => 'طاولة',
            'name_en'          => 'Tawla',
            'tagline_ar'       => 'منيو رقمي فاخر للمقاهي',
            'tagline_en'       => 'Elegant digital menus for cafés',
            'support_phone'    => '',
            'support_whatsapp' => '',
            'powered_by'       => true,
            'landing'          => true,
            'logo_url'         => '',
            'default_theme'    => 'walnut',
            'default_currency' => 'ILS',
            'bg_model'         => 'silueta',
            'expiry_warn_days' => 14,
            // the admin's domains: a café can get a subdomain of any of them (besides the platform's own host)
            'domains'          => [],
        ];
    }

    public static function all(): array
    {
        if (self::$cache === null) {
            self::$cache = App::decode((string) Db::meta('settings', '{}')) + self::defaults();
        }
        return self::$cache;
    }

    public static function get(string $key)
    {
        return self::all()[$key] ?? null;
    }

    public static function save(array $values): array
    {
        $cur = self::all();
        $d = self::defaults();
        foreach ($values as $k => $v) {
            if (!array_key_exists($k, $d)) {
                continue;
            }
            if ($k === 'domains') {
                $cur[$k] = Domains::cleanBases($v);
            } elseif (is_bool($d[$k])) {
                $cur[$k] = V::bool($v);
            } elseif (is_int($d[$k])) {
                $cur[$k] = V::int($v, 1, 365, $d[$k]);
            } elseif (in_array($k, ['support_phone', 'support_whatsapp'], true)) {
                $cur[$k] = V::phone($v);
            } elseif ($k === 'default_theme') {
                $cur[$k] = array_key_exists((string) $v, Themes::presets()) ? (string) $v : $d[$k];
            } elseif ($k === 'default_currency') {
                $cur[$k] = array_key_exists((string) $v, Money::currencies()) ? (string) $v : $d[$k];
            } elseif ($k === 'bg_model') {
                $cur[$k] = in_array($v, BgRemove::MODELS, true) ? $v : $d[$k];
            } else {
                $cur[$k] = V::str($v, 160);
            }
        }
        Db::setMeta('settings', App::json($cur));
        self::$cache = $cur;
        return $cur;
    }

    public static function setLogo(string $url): void
    {
        $cur = self::all();
        $cur['logo_url'] = $url;
        Db::setMeta('settings', App::json($cur));
        self::$cache = $cur;
    }
}
