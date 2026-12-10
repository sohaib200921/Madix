<?php
declare(strict_types=1);

final class Audit
{
    public static function log(string $action, string $detail = '', ?int $cafeId = null): void
    {
        try {
            $u = Auth::user();
            $imp = Auth::impersonator();
            if ($imp) {
                $detail = trim($detail . ' (بواسطة المسؤول)');
            }
            Db::insert('audit_log', [
                'user_id'    => $imp ?: ($u ? (int) $u['id'] : null),
                'cafe_id'    => $cafeId,
                'action'     => substr($action, 0, 60),
                'detail'     => mb_substr($detail, 0, 500),
                'ip'         => Http::ip(),
                'created_at' => App::now(),
            ]);
        } catch (Throwable $e) {
            App::log('audit failed: ' . $e->getMessage());
        }
    }
}
