@extends('layouts.app')
@section('title', 'Fee Debtors')
@section('page-title', 'Fee Debtors')

@push('styles')
<style>
    .debtor-panel{background:#fff;border:1px solid var(--border);border-radius:14px;padding:20px;margin-bottom:16px}
    .debtor-heading,.debtor-actions,.debtor-results{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:12px}
    .debtor-filters{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:12px;margin:16px 0}
    .debtor-filters label{display:grid;gap:5px;font-weight:700}
    .debtor-filters select{width:100%;padding:8px;border:1px solid var(--border);border-radius:8px;background:#fff}
    .debtor-actions{justify-content:flex-start}.debtor-summary{color:#475569}
    .debtor-table{width:100%;border-collapse:collapse;margin-top:14px;white-space:nowrap}
    .debtor-table th,.debtor-table td{padding:10px;border-bottom:1px solid #E2E8F0;text-align:left}
    .debtor-table th{background:#F1F5F9;color:#0B234B}
    .debtor-table .amount{text-align:right;font-variant-numeric:tabular-nums}
    .debtor-table .balance{font-weight:750}.debtor-pagination{margin-top:16px}
</style>
@endpush

@section('content')
<section class="debtor-panel">
    <div class="debtor-heading">
        <div><h1>Fee debtors</h1><p class="debtor-summary">Find students with outstanding balances on issued invoices.</p></div>
        <a class="btn btn-outline" href="{{ route('fees.invoices') }}">Invoices</a>
    </div>
    @if($errors->any())<p role="alert">{{ $errors->first() }}</p>@endif
    <form action="{{ route('fees.debtors') }}" method="GET">
        <div class="debtor-filters">
            <label>Academic session
                <select name="session_id" id="debtor-session"><option value="">All sessions</option>
                    @foreach($sessions as $session)<option value="{{ $session->id }}" @selected(($filters['session_id'] ?? null) == $session->id)>{{ $session->name }}</option>@endforeach
                </select>
            </label>
            <label>Term
                <select name="term_id" id="debtor-term"><option value="">All terms</option>
                    @foreach($terms as $term)<option data-parent="{{ $term->session_id }}" value="{{ $term->id }}" @selected(($filters['term_id'] ?? null) == $term->id)>{{ $term->name }} · {{ $sessions->find($term->session_id)?->name }}</option>@endforeach
                </select>
            </label>
            <label>Class level
                <select name="class_level_id" id="debtor-level"><option value="">All levels</option>
                    @foreach($levels as $level)<option value="{{ $level->id }}" @selected(($filters['class_level_id'] ?? null) == $level->id)>{{ $level->name }}</option>@endforeach
                </select>
            </label>
            <label>Class arm
                <select name="class_arm_id" id="debtor-arm"><option value="">All arms</option>
                    @foreach($arms as $arm)<option data-parent="{{ $arm->class_level_id }}" value="{{ $arm->id }}" @selected(($filters['class_arm_id'] ?? null) == $arm->id)>{{ $levels->find($arm->class_level_id)?->name }} · {{ $arm->name }}</option>@endforeach
                </select>
            </label>
            <label>Payment status
                <select name="status">
                    @foreach($statuses as $key => $label)<option value="{{ $key }}" @selected($status === $key)>{{ $label }}</option>@endforeach
                </select>
            </label>
        </div>
        <div class="debtor-actions">
            <button type="submit" class="btn btn-primary">Apply filters</button>
            <a class="btn btn-outline" href="{{ route('fees.debtors') }}">Reset</a>
        </div>
    </form>
</section>

<section class="debtor-panel" aria-labelledby="debtor-results">
    <div class="debtor-results">
        <div>
            <h2 id="debtor-results">Outstanding balances</h2>
            <p class="debtor-summary">{{ number_format($summary->students) }} {{ Str::plural('student', $summary->students) }} · ₦{{ number_format($summary->balance, 2) }} outstanding</p>
        </div>
        <a class="btn btn-outline" href="{{ route('fees.debtors.pdf', array_filter($filters)) }}">Download filtered PDF</a>
    </div>
    <div class="table-wrap">
        <table class="debtor-table finance-responsive-table" role="table">
            <thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader" >Student</th><th scope="col" role="columnheader" >Admission no.</th><th scope="col" role="columnheader" >Status</th><th class="amount" scope="col" role="columnheader" data-numeric>Billed</th><th class="amount" scope="col" role="columnheader" data-numeric>Paid</th><th class="amount" scope="col" role="columnheader" data-numeric>Balance due</th></tr></thead>
            <tbody role="rowgroup">
            @forelse($rows as $row)
                <tr role="row">
                    <td role="cell" data-label="Student">{{ trim($row->last_name.' '.$row->first_name.' '.$row->middle_name) }}</td><td role="cell" data-label="Admission no.">{{ $row->admission_number ?: '—' }}</td>
                    <td role="cell" data-label="Status">{{ $row->paid > 0 ? 'Partially paid' : 'Unpaid' }}</td>
                    <td class="amount" role="cell" data-label="Billed" data-numeric>₦{{ number_format($row->billed, 2) }}</td><td class="amount" role="cell" data-label="Paid" data-numeric>₦{{ number_format($row->paid, 2) }}</td>
                    <td class="amount balance" role="cell" data-label="Balance due" data-numeric>₦{{ number_format($row->balance, 2) }}</td>
                </tr>
            @empty
                <tr role="row"><td colspan="6" role="cell">No outstanding balances match these filters.</td></tr>
            @endforelse
            </tbody>
        </table>
    </div>
    @if($rows->hasPages())<div class="debtor-pagination">{{ $rows->links() }}</div>@endif
</section>

<script>
    [['debtor-session','debtor-term'],['debtor-level','debtor-arm']].forEach(([parentId, childId]) => {
        const parent = document.getElementById(parentId);
        const child = document.getElementById(childId);
        const filter = () => {
            for (const option of child.options) {
                if (!option.value) continue;
                option.hidden = option.disabled = Boolean(parent.value && option.dataset.parent !== parent.value);
                if (option.hidden && option.selected) child.value = '';
            }
        };
        parent.addEventListener('change', filter);
        filter();
    });
</script>
@endsection
