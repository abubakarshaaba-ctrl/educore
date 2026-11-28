<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Application Status — {{ $tenant->name }}</title>

    <link rel="stylesheet" href="{{ asset('brand/educore-admissions.css') }}">
@include('portal.admissions.portal-theme')
<style>
body.admission-status{margin:0;background:#eef3f8;color:#122742;padding:32px 20px;min-height:100vh}
.admission-status .container{width:100%;max-width:1060px;margin:auto}
.admission-status .topbar{display:flex;align-items:center;gap:14px;padding:18px 24px;background:#102744;border-radius:16px;margin-bottom:28px;color:white}
.admission-status .school-name{font-size:1rem;font-weight:700;color:white;overflow-wrap:anywhere}
.admission-status .page-intro{margin-bottom:22px}
.admission-status .page-intro h1{margin:0 0 6px;font-size:clamp(1.75rem,4vw,2.5rem);line-height:1.15}
.admission-status .page-intro p{margin:0;color:#50617a}
.admission-status .status-layout{display:grid;grid-template-columns:minmax(0,1.25fr) minmax(0,1fr);gap:20px;align-items:start}
.admission-status .card{background:white;border:1px solid #d8e2ee;border-radius:16px;min-width:0;padding:24px;margin:0 0 18px;box-shadow:0 6px 18px #10274408}
.admission-status h2{font-size:1.12rem;margin:0 0 10px}
.admission-status .fee-amount{display:block;font-size:1.8rem;line-height:1.25;margin-top:6px;font-weight:750;overflow-wrap:anywhere}
.admission-status .status-banner{display:grid;gap:6px;background:#f2f6fc;border:1px solid #d8e2ee;border-radius:12px;padding:15px;margin-bottom:18px}
.admission-status .status-pending{background:#fffaea;border-color:#eed79d}
.admission-status .status-admitted{background:#edf9f2;border-color:#b6dec6}
.admission-status .status-rejected{background:#fff2f3;border-color:#efc9cd}
.admission-status .status-label{font-weight:750}
.admission-status .status-msg{color:#40536c}
.admission-status .info-grid,.admission-status .bank-info{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px;margin:0}
.admission-status .info-item{min-width:0;padding:10px 0;border-bottom:1px solid #edf1f6}
.admission-status .k,.admission-status .bank-info dt{font-size:.83rem;color:#50617a;margin:0 0 4px}
.admission-status .v,.admission-status .bank-info dd{margin:0;overflow-wrap:anywhere;font-weight:650}
.admission-status .app-num{font-family:inherit}
.admission-status .payment-options{display:flex;flex-wrap:wrap;gap:10px;margin:16px 0 0}
.admission-status .payment-options form{margin:0}
.admission-status .btn,.admission-status .transfer-panel summary{min-height:44px;display:inline-flex;align-items:center;justify-content:center;border:1px solid #102744;border-radius:8px;padding:10px 14px;background:#102744;color:white;font:inherit;font-weight:700;text-decoration:none;cursor:pointer}
.admission-status .btn-outline,.admission-status .transfer-panel summary{color:#102744;background:white;border-color:#a9b9cd}
.admission-status .transfer-panel{width:100%}
.admission-status .transfer-panel summary{display:flex;justify-content:space-between;list-style:none}
.admission-status .transfer-panel summary::-webkit-details-marker{display:none}
.admission-status .transfer-panel summary::after{content:"+";font-size:1.2rem}
.admission-status .transfer-panel[open] summary::after{content:"−"}
.admission-status .transfer-content{display:grid;gap:14px;margin-top:10px;padding:15px;border:1px solid #d8e2ee;border-radius:11px;background:#f7faff}
.admission-status .transfer-content p{margin:0;color:#40536c}
.admission-status .transfer-form{display:grid;gap:8px}
.admission-status .transfer-form label{font-weight:700}
.admission-status .transfer-form input:not([type=hidden]){width:100%;min-height:44px;padding:9px 11px;border:1px solid #9eafc4;border-radius:8px;background:white;color:#102744;font:inherit}
.admission-status :focus-visible{outline:3px solid #bd820b;outline-offset:3px}
.admission-status .doc-list{margin:0;padding:0;list-style:none}
.admission-status .doc-item{display:flex;gap:10px;align-items:center;padding:10px 0;border-bottom:1px solid #edf1f6}
@media(max-width:760px){body.admission-status{padding:16px 12px}.admission-status .status-layout{grid-template-columns:1fr;gap:0}.admission-status .fee-column{grid-row:1}.admission-status .card{padding:17px}.admission-status .topbar{padding:13px 16px;margin-bottom:20px}}
@media(max-width:370px){.admission-status .info-grid,.admission-status .bank-info{grid-template-columns:1fr}}
</style>
</head>
<body class="admission-page admission-flow admission-status">
<div class="container">

    <div class="topbar">
        <img src="{{ $tenant->logo_path ? asset('storage/'.preg_replace('#^storage/#', '', ltrim($tenant->logo_path, '/'))) : asset('brand/educore-icon.svg') }}" alt="" width="42" height="42" style="flex:none;object-fit:contain;border-radius:8px;background:white">
        <div>
            <div class="school-name">{{ $tenant->name }}</div>
            <div style="font-size:12px;color:#dce8f6">Application Status</div>
        </div>
    </div>

<header class="page-intro"><h1>Application status</h1><p>Track your admission and manage your application fee.</p></header>
<main class="status-layout">
<div class="fee-column">
@if(in_array($admission->payment_status, ['pending', 'paid', 'waived'], true))
<div class="card" aria-label="Application fee">
    <h2>Application fee</h2>
    <p>{{ $admission->payment_status === 'pending' ? 'Awaiting payment' : ucfirst($admission->payment_status) }}
        @if($admission->application_fee_due !== null) <strong class="fee-amount">₦{{ number_format($admission->application_fee_due, 2) }}</strong> @endif</p>
    <div class="payment-options">
    @if(($admission->payment_status === 'pending' && !$admission->transfer_reference && !in_array($admission->status, ['withdrawn', 'rejected'], true)) || ($admission->payment_status === 'paid' && $admission->application_fee_paid_at))
        <form method="POST" action="{{ url('/apply/status') }}">
            @csrf
            <input type="hidden" name="application_number" value="{{ $admission->application_number }}">
            <input type="hidden" name="guardian_phone" value="{{ $phone }}">
            <button class="btn" type="submit" name="action" value="{{ $admission->payment_status === 'paid' ? 'receipt' : 'pay' }}">{{ $admission->payment_status === 'paid' ? 'Download payment receipt' : 'Pay application fee' }}</button>
        </form>
    @endif
    @if($admission->payment_status === 'pending' && $admission->transfer_reference)
        <p role="status">Transfer reference submitted. The school will verify it before marking the fee paid.</p>
    @elseif($admission->payment_status === 'pending' && $bank && $admission->application_fee_due > 0 && !$admission->payment_reference && !in_array($admission->status, ['withdrawn', 'rejected'], true))
        <details class="transfer-panel">
            <summary>Pay by bank transfer</summary>
            <div class="transfer-content"><dl class="bank-info"><div><dt>Bank</dt><dd>{{ $bank->bank_name }}</dd></div><div><dt>Account number</dt><dd>{{ $bank->account_number }}</dd></div><div><dt>Account holder</dt><dd>{{ $bank->account_name }}</dd></div></dl>

            <p>Transfer exactly ₦{{ number_format($admission->application_fee_due, 2) }} and submit the bank reference below.</p>
            <form method="POST" action="{{ url('/apply/status') }}" class="transfer-form">
                @csrf
                <input type="hidden" name="application_number" value="{{ $admission->application_number }}">
                <input type="hidden" name="guardian_phone" value="{{ $phone }}">
                <input type="hidden" name="transfer_bank_id" value="{{ $bank->id }}">
                <label for="transfer-reference">Bank transaction reference</label>
                <input id="transfer-reference" name="transfer_reference" minlength="5" maxlength="100" required>
                <button class="btn" type="submit" name="action" value="transfer">Submit transfer reference</button>
            </form>
            </div>
        </details>
    @endif
</div></div>
@endif
</div>
<div class="application-column">


    @php
        $statusMessages = [
            'pending' => $admission->payment_status === 'pending' ? 'Your application is saved. The school will review it once your fee is verified.' : 'Your application is awaiting review.',
            'shortlisted' => 'Congratulations! Your application has been shortlisted. We will contact you for the next step.',
            'admitted'    => 'Congratulations! Your ward has been offered admission to our school. Please contact us to complete enrollment.',
            'rejected'    => 'We regret to inform you that your application was not successful this time. Please contact the school for more information.',
            'withdrawn'   => 'This application has been withdrawn.',
        ];
    @endphp

    <div class="card">
        <h2>Application details</h2>
        <div class="status-banner status-{{ $admission->status }}">
            <div class="status-label">{{ ucfirst($admission->status) }}</div>
            <div class="status-msg">{{ $statusMessages[$admission->status] ?? '' }}</div>
        </div>

        <div class="info-grid">
            <div class="info-item"><div class="k">Applicant</div><div class="v">{{ $admission->first_name }} {{ $admission->last_name }}</div></div>
            <div class="info-item"><div class="k">Application No</div><div class="v"><span class="app-num">{{ $admission->application_number }}</span></div></div>
            <div class="info-item"><div class="k">Class Applied</div><div class="v">{{ optional($classLevel)->name ?? '—' }}</div></div>
            <div class="info-item"><div class="k">Date Applied</div><div class="v">{{ \Carbon\Carbon::parse($admission->application_date)->format('d M Y') }}</div></div>
            @if($admission->interview_date)
            <div class="info-item"><div class="k">Interview Date</div><div class="v">{{ \Carbon\Carbon::parse($admission->interview_date)->format('d M Y') }}</div></div>
            @endif
            @if($admission->decision_date)
            <div class="info-item"><div class="k">Decision Date</div><div class="v">{{ \Carbon\Carbon::parse($admission->decision_date)->format('d M Y') }}</div></div>
            @endif
        </div>
    </div>

    @if($documents->count())
    <div class="card">
        <div style="font-size:13px;font-weight:700;color:#475569;text-transform:uppercase;letter-spacing:.05em;margin-bottom:12px">Submitted Documents</div>
        <ul class="doc-list">
            @foreach($documents as $doc)
            <li class="doc-item">
                <span class="doc-icon">&#128196;</span>
                {{ ucwords(str_replace('_',' ',$doc->document_type)) }}
                <span style="margin-left:auto;font-size:11px;color:#94A3B8">Uploaded</span>
            </li>
            @endforeach
        </ul>
    </div>
    @endif

</div></main>
    <a href="{{ url('/apply') }}" class="btn btn-outline">Back to Portal</a>
    @if($tenant->phone)<p style="text-align:center;font-size:13px;color:#94A3B8;margin-top:12px;overflow-wrap:anywhere">Questions? Call: <strong>{{ $tenant->phone }}</strong></p>@endif
</div>
</body>
</html>

