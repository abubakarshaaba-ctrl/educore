<style>
.family-heading{display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap;padding-bottom:16px;margin-bottom:16px;border-bottom:1px solid var(--border)}
.family-heading h1{margin:0;color:#0b1f3a;font:600 clamp(24px,4vw,32px)/1.2 Georgia,"Times New Roman",serif;overflow-wrap:anywhere}
.family-kicker,.family-context{color:var(--muted);font-size:12px}
.family-context{margin-top:4px}
.family-period{padding:8px 12px;border:1px solid var(--border);border-radius:6px;background:#fff;color:#0b1f3a}
.family-children{display:flex;flex-wrap:wrap;align-items:center;gap:8px;margin-bottom:16px}
.family-children>span{color:var(--muted);font-weight:700;margin-right:4px}
.family-child{display:inline-flex;align-items:center;min-height:44px;border:1px solid var(--border);border-radius:6px;padding:8px 12px;background:#fff;color:#0b1f3a;text-decoration:none;font-weight:700}
.family-child[aria-current]{background:#0b1f3a;color:#fff}
.family-actions{border:1px solid var(--border);border-radius:6px;background:#fff;margin-bottom:16px;padding:12px}
.family-actions h2{font:600 17px/1.25 Georgia,"Times New Roman",serif;margin:0 0 10px;color:#0b1f3a}
.family-task-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(150px,100%),1fr));gap:8px}
.family-task{display:flex;align-items:center;gap:8px;min-height:46px;padding:8px;border:1px solid var(--border);border-radius:5px;text-decoration:none;color:#0b1f3a;font-weight:700}
.family-task:hover{background:#f2f6fb}
.family-task:focus-visible,.family-child:focus-visible{outline:2px solid #315da8;outline-offset:2px}
.family-icon{display:grid;place-items:center;flex:0 0 28px;height:28px;border-radius:4px;background:#edf2f8}
.family-metrics{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));border:1px solid var(--border);border-radius:6px;background:#fff;margin-bottom:16px}
.family-metric{padding:12px;min-width:0;border-right:1px solid var(--border);overflow-wrap:anywhere}
.family-metric:last-child{border-right:0}
.family-panels{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px}
.family-panel-wide{grid-column:1/-1}
@media(max-width:640px){
    .family-children>span{flex-basis:100%}
    .family-metrics,.family-task-grid{grid-template-columns:repeat(2,minmax(0,1fr))}
    .family-metric:nth-child(2){border-right:0}
    .family-metric:nth-child(-n+2){border-bottom:1px solid var(--border)}
    .family-panels{grid-template-columns:minmax(0,1fr)}
    .family-task{font-size:12px}
}
</style>
