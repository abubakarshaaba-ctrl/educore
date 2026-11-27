@extends('layouts.app')
@section('title','Dashboard')
@section('page-title','Dashboard')

@push('styles')
<style>
.admin-dashboard{--dash-navy:#071e45;--dash-gold:#d79a21;--dash-ink:#101828;--dash-muted:#667085;--dash-line:#e4e9f0;--dash-bg:#f4f7fb;--dash-green:#16794b;--dash-red:#c9362b;--dash-amber:#c87512;color:var(--dash-ink)}
.admin-dashboard *{box-sizing:border-box}
.dash-welcome{display:flex;align-items:flex-start;justify-content:space-between;gap:20px;margin-bottom:20px}
.dash-greeting{font-size:28px;line-height:1.2;font-weight:800;letter-spacing:-.035em;color:var(--dash-ink);margin:0}
.dash-intro{font-size:13px;color:var(--dash-muted);margin:6px 0 0}
.term-pill{display:inline-flex;align-items:center;gap:8px;padding:8px 12px;border:1px solid #cfd9e8;background:#fff;border-radius:999px;color:#344054;font-size:12px;font-weight:700;white-space:nowrap}
.term-pill svg{color:var(--dash-gold)}
.admissions-alert{display:flex;align-items:center;gap:10px;padding:10px 14px;border:1px solid #f3d38a;background:#fff9eb;border-radius:11px;color:#805500;font-size:12px;box-shadow:0 5px 18px rgba(133,89,0,.06)}
.admissions-alert svg{color:var(--dash-amber);flex:none}.admissions-alert strong{font-size:13px}.admissions-alert a{color:#996300;font-weight:800;text-decoration:none;margin-left:8px}.admissions-alert a:hover{text-decoration:underline}
.stats-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px;margin-bottom:16px}
.dash-metric{position:relative;display:flex;align-items:center;gap:15px;min-height:126px;padding:20px;background:#fff;border:1px solid var(--dash-line);border-radius:16px;box-shadow:0 4px 14px rgba(16,24,40,.035);overflow:hidden;transition:transform .2s ease,box-shadow .2s ease,border-color .2s ease}
.dash-metric:hover{transform:translateY(-2px);border-color:#ccd6e4;box-shadow:0 12px 28px rgba(16,24,40,.08)}
.dash-metric::after{content:"";position:absolute;inset:auto 0 0;height:3px;background:var(--tone)}
.stat-icon{width:54px;height:54px;border-radius:50%;display:grid;place-items:center;flex:none;background:color-mix(in srgb,var(--tone) 9%,white);border:1px solid color-mix(in srgb,var(--tone) 22%,white);color:var(--tone)}
.stat-copy{min-width:0}.stat-val{font-size:27px;line-height:1;font-weight:850;letter-spacing:-.04em;color:var(--tone)}
.stat-label{font-size:12px;font-weight:750;color:#344054;margin-top:7px}.stat-sub{font-size:11px;color:var(--dash-muted);margin-top:5px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.trend-good{color:var(--dash-green);font-weight:800}.trend-risk{color:var(--dash-red);font-weight:800}
.dash-grid{display:grid;grid-template-columns:minmax(0,1.85fr) minmax(300px,1fr);gap:16px;margin-bottom:16px}
.dash-lower{display:grid;grid-template-columns:minmax(250px,1fr) minmax(220px,.78fr) minmax(260px,1.05fr);gap:16px;margin-bottom:16px}
.stack{display:grid;gap:16px;align-content:start}
.score-progress-summary{display:flex;justify-content:space-between;align-items:baseline;gap:8px;flex-wrap:wrap}
.score-progress-value{font-size:24px;font-weight:800;color:var(--dash-navy)}
.score-progress-meter{display:block;width:100%;height:10px;margin:10px 0 6px;accent-color:#365cad}
.dash-card{background:#fff;border:1px solid var(--dash-line);border-radius:16px;overflow:hidden;box-shadow:0 4px 14px rgba(16,24,40,.03)}
.card-head{min-height:54px;padding:14px 18px;border-bottom:1px solid #edf0f5;display:flex;align-items:center;justify-content:space-between;gap:12px}
.card-title-wrap{display:flex;align-items:center;gap:9px}.card-icon{width:29px;height:29px;border-radius:8px;display:grid;place-items:center;background:#f1f5fb;color:var(--dash-navy)}
.card-title{font-size:14px;font-weight:800;color:var(--dash-ink);letter-spacing:-.01em}.card-meta{font-size:10px;color:var(--dash-muted);margin-top:2px}
.card-link{font-size:11px;color:#1f5cb8;text-decoration:none;font-weight:750}.card-link:hover{text-decoration:underline}.card-body{padding:18px}
.chart-filter{padding:6px 9px;border:1px solid var(--dash-line);background:#fff;border-radius:8px;color:var(--dash-muted);font-size:10px;font-weight:700}
.attendance-chart{position:relative;display:flex;align-items:flex-end;gap:10px;height:190px;padding:18px 4px 2px;border-bottom:1px solid #dfe5ee;background:repeating-linear-gradient(to bottom,transparent 0,transparent 43px,#edf1f6 44px)}
.bar-wrap{position:relative;z-index:1;display:flex;flex:1;height:100%;min-width:0;flex-direction:column;justify-content:flex-end;align-items:center;gap:5px}
.bar-val{font-size:10px;font-weight:800;color:#344054}.bar{width:min(30px,62%);min-height:5px;border-radius:8px 8px 2px 2px;background:linear-gradient(180deg,#2e67cb,#17489e);box-shadow:0 4px 10px rgba(31,92,184,.16);transition:height .5s ease}.bar.good{background:linear-gradient(180deg,#2c9a69,#16794b)}.bar.warn{background:linear-gradient(180deg,#e5a72d,#c87512)}.bar.risk{background:linear-gradient(180deg,#dc665c,#c9362b)}.bar-label{font-size:10px;color:var(--dash-muted);font-weight:650;white-space:nowrap}
.chart-foot{display:flex;align-items:center;justify-content:space-between;margin-top:12px;color:var(--dash-muted);font-size:11px}.chart-key{display:flex;align-items:center;gap:6px}.chart-key::before{content:"";width:7px;height:7px;border-radius:50%;background:var(--dash-green)}
.fee-layout{display:flex;align-items:center;justify-content:center;gap:24px;min-height:190px}.donut-shell{position:relative;width:128px;height:128px;flex:none}.donut-shell svg{width:100%;height:100%;transform:rotate(-90deg)}.donut-center{position:absolute;inset:0;display:grid;place-content:center;text-align:center}.donut-center strong{font-size:19px;color:var(--dash-ink)}.donut-center span{font-size:10px;color:var(--dash-muted);margin-top:2px}.fee-legend{display:grid;gap:14px;min-width:145px}.fee-line{padding-bottom:12px;border-bottom:1px solid var(--dash-line)}.fee-line:last-child{padding:0;border:0}.fee-line small{display:flex;align-items:center;gap:7px;color:var(--dash-muted);font-size:10px}.fee-line small::before{content:"";width:8px;height:8px;border-radius:50%;background:var(--dot)}.fee-line strong{display:block;font-size:16px;margin-top:4px;color:var(--tone)}
.class-list{display:grid;gap:12px}.class-row{display:grid;grid-template-columns:82px 1fr 34px;align-items:center;gap:10px}.class-label{font-size:11px;color:#475467;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.class-track{height:7px;background:#edf1f6;border-radius:999px;overflow:hidden}.class-fill{height:100%;background:linear-gradient(90deg,#194f9f,#2e6bcf);border-radius:999px}.class-count{font-size:11px;text-align:right;font-weight:800;color:#315486}
.class-total{display:flex;justify-content:space-between;padding-top:13px;margin-top:13px;border-top:1px solid var(--dash-line);font-size:11px;font-weight:800;color:#1d58ac}
.risk-list{display:grid;gap:8px}.risk-row{display:flex;align-items:center;justify-content:space-between;gap:10px;padding:11px 12px;border:1px solid var(--dash-line);border-radius:11px;background:#fff}.risk-name{display:flex;align-items:center;gap:9px;font-size:12px;font-weight:750}.risk-icon{width:27px;height:27px;border-radius:8px;display:grid;place-items:center;background:color-mix(in srgb,var(--risk) 9%,white);color:var(--risk)}.risk-count{font-size:17px;font-weight:850;color:var(--risk)}.risk-empty{text-align:center;padding:28px 10px;color:var(--dash-muted);font-size:12px}.risk-empty svg{display:block;margin:0 auto 8px;color:var(--dash-green)}
.gender-layout{display:flex;align-items:center;justify-content:center;gap:18px;padding:4px}.gender-ring{width:105px;height:105px;border-radius:50%;position:relative;background:conic-gradient(#2d69d5 0 var(--male),#e95087 var(--male) 100%)}.gender-ring::after{content:"";position:absolute;inset:14px;background:#fff;border-radius:50%}.gender-center{position:absolute;inset:0;z-index:1;display:grid;place-content:center;text-align:center}.gender-center strong{font-size:18px}.gender-center span{font-size:9px;color:var(--dash-muted)}.gender-legend{display:grid;gap:12px}.gender-item{display:grid;grid-template-columns:8px 1fr;gap:8px;align-items:center}.gender-dot{width:8px;height:8px;border-radius:50%;background:var(--gender)}.gender-copy strong{display:block;font-size:14px;color:var(--gender)}.gender-copy small{color:var(--dash-muted);font-size:10px}
.quick-actions{display:grid;grid-template-columns:1fr 1fr;gap:9px}.action-btn{display:flex;align-items:center;gap:9px;min-height:52px;padding:10px;border:1px solid var(--dash-line);border-radius:11px;background:#fff;text-decoration:none;color:#344054;font-size:11px;font-weight:750;transition:.16s ease}.action-btn:hover{border-color:#b6c8e1;background:#f8fbff;color:#174c96;transform:translateY(-1px)}.action-icon{width:31px;height:31px;border-radius:9px;display:grid;place-items:center;background:color-mix(in srgb,var(--action) 9%,white);color:var(--action);flex:none}
.ann-list{display:grid}.ann-item{display:grid;grid-template-columns:31px 1fr auto;align-items:center;gap:10px;padding:11px 0;border-bottom:1px solid var(--dash-line)}.ann-item:first-child{padding-top:0}.ann-item:last-child{border:0;padding-bottom:0}.ann-icon{width:31px;height:31px;border-radius:9px;display:grid;place-items:center;background:#eef4fd;color:#1d58ac}.ann-title{font-size:11px;font-weight:750;color:#344054;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.ann-meta{font-size:9px;color:var(--dash-muted);margin-top:3px}.ann-arrow{color:#98a2b3}
.fee-trend{display:flex;align-items:flex-end;gap:15px;height:130px;padding:8px 8px 0;border-bottom:1px solid #dfe5ee;background:repeating-linear-gradient(to bottom,transparent 0,transparent 39px,#edf1f6 40px)}.fee-month{flex:1;display:flex;height:100%;min-width:0;flex-direction:column;justify-content:flex-end;align-items:center;gap:5px}.fee-month strong{font-size:10px;color:#344054}.fee-bar{width:min(38px,58%);border-radius:8px 8px 2px 2px;background:linear-gradient(180deg,#dba63b,#c07e0a);min-height:5px}.fee-month span{font-size:10px;color:var(--dash-muted)}
.empty-state{text-align:center;padding:48px 16px;color:var(--dash-muted);font-size:12px}.empty-state svg{display:block;margin:0 auto 10px;color:#98a2b3}
.icon{width:18px;height:18px;stroke:currentColor;stroke-width:1.8;fill:none;stroke-linecap:round;stroke-linejoin:round}.icon-sm{width:15px;height:15px}
@media(max-width:1200px){.stats-grid{grid-template-columns:repeat(2,1fr)}.dash-lower{grid-template-columns:1fr 1fr}.dash-lower>.stack:last-child{grid-column:1/-1;grid-template-columns:1fr 1fr}.fee-layout{gap:14px}}
@media(max-width:900px){.dash-grid,.dash-lower{grid-template-columns:1fr}.dash-lower>.stack:last-child{grid-column:auto;grid-template-columns:1fr}.dash-welcome{flex-direction:column}.dash-welcome>div:last-child{width:100%;display:flex;flex-wrap:wrap}.admissions-alert{flex:1}}
@media(max-width:600px){.stats-grid{grid-template-columns:1fr}.dash-metric{min-height:110px}.dash-greeting{font-size:24px}.fee-layout{flex-direction:column}.quick-actions{grid-template-columns:1fr}.attendance-chart{gap:4px}.bar{width:70%}.bar-label{font-size:8px}.card-body{padding:14px}}

/* Phase one: dashboard-only presentation; all links and data stay unchanged. */
.admin-dashboard .dash-greeting{font-family:Georgia,"Times New Roman",serif;font-size:32px;font-weight:600;letter-spacing:-.025em;color:var(--dash-navy)}
.admin-dashboard .dash-welcome{padding-bottom:18px;border-bottom:1px solid #dce3ec}
.admin-dashboard .term-pill{border-radius:5px}
.admin-dashboard .dash-priority{margin-bottom:18px;border-radius:6px;box-shadow:none}
.admin-dashboard .dash-priority .card-head{min-height:0;padding:12px 16px}
.admin-dashboard .dash-priority .card-body{padding:10px 16px 14px}
.admin-dashboard .quick-actions{grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:8px}
.admin-dashboard .action-btn{min-height:44px;border-radius:5px;color:var(--dash-navy);font-size:12px}
.admin-dashboard .action-btn:hover{transform:none;background:#f6f8fb}
.admin-dashboard .action-btn:focus-visible{outline:3px solid #d79a21;outline-offset:2px}
.admin-dashboard .stats-grid{gap:0;background:#fff;border:1px solid var(--dash-line);border-radius:6px;overflow:hidden}
.admin-dashboard .dash-metric{min-height:105px;border:0;border-right:1px solid var(--dash-line);border-radius:0;box-shadow:none;padding:16px;gap:12px}
.admin-dashboard .dash-metric:last-child{border-right:0}
.admin-dashboard .dash-metric:hover{transform:none;box-shadow:none}
.admin-dashboard .dash-metric::after{display:none}
.admin-dashboard .stat-icon{width:36px;height:36px;border-radius:5px}
.admin-dashboard .stat-val{font-size:24px;color:var(--dash-navy)}
.admin-dashboard .dash-card{border-radius:6px;box-shadow:none}
.admin-dashboard .card-title{font-family:Georgia,"Times New Roman",serif;font-size:17px;font-weight:600;color:var(--dash-navy)}
.admin-dashboard .card-meta,.admin-dashboard .stat-sub{font-size:12px}
.admin-dashboard .card-link{color:#855900}
@media(max-width:1200px){.admin-dashboard .dash-metric:nth-child(2){border-right:0}.admin-dashboard .dash-metric:nth-child(-n+2){border-bottom:1px solid var(--dash-line)}}
@media(max-width:600px){.admin-dashboard .stats-grid{grid-template-columns:repeat(2,minmax(0,1fr))}.admin-dashboard .dash-metric{min-height:95px;padding:12px 10px}.admin-dashboard .stat-icon{display:none}.admin-dashboard .stat-val{font-size:20px}.admin-dashboard .stat-label,.admin-dashboard .stat-sub{font-size:11px;white-space:normal}.admin-dashboard .dash-greeting{font-size:24px}.admin-dashboard .quick-actions{grid-template-columns:repeat(2,minmax(0,1fr))}.admin-dashboard .action-btn{font-size:11px;padding:8px}}
@media(max-width:360px){.admin-dashboard .quick-actions{grid-template-columns:1fr}}

.admin-dashboard .dash-welcome {border:0;padding:0}
.admin-dashboard .dash-greeting {font-size:clamp(28px,4vw,42px);font-weight:700}
.admin-dashboard .overview-metrics {background:transparent;border:0;border-radius:0;overflow:visible;margin:24px 0 28px;grid-template-columns:repeat(4,minmax(0,1fr))}
.overview-metrics > div {border-inline-start:1px solid #cbd5e1;padding:0 clamp(10px,2vw,26px);min-width:0}
.overview-metrics > div:first-child {border:0;padding-inline-start:0}
.overview-metrics dt {font-size:13px;font-weight:650;margin-bottom:5px}
.overview-metrics dd {margin:0;color:var(--dash-navy);font:700 clamp(24px,2.8vw,38px)/1.05 Georgia,serif;overflow-wrap:anywhere}
.overview-metrics .metric-note {margin-top:6px;font:inherit;font-size:12px;color:var(--dash-muted)}
.overview-quick > summary {background:var(--dash-navy);color:#fff;border-radius:6px;padding:10px 13px;cursor:pointer;font-weight:700}
.overview-quick .quick-actions {margin-top:8px;grid-template-columns:repeat(2,minmax(0,1fr))}
.overview-operations .card-title {margin:0;font-size:23px}
.overview-operations .card-meta {margin:3px 0 0}
.overview-tasks {list-style:none;margin:0;padding:0 16px}
.overview-tasks li {display:flex;align-items:center;justify-content:space-between;gap:10px;padding:11px 0;border-bottom:1px solid var(--dash-line);font-size:13px}
.overview-tasks li:last-child {border:0}
.overview-tasks small {display:block;color:var(--dash-muted);margin-top:3px}
.overview-tasks a {border:1px solid #94a3b8;border-radius:5px;padding:6px 8px;color:var(--dash-navy);text-align:center;font-size:12px;font-weight:700;text-decoration:none}
.overview-lessons li {justify-content:flex-start}
.overview-lessons time {border-inline-start:3px solid #bd7a0b;padding-inline-start:8px;white-space:nowrap;font-weight:700}
@media(max-width:900px) {
    .admin-dashboard .overview-metrics {grid-template-columns:repeat(2,minmax(0,1fr));row-gap:16px}
    .overview-metrics > div:nth-child(odd) {border:0;padding-inline-start:0}
}

.overview-breadcrumb {display:flex;gap:8px;margin-bottom:8px;font-size:12px;color:var(--dash-muted)}
.overview-table {padding:0 12px 12px;min-width:0}
.admin-dashboard .overview-table table {min-width:0;width:100%;border-collapse:collapse}
.admin-dashboard .overview-table th,.admin-dashboard .overview-table td {text-align:left;padding:8px;vertical-align:middle;border-bottom:1px solid var(--dash-line);overflow-wrap:anywhere;font-size:12px}
.admin-dashboard .overview-table thead th {background:#edf0f3;color:var(--dash-navy);font-size:10px;text-transform:uppercase}
.overview-state {display:inline-block;border-radius:5px;padding:3px 6px;background:#e7f3ea;color:#14532d}
.overview-state.is-pending {background:#fef0d7;color:#854d0e}
.overview-table td a {display:inline-block;color:var(--dash-navy);border:1px solid #a0aaba;border-radius:5px;padding:5px 7px;text-decoration:none;font-weight:700}
.overview-table .lesson-time {border-inline-start:2px solid #bd7a0b;white-space:nowrap}
.overview-table .overview-total {background:#edf0f3;font-weight:700}
.class-rate {display:flex;gap:7px;align-items:center;flex-wrap:wrap}
.class-rate meter {width:65px;max-width:100%;height:12px}
@media(max-width:700px) {
    .admin-dashboard .overview-table table,.admin-dashboard .overview-table tbody {display:block}
    .admin-dashboard .overview-table thead {position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
    .page-content .admin-dashboard .overview-table tbody tr {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px;padding:8px;border-top:1px solid var(--dash-line);height:auto!important;min-height:0!important}
    .page-content .admin-dashboard .overview-table tbody :is(th,td) {display:block;padding:0;border:0;white-space:normal}
    .page-content .admin-dashboard .overview-table tbody :is(th,td[colspan]) {grid-column:1/-1}
    .admin-dashboard .overview-table tbody th {order:-1}
    .overview-table td[data-label]::before {content:attr(data-label);display:block;color:var(--dash-muted);font-size:10px}
}

.overview-metrics .metric-trend {display:flex;align-items:center;justify-content:space-between;gap:6px;margin-top:7px;color:var(--dash-muted);font:inherit;font-size:12px}
.metric-trend.is-up {color:#16794b}
.metric-trend.is-down {color:#b42318}
.metric-trend small {display:block;color:var(--dash-muted);line-height:1.2}
.metric-trend svg {width:clamp(34px,5vw,76px);flex:none}

.overview-metrics .tone-blue {color:#174897}
.overview-metrics .tone-green {color:#14643d}
.overview-metrics .tone-red {color:#a72525}
.overview-metrics .tone-violet {color:#5c3c9d}
.overview-metrics .tone-amber {color:#864800}
.overview-metrics .metric-trend.is-up {color:#16794b}
.overview-metrics .metric-trend.is-down {color:#b42318}
.overview-state.is-alert {background:#fee4e2;color:#912018}
.overview-state.is-review {background:#ede6fa;color:#5c3c9d}
.overview-state.is-info {background:#e3efff;color:#174897}
.overview-state.is-neutral {background:#eef0f4;color:#414d62}
.overview-glance {display:flex;flex-wrap:wrap;gap:8px;margin:-10px 0 18px}
.overview-glance > * {padding:7px 10px;border-radius:6px;background:#eaf1fc;color:#174897;font-size:12px;text-decoration:none}
.overview-glance > a:hover {text-decoration:underline}
.overview-glance > a:last-child {background:#f8eddf;color:#774300}

/* School overview */
.page-content .admin-dashboard .dash-welcome{position:relative;align-items:center;gap:22px;margin:0 0 18px;padding:clamp(18px,2.5vw,34px);border-radius:18px;background:linear-gradient(115deg,#0a1d3d,#163d68);color:#fff}
.page-content .admin-dashboard .dash-greeting{margin:0;color:#fff;font:700 clamp(28px,3vw,46px)/1.08 Georgia,serif;letter-spacing:-.025em}
.page-content .admin-dashboard .dash-intro{margin:8px 0 0;color:#d9e6f8;font-size:13px}
.page-content .admin-dashboard .term-pill{background:#ffffff12;border-color:#ffffff45;color:#fff;box-shadow:none}
.page-content .admin-dashboard .overview-quick{position:relative}
.page-content .admin-dashboard .overview-quick > summary{background:#f6c561;color:#1a2638;min-height:42px}
.page-content .admin-dashboard .overview-quick .quick-actions{position:absolute;z-index:20;right:0;top:100%;width:min(280px,calc(100vw - 36px));padding:8px;background:white;border:1px solid #d8e3ef;border-radius:12px;box-shadow:0 12px 30px #071e4533;grid-template-columns:1fr}
.page-content .admin-dashboard .overview-metrics{gap:12px;margin:0 0 15px}
.page-content .admin-dashboard .overview-metrics > div{padding:14px 15px;min-height:126px;border:1px solid #dce6f2;border-top:3px solid #527db4;border-radius:13px;background:#fff;box-shadow:0 2px 7px #0b2d5310}
.page-content .admin-dashboard .overview-metrics > div:nth-child(2){border-top-color:#379467}
.page-content .admin-dashboard .overview-metrics > div:nth-child(3){border-top-color:#8264b3}
.page-content .admin-dashboard .overview-metrics > div:nth-child(4){border-top-color:#c28b37}
.page-content .admin-dashboard .overview-metrics .metric-value{font-family:inherit;font-size:clamp(21px,2.25vw,34px);font-variant-numeric:tabular-nums;letter-spacing:-.04em}
.page-content .admin-dashboard .overview-metrics dt{color:#314963}
.page-content .admin-dashboard .overview-metrics .metric-note{color:#51627a}
.page-content .admin-dashboard .overview-glance{margin:0 0 17px}
.page-content .admin-dashboard .overview-operations{align-items:start;grid-template-columns:minmax(0,1.55fr) minmax(0,1fr)}
.page-content .admin-dashboard .dash-card{border-radius:14px;border-color:#dce6f2;box-shadow:0 3px 12px #102a4a0c}
.page-content .admin-dashboard .dash-card .card-head{padding:15px 16px;gap:8px}
.page-content .admin-dashboard .dash-card .card-title{font:700 clamp(19px,1.8vw,26px)/1.12 Georgia,serif;color:#112c50}
.page-content .admin-dashboard .overview-table{padding:0;overflow:auto}
.page-content .admin-dashboard .overview-table thead th{background:#e8f0fa;color:#274261}
.page-content .admin-dashboard .overview-operations .overview-table td a{border:0;color:#174e87;padding:3px 0;text-underline-offset:3px}
.page-content .admin-dashboard .overview-operations .overview-table td a:hover{text-decoration:underline}
.page-content .admin-dashboard .dashboard-empty-schedule{margin:0;padding:15px 16px 18px;color:#51627a;border-top:1px solid #e4ebf4;background:#f7faff;font-size:13px}
@media(max-width:950px){
    .page-content .admin-dashboard .overview-operations{grid-template-columns:1fr}
    .page-content .admin-dashboard .overview-metrics{grid-template-columns:repeat(2,minmax(0,1fr))}
}
@media(max-width:600px){
    .page-content .admin-dashboard .dash-welcome{align-items:flex-start;gap:14px}
    .page-content .admin-dashboard .dashboard-meta{justify-content:flex-start!important;gap:6px!important}
    .page-content .admin-dashboard .overview-quick .quick-actions{left:0;right:auto}
    .page-content .admin-dashboard .overview-metrics > div{padding:10px;min-height:104px}
    .page-content .admin-dashboard .overview-metrics .metric-trend{flex-wrap:wrap}
    .page-content .admin-dashboard .overview-table td a{min-height:36px}
}


.page-content .admin-dashboard .dash-welcome{padding:20px 23px;background:#fff;color:#183557;border:1px solid #dae5f1;border-inline-start:5px solid #bd8a38;border-radius:13px}
.page-content .admin-dashboard h1.dash-greeting{color:#102b4e!important;font-size:clamp(27px,3vw,40px)!important}
.page-content .admin-dashboard .dash-intro{color:#516481}
.page-content .admin-dashboard .term-pill{background:#edf3fb;border-color:#dbe6f3;color:#233e60}
.page-content .admin-dashboard .overview-quick > summary{background:#102d52;color:#fff}
.page-content .admin-dashboard .overview-metrics > div{background:linear-gradient(160deg,#fff,#f3f7fc);min-height:108px}
.page-content .admin-dashboard .overview-metrics > div:nth-child(2){background:linear-gradient(160deg,#fff,#f1f8f4)}
.page-content .admin-dashboard .overview-metrics > div:nth-child(3){background:linear-gradient(160deg,#fff,#f6f2fc)}
.page-content .admin-dashboard .overview-metrics > div:nth-child(4){background:linear-gradient(160deg,#fff,#fbf6ed)}
.page-content .admin-dashboard .dash-card h2.card-title{font-size:clamp(19px,2vw,24px)!important}
.dashboard-rail{display:grid;gap:14px;min-width:0}
.page-content .admin-dashboard .dashboard-attendance-grid{grid-template-columns:minmax(0,1fr)}
.dashboard-task-list{list-style:none;margin:0;padding:0}
.dashboard-task{display:grid;align-items:center;grid-template-columns:minmax(0,1fr) minmax(155px,.61fr);gap:12px;padding:11px 16px;border-top:1px solid #e4ebf4}
.dashboard-task strong{font-size:14px;color:#193758}
.dashboard-task p{margin:4px 0 0;line-height:1.35;color:#4b617b;font-size:12px}
.dashboard-task-control{display:flex;align-items:flex-start;flex-direction:column;gap:4px;min-width:0}
.dashboard-task-control a{display:inline-flex;align-items:center;min-height:28px;font-size:12px;color:#174e87;font-weight:700;text-decoration:none}
.dashboard-task-control a::after{content:'→';margin-inline-start:6px}
.dashboard-task-control a:hover{text-decoration:underline}
.page-content .admin-dashboard .dashboard-rail .fee-layout{min-height:0;justify-content:flex-start;gap:16px}
.page-content .admin-dashboard .dashboard-rail .donut-shell{width:105px;height:105px}
.page-content .admin-dashboard .dashboard-rail .fee-legend{min-width:0;flex:1}
@media(max-width:600px){
    .page-content .admin-dashboard .dash-welcome{padding:15px 13px}
    .dashboard-task{grid-template-columns:minmax(0,1fr) minmax(94px,.62fr);padding:10px 12px;gap:8px}
    .page-content .admin-dashboard .dashboard-rail .fee-layout{flex-direction:row}
    .page-content .admin-dashboard .dashboard-rail .donut-shell{width:88px;height:88px}
}


.page-content .admin-dashboard .overview-metrics{grid-template-columns:repeat(5,minmax(0,1fr))}
.page-content .admin-dashboard .overview-metrics > div:nth-child(5){border-top-color:#486db5;background:#f0f5fc}
.dashboard-insights{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px;margin-bottom:16px}
.dashboard-enrolment{padding:12px 14px}
.dashboard-enrolment ol{display:grid;grid-template-columns:repeat(6,minmax(0,1fr));gap:6px;padding:0;margin:0;list-style:none}
.dashboard-enrolment li{display:grid;justify-items:center;grid-template-rows:auto 70px auto;gap:4px;text-align:center;font-size:11px;color:#405a78}
.enrolment-bar{width:70%;height:var(--bar);align-self:end;border-radius:5px 5px 0 0;background:linear-gradient(#7753b4,#ded1f4)}
.dashboard-attendance-summary{display:flex;align-items:center;justify-content:center;gap:18px;padding:15px}
.dashboard-attendance-ring{width:100px;height:100px;flex:none;display:grid;place-items:center;border-radius:50%;background:conic-gradient(#248554 var(--present),var(--absence-color) 0)}
.dashboard-attendance-ring strong{width:75%;height:75%;display:grid;place-items:center;border-radius:50%;background:#fff;color:#102d52;font-size:23px}
.dashboard-attendance-summary dl{margin:0;font-size:13px;min-width:80px}
.dashboard-attendance-summary dl div{display:flex;justify-content:space-between;gap:8px;margin:5px 0}
.dashboard-attendance-summary dd{margin:0;font-weight:700}
.page-content .admin-dashboard .dashboard-insights .fee-layout{min-height:0;gap:12px}
.page-content .admin-dashboard .dashboard-insights .donut-shell{width:96px;height:96px}
.page-content .admin-dashboard .dashboard-shortcuts{background:#fff;border:1px solid #dce6f2;border-radius:14px}
.page-content .admin-dashboard .dashboard-shortcuts > summary{background:#fff;color:#112c50;font-size:16px;padding:12px 16px}
.page-content .admin-dashboard .dashboard-shortcuts .quick-actions{position:static;width:auto;margin:0;box-shadow:none;border:0;grid-template-columns:repeat(2,minmax(0,1fr));padding:0 12px 12px}
.page-content .admin-dashboard .dashboard-shortcuts .action-btn{min-width:0;background:#f1f5fc;padding:8px;font-size:11px}
.dashboard-events{list-style:none;margin:0;padding:0 14px 10px}
.dashboard-events li{display:flex;gap:12px;align-items:center;border-top:1px solid #e1eaf4;padding:9px 0;font-size:13px}
.dashboard-events time{flex:none;padding:5px 8px;background:#f0eaf9;color:#513880;border-radius:6px}
@media(max-width:1100px){.dashboard-insights{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:900px){.page-content .admin-dashboard .overview-metrics{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:600px){.dashboard-main{display:flex;flex-direction:column}.dashboard-main .overview-operations{order:-1}.dashboard-insights{grid-template-columns:minmax(0,1fr)}.page-content .admin-dashboard .dashboard-insights .fee-layout{flex-direction:row}}


.page-content .admin-dashboard .dash-welcome{border:0;border-radius:12px;padding:15px 18px;min-height:100px;background:linear-gradient(120deg,#fff 10%,#edf3fc 67%,#dfe9f8 67%,#17365f 76%,#d79a21 76%,#f4e7c9 78%,#f6f8fd 78%);margin-bottom:10px}
.page-content .admin-dashboard h1.dash-greeting{font-family:inherit!important;font-size:clamp(24px,2.7vw,35px)!important;font-weight:800!important;color:#17142c!important}
.dash-greeting span{color:#92600c}
.page-content .admin-dashboard .term-pill{background:#fff;border-color:#e0d9ec;color:#352451}
.page-content .admin-dashboard .dashboard-meta .term-pill:first-child{background:#102d52;border-color:#102d52;color:white}
.page-content .admin-dashboard .overview-metrics{gap:9px;margin-bottom:10px}
.page-content .admin-dashboard .overview-metrics > .dashboard-kpi{--accent:#284c80;--tint:#edf3fc;position:relative;border-top:1px solid #e5deef;border-inline-start:4px solid var(--accent);padding:10px 9px 9px 53px;min-height:96px;background:linear-gradient(140deg,#fff,var(--tint));border-radius:9px}
.page-content .admin-dashboard .overview-metrics > .dashboard-kpi:nth-child(2){--accent:#2577c6;--tint:#eaf5ff}
.page-content .admin-dashboard .overview-metrics > .dashboard-kpi:nth-child(3){--accent:#248553;--tint:#e8f8ee}
.page-content .admin-dashboard .overview-metrics > .dashboard-kpi:nth-child(4){--accent:#b56a25;--tint:#fff3e6}
.page-content .admin-dashboard .overview-metrics > .dashboard-kpi:nth-child(5){--accent:#bb365d;--tint:#fff0f5}
.dashboard-kpi-symbol{position:absolute;top:12px;left:9px;display:grid;place-items:center;width:34px;height:34px;border-radius:9px;background:var(--tint);color:var(--accent)}
.dashboard-kpi-symbol svg{width:23px;height:23px}
.page-content .admin-dashboard .overview-metrics dt{font-size:11px;margin-bottom:4px}
.page-content .admin-dashboard .overview-metrics .metric-value{font-size:clamp(16px,1.85vw,25px);color:#17142c}
.page-content .admin-dashboard .overview-metrics .metric-note{font-size:10px}
.page-content .admin-dashboard .overview-metrics .metric-trend{margin-top:3px}
.page-content .admin-dashboard .overview-metrics .metric-trend small{display:none}
.page-content .admin-dashboard .overview-metrics .metric-trend svg{width:48px;height:22px}
.page-content .admin-dashboard .overview-glance{margin-bottom:10px}
.page-content .admin-dashboard .dash-card{border-radius:10px;border-color:#e7e0f0}
.page-content .admin-dashboard .dash-card .card-head{padding:10px 12px}
.page-content .admin-dashboard .dash-card h2.card-title{font-family:inherit!important;font-size:15px!important;color:#232037}
.page-content .admin-dashboard .dashboard-insights{gap:10px;margin-bottom:10px}
.dashboard-feature-row{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px;margin-bottom:12px}
.page-content .admin-dashboard .dashboard-shortcuts > summary{font-size:15px;color:#232037}
.page-content .admin-dashboard .dashboard-shortcuts .quick-actions{grid-template-columns:repeat(3,minmax(0,1fr));gap:6px}
.page-content .admin-dashboard .dashboard-shortcuts .action-btn{flex-direction:column;justify-content:center;text-align:center;line-height:1.2;min-height:56px;background:#f4eddb;color:#263e61}
.dashboard-shortcuts .action-btn:nth-child(even){background:#edf4fd!important}
.dashboard-attendance-summary{padding:12px}
.sample-fees{padding:13px;font-size:12px}
.sample-fees>div:first-child>strong{font-size:18px;color:#221937}
.sample-fee-progress{display:flex;align-items:center;gap:8px;margin:10px 0}
.sample-fee-progress progress{flex:1;min-width:0;accent-color:#b47b1b}
.sample-fees dl{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:7px;margin:0}
.sample-fees dl div{padding:6px;background:#edf8f0;border-radius:6px;color:#205533}
.sample-fees dl div+div{background:#fff3e7;color:#834c1f}
.sample-fees dd{margin:0;font-weight:700}
@media(min-width:901px){.page-content .admin-dashboard .dashboard-insights{grid-template-columns:repeat(3,minmax(0,1fr))}}
@media(max-width:700px){.dashboard-feature-row{grid-template-columns:1fr}.page-content .admin-dashboard .dashboard-main .overview-operations{order:0}.page-content .admin-dashboard .dashboard-main .dashboard-insights{grid-template-columns:1fr}.page-content .admin-dashboard .dash-welcome{background:linear-gradient(125deg,#fff,#edf3fc)}}
@media(max-width:380px){.dashboard-kpi-symbol{width:26px;height:26px}.page-content .admin-dashboard .overview-metrics > .dashboard-kpi{padding-inline-start:39px}}

.sample-enrolment-line{display:block;width:100%;height:88px}
.dashboard-enrolment li{grid-template-rows:auto auto;gap:0}
.dashboard-enrolment li strong{color:#697890;font-size:10px}

/* Overview indicators */
.page-content .admin-dashboard .overview-metrics{gap:11px}
.page-content .admin-dashboard .overview-metrics > .dashboard-kpi{
    display:grid;grid-template-columns:minmax(0,1fr) 34px;align-content:start;align-items:center;
    column-gap:6px;row-gap:5px;min-height:118px;padding:11px 12px;
    border:1px solid #dce5f0;border-block-start:3px solid var(--accent);border-radius:11px;
    background:linear-gradient(155deg,#fff 55%,var(--tint));box-shadow:0 2px 6px #132e4c0b
}
.page-content .admin-dashboard .dashboard-kpi .dashboard-kpi-symbol{
    position:static;grid-area:1/2;justify-self:end;width:32px;height:32px;border-radius:9px;
    background:var(--tint);color:var(--accent)
}
.page-content .admin-dashboard .dashboard-kpi .dashboard-kpi-symbol svg{width:20px;height:20px}
.page-content .admin-dashboard .overview-metrics .dashboard-kpi dt{grid-area:1/1;margin:0;font-size:12px;line-height:1.25;color:#2e4969}
.page-content .admin-dashboard .overview-metrics .dashboard-kpi .metric-value{
    grid-column:1/-1;font-size:clamp(21px,2.1vw,30px);font-weight:800;line-height:1.08;
    letter-spacing:-.035em;color:#102b4e
}
.page-content .admin-dashboard .dashboard-kpi .metric-note{grid-column:1/-1;margin:0;color:#435b74;font-size:11px;line-height:1.35}
.page-content .admin-dashboard .dashboard-kpi .metric-trend{grid-column:1/-1;margin:0;min-height:18px;font-size:11px}
.page-content .admin-dashboard .dashboard-kpi .metric-trend svg{width:55px;height:18px}
@media(max-width:600px){
    .page-content .admin-dashboard .overview-metrics{gap:8px}
    .page-content .admin-dashboard .overview-metrics > .dashboard-kpi{min-height:104px;padding:8px 9px;grid-template-columns:minmax(0,1fr) 28px}
    .page-content .admin-dashboard .dashboard-kpi .dashboard-kpi-symbol{width:27px;height:27px}
    .page-content .admin-dashboard .dashboard-kpi .dashboard-kpi-symbol svg{width:17px;height:17px}
    .page-content .admin-dashboard .overview-metrics .dashboard-kpi dt{font-size:11px}
    .page-content .admin-dashboard .overview-metrics .dashboard-kpi .metric-value{font-size:clamp(18px,5.4vw,23px)}
}

</style>
@endpush

@section('content')
@php
    $dashboardUser = auth()->user();
    $pendingScores = isset($scoreEntryProgress) && $scoreEntryProgress['expected'] > 0
        ? max(0, $scoreEntryProgress['expected'] - $scoreEntryProgress['entered']) : null;
    $male = $genderBreakdown->get('male', 0);
    $female = $genderBreakdown->get('female', 0);
    $malePct = $totalStudents > 0 ? round(($male / $totalStudents) * 100) : 0;
    $paid = $totalCollected;
    $pending = max(0, $totalOutstanding);
    $feeTotal = $paid + $pending;
    $paidCircumference = $feeTotal > 0 ? ($paid / $feeTotal) * 251.33 : 0;
@endphp

<div class="admin-dashboard">
    <div class="dash-welcome">
        <div>
            <h1 class="dash-greeting">Welcome back, <span>{{ \Illuminate\Support\Str::of($dashboardUser->name)->trim()->before(' ') }}</span></h1>
            <p class="dash-intro">{{ $dashboardUser->tenant?->name }} · School overview</p>
        </div>
        <div class="dashboard-meta" style="display:flex;align-items:center;justify-content:flex-end;gap:10px;flex-wrap:wrap">
            @if($currentTerm)
            <div class="term-pill">
                <svg class="icon icon-sm"><use href="#i-calendar"/></svg>
                {{ $currentTerm->name }} · {{ optional($currentTerm->session)->name }}
            </div>
            @endif
            <span class="term-pill">{{ now()->format('D, d M Y') }}</span>

        </div>
    </div>

    @php
        $metrics = [
            ['label' => 'Active students', 'tone' => 'blue', 'value' => number_format($totalStudents), 'note' => 'Currently enrolled',
                'history' => $enrollmentGrowth->pluck('count'), 'historyLabel' => 'Current roster by admission date', 'change' => $enrollmentGrowthPct, 'unit' => '%'],
            ['label' => 'Active staff', 'tone' => 'violet', 'value' => number_format($totalStaff), 'note' => $currentTerm ? number_format($newStaffThisTerm).' new this term' : 'Current headcount'],
            ['label' => 'Class arms', 'tone' => 'blue', 'value' => number_format($totalClasses), 'note' => 'Across the school'],
            ['label' => 'Fees collected', 'tone' => 'amber', 'value' => '₦'.number_format($totalCollected), 'note' => $collectionRate.'% of fees billed'],
            ['label' => 'Attendance today', 'tone' => is_null($attendanceRate) ? 'neutral' : ($attendanceRate >= 75 ? 'green' : 'red'), 'value' => is_null($attendanceRate) ? '—' : $attendanceRate.'%', 'note' => is_null($attendanceRate) ? 'Attendance not recorded yet' : number_format($presentToday).' present · '.number_format($absentToday).' absent',
                'history' => $attendanceTrend->pluck('rate'), 'historyLabel' => 'Recorded days in the past week', 'unit' => ' pp'],
        ];
    @endphp
    <dl class="stats-grid overview-metrics">
        @foreach($metrics as $metric)
            @php
                $history = $metric['history'] ?? collect();
                $points = '';
                $change = null;
                if ($history->count() >= 2) {
                    $minimum = $history->min();
                    $range = $history->max() - $minimum;
                    $points = $history->map(fn ($value, $index) =>
                        round(2 + 76 * $index / ($history->count() - 1), 2).','.
                        ($range > 0 ? round(29 - 25 * ($value - $minimum) / $range, 2) : 17)
                    )->implode(' ');
                    $change = $metric['unit'] === '%' ? $metric['change'] : round($history->last() - $history->first(), 1);
                }
            @endphp
            <div class="dashboard-kpi">
                <span class="dashboard-kpi-symbol" aria-hidden="true"><svg class="icon"><use href="#{{ ['Active students'=>'i-users','Active staff'=>'i-staff','Class arms'=>'i-school','Fees collected'=>'i-card','Attendance today'=>'i-check-calendar'][$metric['label']] }}"/></svg></span>
                <dt>{{ $metric['label'] }}</dt>
                <dd class="metric-value tone-{{ $metric['tone'] }}">{{ $metric['value'] }}</dd>
                <dd class="metric-note">{{ $metric['note'] }}</dd>
                @if($points)
                    <dd class="metric-trend {{ $change < 0 ? 'is-down' : ($change > 0 ? 'is-up' : '') }}">
                        <span>
                            @if($change !== null)
                                <strong><span aria-hidden="true">{{ $change > 0 ? '▲' : ($change < 0 ? '▼' : '–') }}</span>
                                    {{ $change > 0 ? '+' : '' }}{{ number_format($change, 1) }}{{ $metric['unit'] }}</strong>
                            @endif
                            <small>{{ $metric['historyLabel'] }}</small>
                        </span>
                        <svg viewBox="0 0 80 35" role="img" aria-label="{{ $metric['historyLabel'] }} trend">
                            <polygon points="2,35 {{ $points }} 78,35" fill="currentColor" opacity=".12"/>
                            <polyline points="{{ $points }}" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>
                        </svg>
                    </dd>
                @endif
            </div>
        @endforeach
    </dl>
    <div class="overview-glance" aria-label="School at a glance">
        @if($dashboardUser->canAccessModule('admissions'))<a href="{{ route('admissions.index', ['status' => 'pending']) }}"><strong>{{ number_format($pendingAdmissions) }}</strong> pending admissions</a>@endif
        @if(isset($openRiskFlags) && $dashboardUser->canAccessModule('risk'))<a href="{{ route('risk.index') }}"><strong>{{ number_format($openRiskFlags->sum()) }}</strong> open risk flags</a>@endif
    </div>
    <div class="dashboard-main">
    <div class="dashboard-insights">
        <section class="dash-card">
            <div class="card-head"><div><h2 class="card-title">Enrolment trend</h2><p class="card-meta">Current roster by admission month</p></div></div>
            <div class="dashboard-enrolment">
                @php
                    $maximumEnrolment = max(1, $enrollmentGrowth->max('count'));
                    $linePoints = $enrollmentGrowth->values()->map(fn ($month, $index) =>
                        [12 + $index * 55.2, 91 - round(75 * $month['count'] / $maximumEnrolment, 1)]);
                @endphp
                <svg class="sample-enrolment-line" viewBox="0 0 300 100" aria-hidden="true">
                    <path d="M12 16H288 M12 41H288 M12 66H288 M12 91H288" fill="none" stroke="#e1e8f1"/>
                    <polygon points="12,91 {{ $linePoints->map(fn ($point) => implode(',', $point))->implode(' ') }} 288,91" fill="#d69a29" fill-opacity=".18"/>
                    <polyline points="{{ $linePoints->map(fn ($point) => implode(',', $point))->implode(' ') }}" fill="none" stroke="#ac7214" stroke-width="2.5" stroke-linejoin="round"/>
                    @foreach($linePoints as [$pointX, $pointY])
                        <circle cx="{{ $pointX }}" cy="{{ $pointY }}" r="3" fill="#fff" stroke="#ac7214" stroke-width="2"/>
                    @endforeach
                </svg>
                <ol aria-label="Active students by month end">
                    @foreach($enrollmentGrowth as $month)
                        <li aria-label="{{ $month['label'] }}: {{ number_format($month['count']) }} students"><span>{{ $month['label'] }}</span><strong>{{ number_format($month['count']) }}</strong></li>
                    @endforeach
                </ol>
            </div>
        </section>
        <section class="dash-card">
            <div class="card-head"><div><h2 class="card-title">Attendance today</h2><p class="card-meta">{{ $studentsByClass->whereNotNull('rate')->count() }} classes with records</p></div></div>
            <div class="dashboard-attendance-summary">
                <div class="dashboard-attendance-ring" style="--present:{{ $attendanceRate ?? 0 }}%;--absence-color:{{ is_null($attendanceRate) ? '#e5eaf1' : '#c64b64' }}"><strong>{{ is_null($attendanceRate) ? '—' : $attendanceRate.'%' }}</strong></div>
                <dl><div><dt>Present</dt><dd>{{ number_format($presentToday) }}</dd></div><div><dt>Absent</dt><dd>{{ number_format($absentToday) }}</dd></div></dl>
            </div>
        </section>
        <section class="dash-card">
            <div class="card-head"><div class="card-title-wrap"><span class="card-icon"><svg class="icon icon-sm"><use href="#i-card"/></svg></span><div><h2 class="card-title">Fee collection</h2><div class="card-meta">Term collection progress and outstanding balance</div></div></div><span class="chart-filter">This Term</span></div>
            <div class="sample-fees">
                <div><strong>₦{{ number_format($totalCollected) }}</strong> <span>of ₦{{ number_format($totalInvoiced) }}</span></div>
                <div class="sample-fee-progress"><progress aria-label="Fee collection progress" value="{{ $totalInvoiced ? min(100, max(0, $collectionRate)) : 0 }}" max="100"></progress><strong>{{ $collectionRate }}%</strong></div>
                <dl><div><dt>Collected</dt><dd>₦{{ number_format($totalCollected) }}</dd></div><div><dt>Outstanding</dt><dd>₦{{ number_format($totalOutstanding) }}</dd></div></dl>
            </div>
        </section>
    </div>
        <div class="dashboard-feature-row">
            <details class="overview-quick dashboard-shortcuts" open>
                <summary>Quick actions</summary>
                <div class="quick-actions">

                    @if($dashboardUser->canAccessModule('attendance'))
                    <a href="{{ route('attendance.index') }}" class="action-btn" style="--action:#bd7a0b"><span class="action-icon"><svg class="icon icon-sm"><use href="#i-check-calendar"/></svg></span>Student Attendance</a>
                    @endif
                    @if($dashboardUser->canAccessModule('scores'))
                    <a href="{{ route('scores.index') }}" class="action-btn" style="--action:#365cad"><span class="action-icon"><svg class="icon icon-sm"><use href="#i-edit"/></svg></span>Enter Scores</a>
                    @endif
                    @if($dashboardUser->canAccessModule('reports'))
                    <a href="{{ route('reports.index') }}" class="action-btn" style="--action:#1d58ac"><span class="action-icon"><svg class="icon icon-sm"><use href="#i-card"/></svg></span>Report Cards</a>
                    @endif
                    @if($dashboardUser->canAccessModule('staff-attendance'))
                    <a href="{{ route('staff-attendance.index') }}" class="action-btn" style="--action:#16794b"><span class="action-icon"><svg class="icon icon-sm"><use href="#i-staff"/></svg></span>Staff Attendance</a>
                    @endif
                    @if($dashboardUser->canAccessModule('students'))
                    <a href="{{ route('students.index') }}" class="action-btn" style="--action:#1d58ac"><span class="action-icon"><svg class="icon icon-sm"><use href="#i-users"/></svg></span>Students</a>
                    @endif
                    @if($dashboardUser->canAccessModule('messages'))
                    <a href="{{ route('messages.inbox') }}" class="action-btn" style="--action:#365cad"><span class="action-icon"><svg class="icon icon-sm"><use href="#i-megaphone"/></svg></span>Messages</a>
                    @endif
                </div>
            </details>
            @if($recentActivity->isNotEmpty())
                <section class="dash-card">
                    <div class="card-head"><h2 class="card-title">Recent activity</h2></div>
                    <ul class="dashboard-events">
                        @foreach($recentActivity as $activity)
                            <li><time datetime="{{ $activity['at']->toAtomString() }}">{{ $activity['at']->format('d M') }}</time><a href="{{ $activity['url'] }}">{{ $activity['label'] }}</a></li>
                        @endforeach
                    </ul>
                </section>
            @endif
            @isset($upcomingEvents)
                <section class="dash-card">
                    <div class="card-head"><h2 class="card-title">Upcoming events</h2><a class="card-link" href="{{ route('calendar.index') }}">Calendar →</a></div>
                    <ul class="dashboard-events">
                        @forelse($upcomingEvents as $event)
                            <li><time datetime="{{ $event->start_date->toDateString() }}">{{ $event->start_date->format('d M') }}</time><strong>{{ $event->title }}</strong></li>
                        @empty
                            <li>No upcoming events scheduled.</li>
                        @endforelse
                    </ul>
                </section>
            @endisset
        </div>
    <div class="dash-grid overview-operations">
        <section class="dash-card">
            <div class="card-head"><div><h2 class="card-title">Action centre</h2><p class="card-meta">Attendance, assessment and admissions follow-ups</p></div></div>
            <ul class="dashboard-task-list">
                        @if($dashboardUser->canAccessModule('attendance'))
                            @php $unmarkedClasses = $studentsByClass->whereNull('rate')->count(); @endphp
                            <li class="dashboard-task">
                                <div><strong>Class attendance</strong><p>{{ number_format($unmarkedClasses) }} {{ Str::plural('class', $unmarkedClasses) }} without records today</p></div>
                                <div class="dashboard-task-control"><span class="overview-state {{ $unmarkedClasses ? 'is-alert' : '' }}">{{ $unmarkedClasses ? 'Pending' : 'Up to date' }}</span><a href="{{ route('attendance.index') }}">Open attendance</a></div>
                            </li>
                        @endif
                        @if($dashboardUser->canAccessModule('staff-attendance') && isset($staffAttendance))
                            <li class="dashboard-task">
                                <div><strong>Staff attendance</strong><p>{{ number_format($staffAttendance['recorded']) }} clock-ins today · {{ number_format($staffAttendance['pending']) }} {{ Str::plural('request', $staffAttendance['pending']) }} awaiting review</p></div>
                                <div class="dashboard-task-control"><span class="overview-state {{ $staffAttendance['pending'] ? 'is-review' : ($staffAttendance['recorded'] ? 'is-info' : 'is-neutral') }}">{{ $staffAttendance['pending'] ? 'Needs review' : ($staffAttendance['recorded'] ? 'Clock-ins recorded' : 'No clock-ins yet') }}</span><a href="{{ route('staff-attendance.index') }}">Open staff attendance</a></div>
                            </li>
                        @endif
                        @if($dashboardUser->canAccessModule('scores') && isset($scoreEntryProgress))
                            <li class="dashboard-task">
                                <div><strong>Score entry</strong><p>{{ is_null($pendingScores) ? 'Check assessment setup' : number_format($pendingScores).' entries remaining' }}</p></div>
                                <div class="dashboard-task-control"><span class="overview-state {{ is_null($pendingScores) ? 'is-info' : ($pendingScores ? 'is-pending' : '') }}">{{ is_null($pendingScores) ? 'Setup needed' : ($pendingScores ? 'Pending' : 'Complete') }}</span><a href="{{ route('scores.index') }}">Review scores</a></div>
                            </li>
                        @endif
                        @if($dashboardUser->canAccessModule('admissions'))
                            <li class="dashboard-task">
                                <div><strong>Admissions</strong><p>{{ number_format($pendingAdmissions) }} pending applications</p></div>
                                <div class="dashboard-task-control"><span class="overview-state {{ $pendingAdmissions ? 'is-review' : '' }}">{{ $pendingAdmissions ? 'Needs review' : 'Up to date' }}</span><a href="{{ route('admissions.index', ['status' => 'pending']) }}">Review applications</a></div>
                            </li>
                        @endif
                        @if($dashboardUser->canAccessModule('reports'))
                            <li class="dashboard-task">
                                <div><strong>Report cards</strong><p>Current term reports</p></div>
                                <div class="dashboard-task-control"><span class="overview-state is-neutral">Status by class</span><a href="{{ route('reports.index') }}">Open reports</a></div>
                            </li>
                        @endif
            </ul>
        </section>
        <div class="dashboard-rail">
        @isset($todayLessons)
            <section class="dash-card">
                <div class="card-head"><div><h2 class="card-title">Today&rsquo;s timetable</h2><p class="card-meta">{{ now()->format('l, d M Y') }}</p></div><a class="card-link" href="{{ route('timetable.index') }}">Full timetable →</a></div>
                @if($todayLessons->isEmpty())
                    <p class="dashboard-empty-schedule">No lessons scheduled today.</p>
                @else
                <div class="overview-table">
                    <table>
                        <thead><tr><th scope="col">Time</th><th scope="col">Lesson</th><th scope="col">Class</th><th scope="col">Teacher</th></tr></thead>
                        <tbody>
                            @foreach($todayLessons as $lesson)
                                <tr>
                                    <td data-label="Time" class="lesson-time">{{ substr($lesson->start_time, 0, 5) }}–{{ substr($lesson->end_time, 0, 5) }}</td>
                                    <th scope="row">{{ $lesson->subject?->name ?? 'Subject unavailable' }}</th>
                                    <td data-label="Class">{{ $lesson->classArm?->classLevel?->name }} {{ $lesson->classArm?->name }}</td>
                                    <td data-label="Teacher">{{ $lesson->teacher?->name ?? '—' }}</td>
                                </tr>
                            @endforeach
                        </tbody>
                    </table>
                </div>
                @endif
            </section>
        @endisset

        </div>
    </div>

    </div>

    <div class="dash-grid dashboard-attendance-grid">
        <section class="dash-card">
            <div class="card-head">
                <div><h2 class="card-title">Attendance by class</h2><p class="card-meta">Today&rsquo;s recorded attendance</p></div>
                @if($dashboardUser->canAccessModule('attendance'))<a class="card-link" href="{{ route('attendance.index') }}">View attendance →</a>@endif
            </div>
            <div class="overview-table">
                <table>
                    <thead><tr><th scope="col">Class</th><th scope="col">Enrolment</th><th scope="col">Present</th><th scope="col">Absent</th><th scope="col">Attendance</th></tr></thead>
                    <tbody>
                        @forelse($studentsByClass->take(6) as $class)
                            <tr>
                                <th scope="row">{{ $class['label'] }}</th>
                                <td data-label="Enrolment">{{ number_format($class['count']) }}</td>
                                <td data-label="Present">{{ is_null($class['rate']) ? '—' : number_format($class['present']) }}</td>
                                <td data-label="Absent">{{ is_null($class['rate']) ? '—' : number_format($class['absent']) }}</td>
                                <td data-label="Attendance">
                                    @if(is_null($class['rate']))
                                        Unmarked
                                    @else
                                        <span class="class-rate">{{ $class['rate'] }}% <meter aria-label="Recorded attendance for {{ $class['label'] }}" min="0" max="100" value="{{ $class['rate'] }}"></meter></span>
                                    @endif
                                </td>
                            </tr>
                        @empty
                            <tr><td colspan="5">No classes with active students.</td></tr>
                        @endforelse
                        @if($studentsByClass->isNotEmpty())
                            <tr class="overview-total"><th scope="row">School total</th><td data-label="Enrolment">{{ number_format($totalStudents) }}</td><td data-label="Present">{{ number_format($presentToday) }}</td><td data-label="Absent">{{ number_format($absentToday) }}</td><td data-label="Attendance">{{ is_null($attendanceRate) ? '—' : $attendanceRate.'%' }}</td></tr>
                        @endif
                    </tbody>
                </table>
            </div>
        </section>


    </div>

    <div class="dash-lower">
        <section class="dash-card">
            <div class="card-head"><div class="card-title-wrap"><span class="card-icon"><svg class="icon icon-sm"><use href="#i-school"/></svg></span><div class="card-title">Students by Class</div></div></div>
            <div class="card-body">
                @if($studentsByClass->count())
                @php $maxCount = $studentsByClass->max('count') ?: 1; @endphp
                <div class="class-list">@foreach($studentsByClass->take(8) as $cls)<div class="class-row"><span class="class-label" title="{{ $cls['label'] }}">{{ $cls['label'] }}</span><div class="class-track"><div class="class-fill" style="width:{{ ($cls['count']/$maxCount)*100 }}%"></div></div><span class="class-count">{{ $cls['count'] }}</span></div>@endforeach</div>
                <div class="class-total"><span>Total active students</span><span>{{ number_format($totalStudents) }}</span></div>
                @else<div class="empty-state">No students enrolled.</div>@endif
            </div>
        </section>

        <div class="stack">
            <section class="dash-card">
                <div class="card-head"><div class="card-title-wrap"><span class="card-icon"><svg class="icon icon-sm"><use href="#i-flag"/></svg></span><div class="card-title">Risk Flags</div></div>@if($openRiskFlags && $openRiskFlags->sum() > 0)<a class="card-link" href="{{ route('risk.index') }}">View all →</a>@endif</div>
                <div class="card-body">
                    @if($openRiskFlags && $openRiskFlags->sum() > 0)
                    <div class="risk-list">@foreach(['critical'=>'#c9362b','high'=>'#e76516','medium'=>'#c98a13'] as $level=>$color)@if($openRiskFlags->get($level,0) > 0)<div class="risk-row" style="--risk:{{$color}}"><span class="risk-name"><span class="risk-icon"><svg class="icon icon-sm"><use href="#i-alert"/></svg></span>{{ ucfirst($level) }}</span><span class="risk-count">{{ $openRiskFlags->get($level,0) }}</span></div>@endif @endforeach</div>
                    @else
                    <div class="risk-empty">
                        <svg class="icon" style="width:30px;height:30px"><use href="#i-shield-check"/></svg>
                        No open risk flags
                        @if(!$currentTerm)
                        <br><small>Run analysis after configuring the term.</small>
                        @endif
                    </div>
                    @endif
                </div>
            </section>
            <section class="dash-card">
                <div class="card-head"><div class="card-title-wrap"><span class="card-icon"><svg class="icon icon-sm"><use href="#i-pie"/></svg></span><div class="card-title">Gender Split</div></div></div>
                <div class="card-body"><div class="gender-layout"><div class="gender-ring" style="--male:{{$malePct}}%"><div class="gender-center"><strong>{{ number_format($totalStudents) }}</strong><span>Students</span></div></div><div class="gender-legend"><div class="gender-item" style="--gender:#2d69d5"><span class="gender-dot"></span><div class="gender-copy"><strong>{{ $malePct }}%</strong><small>{{ $male }} male</small></div></div><div class="gender-item" style="--gender:#e95087"><span class="gender-dot"></span><div class="gender-copy"><strong>{{ 100-$malePct }}%</strong><small>{{ $female }} female</small></div></div></div></div></div>
            </section>
        </div>

        <div class="stack">
            @isset($scoreEntryProgress)
            <section class="dash-card" aria-label="Score entry progress">
                <div class="card-head">
                    <div class="card-title-wrap">
                        <span class="card-icon"><svg class="icon icon-sm"><use href="#i-edit"/></svg></span>
                        <div>
                            <div class="card-title">Score Entry Progress</div>
                            <div class="card-meta">Current term · Conventional classes</div>
                        </div>
                    </div>
                    <a class="card-link" href="{{ route('scores.index') }}">View scores →</a>
                </div>
                <div class="card-body">
                    @if($scoreEntryProgress['expected'] > 0)
                        @php
                            $scoreEntryPercent = floor(100 * $scoreEntryProgress['entered'] / $scoreEntryProgress['expected']);
                        @endphp
                        <div class="score-progress-summary">
                            <strong class="score-progress-value">{{ $scoreEntryPercent }}%</strong>
                            <span class="card-meta">{{ number_format($scoreEntryProgress['entered']) }} of {{ number_format($scoreEntryProgress['expected']) }} scores entered</span>
                        </div>
                        <progress class="score-progress-meter" aria-label="Current term scores entered"
                            value="{{ $scoreEntryProgress['entered'] }}" max="{{ $scoreEntryProgress['expected'] }}"></progress>
                    @else
                        <p class="card-meta">{{ $currentTerm ? 'No score entries are expected yet. Check class rosters, subject assignments and assessment setup.' : 'Set an active term to track score entry.' }}</p>
                    @endif
                </div>
            </section>
            @endisset

            @if(count($announcements) > 0)
            <section class="dash-card">
                <div class="card-head"><div class="card-title-wrap"><span class="card-icon"><svg class="icon icon-sm"><use href="#i-megaphone"/></svg></span><div class="card-title">Announcements</div></div><a class="card-link" href="{{ route('announcements.index') }}">View all</a></div>
                <div class="card-body"><div class="ann-list">@foreach($announcements as $ann)<div class="ann-item"><span class="ann-icon"><svg class="icon icon-sm"><use href="#i-megaphone"/></svg></span><div style="min-width:0"><div class="ann-title">{{ $ann->title }}</div><div class="ann-meta">{{ optional($ann->created_at)->diffForHumans() }}</div></div><span class="ann-arrow">›</span></div>@endforeach</div></div>
            </section>
            @endif
        </div>
    </div>

    @if($feesTrend->count() > 1)
    <section class="dash-card">
        <div class="card-head"><div class="card-title-wrap"><span class="card-icon"><svg class="icon icon-sm"><use href="#i-trending"/></svg></span><div><div class="card-title">Fee Collection Trend</div><div class="card-meta">Revenue performance over the last six months</div></div></div><span class="chart-filter">Last 6 Months</span></div>
        <div class="card-body">@php $maxFee = $feesTrend->max('collected') ?: 1; @endphp<div class="fee-trend">@foreach($feesTrend as $month)<div class="fee-month"><strong>₦{{ number_format($month['collected']/1000,0) }}K</strong><div class="fee-bar" style="height:{{ max(5,($month['collected']/$maxFee)*82) }}px;opacity:{{ .62+($loop->index/max(1,$feesTrend->count()-1))*.38 }}"></div><span>{{ $month['label'] }}</span></div>@endforeach</div></div>
    </section>
    @endif

    <svg aria-hidden="true" style="position:absolute;width:0;height:0;overflow:hidden">
        <symbol id="i-calendar" viewBox="0 0 24 24"><path d="M6 3v3m12-3v3M4 9h16M5 5h14a1 1 0 0 1 1 1v14H4V6a1 1 0 0 1 1-1Z"/></symbol>
        <symbol id="i-bell" viewBox="0 0 24 24"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9Zm-8 12h4"/></symbol>
        <symbol id="i-users" viewBox="0 0 24 24"><path d="M16 20v-1.5a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4V20M9 10a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm8-2a3 3 0 0 1 0 6m2 6v-1.5a4 4 0 0 0-3-3.87"/></symbol>
        <symbol id="i-staff" viewBox="0 0 24 24"><circle cx="12" cy="7" r="4"/><path d="M4 21v-2a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v2M9 17l3 3 3-3"/></symbol>
        <symbol id="i-wallet" viewBox="0 0 24 24"><path d="M3 6h16a2 2 0 0 1 2 2v11H3V6Zm0 0 3-3h12v3m-3 6h6"/><circle cx="16" cy="12" r="1"/></symbol>
        <symbol id="i-check-calendar" viewBox="0 0 24 24"><path d="M6 3v3m12-3v3M4 9h16M5 5h14a1 1 0 0 1 1 1v14H4V6a1 1 0 0 1 1-1Z"/><path d="m8 15 2 2 5-5"/></symbol>
        <symbol id="i-chart" viewBox="0 0 24 24"><path d="M3 20V5m0 15h18M6 16l4-5 4 3 6-8"/></symbol>
        <symbol id="i-card" viewBox="0 0 24 24"><rect x="2" y="5" width="20" height="14" rx="2"/><path d="M2 10h20M6 15h4"/></symbol>
        <symbol id="i-school" viewBox="0 0 24 24"><path d="m3 10 9-6 9 6M5 9v11m14-11v11M3 20h18M9 13h6m-6 4h6"/></symbol>
        <symbol id="i-flag" viewBox="0 0 24 24"><path d="M5 22V4m0 0c5-3 7 3 14 0v10c-7 3-9-3-14 0"/></symbol>
        <symbol id="i-alert" viewBox="0 0 24 24"><path d="M12 3 2 21h20L12 3Z"/><path d="M12 9v5m0 3h.01"/></symbol>
        <symbol id="i-shield-check" viewBox="0 0 24 24"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10Z"/><path d="m9 12 2 2 4-4"/></symbol>
        <symbol id="i-pie" viewBox="0 0 24 24"><path d="M12 2v10h10A10 10 0 1 1 12 2Z"/><path d="M15 2.5A10 10 0 0 1 21.5 9H15V2.5Z"/></symbol>
        <symbol id="i-bolt" viewBox="0 0 24 24"><path d="m13 2-9 12h8l-1 8 9-12h-8l1-8Z"/></symbol>
        <symbol id="i-user-plus" viewBox="0 0 24 24"><path d="M15 20v-1a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v1M8 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm11-6v6m-3-3h6"/></symbol>
        <symbol id="i-receipt" viewBox="0 0 24 24"><path d="M5 3h14v19l-3-2-4 2-4-2-3 2V3Zm4 5h6m-6 4h6m-6 4h4"/></symbol>
        <symbol id="i-edit" viewBox="0 0 24 24"><path d="M12 20h9M16.5 3.5l4 4L8 20l-5 1 1-5L16.5 3.5Z"/></symbol>
        <symbol id="i-upload" viewBox="0 0 24 24"><path d="M12 16V3m0 0L7 8m5-5 5 5M4 14v7h16v-7"/></symbol>
        <symbol id="i-megaphone" viewBox="0 0 24 24"><path d="m3 11 15-6v14L3 13v-2Zm15-2 3 1v4l-3 1M6 14l2 6h4l-2-5"/></symbol>
        <symbol id="i-trending" viewBox="0 0 24 24"><path d="m3 17 6-6 4 4 8-9M15 6h6v6"/></symbol>
    </svg>
</div>
@endsection