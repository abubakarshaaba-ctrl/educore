<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Admissions | {{ $tenant->name }}</title>
    <meta name="description" content="Apply to {{ $tenant->name }} or check your application status.">
    <link rel="icon" href="/brand/favicon.svg">
    <link rel="stylesheet" href="{{ asset('brand/educore-admissions.css') }}">
</head>
<body class="admission-page admission-home">
@php
    $open = $settings->isCurrentlyOpen();
    $logoPath = $tenant->logo_path ? asset('storage/'.ltrim($tenant->logo_path, '/')) : asset('brand/educore-icon.svg');
    $requirements = collect(preg_split('/\r\n|\r|\n/', (string) $settings->requirements))->map(fn ($line) => ltrim(trim($line), '-• '))->filter();
@endphp
<header class="admission-masthead">
    <div class="admission-width admission-bar">
        <a class="admission-brand" href="{{ url('/apply') }}"><img src="{{ $logoPath }}" alt=""><span>{{ $tenant->name }}<small>Online admissions</small></span></a>
        <nav aria-label="Admissions navigation"><a href="#requirements">Requirements</a><a class="admission-button outline" href="{{ url('/apply/status') }}">Track application</a></nav>
    </div>
</header>
<main>
    <section class="admission-hero">
        <div class="admission-width hero-layout">
            <div class="hero-message">
                @if($settings->academic_year)<p class="admission-overline">{{ $settings->academic_year }} admissions</p>@endif
                <h1>Apply to {{ $tenant->name }}</h1>
                <p>{{ $open
                    ? ($settings->welcome_message ?: 'Complete the application online, upload the requested documents, and follow the school’s decision with your application number.')
                    : 'New applications are currently closed. You can still track an application you’ve already submitted.' }}</p>
                @if(session('error'))<p class="admission-alert" role="alert">{{ session('error') }}</p>@endif
                <div class="admission-actions">
                    @if($open)<a class="admission-button gold" href="{{ url('/apply/form') }}">Start application <span aria-hidden="true">→</span></a>@endif
                    <a class="admission-button light" href="{{ url('/apply/status') }}">Check application status</a>
                </div>
            </div>
            <aside class="admission-cycle" aria-labelledby="admission-cycle-title">
                <span class="cycle-status {{ $open ? 'is-open' : '' }}">{{ $open ? 'Applications open' : 'Applications closed' }}</span>
                <h2 id="admission-cycle-title">Application details</h2>
                <dl>
                    <div><dt>Application fee</dt><dd>{{ $settings->application_fee > 0 ? '₦'.number_format($settings->application_fee, $settings->application_fee == floor($settings->application_fee) ? 0 : 2) : 'Free' }}</dd></div>
                    <div><dt>Opening date</dt><dd>{{ $settings->opens_on?->format('d M Y') ?? 'School calendar' }}</dd></div>
                    <div><dt>Closing date</dt><dd>{{ $settings->closes_on?->format('d M Y') ?? 'To be announced' }}</dd></div>
                </dl>
                <p class="cycle-help">Already applied? Keep your application number and the guardian phone number used on the form.</p>
            </aside>
        </div>
    </section>
    <div class="admission-width admission-details" id="requirements">
        <section class="admission-card">
            <h2>What to have ready</h2>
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
                <p>Choose the intended class in the application form. The school will confirm placement after review.</p>
                <ul class="admission-levels">@foreach($classLevels as $level)<li>{{ $level->name }}</li>@endforeach</ul>
            @endif
        </section>
    </div>
</main>
<footer class="admission-footer">
    <div class="admission-width admission-bar">
        <div><strong>{{ $tenant->name }}</strong>@if($tenant->address)<p>{{ $tenant->address }}</p>@endif</div>
        <div>@if($settings->footer_note)<p>{{ $settings->footer_note }}</p>@endif
            @if($tenant->phone)<a href="tel:{{ preg_replace('/[^0-9+]/', '', $tenant->phone) }}">{{ $tenant->phone }}</a>@endif
        </div>
    </div>
</footer>
</body>
</html>
