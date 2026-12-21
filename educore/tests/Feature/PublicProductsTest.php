<?php

namespace Tests\Feature;

use App\Support\MarketingIndex;
use Tests\TestCase;

class PublicProductsTest extends TestCase
{
    public function test_product_pages_are_linked_canonical_and_render_valid_json(): void
    {
        $catalog = require resource_path('product-pages.php');
        $this->assertCount(11, $catalog);
        $home = $this->get('/')->assertOk();
        $map = file_get_contents(base_path('public/sitemap.xml'));
        foreach ($catalog as $slug => $page) {
            $url = 'https://educoreng.online/'.$slug;
            if ($slug !== 'islamic-school-management') {
                $home->assertSee('href="/'.$slug.'"', false);
            }
            $this->assertStringContainsString('<loc>'.$url.'</loc>', $map);
            $this->get('/blog/'.$page['guide'])->assertOk()->assertSee('href="/'.$slug.'"', false);
            if (isset($page['resource'])) {
                $resource = '/blog/'.$page['resource']['slug'];
                $this->get($resource)->assertOk()->assertSee('href="/'.$slug.'"', false);
            }
            $body = $this->get('/'.$slug)->assertOk()->assertSee($page['title'])
                ->assertSee('rel="canonical" href="'.$url.'"', false)->getContent();
            if (isset($page['resource'])) {
                $this->assertStringContainsString('href="'.$resource.'"', $body);
            }
            $this->assertSame(1, substr_count($body, '<h1>'));
            $this->assertSame(2, substr_count($body, '<details>'));
            $this->assertSame(1, preg_match('~<script type="application/ld\+json">(.*?)</script>~s', $body, $match));
            $graph = json_decode($match[1], true, 512, JSON_THROW_ON_ERROR)['@graph'];
            $this->assertSame('https://educoreng.online/#publisher', $graph[0]['publisher']['@id']);
            $this->assertSame($url, $graph[0]['url']);
            $this->assertSame('https://educoreng.online/#software', $graph[0]['about']['@id']);
            $this->assertSame('https://educoreng.online/#publisher', $graph[0]['about']['publisher']['@id']);
            $this->assertSame('https://educoreng.online/#developer', $graph[0]['about']['creator']['@id']);
            $this->assertSame('BreadcrumbList', $graph[1]['@type']);
            foreach ($page['related'] as $other) {
                $this->assertArrayHasKey($other, $catalog);
            }
        }
    }

    public function test_homepage_identifies_the_same_publisher_for_the_site_and_application(): void
    {
        $html = $this->get('/')->assertOk()->assertDontSee('Xpress Deals Integrated')
            ->assertDontSee('islamic-school-management')
            ->assertSeeText('conventional and parallel programmes')
            ->assertSee(route('agent.register'))->assertSee(route('app.download'))
            ->assertSeeText('About EduCoreNG')->getContent();
        preg_match_all('~<script type="application/ld\+json">(.*?)</script>~s', $html, $matches);
        $entities = [];
        foreach ($matches[1] as $json) {
            $entity = json_decode($json, true, 512, JSON_THROW_ON_ERROR);
            $entities[$entity['@type']] = $entity;
        }
        $site = $entities['WebSite'];
        $app = $entities['WebApplication'];
        $this->assertSame('Haruna Abubakar', $app['creator']['name']);
        $this->assertSame($app['creator']['@id'], $app['creator']['url']);
        $this->assertStringContainsString('id="developer"', $html);
        $this->assertStringContainsString('The official website is educoreng.online.', $html);
        $this->assertSame('Nigeria', $site['publisher']['areaServed']['name']);
        $this->assertStringContainsString($app['creator']['name'], strip_tags($html));
        $this->assertStringContainsString('Common questions about EduCoreNG', $html);
        $this->assertSame('EduCoreNG', $app['name']);
        $this->assertSame($app['@id'], $site['about']['@id']);
        $this->assertSame('Organization', $site['publisher']['@type']);
        $this->assertSame('EduCoreNG', $site['publisher']['name']);
        $this->assertSame($site['publisher']['@id'], $app['publisher']['@id']);
    }

    public function test_public_indexnow_key_matches(): void
    {
        $response = $this->get('/'.MarketingIndex::KEY.'.txt')->assertOk();
        $this->assertSame(MarketingIndex::KEY, $response->getContent());
    }
}
