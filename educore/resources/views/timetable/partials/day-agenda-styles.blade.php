<style>
    .timetable-view-bar{display:flex;gap:6px;margin:0 0 12px}
    .timetable-view-bar button{min-height:42px;min-width:76px;padding:8px 12px;border:1px solid var(--border);border-radius:6px;background:#fff;color:#0b1f3a;font-weight:700;cursor:pointer}
    .timetable-view-bar button[aria-pressed="true"]{background:#0b1f3a!important;color:#fff!important;border-color:#0b1f3a}
    .timetable-view-bar button:focus-visible,.timetable-agenda select:focus-visible{outline:2px solid #315da8;outline-offset:2px}
    .timetable-agenda{background:#fff;border:1px solid var(--border);border-radius:6px;padding:12px}
    .timetable-agenda-head{display:flex;align-items:center;gap:8px 12px;flex-wrap:wrap;font-weight:700;margin-bottom:8px}
    .timetable-agenda select{min-height:44px;max-width:100%;padding:6px 10px;border:1px solid var(--border);border-radius:6px;background:#fff;color:#0b1f3a}
    .timetable-agenda-note{color:var(--slate);font-size:12px}
    .timetable-day-list{padding:0;margin:0;list-style:none}
    .timetable-day-list li{display:grid;grid-template-columns:92px minmax(0,1fr);align-items:start;gap:10px;padding:12px 0;border-bottom:1px solid var(--border);overflow-wrap:anywhere}
    .timetable-day-list li:last-child{border-bottom:0}
    .timetable-day-list .timetable-day-empty{display:block;color:var(--slate)}
    .timetable-day-time{font-variant-numeric:tabular-nums;color:#0b1f3a;font-weight:700}
    .timetable-display[data-display="auto"] .timetable-agenda,
    .timetable-display[data-display="week"] .timetable-agenda,
    .timetable-display[data-display="day"] .timetable-week{display:none}
    .timetable-week .tt-table{table-layout:fixed}
    .timetable-week col.timetable-time-column{width:110px}
    .timetable-week .tt-table :is(thead th,tbody td){padding-inline:12px;text-align:start}
    .timetable-week .tt-table :is(thead th,tbody td):first-child{text-align:center}
    .timetable-week .tt-table tbody td:has(.period-item){padding-inline:0}
    .timetable-week .period-cell{padding-inline:0}
    .timetable-week .period-item{margin-inline:4px;padding-inline-start:7px}
    .timetable-week .break-row td:not(:first-child){text-align:start}
    .timetable-week .tt-table td.closed-cell{text-align:start!important}
    .timetable-week :is(.empty-cell,.closed-cell){justify-content:flex-start}
    .timetable-week .tt-table td:has(> .closed-cell){padding-inline:12px}
    @media(max-width:640px){
        .page-tabs.timetable-nav{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));overflow-x:visible!important}
        .timetable-nav .page-tab{white-space:normal;justify-content:center;text-align:center}
    }
    @media(max-width:768px){
        .timetable-display[data-display="auto"] .timetable-agenda{display:block}
        .timetable-display[data-display="auto"] .timetable-week{display:none}
    }
    @media print{
        .timetable-display .timetable-view-bar,.timetable-display .timetable-agenda{display:none!important}
        .timetable-display .timetable-week{display:block!important}
    }
</style>
