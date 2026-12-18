@extends($agent ? 'agent.layout' : 'layouts.super')
@section('title', $agent ? 'Chats' : 'Agent communication')
@section('page-title', 'Agent communication')
@push('styles')
<style>
.page-body:has(.chat-page) > h1 {display:none}
.chat-page {--ink:#142e46;--paper:#f5f7f9;--rule:#d8e0e6;--muted:#526778;max-width:58rem;margin-inline:auto;color:var(--ink)}
.chat-page * {box-sizing:border-box}
.chat-tabs {display:flex;gap:.25rem;padding:.25rem;margin-bottom:.5rem;background:#e9eff3;border-radius:8px}
.chat-tabs a {flex:1;min-height:44px;display:grid;place-items:center;border-radius:6px;font-weight:600;text-decoration:none;color:#35546a}
.chat-tabs a[aria-current="page"] {background:#142e46;color:white}
.chat-back,.chat-pager a {color:#35546a;font-weight:600;font-size:.86rem;text-decoration:none}
.chat-back {display:inline-flex;align-items:center;gap:.45rem;min-height:44px}
.chat-back:hover,.chat-pager a:hover {text-decoration:underline}
.chat-room {height:calc(100vh - 12rem);height:clamp(20rem,calc(100dvh - 12rem),52rem);display:grid;grid-template-rows:auto minmax(0,1fr) auto;overflow:hidden;border:1px solid var(--rule);border-radius:12px;background:white}
.chat-heading {display:flex;align-items:center;gap:.9rem;background:#142e46;color:white;padding:.55rem .8rem}
.chat-symbol {width:35px;height:35px;flex:none;display:grid;place-items:center;border:1px solid #587080;color:#f6ce69;border-radius:10px}
.chat-heading h1 {font:600 clamp(1.15rem,3vw,1.55rem)/1.2 Georgia,serif;margin:0;color:white;overflow-wrap:anywhere}
.chat-heading p {font-size:.82rem;color:#d3dfe8;margin:.25rem 0 0}
.chat-history {background:var(--paper);overflow:auto;padding:.65rem;display:flex;flex-direction:column;gap:.4rem;overscroll-behavior:contain}
.chat-empty {margin:auto;text-align:center;max-width:25rem;color:var(--muted)}
.chat-empty svg {display:block;margin:0 auto .65rem;color:#72889b}
.chat-empty strong {display:block;color:var(--ink);font-size:1rem}
.chat-empty p {font-size:.88rem;margin:.35rem 0}
.chat-bubble {align-self:flex-start;max-width:85%;padding:.4rem .65rem;background:white;border:1px solid var(--rule);border-radius:12px 12px 12px 3px}
.chat-bubble.is-own {align-self:flex-end;background:#e1edf4;border-color:#c5d9e4;border-radius:12px 12px 3px 12px}
.chat-author {font-size:.76rem;color:#384f61;font-weight:700;overflow-wrap:anywhere}
.chat-text {white-space:pre-wrap;overflow-wrap:anywhere;line-height:1.45;margin:.2rem 0;color:var(--ink)}
.chat-time {display:block;font-size:.72rem;color:var(--muted)}
.chat-pager {align-self:center;padding:.4rem}
.chat-compose {margin:0;border-top:1px solid var(--rule);padding:.35rem;background:white}
.chat-fields {display:flex;align-items:center;gap:.2rem}
.chat-fields textarea {flex:1;min-width:0;resize:vertical;max-height:8rem;min-height:44px;padding:.7rem;border:1px solid #a5b5c1;border-radius:7px;background:white;color:var(--ink);font:inherit;font-size:16px;line-height:1.3}
.chat-icon {position:relative;display:inline-grid;place-items:center;flex:0 0 44px;width:44px;height:44px;margin:0;padding:0;border:0;border-radius:9px;background:transparent;color:var(--ink);cursor:pointer}
.chat-icon svg {display:block}
.chat-icon:hover,.chat-file:focus-within {background:#e9eff3}
.chat-file:focus-within {outline:2px solid #3684b6}
.chat-file input {position:absolute;inset:0;width:100%;height:100%;opacity:0;cursor:pointer}
.chat-icon:disabled,.chat-file:has(input:disabled) {opacity:.45}
.chat-send,.chat-send:hover {background:#e5b53e;color:#192d3c}
#voice-record .stop-icon,#voice-record.recording .mic-icon {display:none}
#voice-record.recording .stop-icon {display:block;color:#9b2c25}
#chat-file-name {overflow-wrap:anywhere}
.chat-page :focus-visible {outline:3px solid #3684b6;outline-offset:2px}
.chat-download {display:block;padding:.4rem 0;overflow-wrap:anywhere;color:var(--ink);text-decoration:underline}
.chat-page audio {display:block;max-width:100%;width:16rem;margin:.4rem 0}
.chat-page [hidden] {display:none!important}
.voice-actions {display:flex;gap:.45rem;align-items:center;flex-wrap:wrap}
.voice-actions button {min-height:42px;padding:0 .75rem;background:white;border:1px solid #a5b5c1;border-radius:7px;color:var(--ink);font:inherit;cursor:pointer}
.chat-error {margin:.4rem 0 0;color:#932621}
@media(max-width:600px) {
    .chat-room {height:clamp(16rem,calc(100dvh - 9.5rem),52rem)}
    .chat-heading,.chat-history {padding:.5rem .65rem}
    .chat-bubble {max-width:92%}
}
/* Keep the chat's intrinsic grid size independent of long messages and portal form styles. */
#agent-conversation {width:100%;min-width:0}
#agent-conversation .chat-room {grid-template-columns:minmax(0,1fr);min-width:0}
#agent-conversation .chat-room > *,#agent-conversation .chat-heading > div {min-width:0;max-width:100%}
#agent-conversation .chat-history {min-height:0;background:#f0f4f6}
#agent-conversation .chat-bubble {width:fit-content;min-width:0;flex:none;max-width:min(88%,40rem)}
#agent-conversation .chat-time {text-align:right}
.chat-day {align-self:center;padding:.15rem .65rem;border-radius:1rem;background:#e1e8ec;color:#435868;font-size:.75rem}
#agent-conversation .chat-fields {display:grid;grid-template-columns:44px minmax(0,1fr) auto;align-items:end;gap:2px}
#agent-conversation .chat-fields textarea {width:100%;min-width:0;height:44px;min-height:44px!important;max-height:112px;resize:none;margin:0;padding:10px 12px;border-radius:18px;line-height:22px;overflow-y:auto}
#agent-conversation .chat-fields .chat-icon {width:44px!important;min-width:44px;height:44px;padding:0;border-radius:50%;align-self:end}
#agent-conversation .chat-fields .chat-icon:last-child,#agent-conversation #voice-record {grid-column:3;grid-row:1}
#agent-conversation #voice-record {background:#163951;color:white}
#agent-conversation #voice-record.recording {background:#fbe5de}
#agent-conversation [hidden] {display:none!important}
#agent-conversation .voice-actions {min-width:0}
#agent-conversation .voice-actions:has(> [hidden]):has(> small:empty) {display:none}
#agent-conversation #chat-file-name {flex:1;min-width:0}
@media(max-width:600px) {
    #agent-conversation .chat-room {height:var(--chat-available,calc(100dvh - 10rem))}
}
</style>
@endpush
@section('content')
<div class="chat-page" id="agent-conversation">
    @if($agent)
        <nav class="chat-tabs" aria-label="Chat conversations">
            <a href="{{ route('agent.portal.chat.show', 'private') }}" @if($recipient) aria-current="page" @endif>Private Chat</a>
            <a href="{{ route('agent.portal.chat.show', 'group') }}" @unless($recipient) aria-current="page" @endunless>Group Chat</a>
        </nav>
    @else
        <a class="chat-back" href="{{ route('super.agents.index') }}"><span aria-hidden="true">←</span> Agent management</a>
    @endif
    @include('agent.chat-push')
    <section class="chat-room" aria-labelledby="chat-title">
        <header class="chat-heading">
            <span class="chat-symbol"><svg width="25" height="25" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" aria-hidden="true">
            @if($recipient)
                <rect x="5" y="10" width="14" height="11" rx="3"/><path d="M8 10V7a4 4 0 0 1 8 0v3m-4 5v2"/>
            @else
                <circle cx="9" cy="8" r="3"/><path d="M2 20v-2a7 7 0 0 1 14 0v2M16 5a3 3 0 0 1 0 6m2 3a5 5 0 0 1 4 5"/>
            @endif
        </svg></span>
            <div>
                <h1 id="chat-title">{{ $recipient ? ($agent ? 'Superadmin team' : $recipient->name) : 'Active agents group' }}</h1>
                <p>{{ $recipient ? 'Private conversation' : 'Group chat · Active agents and superadmins' }}</p>
            </div>
        </header>
        <div id="chat-history" class="chat-history" tabindex="0" role="region" aria-label="Conversation history">@include('agent.chat-history')</div>
        <form class="chat-compose" enctype="multipart/form-data" method="post" action="{{ url()->current() }}">
            @csrf
            <div class="voice-actions" id="chat-file-choice" hidden>
                <span id="chat-file-name" role="status"></span>
                <button id="chat-file-clear" type="button">Remove file</button>
            </div>
            @error('attachment')<p class="chat-error" role="alert">{{ $message }}</p>@enderror
            @include('agent.voice-recorder')
            <div class="chat-fields">
                <label class="chat-icon chat-file" title="Attach a file (up to 10 MB)">
                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 5v14M5 12h14"/></svg>
                    <input type="file" name="attachment" aria-label="Attach a file (up to 10 MB)" accept=".jpg,.jpeg,.png,.webp,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.webm,.ogg,.m4a">
                </label>
                <textarea id="chat-body" name="body" maxlength="4000" rows="1" aria-label="Message" placeholder="Write a message…">{{ old('body') }}</textarea>
                <button type="button" id="voice-record" class="chat-icon" aria-label="Record voice note" title="Record voice note" hidden><span class="mic-icon"><svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="9" y="2" width="6" height="13" rx="3"/><path d="M5 10v2a7 7 0 0 0 14 0v-2m-7 9v3m-3 0h6"/></svg></span><span class="stop-icon"><svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="6" y="6" width="12" height="12" rx="2" fill="currentColor" stroke="none"/></svg></span></button>
                <button type="submit" class="chat-icon chat-send" aria-label="Send message" title="Send message"><svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m3 11 18-8-6 18-3-8-9-2Zm9 2 9-10"/></svg></button>
            </div>
            @error('body')<p class="chat-error" role="alert">{{ $message }}</p>@enderror
        </form>
    </section>
</div>
@endsection
@push('scripts')
<script>
(() => {
    const history = document.getElementById('chat-history');
    if (!history) return;
    const room = history.closest('.chat-room');
    function fitRoom() {
        const viewport = window.visualViewport;
        const bottom = viewport ? viewport.height + viewport.offsetTop : innerHeight;
        room.style.setProperty('--chat-available', Math.max(180, bottom - room.getBoundingClientRect().top - 6) + 'px');
    }
    fitRoom();
    window.addEventListener('resize', fitRoom);
    window.visualViewport?.addEventListener('resize', fitRoom);
    window.visualViewport?.addEventListener('scroll', fitRoom);
    if (window.ResizeObserver) {
        const observer = new ResizeObserver(fitRoom);
        room.parentElement.querySelectorAll('.chat-push, .chat-tabs, .chat-back').forEach(el => observer.observe(el));
    }
    history.scrollTop = history.scrollHeight;
    if (new URLSearchParams(location.search).has('cursor')) return;
    let pending = false;
    let previous = history.innerHTML.trim();
    setInterval(async () => {
        if (document.hidden || pending) return;
        pending = true;
        try {
            const response = await fetch(location.href, {headers: {'X-Requested-With': 'XMLHttpRequest'}, cache: 'no-store'});
            if (response.redirected || [401, 403, 404].includes(response.status)) {
                location.reload();
                return;
            }
            if (!response.ok) return;
            const html = (await response.text()).trim();
            if (Array.from(history.querySelectorAll('audio')).some(player => !player.paused)) return;
            if (html === previous || history.contains(document.activeElement) && document.activeElement !== history) return;
            const nearBottom = history.scrollHeight - history.scrollTop - history.clientHeight < 64;
            const anchor = Array.from(history.querySelectorAll('[data-message]')).find(el => el.getBoundingClientRect().bottom > history.getBoundingClientRect().top);
            const offset = anchor?.getBoundingClientRect().top;
            history.innerHTML = html;
            previous = html;
            const replacement = anchor && document.getElementById(anchor.id);
            if (nearBottom) history.scrollTop = history.scrollHeight;
            else if (replacement) history.scrollTop += replacement.getBoundingClientRect().top - offset;
        } catch {
            // Retry when connectivity returns.
        } finally {
            pending = false;
        }
    }, 10000);
})();
</script>
@endpush
