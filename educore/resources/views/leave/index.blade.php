@extends('layouts.app')
@section('title','Leave Management')
@section('page-title', $isAdmin ? 'Staff Leave Requests' : 'My Leave Requests')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.cb{padding:18px}
.fr{display:grid;grid-template-columns:repeat(3,1fr);gap:12px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%}
.fc:focus{border-color:var(--indigo);background:white}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;border-radius:8px;border:none;cursor:pointer;font-family:inherit}
.btn-p{background:var(--indigo);color:white}
.btn-g{background:#ECFDF5;color:#059669;border:1px solid #A7F3D0;padding:5px 10px;font-size:11px}
.btn-danger{background:#FEF2F2;color:#DC2626;border:1px solid #FECACA;padding:5px 10px;font-size:11px}
table{width:100%;border-collapse:collapse;font-size:13px}
th{padding:9px 14px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:#94A3B8;text-align:left}
td{padding:10px 14px;border-bottom:1px solid var(--border)}
tr:last-child td{border:none}
.badge{display:inline-flex;font-size:10px;font-weight:700;padding:2px 8px;border-radius:20px;text-transform:capitalize}
.b-pending{background:#FFFBEB;color:#D97706}.b-approved{background:#ECFDF5;color:#059669}
.b-rejected{background:#FEF2F2;color:#DC2626}.b-cancelled{background:#F1F5F9;color:#475569}
@media(max-width:700px){.fr{grid-template-columns:1fr}}

.leave-register {overflow-x:auto}
.page-content .leave-register th,.page-content .leave-register td {text-align:start;overflow-wrap:anywhere}
.page-content .leave-register thead th {background:#eef2f7;color:#334155}
.leave-actions {display:flex;flex-wrap:wrap;gap:8px}
.page-content .leave-actions .btn {min-height:40px;justify-content:center}
@media(max-width:900px) {
    .page-content .leave-register table,.leave-register tbody {display:block;min-width:0}
    .leave-register thead {position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
    .page-content .leave-register tbody tr {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;padding:14px;height:auto!important;min-height:0!important;border-bottom:1px solid var(--border)}
    .page-content .leave-register tbody td {display:block;min-width:0;padding:0;border:0;white-space:normal}
    .leave-register td[data-label="Staff"],.leave-register td[data-label="Actions"],.leave-register td[colspan] {grid-column:1/-1}
    .leave-register td[data-label]:not([data-label="Staff"]):not([data-label="Actions"])::before {display:block;content:attr(data-label);margin-bottom:4px;color:var(--slate);font:700 11px/1.3 system-ui,sans-serif}
}

.leave-form-title {margin:0}
.leave-feedback {margin:0 0 14px;padding:10px 14px;border:1px solid #a7f3d0;border-radius:8px;color:#065f46;background:#ecfdf5}
.leave-errors {border-color:#fecaca;color:#991b1b;background:#fef2f2}
.leave-errors ul {margin:6px 0 0;padding-inline-start:20px}
.leave-submit {min-height:44px;justify-content:center}
@media(max-width:600px) {.leave-submit {width:100%}.fg,.fc {min-width:0;max-width:100%}.fc {box-sizing:border-box}}
</style>
@endpush
@section('content')
@if(session('success'))
    <p class="leave-feedback" role="status">{{ session('success') }}</p>
@endif
@if($errors->any())
    <div class="leave-feedback leave-errors" role="alert">
        <strong>Review your leave request</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif
<div class="card">
    <h1 class="ch leave-form-title">Request leave</h1>
    <div class="cb">
        <form method="POST" action="{{ route('leave.store') }}">
            @csrf
            <div class="fr">
                <div class="fg"><label class="fl" for="leave-leave_type">Leave Type *</label>
                    <select name="leave_type" id="leave-leave_type" class="fc" required>
                        <option value="annual" @selected(old('leave_type', 'annual') === 'annual')>Annual</option><option value="sick" @selected(old('leave_type', 'annual') === 'sick')>Sick</option>
                        <option value="maternity" @selected(old('leave_type', 'annual') === 'maternity')>Maternity</option><option value="paternity" @selected(old('leave_type', 'annual') === 'paternity')>Paternity</option>
                        <option value="compassionate" @selected(old('leave_type', 'annual') === 'compassionate')>Compassionate</option><option value="unpaid" @selected(old('leave_type', 'annual') === 'unpaid')>Unpaid</option><option value="other" @selected(old('leave_type', 'annual') === 'other')>Other</option>
                    </select>
                </div>
                <div class="fg"><label class="fl" for="leave-start_date">Start Date *</label><input type="date" name="start_date" id="leave-start_date" value="{{ old('start_date') }}" class="fc" required></div>
                <div class="fg"><label class="fl" for="leave-end_date">End Date *</label><input type="date" name="end_date" id="leave-end_date" value="{{ old('end_date') }}" class="fc" required></div>
            </div>
            <div class="fg"><label class="fl" for="leave-reason">Reason</label><textarea name="reason" id="leave-reason" class="fc" rows="3">{{ old('reason') }}</textarea></div>
            <button type="submit" class="btn btn-p leave-submit">Submit Request</button>
        </form>
    </div>
</div>

<div class="card">
    <h2 class="ch leave-form-title">{{ $isAdmin ? 'All Leave Requests' : 'My Requests' }}</h2>
    <div class="leave-register"><table role="table">
        <thead role="rowgroup"><tr role="row">@if($isAdmin)<th scope="col" role="columnheader">Staff</th>@endif<th scope="col" role="columnheader">Type</th><th scope="col" role="columnheader">Dates</th><th scope="col" role="columnheader">Days</th><th scope="col" role="columnheader">Status</th><th scope="col" role="columnheader">Reviewed By</th><th scope="col" role="columnheader">Actions</th></tr></thead>
        <tbody role="rowgroup">
        @forelse($requests as $r)
        <tr role="row">
            @if($isAdmin)<td role="cell" data-label="Staff">{{ optional($r->user)->name }}</td>@endif
            <td role="cell" data-label="Type">{{ ucfirst($r->leave_type) }}</td>
            <td role="cell" data-label="Dates">{{ $r->start_date->format('d M Y') }} – {{ $r->end_date->format('d M Y') }}</td>
            <td role="cell" data-label="Days">{{ $r->days_requested }}</td>
            <td role="cell" data-label="Status"><span class="badge b-{{ $r->status }}">{{ ucfirst($r->status) }}</span></td>
            <td role="cell" data-label="Reviewed by">{{ optional($r->reviewer)->name ?? '—' }}</td>
            <td role="cell" data-label="Actions">
                <div class="leave-actions">
                @if($isAdmin && $r->status === 'pending')
                <form method="POST" action="{{ route('leave.approve', $r) }}">@csrf @method('PATCH')<button class="btn btn-g">Approve</button></form>
                <form method="POST" action="{{ route('leave.reject', $r) }}">@csrf @method('PATCH')<button class="btn btn-danger">Reject</button></form>
                @endif
                @if(!$isAdmin && $r->status === 'pending')
                <form method="POST" action="{{ route('leave.cancel', $r) }}" onsubmit="return confirm('Cancel this request?')">@csrf @method('PATCH')<button class="btn btn-danger">Cancel</button></form>
                @endif
                </div>
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="{{ $isAdmin ? 7 : 6 }}" style="text-align:center;padding:30px;color:#94A3B8">No leave requests yet.</td></tr>
        @endforelse
        </tbody>
    </table></div>
    <div style="padding:14px">{{ $requests->links() }}</div>
</div>
@endsection