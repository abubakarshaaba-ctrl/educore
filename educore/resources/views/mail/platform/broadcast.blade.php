@extends('mail.layout')
@section('mail-content')
<p style="margin:0 0 8px;color:#526276;font-size:12px;font-weight:bold;">Platform Broadcast</p>
<h1 style="margin:11px 0 10px;font-size:20px;line-height:1.25;color:#0B1D3A;font-weight:800;letter-spacing:-.25px;">
{{ $broadcastTitle }}
</h1>

<p style="margin:0 0 12px;font-size:14px;line-height:1.55;color:#0B1D3A;font-weight:700;">
@if(!empty($recipientName))
Hello {{ $recipientName }},
@else
Hello,
@endif
</p>

<p style="margin:0 0 15px;font-size:14px;line-height:1.55;color:#526276;">
A new EduCoreNG platform broadcast has been sent{{ !empty($schoolName) ? ' to '.$schoolName : ' to your school' }}.
</p>

@if(!empty($messageBody))
@php
    $paragraphs = preg_split('/(?:\r?\n){2,}/', trim($messageBody)) ?: [];
@endphp
@foreach($paragraphs as $paragraph)
    @if(trim($paragraph) !== '')
    <p style="margin:0 0 12px;font-size:14px;line-height:1.65;color:#46566A;">{!! nl2br(e(trim($paragraph))) !!}</p>
    @endif
@endforeach
@endif

@if(!empty($expiresAt))
<p style="margin:14px 0 0;padding:9px 11px;border-radius:8px;background:#F8FAFC;border:1px solid #E2E8F0;font-size:10.5px;line-height:1.45;color:#64748B;">
This notice remains available until {{ $expiresAt }}.
</p>
@endif

@if(!empty($actionUrl))
<table role="presentation" cellpadding="0" cellspacing="0" align="center" style="margin:17px auto 14px;border-collapse:separate;">
<tr>
<td bgcolor="#082653" style="background:#082653;border-radius:7px;text-align:center;">
<a href="{{ $actionUrl }}" style="display:inline-block;padding:10px 20px;font-size:14px;line-height:1.2;font-weight:800;color:#FFFFFF;text-decoration:none;border-radius:7px;">
View Platform Notices
</a>
</td>
</tr>
</table>
@endif

<p style="margin:15px 0 0;font-size:11.5px;line-height:1.55;color:#334155;">
Regards,<br>
<strong>The EduCoreNG Team</strong>
</p>

@if(!empty($actionUrl))
<p style="margin:13px 0 0;font-size:12px;line-height:1.45;color:#526276;">
If the button does not open, use the secure Platform Notices page from your EduCoreNG school account.
</p>
@endif
@endsection

