@extends('layouts.portal')
@section('title', 'Message')
@section('content')
<section style="max-width:760px;margin:auto;padding:1rem">
    <h2>{{ $thread->subject }}</h2>
    @foreach($thread->replies as $reply)
        <article style="border-bottom:1px solid #d8dee5;padding:1rem 0">
            <strong>{{ $reply->sender?->name ?? 'EduCoreNG' }}</strong>
            <small>{{ $reply->created_at?->format('d M Y, g:i a') }}</small>
            <p style="white-space:pre-wrap;overflow-wrap:anywhere">{{ $reply->body }}</p>
        </article>
    @endforeach
</section>
@endsection
