<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>@yield('title','Agent Portal') — EduCore</title>
<link rel="stylesheet" href="{{ asset('brand/educore-agent.css') }}">
{!! \App\Helpers\ThemeHelper::css() !!}
<link rel="stylesheet" href="{{ asset('brand/educore-dashboard-metrics.css') }}">
@stack('styles')
</head>
<body>

<div class="ag-overlay" id="agOverlay" onclick="closeAgentSidebar()"></div>
<aside class="sidebar" id="agentSidebar">
    <div class="sb-logo">
        <div class="logo-row">
            <div class="logo-icon"><img src="/brand/educore-icon.svg" alt="EduCore" style="width:32px;height:32px;border-radius:8px"></div>
            <div class="logo-txt">EduCore <span>Agent Portal</span></div>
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
            Messages
            @if($unread > 0)<span class="unread-badge">{{ $unread }}</span>@endif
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
    </div>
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



