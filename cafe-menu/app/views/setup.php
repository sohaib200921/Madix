<?php
/** @var string $csrf */
$pageTitle = 'الإعداد الأول';
require __DIR__ . '/_head.php';
?>
<body>
<main>
  <div class="card">
    <div class="brand"><?= App::e(Settings::get('name_ar')) ?></div>
    <h1>حساب <em>المسؤول</em></h1>
    <form id="setup" data-csrf="<?= App::e($csrf) ?>" autocomplete="off">
      <label>مفتاح الإعداد <small>(storage/setup-key.txt)</small>
        <input name="key" dir="ltr" required autocomplete="off" spellcheck="false"></label>
      <label>الاسم<input name="name" required maxlength="80"></label>
      <label>اسم المستخدم<input name="username" dir="ltr" required minlength="3" maxlength="40" pattern="[A-Za-z0-9._\-]+" autocomplete="username"></label>
      <label>كلمة المرور<input name="password" type="password" dir="ltr" required minlength="8" autocomplete="new-password"></label>
      <p class="err" id="err" role="alert"></p>
      <button class="btn primary" type="submit">إنشاء الحساب</button>
    </form>
  </div>
</main>
<script src="<?= App::e(App::asset('js/setup.js')) ?>" defer></script>
</body>
</html>
