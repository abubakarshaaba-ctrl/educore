<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>{{ $subject ?? 'EduCoreNG notification' }}</title>
</head>
<body style="margin:0;padding:0;background:#F3F6FA;font-family:Arial,Helvetica,sans-serif;color:#334155;">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="background:#F3F6FA;">
<tr><td align="center" style="padding:18px 10px;">
<!--[if mso]><table role="presentation" width="570" align="center"><tr><td><![endif]-->
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:570px;border-collapse:separate;border-spacing:0;">
@include('vendor.mail.html.header', ['brand' => $mailBrand ?? [], 'url' => $mailBrand['home_url'] ?? config('app.url')])
<tr><td style="background:#fff;border:1px solid #DDE5EF;border-top:0;border-radius:0 0 12px 12px;padding:24px 20px;overflow-wrap:anywhere;">
@yield('mail-content')
</td></tr>
@include('vendor.mail.html.footer', ['brand' => $mailBrand ?? []])
</table>
<!--[if mso]></td></tr></table><![endif]-->
</td></tr>
</table>
</body>
</html>

