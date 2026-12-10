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
                CURLOPT_HTTPHEADER     => ['Content-Type: application/octet-stream', 'X-Token: ' . ($cfg['token'] ?? '')],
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
        $model = (string) (Settings::get('bg_model') ?: ($cfg['model'] ?? 'silueta'));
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
                $j = json_decode($body, true);
                return ['available' => true, 'mode' => 'service', 'model' => $j['model'] ?? ''];
            }
        }
        $py = (string) ($cfg['python'] ?? '');
        if ($py !== '' && is_file((string) ($cfg['script'] ?? ''))) {
            return ['available' => true, 'mode' => 'cli', 'model' => Settings::get('bg_model')];
        }
        return ['available' => false, 'mode' => 'none', 'model' => ''];
    }
}
