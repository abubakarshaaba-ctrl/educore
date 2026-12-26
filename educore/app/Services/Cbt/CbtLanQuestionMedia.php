<?php

namespace App\Services\Cbt;

use Illuminate\Support\Facades\Storage;
use Illuminate\Validation\ValidationException;

class CbtLanQuestionMedia
{
    private const MAX_IMAGE_BYTES = 4 * 1024 * 1024;
    private const MAX_TOTAL_BYTES = 15 * 1024 * 1024;
    private const IMAGE_TYPES = ['image/jpeg' => 'jpg', 'image/png' => 'png', 'image/gif' => 'gif', 'image/webp' => 'webp'];

    public function export(iterable $questions): array
    {
        $media = [];
        $total = 0;
        foreach ($questions as $question) {
            $path = $question->image_path;
            if (!$path || isset($media[$path])) {
                continue;
            }

            $contents = Storage::disk('public')->get($path);
            if (!is_string($contents)) {
                $this->fail('A question diagram is missing. Reattach it before exporting.');
            }
            $this->extension($contents);
            $total += strlen($contents);
            if ($total > self::MAX_TOTAL_BYTES) {
                $this->fail('Question diagrams exceed 15 MiB. Compress the images and export again.');
            }
            $media[$path] = base64_encode($contents);
        }

        return $media;
    }

    public function import(array &$questions, array $media): void
    {
        $paths = [];
        $total = 0;
        $disk = Storage::disk('public');
        foreach ($questions as &$question) {
            $source = $question['image_path'] ?? null;
            if (!$source) {
                continue;
            }
            if (!is_string($source)) {
                $this->fail('A question diagram reference is invalid.');
            }
            if (!isset($paths[$source])) {
                $encoded = $media[$source] ?? null;
                $contents = is_string($encoded) ? base64_decode($encoded, true) : false;
                if ($contents === false) {
                    $this->fail('The package is missing a question diagram. Export a new package.');
                }
                $extension = $this->extension($contents);
                $total += strlen($contents);
                if ($total > self::MAX_TOTAL_BYTES) {
                    $this->fail('Question diagrams exceed 15 MiB.');
                }
                $destination = 'cbt/lan-questions/'.hash('sha256', $contents).'.'.$extension;
                if (!$disk->exists($destination) && !$disk->put($destination, $contents)) {
                    $this->fail('The LAN server could not save the question diagrams.');
                }
                $paths[$source] = $destination;
            }
            $question['image_path'] = $paths[$source];
        }
    }

    private function extension(string $contents): string
    {
        if (strlen($contents) > self::MAX_IMAGE_BYTES) {
            $this->fail('A question diagram exceeds 4 MiB.');
        }
        $type = @getimagesizefromstring($contents)['mime'] ?? '';
        return self::IMAGE_TYPES[$type] ?? $this->fail('Question diagrams must be JPEG, PNG, GIF or WebP.');
    }

    private function fail(string $message): never
    {
        throw ValidationException::withMessages(['error' => $message]);
    }
}
