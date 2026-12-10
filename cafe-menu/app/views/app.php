<?php
/** Dashboard shell (Vue app). */
$s = Settings::all();
$panelVersion = 0;
foreach (glob(APP_ROOT . '/public/assets/panel/*.{js,css}', GLOB_BRACE) ?: [] as $f) {
    $panelVersion = max($panelVersion, (int) filemtime($f));
}
$tex = static fn (string $f) => App::asset('textures/' . $f . '.webp');
$tables = [];
foreach (Themes::TABLES as $t) {
    $tables[$t] = $tex('table-' . $t);
}
$backdrops = [];
foreach (Themes::BACKDROPS as $b) {
    $backdrops[$b] = $b === 'plain' ? '' : $tex('bg-' . $b);
}
$boot = [
    'vue' => App::asset('vendor/vue.esm-browser.prod.js'),
    'sortable' => App::asset('vendor/sortable.min.js'),
    'qr' => App::asset('vendor/qrcode.js'),
    'v' => APP_VERSION,
    'pv' => (string) ($panelVersion ?: APP_VERSION),
    'tex' => ['table' => $tables, 'backdrop' => $backdrops],
    'tables' => Themes::TABLES,
    'backdrops' => Themes::BACKDROPS,
    'fonts' => Themes::fontStacks(),
];
?><!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta name="theme-color" content="#f5f2ed">
<meta name="robots" content="noindex">
<meta name="referrer" content="same-origin">
<title><?= App::e($s['name_ar']) ?> — لوحة التحكم</title>
<link rel="icon" href="<?= App::e(App::asset('img/favicon.svg')) ?>" type="image/svg+xml">
<link rel="stylesheet" href="<?= App::e(App::asset('fonts/fonts.css')) ?>">
<link rel="stylesheet" href="<?= App::e(App::asset('panel/panel.css')) ?>">
<link rel="modulepreload" href="<?= App::e($boot['vue']) ?>">
</head>
<body>
<div id="app"><div class="boot"><span class="spinner"></span></div></div>
<script type="application/json" id="boot"><?= json_encode($boot, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE | JSON_HEX_TAG | JSON_HEX_AMP) ?></script>
<script type="module" src="<?= App::e(App::asset('panel/app.js')) ?>"></script>
</body>
</html>
