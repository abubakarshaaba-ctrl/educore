{{-- Metric cards use the School Admin dashboard's accent and surface treatment. --}}
<style>
:root { --stat-card-gap: 12px; }
.ec-metric-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 140px), 1fr));
    gap: var(--stat-card-gap);
    margin-block-end: 16px;
}
html body :is(.stat-card, .ec-stat-card, .stat-cell, .family-metric, .metric-card, .invoice-kpi,
    .parallel-result-kpi, .pr-kpi, .sp-stat, .bstat, .mc-kpi, .kc, .admission-stat,
    .attendance-stat, .generator-stat, .level-stat, .payroll-stat, .reminder-stat,
    .result-stat, .role-stat, .pricing-metric, .repo-class-stat, .repo-metric, .reader-metric,
    .asc-review-metric, .rule-metric, .pstat, .ec-metric-card, .sc:has(> .sv), .rs-card:has(> .rs-val),
    .summary-card:has(> :is(.summary-value, .summary-num)), .rev-card:has(> .rev-val),
    .asc-card:has(> .asc-value), .health-summary > .health-card, .portal-metrics > div:has(> dt + dd),
    :is(div, article, a).metric:has(> :is(strong, b, .value)),
    :is(div, article, a).stat:has(> :is(strong, b, .stat-val, .val, .value, .sv)),
    .kpi:has(> :is(.kv, .kpi-val, .kpi-value, .stat-val, .val, .kpi-label, .kpi-lbl, strong, .value))) {
    --stat-accent: var(--metric-accent, #284c80);
    --stat-tint: var(--metric-surface, #edf3fc);
    min-inline-size: 0;
    text-align: start;
    padding: 11px 12px;
    border: 1px solid #dce5f0 !important;
    border-block-start: 3px solid var(--stat-accent) !important;
    border-radius: 11px !important;
    background: linear-gradient(155deg, #fff 55%, var(--stat-tint)) !important;
    box-shadow: 0 2px 6px #132e4c0b !important;
    color: #102b4e;
    overflow-wrap: anywhere;

    &:nth-child(5n + 2) { --stat-accent: var(--metric-accent, #2577c6); --stat-tint: var(--metric-surface, #eaf5ff); }
    &:nth-child(5n + 3) { --stat-accent: var(--metric-accent, #248553); --stat-tint: var(--metric-surface, #e8f8ee); }
    &:nth-child(5n + 4) { --stat-accent: var(--metric-accent, #b56a25); --stat-tint: var(--metric-surface, #fff3e6); }
    &:nth-child(5n + 5) { --stat-accent: var(--metric-accent, #bb365d); --stat-tint: var(--metric-surface, #fff0f5); }
    &:is(.good, .present, .kpi-green) { --stat-accent: #248553; --stat-tint: #e8f8ee; }
    &:is(.warn, .late, .kpi-amber) { --stat-accent: #b56a25; --stat-tint: #fff3e6; }
    &:is(.absent, .kpi-red) { --stat-accent: #bb365d; --stat-tint: #fff0f5; }
    &::after { display: none; }
    & > :is(.stat-val, .kv, .val, .value, .kpi-val, .kpi-value, .ec-stat-value,
        .invoice-kpi-value, .pr-kpi-val, .sp-stat-val, .attendance-stat-value,
        .generator-stat-value, .payroll-stat-value, .reminder-stat-value, .summary-value, .summary-num, .sv, .rs-val, .rev-val, .asc-value,
        .ec-metric-value, strong, dd) {
        font-size: clamp(18px, 2.1vw, 30px);
        font-weight: 800;
        line-height: 1.08;
        letter-spacing: -.035em;
        font-variant-numeric: tabular-nums;
        white-space: normal;
        overflow-wrap: anywhere;
    }
    & > :is(.stat-lbl, .kl, .lbl, .label, .kpi-lbl, .kpi-label, .ec-stat-label,
        .invoice-kpi-label, .pr-kpi-label, .sp-stat-label, .attendance-stat-label,
        .generator-stat-label, .payroll-stat-label, .reminder-stat-label, .summary-label, .sl, .rs-label, .rev-lbl, .asc-label, .ec-metric-label, dt) {
        color: #2e4969;
        font-size: 12px;
        font-weight: 700;
        line-height: 1.25;
        letter-spacing: normal;
        text-transform: none;
        opacity: 1;
    }

    /* Put labels above values on simple cards. */
    &:has(> :is(.stat-val, .kv, .val, .pr-kpi-val, .sp-stat-val, .ec-stat-value, .kpi-value, .kpi-val, .summary-value, .summary-num, .sv, .rs-val, .rev-val, .ec-metric-value) + :is(.stat-lbl, .kl, .lbl, .pr-kpi-label, .sp-stat-label, .ec-stat-label, .kpi-label, .kpi-lbl, .summary-label, .sl, .rs-label, .rev-lbl, .ec-metric-label)) {
        display: flex;
        flex-direction: column;
        align-items: flex-start;
        gap: 5px;
        & > :is(.stat-lbl, .kl, .lbl, .pr-kpi-label, .sp-stat-label, .ec-stat-label, .kpi-label, .kpi-lbl, .summary-label, .sl, .rs-label, .rev-lbl, .ec-metric-label) {
            order: -1;
            margin: 0;
        }
        & > .att-bar { width: 100%; }
    & > .ec-metric-icon { order: -1; align-self: end; line-height: 1; }
    }
}
</style>
