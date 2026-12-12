<?php
declare(strict_types=1);

// PHP's built-in server (development): serve real files directly.
if (PHP_SAPI === 'cli-server') {
    $file = __DIR__ . (string) parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH);
    if (is_file($file) && substr($file, -4) !== '.php') {
        return false;
    }
}

require dirname(__DIR__) . '/app/bootstrap.php';

$path = Http::path();
$method = Http::method();

if (Http::isApi()) {
    // a café's own address serves its menu only: of the API, just the menu's view counter
    if ($path !== '/api/track' && Domains::site(Http::host()) !== null) {
        throw new HttpError('غير موجود', 404);
    }
    $router = new Router();
    foreach (['auth', 'cafe', 'admin', 'public'] as $group) {
        (require APP_ROOT . '/app/api/' . $group . '.php')($router);
    }
    if (!$router->dispatch($method, $path)) {
        throw new HttpError('غير موجود', 404);
    }
    return;
}

Pages::handle($path, $method);
