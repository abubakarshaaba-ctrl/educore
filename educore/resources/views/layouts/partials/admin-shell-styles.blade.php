<style>
    .admin-shell {
        --console-navy: #101f37;
        --console-gold: #ffd483;
        --console-line: #d7e1ee;
        --console-header: #e8eef7;
        --console-ink: #183652;
    }
    body.admin-shell .sidebar {
        height: 100dvh;
        overflow: hidden;
        background: linear-gradient(165deg, #142a48, #0b1a30 60%);
        border-inline-end: 1px solid #2c405b;
    }
    .admin-shell .sidebar :is(.sidebar-logo, .sidebar-footer) { flex-shrink: 0; }
    .admin-shell [data-sidebar-scroll] {
        flex: 1; min-height: 0; overflow-y: auto; overscroll-behavior: contain;
        scrollbar-width: thin; scrollbar-color: #617895 transparent;
    }
    body.admin-shell .sidebar :is(.nav-section-label, .nav-label:not(.nav-item *)) { color: var(--console-gold); }
    body.admin-shell .sidebar .nav-item.active {
        color: var(--console-gold); background: #283c57; box-shadow: inset 3px 0 #f7be53;
    }
    .admin-shell .sidebar :is(a, button):focus-visible {
        outline: 2px solid var(--console-gold); outline-offset: -2px;
    }
    .admin-shell .sidebar .admin-drawer-close { display: none; }
    .admin-shell .page-content :is(.card, .settings-card) {
        border-radius: 12px; box-shadow: 0 2px 9px rgb(15 39 72 / 5%);
    }
    .admin-shell .page-content table.ec-mobile-table thead th {
        background: var(--console-header); color: var(--console-ink);
    }
    .admin-shell .page-content :is(a, button, input, select, textarea):focus-visible {
        outline: 2px solid #3265a0; outline-offset: 2px;
    }
    body.admin-shell .page-content .admin-metrics .admin-metric {
        border: 1px solid var(--console-line);
        border-inline-start: 4px solid var(--metric-accent, #3d76ad) !important;
        border-radius: 12px;
        background: var(--metric-surface, #f5f8fd) !important;
        box-shadow: 0 2px 9px rgb(15 39 72 / 5%);
        min-width: 0;
    }
    body.admin-shell .admin-metric::after { display: none; }
    .admin-shell .admin-metric :is(.metric-value, .stat-val) { font-variant-numeric: tabular-nums; }
    @media (max-width: 768px) {
        body.admin-shell .sidebar { width: min(236px, calc(100vw - 24px)); transition: transform 250ms ease; }
        body.admin-shell .sidebar:not(.open) { visibility: hidden; }
        .admin-shell .sidebar .admin-drawer-close {
            display: inline-grid; place-items: center; flex: 0 0 40px;
            width: 40px; height: 40px; border: 1px solid #526581; border-radius: 8px;
            background: transparent; color: #eaf1fb; cursor: pointer; font-size: 20px;
        }
    }
    @media (prefers-reduced-motion: reduce) {
        body.admin-shell .sidebar { transition: none; }
    }
</style>
