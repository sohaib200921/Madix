<?php
declare(strict_types=1);
// Local CLI smoke test against an unpacked payload. No external services.
$root = $argv[1] ?? '';
require $root.'/app/Support/ArabicShaper.php';
require $root.'/app/Support/GdText.php';
require $root.'/app/Support/ImagePdf.php';
use App\Support\GdText;
use App\Support\ImagePdf;
if (!GdText::available()) {
    echo "PDF unavailable. Check GD, JPEG, FreeType and the four bundled Cairo font files.\n";
    exit(1);
}
$path = tempnam(sys_get_temp_dir(), 'madix-pdf-');
if ($path === false) throw new RuntimeException('No writable temporary directory');
try {
    $img = imagecreatetruecolor(640, 900);
    imagefill($img, 0, 0, imagecolorallocate($img, 255, 255, 255));
    foreach ([true, false] as $bold) {
        if (GdText::draw($img, 'تقرير MADIX 123', 300, $bold ? 120 : 200, 18, 0, 'center', $bold) <= 0) {
            throw new RuntimeException('Font rendering failed');
        }
    }
    $pdf = new ImagePdf($path, 'MADIX');
    $pdf->addPage($img);
    $pdf->close();
    $bytes = file_get_contents($path);
    if (!str_starts_with($bytes, '%PDF-') || !str_ends_with(trim($bytes), '%%EOF')) {
        throw new RuntimeException('Incomplete PDF');
    }
    echo "PASS Arabic and Latin PDF rendering\n";
} finally {
    unlink($path);
}
