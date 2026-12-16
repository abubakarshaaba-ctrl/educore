<?php

namespace Tests\Feature;

use Tests\TestCase;

class PublicGuidesTest extends TestCase
{
    public function test_homepage_renders_literal_json_ld(): void
    {
        $this->get('/')->assertOk()
            ->assertSee('"@context": "https://schema.org"', false)
            ->assertSee('href="/blog"', false);
    }

    public function test_public_guides_are_discoverable_and_render_without_yaml(): void
    {
        $root = dirname(base_path());
        foreach (['sitemap.xml', 'robots.txt'] as $file) {
            $this->assertFileEquals(base_path("public/$file"), "$root/$file");
        }
        $map = file_get_contents("$root/sitemap.xml");
        $this->assertStringContainsString('Sitemap: https://educoreng.online/sitemap.xml', file_get_contents("$root/robots.txt"));
        $index = $this->get('/blog')->assertOk()->assertDontSee('No posts published yet.');
        $posts = glob(base_path('marketing/blog/*.md'));
        $this->assertGreaterThanOrEqual(20, count($posts));
        foreach ($posts as $path) {
            $raw = str_replace("\r\n", "\n", file_get_contents($path));
            [$header] = explode("\n---\n", $raw, 2);
            $meta = json_decode(substr($header, 4), true, 512, JSON_THROW_ON_ERROR);
            $url = '/blog/' . $meta['slug'];
            $this->assertStringContainsString("https://educoreng.online$url</loc>", $map);
            $index->assertSee($url);
            $response = $this->get($url)->assertOk()->assertSee($meta['title'])->assertSee('<h2>', false);
            if (isset($meta['calculator'])) {
                $response->assertSee('data-calculator="'.$meta['calculator'].'"', false)
                    ->assertSee('href="/'.$meta['product'].'"', false);
                $this->assertSame(count($meta['fields']), substr_count($response->getContent(), 'type="number"'));
            }
        }
    }
}
