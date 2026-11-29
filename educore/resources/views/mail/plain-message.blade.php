@extends('mail.layout')
@section('mail-content')
<h1 style="margin:0 0 16px;color:#0B1D3A;font-size:20px;line-height:1.25;">{{ $subject }}</h1>
<p style="margin:0;color:#475569;font-size:14px;line-height:1.58;">{!! nl2br(e($body)) !!}</p>
@endsection

