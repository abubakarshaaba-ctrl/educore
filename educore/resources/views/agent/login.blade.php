@extends('agent.access-layout')
@section('page-title', 'Agent Sign In — EduCoreNG')
@section('agent-heading', 'Welcome back')
@section('agent-description', 'Use the email address and password for your approved account.')
@section('agent-form')
<form method="POST" action="{{ route('agent.portal.login.post') }}">
    @csrf
    <div class="ec-form-group">
        <label class="ec-label" for="email">Email address</label>
        <input id="email" class="ec-input{{ $errors->has('email') ? ' ec-input--error' : '' }}" type="email" name="email" value="{{ old('email') }}" autocomplete="username" placeholder="Enter your email address" required>
        @error('email')<p class="ec-field-error">{{ $message }}</p>@enderror
    </div>
    <x-auth.password-input id="password" label="Password" autocomplete="current-password" :hasError="$errors->has('password')" />
    <p class="agent-password-help"><a class="ec-link" href="{{ route('agent.portal.password.request') }}">Forgot your password?</a></p>
    <x-auth.submit-button>Sign in</x-auth.submit-button>
</form>
@endsection


