@if($messages->nextPageUrl())
    <nav class="chat-pager"><a href="{{ $messages->nextPageUrl() }}">↑ Older messages</a></nav>
@endif
@php
    $previousDay = null;
@endphp
@forelse($messages->getCollection()->reverse() as $entry)
    @php
        $own = $agent
            ? (string) $entry->sender_agent_id === (string) $agent->id
            : (string) $entry->sender_admin_id === (string) auth()->id();
        $sent = \Illuminate\Support\Carbon::parse($entry->created_at);
        $status = $entry->status ?? 'sent';
        $receiptState = $entry->receipt_state ?? null;
        $statusLabel = match ($status) {
            'read' => 'Read',
            'delivered' => 'Delivered',
            default => 'Sent',
        };
    @endphp
    @if($previousDay !== $sent->toDateString())
        <span class="chat-day">{{ $sent->format('D, j M Y') }}</span>
        @php
            $previousDay = $sent->toDateString();
        @endphp
    @endif
    <article id="chat-message-{{ $entry->id }}" data-message
        @if(!empty($entry->client_message_id)) data-client-id="{{ $entry->client_message_id }}" @endif
        @if(!$own && !empty($entry->receipt_tracked) && $receiptState) data-receipt-state="{{ $receiptState }}" @endif
        class="chat-bubble {{ $own ? 'is-own' : '' }}">
        @if(!$recipient && !$own)<div class="chat-author">{{ $entry->sender_admin_id ? 'Superadmin' : $entry->sender_name }}</div>@endif
        @if($entry->attachment_path)
            @php
                $params = ['channel' => $recipient ? 'private' : 'group', 'message' => $entry->id];
                if (!$agent && $recipient) {
                    $params['agent'] = $recipient->id;
                }
                $mediaUrl = route($agent ? 'agent.portal.chat.download' : 'super.agents.chat.download', $params);
            @endphp
            @if(in_array(pathinfo($entry->attachment_name, PATHINFO_EXTENSION), ['jpg','jpeg','png','webp'], true))
                <a class="chat-photo" href="{{ $mediaUrl }}" aria-label="View photo from {{ $entry->sender_name }}">
                    <img src="{{ $mediaUrl }}" alt="Photo from {{ $entry->sender_name }}" loading="lazy" decoding="async">
                </a>
            @elseif(in_array(pathinfo($entry->attachment_name, PATHINFO_EXTENSION), ['webm', 'ogg', 'm4a'], true))
                <audio controls preload="none" aria-label="Voice note from {{ $entry->sender_name }}" src="{{ $mediaUrl }}"></audio>
            @else
            <a class="chat-download" href="{{ $mediaUrl }}">Download {{ $entry->attachment_name }}</a>
            @endif
        @endif
        @if($entry->body !== '')<p class="chat-text">{{ $entry->body }}</p>@endif
        <div class="chat-meta">
            <time class="chat-time" datetime="{{ $sent->toIso8601String() }}">{{ $sent->format('g:i a') }}</time>
            @if($own)
                <span class="chat-status chat-status--{{ $status }}" data-status="{{ $status }}" title="{{ $statusLabel }}" aria-label="{{ $statusLabel }}">
                    @if($status === 'delivered' || $status === 'read')
                        <svg width="17" height="12" viewBox="0 0 20 12" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m1 6 3 3 6-7M8 9l1 1 7-8"/></svg>
                    @else
                        <svg width="13" height="12" viewBox="0 0 14 12" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m1 6 4 4 7-8"/></svg>
                    @endif
                </span>
            @endif
        </div>
    </article>
@empty
    <div class="chat-empty">
        <svg width="38" height="38" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.4" aria-hidden="true"><path d="M20 14a3 3 0 0 1-3 3H9l-5 4v-4a3 3 0 0 1-2-3V6a3 3 0 0 1 3-3h12a3 3 0 0 1 3 3z"/><path d="M6 8h10M6 12h7"/></svg>
        <strong>No messages yet</strong>
        <p>{{ $recipient ? 'Send the first private message below.' : 'Start a conversation with the group.' }}</p>
    </div>
@endforelse
@if($messages->previousPageUrl())
    <nav class="chat-pager"><a href="{{ $messages->previousPageUrl() }}">Newer messages ↓</a></nav>
@endif
