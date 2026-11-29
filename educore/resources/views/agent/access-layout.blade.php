@extends('layouts.auth')
@section('auth-body')
<style>
body:has(.agent-access){background:#f4f7fb}
.agent-access{max-width:1224px;margin:auto;padding:24px 28px 32px;color:#122746}
.agent-access .access-top{display:flex;align-items:center;justify-content:space-between;gap:14px;margin-bottom:22px}
.agent-access .access-brand{display:flex;align-items:center;gap:11px;color:#102747;font-size:15px;font-weight:650;text-decoration:none}
.agent-access .access-brand img{border-radius:10px;flex:none;background:#0b2347;border:1px solid #c88b1e;padding:5px;box-shadow:0 0 0 3px #f8ebcb}
.agent-access .access-home{color:#37516f;text-decoration:none;font-size:13px}
.agent-access .access-home:hover{text-decoration:underline}
.agent-access .access-grid{display:grid;grid-template-columns:minmax(0,.96fr) minmax(0,1fr);min-height:650px;border:1px solid #d8e2ef;border-radius:23px;background:#fff;box-shadow:0 14px 36px #142b4a0c}
.agent-access .access-info{position:relative;isolation:isolate;display:flex;flex-direction:column;justify-content:end;min-height:460px;margin:10px;overflow:hidden;padding:clamp(24px,4vw,46px);border-radius:16px;background:#0b2347;color:#fff}
.agent-access .access-photo{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;object-position:center;z-index:-2}
.agent-access .access-info::before{content:"";position:absolute;inset:0;background:linear-gradient(180deg,#071e4520 0%,#071e4515 20%,#0a2149e8 70%,#081c3b 100%);z-index:-1}
.agent-access .access-info h2{max-width:13ch;margin:0 0 13px;color:#fff;font-size:clamp(30px,3.8vw,48px);line-height:1.06;font-weight:650;letter-spacing:-.04em}
.agent-access .access-info h2::before{display:block;content:"";width:38px;height:3px;background:#efbd58;margin-bottom:15px}
.agent-access .access-info p{max-width:39ch;margin:0;color:#f0f4fc;line-height:1.56}
.agent-access .access-info ul{display:grid;gap:5px;margin:17px 0 0;padding-left:18px;color:#edf2fb;font-size:13px}
.agent-access .access-info li::marker{color:#efbd58}
.agent-access .access-main{align-self:center;min-width:0;width:100%;max-width:610px;margin:auto;padding:clamp(24px,4.5vw,56px)}
.agent-access .access-mode{display:flex;gap:17px;flex-wrap:wrap;border-bottom:1px solid #e0e7f0;margin-bottom:22px}
.agent-access .access-mode a{border-bottom:2px solid transparent;padding:0 0 9px;color:#456180;text-decoration:none;font-size:13px;font-weight:600}
.agent-access .access-mode a[aria-current]{border-color:#c58b20;color:#78500b;font-weight:700}
.agent-access .access-title{font-size:clamp(25px,3vw,37px);font-weight:650;line-height:1.12;margin:0 0 9px;letter-spacing:-.038em}
.agent-access .access-description{color:#48607f;margin:0 0 23px;line-height:1.55;font-size:14px}
.agent-access .access-fields{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 14px}
.agent-access .ec-label{font-weight:600}
.agent-access .ec-input{min-height:46px;border-color:#cfdceb;background:#f7f9fc}
.agent-access .ec-btn{min-height:47px;font-weight:650;border-radius:8px;background:linear-gradient(180deg,#f5cd72,#e9ad3e);border:1px solid #c98d24;color:#162941}.agent-access .ec-btn:hover{background:#efbc58;color:#162941}
.agent-access .access-recovery{margin:0 0 16px;color:#435d7b;font-size:13px}
.agent-access .access-help{margin:19px 0 0;padding-top:13px;border-top:1px solid #e0e7f0;color:#48607f;font-size:13px}
@media(max-width:750px){
    .agent-access{padding:14px 12px 26px}
    .agent-access .access-top{margin-bottom:15px}
    .agent-access .access-grid{grid-template-columns:1fr;min-height:0;border-radius:15px}
    .agent-access .access-main{padding:21px 16px}
    .agent-access .access-info{grid-row:2;min-height:260px;margin:0 8px 8px;padding:19px 17px;border-radius:11px}
    .agent-access .access-info h2{font-size:25px}
    .agent-access .access-info h2::before{margin-bottom:9px}
    .agent-access .access-info ul{margin-top:9px}
}
@media(max-width:460px){.agent-access .access-fields{grid-template-columns:1fr}.agent-access .access-mode{gap:12px}}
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
            <img class="access-photo" src="{{ asset('brand/admissions-classroom.webp') }}" alt="">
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



