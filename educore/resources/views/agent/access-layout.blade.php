@extends('layouts.auth')
@section('auth-body')
<style>
.agent-access{max-width:1120px;margin:auto;padding:24px 24px 42px;color:#112747}
.agent-access .access-top{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:32px}
.agent-access .access-brand{display:flex;align-items:center;gap:10px;color:#102747;font-size:15px;font-weight:650;text-decoration:none}
.agent-access .access-brand img{border-radius:8px}
.agent-access .access-home{font-size:13px;color:#3e5575}
.agent-access .access-grid{display:grid;grid-template-columns:minmax(240px,.84fr) minmax(0,1.16fr);border:1px solid #d5e0ef;border-radius:20px;overflow:hidden;background:white;box-shadow:0 12px 40px #142b4a0c}
.agent-access .access-info{padding:clamp(24px,4.5vw,56px);background:#0b2347;color:white;border-block-start:4px solid #e3af38}
.agent-access .access-info h2{margin:0 0 14px;color:white;font-size:clamp(24px,3vw,34px);line-height:1.2;font-weight:650;letter-spacing:-.025em}
.agent-access .access-info p{margin:0;color:#d6e1f0;line-height:1.65}
.agent-access .access-info ul{display:grid;gap:12px;margin:28px 0 0;padding-left:20px;color:#e7eef6}
.agent-access .access-info li::marker{color:#ecc667}
.agent-access .access-main{padding:clamp(20px,4vw,42px);min-width:0;border-block-start:4px solid #dce6f2}
.agent-access .access-mode{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:24px}
.agent-access .access-mode a{background:#f1f5fa;border:1px solid #d9e3ef;border-radius:8px;padding:8px 12px;color:#213e62;text-decoration:none;font-size:13px;font-weight:600}
.agent-access .access-mode a[aria-current]{background:#0b2347;color:white;border-color:#0b2347}
.agent-access .access-title{font-size:clamp(24px,3vw,32px);font-weight:650;line-height:1.2;margin:0 0 8px;letter-spacing:-.025em}
.agent-access .access-description{color:#48607f;margin:0 0 24px;line-height:1.55}
.agent-access .access-fields{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 14px}
.agent-access .ec-label{font-weight:600}
.agent-access .ec-input{min-height:46px}
.agent-access .ec-btn{min-height:46px;font-weight:650}
.agent-access .access-recovery{margin:0 0 16px;font-size:13px}
.agent-access .access-help{margin:20px 0 0;padding-top:14px;border-top:1px solid #dce6f2;color:#48607f;font-size:13px}
@media(max-width:720px){
    .agent-access{padding:14px 12px 26px}
    .agent-access .access-top{margin-bottom:16px}
    .agent-access .access-grid{grid-template-columns:1fr}
    .agent-access .access-info{grid-row:2;padding:19px 20px;border:0}
    .agent-access .access-info h2{font-size:20px}
    .agent-access .access-info ul{margin-top:12px}
    .agent-access .access-main{border-block-start:3px solid #e3af38}
}
@media(max-width:480px){.agent-access .access-fields{grid-template-columns:1fr}}
</style>
<div class="agent-access">
    <header class="access-top">
        <a class="access-brand" href="{{ route('agent.portal.login') }}">
            <img src="{{ asset('brand/educore-icon.svg') }}" alt="" width="36" height="36">
            <span>EduCore Agent Portal</span>
        </a>
        <a class="access-home" href="{{ url('/') }}">EduCore home</a>
    </header>
    <div class="access-grid">
        <aside class="access-info">
            @yield('agent-info')
        </aside>
        <main class="access-main">
            <nav class="access-mode" aria-label="Agent access">
                <a href="{{ route('agent.portal.login') }}" @if(request()->routeIs('agent.portal.login*')) aria-current="page" @endif>Sign in</a>
                <a href="{{ route('agent.register') }}" @if(request()->routeIs('agent.register*')) aria-current="page" @endif>Apply to become an agent</a>
            </nav>
            <h1 class="access-title">@yield('agent-heading')</h1>
            <p class="access-description">@yield('agent-description')</p>
            @if($errors->any())<x-auth.alert type="error">{{ $errors->first() }}</x-auth.alert>@endif
            @if(session('success'))<x-auth.alert type="ok">{{ session('success') }}</x-auth.alert>@endif
            @yield('agent-form')
            <p class="access-help">Need help? <a class="ec-link" href="mailto:support@educoreng.online">Email support</a> or <a class="ec-link" href="tel:+2347065595768">call support</a>.</p>
        </main>
    </div>
</div>
@endsection

