@extends('layouts.app')
@section('title', 'Bank Accounts')
@section('page-title', 'Fee Setup')

@include('fees.partials.setup-styles')

@push('styles')
<style>
    .ec-control.is-invalid{border-color:var(--crimson)}
    .ec-help{font-size:12px;color:var(--slate);line-height:1.45}
    .ec-invalid{font-size:12px;color:var(--crimson)}
    .ec-meta{font-size:11px;color:var(--slate);margin-top:2px}
    .ec-code{font-family:ui-monospace,SFMono-Regular,Menlo,Monaco,Consolas,monospace;font-size:12px}
    .ec-badge{display:inline-flex;align-items:center;padding:4px 8px;border-radius:999px;font-size:11px;font-weight:700}
    .ec-badge-info{background:var(--brand-navy-soft);color:var(--brand-navy)}
    .ec-badge-success{background:#ECFDF5;color:#047857}

</style>
@endpush

@section('content')
@include('fees.partials.workspace-navigation')

@if(session('success'))
    <div class="ec-alert ec-alert-success" role="status">{{ session('success') }}</div>
@endif
@if($errors->any())
    <div class="ec-alert ec-alert-error" role="alert">{{ $errors->first() }}</div>
@endif

<div class="fee-grid">
    <section class="ec-card" aria-labelledby="bank-accounts-heading">
        <div class="ec-card-head">
            <span class="ec-card-title" id="bank-accounts-heading">Bank Accounts</span>
            <span class="ec-count">{{ $subaccounts->count() }} {{ $subaccounts->count() === 1 ? 'account' : 'accounts' }}</span>
        </div>

        @if($subaccounts->count())
            <div class="ec-table-wrap table-wrap">
                <table class="ec-table fee-setup-register" role="table">
                    <thead role="rowgroup">
                        <tr role="row">
                            <th scope="col" role="columnheader">Purpose</th>
                            <th scope="col" role="columnheader">Bank</th>
                            <th scope="col" role="columnheader">Account No.</th>
                            <th scope="col" role="columnheader">Gateway</th>
                            <th scope="col" role="columnheader">Status</th>
                        </tr>
                    </thead>
                    <tbody role="rowgroup">
                        @foreach($subaccounts as $sub)
                            <tr role="row">
                                <td role="cell" data-label="Purpose">
                                    <strong>{{ $sub->purpose_name }}</strong>
                                    <div class="ec-meta">{{ $sub->account_name }}</div>
                                </td>
                                <td role="cell" data-label="Bank">{{ $sub->bank_name }}</td>
                                <td role="cell" data-label="Account number" class="ec-code">{{ $sub->account_number }}</td>
                                <td role="cell" data-label="Gateway"><span class="ec-badge ec-badge-info">{{ ucfirst($sub->gateway) }}</span></td>
                                <td role="cell" data-label="Status"><span class="ec-badge ec-badge-success">Active</span></td>
                            </tr>
                        @endforeach
                    </tbody>
                </table>
            </div>
        @else
            <div class="ec-empty">
                <strong>No bank accounts yet</strong>
                Add the first collection account using the form.
            </div>
        @endif
    </section>

    <section class="ec-card" aria-labelledby="add-bank-account-heading">
        <div class="ec-card-head"><span class="ec-card-title" id="add-bank-account-heading">Add Bank Account</span></div>
        <div class="ec-card-body">
            <form method="POST" action="{{ route('fees.subaccounts.store') }}" class="ec-stack">
                @csrf
                <div class="ec-field">
                    <label class="ec-label" for="purpose_name">Purpose Name <span class="ec-required">*</span></label>
                    <input id="purpose_name" type="text" name="purpose_name" class="ec-control {{ $errors->has('purpose_name') ? 'is-invalid' : '' }}" value="{{ old('purpose_name') }}" placeholder="e.g. Tuition Account" required>
                    @error('purpose_name')<div class="ec-invalid">{{ $message }}</div>@enderror
                </div>

                <div class="ec-field">
                    <label class="ec-label" for="account_name">Account Name <span class="ec-required">*</span></label>
                    <input id="account_name" type="text" name="account_name" class="ec-control" value="{{ old('account_name') }}" placeholder="e.g. Greenfield Academy Ltd" required>
                </div>

                <div class="ec-field">
                    <label class="ec-label" for="bank_name">Bank Name <span class="ec-required">*</span></label>
                    <select id="bank_name" name="bank_name" class="ec-control" required>
                        <option value="">Select bank</option>
                        @foreach(['Access Bank','First Bank','GTBank','UBA','Zenith Bank','Fidelity Bank','FCMB','Sterling Bank','Union Bank','Polaris Bank','Wema Bank','Keystone Bank','Heritage Bank','Stanbic IBTC','Standard Chartered'] as $bank)
                            <option value="{{ $bank }}" {{ old('bank_name') === $bank ? 'selected' : '' }}>{{ $bank }}</option>
                        @endforeach
                    </select>
                </div>

                <div class="ec-field">
                    <label class="ec-label" for="account_number">Account Number <span class="ec-required">*</span></label>
                    <input id="account_number" type="text" name="account_number" class="ec-control {{ $errors->has('account_number') ? 'is-invalid' : '' }}" value="{{ old('account_number') }}" placeholder="10-digit NUBAN" maxlength="10" inputmode="numeric" pattern="[0-9]{10}" required>
                    <div class="ec-help">Enter the 10-digit Nigerian bank account number.</div>
                    @error('account_number')<div class="ec-invalid">{{ $message }}</div>@enderror
                </div>

                <div class="ec-field">
                    <label class="ec-label" for="gateway">Payment Gateway <span class="ec-required">*</span></label>
                    <select id="gateway" name="gateway" class="ec-control" required>
                        <option value="paystack" {{ old('gateway') === 'paystack' ? 'selected' : '' }}>Paystack</option>
                        <option value="monnify" {{ old('gateway') === 'monnify' ? 'selected' : '' }}>Monnify</option>
                        <option value="flutterwave" {{ old('gateway') === 'flutterwave' ? 'selected' : '' }}>Flutterwave</option>
                    </select>
                </div>

                <div class="ec-field">
                    <label class="ec-label" for="gateway_subaccount_code">Gateway Subaccount Code</label>
                    <input id="gateway_subaccount_code" type="text" name="gateway_subaccount_code" class="ec-control" value="{{ old('gateway_subaccount_code') }}" placeholder="e.g. ACCT_xxxxxx">
                    <div class="ec-help">Optional. Leave blank when the selected payment gateway does not require a subaccount code.</div>
                </div>

                <button type="submit" class="ec-btn ec-btn-primary ec-btn-block">Add Bank Account</button>
            </form>
        </div>
    </section>
</div>
@endsection