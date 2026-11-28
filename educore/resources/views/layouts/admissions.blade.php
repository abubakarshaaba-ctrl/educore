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

.admissions-workspace { font-family:var(--ec-font-ui); font-size:var(--ec-type-body); }
.admissions-workspace .admission-stats { display:grid; grid-template-columns:repeat(auto-fit,minmax(min(100%,142px),1fr)); gap:14px; margin:14px 0 24px; }
.admissions-workspace .admission-stat {
    display:grid; grid-template-columns:minmax(0,1fr) 32px; align-items:center; align-content:start;
    gap:5px 7px; min-width:0; min-height:118px; padding:11px 12px;
    border:1px solid #dce5f0; border-block-start:3px solid var(--metric-accent);
    border-radius:11px; background:linear-gradient(155deg,#fff 55%,var(--metric-tint)); box-shadow:0 2px 6px #132e4c0b;
}
.admissions-workspace .admission-stat dt { margin:0; font-size:var(--ec-type-label); font-weight:var(--ec-weight-semibold); color:#2e4969; }
html body .admissions-workspace .admission-stat dd { grid-column:1/-1; margin:0; font:var(--ec-weight-semibold) clamp(1.125rem,2vw,1.5rem)/1.08 var(--ec-font-ui); letter-spacing:-.015em; font-weight:600 !important; font-size:clamp(1.125rem,2vw,1.5rem) !important; font-variant-numeric:tabular-nums; color:#102b4e; }
html body .admissions-workspace .admission-stat .admission-stat-share { font-weight:500 !important; font-size:var(--ec-type-xs) !important; font:500 var(--ec-type-xs)/1.35 var(--ec-font-ui); letter-spacing:normal; color:#435b74; }
.admission-stat-icon { display:grid; width:32px; height:32px; place-items:center; border-radius:9px; background:var(--metric-tint); color:var(--metric-accent); }
.admissions-workspace .portal-box { margin-top:14px; gap:16px; }
.admissions-workspace .portal-actions { flex-shrink:0; }
.admissions-workspace .portal-copy .url { font-family:var(--ec-font-ui); }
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
