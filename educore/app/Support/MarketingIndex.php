<?php

namespace App\Support;

use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;

final class MarketingIndex
{
    public const KEY = '85ccd7e40a47840546ebf08719f892a8';
    private const ORIGIN = 'https://educoreng.online';

    public function key()
    {
        return response(self::KEY, 200, ['Content-Type' => 'text/plain; charset=UTF-8']);
    }

    public function __invoke(): void
    {
        if (!app()->environment('production') || rtrim((string) config('app.url'), '/') !== self::ORIGIN) {
            return;
        }

        try {
            $this->notifyChanges();
        } catch (\Throwable $error) {
            Log::warning('IndexNow notification failed', ['error' => $error->getMessage()]);
        }
    }

    private function notifyChanges(): void
    {
        $pages = require resource_path('product-pages.php');
        $views = resource_path('views/');
        $layout = hash_file('sha256', $views.'product.blade.php');
        $current = ['/' => hash_file('sha256', $views.'welcome.blade.php')];
        foreach ($pages as $slug => $page) {
            $current['/'.$slug] = hash('sha256', $layout.serialize($page));
        }

        $blog = hash_file('sha256', $views.'blog/show.blade.php').hash_file('sha256', resource_path('product-pages.php'));
        foreach (glob(base_path('marketing/blog/*.md')) ?: [] as $file) {
            $raw = str_replace("\r\n", "\n", file_get_contents($file));
            if (!preg_match('/^---\s*\n(.*?)\n---\s*\n/s', $raw, $match)) {
                continue;
            }
            $meta = json_decode($match[1], true);
            if (preg_match('/^[a-z0-9-]+$/D', $meta['slug'] ?? '')) {
                $current['/blog/'.$meta['slug']] = hash('sha256', $blog.$raw);
            }
        }
        $current['/blog'] = hash('sha256', hash_file('sha256', $views.'blog/index.blade.php').serialize(array_keys($current)));

        $file = storage_path('app/indexnow-marketing.json');
        $previous = is_file($file) ? json_decode(file_get_contents($file), true) : [];
        $changed = array_diff_assoc($current, is_array($previous) ? $previous : []);
        if (!$changed) {
            return;
        }

        $keyUrl = self::ORIGIN.'/'.self::KEY.'.txt';
        $key = Http::withoutRedirecting()->timeout(6)->get($keyUrl);
        if (!$key->ok() || trim($key->body()) !== self::KEY) {
            Log::warning('IndexNow skipped because public key could not be verified.');
            return;
        }
        $response = Http::withoutRedirecting()->timeout(10)->post('https://api.indexnow.org/indexnow', [
            'host' => 'educoreng.online',
            'key' => self::KEY,
            'keyLocation' => $keyUrl,
            'urlList' => array_map(fn ($path) => self::ORIGIN.$path, array_keys($changed)),
        ]);
        if (in_array($response->status(), [200, 202], true)) {
            file_put_contents($file, json_encode($current, JSON_THROW_ON_ERROR), LOCK_EX);
            file_put_contents(storage_path('app/indexnow-last-response.json'), json_encode([
                'accepted_at' => now()->toIso8601String(),
                'status' => $response->status(),
                'url_count' => count($changed),
            ], JSON_THROW_ON_ERROR), LOCK_EX);
            Log::info('IndexNow accepted marketing URLs', ['count' => count($changed), 'status' => $response->status()]);
        } else {
            Log::warning('IndexNow declined submission', ['status' => $response->status()]);
        }
    }
}
