@extends('mail.layout')
@section('mail-content')
<h1 style="margin:11px 0 7px;font-size:21px;line-height:1.2;color:#0B1D3A;font-weight:800;letter-spacing:-.3px;">{{ $subject ?? ($greeting ?? 'EduCoreNG Notification') }}</h1>

@if(!empty($greeting))
<p style="margin:0 0 10px;font-size:14px;line-height:1.5;color:#0B1D3A;font-weight:700;">{{ $greeting }}</p>
@endif

@foreach(($introLines ?? []) as $line)
<p style="margin:0 0 10px;font-size:14px;line-height:1.5;color:#526276;">{!! $line !!}</p>
@endforeach

@isset($actionText)
<table role="presentation" cellpadding="0" cellspacing="0" align="center" style="margin:16px auto 14px;border-collapse:separate;">
<tr><td bgcolor="#082653" style="background:#082653;border-radius:7px;text-align:center;">
<a href="{{ $actionUrl }}" style="display:inline-block;padding:10px 20px;font-size:14px;line-height:1.2;font-weight:800;color:#FFFFFF;text-decoration:none;border-radius:7px;">{{ $actionText }}</a>
</td></tr>
</table>
@endisset

@foreach(($outroLines ?? []) as $line)
<p style="margin:0 0 10px;font-size:14px;line-height:1.5;color:#526276;">{!! $line !!}</p>
@endforeach

@if(!empty($salutation))
<p style="margin:14px 0 0;font-size:11.5px;line-height:1.5;color:#334155;">{!! nl2br(e($salutation)) !!}</p>
@endif

@isset($actionText)
<p style="margin:13px 0 0;font-size:12px;line-height:1.45;color:#526276;">
If the button does not open, <a href="{{ $actionUrl }}" style="color:#0B4A87;text-decoration:underline;font-weight:700;">open the secure link</a>.
</p>
@endisset
@endsection

