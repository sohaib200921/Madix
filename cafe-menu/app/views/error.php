<?php
/** @var int $code @var string $message */
$code = (int) ($code ?? 500);
$pageTitle = $code === 404 ? 'الصفحة غير موجودة' : 'خطأ';
require __DIR__ . '/_head.php';
?>
<body>
<main>
  <p class="code"><?= $code ?></p>
  <h1><?= $code === 404 ? 'الصفحة غير <em>موجودة</em>' : App::e($message ?? 'حدث خطأ') ?></h1>
  <?php if ($code === 404): ?><p>الرابط غير صحيح أو أن الصفحة لم تعد متاحة.</p><?php endif; ?>
  <div class="row"><a class="btn" href="/">الصفحة الرئيسية</a></div>
</main>
</body>
</html>
