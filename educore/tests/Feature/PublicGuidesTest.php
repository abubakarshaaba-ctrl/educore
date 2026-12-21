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

    public function test_termly_attendance_guide_preserves_url_and_publisher_identity(): void
    {
        $url = 'https://educoreng.online/blog/termly-student-attendance';
        $body = $this->get('/blog/termly-student-attendance')->assertOk()
            ->assertSee('How to calculate average attendance for the term in Nigeria')
            ->assertSee('rel="canonical" href="'.$url.'"', false)
            ->assertSeeText('36 pupils')
            ->assertSeeText('90%')
            ->assertSeeText('Published by')
            ->assertSeeText('educoreng.online')
            ->getContent();
        $this->assertSame(1, preg_match('~<script type="application/ld\+json">(.*?)</script>~s', $body, $match));
        $article = json_decode($match[1], true, 512, JSON_THROW_ON_ERROR);
        $this->assertSame($url.'#article', $article['@id']);
        $this->assertSame($url, $article['mainEntityOfPage']);
        $this->assertSame('https://educoreng.online/#publisher', $article['author']['@id']);
        $this->assertSame($article['publisher'], $article['author']);
        $this->assertSame('https://educoreng.online/#software', $article['about']['@id']);
        $this->get('/blog/school-attendance-register-nigeria')->assertOk()
            ->assertSee('href="/blog/termly-student-attendance"', false);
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
        $this->assertGreaterThanOrEqual(29, count($posts));
        $seen = [];
        $products = require resource_path('product-pages.php');
        foreach ($posts as $path) {
            $raw = str_replace("\r\n", "\n", file_get_contents($path));
            [$header] = explode("\n---\n", $raw, 2);
            $meta = json_decode(substr($header, 4), true, 512, JSON_THROW_ON_ERROR);
            $url = '/blog/' . $meta['slug'];
            $this->assertStringContainsString("https://educoreng.online$url</loc>", $map);
            $index->assertSee($url);
            $response = $this->get($url)->assertOk()->assertSee($meta['title'])->assertSee('<h2>', false);
            $this->assertArrayNotHasKey($url, $seen);
            $seen[$url] = true;
            $this->assertSame(1, substr_count($map, "<loc>https://educoreng.online$url</loc>"));
            if (isset($meta['dashboard_caption'])) {
                $response->assertSee($meta['dashboard_caption'])->assertSee('dashboard-preview.webp');
            }
            if (isset($meta['example_table'])) {
                $table = $meta['example_table'];
                $response->assertSee($table['caption'])->assertSee('scope="row"', false);
                foreach ($table['rows'] as $row) {
                    $this->assertCount(count($table['columns']), $row);
                }
            }
            if (isset($meta['planner'])) {
                $response->assertSee('data-calculator="'.$meta['planner'].'"', false)
                    ->assertSee('<textarea', false)->assertSee($meta['tool_title']);
                $index->assertSee($url.'#tool');
            }
            if (isset($meta['calculator'])) {
                $response->assertSee('data-calculator="'.$meta['calculator'].'"', false)
                    ->assertSee('href="/'.$meta['product'].'"', false);
                $this->assertSame(count($meta['fields']), substr_count($response->getContent(), 'type="number"'));
            }
        }
        foreach ($products as $slug => $page) {
            foreach ($page['guides'] ?? [] as $guide => $label) {
                $this->assertArrayHasKey('/blog/'.$guide, $seen);
                $this->get('/'.$slug)->assertOk()->assertSee('href="/blog/'.$guide.'"', false)->assertSee($label);
                $this->get('/blog/'.$guide)->assertOk()->assertSee('href="/'.$slug.'"', false);
            }
        }
    }
}
