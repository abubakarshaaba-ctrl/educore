<h3>Conversation</h3>
@forelse($messages as $entry)
    <article style="padding:.75rem 0;border-bottom:1px solid #aaa">
        <strong>{{ $entry->sender_name }}</strong>
        <small>{{ $entry->sender_admin_id ? 'Superadmin' : 'Agent' }} · {{ $entry->created_at }}</small>
        <div style="white-space:pre-wrap;overflow-wrap:anywhere">{{ $entry->body }}</div>
    </article>
@empty
    <p>No messages yet. Start the conversation above.</p>
@endforelse
@if($messages->previousPageUrl())<a href="{{ $messages->previousPageUrl() }}">Newer messages</a>@endif
@if($messages->nextPageUrl())<a href="{{ $messages->nextPageUrl() }}">Older messages</a>@endif
