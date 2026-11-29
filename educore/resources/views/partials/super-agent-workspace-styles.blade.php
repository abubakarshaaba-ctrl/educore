@once
<style>
.agent-workspace .workspace-nav{padding-bottom:12px;border-bottom:1px solid var(--border);align-items:center}
.agent-workspace .workspace-nav [aria-current="page"]{font-weight:750;color:var(--midnight);border-bottom:2px solid #d79a21}
.agent-workspace .workspace-nav a{padding:8px 3px;text-decoration:none;margin-right:12px}
.agent-workspace .agent-actions{flex-wrap:wrap;overflow:visible}
.agent-workspace .agent-records{width:100%;max-width:100%;overflow:auto}
.agent-workspace .agent-records table{width:100%;min-width:600px;display:table;table-layout:auto}
.agent-workspace .agent-records thead{display:table-header-group}.agent-workspace .agent-records tbody{display:table-row-group;padding:0}
.agent-workspace .agent-records tr{display:table-row}.agent-workspace .agent-records th,.agent-workspace .agent-records td{display:table-cell;width:auto!important;padding:10px 13px;text-align:left!important}
.agent-workspace .agent-records td::before{display:none!important}.agent-workspace .agent-records th{background:#e7eef8;color:#153152}
.agent-workspace .agent-records .money{text-align:right!important;font-variant-numeric:tabular-nums;white-space:nowrap}
.agent-workspace .agent-records--directory table{min-width:780px}
.agent-workspace .agent-records tr:nth-child(even){background:#f8faff}
.agent-workspace .card-header{background:#f8faff;color:var(--midnight)}
.agent-workspace .scroll-note{display:none}
.agent-workspace .agent-disclosure{padding:12px 0;border-bottom:1px solid var(--border)}.agent-workspace .agent-disclosure summary{font-weight:700;cursor:pointer}.agent-workspace .agent-disclosure form{margin-top:12px}
.agent-workspace .workspace-nav {display:flex;flex-wrap:wrap;align-items:center;gap:8px 16px;margin:0 0 18px}
.agent-workspace .workspace-nav a {color:#344e70;font-weight:550;margin:0}
.agent-workspace .workspace-nav [aria-current="page"] {font-weight:650}
.agent-workspace .page-header h1 {font-size:clamp(20px,2vw,24px);font-weight:650!important}
.agent-workspace .card-header .card-title {font-weight:650!important}
.agent-workspace .agent-cell > a {font-weight:600;color:#234b7d;text-decoration:none}
.agent-workspace .agent-cell > a:hover {text-decoration:underline}
.agent-workspace form.agent-filters {
    display:grid!important;grid-template-columns:minmax(0,1fr) minmax(140px,200px) auto;
    gap:12px;align-items:end;margin:0
}
.agent-workspace .agent-filters label {display:grid;gap:5px;min-width:0;font-weight:550}
.agent-workspace .agent-filter-actions {display:flex;flex-wrap:wrap;align-items:center;gap:8px}
.agent-workspace .agent-filters :is(input,select,.btn) {
    box-sizing:border-box;min-height:40px;height:40px;margin:0!important
}
.agent-workspace .agent-filters .btn {display:inline-flex;align-items:center;justify-content:center;white-space:nowrap}
@media(max-width:650px) {
    .agent-workspace form.agent-filters {grid-template-columns:minmax(0,1fr)}
    .agent-workspace .agent-filter-actions {justify-content:flex-start}
    .agent-workspace .agent-filters :is(input,select,.btn) {min-height:44px;height:44px}
}
@media(max-width:820px) {
    .agent-workspace .scroll-note {display:block;padding:8px 13px;color:#526580;font-size:.8rem}
}
</style>
@endonce

