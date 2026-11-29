@extends('layouts.super')
@section('title','Agent — '.$agent->name)
@section('page-title','Agent Details')

@push('styles')
<style>
.breadcrumb{display:flex;align-items:center;gap:8px;font-size:13px;color:var(--slate-light);margin-bottom:20px;min-width:0}
.breadcrumb a{color:var(--indigo);text-decoration:none;font-weight:500}
.breadcrumb svg{width:14px;height:14px;flex:0 0 auto}
.two-col{display:grid;grid-template-columns:minmax(0,280px) minmax(0,1fr);gap:16px;align-items:start}
.two-col>div{min-width:0}
.stats-row{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px;margin-bottom:16px}
.stat-card{background:white;border:1px solid var(--border);border-radius:10px;padding:14px 16px;min-width:0}
.stat-val{font-size:20px;font-weight:800;color:var(--midnight);overflow-wrap:anywhere}
.stat-lbl{font-size:10px;font-weight:700;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;margin-top:2px}
.card{background:white;border:1px solid var(--border);border-radius:12px;box-shadow:0 1px 3px rgba(0,0,0,.05);overflow:hidden;margin-bottom:14px;min-width:0}
.card-header{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;display:flex;align-items:center;justify-content:space-between;gap:10px}
.card-title{font-size:13px;font-weight:700;color:var(--midnight)}
.card-body{padding:18px;min-width:0}
.info-row{display:flex;justify-content:space-between;align-items:center;gap:12px;padding:10px 18px;border-bottom:1px solid var(--border);font-size:13px;min-width:0}
.info-row:last-child{border-bottom:none}
.info-key{color:var(--slate);font-size:12px;flex:0 0 auto}
.info-val{font-weight:600;color:var(--midnight);min-width:0;max-width:64%;text-align:right;overflow-wrap:anywhere;word-break:break-word}
.agent-av{width:56px;height:56px;border-radius:50%;background:var(--indigo);color:white;font-size:22px;font-weight:700;display:flex;align-items:center;justify-content:center;margin:0 auto 10px}
.tbl{width:100%;max-width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch}
table{width:100%;min-width:680px;border-collapse:collapse}
thead th{font-size:11px;font-weight:600;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:10px 16px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border);white-space:nowrap}
tbody td{padding:11px 16px;border-bottom:1px solid var(--border);font-size:13px;color:var(--midnight);vertical-align:middle}
tbody tr:last-child td{border-bottom:none}
tbody tr:hover td{background:#F8FAFC}
.badge{display:inline-flex;font-size:11px;font-weight:600;padding:3px 8px;border-radius:20px}
.badge-on{background:#ECFDF5;color:var(--emerald)}
.badge-off{background:#FEF2F2;color:var(--crimson)}
.badge-pending{background:#FFFBEB;color:var(--amber)}
.badge-approved{background:#ECFDF5;color:var(--emerald)}
.badge-paid{background:#EFF6FF;color:var(--indigo)}
.badge-rejected{background:#FEF2F2;color:var(--crimson)}
.btn{display:inline-flex;align-items:center;gap:5px;padding:8px 14px;font-size:13px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;text-decoration:none;transition:all 150ms}
.btn-primary{background:var(--indigo);color:white}.btn-primary:hover{background:#1D4ED8}
.btn-sm{padding:5px 10px;font-size:11px}
.btn-success{background:var(--emerald);color:white}
.btn-ghost{background:white;color:var(--midnight);border:1px solid var(--border)}
.btn-danger{background:#FEF2F2;color:var(--crimson);border:1px solid #FECACA}
.form-group{margin-bottom:14px;min-width:0}
.form-label{display:block;font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em;margin-bottom:5px;overflow-wrap:anywhere}
.form-control{width:100%;max-width:100%;padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:7px;background:#F8FAFC;outline:none;transition:border-color 200ms;min-width:0}
.form-control:focus{border-color:var(--indigo);box-shadow:0 0 0 3px rgba(37,99,235,.1);background:white}
.alert-success{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--emerald);margin-bottom:16px}
.alert-error{background:#FEF2F2;border:1px solid #FECACA;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--crimson);margin-bottom:16px}
@media(max-width:900px){
    .two-col{grid-template-columns:1fr}
    .stats-row{grid-template-columns:repeat(2,minmax(0,1fr))}
}
@media(max-width:640px){
    .breadcrumb{flex-wrap:wrap;margin-bottom:14px;overflow-wrap:anywhere}
    .stats-row{grid-template-columns:1fr}
    .card-header{padding:12px 14px;align-items:flex-start;flex-wrap:wrap}
    .card-body{padding:14px}
    .info-row{align-items:flex-start;padding:10px 14px;gap:10px}
    .info-key{flex:0 0 38%;line-height:1.4}
    .info-val{flex:1 1 auto;max-width:none;line-height:1.4}
    .tbl{overflow:visible}
    .tbl table{display:block;width:100%;min-width:0}
    .tbl thead{display:none}
    .tbl tbody{display:grid;gap:10px;padding:10px}
    .tbl tbody tr{display:block;width:100%;border:1px solid var(--border);border-radius:9px;overflow:hidden;background:#fff}
    .tbl tbody tr:hover td{background:#fff}
    .tbl tbody td{display:flex;align-items:flex-start;justify-content:space-between;gap:12px;width:100%;padding:10px 12px;border-bottom:1px solid var(--border);text-align:right;overflow-wrap:anywhere}
    .tbl tbody td:last-child{border-bottom:none}
    .tbl tbody td::before{flex:0 0 86px;content:"";font-size:10px;font-weight:700;color:var(--slate-light);letter-spacing:.05em;text-transform:uppercase;text-align:left}
    .tbl tbody td:nth-child(1)::before{content:"School"}
    .tbl tbody td:nth-child(2)::before{content:"Date"}
    .tbl tbody td:nth-child(3)::before{content:"Sale Amount"}
    .tbl tbody td:nth-child(4)::before{content:"Commission"}
    .tbl tbody td:nth-child(5)::before{content:"Status"}
    .tbl tbody td[colspan]{display:block;text-align:center;padding:28px 16px}
    .tbl tbody td[colspan]::before{display:none}
    .card-body .btn{max-width:100%}
}
@media(max-width:380px){
    .info-row{display:block}
    .info-key{display:block;margin-bottom:5px}
    .info-val{display:block;max-width:100%;text-align:left}
}
</style>
<link rel="stylesheet" href="{{ asset('brand/educore-super-agents.css') }}">
@include('partials.dashboard-metric-styles')
@endpush

@section('content')
<div class="agent-workspace">
@include('super.agent-navigation')
<div class="breadcrumb">
    <a href="{{ route('super.agents.index') }}">Agents</a>
    <svg viewBox="0 0 24 24" fill="currentColor"><path d="M10 6L8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z"/></svg>
    {{ $agent->name }}
</div>

@if(session('success'))<div class="alert-success">✓ {{ session('success') }}</div>@endif
@if($errors->any())<div class="alert-error">{{ $errors->first() }}</div>@endif

<div class="two-col">
    {{-- LEFT: Agent Profile --}}
    <div>
        <div class="card">
            <div style="padding:22px;text-align:center;border-bottom:1px solid var(--border)">
                <div class="agent-av">{{ strtoupper(substr($agent->name, 0, 1)) }}</div>
                <div style="font-size:16px;font-weight:700;color:var(--midnight);overflow-wrap:anywhere">{{ $agent->name }}</div>
                <div style="font-size:12px;color:var(--slate-light);margin-top:3px;overflow-wrap:anywhere;word-break:break-word">{{ $agent->email }}</div>
                <div style="margin-top:8px">
                    @if($agent->trashed())
                        <span class="badge badge-off">Removed</span>
                    @elseif($agent->is_active)
                        <span class="badge badge-on">Active</span>
                    @else
                        <span class="badge badge-off">Inactive</span>
                    @endif
                </div>
            </div>
            <div class="info-row">
                <span class="info-key">Referral Code</span>
                <span class="info-val" style="font-family:monospace;letter-spacing:.1em;color:var(--indigo)">{{ $agent->referral_code }}</span>
            </div>
            <div class="info-row">
                <span class="info-key">Referral Link</span>
                <span class="info-val">
                    <a href="{{ $agent->referralLink() }}" target="_blank" rel="noopener" style="color:var(--indigo);text-decoration:none;overflow-wrap:anywhere;word-break:break-all">{{ $agent->referralLink() }}</a>
                </span>
            </div>
            <div class="info-row">
                <span class="info-key">Commission Rate</span>
                <span class="info-val" style="color:var(--emerald)">{{ $agent->commission_rate }}%</span>
            </div>
            <div class="info-row"><span class="info-key">Phone</span><span class="info-val">{{ $agent->phone ?? '—' }}</span></div>
            <div class="info-row"><span class="info-key">State</span><span class="info-val">{{ $agent->state ?? '—' }}</span></div>
            <div class="info-row"><span class="info-key">Total Earned</span><span class="info-val" style="color:var(--emerald)">₦{{ number_format($agent->total_earned) }}</span></div>
            <div class="info-row"><span class="info-key">Total Paid</span><span class="info-val">₦{{ number_format($agent->total_paid) }}</span></div>
            <div class="info-row"><span class="info-key">Unpaid Balance</span><span class="info-val" style="color:var(--crimson)">₦{{ number_format($agent->unpaidBalance()) }}</span></div>
            @if($agent->bank_name)
            <div class="info-row"><span class="info-key">Bank</span><span class="info-val">{{ $agent->bank_name }}</span></div>
            <div class="info-row"><span class="info-key">Account No.</span><span class="info-val" style="font-family:monospace">{{ $agent->bank_account_number }}</span></div>
            <div class="info-row"><span class="info-key">Account Name</span><span class="info-val">{{ $agent->bank_account_name }}</span></div>
            @endif
        </div>

        {{-- Actions --}}
        <div class="card">
            <div class="card-header"><span class="card-title">Actions</span></div>
            <div class="card-body">
                {{-- Record Payout --}}
                @if($agent->unpaidBalance() > 0)
                <div class="form-group" style="border:1px solid var(--border);border-radius:8px;padding:14px;margin-bottom:14px">
                    <div style="font-size:12px;font-weight:700;color:var(--midnight);margin-bottom:10px">Record Payout</div>
                    <p style="margin-bottom:10px">Record a transfer you have already made to this agent.</p><form method="POST" action="{{ route('super.agents.pay', $agent) }}">
                        @csrf
                        <div class="form-group">
                            <label class="form-label">Amount (₦) — Max ₦{{ number_format($agent->unpaidBalance()) }}</label>
                            <input type="number" name="amount" class="form-control" max="{{ $agent->unpaidBalance() }}" min="1" step="0.01" required>
                        </div>
                        <div class="form-group" style="margin-bottom:10px">
                            <label class="form-label">Reference / Note</label>
                            <input type="text" name="note" class="form-control" placeholder="Transfer reference...">
                        </div>
                        <button type="submit" class="btn btn-success" style="width:100%;justify-content:center">Record Payment</button>
                    </form>
                </div>
                @endif

                {{-- Toggle status --}}
                @if($agent->is_active)
                <form method="POST" action="{{ route('super.agents.toggle', $agent) }}" style="margin-bottom:8px">
                    @csrf @method('PATCH')
                    <button class="btn {{ $agent->is_active ? 'btn-danger':'btn-success' }}" style="width:100%;justify-content:center">
                        {{ $agent->is_active ? 'Disable Agent' : 'Enable Agent' }}
                    </button>
                </form>
                @endif

                @unless($agent->trashed())
                <div class="form-group" style="border:1px solid var(--border);border-radius:8px;padding:14px">
                    <div style="font-size:12px;font-weight:700;color:var(--midnight);margin-bottom:10px">Update Agent Password</div>
                    <form method="POST" action="{{ route('super.agents.password.update', $agent) }}">
                        @csrf
                        @method('PATCH')
                        <div class="form-group">
                            <label class="form-label">New Password</label>
                            <input type="password" name="password" class="form-control" required placeholder="Minimum 8 characters">
                        </div>
                        <div class="form-group" style="margin-bottom:10px">
                            <label class="form-label">Confirm Password</label>
                            <input type="password" name="password_confirmation" class="form-control" required placeholder="Repeat password">
                        </div>
                        <button type="submit" class="btn btn-primary" style="width:100%;justify-content:center">Update Password</button>
                    </form>
                </div>
                <details class="agent-disclosure">
                    <summary>Remove agent account</summary>
                    <p>This revokes portal access and stops new referrals. Financial history remains available using the Removed filter.</p>
                    <form method="POST" action="{{ route('super.agents.destroy', $agent) }}">
                        @csrf
                        @method('DELETE')
                        <button class="btn btn-danger" type="submit">Confirm removal</button>
                    </form>
                </details>
                @endunless
            </div>
        </div>
    </div>

    {{-- RIGHT: Stats + Referrals --}}
    <div>
        @include('agent.metrics', ['items' => [
    ['Referrals', number_format($referrals->total()), 'school'],
    ['Commission earned', '₦'.number_format($agent->total_earned, 2), 'money'],
    ['Paid out', '₦'.number_format($agent->total_paid, 2), 'check'],
    ['Unpaid balance', '₦'.number_format($agent->unpaidBalance(), 2), 'money'],
]])

        <div class="card">
            <div class="card-header"><span class="card-title">Referral History</span></div>
            <p class="scroll-note">Swipe to see more columns.</p><div class="agent-records" tabindex="0" role="region" aria-label="Referral history"><table>
                <thead>
                    <tr><th>School</th><th>Date</th><th>Sale Amount</th><th>Commission</th><th>Status</th><th>Action</th></tr>
                </thead>
                <tbody>
                @forelse($referrals as $ref)
                <tr>
                    <td><strong>{{ optional($ref->tenant)->name ?? 'School #'.$ref->tenant_id }}</strong></td>
                    <td style="font-size:12px;color:var(--slate-light)">{{ \Carbon\Carbon::parse($ref->sale_date)->format('d M Y') }}</td>
                    <td>₦{{ number_format($ref->sale_amount) }}</td>
                    <td style="font-weight:600;color:var(--emerald)">₦{{ number_format($ref->commission_amount) }}</td>
                    <td><span class="badge badge-{{ $ref->status }}">{{ ucfirst($ref->status) }}</span></td>
                    <td>@if($ref->status === 'pending')
                        <form method="POST" action="{{ route('super.agents.referrals.approve', $ref) }}">
                            @csrf
                            <button class="btn btn-primary btn-sm" type="submit">Approve commission</button>
                        </form>
                    @else — @endif</td>
                </tr>
                @empty
                <tr><td colspan="6" style="text-align:center;padding:40px;color:var(--slate-light)">No referrals recorded yet.</td></tr>
                @endforelse
                </tbody>
            </table></div>
            <div style="padding:12px 16px">{{ $referrals->links() }}</div>
        </div>
        <section class="card">
            <div class="card-header"><h2 class="card-title">Payout history</h2></div>
            <p class="scroll-note">Swipe to see more columns.</p>
            <div class="agent-records" tabindex="0" role="region" aria-label="Payout history">
                <table>
                    <thead><tr><th scope="col">Date</th><th scope="col" class="money">Amount</th><th scope="col">Reference</th><th scope="col">Status</th></tr></thead>
                    <tbody>
                    @forelse($payouts as $payout)
                        <tr><td>{{ $payout->created_at?->format('d M Y') ?? '—' }}</td><td class="money">₦{{ number_format($payout->amount, 2) }}</td><td>{{ $payout->reference ?? '—' }}</td><td>{{ ucfirst($payout->status) }}</td></tr>
                    @empty
                        <tr><td colspan="4">No payouts recorded yet.</td></tr>
                    @endforelse
                    </tbody>
                </table>
            </div>
            @if($payouts->hasPages())<div class="card-body">{{ $payouts->links() }}</div>@endif
        </section>
    </div>
</div>
</div>
@endsection

