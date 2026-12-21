<!DOCTYPE html>
<html lang="en-NG">
<head>
<meta charset="UTF-8">
<meta property="og:site_name" content="EduCoreNG">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<meta name="description" content="{{ $meta['meta_description'] ?? '' }}">
<meta name="robots" content="index, follow">
<link rel="canonical" href="https://educoreng.online/blog/{{ $slug }}">
<title>{{ $meta['title'] ?? 'EduCoreNG Blog' }} — EduCoreNG</title>
<link rel="icon" type="image/svg+xml" href="/brand/favicon.svg">
<link rel="preconnect" href="https://fonts.bunny.net">
<link href="https://fonts.bunny.net/css?family=plus-jakarta-sans:400,500,600,700,800" rel="stylesheet">

<meta property="og:type" content="article">
<meta property="og:title" content="{{ $meta['title'] ?? '' }}">
<meta property="og:description" content="{{ $meta['meta_description'] ?? '' }}">
<meta property="og:url" content="https://educoreng.online/blog/{{ $slug }}">
<meta property="og:image" content="https://educoreng.online/brand/landing/dashboard-preview.webp">
<meta name="twitter:card" content="summary_large_image">
<meta name="twitter:title" content="{{ $meta['title'] ?? '' }}">
<meta name="twitter:description" content="{{ $meta['meta_description'] ?? '' }}">
<meta name="twitter:image" content="https://educoreng.online/brand/landing/dashboard-preview.webp">

<style>
*{margin:0;padding:0;box-sizing:border-box}
body{font-family:'Plus Jakarta Sans',system-ui,sans-serif;color:#0B1D3A;background:#F8FAFC;line-height:1.7}
.nav{background:#071E45;padding:16px 5vw;display:flex;align-items:center;justify-content:space-between}
.nav a{color:white;text-decoration:none;font-size:14px;font-weight:600}
.brand{display:flex;align-items:center;gap:10px;color:white;font-weight:800;font-size:17px}
.brand span{color:#D79A21}
.wrap{max-width:720px;margin:0 auto;padding:64px 24px;background:white}
.byline{color:#64748B;font-size:13px;margin:-20px 0 28px}
.byline a{color:#1A56DB}
.back{color:#1A56DB;text-decoration:none;font-size:13px;font-weight:600;display:inline-block;margin-bottom:24px}
h1{font-size:32px;font-weight:800;letter-spacing:-0.02em;margin-bottom:32px;color:#0B1D3A}
article h1{font-size:26px;margin-top:32px;margin-bottom:14px}
article h2{font-size:21px;font-weight:700;margin-top:32px;margin-bottom:14px;color:#0B1D3A}
article h3{font-size:17px;font-weight:700;margin-top:24px;margin-bottom:10px;color:#0B1D3A}
article p{margin-bottom:16px;color:#334155;font-size:15.5px}
article ul,article ol{margin:0 0 16px 24px;color:#334155;font-size:15.5px}
article li{margin-bottom:6px}
article a{color:#1A56DB}
.cta-box{background:#EFF6FF;border:1px solid #BFDBFE;border-radius:12px;padding:24px;margin-top:40px;text-align:center}
.cta-box a{display:inline-block;margin-top:12px;background:#1A56DB;color:white;padding:11px 24px;border-radius:9px;text-decoration:none;font-weight:700;font-size:14px}
footer{text-align:center;padding:32px;color:#94A3B8;font-size:12px}
.worked-example{margin:24px 0;color:#334155;font-size:15px}
.worked-example img{display:block;max-width:100%;height:auto;margin:0 auto 10px}
.worked-example table{width:100%;border-collapse:collapse;table-layout:fixed;overflow-wrap:anywhere}
.worked-example caption,.worked-example figcaption{text-align:left;padding:8px 0}
.worked-example th,.worked-example td{padding:9px 6px;border-bottom:1px solid #d8e2ee;text-align:left;vertical-align:top}
.worked-example thead{background:#071e45;color:white}
@media(max-width:480px){.worked-example table{font-size:13px}}
</style>
@php
    $articleSchema = [
        '@context' => 'https://schema.org',
        '@type' => 'Article',
        'headline' => $meta['title'],
        'description' => $meta['meta_description'] ?? '',
        '@id' => 'https://educoreng.online/blog/'.$slug.'#article',
        'url' => 'https://educoreng.online/blog/'.$slug,
        'mainEntityOfPage' => 'https://educoreng.online/blog/'.$slug,
        'inLanguage' => 'en-NG',
        'isPartOf' => ['@id' => 'https://educoreng.online/#website'],
        'publisher' => ['@type' => 'Organization', '@id' => 'https://educoreng.online/#publisher', 'name' => 'EduCoreNG', 'url' => 'https://educoreng.online/'],
        'author' => ['@type' => 'Organization', '@id' => 'https://educoreng.online/#publisher', 'name' => 'EduCoreNG', 'url' => 'https://educoreng.online/'],
    ];
    if (!empty($meta['product'])) {
        $articleSchema['about'] = [
            '@type' => 'WebApplication', '@id' => 'https://educoreng.online/#software',
            'name' => 'EduCoreNG', 'url' => 'https://educoreng.online/',
        ];
    }
@endphp
<script type="application/ld+json">{!! json_encode($articleSchema, JSON_HEX_TAG | JSON_THROW_ON_ERROR) !!}</script>
@if (isset($meta['calculator']) || isset($meta['planner']))
    <link rel="stylesheet" href="/brand/school-tools.css?v=3">
    <script src="/brand/school-tools.js?v=3" defer></script>
@endif
</head>
<body>
<nav class="nav">
    <a href="/" class="brand">Edu<span>CoreNG</span></a>
    <a href="/get-started">Register your school →</a>
</nav>
<div class="wrap">
    <a href="{{ route('blog.index') }}" class="back">← All Posts</a>
    <h1>{{ $meta['title'] ?? '' }}</h1>
    <p class="byline">Published by <a href="/#about">EduCoreNG</a> · educoreng.online</p>
    @if (isset($meta['fields']) && (isset($meta['calculator']) || isset($meta['planner'])))
        <section class="school-tool" id="tool" data-calculator="{{ $meta['planner'] ?? $meta['calculator'] }}" hidden>
            <h2>{{ $meta['tool_title'] ?? 'Try your figures' }}</h2>
            <p>{{ $meta['tool_help'] ?? 'Change the example figures to calculate your result.' }}</p>
            <p>Calculations stay in this browser. Leave out personal information.</p>
            <div class="tool-fields">
                @foreach ($meta['fields'] as $field)
                    <label @class(['tool-wide' => is_string($field['value'])])>{{ $field['label'] }}
                        @if (is_string($field['value']))
                            <textarea rows="{{ min(8, 2 + substr_count($field['value'], "\n")) }}" maxlength="6000" spellcheck="false" autocomplete="off" required>{{ $field['value'] }}</textarea>
                        @else
                            <input type="number" min="0" step="any" value="{{ $field['value'] }}" required>
                        @endif
                    </label>
                @endforeach
            </div>
            <output aria-live="polite"></output>
            <div class="tool-result"></div>
            <button type="button">Restore example</button>
            <a href="/blog#tools">All school tools</a>
        </section>
        <noscript>Enable JavaScript for the interactive tool or follow the worked example below.</noscript>
    @endif
    <article>{!! $html !!}</article>
    @isset($meta['dashboard_caption'])
        <figure class="worked-example">
            <img src="/brand/landing/dashboard-preview.webp" width="585" height="380" loading="lazy" alt="Sample dashboard showing attendance trends and a breakdown of school fees">
            <figcaption>EduCoreNG dashboard preview. {{ $meta['dashboard_caption'] }}</figcaption>
        </figure>
    @endisset
    @isset($meta['example_table'])
        <div class="worked-example">
            <table>
                <caption>{{ $meta['example_table']['caption'] }}</caption>
                <thead><tr>
                    @foreach ($meta['example_table']['columns'] as $column)
                        <th scope="col">{{ $column }}</th>
                    @endforeach
                </tr></thead>
                <tbody>
                    @foreach ($meta['example_table']['rows'] as $row)
                        <tr><th scope="row">{{ $row[0] }}</th>
                            @foreach (array_slice($row, 1) as $cell)
                                <td>{{ $cell }}</td>
                            @endforeach
                        </tr>
                    @endforeach
                </tbody>
            </table>
        </div>
    @endisset
    <nav aria-label="Related features">
        <h2>Explore EduCoreNG</h2>
        <p><a href="/#about">About EduCoreNG and its developer</a></p>
        @php
            $products = require resource_path('product-pages.php');
        @endphp
        @foreach ($products as $path => $product)
            @if ($product['guide'] === $slug || ($product['resource']['slug'] ?? null) === $slug || ($meta['product'] ?? null) === $path)
                <p><a href="/{{ $path }}">{{ $product['title'] }}</a></p>
            @endif
        @endforeach
    </nav>

    <div class="cta-box">
        <div style="font-weight:700;font-size:16px">Ready to run your school on EduCoreNG?</div>
        <p style="color:#475569;font-size:13px;margin-top:6px"><a style="background:transparent;color:inherit;padding:0;margin:0;text-decoration:underline" href="/#pricing">Check current pricing by enrolment</a></p>
        <a href="/get-started">Register your school →</a>
    </div>
</div>
<footer>&copy; {{ date('Y') }} EduCoreNG. All rights reserved.</footer>
</body>
</html>
