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
    assert.match(home, /\$termRate = .*PricingService::paidRate\(\)/);
    assert.match(pricing, /number_format\(\$termRate\)/);
    assert.match(home, /\$exampleSize = .*PricingService::FREE_THRESHOLD \+ 1/);
    assert.ok(home.includes('number_format($exampleSize * $termRate)'));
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

test('the developer named in the homepage schema is visible in About', () => {
    const app = JSON.parse(home.match(/<script type="application\/ld\+json">([\s\S]*?)<\/script>/)[1]);
    assert.equal(app.creator['@type'], 'Person');
    assert.equal(app.creator.name, 'Haruna Abubakar');
    assert.ok(home.split('id="about"')[1].includes(app.creator.name));
    for (const file of ['product', 'blog/show']) {
        const view = read('resources/views/' + file + '.blade.php');
        assert.ok(view.includes('#publisher') && view.includes('href="/#about"'));
    }
});

test('public pages allow snippets and linked resources appear in the sitemap', () => {
    const robots = read('public/robots.txt');
    assert.equal(read('../robots.txt'), robots);
    assert.ok(robots.includes('Sitemap: ' + base + 'sitemap.xml'));
    const sitemap = read('public/sitemap.xml');
    const paths = new Set([...sitemap.matchAll(/<loc>https:\/\/educoreng\.online(\/[^<]*)<\/loc>/g)].map(m => m[1]));
    assert.ok(paths.has('/'));
    for (const [, prefix] of robots.matchAll(/^Disallow:\s*(\/\S*)/gm)) {
        for (const path of paths) assert.ok(!path.startsWith(prefix), path + ' blocked by ' + prefix);
    }
    for (const name of ['welcome', 'product', 'blog/index', 'blog/show']) {
        const view = read('resources/views/' + name + '.blade.php');
        assert.doesNotMatch(view, /noindex|nosnippet|max-snippet:\s*0\b/i);
    }
    const answers = home.split('id="school-questions"')[1].split('</section>')[0];
    assert.equal(answers.match(/<details>/g)?.length, 4);
    for (const [, path] of answers.matchAll(/href="(\/[^"]+)"/g)) assert.ok(paths.has(path), path);
    const resources = [...read('resources/product-pages.php').matchAll(/'resource' => \['slug' => '([^']+)'/g)];
    assert.ok(resources.length > 0);
    for (const [, slug] of resources) assert.ok(paths.has('/blog/' + slug), slug);
});

test('brand identity resolves to the official domain and named developer', () => {
    const entities = Array.from(home.matchAll(/<script type="application\/ld\+json">([\s\S]*?)<\/script>/g), m => JSON.parse(m[1]));
    const app = entities.find(n => n['@type'] === 'WebApplication');
    const site = entities.find(n => n['@type'] === 'WebSite');
    assert.equal(app.creator.url, base + '#developer');
    assert.ok(home.includes('id="developer"'));
    assert.match(home, /official website is educoreng\.online/);
    assert.deepEqual(site.publisher.areaServed, {'@type': 'Country', name: 'Nigeria'});
    const article = read('resources/views/blog/show.blade.php');
    assert.match(article, /'author' => \['@type' => 'Organization', '@id' => 'https:\/\/educoreng\.online\/#publisher'/);
    assert.match(article, /class="byline">Published by/);
    const product = read('resources/views/product.blade.php');
    assert.ok(product.includes("$home.'#developer'"));
    assert.ok(product.includes("$home.'#software'"));
    for (const content of [home, article, product]) assert.doesNotMatch(content, /https?:\/\/(?:www\.)?educore\.ng(?:\/|["'])/i);
});

test('termly attendance guide keeps its canonical path and illustrates both measures correctly', () => {
    const raw = read('marketing/blog/27-termly-student-attendance.md');
    const [front, article] = raw.split('\n---\n');
    const meta = JSON.parse(front.slice(4));
    assert.equal(meta.slug, 'termly-student-attendance');
    assert.match(meta.title, /average attendance for the term in Nigeria/);
    const held = 60 * 2, expected = 40 * held, present = 4320;
    assert.equal(expected, 4800);
    assert.equal(expected - present, 480);
    assert.equal(present / expected * 100, 90);
    assert.equal(present / held, 36);
    assert.deepEqual(meta.example_table.rows.map(r => r[2]), ['4,800','4,320','90%','36 pupils']);
    assert.match(article, /actual number of held sessions/);
    assert.match(article, /Resolve unmarked entries/);
    assert.match(article, /Present or Absent/);
    assert.ok(read('marketing/blog/05-school-attendance-register-nigeria.md').includes('/blog/' + meta.slug));
    assert.equal(read('public/sitemap.xml').split('<loc>' + base + 'blog/' + meta.slug + '</loc>').length, 2);
});
