@php
    $products = require resource_path('product-pages.php');
    $page = $products[$slug];
    $home = 'https://educoreng.online/';
    $canonical = $home.$slug;
    $schema = [
        '@context' => 'https://schema.org',
        '@graph' => [
            [
                '@type' => 'WebPage', '@id' => $canonical.'#page', 'url' => $canonical,
                'name' => $page['title'], 'description' => $page['description'],
                'publisher' => ['@type' => 'Organization', '@id' => $home.'#publisher', 'name' => 'EduCoreNG', 'url' => $home],
                'inLanguage' => 'en-NG', 'isPartOf' => ['@id' => $home.'#website'],
                'about' => ['@type' => 'WebApplication', '@id' => $home.'#software',
                    'name' => 'EduCoreNG', 'url' => $home, 'applicationCategory' => 'EducationalApplication',
                    'publisher' => ['@id' => $home.'#publisher'],
                    'creator' => ['@type' => 'Person', '@id' => $home.'#developer', 'name' => 'Haruna Abubakar', 'url' => $home.'#developer']],
                'breadcrumb' => ['@id' => $canonical.'#breadcrumb'],
            ],
            [
                '@type' => 'BreadcrumbList', '@id' => $canonical.'#breadcrumb',
                'itemListElement' => [
                    ['@type' => 'ListItem', 'position' => 1, 'name' => 'Home', 'item' => $home],
                    ['@type' => 'ListItem', 'position' => 2, 'name' => $page['label'], 'item' => $canonical],
                ],
            ],
        ],
    ];
@endphp
<!doctype html>
<html lang="en-NG">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>{{ $page['title'] }} | EduCoreNG</title>
    <meta name="description" content="{{ $page['description'] }}">
    <link rel="canonical" href="{{ $canonical }}">
    <meta property="og:type" content="website">
    <meta property="og:site_name" content="EduCoreNG">
    <meta property="og:url" content="{{ $canonical }}">
    <meta property="og:title" content="{{ $page['title'] }} | EduCoreNG">
    <meta property="og:description" content="{{ $page['description'] }}">
    <meta property="og:image" content="https://educoreng.online/brand/landing/dashboard-preview.webp">
    <script type="application/ld+json">{!! json_encode($schema, JSON_HEX_TAG | JSON_UNESCAPED_SLASHES | JSON_THROW_ON_ERROR) !!}</script>
    <link rel="icon" href="/brand/favicon.svg" type="image/svg+xml">
    <link rel="stylesheet" href="/brand/educore-home.css">
    <link rel="stylesheet" href="/brand/products.css">
</head>
<body class="product">
<a class="skip-link" href="#main">Skip to content</a>
<header class="site-header">
    <div class="wrap header-row">
        <a class="wordmark" href="/" aria-label="EduCoreNG home"><img src="/brand/educore-icon.svg" width="34" height="34" alt="">Edu<span>CoreNG</span></a>
        <nav class="primary-nav" aria-label="Main navigation"><a href="/#features">Features</a><a href="/#pricing">Pricing</a><a href="/blog">School guides</a></nav>
        <a class="button sign-in" href="/login">Sign in</a>
    </div>
</header>
<main id="main">
    <section class="hero">
        <div class="wrap product-intro">
            <div>
                <nav aria-label="Breadcrumb"><a href="/">Home</a> &nbsp; / &nbsp; <span aria-current="page">{{ $page['label'] }}</span></nav>
                <h1>{{ $page['title'] }}</h1>
                <p class="lead">{{ $page['description'] }}</p>
                <div class="actions"><a class="button button-gold" href="{{ route('school.register') }}">Register your school →</a><a class="button button-outline" href="/#pricing">See pricing</a></div>
            </div>
            <aside class="example">
                <p class="kicker">School example</p>
                <h2>{{ $page['example'] }}</h2>
                <p>{{ $page['story'] }}</p>
            </aside>
        </div>
    </section>
    <section class="section wrap">
        <h2>How it works</h2>
        <ol class="steps">
            @foreach ($page['steps'] as $step)
                <li><h3>{{ $step[0] }}</h3><p>{{ $step[1] }}</p></li>
            @endforeach
        </ol>
    </section>
    <section class="answers">
        <div class="wrap">
            <h2>Common questions</h2>
            @foreach ($page['questions'] as $question)
                <details><summary>{{ $question[0] }}</summary><p>{{ $question[1] }}</p></details>
            @endforeach
        </div>
    </section>
    <section class="section wrap">
        <h2>Related resources</h2>
        <nav class="product-links" aria-label="Related resources">
            <a href="/blog/{{ $page['guide'] }}">Read the practical guide →</a>
            @isset($page['resource'])
                <a href="/blog/{{ $page['resource']['slug'] }}">{{ $page['resource']['label'] }} →</a>
            @endisset
            @foreach ($page['guides'] ?? [] as $guideSlug => $guideTitle)
                <a href="/blog/{{ $guideSlug }}">{{ $guideTitle }}</a>
            @endforeach
            @foreach ($page['related'] as $other)
                <a href="/{{ $other }}">{{ $products[$other]['label'] }}</a>
            @endforeach
        </nav>
    </section>
</main>
<footer class="site-footer"><div class="wrap footer-row"><a href="/">EduCoreNG</a><nav aria-label="Footer"><a href="/#about">About EduCoreNG</a><a href="/get-started">Register your school</a><a href="/privacy">Privacy</a><a href="/terms">Terms</a></nav></div></footer>
</body>
</html>
