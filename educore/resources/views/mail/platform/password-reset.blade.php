@extends('mail.layout')
@section('mail-content')
<h1 style="margin:0 0 16px;font-size:20px;line-height:1.25;color:#0B1D3A;">Reset your password</h1>
<p style="margin:0 0 14px;font-size:14px;line-height:1.58;color:#475569;">We received a request to reset the password for your {{ $mailBrand['name'] ?? 'EduCoreNG' }} account. This link expires in {{ $expires }} minutes.</p>
<table role="presentation" cellpadding="0" cellspacing="0" style="margin:18px 0;">
<tr><td bgcolor="#082653" style="border-radius:7px;"><a href="{{ $resetUrl }}" style="display:inline-block;padding:12px 20px;color:#fff;font-size:14px;font-weight:bold;text-decoration:none;">Reset password</a></td></tr>
</table>
<p style="margin:0 0 12px;font-size:14px;line-height:1.58;color:#475569;">If you did not request this, you can ignore this email. Your current password will remain unchanged.</p>
<p style="margin:0;font-size:12px;line-height:1.5;color:#526276;">If the button does not open, <a href="{{ $resetUrl }}" style="color:#0B4A87;">open the secure reset link</a>.</p>
@endsection

