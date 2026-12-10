<?php
/** Shared <head> for the simple pages. Expects $pageTitle. */
?><!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta name="theme-color" content="#14161c">
<title><?= App::e($pageTitle ?? '') ?></title>
<link rel="icon" href="<?= App::e(App::asset('img/favicon.svg')) ?>" type="image/svg+xml">
<link rel="stylesheet" href="<?= App::e(App::asset('fonts/fonts.css')) ?>">
<link rel="stylesheet" href="<?= App::e(App::asset('css/page.css')) ?>">
</head>
