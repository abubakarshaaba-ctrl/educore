@extends('agent.access-layout')
@section('page-title', 'Agent Application — EduCore')
@section('agent-heading', 'Apply to become an agent')
@section('agent-description', 'Submit your contact details and choose a password for your agent account.')
@section('agent-info')
    <h2>Refer schools to EduCore</h2>
    <p>Once your application is approved, you’ll get a personal referral link and access to the Agent Portal.</p>
    <ul><li>Share your link with schools</li><li>Track commissions from qualifying subscriptions</li></ul>
@endsection
@section('agent-form')
<form method="POST" action="{{ route('agent.register.post') }}">
    @csrf
    <div class="access-fields">
        @foreach([
            'name' => ['Full name', 'text', 'name', 150],
            'phone' => ['Phone number', 'tel', 'tel', 30],
            'email' => ['Email address', 'email', 'email', 254],
            'state' => ['State or territory', 'text', 'address-level1', 80],
        ] as $field => [$label, $type, $autocomplete, $length])
            <div class="ec-form-group">
                <label class="ec-label" for="{{ $field }}">{{ $label }}</label>
                <input id="{{ $field }}" name="{{ $field }}" type="{{ $type }}" class="ec-input{{ $errors->has($field) ? ' ec-input--error' : '' }}" value="{{ old($field) }}" autocomplete="{{ $autocomplete }}" maxlength="{{ $length }}" required>
                @error($field)<p class="ec-field-error">{{ $message }}</p>@enderror
            </div>
        @endforeach
        <x-auth.password-input id="password" label="Password" autocomplete="new-password" :hasError="$errors->has('password')" />
        <x-auth.password-input id="password_confirmation" label="Confirm password" autocomplete="new-password" :hasError="$errors->has('password_confirmation')" />
    </div>
    <p class="access-recovery">Use at least eight characters. You can sign in after your application is approved.</p>
    <x-auth.submit-button>Submit application</x-auth.submit-button>
</form>
@endsection

