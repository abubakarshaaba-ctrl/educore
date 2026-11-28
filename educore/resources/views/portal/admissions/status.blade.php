<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Application Status — {{ $tenant->name }}</title>
<style>
*{margin:0;padding:0;box-sizing:border-box}
body{font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;background:#F1F5F9;min-height:100vh;padding:24px 16px;color:#1E293B}
.container{max-width:600px;margin:0 auto;min-width:0}
.topbar{background:white;border-radius:12px;padding:14px 18px;margin-bottom:16px;display:flex;align-items:center;gap:12px;border:1px solid #E2E8F0;min-width:0}
.topbar>div:last-child{min-width:0}
.admission-status .topbar .school-name{font-weight:700;color:#fff;font-size:15px;overflow-wrap:anywhere}
.card{background:white;border-radius:16px;padding:28px;border:1px solid #E2E8F0;box-shadow:0 1px 3px rgba(0,0,0,0.06);margin-bottom:14px;min-width:0}
.status-banner{border-radius:12px;padding:20px;text-align:center;margin-bottom:20px;overflow-wrap:anywhere}
.status-pending{background:#FFFBEB;border:1px solid #FDE68A}
.status-shortlisted{background:#EFF6FF;border:1px solid #BFDBFE}
.status-admitted{background:#ECFDF5;border:1px solid #A7F3D0}
.status-rejected{background:#FEF2F2;border:1px solid #FECACA}
.status-withdrawn{background:#F1F5F9;border:1px solid #E2E8F0}
.status-icon{font-size:40px;margin-bottom:10px}
.status-label{font-size:13px;font-weight:700;text-transform:uppercase;letter-spacing:.08em;margin-bottom:4px}
.status-pending .status-label{color:#92400E}
.status-shortlisted .status-label{color:#1E40AF}
.status-admitted .status-label{color:#065F46}
.status-rejected .status-label{color:#991B1B}
.status-msg{font-size:15px;font-weight:700;color:#1E293B;overflow-wrap:anywhere}
.info-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.info-item{min-width:0}
.info-item .k{font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:.05em;color:#94A3B8;margin-bottom:3px}
.info-item .v{font-size:14px;font-weight:600;color:#1E293B;overflow-wrap:anywhere;word-break:break-word}
.doc-list{list-style:none}
.doc-item{display:flex;align-items:center;gap:10px;padding:9px 0;border-bottom:1px solid #F1F5F9;font-size:13px;color:#475569;min-width:0;overflow-wrap:anywhere}
.doc-item:last-child{border-bottom:none}
.doc-icon{font-size:18px;flex-shrink:0}
.btn{display:block;text-align:center;padding:12px 20px;font-size:14px;font-weight:700;background:#2563EB;color:white;border-radius:10px;text-decoration:none;margin-bottom:8px;transition:all 200ms}
.btn-outline{background:white;color:#2563EB;border:2px solid #2563EB}
.app-num{font-family:monospace;font-size:13px;color:#64748B;background:#F8FAFC;padding:6px 12px;border-radius:6px;display:inline-block;margin-top:4px;max-width:100%;overflow-wrap:anywhere;word-break:break-all}
@media(max-width:560px){
    body{padding:14px 10px}
    .card{padding:20px 16px;border-radius:14px}
    .topbar{padding:12px 14px}
    .info-grid{grid-template-columns:1fr}
    .status-banner{padding:16px 14px}
    .status-msg{font-size:14px}
    .doc-item{align-items:flex-start;flex-wrap:wrap}
    .doc-item>span:last-child{margin-left:28px!important;width:100%}
    .btn{min-height:44px}
}
@media(max-width:380px){
    .card{padding:16px 12px}
    .status-icon{font-size:34px}
}
</style>
    <link rel="stylesheet" href="{{ asset('brand/educore-admissions.css') }}">
@include('portal.admissions.portal-theme')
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

@if(in_array($admission->payment_status, ['pending', 'paid', 'waived'], true))
<div class="card" aria-label="Application fee">
    <h2>Application fee</h2>
    <p>{{ $admission->payment_status === 'pending' ? 'Awaiting payment' : ucfirst($admission->payment_status) }}
        @if($admission->application_fee_due !== null) · ₦{{ number_format($admission->application_fee_due, 2) }} @endif</p>
    @if(($admission->payment_status === 'pending' && !$admission->transfer_reference && !in_array($admission->status, ['withdrawn', 'rejected'], true)) || ($admission->payment_status === 'paid' && $admission->application_fee_paid_at))
        <form method="POST" action="{{ url('/apply/status') }}" style="margin-top:12px">
            @csrf
            <input type="hidden" name="application_number" value="{{ $admission->application_number }}">
            <input type="hidden" name="guardian_phone" value="{{ $phone }}">
            <button class="btn" type="submit" name="action" value="{{ $admission->payment_status === 'paid' ? 'receipt' : 'pay' }}">{{ $admission->payment_status === 'paid' ? 'Download payment receipt' : 'Pay application fee' }}</button>
        </form>
    @endif
    @if($admission->payment_status === 'pending' && $admission->transfer_reference)
        <p role="status">Transfer reference submitted. The school will verify it before marking the fee paid.</p>
    @elseif($admission->payment_status === 'pending' && $bank && $admission->application_fee_due > 0 && !$admission->payment_reference && !in_array($admission->status, ['withdrawn', 'rejected'], true))
        <details style="margin-top:14px">
            <summary>Pay by bank transfer</summary>
            <p>{{ $bank->bank_name }} · {{ $bank->account_name }}</p>
            <p><strong>Account number</strong> {{ $bank->account_number }}</p>
            <p>Transfer exactly ₦{{ number_format($admission->application_fee_due, 2) }} and submit the bank reference below.</p>
            <form method="POST" action="{{ url('/apply/status') }}" style="display:grid;gap:8px;margin-top:10px">
                @csrf
                <input type="hidden" name="application_number" value="{{ $admission->application_number }}">
                <input type="hidden" name="guardian_phone" value="{{ $phone }}">
                <input type="hidden" name="transfer_bank_id" value="{{ $bank->id }}">
                <label for="transfer-reference">Bank transaction reference</label>
                <input id="transfer-reference" name="transfer_reference" minlength="5" maxlength="100" required>
                <button class="btn" type="submit" name="action" value="transfer">Submit transfer reference</button>
            </form>
        </details>
    @endif
</div>
@endif


    @php
        $statusIcons = ['pending'=>'⏳','shortlisted'=>'⭐','admitted'=>'🎉','rejected'=>'❌','withdrawn'=>'↩️'];
        $statusMessages = [
            'pending' => $admission->payment_status === 'pending' ? 'Your application was saved. Complete payment before review.' : 'Your application is awaiting review.',
            'shortlisted' => 'Congratulations! Your application has been shortlisted. We will contact you for the next step.',
            'admitted'    => 'Congratulations! Your ward has been offered admission to our school. Please contact us to complete enrollment.',
            'rejected'    => 'We regret to inform you that your application was not successful this time. Please contact the school for more information.',
            'withdrawn'   => 'This application has been withdrawn.',
        ];
    @endphp

    <div class="card">
        <div class="status-banner status-{{ $admission->status }}">
            <div class="status-icon">{{ $statusIcons[$admission->status] ?? '📋' }}</div>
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

    <a href="{{ url('/apply') }}" class="btn btn-outline">Back to Portal</a>
    @if($tenant->phone)<p style="text-align:center;font-size:13px;color:#94A3B8;margin-top:12px;overflow-wrap:anywhere">Questions? Call: <strong>{{ $tenant->phone }}</strong></p>@endif
</div>
</body>
</html>

