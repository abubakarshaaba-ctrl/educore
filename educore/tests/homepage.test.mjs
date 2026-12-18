// Run from the repository root with node --test educore/tests/homepage.test.mjs.
// These source checks complement the rendered Laravel tests in PublicProductsTest.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';

const read = path => readFileSync(new URL('../' + path, import.meta.url), 'utf8');
const home = read('resources/views/welcome.blade.php');
const base = 'https://educoreng.online/';

test('site and app share a publisher identified in visible copy', () => {
    const scripts = home.matchAll(/<script type="application\/ld\+json">([\s\S]*?)<\/script>/g);
    const nodes = Array.from(scripts, match => JSON.parse(match[1]));
    const site = nodes.find(node => node['@type'] === 'WebSite');
    const app = nodes.find(node => node['@type'] === 'WebApplication');
    assert.equal(app.name, 'EduCoreNG');
    assert.equal(site.name, app.name);
    assert.equal(site.url, base);
    assert.equal(app.url, base);
    assert.ok(app['@id']);
    assert.equal(site.about['@id'], app['@id']);
    assert.equal(site.publisher['@type'], 'Organization');
    assert.ok(site.publisher['@id']);
    assert.equal(app.publisher['@id'], site.publisher['@id']);
    assert.equal(site.publisher.name, 'EduCoreNG');
    const about = home.match(/<section[^>]*id="about"[^>]*>([\s\S]*?)<\/section>/);
    assert.ok(about?.[1].includes(site.publisher.name));
    assert.ok(home.includes('href="#about"'));
});

test('homepage links to all general products and keeps specialist pages in the sitemap', () => {
    const sitemap = read('public/sitemap.xml');
    const products = [...read('resources/product-pages.php').matchAll(/^    '([\w-]+)' => \[/gm)];
    assert.ok(products.length > 0);
    for (const [, slug] of products) {
        if (slug !== 'islamic-school-management') assert.ok(home.includes('href="/' + slug + '"'), 'Missing homepage link for ' + slug);
        assert.ok(sitemap.includes('<loc>' + base + slug + '</loc>'), 'Missing sitemap entry for ' + slug);
    }
});

test('free enrolment limit and termly rate use the pricing service', () => {
    const pricing = home.match(/<section[^>]*id="pricing"[^>]*>([\s\S]*?)<\/section>/)[1];
    assert.match(pricing, /<p[^>]*>[^<]*PricingService::FREE_THRESHOLD[^<]*<\/p>/);
    assert.match(pricing, /PricingService::paidRate\(\)/);
});

test('homepage offers school registration without a demo form', () => {
    assert.doesNotMatch(home, /#demo|id="demo"|demo-form|request a demo/i);
    assert.ok(home.includes("route('school.register')"));
    assert.ok(home.includes('id="about"'));
    const product = read('resources/views/product.blade.php');
    assert.doesNotMatch(product, /#demo/);
});

test('hero links to Android beside registration and agents have a separate sign-up section', () => {
    const hero = home.match(/<section class="hero">([\s\S]*?)<\/section>/)[1];
    assert.match(hero, /school\.register[\s\S]*?<\/a>\s*<a[^>]*app\.download/);
    const agents = home.match(/<section[^>]*id="agent-partnership"[^>]*>([\s\S]*?)<\/section>/)[1];
    assert.ok(agents.includes("route('agent.register')"));
    assert.ok(home.indexOf('id="agent-partnership"') > home.indexOf('id="about"'));
    assert.doesNotMatch(hero, /agent\.register/);
});

test('homepage presents four operations and the two programmes under the EduCoreNG brand', () => {
    assert.doesNotMatch(home, /xpress deals|islamic/i);
    assert.equal(home.match(/class="feature"/g)?.length, 4);
    assert.equal(home.match(/class="operation-guide"/g)?.length, 4);
    assert.match(home, /conventional and parallel programmes/);
});

test('production web root and Laravel serve identical homepage styles and school photo', () => {
    for (const asset of ['educore-home.css', 'landing/school-administrator.webp']) {
        assert.ok(home.includes('/brand/' + asset + '?v='), 'Missing versioned URL for ' + asset);
        const live = readFileSync(new URL('../../brand/' + asset, import.meta.url));
        const local = readFileSync(new URL('../public/brand/' + asset, import.meta.url));
        assert.ok(live.equals(local), 'Outdated production asset: ' + asset);
        if (asset.endsWith('.webp')) {
            assert.equal(live.toString('ascii', 8, 12), 'WEBP');
        } else {
            for (const selector of ['.operations-nav', '.about-panel', '.agent-band']) {
                assert.ok(live.toString().includes(selector), 'Missing ' + selector);
            }
        }
    }
});

test('school operations are discoverable through both sitemaps and public routes', () => {
    const routes = read('routes/web.php');
    const catalog = read('resources/product-pages.php');
    const sitemap = read('public/sitemap.xml');
    assert.equal(read('../sitemap.xml'), sitemap);
    assert.match(home, /<h1>School management software/i);
    for (const slug of ['staff-attendance-management', 'school-timetable-software', 'exam-timetable-generation']) {
        assert.ok(catalog.includes("'" + slug + "' => ["));
        assert.ok(routes.includes("Route::view('/" + slug + "', 'product', ['slug' => '" + slug + "'])"));
        assert.equal(sitemap.split('<loc>' + base + slug + '</loc>').length, 2);
    }
});
