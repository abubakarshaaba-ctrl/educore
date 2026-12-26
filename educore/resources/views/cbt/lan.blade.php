@extends('layouts.app')
@section('title', 'CBT — LAN Mode')
@section('page-title', 'CBT — LAN Mode')

@push('styles')
<style>
    .page-tabs { display:flex;gap:4px;background:white;border:1px solid var(--border);border-radius:10px;padding:4px;margin-bottom:20px;width:fit-content; }
    .page-tab { padding:7px 16px;border-radius:7px;font-size:13px;font-weight:500;color:var(--slate);text-decoration:none;transition:all 150ms; }
    .page-tab.active { background:var(--indigo);color:white; }
    .page-tab:hover:not(.active) { background:#F1F5F9; }
    .card { background:white;border:1px solid var(--border);border-radius:12px;box-shadow:0 1px 3px rgba(0,0,0,0.05);overflow:hidden;margin-bottom:20px; }
    .card-header { padding:14px 20px;border-bottom:1px solid var(--border); }
    .card-title { font-size:14px;font-weight:600;color:var(--midnight); }
    .card-body { padding:20px; }
    .alert-success { background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--emerald);margin-bottom:16px; }
    .alert-error { background:#FEF2F2;border:1px solid #FECACA;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--crimson);margin-bottom:16px; }
    .lan-steps { font-size:13px;color:var(--slate);line-height:1.8;margin-bottom:16px; }
    .lan-steps b { color:var(--midnight); }
    .form-control { width:100%;padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none; }
    .btn { display:inline-flex;align-items:center;gap:5px;padding:8px 14px;font-size:12px;font-weight:600;font-family:inherit;border-radius:7px;border:none;cursor:pointer;text-decoration:none;transition:background 150ms; }
    .btn-primary { background:var(--indigo);color:white; }
    .btn-primary:hover { background:#1D4ED8; }
    .btn-ghost { background:white;color:var(--midnight);border:1px solid var(--border); }
    .exam-row { display:flex;align-items:center;justify-content:space-between;border:1px solid var(--border);border-radius:10px;padding:14px 16px;margin-bottom:10px;flex-wrap:wrap;gap:10px; }
    .exam-row-title { font-size:13px;font-weight:700;color:var(--midnight); }
    .exam-row-meta { font-size:11px;color:var(--slate); }
    .pill { font-size:10px;font-weight:700;padding:3px 9px;border-radius:20px;background:#FEF9EC;color:var(--indigo);border:1px solid #F2C35B; }
    .pill-ok { background:#ECFDF5;color:var(--emerald);border-color:#A7F3D0; }
    .sync-status { font-size:11px;color:var(--slate-light);margin-left:8px; }
    .lan-release { display:inline-flex;align-items:center;gap:6px;margin-left:8px;padding:4px 9px;border-radius:999px;background:#ECFDF5;color:#047857;border:1px solid #A7F3D0;font-size:10px;font-weight:700;vertical-align:middle; }
    .lan-release::before { content:'✓'; }
    .sync-status.is-error { color:var(--crimson); }
    .sync-status.is-ok { color:var(--emerald); }
    .student-access-row { display:flex;align-items:center;gap:8px;flex-wrap:wrap; }
    .student-access-row .form-control { flex:1;min-width:240px;background:#fff; }
    @media (max-width: 680px) {
        .page-tabs { width:100%;overflow-x:auto; }
        .page-tab { white-space:nowrap; }
        .exam-row > div:last-child { width:100%;flex-wrap:wrap; }
        .sync-status { margin-left:0;width:100%; }
    }
</style>
@endpush

@section('content')
<div class="page-tabs">
    <a href="{{ route('cbt.banks') }}" class="page-tab">Question Banks</a>
    <a href="{{ route('cbt.exams') }}" class="page-tab">Exams</a>
    @if(auth()->user()->isSuperAdmin() || auth()->user()->isAdmin())
    <a href="{{ route('cbt.lan') }}" class="page-tab active">📡 LAN Mode</a>
    @endif
</div>

@if(session('success'))<div class="alert-success">{{ session('success') }}</div>@endif
@if($errors->any())<div class="alert-error">{{ $errors->first() }}</div>@endif

@if($studentAccessUrl)
<div class="card">
    <div class="card-header"><span class="card-title">Student examination access</span></div>
    <div class="card-body">
        <div class="student-access-row">
            <input id="student-access-url" class="form-control" type="text" value="{{ $studentAccessUrl }}" readonly aria-label="Student LAN access address">
            <button class="btn btn-primary" type="button" onclick="copyStudentAccessUrl(this)">Copy address</button>
        </div>
    </div>
</div>
@endif

<div class="card">
    <div class="card-header">
        <span class="card-title">LAN exam server</span>
        <span class="lan-release">Release {{ $lanRelease }}</span>
    </div>
    <div class="card-body">
        <div class="lan-steps">
            Use this when students must sit a CBT exam with <b>no internet</b> — e.g. a school hall
            with only local WiFi.
            <br><b>1. Before the exam (while online):</b> click "Export Package" on the exam below and
            download the file.
            <br><b>2. On the exam-day laptop</b> (running this exact EduCoreNG LAN release locally via XAMPP, offline):
            open this same LAN Mode page and upload that package under "Import Package". The exam,
            its questions, and the enrolled students load into the local database.
            <br><b>3. Students connect</b> to the dedicated exam network, open the student examination
            address shown above, and enter only their admission number. No password is required.
            <br><b>4. When the laptop regains internet</b>, click "Sync Now" (or just leave this page
            open — it retries quietly in the background) to push finished sessions back to the cloud and receive schedule, security and retake updates.
        </div>
    </div>
</div>

@if($lanInstallation)
<div class="card">
    <div class="card-header"><span class="card-title">Import package</span></div>
    <div class="card-body">
        <form method="POST" action="{{ route('cbt.lan.import') }}" enctype="multipart/form-data">
            @csrf
            <input type="file" name="package" accept="application/json" class="form-control" required style="margin-bottom:10px">
            <button type="submit" class="btn btn-primary">Import package</button>
        </form>
    </div>
</div>
@endif

<div class="card">
    <div class="card-header"><span class="card-title">Exam packages and synchronization</span></div>
    <div class="card-body">
        @forelse($exams as $exam)
        <div class="exam-row" id="exam-row-{{ $exam->id }}">
            <div>
                <div class="exam-row-title">{{ $exam->title }}</div>
                <div class="exam-row-meta">
                    {{ optional($exam->questionBank->subject ?? null)->name }} ·
                    {{ $exam->assignedClassNames() }}
                    @if($exam->lan_exported_at)
                        · exported {{ $exam->lan_exported_at->diffForHumans() }}
                    @endif
                    @if($pendingCounts[$exam->id] ?? 0)
                        <span class="pill">{{ $pendingCounts[$exam->id] }} pending sync</span>
                    @elseif($lanInstallation && $exam->lan_sync_token)
                        <span class="pill pill-ok">0 pending sync</span>
                    @endif
                </div>
            </div>
            <div style="display:flex;gap:8px;align-items:center">
                @if(!$lanInstallation)
                <a href="{{ route('cbt.lan.export', $exam) }}" class="btn btn-ghost">Export package</a>
                @elseif($exam->lan_sync_token)
                <button type="button" class="btn btn-primary" data-sync-url="{{ route('cbt.lan.sync', $exam, false) }}" data-exam-id="{{ $exam->id }}" onclick="syncExam(this)">Sync / refresh</button>
                <span class="sync-status" id="sync-status-{{ $exam->id }}"></span>
                @endif
            </div>
        </div>
        @empty
        <p style="font-size:13px;color:var(--slate)">No exams yet — create one under the Exams tab first.</p>
        @endforelse
    </div>
</div>

<script>
function copyStudentAccessUrl(button) {
    var input = document.getElementById('student-access-url');
    if (!input) return;
    if (!navigator.clipboard) {
        input.select();
        return;
    }
    navigator.clipboard.writeText(input.value).then(function() {
        button.textContent = 'Copied';
        setTimeout(function() { button.textContent = 'Copy address'; }, 1800);
    });
}

function syncExam(button) {
    if (button.disabled) return;
    button.disabled = true;
    var el = document.getElementById('sync-status-' + button.dataset.examId);
    el.classList.remove('is-error', 'is-ok');
    el.textContent = 'syncing…';
    fetch(button.dataset.syncUrl, {
        method: 'POST',
        headers: {
            'X-CSRF-TOKEN': document.querySelector('meta[name="csrf-token"]').content,
            'Accept': 'application/json',
        },
    })
    .then(function(r){ return r.json(); })
    .then(function(data){
        if (data.status === 'synced') { el.textContent = '✓ synced ' + data.count + ' just now'; el.classList.add('is-ok'); }
        else if (data.status === 'refreshed') { el.textContent = '✓ cloud settings refreshed'; el.classList.add('is-ok'); }
        else if (data.status === 'nothing_to_sync') { el.textContent = '✓ up to date'; el.classList.add('is-ok'); }
        else if (data.status === 'offline') { el.textContent = 'offline — retrying automatically'; el.classList.add('is-error'); }
        else if (data.status === 'partial') {
            el.textContent = data.rejected.map(item => 'Attempt ' + item.id + ': ' + item.reason).join(' ');
            el.classList.add('is-error');
        }
        else { el.textContent = data.message || data.status; el.classList.add('is-error'); }
    })
    .catch(function(){ el.textContent = 'Sync unavailable. Check the connection and sign-in.'; el.classList.add('is-error'); })
    .finally(function(){ button.disabled = false; });
}

// Quietly retry every 30s for any exam that has a sync token — this is what
// makes sync "automatic" once the LAN laptop regains internet.
document.addEventListener('DOMContentLoaded', function() {
    var buttons = document.querySelectorAll('[data-sync-url]');
    if (!buttons.length) return;
    setInterval(function() { buttons.forEach(syncExam); }, 30000);
});
</script>
@endsection
