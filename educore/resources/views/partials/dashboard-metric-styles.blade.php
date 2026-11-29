@once
<style>
.agent-kpi-grid {
    display:grid;
    grid-template-columns:repeat(2,minmax(0,1fr));
    gap:14px;
    margin:0 0 18px;
}
.agent-kpi-grid > .dashboard-kpi { --accent:#284c80;--tint:#edf3fc;min-width:0; }
.agent-kpi-grid > .dashboard-kpi:nth-child(2) { --accent:#2577c6;--tint:#eaf5ff; }
.agent-kpi-grid > .dashboard-kpi:nth-child(3) { --accent:#248553;--tint:#e8f8ee; }
.agent-kpi-grid > .dashboard-kpi:nth-child(4) { --accent:#b56a25;--tint:#fff3e6; }
.agent-kpi-grid .dashboard-kpi-symbol { display:grid;place-items:center; }
.agent-kpi-grid .dashboard-kpi dd { margin:0;overflow-wrap:anywhere; }
.agent-kpi-grid .dashboard-kpi dt { font-weight:700; }
.agent-kpi-grid .dashboard-kpi .metric-value { font-variant-numeric:tabular-nums; }
@media(max-width:600px) { .agent-kpi-grid { gap:10px; } }
:is(.page-content .admin-dashboard .overview-metrics, .agent-kpi-grid) > .dashboard-kpi{
    display:grid;grid-template-columns:minmax(0,1fr) 34px;align-content:start;align-items:center;
    column-gap:6px;row-gap:5px;min-height:118px;padding:11px 12px;
    border:1px solid #dce5f0;border-block-start:3px solid var(--accent);border-radius:11px;
    background:linear-gradient(155deg,#fff 55%,var(--tint));box-shadow:0 2px 6px #132e4c0b
}
:is(.page-content .admin-dashboard, .agent-kpi-grid) .dashboard-kpi .dashboard-kpi-symbol{
    position:static;grid-area:1/2;justify-self:end;width:32px;height:32px;border-radius:9px;
    background:var(--tint);color:var(--accent)
}
:is(.page-content .admin-dashboard, .agent-kpi-grid) .dashboard-kpi .dashboard-kpi-symbol svg{width:20px;height:20px}
:is(.page-content .admin-dashboard .overview-metrics, .agent-kpi-grid) .dashboard-kpi dt{grid-area:1/1;margin:0;font-size:12px;line-height:1.25;color:#2e4969}
:is(.page-content .admin-dashboard .overview-metrics, .agent-kpi-grid) .dashboard-kpi .metric-value{
    grid-column:1/-1;font-size:clamp(21px,2.1vw,30px);font-weight:800;line-height:1.08;
    letter-spacing:-.035em;color:#102b4e
}
:is(.page-content .admin-dashboard, .agent-kpi-grid) .dashboard-kpi .metric-note{grid-column:1/-1;margin:0;color:#435b74;font-size:11px;line-height:1.35}
:is(.page-content .admin-dashboard, .agent-kpi-grid) .dashboard-kpi .metric-trend{grid-column:1/-1;margin:0;min-height:18px;font-size:11px}
:is(.page-content .admin-dashboard, .agent-kpi-grid) .dashboard-kpi .metric-trend svg{width:55px;height:18px}
@media(max-width:600px){
    :is(.page-content .admin-dashboard .overview-metrics, .agent-kpi-grid) > .dashboard-kpi{min-height:104px;padding:8px 9px;grid-template-columns:minmax(0,1fr) 28px}
    :is(.page-content .admin-dashboard, .agent-kpi-grid) .dashboard-kpi .dashboard-kpi-symbol{width:27px;height:27px}
    :is(.page-content .admin-dashboard, .agent-kpi-grid) .dashboard-kpi .dashboard-kpi-symbol svg{width:17px;height:17px}
    :is(.page-content .admin-dashboard .overview-metrics, .agent-kpi-grid) .dashboard-kpi dt{font-size:11px}
    :is(.page-content .admin-dashboard .overview-metrics, .agent-kpi-grid) .dashboard-kpi .metric-value{font-size:clamp(18px,5.4vw,23px)}
}
/* Agent pages keep the shared card layout with lighter type for operational totals. */
.agent-kpi-grid.agent-kpi-grid .dashboard-kpi dt {font-weight:550!important}
.agent-kpi-grid.agent-kpi-grid .dashboard-kpi .metric-value {font-size:clamp(19px,2vw,25px)!important;font-weight:650!important}
@media(max-width:600px){
    .agent-kpi-grid.agent-kpi-grid .dashboard-kpi .metric-value {font-size:clamp(16px,4.6vw,21px)!important}
}
.school-kpi-grid {grid-template-columns:repeat(auto-fit,minmax(min(100%,165px),1fr))}
.school-kpi-grid .dashboard-kpi:nth-child(5){--accent:#7c529c;--tint:#f5edfc}
.school-kpi-grid .dashboard-kpi:nth-child(6){--accent:#397780;--tint:#eaf7f7}
@media(max-width:600px){.school-kpi-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}
</style>
@endonce


