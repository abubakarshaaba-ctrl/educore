@extends($agent ? 'agent.layout' : 'layouts.super')
@section('title', $recipient ? ($agent ? 'Chat with superadmin' : 'Chat with '.$recipient->name) : 'Active agents group')
@section('page-title', 'Agent communication')
@section('content')
<p><a href="{{ $agent ? route('agent.portal.messages') : route('super.agents.index') }}">← {{ $agent ? 'Messages' : 'Agent management' }}</a></p>
@if(!$agent)<h2>@yield('title')</h2>@endif
<p>{{ $recipient ? 'Private conversation with the platform superadmin team.' : 'All active agents and the platform superadmin team can read and reply here.' }}</p>
<form method="post" action="{{ url()->current() }}">
    @csrf
    <label for="chat-body">Message</label>
    <textarea id="chat-body" name="body" required maxlength="4000" rows="3" style="display:block;width:100%;max-width:48rem">{{ old('body') }}</textarea>
    @error('body')<p role="alert">{{ $message }}</p>@enderror
    <button type="submit" class="btn btn-primary">Send message</button>
</form>
<div id="chat-history">@include('agent.chat-history')</div>
@endsection
@push('scripts')
<script>
(() => {
    const history = document.getElementById('chat-history');
    if (!history || new URLSearchParams(location.search).has('cursor')) return;
    let pending = false;
    setInterval(async () => {
        if (document.hidden || pending) return;
        pending = true;
        try {
            const response = await fetch(location.href, {headers: {'X-Requested-With': 'XMLHttpRequest'}, cache: 'no-store'});
            if (response.redirected || [401, 403, 404].includes(response.status)) {
                location.reload();
                return;
            }
            if (response.ok) history.innerHTML = await response.text();
        } catch {
            // Retry on the next poll after a connection interruption.
        } finally {
            pending = false;
        }
    }, 10000);
})();
</script>
@endpush
