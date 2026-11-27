@extends('layouts.app')
@section('title', 'CBT Question Banks')
@section('page-title', 'Question Banks')

@push('styles')
<style>
.cbt-shell{max-width:1320px;margin:0 auto}.page-tabs{display:flex;gap:4px;flex-wrap:wrap;margin-bottom:18px}.page-tab{padding:8px 16px;border-radius:8px;font-size:12px;font-weight:650;border:1px solid var(--border);background:white;color:var(--slate);text-decoration:none}.page-tab.active,.page-tab:hover{background:var(--indigo);border-color:var(--indigo);color:white}
.studio-head{position:relative;overflow:hidden;display:flex;align-items:center;justify-content:space-between;gap:24px;padding:24px 26px;margin-bottom:16px;border-radius:16px;background:linear-gradient(125deg,#071E45,#0B326B);color:white;box-shadow:0 14px 32px rgba(7,30,69,.13)}.studio-head:after{content:"";position:absolute;width:260px;height:260px;border-radius:50%;right:-80px;top:-140px;border:50px solid rgba(215,154,33,.12)}.studio-head>div{position:relative;z-index:1}.eyebrow{font-size:9px;font-weight:800;letter-spacing:.16em;text-transform:uppercase;color:#F2C35B;margin-bottom:7px}.studio-head h1{font-size:24px;line-height:1.15;margin:0 0 7px;color:white}.studio-head p{font-size:12px;line-height:1.55;color:rgba(255,255,255,.72);max-width:620px}.head-actions{position:relative;z-index:1;display:flex;gap:8px;flex-wrap:wrap;justify-content:flex-end}.head-action{display:inline-flex;align-items:center;gap:7px;padding:10px 14px;border-radius:9px;background:#F2B233;color:#071E45;text-decoration:none;font-size:12px;font-weight:800;white-space:nowrap}.head-action.secondary{background:rgba(255,255,255,.1);border:1px solid rgba(255,255,255,.25);color:#fff}
.metrics{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin-bottom:16px}.metric{background:white;border:1px solid var(--border);border-radius:12px;padding:14px 16px}.metric strong{display:block;font-size:20px;color:var(--midnight);line-height:1}.metric span{display:block;font-size:10px;color:var(--slate);margin-top:6px}.card{background:white;border:1px solid var(--border);border-radius:14px;box-shadow:0 2px 8px rgba(15,23,42,.04);overflow:hidden}.card-head{display:flex;align-items:center;justify-content:space-between;gap:14px;padding:15px 18px;border-bottom:1px solid var(--border)}.card-head h2{font-size:14px;color:var(--midnight);margin:0}.card-head span{font-size:10px;color:var(--slate)}.bank-list{padding:8px}.bank-row{display:grid;grid-template-columns:minmax(190px,1.4fr) .8fr .55fr auto;gap:14px;align-items:center;padding:14px 12px;border-bottom:1px solid #EEF2F7}.bank-row:last-child{border-bottom:0}.bank-main{min-width:0}.bank-main strong{display:block;font-size:13px;color:var(--midnight);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.bank-main span,.bank-cell span{display:block;font-size:10px;color:var(--slate);margin-top:4px}.bank-cell b{font-size:12px;color:var(--midnight)}.status{display:inline-flex!important;width:max-content;padding:3px 7px;border-radius:20px;background:#ECFDF5;color:#047857!important;font-size:9px!important;font-weight:750;margin-top:6px!important}.actions{display:flex;gap:6px;flex-wrap:wrap;justify-content:flex-end}.btn{display:inline-flex;align-items:center;justify-content:center;gap:5px;padding:7px 10px;font:650 11px inherit;border-radius:7px;border:1px solid var(--border);background:#fff;color:var(--midnight);text-decoration:none;cursor:pointer}.btn-primary{background:var(--indigo);border-color:var(--indigo);color:white}.btn-soft{background:#F8FAFC}.btn-danger{color:#B91C1C;background:#FEF2F2;border-color:#FECACA}.empty{text-align:center;padding:44px 20px}.empty-icon{width:58px;height:58px;margin:0 auto 12px;border-radius:18px;display:grid;place-items:center;background:#EEF4FC;color:#174F9E;font-size:25px}.empty strong{display:block;color:var(--midnight);font-size:14px}.empty p{font-size:11px;color:var(--slate);margin:5px 0 14px}.alert{border-radius:9px;padding:11px 14px;font-size:12px;margin-bottom:14px}.alert-success{background:#ECFDF5;border:1px solid #A7F3D0;color:#047857}.alert-error{background:#FEF2F2;border:1px solid #FECACA;color:#B91C1C}
@media(max-width:1100px){.bank-row{grid-template-columns:minmax(180px,1fr) .75fr .5fr auto}}@media(max-width:760px){.studio-head{align-items:flex-start;flex-direction:column}.head-actions{justify-content:flex-start}.metrics{grid-template-columns:1fr 1fr}.bank-row{grid-template-columns:1fr 1fr}.actions{grid-column:1/-1;justify-content:flex-start}.bank-cell:nth-child(3){text-align:right}}@media(max-width:480px){.metrics{grid-template-columns:1fr}.studio-head{padding:20px}.studio-head h1{font-size:20px}.bank-row{grid-template-columns:1fr}.bank-cell:nth-child(3){text-align:left}.actions{grid-column:auto}.head-actions{width:100%}.head-action{flex:1;justify-content:center}}

.cbt-shell .bank-filter {padding:14px 18px;background:#f8fafc;border-bottom:1px solid var(--border)}
.cbt-shell .bank-filter label {display:block;font-weight:700;font-size:13px;margin-bottom:6px}
.cbt-shell .bank-filter input {width:min(100%,420px);min-height:42px;padding:8px 12px;border:1px solid var(--border);border-radius:8px;background:white;font:inherit}
.cbt-shell #bank-search-count {margin:6px 0 0;color:var(--slate);font-size:12px}
.cbt-shell .bank-filter[hidden],.cbt-shell .bank-row[hidden] {display:none}
.cbt-shell .bank-list {padding:0}
.cbt-shell .bank-row {grid-template-columns:minmax(0,1.5fr) minmax(55px,.5fr) minmax(55px,.5fr) minmax(110px,.65fr);align-items:start;padding:16px 18px}
.cbt-shell .bank-main strong {white-space:normal;overflow-wrap:anywhere;font-size:14px}
.cbt-shell .bank-cell span,.cbt-shell .bank-main span {font-size:12px}
.cbt-shell .bank-menu summary {cursor:pointer;min-height:40px;padding:10px 12px;border:1px solid var(--border);border-radius:8px;background:white;font-size:12px;font-weight:700;color:var(--indigo)}
.cbt-shell .bank-menu-links {display:grid;gap:5px;margin-top:5px}
.cbt-shell .btn {font:inherit;font-size:12px;font-weight:650;min-height:40px}
.cbt-shell .bank-menu-links form .btn {width:100%}
@media(max-width:900px) {
    .cbt-shell .bank-row {grid-template-columns:repeat(2,minmax(0,1fr))}
    .cbt-shell .bank-main,.cbt-shell .actions {grid-column:1/-1}
    .cbt-shell .actions {justify-content:flex-start;align-items:flex-start}
    .cbt-shell .bank-cell:nth-child(3) {text-align:left}
}
@media(max-width:480px) {
    .cbt-shell .metrics {grid-template-columns:repeat(3,minmax(0,1fr))}
    .cbt-shell .metric {padding:12px 9px}
    .cbt-shell .metric span {line-height:1.4}
}
</style>
@endpush

@section('content')
<div class="cbt-shell">
    <nav class="page-tabs" aria-label="CBT workspace">
        <a href="{{ route('cbt.banks') }}" class="page-tab active" aria-current="page">Question Banks</a>
        <a href="{{ route('cbt.exams') }}" class="page-tab">Exams & Sections</a>
        @if(auth()->user()->isSuperAdmin() || auth()->user()->isAdmin())<a href="{{ route('cbt.retakes') }}" class="page-tab">Retake Control</a><a href="{{ route('cbt.lan') }}" class="page-tab">LAN Mode</a>@endif
    </nav>

    <section class="studio-head">
        <div><h1>Question Bank Workspace</h1><p>Find reusable questions by subject or class, or create a bank for your next exam.</p></div>
        <div class="head-actions"><a class="head-action" href="{{ route('cbt.banks.create') }}">New question bank</a><a class="head-action secondary" href="{{ route('cbt.exams') }}">View exams</a></div>
    </section>

    @if(session('success'))<div class="alert alert-success">{{ session('success') }}</div>@endif
    @if($errors->any())<div class="alert alert-error">{{ $errors->first() }}</div>@endif

    <div class="metrics">
        <div class="metric"><strong>{{ $banks->count() }}</strong><span>Question banks</span></div>
        <div class="metric"><strong>{{ $banks->sum('questions_count') }}</strong><span>Reusable questions</span></div>
        <div class="metric"><strong>{{ $banks->sum('exams_count') }}</strong><span>Linked examinations</span></div>
    </div>

    <section class="card">
            <div class="card-head"><div><h2>All banks</h2></div></div>
        @if($banks->isNotEmpty())
            <div class="bank-filter" hidden>
                <label for="bank-search">Find a bank</label>
                <input type="search" id="bank-search" placeholder="Search name, subject or class">
                <p id="bank-search-count" role="status"></p>
            </div>
        @endif
        @forelse($banks as $bank)
            @if($loop->first)<div class="bank-list">@endif
                <article class="bank-row">
                    <div class="bank-main"><strong>{{ $bank->name }}</strong><span>{{ $bank->subject->name }} · {{ $bank->classLevel->name }}</span></div>
                    <div class="bank-cell"><b>{{ $bank->questions_count }}</b><span>Questions</span></div>
                    <div class="bank-cell"><b>{{ $bank->exams_count }}</b><span>Exams</span></div>
                    <div class="actions">
                        <details class="bank-menu">
                            <summary>Actions</summary>
                            <div class="bank-menu-links">
                                <a href="{{ route('cbt.questions', $bank) }}" class="btn btn-primary">Open questions</a>
                        <a href="{{ route('cbt.bulk-upload', $bank) }}" class="btn btn-soft">Import</a>
                        <a href="{{ route('cbt.exams', ['bank' => $bank->id]) }}" class="btn btn-soft">Use in exam</a>
                        <a href="{{ route('cbt.banks.edit', $bank) }}" class="btn btn-soft">Edit</a>
                        <form method="POST" action="{{ route('cbt.banks.destroy', $bank) }}" onsubmit="return confirm('Delete this bank, its questions and linked examinations? This cannot be undone.')">@csrf @method('DELETE')<button class="btn btn-danger">Delete</button></form>
                            </div>
                        </details>
                    </div>
                </article>
            @if($loop->last)</div>@endif
            @empty
                <div class="empty"><div class="empty-icon">＋</div><strong>No question banks yet</strong><p>Create a subject bank to begin building questions.</p><a href="{{ route('cbt.banks.create') }}" class="btn btn-primary">New question bank</a></div>
            @endforelse
            <p class="empty" id="bank-no-match" hidden>No banks match your search.</p>
    </section>
</div>
@endsection

@push('scripts')
<script>
    (() => {
        const search = document.getElementById('bank-search');
        if (!search) return;

        const rows = [...document.querySelectorAll('.bank-row')];
        const count = document.getElementById('bank-search-count');
        const empty = document.getElementById('bank-no-match');
        const filter = () => {
            const terms = search.value.trim().toLowerCase().split(/\s+/);
            let visible = 0;
            rows.forEach(row => {
                const text = row.querySelector('.bank-main').textContent.toLowerCase();
                row.hidden = !terms.every(term => text.includes(term));
                visible += Number(!row.hidden);
            });
            count.textContent = visible + (visible === 1 ? ' bank' : ' banks');
            empty.hidden = visible !== 0;
        };
        search.closest('.bank-filter').hidden = false;
        search.addEventListener('input', filter);
        filter();
    })();
</script>
@endpush
