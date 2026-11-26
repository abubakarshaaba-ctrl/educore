@extends('layouts.app')
@section('title','Scholarships & Bursaries')
@section('page-title','Scholarships & Fee Waivers')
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
.btn-danger{background:#FEF2F2;color:#DC2626;border:1px solid #FECACA;padding:5px 10px;font-size:11px}
table{width:100%;border-collapse:collapse;font-size:13px}
th{padding:9px 14px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:#94A3B8;text-align:left}
td{padding:10px 14px;border-bottom:1px solid var(--border)}
tr:last-child td{border:none}
.badge{display:inline-flex;font-size:10px;font-weight:700;padding:2px 8px;border-radius:20px;text-transform:capitalize}
.b-active{background:#ECFDF5;color:#059669}.b-revoked{background:#FEF2F2;color:#DC2626}.b-expired{background:#F1F5F9;color:#475569}
.sch-heading{display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap;margin-bottom:16px}
.sch-heading h1{margin:0;font-size:24px}
.sch-heading p{margin:4px 0 0;color:#475569}
.sch-workspace h2{margin:0}
.sch-workspace .fc{max-width:100%;min-width:0;box-sizing:border-box}
.sch-workspace .fg[hidden]{display:none}
.sch-workspace summary{cursor:pointer;color:var(--brand-navy);font-weight:700;padding:8px 0}
.sch-workspace .btn,.sch-workspace summary{min-height:44px}
.sch-filters{display:flex;gap:12px;align-items:end}
.sch-filters .fg{margin:0;width:min(100%,260px)}
@media(max-width:560px){.sch-filters{align-items:stretch;flex-direction:column}.sch-filters .fg{width:100%}.sch-filters button{justify-content:center}}
@media(max-width:800px){.fr{grid-template-columns:1fr 1fr}}
@media(max-width:560px){.fr{grid-template-columns:1fr}}
</style>
@endpush
@section('content')
<div class="sch-workspace">
<header class="sch-heading">
    <div><h1>Scholarships &amp; Fee Waivers</h1><p>Record awards and review each student’s discount and award dates.</p></div>
    <a href="#award-scholarship" class="btn btn-p">Award scholarship</a>
</header>

@if($errors->any())
    <div class="card cb" role="alert">
        <strong>Review the award information</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif

<div class="card">
    <h2 class="ch">Award register ({{ $scholarships->total() }})</h2>
    <form class="sch-filters cb" method="GET" action="{{ route('scholarships.index') }}">
        <div class="fg"><label for="sch-filter" class="fl">Award status</label>
            <select id="sch-filter" class="fc" name="status">
                <option value="">All statuses</option>
                @foreach(['active', 'revoked', 'expired'] as $option)
                    <option value="{{ $option }}" @selected($status === $option)>{{ ucfirst($option) }}</option>
                @endforeach
            </select>
        </div>
        <button class="btn btn-p" type="submit">Filter</button>
    </form>
    <div style="overflow-x:auto"><table class="finance-responsive-table" role="table">
        <thead role="rowgroup"><tr role="row">
        @foreach(['Student', 'Award', 'Type', 'Discount', 'Status', 'Actions'] as $heading)
            <th scope="col" role="columnheader" @if($heading === 'Discount') data-numeric @endif>{{ $heading }}</th>
        @endforeach
        </tr></thead>
        <tbody role="rowgroup">
        @forelse($scholarships as $sc)
        <tr role="row">
            <td role="cell" data-label="Student">{{ optional($sc->student)->full_name }}</td>
            <td role="cell" data-label="Award"><strong>{{ $sc->name }}</strong>
                <details>
                    <summary>Award details</summary>
                    <div>Starts {{ $sc->starts_at?->format('d M Y') ?? 'Immediately' }}</div>
                    <div>Ends {{ $sc->ends_at?->format('d M Y') ?? 'No end date' }}</div>
                    @if($sc->reason)<div>{{ $sc->reason }}</div>@endif
                </details>
            </td>
            <td role="cell" data-label="Type">{{ ucwords(str_replace('_',' ', $sc->type)) }}</td>
            <td role="cell" data-label="Discount" data-numeric>{{ $sc->type === 'percentage' ? $sc->value.'%' : ($sc->type === 'full_waiver' ? 'Full waiver' : '₦'.number_format($sc->value,2)) }}</td>
            <td role="cell" data-label="Status"><span class="badge b-{{ $sc->status }}">{{ ucfirst($sc->status) }}</span></td>
            <td role="cell" data-label="Action">
                @if($sc->status === 'active')
                <details><summary>Actions</summary>
                <form method="POST" action="{{ route('scholarships.revoke', $sc) }}" onsubmit="return confirm('Revoke this scholarship?')">
                    @csrf @method('PATCH')
                    <button class="btn btn-danger">Revoke</button>
                </form>
                </details>
                @else
                    —
                @endif
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="6" style="text-align:center;padding:30px;color:#94A3B8">{{ $status ? 'No awards match this status.' : 'No scholarships recorded yet.' }}</td></tr>
        @endforelse
        </tbody>
    </table></div>
    @if($scholarships->hasPages())<div class="cb">{{ $scholarships->links() }}</div>@endif
</div>
<div class="card" id="award-scholarship">
    <h2 class="ch">Award scholarship or fee waiver</h2>
    <div class="cb">
        <form method="POST" action="{{ route('scholarships.store') }}">
            @csrf
            <div class="fr">
                <div class="fg"><label class="fl" for="sch-student_id">Student *</label>
                    <select id="sch-student_id" name="student_id" class="fc" required>
                        <option value="">Select student...</option>
                        @foreach($students as $s)
                        <option value="{{ $s->id }}" @selected((string) old('student_id') === (string) $s->id)>{{ $s->full_name }} ({{ $s->admission_number }})</option>
                        @endforeach
                    </select>
                </div>
                <div class="fg"><label class="fl" for="sch-name">Name *</label>
                    <input type="text" id="sch-name" name="name" value="{{ old('name') }}" class="fc" placeholder="e.g. Merit Scholarship 2026" required>
                </div>
                <div class="fg"><label class="fl" for="sch-type">Type *</label>
                    <select id="sch-type" name="type" class="fc" required>
                        <option value="percentage" @selected(old('type', 'percentage') === 'percentage')>Percentage discount</option>
                        <option value="fixed_amount" @selected(old('type', 'percentage') === 'fixed_amount')>Fixed amount (₦)</option>
                        <option value="full_waiver" @selected(old('type', 'percentage') === 'full_waiver')>Full fee waiver</option>
                    </select>
                </div>
                <div class="fg" id="valBox"><label class="fl" for="sch-value">Value</label>
                    <input type="number" step="0.01" id="sch-value" name="value" value="{{ old('value') }}" class="fc" min="0.01">
                </div>
                <div class="fg"><label class="fl" for="sch-starts_at">Starts</label><input type="date" id="sch-starts_at" name="starts_at" value="{{ old('starts_at') }}" class="fc"></div>
                <div class="fg"><label class="fl" for="sch-ends_at">Ends</label><input type="date" id="sch-ends_at" name="ends_at" value="{{ old('ends_at') }}" class="fc"></div>
            </div>
            <div class="fg"><label class="fl" for="sch-reason">Reason</label><textarea id="sch-reason" name="reason" class="fc" rows="2">{{ old('reason') }}</textarea></div>
            <button type="submit" class="btn btn-p">Award scholarship</button>
        </form>
    </div>
</div>

</div>
<script>
    const awardType = document.getElementById('sch-type');
    const awardValue = document.getElementById('sch-value');
    function updateAwardValue() {
        const fullWaiver = awardType.value === 'full_waiver';
        const percentage = awardType.value === 'percentage';
        awardValue.disabled = fullWaiver;
        awardValue.required = !fullWaiver;
        awardValue.max = percentage ? '100' : '9999999999.99';
        awardValue.closest('.fg').hidden = fullWaiver;
        awardValue.labels[0].textContent = percentage ? 'Discount (%) *' : 'Discount (₦) *';
    }
    awardType.addEventListener('change', updateAwardValue);
    updateAwardValue();
</script>
@endsection
