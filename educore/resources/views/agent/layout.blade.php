<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>@yield('title','Agent Portal') — EduCoreNG</title>
<style>
@font-face{font-family:Plus Jakarta Sans;src:url('{{ asset('brand/plus-jakarta-sans/files/plus-jakarta-sans-latin-wght-normal.woff2') }}') format("woff2");font-weight:200 800;font-display:swap}
*,*::before,*::after{box-sizing:border-box}
:root{--navy:#071e45;--ink:#13294a;--gold:#efb944;--border:#d7e2ef;--muted:#526580;--page:#f4f7fb;--sidebar:216px}
body{margin:0;background:var(--page);color:var(--ink);font:14px/1.55 "Plus Jakarta Sans",system-ui,sans-serif}
button,input{font:inherit}
h1,h2,h3,p,dl,dd{margin:0}
h1{font-size:clamp(1.5rem,3vw,2rem);line-height:1.2;margin-bottom:22px;letter-spacing:-.025em}
h2{font-size:1rem}a{color:#164b94}
:focus-visible{outline:3px solid #bb7b0c;outline-offset:3px}
.sidebar{position:fixed;inset:0 auto 0 0;width:var(--sidebar);background:var(--navy);color:white;z-index:100;overflow:auto}
.sb-logo,.sb-agent{padding:18px 15px;border-bottom:1px solid #ffffff22}
.logo-row,.sb-agent{display:flex;align-items:center;gap:10px}
.logo-icon img{display:block}.logo-txt,.ag-name{font-weight:750}.logo-txt span,.ag-code{display:block;color:#bfcee3;font-size:.8rem}
.ag-av{display:grid;place-items:center;border-radius:50%;width:34px;height:34px;flex:none;background:#f9d78a;color:#2a200a;font-weight:750}
.nav-section{padding:15px 10px}.nav-lbl{margin:0 9px 7px;color:#ffd476;text-transform:uppercase;font-weight:750;font-size:.72rem}
.nav-item{display:flex;align-items:center;gap:9px;min-height:44px;padding:9px;color:#d6e2f2;text-decoration:none;border-radius:7px}
.nav-item svg{width:16px;height:16px;flex:none}.nav-item:hover,.nav-item.active{background:#ffffff18;color:white}.nav-item.active{box-shadow:inset 3px 0 var(--gold)}
.unread-badge{margin-left:auto;background:#ffdf9c;color:#302204;padding:1px 7px;border-radius:20px;font-weight:700}
.main{margin-left:var(--sidebar);min-width:0}.agent-topbar{position:sticky;top:0;z-index:20;background:white;display:flex;align-items:center;gap:12px;border-bottom:1px solid var(--border);padding:10px clamp(12px,3vw,32px)}
.agent-topbar-title{flex:1;font-weight:700;min-width:0}.page-body{max-width:1440px;margin:auto;padding:clamp(14px,3vw,32px)}
.btn{display:inline-flex;align-items:center;justify-content:center;min-height:42px;padding:8px 14px;border:1px solid var(--navy);border-radius:8px;background:var(--navy);color:white;text-decoration:none;font-weight:700;cursor:pointer;text-align:center}
.btn-outline{background:white;color:var(--navy);border-color:#a8b9ce}.btn:hover{filter:brightness(.94)}
.agent-menu-toggle,.ag-overlay{display:none}.agent-menu-toggle svg{width:21px;height:21px;fill:currentColor}
.agent-panel{min-width:0;background:white;border:1px solid var(--border);border-radius:14px;margin-bottom:18px;box-shadow:0 4px 13px #071e4509}
.agent-head,.agent-content{padding:clamp(14px,2vw,20px)}.agent-head{display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap}.agent-content p{color:var(--muted)}
.agent-stats{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,180px),1fr));gap:15px;margin-bottom:18px}
.agent-stat{min-width:0;border:1px solid var(--border);border-inline-start:4px solid #477ac5;border-radius:12px;padding:14px;background:#f0f6ff}
.agent-stat:nth-child(2){border-inline-start-color:#20815f;background:#edf9f2}.agent-stat:nth-child(3){border-inline-start-color:#a86b13;background:#fff7e7}.agent-stat:nth-child(4){border-inline-start-color:#7652aa;background:#f7f0ff}
.agent-stat strong{display:block;font-size:clamp(1.12rem,2.3vw,1.55rem);overflow-wrap:anywhere;font-variant-numeric:tabular-nums}.agent-stat span{color:var(--muted);font-weight:650}
.agent-link{display:flex;align-items:end;gap:9px;flex-wrap:wrap;margin-top:12px}.agent-link label{flex:1 1 240px}
.agent-field{display:grid;gap:6px;min-width:0;font-weight:650}.agent-field input{width:100%;min-height:43px;border:1px solid #a8b9ce;border-radius:8px;padding:8px 10px;color:var(--ink);background:#f8faff}
.agent-feedback,.agent-muted{color:var(--muted)}.agent-feedback{margin-top:6px}
.agent-table{overflow:auto;max-width:100%;border-top:1px solid var(--border)}
.agent-table table{width:100%;min-width:580px;border-collapse:collapse}.agent-table th,.agent-table td{padding:10px 14px;text-align:left;border-bottom:1px solid var(--border);overflow-wrap:anywhere}
.agent-table th{background:#e7eef8;color:var(--navy);font-weight:750}.agent-table .number{text-align:right;white-space:nowrap;font-variant-numeric:tabular-nums}
.agent-table tbody tr:nth-child(even){background:#f8faff}.agent-table td.empty{text-align:center;padding:23px;color:var(--muted)}
.agent-status{display:inline-block;border-radius:20px;padding:2px 8px;font-size:.82rem;font-weight:700;background:#eef2f7;color:#334861}
.agent-status--approved,.agent-status--paid{background:#e5f6eb;color:#176345}.agent-status--pending{background:#fff2d8;color:#7b4d09}.agent-status--rejected,.agent-status--failed{background:#ffecee;color:#902e38}
.agent-form-grid,.agent-profile{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px}.agent-form{display:grid;gap:15px}.agent-form .btn{justify-self:start}.agent-message{white-space:pre-wrap;overflow-wrap:anywhere}.agent-field-error{color:#9d2935}
.alert-s,.alert-e{border-radius:8px;padding:10px 14px;margin-bottom:16px}.alert-s{background:#e5f6eb;color:#176345}.alert-e{background:#ffecee;color:#902e38}
@media(max-width:760px){.main{margin-left:0}.sidebar{visibility:hidden;transform:translateX(-100%)}.sidebar.open{visibility:visible;transform:none}.agent-menu-toggle{display:grid;place-items:center;width:42px;height:42px;border:1px solid var(--border);background:white;border-radius:8px;color:var(--navy);cursor:pointer}.ag-overlay.open{display:block;position:fixed;inset:0;background:#061a3b77;z-index:90}.agent-profile{grid-template-columns:1fr}}
@media(max-width:450px){.agent-form-grid{grid-template-columns:1fr}.agent-stats{grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}.agent-stat{padding:10px}.agent-table th,.agent-table td{padding:9px 11px}}
.pagination{display:flex;gap:10px;list-style:none;padding:0;margin:0}.pagination .page-link{display:block;padding:5px 10px}.pagination .disabled{color:var(--muted)}
.main > .agent-topbar{display:grid;grid-template-columns:minmax(0,1fr) auto;gap:12px;justify-content:stretch}
.main > .agent-topbar > .agent-menu-toggle{display:none!important}
.main > .agent-topbar > .agent-topbar-title{overflow-wrap:anywhere;position:static}
.main > .agent-topbar > form{position:static;margin:0;justify-self:end}
@media(max-width:760px){
  .main > .agent-topbar{grid-template-columns:auto minmax(0,1fr) auto}
  .main > .agent-topbar > .agent-menu-toggle{display:grid!important}
}




</style>
{!! \App\Helpers\ThemeHelper::css() !!}
@include('partials.dashboard-metric-styles')
@stack('styles')
</head>
<body>

<div class="ag-overlay" id="agOverlay" onclick="closeAgentSidebar()"></div>
<aside class="sidebar" id="agentSidebar">
    <div class="sb-logo">
        <div class="logo-row">
            <div class="logo-icon"><img src="/brand/educore-icon.svg" alt="EduCoreNG" style="width:32px;height:32px;border-radius:8px"></div>
            <div class="logo-txt">EduCoreNG <span>Agent Portal</span></div>
        </div>
    </div>
    @if($currentAgent)
    <div class="sb-agent">
        <div class="ag-av">{{ strtoupper(substr($currentAgent->name,0,1)) }}</div>
        <div>
            <div class="ag-name">{{ Str::limit($currentAgent->name,18) }}</div>
            <div class="ag-code">{{ $currentAgent->referral_code }}</div>
        </div>
    </div>
    @endif

    
    <div class="nav-section">
        <div class="nav-lbl">Menu</div>
        <a href="{{ route('agent.portal.dashboard') }}" class="nav-item {{ request()->routeIs('agent.portal.dashboard') ? 'active':'' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z"/></svg>
            Dashboard
        </a>
        <a href="{{ route('agent.portal.schools') }}" class="nav-item {{ request()->routeIs('agent.portal.schools') ? 'active':'' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 7V3H2v18h20V7H12zM6 19H4v-2h2v2zm0-4H4v-2h2v2zm0-4H4V9h2v2zm0-4H4V5h2v2zm4 12H8v-2h2v2zm0-4H8v-2h2v2zm0-4H8V9h2v2zm0-4H8V5h2v2zm10 12h-8v-2h2v-2h-2v-2h2v-2h-2V9h8v10zm-2-8h-2v2h2v-2zm0 4h-2v2h2v-2z"/></svg>
            My Schools
        </a>
        <a href="{{ route('agent.portal.earnings') }}" class="nav-item {{ request()->routeIs('agent.portal.earnings') ? 'active':'' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M11.8 10.9c-2.27-.59-3-1.2-3-2.15 0-1.09 1.01-1.85 2.7-1.85 1.78 0 2.44.85 2.5 2.1h2.21c-.07-1.72-1.12-3.3-3.21-3.81V3h-3v2.16c-1.94.42-3.5 1.68-3.5 3.61 0 2.31 1.91 3.46 4.7 4.13 2.5.6 3 1.48 3 2.41 0 .69-.49 1.79-2.7 1.79-2.06 0-2.87-.92-2.98-2.1h-2.2c.12 2.19 1.76 3.42 3.68 3.83V21h3v-2.15c1.95-.37 3.5-1.5 3.5-3.55 0-2.84-2.43-3.81-4.7-4.4z"/></svg>
            Earnings & Payouts
        </a>
        <a href="{{ route('agent.portal.messages') }}" class="nav-item {{ request()->routeIs('agent.portal.messages') ? 'active':'' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zm0 14H6l-2 2V4h16v12z"/></svg>
            Announcements
            @if($unread > 0)<span class="unread-badge">{{ $unread }}</span>@endif
        </a>
        <a href="{{ route('agent.portal.chat.show', 'private') }}" class="nav-item {{ request()->routeIs('agent.portal.chat.*') ? 'active':'' }}">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true"><path d="M3 4h14v10H7l-4 3V4zm16 4h2v13l-5-3H9v-2"/></svg>
            Chats
            <span id="agent-chat-unread-badge" class="unread-badge" @if(($chatUnread ?? 0) <= 0) hidden @endif>{{ $chatUnread ?? 0 }}</span>
        </a>
        <a href="{{ route('agent.portal.profile') }}" class="nav-item {{ request()->routeIs('agent.portal.profile') ? 'active':'' }}">
            <svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z"/></svg>
            My Profile & Bank
        </a>
    </div>

</aside>

<div class="main">
    <header class="agent-topbar">
        <button class="agent-menu-toggle" onclick="toggleAgentSidebar()" aria-label="Open navigation" aria-controls="agentSidebar" aria-expanded="false">
            <svg viewBox="0 0 24 24"><path d="M3 18h18v-2H3v2zm0-5h18v-2H3v2zm0-7v2h18V6H3z"/></svg>
        </button>
        <div class="agent-topbar-title">@yield('title','Dashboard')</div>
        <form method="POST" action="{{ route('agent.portal.logout') }}">
            @csrf
            <button class="btn btn-outline" type="submit">Sign Out</button>
        </form>
    </header>
    <main class="page-body"><h1>@yield('title', 'Agent dashboard')</h1>
        @if(session('success'))<div class="alert-s">✓ {{ session('success') }}</div>@endif
        @if($errors->any())<div class="alert-e">{{ $errors->first() }}</div>@endif
        @yield('content')
    </main>
</div>
<script>
const agentSidebar = document.getElementById('agentSidebar');
const agentMenu = document.querySelector('.agent-menu-toggle');
function closeAgentSidebar() {
    agentSidebar.classList.remove('open');
    document.getElementById('agOverlay').classList.remove('open');
    agentMenu.setAttribute('aria-expanded', 'false');
}
function toggleAgentSidebar() {
    if (agentSidebar.classList.contains('open')) return closeAgentSidebar();
    agentSidebar.classList.add('open');
    document.getElementById('agOverlay').classList.add('open');
    agentMenu.setAttribute('aria-expanded', 'true');
    agentSidebar.querySelector('a')?.focus();
}
document.addEventListener('keydown', event => {
    if (event.key === 'Escape' && agentSidebar.classList.contains('open')) {
        closeAgentSidebar();
        agentMenu.focus();
    }
});
</script>
@stack('scripts')
</body>
</html>



