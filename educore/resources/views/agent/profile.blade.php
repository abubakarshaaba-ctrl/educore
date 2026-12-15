@extends('agent.layout')
@section('title','Profile & Bank Details')
@section('content')
<div class="agent-profile">
    <section class="agent-panel agent-content">
        <form class="agent-form" method="POST" action="{{ route('agent.portal.profile.update') }}">
            @csrf
            <h2>Contact details</h2>
            <dl class="agent-form-grid">
                <div><dt class="agent-muted">Full name</dt><dd>{{ $agent->name }}</dd></div>
                <div><dt class="agent-muted">Email</dt><dd style="overflow-wrap:anywhere">{{ $agent->email }}</dd></div>
            </dl>
            <div class="agent-form-grid">
                <label class="agent-field">Phone<input type="tel" name="phone" maxlength="30" autocomplete="tel" value="{{ old('phone', $agent->phone) }}"></label>
                <label class="agent-field">State / location<input name="state" maxlength="80" autocomplete="address-level1" value="{{ old('state', $agent->state) }}"></label>
            </div>
            <h2 id="bank-details">Bank details for payouts</h2>
            @foreach(['bank_name' => ['Bank name', 100], 'bank_account_number' => ['Account number', 30], 'bank_account_name' => ['Account holder', 150]] as $field => [$label, $length])
                <label class="agent-field">{{ $label }}<input name="{{ $field }}" maxlength="{{ $length }}" value="{{ old($field, $agent->{$field}) }}" @if($field === 'bank_account_number') inputmode="numeric" @endif>
                    @error($field)<span class="agent-field-error">{{ $message }}</span>@enderror
                </label>
            @endforeach
            <button class="btn" type="submit">Save details</button>
        </form>
    </section>
    <section class="agent-panel agent-content">
        <form class="agent-form" method="POST" action="{{ route('agent.portal.password') }}">
            @csrf
            <h2>Change password</h2>
            @foreach(['current_password' => 'Current password', 'password' => 'New password', 'password_confirmation' => 'Confirm new password'] as $field => $label)
                <label class="agent-field">{{ $label }}<input name="{{ $field }}" type="password" autocomplete="{{ $field === 'current_password' ? 'current-password' : 'new-password' }}" @if($field !== 'current_password') minlength="8" @endif required>
                    @error($field)<span class="agent-field-error">{{ $message }}</span>@enderror
                </label>
            @endforeach
            <button class="btn" type="submit">Update password</button>
        </form>
    </section>
</div>
@endsection

