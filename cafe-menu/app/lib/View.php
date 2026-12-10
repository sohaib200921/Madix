<?php
declare(strict_types=1);

final class View
{
    public static function page(string $name, array $vars = [], int $status = 200): void
    {
        if (!headers_sent()) {
            http_response_code($status);
            header('Content-Type: text/html; charset=utf-8');
        }
        $file = APP_ROOT . '/app/views/' . $name . '.php';
        extract($vars, EXTR_SKIP);
        require $file;
    }

    public static function e($v): string
    {
        return App::e($v);
    }
}
