@extends('agent.layout')
@section('title','Platform Messages')
@section('content')
<nav class="agent-panel agent-content" aria-label="Conversations">
    <a href="{{ route('agent.portal.chat.show', 'private') }}">Chat with superadmin</a> ·
    <a href="{{ route('agent.portal.chat.show', 'group') }}">Active agents group</a>
</nav>
<h2>Platform announcements</h2>
@forelse($messages as $message)
    <article class="agent-panel agent-content">
        <header class="agent-head" style="padding:0 0 10px">
            <h2>{{ $message->subject }}</h2>
            @if($message->sent_at)<time class="agent-muted" datetime="{{ $message->sent_at->toIso8601String() }}">{{ $message->sent_at->format('d M Y, g:ia') }}</time>@endif
        </header>
        <div class="agent-message">{{ $message->body }}</div>
    </article>
@empty
    <section class="agent-panel agent-content"><h2>No messages yet</h2><p>Updates from the platform team will appear here.</p></section>
@endforelse
{{ $messages->links('pagination::simple-bootstrap-4') }}
@endsection

