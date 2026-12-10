<?php
declare(strict_types=1);

/** Currencies offered to cafes, with Arabic and Latin symbols. */
final class Money
{
    public static function currencies(): array
    {
        // code => [name_ar, symbol_ar, symbol_en, decimals, position]
        return [
            'ILS' => ['شيكل', '₪', '₪', 0, 'after'],
            'USD' => ['دولار أمريكي', '$', '$', 2, 'before'],
            'EUR' => ['يورو', '€', '€', 2, 'before'],
            'JOD' => ['دينار أردني', 'د.أ', 'JOD', 2, 'after'],
            'SAR' => ['ريال سعودي', 'ر.س', 'SAR', 0, 'after'],
            'AED' => ['درهم إماراتي', 'د.إ', 'AED', 0, 'after'],
            'QAR' => ['ريال قطري', 'ر.ق', 'QAR', 0, 'after'],
            'KWD' => ['دينار كويتي', 'د.ك', 'KWD', 3, 'after'],
            'BHD' => ['دينار بحريني', 'د.ب', 'BHD', 3, 'after'],
            'OMR' => ['ريال عماني', 'ر.ع', 'OMR', 3, 'after'],
            'EGP' => ['جنيه مصري', 'ج.م', 'EGP', 0, 'after'],
            'LBP' => ['ليرة لبنانية', 'ل.ل', 'LBP', 0, 'after'],
            'SYP' => ['ليرة سورية', 'ل.س', 'SYP', 0, 'after'],
            'IQD' => ['دينار عراقي', 'د.ع', 'IQD', 0, 'after'],
            'TRY' => ['ليرة تركية', '₺', '₺', 0, 'after'],
            'MAD' => ['درهم مغربي', 'د.م', 'MAD', 0, 'after'],
            'TND' => ['دينار تونسي', 'د.ت', 'TND', 1, 'after'],
            'DZD' => ['دينار جزائري', 'د.ج', 'DZD', 0, 'after'],
            'LYD' => ['دينار ليبي', 'د.ل', 'LYD', 1, 'after'],
            'YER' => ['ريال يمني', 'ر.ي', 'YER', 0, 'after'],
            'SDG' => ['جنيه سوداني', 'ج.س', 'SDG', 0, 'after'],
            'GBP' => ['جنيه إسترليني', '£', '£', 2, 'before'],
        ];
    }

    /** Normalised currency settings for a cafe. */
    public static function settings(array $cur): array
    {
        $all = self::currencies();
        $code = isset($all[$cur['code'] ?? '']) ? $cur['code'] : 'ILS';
        [$name, $ar, $en, $dec, $pos] = $all[$code];
        return [
            'code'      => $code,
            'symbol_ar' => V::str($cur['symbol_ar'] ?? '', 8) ?: $ar,
            'symbol_en' => V::str($cur['symbol_en'] ?? '', 8) ?: $en,
            'decimals'  => V::int($cur['decimals'] ?? $dec, 0, 3, $dec),
            'position'  => V::enum($cur['position'] ?? $pos, ['before', 'after'], $pos),
        ];
    }

    public static function format(?float $amount, array $cur, string $lang): string
    {
        if ($amount === null) {
            return '';
        }
        $c = self::settings($cur);
        $whole = abs($amount - round($amount)) < 0.0005;
        $n = number_format($amount, $whole ? 0 : $c['decimals'], '.', ',');
        $sym = $lang === 'ar' ? $c['symbol_ar'] : $c['symbol_en'];
        return $c['position'] === 'before' ? $sym . $n : $n . ' ' . $sym;
    }
}
