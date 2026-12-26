@extends('layouts.auth')
@section('page-title', 'Agent password recovery — EduCoreNG')
@section('auth-body')
@php $resetting = isset($resetToken); @endphp
<div class="auth-shell">
    <aside class="auth-brand">
        <div class="auth-brand__top"><x-auth.logo /></div>
        <div class="auth-brand__body">
            <h1 class="auth-brand__title">EduCoreNG <span>Agent Portal</span></h1>
            <p class="auth-brand__lead">Recover access to your referrals, commissions and payouts.</p>
        </div>
    </aside>
    <main class="auth-panel">
        <section class="auth-card" aria-labelledby="recovery-title">
            <header class="auth-card__header">
                <h2 class="auth-title" id="recovery-title">{{ $resetting ? 'Choose a new password' : 'Reset your password' }}</h2>
                <p class="auth-subtitle">{{ $resetting ? 'Use at least eight characters.' : 'Enter the email address on your agent account.' }}</p>
            </header>
            @if(session('status'))<x-auth.alert type="ok">{{ session('status') }}</x-auth.alert>@endif
            @if($errors->any())<x-auth.alert type="error">{{ $errors->first() }}</x-auth.alert>@endif
            <form method="POST" action="{{ route($resetting ? 'agent.portal.password.reset.submit' : 'agent.portal.password.email') }}">
                @csrf
                @if($resetting)<input type="hidden" name="token" value="{{ $resetToken }}">@endif
                <div class="ec-form-group">
                    <label class="ec-label" for="email">Agent email address</label>
                    <input class="ec-input" type="email" name="email" id="email" value="{{ old('email', $email ?? '') }}" autocomplete="email" required>
                </div>
                @if($resetting)
                    <x-auth.password-input id="password" label="New password" autocomplete="new-password" />
                    <x-auth.password-input id="password_confirmation" name="password_confirmation" label="Confirm new password" autocomplete="new-password" />
                @endif
                <x-auth.submit-button>{{ $resetting ? 'Update password' : 'Send reset link' }}</x-auth.submit-button>
            </form>
            <p class="ec-hint">
                <a class="ec-link" href="{{ route('agent.portal.login') }}">Back to agent sign-in</a>
                @if($resetting) · <a class="ec-link" href="{{ route('agent.portal.password.request') }}">Request a new link</a>@endif
            </p>
        </section>
    </main>
</div>
@endsection

