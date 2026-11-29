@extends('agent.access-layout')
@section('page-title', 'Agent Sign In — EduCore')
@section('agent-heading', 'Sign in to your agent account')
@section('agent-description', 'Use the email address and password for your approved account.')
@section('agent-info')
    <h2>Manage your referrals</h2>
    <p>Use the portal to share your referral link and follow each school you refer.</p>
    <ul><li>Track school referrals</li><li>Review commissions and payouts</li></ul>
@endsection
@section('agent-form')
<form method="POST" action="{{ route('agent.portal.login.post') }}">
    @csrf
    <div class="ec-form-group">
        <label class="ec-label" for="email">Email address</label>
        <input id="email" class="ec-input{{ $errors->has('email') ? ' ec-input--error' : '' }}" type="email" name="email" value="{{ old('email') }}" autocomplete="email" required>
        @error('email')<p class="ec-field-error">{{ $message }}</p>@enderror
    </div>
    <x-auth.password-input id="password" label="Password" autocomplete="current-password" :hasError="$errors->has('password')" />
    <p class="access-recovery"><a class="ec-link" href="{{ route('agent.portal.password.request') }}">Forgot your password?</a></p>
    <x-auth.submit-button>Sign in</x-auth.submit-button>
</form>
@endsection

