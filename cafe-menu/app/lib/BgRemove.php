<?php
declare(strict_types=1);

/** Talks to the local background-removal worker (tools/bgremove/worker.py). */
final class BgRemove
{
    public const MODELS = ['silueta', 'u2net', 'isnet-general-use', 'birefnet-general-lite', 'u2netp'];

    /** Returns PNG bytes of the mask for the image at $path. */
    public static function mask(string $path): string
    {
        $cfg = (array) App::cfg('bgremove');
        $url = rtrim((string) ($cfg['url'] ?? ''), '/');
        if ($url !== '' && function_exists('curl_init')) {
            $ch = curl_init($url . '/mask');
            curl_setopt_array($ch, [
                CURLOPT_POST           => true,
                CURLOPT_POSTFIELDS     => (string) file_get_contents($path),
                CURLOPT_RETURNTRANSFER => true,
                CURLOPT_CONNECTTIMEOUT => 3,
                CURLOPT_TIMEOUT        => 90,
                CURLOPT_HTTPHEADER     => ['Content-Type: application/octet-stream', 'X-Token: ' . ($cfg['token'] ?? ''),
                    'X-Model: ' . self::model($cfg)],
            ]);
            $body = curl_exec($ch);
            $code = (int) curl_getinfo($ch, CURLINFO_RESPONSE_CODE);
            $type = (string) curl_getinfo($ch, CURLINFO_CONTENT_TYPE);
            curl_close($ch);
            if ($code === 200 && is_string($body) && strncmp($type, 'image/png', 9) === 0) {
                return $body;
            }
            if ($code === 422) {
                throw new HttpError('تعذّرت معالجة هذه الصورة', 422);
            }
        }
        $py = (string) ($cfg['python'] ?? '');
        $script = (string) ($cfg['script'] ?? '');
        if ($py !== '' && is_file($script)) {
            return self::cli($py, $script, $path, $cfg);
        }
        throw new HttpError('خدمة إزالة الخلفية غير متاحة حالياً', 503);
    }

    private static function cli(string $py, string $script, string $path, array $cfg): string
    {
        $out = tempnam(App::storage('tmp'), 'mask') . '.png';
        $model = self::model($cfg);
        if (!in_array($model, self::installedFiles($cfg), true)) {
            $model = (string) ($cfg['model'] ?? 'silueta');
        }
        $cmd = [$py, $script, '--models-dir', (string) $cfg['models_dir'], '--model', $model, '--in', $path, '--out', $out];
        $proc = proc_open($cmd, [1 => ['pipe', 'w'], 2 => ['pipe', 'w']], $pipes);
        if (!is_resource($proc)) {
            throw new HttpError('خدمة إزالة الخلفية غير متاحة حالياً', 503);
        }
        $start = time();
        stream_set_blocking($pipes[1], false);
        stream_set_blocking($pipes[2], false);
        $err = '';
        while (true) {
            $st = proc_get_status($proc);
            $err .= (string) stream_get_contents($pipes[2]);
            if (!$st['running']) {
                break;
            }
            if (time() - $start > 120) {
                proc_terminate($proc, 9);
                break;
            }
            usleep(100000);
        }
        fclose($pipes[1]);
        fclose($pipes[2]);
        proc_close($proc);
        if (!is_file($out) || filesize($out) === 0) {
            App::log('bgremove cli failed: ' . substr($err, -500));
            @unlink($out);
            throw new HttpError('تعذّرت إزالة الخلفية', 500);
        }
        $data = (string) file_get_contents($out);
        @unlink($out);
        return $data;
    }

    /** The model chosen in the platform settings. */
    private static function model(array $cfg): string
    {
        $m = (string) (Settings::get('bg_model') ?: ($cfg['model'] ?? 'silueta'));
        return in_array($m, self::MODELS, true) ? $m : 'silueta';
    }

    /** Models whose file is in the models folder (for the command-line mode). */
    private static function installedFiles(array $cfg): array
    {
        $files = ['silueta' => 'silueta.onnx', 'u2net' => 'u2net.onnx', 'isnet-general-use' => 'isnet-general-use.onnx',
            'birefnet-general-lite' => 'BiRefNet-general-bb_swin_v1_tiny-epoch_232.onnx', 'u2netp' => 'u2netp.onnx'];
        $dir = rtrim((string) ($cfg['models_dir'] ?? ''), '/');
        return array_values(array_filter(self::MODELS, static fn ($m) => $dir !== '' && is_file($dir . '/' . $files[$m])));
    }

    /**
     * available: background removal works now; model: the one chosen in the settings;
     * installed: the models that can be chosen (their files are on the server).
     */
    public static function status(): array
    {
        $cfg = (array) App::cfg('bgremove');
        $url = rtrim((string) ($cfg['url'] ?? ''), '/');
        if ($url !== '' && function_exists('curl_init')) {
            $ch = curl_init($url . '/health');
            curl_setopt_array($ch, [CURLOPT_RETURNTRANSFER => true, CURLOPT_CONNECTTIMEOUT => 2, CURLOPT_TIMEOUT => 4]);
            $body = curl_exec($ch);
            $code = (int) curl_getinfo($ch, CURLINFO_RESPONSE_CODE);
            curl_close($ch);
            if ($code === 200 && is_string($body)) {
                $j = (array) json_decode($body, true);
                $installed = isset($j['installed']) && is_array($j['installed'])
                    ? array_values(array_intersect(self::MODELS, $j['installed']))
                    : (!empty($j['file']) ? [(string) ($j['model'] ?? '')] : []);
                return ['available' => $installed !== [], 'mode' => 'service', 'model' => self::model($cfg), 'installed' => $installed];
            }
        }
        $py = (string) ($cfg['python'] ?? '');
        if ($py !== '' && is_file((string) ($cfg['script'] ?? ''))) {
            $installed = self::installedFiles($cfg);
            return ['available' => $installed !== [], 'mode' => 'cli', 'model' => self::model($cfg), 'installed' => $installed];
        }
        return ['available' => false, 'mode' => 'none', 'model' => '', 'installed' => []];
    }
}
