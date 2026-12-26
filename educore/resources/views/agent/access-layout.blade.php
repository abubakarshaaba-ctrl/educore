@extends('layouts.auth')
@section('auth-body')
<style>
.auth-shell--refined .agent-access-fields {
    display:grid;
    grid-template-columns:repeat(2,minmax(0,1fr));
    gap:0 14px;
}
.auth-shell--refined .agent-password-help {display:flex;justify-content:flex-end;margin:0 0 10px}
.auth-shell--refined .agent-access-support {margin:14px 0 0;font-size:13px;color:var(--ec-muted)}
@media(max-width:520px){
    .auth-shell--refined .agent-access-fields {grid-template-columns:minmax(0,1fr)}
}
.auth-shell--refined .agent-brand-highlights {display:grid;gap:12px;list-style:none;margin:20px 0 0;padding:0}
.auth-shell--refined .agent-brand-highlights li {display:flex;align-items:flex-start;gap:11px;color:#e0e9f7;font-size:12px;line-height:1.4}
.auth-shell--refined .agent-brand-highlights svg {flex:none;color:#f2c35b;margin-top:1px}
.auth-shell--refined .agent-brand-highlights strong {display:block;color:white;font-size:13px;font-weight:650;margin-bottom:2px}
.auth-shell--refined .agent-brand-highlights span {display:block}
</style>
@php
    $applying = request()->routeIs('agent.register*');
    $agentHighlights = $applying ? [
        ['application', 'Submit your application', 'EduCoreNG reviews your details before activating your account.'],
        ['link', 'Get a personal referral link', 'Once approved, sign in to copy and share your link with schools.'],
        ['earnings', 'Earn commissions', 'Earn on qualifying subscriptions from schools you refer.'],
    ] : [
        ['school', 'Track referrals', 'See which schools signed up through your link.'],
        ['earnings', 'Review earnings', 'Check approved commissions and payout history.'],
    ];
@endphp
<div class="auth-shell auth-shell--refined" style="--tenant-primary:var(--ec-navy);--tenant-accent:var(--ec-gold)">
    @include('auth.refined-brand')
    <main class="auth-panel">
        <section class="auth-card" aria-labelledby="agent-access-heading">
            <div class="auth-portal-context">
                <span class="auth-portal-context__icon" aria-hidden="true">
                    <img src="{{ asset('assets/brand/educore-icon.svg') }}" alt="" width="24" height="24">
                </span>
                <span>
                    <span class="auth-portal-context__label">EduCoreNG Agent Portal</span>
                    <span class="auth-portal-context__meta">{{ $applying ? 'Agent application' : 'Agent sign-in' }}</span>
                </span>
            </div>
            <header class="auth-card__header">
                <h2 class="auth-title" id="agent-access-heading">@yield('agent-heading')</h2>
                <p class="auth-subtitle">@yield('agent-description')</p>
            </header>
            @if($errors->any())<x-auth.alert type="error">{{ $errors->first() }}</x-auth.alert>@endif
            @if(session('success'))<x-auth.alert type="ok">{{ session('success') }}</x-auth.alert>@endif
            @yield('agent-form')
            <div class="auth-register-link">
                <span>{{ $applying ? 'Already have an agent account?' : 'New to the agent programme?' }}</span>
                @if($applying)
                    <a href="{{ route('agent.portal.login') }}">Sign in</a>
                @else
                    <a href="{{ route('agent.register') }}">Apply to become an agent</a>
                @endif
            </div>
            <p class="agent-access-support"><a class="ec-link" href="mailto:support@educoreng.online">Email support</a> · <a class="ec-link" href="{{ url('/') }}">EduCoreNG home</a></p>
        </section>
    </main>
</div>
@endsection


