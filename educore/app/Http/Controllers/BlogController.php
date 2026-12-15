<?php

namespace App\Http\Controllers;

use Illuminate\Support\Facades\File;
use League\CommonMark\CommonMarkConverter;

class BlogController extends Controller
{
    private function postsPath(): string
    {
        return base_path('marketing/blog');
    }

    /** @return array<int, array{slug:string, meta:array, body:string}> */
    private function loadPosts(): array
    {
        $posts = [];

        foreach (File::glob($this->postsPath() . '/*.md') as $path) {
            $raw = str_replace("\r\n", "\n", File::get($path));

            if (!preg_match('/^---\s*\n(.*?)\n---\s*\n(.*)$/s', $raw, $m)) {
                continue;
            }

            // Published guides use JSON front matter so production needs no dev-only YAML package.
            $meta = json_decode($m[1], true);
            if (!is_array($meta) || !isset($meta['title'], $meta['slug'])) {
                continue;
            }
            $posts[] = [
                'slug' => $meta['slug'] ?? pathinfo($path, PATHINFO_FILENAME),
                'meta' => $meta,
                'body' => trim($m[2]),
            ];
        }

        usort($posts, fn ($a, $b) => ($a['meta']['title'] ?? '') <=> ($b['meta']['title'] ?? ''));

        return $posts;
    }

    public function index()
    {
        $posts = collect($this->loadPosts())->map(fn ($p) => [
            'slug'  => $p['slug'],
            'title' => $p['meta']['title'] ?? $p['slug'],
            'description' => $p['meta']['meta_description'] ?? '',
        ]);

        return view('blog.index', compact('posts'));
    }

    public function show(string $slug)
    {
        $post = collect($this->loadPosts())->firstWhere('slug', $slug);
        abort_unless($post, 404);

        $converter = new CommonMarkConverter(['html_input' => 'strip', 'allow_unsafe_links' => false]);
        $html = (string) $converter->convert($post['body']);

        // The body always starts with a duplicate H1 matching the title —
        // the page already renders the title separately, so drop it here.
        $html = preg_replace('/^\s*<h1>.*?<\/h1>\s*/s', '', $html, 1);

        return view('blog.show', [
            'meta'  => $post['meta'],
            'html'  => $html,
            'slug'  => $post['slug'],
        ]);
    }
}
