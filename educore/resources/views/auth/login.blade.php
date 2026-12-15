@extends('layouts.auth')

@section('page-title', 'Sign In - EduCoreNG')

@section('auth-body')
<div class="auth-shell auth-shell--refined" style="--tenant-primary: var(--ec-navy); --tenant-accent: var(--ec-gold);">
    @include('auth.refined-brand')

    <main class="auth-panel">
        <section class="auth-card" aria-labelledby="login-heading">
            <div class="auth-portal-context">
                <span class="auth-portal-context__icon" aria-hidden="true">
                    <svg viewBox="0 0 24 24" fill="none"><path d="M4 20V9l8-5 8 5v11M8 20v-7h8v7M3 20h18" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg>
                </span>
                <span>
                    <span class="auth-portal-context__label">EduCoreNG Sign In</span>
                    <span class="auth-portal-context__meta">All users — one door</span>
                </span>
            </div>

            <header class="auth-card__header">
                <h2 class="auth-title" id="login-heading">Welcome back</h2>
                <p class="auth-subtitle">Sign in with your email address, staff ID, or student ID.</p>
            </header>

            @if($errors->any())
                <x-auth.alert type="error">{{ $errors->first() }}</x-auth.alert>
            @endif
            @if(session('status'))
                <x-auth.alert type="ok">{{ session('status') }}</x-auth.alert>
            @endif

            <form method="POST" action="{{ route('login') }}" novalidate>
                @csrf
                <div class="ec-form-group">
                    <label class="ec-label" for="login_id">Email, Staff ID, or Student ID</label>
                    <input id="login_id" class="ec-input{{ $errors->has('login_id') ? ' ec-input--error' : '' }}"
                        type="text" name="login_id" value="{{ old('login_id') }}"
                        autocomplete="username" required
                        placeholder="Enter your email or ID"
                        aria-invalid="{{ $errors->has('login_id') ? 'true' : 'false' }}"
                        @if($errors->has('login_id')) aria-describedby="login_id-error" @endif>
                    @error('login_id')<p class="ec-field-error" id="login_id-error">{{ $message }}</p>@enderror
                </div>

                <div class="ec-form-group">
                    <label class="ec-label" for="password">Password</label>
                    <div class="ec-input-wrap">
                        <input id="password" class="ec-input{{ $errors->has('password') ? ' ec-input--error' : '' }}"
                            type="password" name="password" autocomplete="current-password" required
                            placeholder="Enter your password"
                            aria-invalid="{{ $errors->has('password') ? 'true' : 'false' }}">
                        <button class="ec-eye-btn" type="button" data-ec-eye="password" aria-label="Show password" aria-pressed="false">
                            <svg class="ec-eye-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                                <path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6Z"/><circle cx="12" cy="12" r="3"/>
                            </svg>
                        </button>
                    </div>
                    @error('password')<p class="ec-field-error">{{ $message }}</p>@enderror
                </div>

                <div style="display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px">
                    <label class="ec-remember">
                        <input type="checkbox" name="remember" value="1">
                        <span>Keep me signed in</span>
                    </label>
                    <a href="{{ route('password.request') }}" style="font-size:13px;color:var(--ec-navy);font-weight:600;text-decoration:none">Forgot password?</a>
                </div>

                <x-auth.submit-button>Sign in</x-auth.submit-button>
            </form>

            <div class="auth-register-link">
                <span>Setting up a new school?</span>
                <a href="{{ route('school.register') }}">Get started <svg viewBox="0 0 16 16" fill="none" width="13" height="13"><path d="M3 8h10M9 4l4 4-4 4" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg></a>
            </div>
        </section>
    </main>
</div>
@endsection
