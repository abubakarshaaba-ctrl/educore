@once
    @push('styles')
        <style>
            .page-content .fee-workspace-nav { display:flex; flex-wrap:wrap; gap:6px; padding:6px; margin:0 0 18px; background:#fff; border:1px solid #d7e1ee; border-radius:12px; }
            .page-content .fee-workspace-nav a { display:inline-flex; align-items:center; justify-content:center; min-height:40px; padding:8px 14px; border-radius:8px; color:#183652; font-weight:700; text-decoration:none; }
            .page-content .fee-workspace-nav a:hover { background:#edf3fa; }
            .page-content .fee-workspace-nav a[aria-current=page] { background:#102b4e; color:#fff; }
            @media(max-width:600px) { .page-content .fee-workspace-nav a { flex:1 0 43%; } }
        </style>
    @endpush
@endonce
<nav class="fee-workspace-nav" aria-label="Fee management">
    @foreach(['fees.subaccounts' => 'Bank Accounts', 'fees.categories' => 'Fee Categories', 'fees.structures' => 'Fee Structures', 'fees.invoices' => 'Invoices'] as $route => $label)
        <a href="{{ route($route) }}" @if(request()->routeIs($route, $route.'.show')) aria-current="page" @endif>{{ $label }}</a>
    @endforeach
</nav>
