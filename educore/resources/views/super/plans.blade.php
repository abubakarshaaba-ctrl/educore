@extends('layouts.super')
@section('title', 'Pricing')
@section('page-title', 'Pricing')

@push('styles')
<style>
.pricing-grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(min(100%,300px),1fr)); gap:16px; align-items:start; }
.pricing-heading { margin-bottom:18px; }
.pricing-heading p,.pricing-card p,.pricing-card small { color:#465b75; }
.pricing-card { background:#fff; border:1px solid var(--border); padding:clamp(14px,3vw,24px); }
.pricing-card h2,.pricing-card p { margin-bottom:10px; }
.pricing-card label { display:block; font-weight:700; margin-bottom:6px; }
.pricing-card input { display:block; width:100%; padding:10px; border:1px solid #9eafc5; border-radius:8px; font:inherit; }
.pricing-card button { margin-top:14px; min-height:40px; }
.pricing-card .field-error { display:block; color:#a22525; margin-top:6px; }
.pricing-summary { display:grid; gap:8px; }
.pricing-summary div { display:flex; align-items:baseline; justify-content:space-between; flex-wrap:wrap; gap:6px 12px; padding:10px; border-radius:8px; background:#edf4ff; }
.pricing-summary div:first-child { background:#e7f7ef; }
.pricing-summary div:last-child { background:#fff4df; }
.pricing-summary dd { font-weight:800; }
</style>
@include('partials.billing-workspace-styles')
@endpush

@section('content')
<div class="billing-redesign">
<div class="pricing-heading">
    <h1>Subscription pricing</h1>
    <p>Set the rate schools pay for each active student per term.</p>
</div>
@if(session('success'))
    <div class="alert-s" role="status">{{ session('success') }}</div>
@endif
<div class="pricing-grid">
    <section class="pricing-card card">
        <h2>Edit termly rate</h2>
        <p>New quotes use the saved rate. Issued invoices keep their original totals.</p>
        <form method="POST" action="{{ route('super.plans.save') }}">
            @csrf
            <label for="term-rate">Price per student per term (₦)</label>
            <input id="term-rate" name="term_rate" type="number" min="1" max="{{ \App\Services\PricingService::MAX_TERM_RATE }}" step="1"
                value="{{ old('term_rate', $rate) }}" required aria-describedby="term-rate-help @error('term_rate') term-rate-error @enderror" @error('term_rate') aria-invalid="true" @enderror>
            <small id="term-rate-help">Enter a whole-naira amount. The annual rate is three times the termly rate.</small>
            @error('term_rate') <span class="field-error" id="term-rate-error" role="alert">{{ $message }}</span> @enderror
            <button class="btn btn-primary" type="submit">Save pricing</button>
        </form>
    </section>
    <section class="pricing-card card">
        <h2>Current pricing</h2>
        <dl class="pricing-summary">
            <div><dt>Up to {{ \App\Services\PricingService::FREE_THRESHOLD }} active students</dt><dd>Free</dd></div>
            <div><dt>112-day term per student</dt><dd>₦{{ number_format($rate) }}</dd></div>
            <div><dt>365-day annual plan per student</dt><dd>₦{{ number_format($rate * 3) }}</dd></div>
        </dl>
    </section>
</div>
</div>
@endsection
