@extends('layouts.app')
@section('title', 'Fee Categories')
@section('page-title', 'Fee Setup')

@include('fees.partials.setup-styles')

@push('styles')
<style>
    .fee-checkbox{display:flex;align-items:flex-start;gap:10px;padding:12px;border:1px solid var(--border);border-radius:10px;background:#F8FAFC;color:var(--midnight);font-size:13px;line-height:1.5}
    .fee-checkbox input{margin-top:2px}
    .fee-route{font-size:12px;color:var(--slate)}

</style>
@endpush

@section('content')
@include('fees.partials.workspace-navigation')

@if(session('success'))
    <div class="alert alert-success" role="status">{{ session('success') }}</div>
@endif
@if($errors->any())
    <div class="alert alert-error" role="alert">{{ $errors->first() }}</div>
@endif

<div class="fee-grid">
    <div class="ec-card">
        <div class="ec-card-head">
            <div>
                <h2 class="ec-card-title">Fee Categories</h2>
                <div class="ec-head-description">Define how school charges are grouped and routed.</div>
            </div>
            <span class="ec-count" aria-label="{{ $categories->count() }} categories">{{ $categories->count() }} {{ $categories->count() === 1 ? 'category' : 'categories' }}</span>
        </div>
        @if($categories->count())
            <div class="ec-table-wrap table-wrap">
                <table class="ec-table fee-setup-register" role="table">
                    <thead role="rowgroup">
                        <tr role="row">
                            <th scope="col" role="columnheader">Category</th>
                            <th scope="col" role="columnheader">Routes to</th>
                            <th scope="col" role="columnheader">Requirement</th>
                        </tr>
                    </thead>
                    <tbody role="rowgroup">
                        @foreach($categories as $cat)
                            <tr role="row">
                                <td role="cell" data-label="Category"><strong>{{ $cat->name }}</strong></td>
                                <td role="cell" data-label="Routes to" class="fee-route">{{ optional($cat->subaccount)->purpose_name ?? '—' }}</td>
                                <td role="cell" data-label="Requirement">
                                    @if($cat->is_mandatory)
                                        <span class="badge badge-success">Mandatory</span>
                                    @else
                                        <span class="badge badge-warning">Optional</span>
                                    @endif
                                </td>
                            </tr>
                        @endforeach
                    </tbody>
                </table>
            </div>
        @else
            <div class="empty-state">
                <h3>No fee categories yet</h3>
                <p>Create the first category using the Add Fee Category form.</p>
            </div>
        @endif
    </div>

    <div class="ec-card">
        <div class="ec-card-head">
            <div>
                <h2 class="ec-card-title">Add Fee Category</h2>
                <div class="ec-head-description">Connect each charge type to the correct school bank account.</div>
            </div>
        </div>
        <div class="ec-card-body">
            @if($subaccounts->isEmpty())
                <div class="alert alert-warning" role="status">
                    Add a bank account before creating fee categories.
                </div>
                <a href="{{ route('fees.subaccounts') }}" class="ec-btn ec-btn-primary ec-btn-block">Add bank account</a>
            @else
                <form class="ec-stack" method="POST" action="{{ route('fees.categories.store') }}">
                    @csrf
                    <div class="ec-field">
                        <label class="ec-label" for="fee-category-name">Category name <span aria-hidden="true">*</span></label>
                        <input id="fee-category-name" type="text" name="name" class="ec-control" value="{{ old('name') }}" placeholder="e.g. Tuition Fee, PTA Levy" required>
                    </div>
                    <div class="ec-field">
                        <label class="ec-label" for="fee-category-account">Routes to bank account <span aria-hidden="true">*</span></label>
                        <select id="fee-category-account" name="school_bank_subaccount_id" class="ec-control" required>
                            <option value="">Select account</option>
                            @foreach($subaccounts as $sub)
                                <option value="{{ $sub->id }}" {{ old('school_bank_subaccount_id') == $sub->id ? 'selected' : '' }}>
                                    {{ $sub->purpose_name }} — {{ $sub->bank_name }}
                                </option>
                            @endforeach
                        </select>
                    </div>
                    <div class="ec-field">
                        <label class="fee-checkbox">
                            <input type="hidden" name="is_mandatory" value="0">
                            <input type="checkbox" name="is_mandatory" value="1" {{ old('is_mandatory', '1') ? 'checked' : '' }}>
                            <span><strong>Mandatory for all students</strong><br><span style="color:var(--slate)">Include this category by default when applicable fee structures are generated.</span></span>
                        </label>
                    </div>
                    <button type="submit" class="ec-btn ec-btn-primary ec-btn-block">Create category</button>
                </form>
            @endif
        </div>
    </div>
</div>
@endsection