<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <title>Fee debtors - {{ $tenant->name }}</title>
    <style>
        @page{margin:40px 36px 42px}
        body{font-family:DejaVu Sans,sans-serif;font-size:9px;color:#24344b}
        h1{font-size:24px;margin:4px 0;color:#0b234b}
        .school{font-weight:bold;color:#0b234b}.meta{color:#526177}
        .filters{margin:14px 0;padding:9px;background:#f1f5fa;border-left:3px solid #d7a12a;line-height:1.7}
        .totals{margin:12px 0;color:#0b234b;font-size:11px}
        table{border-collapse:collapse;width:100%;table-layout:fixed}
        thead{display:table-header-group}
        th,td{padding:6px 5px;text-align:left;border-bottom:1px solid #dbe4ef;overflow-wrap:break-word}
        th{background:#0b234b;color:#fff}.money{text-align:right}
        tr{page-break-inside:avoid}
        .footer{position:fixed;bottom:-22px;left:0;right:0;color:#526177;font-size:8px}
    </style>
</head>
<body>
    <div class="footer">{{ $tenant->name }} | Finance records</div>
    <div class="school">{{ $tenant->name }}</div>
    <h1>Fee debtors</h1>
    <div class="meta">Generated {{ now()->format('d M Y, H:i') }} | Currency NGN</div>
    <div class="filters">
        @foreach($labels as $field => $label)
            <strong>{{ $field }}</strong> {{ $label }}@unless($loop->last) &nbsp; | &nbsp; @endunless
        @endforeach
    </div>
    <div class="totals"><strong>{{ $rows->count() }} {{ Str::plural('student', $rows->count()) }}</strong> | <strong>NGN {{ number_format($rows->sum('balance'), 2) }} outstanding</strong></div>
    <table>
        <thead><tr><th style="width:23%">Student</th><th style="width:14%">Admission no.</th><th style="width:17%">Status</th><th class="money">Billed</th><th class="money">Paid</th><th class="money">Balance due</th></tr></thead>
        <tbody>
        @forelse($rows as $row)
            <tr><td>{{ trim($row->last_name.' '.$row->first_name.' '.$row->middle_name) }}</td><td>{{ $row->admission_number ?: '-' }}</td><td>{{ $row->paid > 0 ? 'Partially paid' : 'Unpaid' }}</td>
                <td class="money">{{ number_format($row->billed, 2) }}</td><td class="money">{{ number_format($row->paid, 2) }}</td><td class="money"><strong>{{ number_format($row->balance, 2) }}</strong></td></tr>
        @empty
            <tr><td colspan="6">No outstanding balances match these filters.</td></tr>
        @endforelse
        </tbody>
    </table>
</body>
</html>
