<?php
declare(strict_types=1);

/**
 * Stores edited images. The browser sends:
 *   original  photo as picked (already reduced to <= 2400 px), kept for re-editing
 *   final     the edited result (PNG with transparency when cut out or round)
 *   mask      optional cut-out mask (PNG, white = keep)
 * Everything is decoded and re-encoded with GD, so no uploaded bytes are served as-is.
 */
final class Images
{
    public const SIZES = [1200, 640, 320];
    private const MAX_SIDE = 4096;

    public static function url(?array $m, int $size = 640): ?string
    {
        if (!$m) {
            return null;
        }
        $size = in_array($size, self::SIZES, true) ? $size : 640;
        return App::uploadsUrl($m['dir'] . '/' . $size . '.' . (int) $m['ver'] . '.webp');
    }

    public static function publicMedia(?array $m): ?array
    {
        if (!$m) {
            return null;
        }
        return [
            'id' => (int) $m['id'], 'kind' => $m['kind'], 'cutout' => (bool) $m['cutout'], 'shape' => $m['shape'],
            'w' => (int) $m['width'], 'h' => (int) $m['height'],
            'url' => self::url($m, 640), 'url_lg' => self::url($m, 1200), 'url_sm' => self::url($m, 320),
            'original' => App::uploadsUrl($m['dir'] . '/' . basename(self::origFile(App::uploads((string) $m['dir']), (int) $m['ver']) ?? 'orig.' . (int) $m['ver'] . '.jpg')),
            'mask' => $m['cutout'] ? App::uploadsUrl($m['dir'] . '/mask.' . (int) $m['ver'] . '.png') : null,
            'edit' => App::decode($m['edit']), 'bytes' => (int) $m['bytes'], 'created_at' => $m['created_at'],
        ];
    }

    /** Creates (or, with $existing, replaces) a media record from the uploaded files. */
    public static function save(int $cafeId, string $kind, array $edit, ?array $existing = null): array
    {
        return self::store($cafeId, $kind, $edit, $existing,
            self::readUpload('final', true), self::readUpload('original', false), self::readUpload('mask', false));
    }

    private static function store(int $cafeId, string $kind, array $edit, ?array $existing, string $final, ?string $original, ?string $maskFile): array
    {
        @ini_set('memory_limit', '384M');
        @set_time_limit(120);
        $cutout = V::bool($edit['cutout'] ?? false) && $maskFile !== null;
        $shape = V::enum($edit['shape'] ?? 'square', ['square', 'circle', 'original'], 'square');

        $dirRel = $existing ? (string) $existing['dir'] : $cafeId . '/' . App::randomHex(8);
        $dirAbs = App::uploads($dirRel);
        if (!is_dir($dirAbs) && !mkdir($dirAbs, 0775, true) && !is_dir($dirAbs)) {
            throw new RuntimeException('cannot create ' . $dirAbs);
        }
        $ver = $existing ? (int) $existing['ver'] + 1 : 1;
        $written = [];
        try {
            $img = self::decode($final);
            $transparent = $cutout || $shape === 'circle' || self::hasTransparency($img);
            // logos keep their alpha channel even when the sampling grid misses a transparent spot
            $keepAlpha = $transparent || $kind === 'logo';
            $w = imagesx($img);
            $h = imagesy($img);
            $bytes = 0;
            foreach (self::SIZES as $size) {
                $res = self::resize($img, $size, $keepAlpha);
                $path = $dirAbs . '/' . $size . '.' . $ver . '.webp';
                if (!imagewebp($res, $path, $size >= 1200 ? 84 : 82)) {
                    throw new RuntimeException('webp encode failed');
                }
                $written[] = $path;
                $bytes += filesize($path);
                if ($res !== $img) {
                    imagedestroy($res);
                }
            }
            imagedestroy($img);

            if ($original !== null) {
                $o = self::limit(self::decode($original), 2400);
                if (self::hasTransparency($o)) {
                    // a transparent original (a PNG logo) stays PNG so re-editing keeps its transparency
                    $path = $dirAbs . '/orig.' . $ver . '.png';
                    imagepng($o, $path, 6);
                    imagedestroy($o);
                } else {
                    $flat = self::flatten($o);
                    $path = $dirAbs . '/orig.' . $ver . '.jpg';
                    imagejpeg($flat, $path, 88);
                    imagedestroy($flat);
                }
                $written[] = $path;
                $bytes += filesize($path);
            } elseif ($existing) {
                $old = self::origFile($dirAbs, (int) $existing['ver']);
                if ($old !== null) {
                    $path = $dirAbs . '/orig.' . $ver . '.' . pathinfo($old, PATHINFO_EXTENSION);
                    copy($old, $path);
                    $written[] = $path;
                }
            }
            if ($cutout) {
                $m = self::decode($maskFile);
                $m = self::limit($m, 2400);
                imagefilter($m, IMG_FILTER_GRAYSCALE);
                $path = $dirAbs . '/mask.' . $ver . '.png';
                imagepng($m, $path, 6);
                $written[] = $path;
                imagedestroy($m);
            }
        } catch (Throwable $e) {
            foreach ($written as $f) {
                @unlink($f);
            }
            if (!$existing) {
                @rmdir($dirAbs);
            }
            if ($e instanceof HttpError) {
                throw $e;
            }
            App::log('image save failed: ' . $e->getMessage());
            throw new HttpError('تعذّر حفظ الصورة، جرّب صورة أخرى', 422);
        }

        $editStore = self::cleanEdit($edit, $cutout, $shape) + ['alpha' => $transparent];
        $row = [
            'kind' => $kind, 'width' => $w, 'height' => $h, 'cutout' => $cutout ? 1 : 0, 'shape' => $shape,
            'edit' => App::json($editStore), 'bytes' => $bytes, 'ver' => $ver, 'updated_at' => App::now(),
        ];
        if ($existing) {
            Db::update('media', $row, 'id = ?', [$existing['id']]);
            self::removeVersion($dirAbs, (int) $existing['ver']);
            $id = (int) $existing['id'];
        } else {
            $row += ['cafe_id' => $cafeId, 'dir' => $dirRel, 'created_at' => App::now()];
            $id = Db::insert('media', $row);
        }
        return Db::one('SELECT * FROM media WHERE id = ?', [$id]);
    }

    /** Saves image files already on disk as a fresh media record (templates and imports). */
    public static function importFile(int $cafeId, string $kind, string $finalPath, ?string $origPath, ?string $maskPath, array $edit): array
    {
        $read = static function (?string $p): ?string {
            if (!$p || !is_file($p)) {
                return null;
            }
            $mime = (new finfo(FILEINFO_MIME_TYPE))->file($p);
            return in_array($mime, ['image/jpeg', 'image/png', 'image/webp'], true) ? (string) file_get_contents($p) : null;
        };
        $final = $read($finalPath);
        if ($final === null) {
            throw new HttpError('صورة غير صالحة', 422);
        }
        return self::store($cafeId, $kind, $edit, null, $final, $read($origPath), $read($maskPath));
    }

    /** Platform logo for the landing page and dashboards. Returns its URL. */
    public static function platformLogo(): string
    {
        $img = self::limit(self::decode((string) self::readUpload('final', true)), 512);
        $dir = App::uploads('platform');
        if (!is_dir($dir) && !mkdir($dir, 0775, true) && !is_dir($dir)) {
            throw new RuntimeException('cannot create ' . $dir);
        }
        $name = 'logo-' . App::randomHex(4) . '.webp';
        if (!imagewebp($img, $dir . '/' . $name, 90)) {
            throw new HttpError('تعذّر حفظ الشعار', 422);
        }
        imagedestroy($img);
        foreach (glob($dir . '/logo-*.webp') ?: [] as $f) {
            if (basename($f) !== $name) {
                @unlink($f);
            }
        }
        return App::uploadsUrl('platform/' . $name);
    }

    /** Path of the original kept for re-editing (PNG when it has transparency, otherwise JPEG). */
    public static function origFile(string $dirAbs, int $ver): ?string
    {
        foreach (['png', 'jpg'] as $ext) {
            $p = $dirAbs . '/orig.' . $ver . '.' . $ext;
            if (is_file($p)) {
                return $p;
            }
        }
        return null;
    }

    public static function delete(array $m): void
    {
        $dir = App::uploads((string) $m['dir']);
        if (is_dir($dir) && preg_match('~^\d+/[a-f0-9]{16}$~', (string) $m['dir'])) {
            foreach (glob($dir . '/*') ?: [] as $f) {
                @unlink($f);
            }
            @rmdir($dir);
        }
        Db::exec('DELETE FROM media WHERE id = ?', [$m['id']]);
    }

    private static function removeVersion(string $dir, int $ver): void
    {
        foreach (glob($dir . '/*.' . $ver . '.*') ?: [] as $f) {
            @unlink($f);
        }
    }

    private static function cleanEdit(array $e, bool $cutout, string $shape): array
    {
        $adj = [];
        foreach (['brightness', 'contrast', 'saturation', 'warmth', 'sharpness', 'exposure'] as $k) {
            $adj[$k] = V::int($e['adjust'][$k] ?? 0, -100, 100, 0);
        }
        $crop = [];
        foreach (['x', 'y', 'zoom', 'rotate'] as $k) {
            $v = $e['crop'][$k] ?? null;
            $crop[$k] = is_numeric($v) ? round((float) $v, 4) : null;
        }
        $out = [
            'cutout' => $cutout, 'shape' => $shape, 'adjust' => $adj, 'crop' => $crop,
            'flip' => V::bool($e['flip'] ?? false), 'shadow' => V::bool($e['shadow'] ?? true),
        ];
        // logo cut-outs: trimmed aspect ratio and the colour-key settings, so the editor can reopen them
        $ar = $e['ar'] ?? null;
        if (is_numeric($ar) && (float) $ar >= 0.1 && (float) $ar <= 10) {
            $out['ar'] = round((float) $ar, 4);
        }
        if (array_key_exists('trim', $e)) {
            $out['trim'] = V::bool($e['trim']);
        }
        if ($cutout) {
            $out['method'] = V::enum($e['method'] ?? 'ai', ['ai', 'key', 'alpha'], 'ai');
            if ($out['method'] === 'key' && is_array($e['key'] ?? null)) {
                $bg = (string) ($e['key']['bg'] ?? '');
                $out['key'] = [
                    'bg' => preg_match('/^#[0-9a-f]{6}$/i', $bg) ? strtolower($bg) : '#ffffff',
                    'tol' => V::int($e['key']['tol'] ?? 30, 0, 100, 30),
                    'all' => V::bool($e['key']['all'] ?? true),
                ];
            }
        }
        return $out;
    }

    /** Reads one uploaded file, validating size and real image type. */
    private static function readUpload(string $field, bool $required): ?string
    {
        $f = $_FILES[$field] ?? null;
        if (!$f || ($f['error'] ?? UPLOAD_ERR_NO_FILE) === UPLOAD_ERR_NO_FILE) {
            if ($required) {
                throw new HttpError('لم تصل الصورة', 422);
            }
            return null;
        }
        if (($f['error'] ?? 0) !== UPLOAD_ERR_OK) {
            throw new HttpError(in_array($f['error'], [UPLOAD_ERR_INI_SIZE, UPLOAD_ERR_FORM_SIZE], true)
                ? 'حجم الصورة أكبر من المسموح' : 'فشل رفع الصورة', 422);
        }
        $max = (int) App::cfg('max_upload_mb', 20) * 1024 * 1024;
        if ((int) $f['size'] <= 0 || (int) $f['size'] > $max) {
            throw new HttpError('حجم الصورة أكبر من المسموح', 422);
        }
        $tmp = (string) $f['tmp_name'];
        if (!is_uploaded_file($tmp)) {
            throw new HttpError('ملف غير صالح', 422);
        }
        $mime = (new finfo(FILEINFO_MIME_TYPE))->file($tmp);
        if (!in_array($mime, ['image/jpeg', 'image/png', 'image/webp'], true)) {
            throw new HttpError('نوع الصورة غير مدعوم (JPG أو PNG أو WEBP)', 422);
        }
        $info = @getimagesize($tmp);
        if (!$info || $info[0] < 16 || $info[1] < 16) {
            throw new HttpError('الصورة غير صالحة', 422);
        }
        if ($info[0] > 8000 || $info[1] > 8000 || $info[0] * $info[1] > 40000000) {
            throw new HttpError('أبعاد الصورة كبيرة جداً', 422);
        }
        return (string) file_get_contents($tmp);
    }

    private static function decode(string $data)
    {
        $img = @imagecreatefromstring($data);
        if (!$img) {
            throw new HttpError('تعذّرت قراءة الصورة', 422);
        }
        if (!imageistruecolor($img)) {
            $t = imagecreatetruecolor(imagesx($img), imagesy($img));
            imagealphablending($t, false);
            imagesavealpha($t, true);
            imagefill($t, 0, 0, imagecolorallocatealpha($t, 0, 0, 0, 127));
            imagecopy($t, $img, 0, 0, 0, 0, imagesx($img), imagesy($img));
            imagedestroy($img);
            $img = $t;
        }
        imagesavealpha($img, true);
        return self::limit($img, self::MAX_SIDE);
    }

    private static function limit($img, int $max)
    {
        $w = imagesx($img);
        $h = imagesy($img);
        if (max($w, $h) <= $max) {
            return $img;
        }
        $res = self::resize($img, $max, true);
        imagedestroy($img);
        return $res;
    }

    /** Fits the longest side to $size (never enlarges). */
    private static function resize($img, int $size, bool $alpha)
    {
        $w = imagesx($img);
        $h = imagesy($img);
        $s = min(1.0, $size / max($w, $h));
        if ($s >= 1.0) {
            return $img;
        }
        $nw = max(1, (int) round($w * $s));
        $nh = max(1, (int) round($h * $s));
        $dst = imagecreatetruecolor($nw, $nh);
        if ($alpha) {
            imagealphablending($dst, false);
            imagesavealpha($dst, true);
            imagefill($dst, 0, 0, imagecolorallocatealpha($dst, 0, 0, 0, 127));
        }
        imagecopyresampled($dst, $img, 0, 0, 0, 0, $nw, $nh, $w, $h);
        return $dst;
    }

    private static function flatten($img)
    {
        $w = imagesx($img);
        $h = imagesy($img);
        $dst = imagecreatetruecolor($w, $h);
        imagefill($dst, 0, 0, imagecolorallocate($dst, 255, 255, 255));
        imagealphablending($dst, true);
        imagecopy($dst, $img, 0, 0, 0, 0, $w, $h);
        imagedestroy($img);
        return $dst;
    }

    /** Samples the alpha channel on a grid. */
    private static function hasTransparency($img): bool
    {
        $w = imagesx($img);
        $h = imagesy($img);
        $step = max(1, (int) (min($w, $h) / 40));
        for ($y = 0; $y < $h; $y += $step) {
            for ($x = 0; $x < $w; $x += $step) {
                if (((imagecolorat($img, $x, $y) >> 24) & 0x7F) > 8) {
                    return true;
                }
            }
        }
        return false;
    }
}
