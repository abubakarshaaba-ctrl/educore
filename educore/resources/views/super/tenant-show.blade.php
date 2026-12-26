@extends('layouts.super')
@section('title','School Details')
@section('page-title','School Details')

@push('styles')
<style>
.pg{display:grid;grid-template-columns:minmax(0,280px) minmax(0,1fr);gap:16px;width:100%;max-width:100%;min-width:0}
.pg>div{min-width:0;max-width:100%}
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:14px;min-width:0;max-width:100%}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight);display:flex;align-items:center;justify-content:space-between;gap:10px;min-width:0}
.info-row{display:grid;grid-template-columns:minmax(72px,auto) minmax(0,1fr);align-items:start;gap:12px;padding:9px 16px;border-bottom:1px solid var(--border);font-size:13px;min-width:0}
.info-row:last-child{border-bottom:none}
.ik{color:var(--slate);font-size:12px;min-width:0}
.iv{font-weight:600;color:var(--midnight);min-width:0;max-width:100%;overflow-wrap:anywhere;word-break:break-word;text-align:right}
.iv a{display:inline;max-width:100%;overflow-wrap:anywhere;word-break:break-word}
.tbl{width:100%;max-width:100%;min-width:0;overflow-x:auto;-webkit-overflow-scrolling:touch}
table{width:100%;border-collapse:collapse}
thead th{font-size:10px;font-weight:700;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:8px 14px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border)}
tbody td{padding:10px 14px;border-bottom:1px solid var(--border);font-size:13px}
tbody tr:last-child td{border-bottom:none}
.btn{display:inline-flex;align-items:center;justify-content:center;gap:5px;padding:8px 14px;font-size:12.5px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;text-decoration:none;transition:all 150ms;max-width:100%;white-space:normal;text-align:center}
.btn-p{background:var(--indigo);color:white}.btn-sm{padding:4px 10px;font-size:11px}.btn-ghost{background:white;color:var(--midnight);border:1px solid var(--border)}
.btn[disabled]{opacity:.55;cursor:not-allowed}
.badge{display:inline-flex;max-width:100%;font-size:10px;font-weight:600;padding:2px 8px;border-radius:20px;white-space:normal;text-align:center;line-height:1.35}
.b-active{background:#ECFDF5;color:var(--emerald)}.b-suspended,.b-subscription_expired{background:#FEF2F2;color:var(--crimson)}.b-pending{background:#EFF6FF;color:#2563EB}
.back{font-size:13px;color:var(--indigo);text-decoration:none;display:inline-flex;align-items:center;gap:4px;margin-bottom:16px;max-width:100%}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px;min-width:0}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em;overflow-wrap:anywhere}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%;min-width:0;max-width:100%}
.progress{height:8px;background:#E5E7EB;border-radius:999px;overflow:hidden}
.progress span{display:block;height:100%;background:var(--indigo)}
.check-list{display:flex;flex-direction:column;gap:8px;padding:14px 16px;min-width:0}
.check-item{font-size:12px;line-height:1.45;padding:8px 10px;border-radius:8px;overflow-wrap:anywhere}
.check-blocking{background:#FEF2F2;color:var(--crimson)}
.check-warning{background:#FFFBEB;color:#92400E}
.check-complete{background:#ECFDF5;color:var(--emerald)}
.danger-card{border-color:#FECACA}
.danger-card .ch{background:#FFF7F7;color:#B42318}
.danger-copy{font-size:12px;color:#667085;line-height:1.55;margin-bottom:12px;overflow-wrap:anywhere}
.danger-btn{width:100%;justify-content:center;background:#B42318;color:white}
@media(max-width:900px){
  .pg{grid-template-columns:minmax(0,1fr)}
  .pg>div{width:100%}
}
@media(max-width:640px){
  .card{border-radius:10px}
  .ch{padding:12px 14px}
  .info-row{grid-template-columns:minmax(84px,32%) minmax(0,1fr);gap:10px;padding:10px 14px}
  .iv{text-align:left}
  .tbl table{min-width:460px}
  .check-list{padding:12px 14px}
  .btn{min-height:40px}
}
@media(max-width:380px){
  .info-row{grid-template-columns:1fr;gap:3px}
  .ik{font-size:10.5px;font-weight:700;text-transform:uppercase;letter-spacing:.04em}
  .iv{font-size:12.5px}
}
</style>
@endpush

@section('content')
@if(session('success'))<div class="alert-success">{{ session('success') }}</div>@endif
@if($reset = session('password_reset_result'))
<div class="alert-success" style="background:#FFFBEB;border:1px solid #FDE68A;color:#78350F;padding:14px 16px;border-radius:10px;margin-bottom:14px">
  <strong style="display:block;margin-bottom:6px">Temporary password — copy it now</strong>
  <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap">
    <input id="temporary-password" class="fc" style="max-width:340px;background:white;font-family:monospace;font-weight:700" type="text" readonly value="{{ $reset['temporary_password'] }}">
    <button type="button" class="btn btn-ghost" onclick="navigator.clipboard?.writeText(document.getElementById('temporary-password').value)">Copy</button>
  </div>
  <div style="font-size:11px;line-height:1.5;margin-top:8px">Give this password directly to {{ $reset['name'] }}. It is shown only on this page load. Existing web/mobile sessions were revoked and a new password is required after sign-in.</div>
</div>
@endif
@if($errors->any())<div class="alert-error">{{ $errors->first() }}</div>@endif

<a href="{{ route('super.tenants') }}" class="back">&larr; Back to Schools</a>

<div class="pg">
  <div>
    <div class="card">
      <div style="padding:20px;text-align:center;border-bottom:1px solid var(--border)">
        @if($tenant->logo_path)
          <img src="{{ asset($tenant->logo_path) }}" style="width:64px;height:64px;border-radius:50%;object-fit:cover;margin:0 auto 10px;display:block" alt="{{ $tenant->name }} logo">
        @else
          <div style="width:64px;height:64px;border-radius:50%;background:var(--indigo);color:white;font-size:24px;font-weight:700;display:flex;align-items:center;justify-content:center;margin:0 auto 10px">{{ strtoupper(substr($tenant->name,0,1)) }}</div>
        @endif
        <div style="font-size:15px;font-weight:700">{{ $tenant->name }}</div>
        <div style="font-size:11px;color:var(--slate-light);margin-top:3px">{{ $tenant->subdomain ? $tenant->subdomain.'.educore.test' : 'No local subdomain set' }}</div>
        <div style="margin-top:8px"><span class="badge b-{{ $tenant->status }}">{{ ucfirst($tenant->status) }} &middot; {{ \App\Services\PricingService::capacityFor($tenant) }} students</span></div>
      </div>

      <div class="info-row"><span class="ik">Email</span><span class="iv">{{ $tenant->email }}</span></div>
      <div class="info-row"><span class="ik">Phone</span><span class="iv">{{ $tenant->phone ?? '-' }}</span></div>
      <div class="info-row"><span class="ik">Location</span><span class="iv">{{ $tenant->address ?? '-' }}</span></div>
      <div class="info-row"><span class="ik">Users</span><span class="iv">{{ $tenant->users->count() }}</span></div>
      <div class="info-row"><span class="ik">Expires</span><span class="iv">{{ $tenant->subscription_expires_at ? \Carbon\Carbon::parse($tenant->subscription_expires_at)->format('d M Y') : '-' }}</span></div>
      <div class="info-row"><span class="ik">School Portal</span><span class="iv"><a href="{{ route('tenant.portal.landing', $tenant->slug) }}" target="_blank" rel="noopener">/school/{{ $tenant->slug }}</a></span></div>
      <div class="info-row"><span class="ik">School Login</span><span class="iv"><a href="{{ route('tenant.login', $tenant->slug) }}" target="_blank" rel="noopener">/school/{{ $tenant->slug }}/login</a></span></div>
      <div class="info-row"><span class="ik">Admissions</span><span class="iv"><a href="{{ route('portal.landing', $tenant->slug) }}" target="_blank" rel="noopener">/apply/{{ $tenant->slug }}</a></span></div>
      <div class="info-row"><span class="ik">Local Host Login</span><span class="iv"><a href="{{ $onboardingStatus->urls['local_subdomain_login'] ?? '#' }}" target="_blank" rel="noopener">{{ $onboardingStatus->urls['local_subdomain_login'] ?? '-' }}</a></span></div>
      @if(!empty($onboardingStatus->urls['custom_domain']))
        <div class="info-row"><span class="ik">Custom Domain</span><span class="iv"><a href="{{ $onboardingStatus->urls['custom_domain'] }}" target="_blank" rel="noopener">{{ $onboardingStatus->urls['custom_domain'] }}</a></span></div>
      @endif

      <div style="padding:12px 16px">
        <a href="{{ route('super.tenant.edit', $tenant) }}" class="btn btn-p" style="width:100%;justify-content:center;margin-bottom:8px">Edit School</a>
        <a href="{{ route('super.white-label', $tenant) }}" class="btn btn-ghost" style="width:100%;justify-content:center;margin-bottom:8px">White-label Settings</a>
        <form method="POST" action="{{ route('super.tenant.toggle',$tenant) }}">
          @csrf @method('PATCH')
          <input type="hidden" name="status" value="{{ $tenant->status === 'active' ? 'suspended' : 'active' }}">
          <input type="hidden" name="reason" value="{{ $tenant->status === 'active' ? 'Suspended from the Platform Super Admin school profile.' : 'Activated from the Platform Super Admin school profile.' }}">
          <button type="submit" class="btn {{ $tenant->status === 'active' ? 'btn-ghost':'btn-p' }}" style="width:100%;justify-content:center">
            {{ $tenant->status === 'active' ? 'Suspend School':'Activate School' }}
          </button>
        </form>
      </div>
    </div>

    <div class="card">
      <div class="ch">Onboarding Readiness</div>
      <div style="padding:14px 16px">
        <div style="display:flex;justify-content:space-between;font-size:12px;margin-bottom:8px">
          <strong>{{ $onboardingStatus->progress_percentage }}% complete</strong>
          <span>{{ $onboardingStatus->complete ? 'Ready' : 'Setup required' }}</span>
        </div>
        <div class="progress"><span style="width:{{ $onboardingStatus->progress_percentage }}%"></span></div>
      </div>
      <div class="check-list">
        @forelse($onboardingStatus->blocking_items as $item)
          <div class="check-item check-blocking">{{ $item }}</div>
        @empty
          <div class="check-item check-complete">No blocking readiness items.</div>
        @endforelse
        @foreach($onboardingStatus->warning_items as $item)
          <div class="check-item check-warning">{{ $item }}</div>
        @endforeach
      </div>
    </div>

    <div class="card danger-card">
      <div class="ch">Remove School</div>
      <form method="POST" action="{{ route('super.tenant.destroy', $tenant) }}" style="padding:16px" onsubmit="return confirm('Remove this school and immediately disable all of its accounts and mobile sessions?')">
        @csrf @method('DELETE')
        <div class="danger-copy">This safely removes the school from the active platform, disables its users, and revokes mobile sessions. Records remain recoverable for audit and legal retention.</div>
        <div class="fg">
          <label class="fl">Reason for removal</label>
          <textarea class="fc" name="reason" rows="3" minlength="10" maxlength="500" required>{{ old('reason') }}</textarea>
        </div>
        <div class="fg">
          <label class="fl">Type “{{ $tenant->name }}”</label>
          <input class="fc" type="text" name="confirmation" autocomplete="off" required>
        </div>
        <div class="fg">
          <label class="fl">Your current password</label>
          <input class="fc" type="password" name="current_password" autocomplete="current-password" required>
        </div>
        <button type="submit" class="btn danger-btn">Remove School</button>
      </form>
    </div>
  </div>

  <div>
    <div class="card">
      <div class="ch">Payment History</div>
      <div class="tbl"><table>
        <thead><tr><th>Amount</th><th>Date</th><th>Method</th></tr></thead>
        <tbody>
        @forelse($payments as $pay)
        <tr>
            <td style="font-weight:700">NGN {{ number_format($pay->amount) }}</td>
            <td style="font-size:11px">{{ \Carbon\Carbon::parse($pay->paid_at)->format('d M Y') }}</td>
            <td style="font-size:11px;text-transform:capitalize">{{ $pay->payment_method ?? '-' }}</td>
        </tr>
        @empty
        <tr><td colspan="3" style="text-align:center;padding:20px;color:var(--slate-light)">No payments recorded</td></tr>
        @endforelse
        </tbody>
      </table></div>
    </div>

    <div class="card">
      <div class="ch">Tenant Administrator Recovery</div>
      <div style="padding:14px 16px;font-size:12px;color:var(--slate);line-height:1.55;border-bottom:1px solid var(--border)">
        Use this only when normal email recovery is unavailable. EduCoreNG generates a temporary password, revokes existing sessions and forces the administrator to create a new password.
      </div>
      @forelse($tenantAdmins as $admin)
      <div style="padding:14px 16px;border-bottom:1px solid var(--border)">
        <div style="font-size:13px;font-weight:700;color:var(--midnight)">{{ $admin->name }}</div>
        <div style="font-size:11px;color:var(--slate-light);margin:2px 0 10px;overflow-wrap:anywhere">{{ $admin->email }} · {{ $admin->is_active ? 'Active' : 'Inactive' }}</div>
        <form method="POST" action="{{ route('super.tenant.admin.reset-password', [$tenant, $admin]) }}" onsubmit="return confirm('Reset this tenant administrator password and revoke all existing sessions?')">
          @csrf
          <div class="fg">
            <label class="fl">Reason</label>
            <textarea class="fc" name="reason" rows="2" minlength="10" maxlength="500" required>{{ old('reason') }}</textarea>
          </div>
          <div class="fg">
            <label class="fl">Your Platform Super Admin Password</label>
            <input class="fc" type="password" name="current_password" autocomplete="current-password" required>
          </div>
          <button type="submit" class="btn btn-p" {{ (!$admin->is_active || !$admin->isEmploymentActive()) ? 'disabled' : '' }}>Generate Temporary Password</button>
        </form>
      </div>
      @empty
      <div style="padding:16px;color:var(--slate-light);font-size:12px">No tenant administrator account is registered for this school.</div>
      @endforelse
    </div>

    <div class="card">
      <div class="ch">Renew Subscription</div>
      <div style="padding:16px;font-size:12.5px;color:var(--slate-light)">
        Renewals are pay-per-student now — generate and mark an invoice paid from
        <a href="{{ route('super.billing') }}">Billing &amp; Invoicing</a> instead of a fixed plan.
        Paying an invoice automatically extends this school's subscription and paid capacity.
      </div>
    </div>
  </div>
</div>
@endsection
