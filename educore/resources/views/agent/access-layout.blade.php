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
</style>
@php $applying = request()->routeIs('agent.register*'); @endphp
<div class="auth-shell auth-shell--refined" style="--tenant-primary:var(--ec-navy);--tenant-accent:var(--ec-gold)">
    @include('auth.refined-brand')
    <main class="auth-panel">
        <section class="auth-card" aria-labelledby="agent-access-heading">
            <div class="auth-portal-context">
                <span class="auth-portal-context__icon" aria-hidden="true">
                    <img src="{{ asset('assets/brand/educore-icon.svg') }}" alt="" width="24" height="24">
                </span>
                <span>
                    <span class="auth-portal-context__label">EduCore Agent Portal</span>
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
            <p class="agent-access-support"><a class="ec-link" href="mailto:support@educoreng.online">Email support</a> · <a class="ec-link" href="{{ url('/') }}">EduCore home</a></p>
        </section>
    </main>
</div>
@endsection

