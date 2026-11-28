@extends('layouts.app')

@push('styles')
<style>
.admissions-workspace { min-width:0; }
.admissions-workspace .admissions-nav { display:flex; flex-wrap:wrap; gap:5px; margin-bottom:18px; padding:6px; background:#fff; border:1px solid var(--border); border-radius:12px; }
.admissions-workspace .admissions-nav a { display:inline-flex; align-items:center; justify-content:center; min-height:40px; padding:8px 14px; border-radius:8px; color:#183652; font-weight:700; text-decoration:none; }
.admissions-workspace .admissions-nav a:hover { background:#edf3fa; }
.admissions-workspace .admissions-nav a[aria-current] { color:#fff; background:#102b4e; }
.admissions-workspace :is(.card,.panel,.review-header,.portal-box,.portal-url,.filter-bar) { min-width:0; border-radius:12px; }
.admissions-workspace .card > .ch { background:#fff; color:#102b4e; border-bottom:1px solid #d7e1ee; }
.admissions-workspace .card > .ch :is(h2,h3,strong) { color:inherit; }
.admissions-workspace :is(.btn,.copy-btn) { white-space:normal; text-align:center; }
.admissions-workspace :is(.btn-p,.btn-primary) { background:#d79a21; color:#071e45; }
.admissions-workspace :is(input:not([type=checkbox]):not([type=radio]),select,textarea) { min-width:0; max-width:100%; }
.admissions-workspace :is(.review-id,.portal-copy,.url,.iv) { overflow-wrap:anywhere; }
.admissions-workspace :is(.tbl,.table-wrap) { width:100%; max-width:100%; overflow-x:auto; }
html body .admissions-workspace table thead th { color:#183652; background:#e8eef7; }
@media(max-width:900px) {
    html body .admissions-workspace table.ec-mobile-table { table-layout:auto !important; }
}
@media(max-width:600px) {
    .admissions-workspace .admissions-nav a { flex:1 1 40%; }
}
</style>
@endpush

@section('content')
<div class="admissions-workspace">
    <nav class="admissions-nav" aria-label="Admissions">
        <a href="{{ route('admissions.index') }}" @if(request()->routeIs('admissions.index', 'admissions.create', 'admissions.show', 'admissions.documents')) aria-current="{{ request()->routeIs('admissions.index') ? 'page' : 'location' }}" @endif>Applications</a>
        <a href="{{ route('admissions.portal') }}" @if(request()->routeIs('admissions.portal')) aria-current="page" @endif>Online Applications</a>
        <a href="{{ route('admissions.portal.settings') }}" @if(request()->routeIs('admissions.portal.settings')) aria-current="page" @endif>Portal Settings</a>
    </nav>
    @yield('admissions-content')
</div>
@endsection
