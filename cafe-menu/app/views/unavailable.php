<?php
/** @var array $cafe */
$s = Cafe::settings($cafe);
$name = $cafe['name_ar'] ?: $cafe['name_en'];
$pageTitle = $name;
$logo = $cafe['logo_media_id'] ? Db::one('SELECT * FROM media WHERE id = ?', [$cafe['logo_media_id']]) : null;
$phone = $s['contact']['phone'] ?: $s['contact']['whatsapp'];
require __DIR__ . '/_head.php';
?>
<body>
<main>
  <?php if ($logo): ?><img class="logo-dot" src="<?= App::e(Images::url($logo, 320)) ?>" alt=""><?php endif; ?>
  <div class="brand"><?= App::e($name) ?></div>
  <h1>المنيو غير متاح <em>حالياً</em></h1>
  <p>Menu currently unavailable</p>
  <?php if ($phone): ?>
  <div class="contact"><a class="btn" href="tel:<?= App::e($phone) ?>" dir="ltr"><?= App::e($phone) ?></a></div>
  <?php endif; ?>
</main>
</body>
</html>
