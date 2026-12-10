<?php
/** @var array $settings @var ?array $demo */
$pageTitle = $settings['name_ar'] . ' — ' . $settings['tagline_ar'];
require __DIR__ . '/_head.php';
$wa = $settings['support_whatsapp'] ? preg_replace('/\D+/', '', $settings['support_whatsapp']) : '';
?>
<body>
<main>
  <div class="brand"><?php if ($settings['logo_url']): ?><img src="<?= App::e($settings['logo_url']) ?>" alt="<?= App::e($settings['name_ar']) ?>"><?php else: ?><?= App::e($settings['name_ar']) ?><?php endif; ?></div>
  <h1><?= App::e($settings['tagline_ar']) ?></h1>
  <p><?= App::e($settings['tagline_en']) ?></p>
  <div class="row">
    <?php if ($demo): ?><a class="btn primary" href="/demo">شاهد مثالاً</a><?php endif; ?>
    <?php if ($wa): ?><a class="btn" href="https://wa.me/<?= App::e($wa) ?>" rel="noopener">تواصل معنا</a><?php endif; ?>
    <a class="btn" href="/panel">الدخول</a>
  </div>
</main>
</body>
</html>
