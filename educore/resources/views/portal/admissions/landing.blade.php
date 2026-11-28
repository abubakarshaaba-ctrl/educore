<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Admissions | {{ $tenant->name }}</title>
    <meta name="description" content="Find application dates and requirements for {{ $tenant->name }}, apply online, or track your application.">
    <link rel="icon" href="/brand/favicon.svg">
    <link rel="stylesheet" href="{{ asset('brand/educore-admissions.css') }}?v=3">
@include('portal.admissions.portal-theme')
</head>
<body class="admission-page admission-home">
@php
    $open = $settings->isCurrentlyOpen();
    $logoPath = $tenant->logo_path ? asset('storage/'.ltrim($tenant->logo_path, '/')) : asset('brand/educore-icon.svg');
    $requirements = collect(preg_split('/\r\n|\r|\n/', (string) $settings->requirements))->map(fn ($line) => ltrim(trim($line), '-• '))->filter();
    $phone = preg_replace('/[^0-9+]/', '', (string) $tenant->phone);
@endphp
<a class="admission-skip" href="#admission-main">Skip to admissions</a>
<header class="admission-masthead">
    <div class="admission-width admission-bar">
        <a class="admission-brand" href="{{ url('/apply') }}">
            <img src="{{ $logoPath }}" width="46" height="46" alt="">
            <span>{{ $tenant->name }}<small>Admissions</small></span>
        </a>
        <nav aria-label="Admissions navigation">
            <a href="#requirements">Requirements</a>
            <a href="{{ url('/apply/status') }}">Track application <span aria-hidden="true">↗</span></a>
        </nav>
    </div>
</header>
<main id="admission-main" class="admission-width">
    <section class="admission-hero">
        <div class="hero-message">
            <div class="admission-cycle">
                @if($settings->academic_year)<span class="admission-overline">{{ $settings->academic_year }} intake</span>@endif
                <span class="cycle-status {{ $open ? 'is-open' : '' }}">{{ $open ? 'Applications open' : 'Applications closed' }}</span>
            </div>
            <h1>Admissions at {{ $tenant->name }}</h1>
            <p class="hero-description">{{ $open
                ? ($settings->welcome_message ?: 'Apply online, upload the documents your school requests, and keep your application number to track the decision.')
                : 'New applications are currently closed. You can still track an application you’ve already submitted.' }}</p>
            @if(session('error'))<p class="admission-alert" role="alert">{{ session('error') }}</p>@endif
            <div class="admission-actions">
                @if($open)
                    <a class="admission-button primary" href="{{ url('/apply/form') }}">Start application <span aria-hidden="true">→</span></a>
                @endif
                <a class="admission-button {{ $open ? 'secondary' : 'primary' }}" href="{{ url('/apply/status') }}">Track application <span aria-hidden="true">→</span></a>
            </div>
            <p class="admission-lookup-note">For tracking, have your application number and the guardian phone number used on the form.</p>
        </div>
        <figure class="admission-photo">
            <img src="{{ asset('brand/admissions-classroom.webp') }}" width="900" height="600" alt="">
            <figcaption>Illustrative classroom photo</figcaption>
        </figure>
    </section>

    <dl class="admission-facts" aria-label="Application dates and fee">
        <div><dt>Opening date</dt><dd>{{ $settings->opens_on?->format('d M Y') ?? 'Contact the school' }}</dd></div>
        <div><dt>Closing date</dt><dd>{{ $settings->closes_on?->format('d M Y') ?? 'To be announced' }}</dd></div>
        <div><dt>Application fee</dt><dd>{{ $settings->application_fee > 0 ? '₦'.number_format($settings->application_fee, $settings->application_fee == floor($settings->application_fee) ? 0 : 2) : 'Free' }}</dd></div>
    </dl>

    <div class="admission-details" id="requirements">
        <section class="admission-card">
            <h2>What you’ll need</h2>
            <ul class="admission-checklist">
                @forelse($requirements as $requirement)
                    <li>{{ $requirement }}</li>
                @empty
                    <li>Student and guardian contact details</li>
                    @if($settings->require_passport)<li>Recent passport photograph</li>@endif
                    @if($settings->require_birth_cert)<li>Birth certificate or age declaration</li>@endif
                    @if($settings->require_report_card)<li>Most recent school report card</li>@endif
                @endforelse
            </ul>
        </section>
        <section class="admission-card">
            <h2>Class levels</h2>
            @if($classLevels->isEmpty())
                <p>Contact the school for placement information.</p>
            @else
                <ul class="admission-levels">@foreach($classLevels as $level)<li>{{ $level->name }}</li>@endforeach</ul>
            @endif
        </section>
    </div>
</main>
<footer class="admission-footer">
    <div class="admission-width admission-bar">
        <div><strong>{{ $tenant->name }}</strong>@if($tenant->address)<p>{{ $tenant->address }}</p>@endif</div>
        <div>@if($settings->footer_note)<p>{{ $settings->footer_note }}</p>@endif
            @if($phone)<a href="tel:{{ $phone }}">Call admissions: {{ $tenant->phone }}</a>@endif
        </div>
    </div>
</footer>
</body>
</html>
