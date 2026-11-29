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

