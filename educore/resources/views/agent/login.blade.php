@extends('layouts.auth')
@section('page-title', 'Agent Portal Access - EduCore')
@section('auth-body')
<div class="auth-shell">
    <aside class="auth-brand" aria-labelledby="agent-signin-title">
        <div class="auth-brand__top"><x-auth.logo /></div>
        <div class="auth-brand__body">
            <h1 class="auth-brand__title" id="agent-signin-title">EduCore <span>Agent Portal</span></h1>
            <p class="auth-brand__lead">Share your referral link, track referred schools, and review commission and payout history.</p>
        </div>
    </aside>
    <main class="auth-panel">
        <section class="auth-card" aria-labelledby="agent-signin-heading">
            <header class="auth-card__header">
                <h2 class="auth-title" id="agent-signin-heading">Sign in as an agent</h2>
                <p class="auth-subtitle">Use the email and password from your approved agent application.</p>
            </header>
  @if($errors->any())<x-auth.alert type="error">{{ $errors->first() }}</x-auth.alert>@endif
  @if(session('success'))<x-auth.alert type="ok">{{ session('success') }}</x-auth.alert>@endif
  <form method="POST" action="{{ route('agent.portal.login.post') }}">@csrf
    <div class="ec-form-group"><label class="ec-label" for="email">Email Address</label><input id="email" class="ec-input{{ $errors->has('email') ? ' ec-input--error' : '' }}" type="email" name="email" value="{{ old('email') }}" autocomplete="email" required>@error('email')<p class="ec-field-error">{{ $message }}</p>@enderror</div>
    <x-auth.password-input id="password" label="Password" autocomplete="current-password" :hasError="$errors->has('password')" />
    <p class="ec-hint"><a class="ec-link" href="{{ route('agent.portal.password.request') }}">Forgot your password?</a></p>
    <x-auth.submit-button>Sign In to Agent Portal →</x-auth.submit-button>
  </form>
  <div class="ec-hint" style="margin-top:16px"><span class="ec-hint">Not an approved agent yet?</span><a class="ec-link" href="{{ route('agent.register') }}">Apply for agent access →</a></div>
  <p class="ec-hint" style="margin-top:16px">Need help? <a class="ec-link" href="mailto:support@educoreng.online">Email support</a> or <a class="ec-link" href="tel:+2347065595768">call support</a>.</p>
  <a class="ec-link" href="{{ url('/') }}">Back to EduCore home →</a>
</section>
</main>
</div>
@endsection

