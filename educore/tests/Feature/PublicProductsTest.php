<?php

namespace Tests\Feature;

use App\Support\MarketingIndex;
use Tests\TestCase;

class PublicProductsTest extends TestCase
{
    public function test_product_pages_are_linked_canonical_and_render_valid_json(): void
    {
        $catalog = require resource_path('product-pages.php');
        $this->assertCount(9, $catalog);
        $home = $this->get('/')->assertOk();
        $map = file_get_contents(base_path('public/sitemap.xml'));
        foreach ($catalog as $slug => $page) {
            $url = 'https://educoreng.online/'.$slug;
            $home->assertSee('href="/'.$slug.'"', false);
            $this->assertStringContainsString('<loc>'.$url.'</loc>', $map);
            $this->get('/blog/'.$page['guide'])->assertOk()->assertSee('href="/'.$slug.'"', false);
            $body = $this->get('/'.$slug)->assertOk()->assertSee($page['title'])
                ->assertSee('rel="canonical" href="'.$url.'"', false)->getContent();
            $this->assertSame(1, substr_count($body, '<h1>'));
            $this->assertSame(2, substr_count($body, '<details>'));
            $this->assertSame(1, preg_match('~<script type="application/ld\+json">(.*?)</script>~s', $body, $match));
            $graph = json_decode($match[1], true, 512, JSON_THROW_ON_ERROR)['@graph'];
            $this->assertSame($url, $graph[0]['url']);
            $this->assertSame('BreadcrumbList', $graph[1]['@type']);
            foreach ($page['related'] as $other) {
                $this->assertArrayHasKey($other, $catalog);
            }
        }
    }

    public function test_public_indexnow_key_matches(): void
    {
        $response = $this->get('/'.MarketingIndex::KEY.'.txt')->assertOk();
        $this->assertSame(MarketingIndex::KEY, $response->getContent());
    }
}
