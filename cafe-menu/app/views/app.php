<?php
/** Dashboard shell (Vue app). */
$s = Settings::all();
?><!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta name="theme-color" content="#f6f3ee">
<meta name="robots" content="noindex">
<title><?= App::e($s['name_ar']) ?> — لوحة التحكم</title>
<link rel="icon" href="<?= App::e(App::asset('img/favicon.svg')) ?>" type="image/svg+xml">
<link rel="stylesheet" href="<?= App::e(App::asset('fonts/fonts.css')) ?>">
<link rel="stylesheet" href="<?= App::e(App::asset('panel/panel.css')) ?>">
<link rel="modulepreload" href="<?= App::e(App::asset('vendor/vue.esm-browser.prod.js')) ?>">
</head>
<body>
<div id="app"><div class="boot"><span class="spinner"></span></div></div>
<script type="application/json" id="boot"><?= json_encode(['vue' => App::asset('vendor/vue.esm-browser.prod.js'), 'sortable' => App::asset('vendor/sortable.min.js'), 'qr' => App::asset('vendor/qrcode.js'), 'v' => APP_VERSION], JSON_UNESCAPED_SLASHES | JSON_HEX_TAG | JSON_HEX_AMP) ?></script>
<script type="module" src="<?= App::e(App::asset('panel/app.js')) ?>"></script>
</body>
</html>
