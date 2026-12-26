@include('partials.dashboard-metric-styles')
<style>
.billing-redesign{--billing-blue:#123b68;--billing-mist:#eff5fc;--billing-line:#d9e4ef;min-width:0}
.billing-redesign .billing-header{border:1px solid #d9e5f3;border-inline-start:4px solid #2c69ac;border-radius:14px;padding:20px;background:linear-gradient(110deg,#ecf4ff,#fff 72%);align-items:center}
.billing-redesign .billing-header h1{font-weight:650;color:#102b4e!important}.billing-redesign .billing-header .billing-muted{color:#405c7c!important}
.billing-redesign .billing-account-name{color:#35567a;font-weight:650}
.billing-redesign .subscription-jump{display:flex;align-items:center;flex-wrap:wrap;gap:9px;margin:0 0 20px}
.billing-redesign .subscription-jump a{border:1px solid #cbd9e9;border-radius:8px;padding:8px 12px;background:#fff;color:#193c62;text-decoration:none;font-weight:600}
.billing-redesign .subscription-jump a:hover{background:#eaf3ff}
.billing-redesign .billing-panel{min-width:0;border-radius:14px}
.billing-redesign .billing-panel[id]{scroll-margin-top:90px}
.billing-redesign .billing-panel h2,.billing-redesign h2{font-weight:650}
.billing-redesign .subscription-purchase{border-top:3px solid #d5a12f}
.billing-redesign #subscription-invoices{border-top:3px solid #3b75bd}
.billing-redesign #subscription-payments{border-top:3px solid #278165}
.billing-redesign #subscription-periods{border-top:3px solid #7b60ab}
.billing-redesign .billing-capacity-strip{margin:0 0 20px;padding:12px 16px;background:#eef5ff;border:1px solid #dbe7f8;border-radius:10px}
.billing-redesign .billing-capacity-strip progress{display:block;width:100%;height:10px;margin-top:9px;accent-color:#2e71bd}
.billing-redesign .billing-account-picker{display:flex;align-items:end;gap:8px;flex-wrap:wrap;min-width:0}
.billing-redesign .billing-account-picker label{display:grid;gap:5px;min-width:0}
.billing-redesign .billing-account-picker :is(select,button){min-height:42px;height:42px;margin:0!important}
.billing-redesign .billing-account-picker select{min-width:0}
.billing-redesign :is(td,th){overflow-wrap:anywhere}
.billing-redesign table thead th{font-size:12px!important;font-weight:650!important;letter-spacing:normal!important;text-transform:none!important;color:#183a61!important;background:#e9f1fa!important}
.billing-redesign .billing-table{max-width:100%;overflow-x:auto}
.billing-redesign .billing-table :is(table,table.finance-responsive-table){min-width:620px}
.billing-redesign > .billing-note[role=status]{background:#e7f6ee;color:#19593f}
.billing-redesign .agent-kpi-grid{grid-template-columns:repeat(4,minmax(0,1fr))}
.billing-redesign .billing-section-intro{margin:4px 0 18px;color:#48617d}
.billing-redesign .pricing-heading{padding:18px 20px;border:1px solid #d9e5f3;border-inline-start:4px solid #2c69ac;background:#eef5ff;border-radius:12px}.billing-redesign .pricing-heading h1{font-weight:650;color:#102b4e}.billing-redesign .pricing-card{border-top:3px solid #d5a12f;border-radius:12px}.billing-redesign .pricing-card+ .pricing-card{border-top-color:#278165}
.billing-redesign .billing-chip.pending{background:#fff2d4;color:#79500b}
.billing-redesign .billing-chip.overdue{background:#fceaea;color:#a12828}
@media(max-width:900px){.billing-redesign .agent-kpi-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:600px){.billing-redesign .billing-header{padding:14px;align-items:stretch}.billing-redesign .subscription-jump a{padding:8px 9px}.billing-redesign .billing-account-picker label{flex:1 1 150px}}
</style>
<style>
.billing-redesign .billing-view[hidden]{display:none!important}
.billing-redesign .billing-view-nav{gap:4px;padding:4px;background:#eaf1fb;border:1px solid #d7e3f3;border-radius:10px}
.billing-redesign .billing-view-nav a{border:0;background:transparent;border-radius:7px;min-height:40px;display:inline-flex;align-items:center;justify-content:center}
.billing-redesign .billing-view-nav a[aria-current="page"]{background:#102b4e;color:#fff}
@media(max-width:600px){.billing-redesign .billing-view-nav{display:grid;grid-template-columns:repeat(2,minmax(0,1fr))}.billing-redesign .billing-view-nav a{min-height:44px}}
</style>
<style>
.billing-redesign .billing-header{background:transparent;border:0;border-radius:0;padding:0 0 17px;border-bottom:1px solid #dce5f0}
.billing-redesign .billing-account-name{font-size:13px;margin-bottom:3px}
.billing-console{display:grid;grid-template-columns:minmax(138px,155px) minmax(0,1fr);align-items:start;gap:22px}
.billing-console .console-content,.console-account-summary{min-width:0}
.billing-redesign .console-rail{position:sticky;top:78px;display:grid;grid-template-columns:minmax(0,1fr);border:1px solid #d9e5f1;border-radius:13px;padding:7px;background:#fff;gap:4px}
.billing-redesign .console-rail a{justify-content:space-between;gap:8px;border-radius:7px;color:#294764}
.billing-redesign .console-rail a[aria-current]{box-shadow:inset 3px 0 #edbc54;background:#122f56;color:#fff}
.console-rail a span{font-size:11px;font-weight:700;font-variant-numeric:tabular-nums}
.console-overview{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1.2fr);gap:18px;align-items:start}
.console-plan{margin:0 0 12px;padding:clamp(17px,2.4vw,26px);border-radius:15px;background:linear-gradient(138deg,#132e55,#123f6b 67%,#205b76);color:#fff}
.console-plan .console-plan-label{color:#f5d68f;font-weight:650;margin-bottom:10px}
.billing-redesign .console-plan h2{color:#fff!important;font-size:clamp(18px,2vw,25px);line-height:1.2;margin:0 0 6px}
.console-plan p{color:#e2edf9;margin:0}
.console-usage{margin-top:22px;padding-top:15px;border-top:1px solid #ffffff55;display:grid;gap:4px}
.console-usage strong{font-size:29px;line-height:1.1;font-weight:650}
.console-usage small,.console-usage span{color:#e2edf9;font-size:13px}
.console-usage progress{width:100%;height:10px;margin-top:7px;accent-color:#f1c96e}
.billing-redesign .console-overview .agent-kpi-grid{grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}
.billing-redesign .console-overview .agent-kpi-grid .dashboard-kpi{min-height:91px}
.billing-redesign .console-overview .subscription-purchase{margin:0;border-top:1px solid #d9e5f1;border-radius:15px;padding:0;overflow:hidden}
.console-purchase-head{padding:16px 19px;background:#fff5df;border-bottom:1px solid #efdfb8}
.console-purchase-head p{margin:0}
.billing-redesign .console-overview .subscription-quote-layout{display:grid;grid-template-columns:minmax(0,1fr);gap:14px;padding:17px 19px;margin:0}
.billing-redesign .console-overview .subscription-quote-review{min-width:0;background:#eff5fc}
.billing-redesign .console-overview .billing-help{margin:0;padding:12px 19px 16px;background:#f8faff}
@media(max-width:1120px){.console-overview{grid-template-columns:minmax(0,1fr)}}
@media(max-width:750px){.billing-console{grid-template-columns:minmax(0,1fr);gap:10px}.billing-redesign .console-rail{position:static;grid-template-columns:repeat(2,minmax(0,1fr));margin:0}.billing-redesign .billing-header{gap:12px}}
</style>
<style>
.billing-redesign .console-rail a{padding:9px 11px;text-decoration:none!important;font-weight:600}
.billing-redesign .console-rail a:hover:not([aria-current]){background:#edf4ff}
.console-rail a span{border-radius:16px;padding:2px 7px;background:#ecf3fd;color:#28517d}
.console-rail a[aria-current] span{background:#ffffff24;color:#fff}
.billing-rules{background:#fff;border:1px solid #d9e5f1;border-radius:13px;padding:15px 17px;margin-bottom:12px}
.billing-rules h2{font-size:15px;color:#183a61;margin:0 0 8px}
.billing-rules dl,.billing-rules dd{margin:0}
.billing-rules dl>div{padding:8px 0;border-top:1px solid #e7edf5}
.billing-rules dt{font-size:13px;font-weight:650;color:#17395d}
.billing-rules dd{font-size:12px;color:#46627e;line-height:1.5;margin-top:3px}
.billing-redesign .console-purchase-head{border-inline-start:4px solid #dfaf43}
.billing-redesign .console-overview .subscription-quote-fields{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.console-purchase-type{grid-column:1/-1}
.billing-redesign .console-quote-actions{display:flex;flex-wrap:wrap;gap:8px;margin-top:10px}
.billing-redesign .console-quote-actions .primary{background:#e9b643;color:#132e55;border-color:#d4a332}
.billing-redesign .console-quote-actions .primary:hover{background:#f1c664}
@media(max-width:1120px){.console-overview{display:flex;flex-direction:column;align-items:stretch}.console-account-summary{display:contents}.billing-rules{order:1}}
@media(max-width:530px){.billing-redesign .console-overview .subscription-quote-fields{grid-template-columns:minmax(0,1fr)}}
</style>


