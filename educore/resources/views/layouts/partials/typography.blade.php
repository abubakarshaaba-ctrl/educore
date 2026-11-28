<link rel="stylesheet" href="{{ asset('brand/plus-jakarta-sans/index.css') }}">
<style>
    :root {
        --ec-font-ui: 'Plus Jakarta Sans', ui-sans-serif, system-ui, -apple-system, 'Segoe UI', sans-serif;
        --ec-type-xs: .6875rem;
        --ec-type-sm: .75rem;
        --ec-type-body: .8125rem;
        --ec-type-label: .75rem;
        --ec-type-subheading: .9375rem;
        --ec-type-section: 1.0625rem;
        --ec-type-title: 1.5rem;
        --ec-type-display: 2rem;
        --ec-weight-normal: 400;
        --ec-weight-medium: 500;
        --ec-weight-semibold: 600;
        --ec-weight-bold: 700;
        --ec-weight-display: 800;
    }

    html body {
        font-family: var(--ec-font-ui) !important;
        font-size: var(--ec-type-body);
        font-weight: var(--ec-weight-normal);
        line-height: 1.5;
    }

    html body :is(h1, h2, h3, h4, .page-title, .section-title, .card-title, .ec-card__title,
        .nav-label, .btn, .tab, button, label, input, select, textarea, table, summary) {
        font-family: var(--ec-font-ui) !important;
    }

    html body :is(h1, .page-title) { font-size: var(--ec-type-title) !important; font-weight: var(--ec-weight-display); line-height: 1.2; }
    html body :is(h2, .section-title, .card-title, .ec-card__title) { font-size: var(--ec-type-section) !important; font-weight: var(--ec-weight-bold); line-height: 1.3; }
    html body :is(h3, h4) { font-size: var(--ec-type-subheading); font-weight: var(--ec-weight-bold); line-height: 1.35; }
    html body :is(.page-content, .portal-main, .p-main, .content-area) :is(.btn, .tab, summary) {
        font-size: var(--ec-type-body); font-weight: var(--ec-weight-semibold); line-height: 1.35;
    }
    html body :is(.form-label, .fl, .flabel, .field-label) { font-size: var(--ec-type-label); font-weight: var(--ec-weight-semibold); }
    html body :is(.help-text, .form-hint, .hint, .card-meta) { font-size: var(--ec-type-sm); line-height: 1.45; }
    html body :is(.page-content, .portal-main, .p-main, .content-area) table :is(th, td) { font-size: var(--ec-type-body); line-height: 1.4; }
    html body :is(.page-content, .portal-main, .p-main, .content-area) table thead th { font-size: var(--ec-type-label); font-weight: var(--ec-weight-bold); }
    html body .admin-dashboard h1.dash-greeting { font-size: var(--ec-type-display) !important; }
    html body .admin-dashboard .dash-card h2.card-title { font-size: var(--ec-type-section) !important; }
    html body :is(pre, code, kbd, samp) { font-family: ui-monospace, Consolas, monospace; }

    @media (max-width: 600px) {
        :root {
            --ec-type-title: 1.3125rem;
            --ec-type-display: 1.5625rem;
        }
        html body :is(input:not([type]), input[type="text"], input[type="email"], input[type="password"],
            input[type="tel"], input[type="number"], input[type="search"], select, textarea) { font-size: 1rem; }
    }
</style>

<style>
    @media screen and (max-width: 900px) {
        html body .ec-mobile-table-scroll { max-width: 100%; min-width: 0; overflow-x: auto !important; overscroll-behavior-inline: contain; }
        html body .ec-mobile-table-scroll > table.ec-mobile-table {
            display: table !important; width: max-content !important; min-width: 100% !important;
            max-width: none !important; table-layout: auto !important; border-collapse: collapse; margin: 0;
        }
        html body table.ec-mobile-table > thead {
            display: table-header-group !important; position: static !important; width: auto !important;
            height: auto !important; overflow: visible !important; clip: auto !important; clip-path: none !important;
        }
        html body table.ec-mobile-table > tbody { display: table-row-group !important; }
        html body table.ec-mobile-table > tfoot { display: table-footer-group !important; }
        html body table.ec-mobile-table > :is(thead, tbody, tfoot) > tr:not([hidden]) { display: table-row !important; }
        html body table.ec-mobile-table > :is(thead, tbody, tfoot) > tr > :is(th, td):not([hidden]) {
            display: table-cell !important; position: static !important; width: auto !important; min-width: 0;
            padding: 9px 11px !important; border-bottom: 1px solid #dce5ef !important;
            text-align: start !important; vertical-align: middle; white-space: nowrap !important;
            max-width: none !important; overflow-wrap: normal !important; word-break: normal !important;
        }
        html body table.ec-mobile-table > thead > tr > th { white-space: nowrap !important; background: #e8eef7; color: #183652; }
        html body table.ec-mobile-table > :is(thead, tbody, tfoot) > tr > [data-numeric] { text-align: end !important; font-variant-numeric: tabular-nums; }
        html body table.ec-mobile-table > :is(tbody, tfoot) > tr > :is(th, td)[data-label]::before { display: none !important; content: none !important; }
        html body .ec-mobile-table-scroll:focus-visible { outline: 2px solid #806019; outline-offset: -2px; }
    }
</style>
<script>
    document.addEventListener('DOMContentLoaded', () => {
        document.querySelectorAll('table').forEach(table => {
            if (!table.tHead || table.closest('[data-mobile-table="off"]') || table.parentElement?.closest('table')) return;

            // Keep the original rows and cells so headers stay aligned and forms keep their state.
            const parent = table.parentElement;
            const wrapper = parent.matches('.tbl, .table-wrap, .responsive-table, .account-table-wrap, .pr-table-wrap, .billing-table')
                ? parent : document.createElement('div');
            if (wrapper !== parent) {
                wrapper.classList.add('responsive-table');
                parent.insertBefore(wrapper, table);
                wrapper.appendChild(table);
            }
            table.classList.add('ec-mobile-table');
            wrapper.classList.add('ec-mobile-table-scroll');
            if (!wrapper.hasAttribute('tabindex') && matchMedia('(max-width: 900px)').matches) {
                wrapper.tabIndex = 0;
                wrapper.setAttribute('role', 'region');
                wrapper.setAttribute('aria-label', table.caption?.textContent.trim() || table.getAttribute('aria-label') || 'Scrollable data table');
            }
        });
    });
</script>
@include('layouts.partials.stat-card-styles')
