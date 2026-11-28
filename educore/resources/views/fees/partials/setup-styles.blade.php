@push('styles')
<style>
    .fee-grid{display:grid;grid-template-columns:minmax(0,1.45fr) minmax(330px,.8fr);gap:20px;align-items:start}
    .ec-card{background:#fff;border:1px solid var(--border);border-radius:14px;box-shadow:0 6px 20px rgba(15,23,42,.04);overflow:hidden}
    .ec-card-head{padding:16px 20px;border-bottom:1px solid var(--border);display:flex;align-items:center;justify-content:space-between;gap:12px}
    .ec-card-title{font-size:14px;font-weight:750;color:var(--midnight)}
    .ec-card-body{padding:20px}
    .ec-stack{display:flex;flex-direction:column;gap:16px}
    .ec-field{display:flex;flex-direction:column;gap:6px}
    .ec-label{font-size:11px;font-weight:700;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
    .ec-required{color:var(--crimson)}
    .ec-control{width:100%;min-height:44px;padding:10px 12px;border:1px solid var(--border);border-radius:9px;background:#F8FAFC;color:var(--midnight);font:inherit;font-size:13px;outline:none;transition:.15s ease}
    .ec-control:focus{background:#fff;border-color:var(--brand-gold);box-shadow:0 0 0 3px rgba(215,154,33,.18)}
    .ec-btn{min-height:44px;display:inline-flex;align-items:center;justify-content:center;gap:7px;padding:10px 16px;border-radius:9px;border:1px solid transparent;font:inherit;font-size:13px;font-weight:700;cursor:pointer;text-decoration:none;transition:.15s ease}
    .ec-btn-primary{background:var(--brand-gold);color:var(--brand-navy);border-color:var(--brand-gold)}
    .ec-btn-primary:hover{background:var(--brand-gold-dark);border-color:var(--brand-gold-dark)}
    .ec-btn-block{width:100%}
    .ec-alert{padding:12px 15px;border-radius:10px;font-size:13px;margin-bottom:16px}
    .ec-alert-success{background:#ECFDF5;border:1px solid #A7F3D0;color:#047857}
    .ec-alert-error{background:#FEF2F2;border:1px solid #FECACA;color:var(--crimson)}
    .ec-count{display:inline-flex;align-items:center;padding:4px 9px;border-radius:999px;background:var(--brand-gold-light);color:var(--brand-navy);font-size:11px;font-weight:700}
    .ec-table-wrap{overflow-x:auto}
    .ec-table{width:100%;border-collapse:collapse}
    .ec-table th{padding:11px 16px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:11px;font-weight:700;color:var(--slate);text-transform:uppercase;letter-spacing:.05em;text-align:left;white-space:nowrap}
    .ec-table td{padding:13px 16px;border-bottom:1px solid var(--border);font-size:13px;color:var(--midnight);vertical-align:middle}
    .ec-table tbody tr:last-child td{border-bottom:0}
    .ec-table tbody tr:hover{background:#FCFDFE}
    .ec-empty{padding:44px 20px;text-align:center;color:var(--slate)}
    .ec-empty strong{display:block;color:var(--midnight);font-size:15px;margin-bottom:6px}
    .fee-grid { grid-template-columns:minmax(0,1fr) minmax(300px,380px); }
    .fee-grid > * { min-width:0; }
    .fee-grid .ec-card-head { background:#fff; }
    .fee-grid .ec-head-description { color:#465b75; font-size:12px; margin-top:3px; }
    .fee-grid .ec-table thead th { color:#183652; background:#e8eef7; }
    .fee-grid .ec-table-wrap { overflow-x:auto; }
    @media(max-width:980px) { .fee-grid { grid-template-columns:minmax(0,1fr); } }
    @media(max-width:640px) { .fee-grid .ec-card-head,.fee-grid .ec-card-body { padding-inline:14px; } }
</style>
@endpush
