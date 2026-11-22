@extends('layouts.app')
@section('title','Applicant Documents')
@section('page-title','Applicant Documents')

@push('styles')
<style>
.doc-card{display:flex;align-items:center;justify-content:space-between;padding:14px 18px;border:1px solid var(--border);border-radius:12px;margin-bottom:12px;background:white;transition:box-shadow 150ms;gap:12px;flex-wrap:wrap}
.doc-card:hover{box-shadow:0 4px 12px rgba(0,0,0,0.07)}
.doc-icon{font-size:32px;width:48px;text-align:center;flex-shrink:0}
.doc-info{flex:1;min-width:0;margin:0 8px}
.doc-type{font-size:13px;font-weight:700;color:var(--midnight)}
.doc-name{font-size:11px;color:var(--slate-light);margin-top:2px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.doc-note{font-size:11px;color:var(--slate-light);margin-top:4px;font-style:italic}
.doc-actions{display:flex;gap:8px;flex-shrink:0;align-items:center;flex-wrap:wrap}
.badge{display:inline-flex;align-items:center;gap:4px;padding:4px 10px;border-radius:20px;font-size:11px;font-weight:700}
.badge-pending{background:#FEF3C7;color:#92400E}
.badge-verified{background:#D1FAE5;color:#065F46}
.badge-rejected{background:#FEE2E2;color:#991B1B}
.btn{display:inline-flex;align-items:center;gap:5px;padding:7px 14px;font-size:12px;font-weight:600;font-family:inherit;border:none;border-radius:8px;cursor:pointer;text-decoration:none;transition:all 150ms}
.btn-view{background:#EFF6FF;color:var(--indigo)}
.btn-view:hover{background:#DBEAFE}
.btn-download{background:#059669;color:white}
.btn-download:hover{background:#047857}
.btn-verify{background:#10B981;color:white}
.btn-verify:hover{background:#059669}
.btn-reject{background:#EF4444;color:white}
.btn-reject:hover{background:#DC2626}
.btn-reset{background:#F1F5F9;color:var(--slate)}
.btn-reset:hover{background:#E2E8F0}


.doc-card {display:grid;grid-template-columns:auto minmax(0,1fr) auto;align-items:start}
.doc-name {white-space:normal;overflow-wrap:anywhere}
.doc-review {display:grid;gap:8px;justify-items:start}
.doc-review summary {cursor:pointer;font-weight:700;color:var(--indigo);padding:9px 12px;border:1px solid var(--border);border-radius:7px}
.doc-actions {margin-top:8px}
.doc-actions .btn {min-height:40px}
.doc-dialog {border:1px solid var(--border);border-radius:12px;padding:20px;width:min(420px,calc(100% - 32px));color:var(--midnight)}
.doc-dialog::backdrop {background:#0f172a88}
.doc-dialog textarea {box-sizing:border-box;width:100%;margin-block:8px;padding:10px;border:1px solid var(--border);border-radius:6px;font:inherit;resize:vertical}
.doc-dialog-actions {display:flex;flex-wrap:wrap;justify-content:flex-end;gap:8px}
.doc-errors {border:1px solid #fecaca;border-radius:8px;padding:12px 30px;background:#fef2f2;color:#991b1b}
@media(max-width:680px) {
    .doc-card {grid-template-columns:auto minmax(0,1fr);padding:12px}
    .doc-review {grid-column:1/-1}
    .doc-icon {width:30px;font-size:22px}
}
</style>
@endpush

@section('content')
<a href="{{ route('recruitment.show', $applicant->job_posting_id) }}"
   style="font-size:13px;color:var(--indigo);text-decoration:none;display:inline-flex;align-items:center;gap:4px;margin-bottom:16px">
    ← Back to Posting
</a>

@if(session('success'))
<div style="background:#D1FAE5;color:#065F46;border:1px solid #A7F3D0;border-radius:10px;padding:12px 16px;margin-bottom:16px;font-size:13px;font-weight:600">
    ✓ {{ session('success') }}
</div>
@endif
@if($errors->any())
    <ul class="doc-errors" role="alert">@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
@endif

<div style="background:white;border:1px solid var(--border);border-radius:14px;overflow:hidden">
    <div style="padding:14px 20px;border-bottom:1px solid var(--border);background:#F8FAFC;display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px">
        <div>
            <div style="font-size:14px;font-weight:700;color:var(--midnight)">
                Documents — {{ $applicant->name }}
            </div>
            <div style="font-size:12px;color:var(--slate-light);margin-top:2px">{{ $applicant->jobPosting->title }}</div>
        </div>
        <div style="display:flex;gap:8px;align-items:center">
            @php
                $verified = $docs->where('verification_status','verified')->count();
                $rejected = $docs->where('verification_status','rejected')->count();
                $pending  = $docs->where('verification_status','pending')->count();
            @endphp
            <span class="badge badge-verified">✓ {{ $verified }} verified</span>
            @if($rejected)<span class="badge badge-rejected">✗ {{ $rejected }} rejected</span>@endif
            @if($pending)<span class="badge badge-pending">⏳ {{ $pending }} pending</span>@endif
        </div>
    </div>

    <div style="padding:20px">
        @forelse($docs as $doc)
        @php
            $ext = strtolower(pathinfo($doc->original_name ?? $doc->file_path, PATHINFO_EXTENSION));
            $icon = match($ext) {
                'pdf'  => '📄',
                'jpg','jpeg','png','gif','webp' => '🖼️',
                'doc','docx' => '📝',
                default => '📎'
            };
            $badgeClass = match($doc->verification_status) {
                'verified' => 'badge-verified',
                'rejected' => 'badge-rejected',
                default    => 'badge-pending',
            };
            $badgeIcon = match($doc->verification_status) {
                'verified' => '✓',
                'rejected' => '✗',
                default    => '⏳',
            };
        @endphp
        <div class="doc-card">
            <div class="doc-icon" aria-hidden="true">{{ $icon }}</div>
            <div class="doc-info">
                <div class="doc-type">{{ ucwords(str_replace('_',' ', $doc->document_type)) }}</div>
                <div class="doc-name">{{ $doc->original_name ?? basename($doc->file_path) }}</div>
                @if($doc->verification_note)
                <div class="doc-note">Note: {{ $doc->verification_note }}</div>
                @endif
                @if($doc->verified_at && $doc->verifiedBy)
                <div class="doc-note">
                    {{ ucfirst($doc->verification_status) }} by {{ $doc->verifiedBy->name }} on {{ $doc->verified_at->format('M d, Y') }}
                </div>
                @endif
            </div>
            <div class="doc-review">
                <span class="badge {{ $badgeClass }}">{{ $badgeIcon }} {{ ucfirst($doc->verification_status) }}</span>
                <details>
                    <summary>Actions</summary>
                    <div class="doc-actions">

                <a href="{{ asset('storage/' . $doc->file_path) }}" target="_blank" rel="noopener" class="btn btn-view">
                    👁 View
                </a>
                <a href="{{ route('recruitment.applicants.documents.download', [$applicant, $doc]) }}" class="btn btn-download">
                    ⬇ Download
                </a>

                @if(!$doc->isVerified())
                <button type="button" class="btn btn-verify"
                    onclick="openVerifyModal('verified', '{{ route('recruitment.applicants.documents.verify', [$applicant, $doc]) }}')">
                    ✓ Verify
                </button>
                @endif

                @if(!$doc->isRejected())
                <button type="button" class="btn btn-reject"
                    onclick="openVerifyModal('rejected', '{{ route('recruitment.applicants.documents.verify', [$applicant, $doc]) }}')">
                    ✗ Reject
                </button>
                @endif

                @if(!$doc->isPending())
                <form method="POST" action="{{ route('recruitment.applicants.documents.verify', [$applicant, $doc]) }}" style="display:inline">
                    @csrf
                    <input type="hidden" name="action" value="pending">
                    <button type="submit" class="btn btn-reset">↺ Reset</button>
                </form>
                @endif
                    </div>
                </details>
            </div>
        </div>
        @empty
        <div style="text-align:center;padding:60px 20px;color:var(--slate-light)">
            <div style="font-size:48px;margin-bottom:12px">📂</div>
            <div style="font-size:14px;font-weight:600">No documents uploaded</div>
            <div style="font-size:12px;margin-top:4px">This applicant has no attached files.</div>
        </div>
        @endforelse
    </div>
</div>

<dialog class="doc-dialog" id="verifyModal" aria-labelledby="modalTitle">
    <form method="POST" id="verifyForm">
        @csrf
        <input type="hidden" name="action" id="formAction">
        <h2 id="modalTitle"></h2>
        <label for="modalNote">Note (optional)</label>
        <textarea id="modalNote" name="note" rows="3" maxlength="500"></textarea>
        <div class="doc-dialog-actions">
            <button type="button" class="btn btn-reset" onclick="this.closest('dialog').close()">Cancel</button>
            <button type="submit" class="btn" id="modalSubmit"></button>
        </div>
    </form>
</dialog>
@endsection

@push('scripts')
<script>
function openVerifyModal(action, url) {
    const dialog = document.getElementById('verifyModal');
    const verifying = action === 'verified';
    document.getElementById('verifyForm').action = url;
    document.getElementById('formAction').value = action;
    document.getElementById('modalTitle').textContent = verifying ? 'Verify document' : 'Reject document';
    document.getElementById('modalNote').value = '';
    const submit = document.getElementById('modalSubmit');
    submit.textContent = verifying ? 'Confirm verification' : 'Confirm rejection';
    submit.className = verifying ? 'btn btn-verify' : 'btn btn-reject';
    dialog.showModal();
}
</script>
@endpush
