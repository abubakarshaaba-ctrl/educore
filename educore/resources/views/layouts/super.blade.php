<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link rel="icon" type="image/svg+xml" href="/brand/favicon.svg">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <title>@yield('title', 'Super Admin') — EduCoreNG Platform</title>
    <style>
*, *::before, *::after { box-sizing:border-box; margin:0; padding:0; }
:root {
    --midnight: #071E45;
    --navy:     #1E3A5F;
    --indigo:   #D79A21;
    --indigo-dk:#B8810D;
    --indigo-bg:#FEF9EC;
    --emerald:  #059669;
    --amber:    #D97706;
    --crimson:  #DC2626;
    --slate:       #475569;
    --slate-light: #94A3B8;
    --border:      #E2E8F0;
    --bg:          #F4F6FA;
    --nav-w:    240px;
}
body { font-family:'Plus Jakarta Sans',ui-sans-serif,system-ui,sans-serif; background:var(--bg); color:var(--midnight); min-height:100vh; }

.sidebar {
    position:fixed; top:0; left:0; width:var(--nav-w); height:100vh;
    background:linear-gradient(180deg, #0A0F1E 0%, #071E45 100%);
    display:flex; flex-direction:column; overflow-y:auto; z-index:100;
    border-right:1px solid rgba(255,255,255,0.06);
}
.sidebar-logo { padding:20px 16px; border-bottom:1px solid rgba(255,255,255,0.06); }
.logo-badge { display:inline-flex; align-items:center; gap:8px; }
.logo-icon { width:36px; height:36px; background:transparent; border-radius:9px; display:flex; align-items:center; justify-content:center; }
.logo-icon svg { width:20px; height:20px; fill:white; }
.logo-text { font-size:13px; font-weight:800; color:white; }
.logo-text small { display:block; font-size:10px; font-weight:400; color:#6B7280; }
.super-badge { margin-top:10px; display:inline-flex; align-items:center; gap:6px; background:rgba(220,38,38,0.15); border:1px solid rgba(220,38,38,0.3); color:#FCA5A5; font-size:10px; font-weight:700; padding:4px 10px; border-radius:20px; text-transform:uppercase; letter-spacing:0.08em; }

.nav-section { padding:14px 10px 4px; }
.nav-label { font-size:10px; font-weight:700; color:#334155; text-transform:uppercase; letter-spacing:0.09em; padding:0 8px; margin-bottom:4px; }
.nav-item { display:flex; align-items:center; gap:9px; padding:8px 10px; border-radius:8px; font-size:12.5px; font-weight:500; color:#9CA3AF; text-decoration:none; transition:all 150ms; margin-bottom:1px; }
.nav-item:hover { background:rgba(255,255,255,0.06); color:#E5E7EB; }
.nav-item.active { background:rgba(215,154,33,0.2); color:#F2C35B; border-left:3px solid #D79A21; padding-left:7px; }
.nav-item svg { width:15px; height:15px; flex-shrink:0; opacity:0.7; }
.nav-item.active svg, .nav-item:hover svg { opacity:1; }

.sidebar-footer { margin-top:auto; padding:12px 10px; border-top:1px solid rgba(255,255,255,0.06); }
.user-block { display:flex; align-items:center; gap:9px; padding:9px 10px; background:rgba(255,255,255,0.03); border-radius:9px; }
.user-av { width:32px; height:32px; background:var(--indigo); border-radius:50%; display:flex; align-items:center; justify-content:center; font-size:12px; font-weight:700; color:white; flex-shrink:0; }
.user-name { font-size:12px; font-weight:600; color:white; }
.user-role { font-size:10px; color:#6B7280; }
.logout-btn { background:none; border:none; color:#6B7280; cursor:pointer; padding:5px; border-radius:5px; transition:color 150ms; }
.logout-btn:hover { color:#EF4444; }

.btn { display:inline-flex; align-items:center; gap:5px; padding:7px 14px; font-size:12px; font-weight:600; font-family:inherit; border-radius:8px; border:none; cursor:pointer; text-decoration:none; transition:all 150ms; }
.btn-primary { background:var(--indigo); color:white; }
.btn-primary:hover { background:var(--indigo-dk); }
.btn-sm { padding:4px 10px; font-size:11px; }
.btn-ghost { background:#F1F5F9; color:var(--slate); border:1px solid var(--border); }

.badge { display:inline-flex; font-size:10px; font-weight:600; padding:2px 8px; border-radius:20px; }
.badge-green { background:#ECFDF5; color:#059669; }
.badge-red   { background:#FEF2F2; color:#DC2626; }
.badge-amber { background:#FFFBEB; color:#D97706; }
.badge-blue  { background:#EFF6FF; color:#2563EB; }
.badge-gold  { background:var(--indigo-bg); color:var(--indigo); }

.main { margin-left:var(--nav-w); min-height:100vh; min-width:0; display:flex; flex-direction:column; }
.topbar {
    height:56px; background:white; border-bottom:1px solid var(--border);
    display:flex; align-items:center; justify-content:space-between; padding:0 24px;
    position:sticky; top:0; z-index:50; box-shadow:0 1px 3px rgba(0,0,0,0.06);
}
.topbar-title { font-size:15px; font-weight:700; color:var(--midnight); white-space:nowrap; overflow:hidden; text-overflow:ellipsis; min-width:0; }
.topbar-right { display:flex; align-items:center; gap:10px; flex-shrink:0; }
.super-pill { font-size:11px; font-weight:700; background:#FEF2F2; color:#DC2626; padding:5px 12px; border-radius:20px; border:1px solid #FECACA; }

.super-hamburger {
    display:none; align-items:center; justify-content:center;
    width:36px; height:36px; background:#F1F5F9; border:1px solid var(--border);
    border-radius:8px; cursor:pointer; flex-shrink:0;
}
.super-hamburger svg { width:18px; height:18px; }
.super-overlay {
    display:none; position:fixed; inset:0; background:rgba(0,0,0,.45);
    z-index:149; backdrop-filter:blur(2px);
}
.super-overlay.open { display:block; }

.page-content { padding:24px; flex:1; width:100%; max-width:1680px; margin:0 auto; }
.page-content > * { min-width:0; max-width:100%; }
.page-content img, .page-content video, .page-content canvas { max-width:100%; height:auto; }
.page-content form { max-width:100%; }
.page-content .card, .page-content .settings-card { max-width:100%; }
.page-content button, .page-content a, .super-hamburger { -webkit-tap-highlight-color:transparent; }
.page-content button:focus-visible, .page-content a:focus-visible, .page-content input:focus-visible,
.page-content select:focus-visible, .page-content textarea:focus-visible, .super-hamburger:focus-visible {
    outline:3px solid rgba(215,154,33,.35); outline-offset:2px;
}

.alert-success { background:#ECFDF5; border:1px solid #A7F3D0; border-radius:8px; padding:12px 16px; font-size:13px; color:#059669; margin-bottom:16px; }
.alert-error   { background:#FEF2F2; border:1px solid #FECACA; border-radius:8px; padding:12px 16px; font-size:13px; color:#DC2626; margin-bottom:16px; }

@media(max-width:768px) {
    :root { --nav-w: 0px; }
    .sidebar { transform:translateX(-100%); transition:transform 250ms; width:260px; z-index:200; }
    .sidebar.open { transform:translateX(0); }
    .main { margin-left:0; }
    .page-content { padding:14px; overflow-x:hidden; }
    .super-hamburger { display:flex; }
    .topbar { padding:0 14px; gap:10px; }
    .topbar-title { font-size:13.5px; }
    .super-pill { white-space:nowrap; }
    .topbar-right { min-width:0; }
    .page-content .page-header,
    .page-content .header-row,
    .page-content .toolbar,
    .page-content .filter-row { flex-wrap:wrap; gap:10px; }
    .page-content .filters { align-items:stretch; }
    .page-content .filter-group,
    .page-content .filter-control { width:100%; min-width:0; }
    .page-content .action-group { min-width:180px; }
    .page-content .btn { min-height:38px; justify-content:center; }
    .two, .fr { grid-template-columns:1fr; }
    .page-content > div[style*="justify-content:space-between"],
    .page-content > div[style*="justify-content: space-between"] {
        flex-direction:column !important;
        align-items:flex-start !important;
    }
}
@media(max-width:480px) {
    .page-content { padding:10px; }
    .super-pill { display:none; }
    .topbar { min-height:56px; height:auto; padding-top:8px; padding-bottom:8px; }
    .page-content .page-header { align-items:stretch!important; }
    .page-content .page-header > *,
    .page-content .page-header .btn { width:100%; }
}
.tbl { overflow-x:auto; -webkit-overflow-scrolling:touch; width:100%; }
.tbl table { min-width:480px; }
table { width:100%; border-collapse:collapse; }
.two  { display:grid; grid-template-columns:1fr 1fr; gap:16px; }
.fr   { display:grid; grid-template-columns:1fr 1fr; gap:12px; }
.stats-row { display:grid; grid-template-columns:repeat(4,1fr); gap:14px; margin-bottom:20px; }
@media(max-width:1024px){.stats-row{grid-template-columns:repeat(2,1fr);}.two-col{grid-template-columns:1fr;}}
@media(max-width:900px){
    .page-content .two,.page-content .two-col,.page-content .pg,.page-content .pg-grid,
    .page-content .settings-grid,.page-content .split,.page-content .layout-grid {
        grid-template-columns:1fr!important;
    }
    .page-content .sg,.page-content .kpi,.page-content .stat-row {
        grid-template-columns:repeat(2,minmax(0,1fr))!important;
    }
}
@media(max-width:640px){
    .two,.fr{grid-template-columns:1fr}.stats-row{grid-template-columns:1fr 1fr}
    .page-content [style*="grid-template-columns"]{grid-template-columns:1fr!important}
    .page-content [style*="min-width"],.page-content [style*="width:"]{max-width:100%}
    .page-content [style*="min-width"]{min-width:0!important}
    .page-content input,.page-content select,.page-content textarea,.page-content img,.page-content canvas,.page-content svg{max-width:100%}
    .page-content .sg,.page-content .kpi,.page-content .stat-row,.page-content .stats-row{grid-template-columns:1fr!important}
    .page-content [style*="justify-content:space-between"],
    .page-content [style*="justify-content: space-between"]{flex-wrap:wrap}
    .responsive-table{margin-left:0;margin-right:0}
}
.responsive-table{width:100%;max-width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch;overscroll-behavior-inline:contain}
.responsive-table table{min-width:560px}
.alert-s{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:#065F46;margin-bottom:16px}
.alert-e{background:#FEF2F2;border:1px solid #FCA5A5;border-radius:8px;padding:12px 16px;font-size:13px;color:#991B1B;margin-bottom:16px}
    </style>
    @include('layouts.partials.table-styles')
    @include('layouts.partials.quick-navigation-styles')
    @stack('styles')
    <style>
        :root { --nav-w: 204px; --bg: #f2f5fa; }
        body.super-console .sidebar {
            height: 100dvh;
            overflow: hidden;
            background: linear-gradient(165deg, #142a48, #0b1a30 60%);
            border-inline-end: 1px solid #2c405b;
        }
        .super-console .sidebar-logo {
            display: flex; align-items: center; justify-content: space-between; gap: 10px;
            flex: none; padding: 18px 16px; border-bottom: 1px solid #2c405b;
        }
        .super-console .logo-badge { min-width: 0; gap: 10px; text-decoration: none; }
        .super-console .logo-icon { flex: none; }
        .super-console .logo-text { font-size: 16px; }
        .super-console .logo-text small, .super-console .user-role { color: #b7c8df; }
        .super-console .super-navigation {
            flex: 1; min-height: 0; overflow-y: auto; overscroll-behavior: contain;
            padding: 6px 10px 12px; scrollbar-width: thin; scrollbar-color: #617895 transparent;
        }
        .super-console .nav-section { padding: 12px 0 3px; }
        .super-console .nav-label {
            display: flex; align-items: center; gap: 8px; color: var(--section-accent);
            padding-inline: 10px; margin-bottom: 5px;
        }
        .super-console .nav-label::before {
            content: ''; flex: none; width: 6px; height: 6px; border-radius: 50%; background: currentColor;
        }
        .super-console .nav-operations { --section-accent: #8dc8ff; }
        .super-console .nav-schools { --section-accent: #83dfb7; }
        .super-console .nav-billing { --section-accent: #ffd483; }
        .super-console .nav-tools { --section-accent: #ceb8ff; }
        .super-console .page-content :is(.card, .settings-card) {
            border-radius: 12px;
            box-shadow: 0 2px 9px rgb(15 39 72 / 5%);
        }
        .super-console .page-content :is(a, button, input, select, textarea):focus-visible {
            outline: 2px solid #3265a0;
            outline-offset: 2px;
        }
        .super-console .nav-item {
            color: #e1ebf9; min-height: 38px; gap: 10px; padding: 8px 10px;
            border: 1px solid transparent; margin-bottom: 2px; line-height: 1.35;
        }
        .super-console .nav-item svg { width: 16px; height: 16px; color: #a4bbd8; opacity: 1; }
        .super-console .nav-item:hover { background: #203550; }
        .super-console .nav-item.active {
            color: #ffe2a1; background: #283c57; border: 1px solid #43546b;
            box-shadow: inset 3px 0 #f7be53; font-weight: 700;
        }
        .super-console .nav-item.active svg { color: #f7be53; }
        .super-console .sidebar :is(a, button):focus-visible { outline: 2px solid #f7be53; outline-offset: -2px; }
        .super-console .sidebar-footer {
            display: flex; align-items: center; gap: 6px; flex: none; margin: 0;
            padding: 10px 12px max(10px, env(safe-area-inset-bottom)); border-top: 1px solid #2c405b; background: #0c1c32;
        }
        .super-console .user-block { flex: 1; min-width: 0; padding: 4px 0; background: transparent; }
        .super-console .user-av { color: #101f37; background: #f7c464; }
        .super-console .user-name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
        .super-console .super-sign-out, .super-console .super-close {
            display: inline-grid; place-items: center; width: 40px; height: 40px;
            background: transparent; border: 1px solid #526581; border-radius: 8px; color: #eaf1fb; cursor: pointer;
        }
        .super-console .super-sign-out:hover, .super-console .super-close:hover { background: #263b58; }
        .super-console .super-close { display: none; font-size: 20px; }
        @media (prefers-reduced-motion: reduce) {
            .super-console .sidebar, .super-console .nav-item { transition: none; }
        }
        .super-console .topbar { justify-content: flex-start; gap: 12px; height: 64px; box-shadow: none; }
        .super-console .topbar-right { margin-inline-start: auto; }
        .super-console .super-top-sign-out { display: inline-flex; align-items: center; justify-content: center; min-height: 38px; padding: 0 10px; background: white; border: 1px solid #b8c7d9; border-radius: 8px; color: #162d49; font-weight: 700; white-space: nowrap; cursor: pointer; }
        .super-console .super-top-sign-out:hover { background: #edf3fa; }
        .super-console .super-top-sign-out:focus-visible { outline: 2px solid #295887; outline-offset: 2px; }
        .super-console .super-pill { background: #fff4db; color: #684606; border-color: #f2d899; white-space: nowrap; }
        .super-console .page-content { padding: clamp(14px, 2.5vw, 34px); }
        .super-console .page-content .btn-primary { background: #132946; color: #fff; }
        .super-console .page-content .btn-primary:hover { background: #244873; }
        .super-console .page-content :is(.tbl, .table-wrap, .responsive-table) { max-width: 100%; overflow-x: auto; }
        .super-console .page-content table thead th { background: #e8eef7; color: #243b58; }
        @media (max-width: 768px) {
            .super-console .sidebar { width: min(calc(var(--nav-w) + 16px), calc(100vw - 24px)); }
            .super-console .sidebar:not(.open) { visibility: hidden; }
            .super-console .sidebar-logo { display: flex; justify-content: space-between; gap: 8px; }
            .super-console .super-close { display: inline-grid; flex-shrink: 0; }
            .super-console .topbar { height: 58px; padding-inline: 12px; }
            .super-console .super-pill { display: none; }
        }
    </style>
    @include('layouts.partials.typography')
</head>
<body class="super-console">
<a class="quick-nav-skip" href="#application-content">Skip to content</a>

<div class="super-overlay" id="superOverlay" onclick="closeSuperSidebar()"></div>

<aside class="sidebar" id="superSidebar" aria-label="Platform navigation" data-quick-nav-source>
    <div class="sidebar-logo">
        <a class="logo-badge" href="{{ route('super.dashboard') }}">
            <div class="logo-icon" style="background:transparent"><img src="/brand/educore-icon.svg" alt="" style="width:36px;height:36px;border-radius:8px"></div>
            <div class="logo-text">
                EduCoreNG
                <small>Platform Control</small>
            </div>
        </a>
        <button type="button" class="super-close" id="superClose" onclick="closeSuperSidebar()" aria-label="Close navigation">×</button>
    </div>
    <nav class="super-navigation" aria-label="Super administrator pages">

    <div class="nav-section nav-operations">
        <div class="nav-label">Operations</div>
        <a href="{{ route('super.dashboard') }}" class="nav-item {{ request()->routeIs('super.dashboard') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z"/></svg>
            Platform Dashboard
        </a>
        <a href="{{ route('super.tenant-operations') }}" class="nav-item {{ request()->routeIs('super.tenant-operations') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M4 4h7v7H4V4zm9 0h7v4h-7V4zM4 13h7v7H4v-7zm9-3h7v10h-7V10z"/></svg>
            Tenant Operations
        </a>
        <a href="{{ route('super.system-health') }}" class="nav-item {{ request()->routeIs('super.system-health') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M3 13h4l2-6 4 12 2-6h6v-2h-4.6L13 3 9 15l-1-4H3v2z"/></svg>
            System Health
        </a>
        <a href="{{ route('super.audit-security') }}" class="nav-item {{ request()->routeIs('super.audit-security') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 1L3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5l-9-4zm0 4.2l5 2.22V11c0 3.79-2.55 7.54-5 8.78C9.55 18.54 7 14.79 7 11V7.42l5-2.22z"/></svg>
            Audit & Security
        </a>
        <a href="{{ route('super.migrations.index') }}" class="nav-item {{ request()->routeIs('super.migrations.*') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M7 7h11l-3.5-3.5L16 2l6 6-6 6-1.5-1.5L18 9H7V7zm10 10H6l3.5 3.5L8 22l-6-6 6-6 1.5 1.5L6 15h11v2z"/></svg>
            Migration Control
        </a>
        @if(config('edu_modules.academic-repository'))
        <a href="{{ route('super.curriculum-sources.index') }}" class="nav-item {{ request()->routeIs('super.curriculum-sources.*') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M4 2h12a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2zm2 5h8V5H6v2zm0 4h8V9H6v2zm0 4h6v-2H6v2zM20 6h2v14a2 2 0 0 1-2 2h-1.18c.75-.84 1.18-1.89 1.18-3V6z"/></svg>
            Academic Repository
        </a>
        @endif
    </div>

    <div class="nav-section nav-schools">
        <div class="nav-label">Schools</div>
        <a href="{{ route('super.tenants') }}" class="nav-item {{ request()->routeIs('super.tenants', 'super.tenant.show', 'super.tenant.edit') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 7V3H2v18h20V7H12zM6 19H4v-2h2v2zm0-4H4v-2h2v2zm0-4H4V9h2v2zm0-4H4V5h2v2zm4 12H8v-2h2v2zm0-4H8v-2h2v2zm0-4H8V9h2v2zm0-4H8V5h2v2zm10 12h-8v-2h2v-2h-2v-2h2v-2h-2V9h8v10zm-2-8h-2v2h2v-2zm0 4h-2v2h2v-2z"/></svg>
            All Schools
        </a>
        <a href="{{ route('super.tenants.create') }}" class="nav-item {{ request()->routeIs('super.tenants.create') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"/></svg>
            Provision School
        </a>
    </div>

    <div class="nav-section nav-billing">
        <div class="nav-label">Billing</div>
        <a href="{{ route('super.plans') }}" class="nav-item {{ request()->routeIs('super.plans*') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M19 3H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm-5 14H7v-2h7v2zm3-4H7v-2h10v2zm0-4H7V7h10v2z"/></svg>
            Pricing
        </a>
        <a href="{{ route('super.payments') }}" class="nav-item {{ request()->routeIs('super.payments') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M11.8 10.9c-2.27-.59-3-1.2-3-2.15 0-1.09 1.01-1.85 2.7-1.85 1.78 0 2.44.85 2.5 2.1h2.21c-.07-1.72-1.12-3.3-3.21-3.81V3h-3v2.16c-1.94.42-3.5 1.68-3.5 3.61 0 2.31 1.91 3.46 4.7 4.13 2.5.6 3 1.48 3 2.41 0 .69-.49 1.79-2.7 1.79-2.06 0-2.87-.92-2.98-2.1h-2.2c.12 2.19 1.76 3.42 3.68 3.83V21h3v-2.15c1.95-.37 3.5-1.5 3.5-3.55 0-2.84-2.43-3.81-4.7-4.4z"/></svg>
            Revenue & Payments
        </a>
        <a href="{{ route('super.billing') }}" class="nav-item {{ request()->routeIs('super.billing*') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M14 2H6c-1.1 0-2 .9-2 2v16c0 1.1.89 2 2 2h12c1.1 0 2-.9 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z"/></svg>
            Invoicing
        </a>
        <a href="{{ route('super.groups.index') }}" class="nav-item {{ request()->routeIs('super.groups*') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 7V3H2v18h20V7H12zM6 19H4v-2h2v2zm0-4H4v-2h2v2zm0-4H4V9h2v2zm0-4H4V5h2v2zm4 12H8v-2h2v2zm0-4H8v-2h2v2zm0-4H8V9h2v2zm0-4H8V5h2v2zm10 12h-8v-2h2v-2h-2v-2h2v-2h-2V9h8v10zm-2-8h-2v2h2v-2zm0 4h-2v2h2v-2z"/></svg>
            School Groups
        </a>
    </div>

    <div class="nav-section nav-tools">
        <div class="nav-label">Platform tools</div>
        <a href="{{ route('super.analytics') }}" class="nav-item {{ request()->routeIs('super.analytics') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M19 3H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zM9 17H7v-7h2v7zm4 0h-2V7h2v10zm4 0h-2v-4h2v4z"/></svg>
            Platform Analytics
        </a>
        <a href="{{ route('super.website-analytics') }}" class="nav-item {{ request()->routeIs('super.website-analytics') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M3 3h18v18H3V3zm2 2v14h14V5H5zm2 11 3-4 3 2 4-6v4l-4 5-3-2-3 3v-2z"/></svg>
            Website Analytics
        </a>
        <a href="{{ route('super.payment-gateways') }}" class="nav-item {{ request()->routeIs('super.payment-gateways*') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M20 4H4c-1.11 0-1.99.89-1.99 2L2 18c0 1.11.89 2 2 2h16c1.11 0 2-.89 2-2V6c0-1.11-.89-2-2-2zm0 14H4v-6h16v6zm0-10H4V6h16v2z"/></svg>
            Payment Gateways
        </a>
        <a href="{{ route('super.settings') }}" class="nav-item {{ request()->routeIs('super.settings') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M19.14,12.94c0.04-0.3,0.06-0.61,0.06-0.94c0-0.32-0.02-0.64-0.07-0.94l2.03-1.58c0.18-0.14,0.23-0.41,0.12-0.61 l-1.92-3.32c-0.12-0.22-0.37-0.29-0.59-0.22l-2.39,0.96c-0.5-0.38-1.03-0.7-1.62-0.94L14.4,2.81c-0.04-0.24-0.24-0.41-0.48-0.41 h-3.84c-0.24,0-0.43,0.17-0.47,0.41L9.25,5.35C8.66,5.59,8.12,5.92,7.63,6.29L5.24,5.33c-0.22-0.08-0.47,0-0.59,0.22L2.74,8.87 C2.62,9.08,2.66,9.34,2.86,9.48l2.03,1.58C4.84,11.36,4.8,11.69,4.8,12s0.02,0.64,0.07,0.94l-2.03,1.58 c-0.18,0.14-0.23,0.41-0.12,0.61l1.92,3.32c0.12,0.22,0.37,0.29,0.59,0.22l2.39-0.96c0.5,0.38,1.03,0.7,1.62,0.94l0.36,2.54 c0.05,0.24,0.24,0.41,0.48,0.41h3.84c0.24,0,0.44-0.17,0.47-0.41l0.36-2.54c0.59-0.24,1.13-0.56,1.62-0.94l2.39,0.96 c0.22,0.08,0.47,0,0.59-0.22l1.92-3.32c0.12-0.22,0.07-0.47-0.12-0.61L19.14,12.94z M12,15.6c-1.98,0-3.6-1.62-3.6-3.6 s1.62-3.6,3.6-3.6s3.6,1.62,3.6,3.6S13.98,15.6,12,15.6z"/></svg>
            Platform Settings
        </a>
        <a href="{{ route('super.agents.index') }}" class="nav-item {{ request()->routeIs('super.agents*') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z"/></svg>
            Agents
        </a>
        <a href="{{ route('super.support') }}" class="nav-item {{ request()->routeIs('super.support*') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 1C6.48 1 2 5.03 2 10v7c0 1.1.9 2 2 2h3v-8H4v-1c0-3.87 3.58-7 8-7s8 3.13 8 7v1h-3v8h3v1h-8v2h7c1.66 0 3-1.34 3-3v-9c0-4.97-4.48-9-10-9z"/></svg>
            Support Inbox
        </a>
        <a href="{{ route('super.broadcasts') }}" class="nav-item {{ request()->routeIs('super.broadcasts*') ? 'active' : '' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M3 10v4h4l5 5V5L7 10H3zm13.5 2c0-1.77-1.02-3.29-2.5-4.03v8.05A4.49 4.49 0 0 0 16.5 12zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z"/></svg>
            Platform Broadcasts
        </a>
    </div>

    </nav>

    <div class="sidebar-footer">
        <div class="user-block" style="cursor:default">
            <div class="user-av">{{ strtoupper(substr(auth()->user()->name, 0, 1)) }}</div>
            <div style="flex:1;min-width:0">
                <div class="user-name">{{ auth()->user()->name }}</div>
                <div class="user-role">Super Administrator</div>
            </div>
        </div>
        <form method="POST" action="{{ route('logout') }}" style="margin:0">
            @csrf
            <button type="submit" class="super-sign-out" aria-label="Sign Out" title="Sign Out">
                <svg width="17" height="17" aria-hidden="true" viewBox="0 0 24 24" fill="currentColor"><path d="M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z"/></svg>
            </button>
        </form>
    </div>
</aside>

<div class="main" id="superMain">
    <header class="topbar">
        <button class="super-hamburger" id="superMenuButton" onclick="toggleSuperSidebar()" aria-label="Open navigation" aria-controls="superSidebar" aria-expanded="false">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M3 18h18v-2H3v2zm0-5h18v-2H3v2zm0-7v2h18V6H3z"/></svg>
        </button>
        <div class="topbar-title">@yield('page-title', 'Platform Dashboard')</div>
        <div class="topbar-right">
            @include('layouts.partials.quick-navigation-trigger')
            @if(session('impersonating_tenant_id'))
                <form method="POST" action="{{ route('super.stop-impersonating') }}" style="margin:0">
                    @csrf
                    <button type="submit" style="font-size:11px;font-weight:600;background:#FFFBEB;color:#D97706;border:1px solid #FDE68A;padding:5px 12px;border-radius:7px;cursor:pointer;font-family:inherit">← Exit School View</button>
                </form>
            @endif
            <span class="super-pill">Super administrator</span>
            <form method="POST" action="{{ route('logout') }}">
                @csrf
                <button type="submit" class="super-top-sign-out">Sign Out</button>
            </form>
        </div>
    </header>
    <div class="page-content" id="application-content" tabindex="-1" role="main">
        @yield('content')
    </div>
</div>

@include('layouts.partials.quick-navigation')
@stack('scripts')
<script>
const superSidebar = document.getElementById('superSidebar');
const superOverlay = document.getElementById('superOverlay');
const superMenu = document.getElementById('superMenuButton');
const superMain = document.getElementById('superMain');
const superMobile = matchMedia('(max-width: 768px)');
const superNavigation = superSidebar.querySelector('.super-navigation');
const superActiveLink = superNavigation.querySelector('.nav-item.active');
const superClose = document.getElementById('superClose');

function revealSuperActiveLink() {
    if (!superActiveLink) return;
    const link = superActiveLink.getBoundingClientRect();
    const navigation = superNavigation.getBoundingClientRect();
    if (link.top < navigation.top || link.bottom > navigation.bottom) {
        superNavigation.scrollTop += link.top - navigation.top - 12;
    }
}

function toggleSuperSidebar() {
    if (superSidebar.classList.contains('open')) {
        closeSuperSidebar();
        return;
    }
    superSidebar.classList.add('open');
    superOverlay.classList.add('open');
    superMenu.setAttribute('aria-expanded', 'true');
    superMain.inert = true;
    document.body.style.overflow = 'hidden';
    superSidebar.setAttribute('role', 'dialog');
    superSidebar.setAttribute('aria-modal', 'true');
    revealSuperActiveLink();
    superClose.focus();
}
function closeSuperSidebar() {
    if (!superSidebar.classList.contains('open')) return;
    superSidebar.classList.remove('open');
    superOverlay.classList.remove('open');
    superMenu.setAttribute('aria-expanded', 'false');
    superSidebar.removeAttribute('role');
    superSidebar.removeAttribute('aria-modal');
    superMain.inert = false;
    document.body.style.overflow = '';
    if (superMobile.matches) superMenu.focus();
}
superActiveLink?.setAttribute('aria-current', 'page');
if (!superMobile.matches) revealSuperActiveLink();

document.addEventListener('keydown', event => {
    if (!superSidebar.classList.contains('open')) return;
    if (event.key === 'Escape') {
        closeSuperSidebar();
        return;
    }
    if (event.key !== 'Tab') return;

    const items = [...superSidebar.querySelectorAll('a[href], button:not([disabled])')];
    const first = items[0];
    const last = items.at(-1);
    if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first.focus();
    }
});
superMobile.addEventListener('change', closeSuperSidebar);
document.querySelectorAll('.page-content table').forEach(function(table){
    if(table.closest('.tbl,.table-wrap,.responsive-table'))return;
    var wrapper=document.createElement('div');
    wrapper.className='responsive-table';
    table.parentNode.insertBefore(wrapper,table);
    wrapper.appendChild(table);
});
</script>
</body>
</html>
