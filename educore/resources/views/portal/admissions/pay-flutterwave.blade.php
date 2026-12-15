<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Application Fee Payment</title>
<style>
*{box-sizing:border-box;margin:0;padding:0}
body{font-family:system-ui,sans-serif;background:#F8FAFC;display:flex;align-items:center;justify-content:center;min-height:100vh;padding:20px;color:#1E293B}
.card{background:white;border-radius:16px;padding:32px;max-width:460px;width:100%;box-shadow:0 4px 24px rgba(0,0,0,.1);text-align:center;min-width:0}
.amount{font-size:36px;font-weight:900;color:#1E3A5F;margin:16px 0 4px;overflow-wrap:anywhere}
.desc{font-size:13px;color:#64748B;margin-bottom:24px;overflow-wrap:anywhere}
.ref{font-size:11px;color:#94A3B8;margin-bottom:16px;overflow-wrap:anywhere;word-break:break-all}
.btn{width:100%;padding:14px;background:#F5A623;color:white;border:none;border-radius:10px;font-size:15px;font-weight:700;cursor:pointer;font-family:inherit;min-height:46px}
.btn:hover{background:#E8930E}
.secure{font-size:11px;color:#94A3B8;margin-top:12px;overflow-wrap:anywhere}
@media(max-width:480px){body{padding:12px}.card{padding:26px 18px}.amount{font-size:30px}.btn{font-size:14px}}
@media(max-width:360px){body{padding:8px}.card{padding:22px 14px;border-radius:14px}.amount{font-size:27px}}
</style>
    <link rel="stylesheet" href="{{ asset('brand/educore-admissions.css') }}">
</head>
<body class="admission-page admission-flow admission-pay-flutterwave">
<div class="card">
    <h1>Application fee</h1>
    <div style="font-size:13px;color:#64748B;margin-bottom:4px;overflow-wrap:anywhere">{{ $admission->first_name }} {{ $admission->last_name }}</div>
    <div class="ref">Ref: {{ $admission->application_number }}</div>
    <div class="amount">NGN {{ number_format($amount, 2) }}</div>
    <div class="desc">Pay your application fee to complete your submission</div>
    <button class="btn payment-btn" onclick="payWithFlutterwave()">Continue to Flutterwave</button>
    <div class="secure">Secured by Flutterwave</div>
</div>

<script src="https://checkout.flutterwave.com/v3.js"></script>
<script>
function payWithFlutterwave() {
    FlutterwaveCheckout({
        public_key: '{{ $config->public_key }}',
        tx_ref: '{{ $reference }}',
        amount: {{ (float) $amount }},
        currency: 'NGN',
        payment_options: 'card, banktransfer, ussd',
        customer: {
            email: '{{ $email }}',
            name: '{{ $admission->first_name }} {{ $admission->last_name }}'
        },
        customizations: {
            title: 'Application Fee',
            description: '{{ $admission->application_number }}'
        },
        callback: function(data) {
            window.location = '/admissions/fee-callback?reference=' + encodeURIComponent('{{ $reference }}')
                + '&transaction_id=' + encodeURIComponent(data.transaction_id || '')
                + '&status=' + encodeURIComponent(data.status || '')
                + '&slug={{ $slug }}';
        },
        onclose: function() {}
    });
}
</script>
</body>
</html>
