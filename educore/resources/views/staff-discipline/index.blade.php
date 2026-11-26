@extends('layouts.app')
@section('title','Staff Disciplinary Actions')
@section('page-title','Staff Disciplinary Actions')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.cb{padding:18px}
.fr{display:grid;grid-template-columns:1fr 1fr;gap:12px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%}
.fc:focus{border-color:var(--indigo);background:white}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;border-radius:8px;border:none;cursor:pointer;font-family:inherit}
.btn-p{background:var(--indigo);color:white}
.btn-sm{padding:5px 10px;font-size:11px}
.btn-danger{background:#FEF2F2;color:#DC2626;border:1px solid #FECACA}
.btn-ghost{background:#F1F5F9;color:#475569}
table{width:100%;border-collapse:collapse;font-size:13px}
th{padding:9px 14px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:#94A3B8;text-align:left}
td{padding:10px 14px;border-bottom:1px solid var(--border);vertical-align:top}
tr:last-child td{border:none}
.badge{display:inline-flex;font-size:10px;font-weight:700;padding:2px 8px;border-radius:20px;text-transform:capitalize}
.b-warning{background:#F1F5F9;color:#475569}
.b-surcharge,.b-suspension_without_pay{background:#FFFBEB;color:#92400E}
.b-dismissal,.b-termination{background:#FEF2F2;color:#DC2626}
.b-active{background:#ECFDF5;color:#059669}
.b-rescinded{background:#F1F5F9;color:#94A3B8}
.mini{font-size:11px;color:#94A3B8}
.filter-bar{display:flex;gap:10px;margin-bottom:14px;flex-wrap:wrap}
@media(max-width:600px){.fr{grid-template-columns:1fr}}

.discipline-register {overflow-x:auto}
.page-content .discipline-register th,.page-content .discipline-register td {text-align:start;overflow-wrap:anywhere}
.page-content .discipline-register thead th {background:#eef2f7;color:#334155}
#disciplineForm .fg,#disciplineForm .fc {min-width:0;max-width:100%}
#disciplineForm .fc {box-sizing:border-box}
@media(max-width:920px) {
    .page-content .discipline-register table,.discipline-register tbody {display:block;min-width:0}
    .discipline-register thead {position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
    .page-content .discipline-register tbody tr {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;padding:14px;height:auto!important;min-height:0!important;border-bottom:1px solid var(--border)}
    .page-content .discipline-register tbody td {display:block;min-width:0;padding:0;border:0;white-space:normal}
    .discipline-register td:first-child,.discipline-register td:last-child {grid-column:1/-1}
    .discipline-register td[data-label]:not(:first-child):not(:last-child)::before {display:block;content:attr(data-label);margin-bottom:4px;color:var(--slate);font-size:11px;font-weight:700}
}
</style>
@endpush
@section('content')
@if(session('success'))
<div role="status" style="background:#D1FAE5;color:#065F46;border:1px solid #A7F3D0;border-radius:10px;padding:12px 16px;margin-bottom:16px;font-size:13px;font-weight:600">✓ {{ session('success') }}</div>
@endif
@if($errors->any())
<div role="alert" style="background:#FEF2F2;color:#991B1B;border:1px solid #FECACA;border-radius:10px;padding:12px 16px;margin-bottom:16px;font-size:13px"><ul style="margin:0;padding-inline-start:20px">@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul></div>
@endif

<div class="card">
    <div class="ch">Record a Disciplinary Action</div>
    <div class="cb">
        <form method="POST" action="{{ route('staff-discipline.store') }}" id="disciplineForm">
            @csrf
            <div class="fr">
                <div class="fg"><label class="fl" for="discipline-staff_id">Staff Member *</label>
                    <select name="staff_id" id="discipline-staff_id" class="fc" required>
                        <option value="">Select staff…</option>
                        @foreach($staffList as $s)
                        <option value="{{ $s->id }}" @selected((string) old('staff_id') === (string) $s->id)>{{ $s->name }}</option>
                        @endforeach
                    </select>
                </div>
                <div class="fg"><label class="fl" for="discipline-offence_type">Offence *</label>
                    <select name="offence_type" id="discipline-offence_type" class="fc" required>
                        @foreach($offenceTypes as $key => $label)
                        <option value="{{ $key }}" @selected(old('offence_type') === $key)>{{ $label }}</option>
                        @endforeach
                    </select>
                </div>
            </div>
            <div class="fg"><label class="fl" for="discipline-offence_description">Offence Description</label><textarea name="offence_description" id="discipline-offence_description" class="fc" rows="2">{{ old('offence_description') }}</textarea></div>

            <div class="fr">
                <div class="fg"><label class="fl" for="actionType">Action Taken *</label>
                    <select name="action_type" class="fc" id="actionType" required onchange="toggleActionFields()">
                        @foreach($actionTypes as $key => $label)
                        <option value="{{ $key }}" @selected(old('action_type') === $key)>{{ $label }}</option>
                        @endforeach
                    </select>
                </div>
                <div class="fg"><label class="fl" for="discipline-effective_date">Effective Date *</label><input type="date" name="effective_date" id="discipline-effective_date" class="fc" required value="{{ old('effective_date') }}"></div>
            </div>

            <div class="fg" id="amountField" style="display:none">
                <label class="fl" for="discipline-amount">Surcharge Amount (₦) *</label>
                <input type="number" name="amount" id="discipline-amount" class="fc" min="0" step="0.01" value="{{ old('amount') }}">
            </div>

            <div class="fr" id="suspensionFields" style="display:none">
                <div class="fg"><label class="fl" for="discipline-suspension_start_date">Suspension Start *</label><input type="date" name="suspension_start_date" id="discipline-suspension_start_date" class="fc" value="{{ old('suspension_start_date') }}"></div>
                <div class="fg"><label class="fl" for="discipline-suspension_end_date">Suspension End *</label><input type="date" name="suspension_end_date" id="discipline-suspension_end_date" class="fc" value="{{ old('suspension_end_date') }}"></div>
            </div>
            <div class="mini" id="suspensionHint" style="display:none;margin:-6px 0 12px">
                The withheld-pay amount is calculated automatically from the staff member's salary settings (gross ÷ 30 × suspended days) and linked to their payroll as a deduction.
            </div>

            <div class="mini" id="exitHint" style="display:none;margin:-6px 0 12px">
                This will also end the staff member's employment (employment status → Terminated) using the standard staff lifecycle workflow, including its usual safeguards (requires lifecycle permissions, cannot remove the last active administrator, etc).
            </div>

            <div class="fg"><label class="fl" for="discipline-notes">Notes</label><textarea name="notes" id="discipline-notes" class="fc" rows="2" placeholder="Additional context, references, disciplinary panel decision, etc.">{{ old('notes') }}</textarea></div>

            <button type="submit" class="btn btn-p">Record Action</button>
        </form>
    </div>
</div>

<div class="card">
    <div class="ch">
        <form method="GET" class="filter-bar" style="margin:0">
            <select name="action_type" class="fc" style="max-width:220px" onchange="this.form.submit()">
                <option value="">All Actions</option>
                @foreach($actionTypes as $key => $label)
                <option value="{{ $key }}" {{ request('action_type')===$key?'selected':'' }}>{{ $label }}</option>
                @endforeach
            </select>
        </form>
    </div>
    <div class="discipline-register"><table role="table">
        <thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Staff</th><th scope="col" role="columnheader">Offence</th><th scope="col" role="columnheader">Action</th><th scope="col" role="columnheader">Financial Impact</th><th scope="col" role="columnheader">Status</th><th scope="col" role="columnheader">Recorded</th><th scope="col" role="columnheader">Controls</th></tr></thead>
        <tbody role="rowgroup">
        @forelse($actions as $a)
        <tr role="row">
            <td role="cell" data-label="Staff" style="font-weight:600">{{ $a->staff->name ?? '—' }}</td>
            <td role="cell" data-label="Offence">
                {{ $a->offenceLabel() }}
                @if($a->offence_description)<div class="mini">{{ \Illuminate\Support\Str::limit($a->offence_description, 60) }}</div>@endif
            </td>
            <td role="cell" data-label="Action"><span class="badge b-{{ $a->action_type }}">{{ $a->actionLabel() }}</span></td>
            <td role="cell" data-label="Financial impact" class="mini">
                @if($a->isFinanceLinked())
                    ₦{{ number_format($a->amount ?? 0, 2) }}
                    @if($a->action_type === 'suspension_without_pay' && $a->suspension_start_date)
                        <div>{{ $a->suspension_start_date->format('d M') }} – {{ $a->suspension_end_date->format('d M Y') }}</div>
                    @endif
                    @if($a->applied_payroll_item_id)
                        <div>Applied to payroll{{ $a->applied_at ? ' on '.$a->applied_at->format('d M Y') : '' }}</div>
                    @elseif($a->staffDeduction?->is_active)
                        <div>Pending next eligible payroll</div>
                    @else
                        <div>Deduction stopped</div>
                    @endif
                @elseif($a->isEmploymentExit())
                    Employment ended
                @else
                    —
                @endif
            </td>
            <td role="cell" data-label="Status"><span class="badge b-{{ $a->status }}">{{ ucfirst($a->status) }}</span></td>
            <td role="cell" data-label="Recorded" class="mini">{{ $a->recordedBy->name ?? '—' }}<br>{{ $a->created_at->format('d M Y') }}</td>
            <td role="cell" data-label="Controls">
                @if($a->status === 'active')
                <div style="display:flex;flex-direction:column;gap:4px">
                    @if($a->staffDeduction && $a->staffDeduction->is_active)
                    <form method="POST" action="{{ route('staff-discipline.deactivate-deduction', $a) }}">
                        @csrf @method('PATCH')
                        <button type="submit" class="btn btn-ghost btn-sm" style="width:100%">Stop Deduction</button>
                    </form>
                    @endif
                    <form method="POST" action="{{ route('staff-discipline.rescind', $a) }}" onsubmit="return confirm('Rescind this disciplinary action?')">
                        @csrf @method('PATCH')
                        <button type="submit" class="btn btn-danger btn-sm" style="width:100%">Rescind</button>
                    </form>
                </div>
                @endif
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="7" style="text-align:center;padding:30px;color:#94A3B8">No disciplinary actions recorded yet.</td></tr>
        @endforelse
        </tbody>
    </table></div>
    <div style="padding:14px">{{ $actions->links() }}</div>
</div>
@endsection

@push('scripts')
<script>
function toggleActionFields() {
    const type = document.getElementById('actionType').value;
    document.getElementById('amountField').style.display = type === 'surcharge' ? 'block' : 'none';
    document.getElementById('suspensionFields').style.display = type === 'suspension_without_pay' ? 'grid' : 'none';
    document.querySelector('#amountField input').disabled = type !== 'surcharge';
    document.querySelectorAll('#suspensionFields input').forEach(input => {
        input.disabled = type !== 'suspension_without_pay';
    });
    document.getElementById('suspensionHint').style.display = type === 'suspension_without_pay' ? 'block' : 'none';
    document.getElementById('exitHint').style.display = (type === 'dismissal' || type === 'termination') ? 'block' : 'none';
}
document.addEventListener('DOMContentLoaded', toggleActionFields);
</script>
@endpush