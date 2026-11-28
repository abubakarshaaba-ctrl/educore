@extends('layouts.app')
@section('title', 'Fee Structures')
@section('page-title', 'Fee Setup')

@include('fees.partials.setup-styles')

@push('styles')
<style>
    .ec-note{padding:12px 14px;border-radius:10px;background:var(--brand-gold-light);border:1px solid rgba(215,154,33,.3);color:var(--brand-navy);font-size:12px;line-height:1.55}
    .amount{font-weight:800;color:var(--brand-navy);white-space:nowrap}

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
    <section class="ec-card" aria-labelledby="fee-structures-heading">
        <div class="ec-card-head">
            <span class="ec-card-title" id="fee-structures-heading">Fee Structures</span>
            <span style="font-size:12px;color:var(--slate)">{{ $structures->count() }} configured</span>
        </div>

        @if($structures->count())
            <div class="ec-table-wrap table-wrap">
                <table class="ec-table fee-setup-register" role="table">
                    <thead role="rowgroup">
                        <tr role="row">
                            <th scope="col" role="columnheader">Category</th>
                            <th scope="col" role="columnheader">Class</th>
                            <th scope="col" role="columnheader">Term</th>
                            <th scope="col" role="columnheader">Amount</th>
                        </tr>
                    </thead>
                    <tbody role="rowgroup">
                        @foreach($structures as $s)
                            <tr role="row">
                                <td role="cell" data-label="Category"><strong>{{ $s->feeCategory->name }}</strong></td>
                                <td role="cell" data-label="Class">{{ $s->classLevel->name }}</td>
                                <td role="cell" data-label="Term">{{ $s->term->name }} — {{ $s->term->session->name ?? '' }}</td>
                                <td role="cell" data-label="Amount" class="amount">&#8358;{{ number_format($s->amount) }}</td>
                            </tr>
                        @endforeach
                    </tbody>
                </table>
            </div>
        @else
            <div class="ec-empty">
                <strong>No fee structures yet</strong>
                Add the first category, class, term and amount combination using the form.
            </div>
        @endif
    </section>

    <div class="ec-stack">
        <section class="ec-card" aria-labelledby="add-structure-heading">
            <div class="ec-card-head"><span class="ec-card-title" id="add-structure-heading">Add Fee Structure</span></div>
            <div class="ec-card-body">
                <form method="POST" action="{{ route('fees.structures.store') }}" class="ec-stack">
                    @csrf
                    <div class="ec-field">
                        <label class="ec-label" for="fee_category_id">Fee Category <span class="ec-required">*</span></label>
                        <select id="fee_category_id" name="fee_category_id" class="ec-control" required>
                            <option value="">Select category</option>
                            @foreach($categories as $cat)
                                <option value="{{ $cat->id }}" {{ old('fee_category_id') == $cat->id ? 'selected' : '' }}>{{ $cat->name }}</option>
                            @endforeach
                        </select>
                    </div>
                    <div class="ec-field">
                        <label class="ec-label" for="class_level_id">Class Level <span class="ec-required">*</span></label>
                        <select id="class_level_id" name="class_level_id" class="ec-control" required>
                            <option value="">Select class</option>
                            @foreach($classLevels as $level)
                                <option value="{{ $level->id }}" {{ old('class_level_id') == $level->id ? 'selected' : '' }}>{{ $level->name }}</option>
                            @endforeach
                        </select>
                    </div>
                    <div class="ec-field">
                        <label class="ec-label" for="term_id">Term <span class="ec-required">*</span></label>
                        <select id="term_id" name="term_id" class="ec-control" required>
                            <option value="">Select term</option>
                            @foreach($terms as $term)
                                <option value="{{ $term->id }}" {{ old('term_id') == $term->id ? 'selected' : '' }}>
                                    {{ $term->name }} — {{ $term->session->name ?? '' }}
                                </option>
                            @endforeach
                        </select>
                    </div>
                    <div class="ec-field">
                        <label class="ec-label" for="amount">Amount (&#8358;) <span class="ec-required">*</span></label>
                        <input id="amount" type="number" name="amount" class="ec-control" value="{{ old('amount') }}" placeholder="e.g. 45000" min="1" required inputmode="decimal">
                    </div>
                    <button type="submit" class="ec-btn ec-btn-primary ec-btn-block">Save Structure</button>
                </form>
            </div>
        </section>

        <section class="ec-card" aria-labelledby="generate-invoices-heading">
            <div class="ec-card-head"><span class="ec-card-title" id="generate-invoices-heading">Generate Invoices</span></div>
            <div class="ec-card-body">
                <p class="ec-note" style="margin-bottom:12px">Open the invoice generator to preview student charges and review previous batches.</p>
                <a href="{{ route('fees.generate.index') }}" class="ec-btn ec-btn-primary ec-btn-block">Open invoice generator</a>
            </div>
        </section>
    </div>
</div>
@endsection