<?php
/**
 * Public menu page. The table, details, basket and info panels are drawn by menu.js
 * from the JSON below; the server-rendered list is for search engines and no-JS visitors.
 * @var array $cafe @var array $data @var string $lang @var bool $preview @var ?string $blocked
 * @var bool $canEdit @var ?int $table
 */
$t = $data['theme'];
$s = Cafe::settings($cafe);
$c = $data['cafe'];
$name = Menu::pick($c['name'], $lang);
$dir = $lang === 'ar' ? 'rtl' : 'ltr';
$tagline = Menu::pick($c['tagline'], $lang);
$title = ($s['seo']['title_' . $lang] ?? '') ?: ($name . ($tagline !== '' ? ' — ' . $tagline : ($lang === 'ar' ? ' — المنيو' : ' — Menu')));
$desc = ($s['seo']['desc_' . $lang] ?? '') ?: (Menu::pick($c['about'], $lang) ?: $tagline);
$desc = mb_substr(preg_replace('/\s+/u', ' ', (string) $desc), 0, 170);
$url = Cafe::publicUrl($cafe);
$base = App::baseUrl();
$ogImage = null;
if ($c['cover']) {
    $ogImage = $c['cover']['lg'];
} else {
    foreach ($data['items'] as $it) {
        if ($it['img']) {
            $ogImage = $it['img']['lg'];
            break;
        }
    }
}
$icon = $c['logo'] ? $c['logo']['sm'] : App::asset('img/favicon.svg');
// header brand: logo and/or name, at the owner's chosen size (menu.js draws the same markup)
$logo = $c['logo'];
$brand = $c['brand'] ?? ['mode' => 'both', 'size' => 'm'];
$brandCls = 'brand sz-' . $brand['size'] . ($logo && $brand['mode'] === 'logo' ? ' logo-only' : '');
$logoSizes = $logo ? min(300, (int) round(60 * max(0.1, $logo['w'] / max(1, $logo['h'])))) . 'px' : '';
$cur = $data['currency'];
$byCat = [];
foreach ($data['items'] as $it) {
    $byCat[$it['cat']][] = $it;
}
$fmt = static fn (?float $p) => Money::format($p, $cur, $lang);
$schema = [
    '@context' => 'https://schema.org', '@type' => 'CafeOrCoffeeShop', 'name' => $name, 'url' => $url,
    'hasMenu' => ['@type' => 'Menu', 'name' => $lang === 'ar' ? 'المنيو' : 'Menu', 'hasMenuSection' => []],
];
if ($ogImage) {
    $schema['image'] = $base . $ogImage;
}
if (!empty($c['contact']['phone'])) {
    $schema['telephone'] = $c['contact']['phone'];
}
$addr = Menu::pick($c['address'], $lang);
if ($addr !== '') {
    $schema['address'] = $addr;
}
foreach ($data['categories'] as $cat) {
    $sec = ['@type' => 'MenuSection', 'name' => Menu::pick($cat['name'], $lang), 'hasMenuItem' => []];
    foreach ($byCat[$cat['id']] ?? [] as $it) {
        $mi = ['@type' => 'MenuItem', 'name' => Menu::pick($it['name'], $lang)];
        $d = Menu::pick($it['desc'], $lang);
        if ($d !== '') {
            $mi['description'] = $d;
        }
        $p = $it['price'] ?? ($it['sizes'][0]['price'] ?? null);
        if ($p !== null) {
            $mi['offers'] = ['@type' => 'Offer', 'price' => $p, 'priceCurrency' => $cur['code']];
        }
        $sec['hasMenuItem'][] = $mi;
    }
    $schema['hasMenu']['hasMenuSection'][] = $sec;
}
$tex = static fn (string $f) => App::asset('textures/' . $f . '.webp');
$jsonFlags = JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES | JSON_HEX_TAG | JSON_HEX_AMP | JSON_HEX_APOS | JSON_HEX_QUOT;
$boot = [
    'lang' => $lang, 'table' => $table, 'preview' => $preview, 'blocked' => $blocked, 'edit' => $canEdit,
    'textures' => ['table' => $tex('table-' . $t['table']), 'backdrop' => $t['backdrop'] !== 'plain' ? $tex('bg-' . $t['backdrop']) : null,
        'mat' => $tex('bg-linen')],
    'powered' => (bool) Settings::get('powered_by') ? ['name' => Settings::get('name_' . $lang) ?: Settings::get('name_ar'), 'url' => $base] : null,
];
?><!DOCTYPE html>
<html lang="<?= $lang ?>" dir="<?= $dir ?>" class="no-js">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title><?= App::e($title) ?></title>
<?php if ($desc !== ''): ?><meta name="description" content="<?= App::e($desc) ?>"><?php endif; ?>
<link rel="canonical" href="<?= App::e($url) ?>">
<meta property="og:type" content="restaurant.restaurant">
<meta property="og:title" content="<?= App::e($title) ?>">
<?php if ($desc !== ''): ?><meta property="og:description" content="<?= App::e($desc) ?>"><?php endif; ?>
<meta property="og:url" content="<?= App::e($url) ?>">
<?php if ($ogImage): ?><meta property="og:image" content="<?= App::e($base . $ogImage) ?>"><meta name="twitter:card" content="summary_large_image"><?php endif; ?>
<meta name="theme-color" content="<?= App::e($t['colors']['bg']) ?>">
<meta name="color-scheme" content="<?= Themes::isDark($t['colors']['bg']) ? 'dark' : 'light' ?>">
<link rel="icon" href="<?= App::e($icon) ?>">
<link rel="apple-touch-icon" href="<?= App::e($icon) ?>">
<link rel="preload" as="image" href="<?= App::e($boot['textures']['table']) ?>">
<link rel="stylesheet" href="<?= App::e(App::asset('fonts/fonts.css')) ?>">
<link rel="stylesheet" href="<?= App::e(App::asset('css/menu.css')) ?>">
<style>:root{<?= Themes::cssVars($t) ?>}</style>
<script type="application/ld+json"><?= json_encode($schema, $jsonFlags) ?></script>
</head>
<body class="fonts-<?= App::e($t['fonts']) ?> bd-<?= App::e($t['backdrop']) ?> motion-<?= App::e($t['motion']) ?><?= $t['mats'] ? ' has-mats' : '' ?><?= $t['centre'] ? ' has-centre' : '' ?><?= Themes::isDark($t['colors']['bg']) ? ' is-dark' : ' is-light' ?>">
<div class="backdrop" aria-hidden="true"<?= $boot['textures']['backdrop'] ? ' style="--bd:url(\'' . App::e($boot['textures']['backdrop']) . '\')"' : '' ?>></div>
<div id="menu" class="menu">
  <header class="top">
    <a class="<?= App::e($brandCls) ?>" href="<?= App::e($url) ?>">
      <?php if ($logo): ?><img class="brand-logo<?= $logo['alpha'] ? '' : ' solid' ?>" src="<?= App::e($logo['sm']) ?>" srcset="<?= App::e($logo['sm']) ?> 320w, <?= App::e($logo['md']) ?> 640w" sizes="<?= $logoSizes ?>" width="<?= (int) $logo['w'] ?>" height="<?= (int) $logo['h'] ?>" alt=""><?php endif; ?>
      <span class="brand-name"><?= App::e($name) ?></span>
    </a>
  </header>
  <main class="stage-wrap">
    <section id="list" class="list" aria-label="<?= $lang === 'ar' ? 'المنيو' : 'Menu' ?>">
      <div class="list-inner">
        <h1 class="list-title"><?= App::e($name) ?></h1>
        <?php if ($tagline !== ''): ?><p class="list-tagline"><?= App::e($tagline) ?></p><?php endif; ?>
        <?php foreach ($data['categories'] as $cat): ?>
        <section class="list-cat">
          <h2><?= App::e(Menu::pick($cat['name'], $lang)) ?></h2>
          <ul>
            <?php foreach ($byCat[$cat['id']] ?? [] as $it): ?>
            <li class="list-item">
              <?php if ($it['img']): ?><img src="<?= App::e($it['img']['sm']) ?>" alt="" loading="lazy" width="64" height="64"><?php endif; ?>
              <div class="li-text">
                <h3><?= App::e(Menu::pick($it['name'], $lang)) ?></h3>
                <?php $d = Menu::pick($it['desc'], $lang); if ($d !== ''): ?><p><?= App::e($d) ?></p><?php endif; ?>
              </div>
              <span class="li-price"><?= App::e($it['price'] !== null ? $fmt($it['price']) : ($it['sizes'] ? $fmt($it['sizes'][0]['price']) : '')) ?></span>
            </li>
            <?php endforeach; ?>
          </ul>
        </section>
        <?php endforeach; ?>
      </div>
    </section>
  </main>
</div>
<script type="application/json" id="menu-data"><?= json_encode($data, $jsonFlags) ?></script>
<script type="application/json" id="menu-boot"><?= json_encode($boot, $jsonFlags) ?></script>
<script type="module" src="<?= App::e(App::asset('js/menu.js')) ?>"></script>
</body>
</html>
