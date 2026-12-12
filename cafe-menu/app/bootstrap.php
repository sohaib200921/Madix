<?php
declare(strict_types=1);

define('APP_ROOT', dirname(__DIR__));
// the installer writes VERSION (date and commit of the build)
define('APP_VERSION', is_file(APP_ROOT . '/VERSION') ? trim((string) file_get_contents(APP_ROOT . '/VERSION')) : '1.0.0');

spl_autoload_register(static function (string $class): void {
    $file = __DIR__ . '/lib/' . $class . '.php';
    if (preg_match('/^[A-Za-z]+$/', $class) && is_file($file)) {
        require $file;
    }
});

App::init(is_file(APP_ROOT . '/config.php') ? (array) require APP_ROOT . '/config.php' : []);
