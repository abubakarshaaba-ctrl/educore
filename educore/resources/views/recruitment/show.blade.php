@extends('layouts.app')
@section('title', $posting->title)
@section('page-title', $posting->title)
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.cb{padding:18px}
.fr{display:grid;grid-template-columns:1fr 1fr;gap:12px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%}
.fc:focus{border-color:var(--indigo);background:white}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;border-radius:8px;border:none;cursor:pointer;font-family:inherit}
.btn-p{background:var(--indigo);color:white}
table{width:100%;border-collapse:collapse;font-size:13px}
th{padding:9px 14px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:#94A3B8;text-align:left}
td{padding:10px 14px;border-bottom:1px solid var(--border);vertical-align:top}
tr:last-child td{border:none}
select.inline{padding:5px 8px;font-size:11px;border:1px solid var(--border);border-radius:6px}
.back{font-size:13px;color:var(--indigo);text-decoration:none;display:inline-flex;align-items:center;gap:4px;margin-bottom:14px}
.mini{font-size:11px;color:#94A3B8}
details summary{cursor:pointer;color:var(--indigo);font-size:11px;font-weight:600;margin-top:6px}
@media(max-width:600px){.fr{grid-template-columns:1fr}}

.applicant-register {overflow-x:auto}
.page-content .applicant-register th,.page-content .applicant-register td {text-align:start;overflow-wrap:anywhere}
.page-content .applicant-register thead th {background:#eef2f7;color:#334155}
.applicant-messages {min-width:190px}
.applicant-register summary {cursor:pointer;font-weight:700;color:var(--indigo);padding-block:7px}
.applicant-register :is(select,input,textarea) {min-width:0;max-width:100%;box-sizing:border-box}
@media(max-width:1100px) {
    .page-content .applicant-register table,.applicant-register tbody {display:block;min-width:0}
    .applicant-register thead {position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
    .page-content .applicant-register tbody tr {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;padding:14px;height:auto!important;min-height:0!important;border-bottom:1px solid var(--border)}
    .page-content .applicant-register tbody td {display:block;min-width:0;padding:0;border:0;white-space:normal}
    .applicant-register td:first-child,.applicant-register td:last-child {grid-column:1/-1}
    .applicant-register td[data-label]:not(:first-child)::before {display:block;content:attr(data-label);margin-bottom:4px;color:var(--slate);font-size:11px;font-weight:700}
}

.recruitment-feedback {margin:0 0 14px;padding:12px 14px;border:1px solid #a7f3d0;border-radius:8px;background:#ecfdf5;color:#065f46;overflow-wrap:anywhere}
.recruitment-feedback.is-error {border-color:#fecaca;background:#fef2f2;color:#991b1b}
.recruitment-feedback ul {margin:6px 0 0;padding-inline-start:20px}

.page-content form .fg {min-width:0}
.page-content form .fc {max-width:100%;min-width:0;box-sizing:border-box}
</style>
@endpush
@section('content')
@if(session('success'))<p class="recruitment-feedback" role="status">{{ session('success') }}</p>@endif
@if($errors->any())
    <div class="recruitment-feedback is-error" role="alert">
        <strong>Review the following fields</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif
<a href="{{ route('recruitment.index') }}" class="back">← All Postings</a>

<div class="card">
    <div class="ch">Add Applicant</div>
    <div class="cb">
        <form method="POST" action="{{ route('recruitment.applicants.store', $posting) }}" enctype="multipart/form-data">
            @csrf
            <div class="fr">
                <div class="fg"><label class="fl" for="applicant-name">Name *</label><input type="text" name="name" id="applicant-name" class="fc" required value="{{ old('name') }}"></div>
                <div class="fg"><label class="fl" for="applicant-email">Email</label><input type="email" name="email" id="applicant-email" class="fc" value="{{ old('email') }}"></div>
                <div class="fg"><label class="fl" for="applicant-phone">Phone</label><input type="text" name="phone" id="applicant-phone" class="fc" value="{{ old('phone') }}"></div>
                <div class="fg"><label class="fl" for="applicant-resume">Resume (PDF/DOC)</label><input type="file" name="resume" id="applicant-resume" class="fc"></div>
            </div>
            <div class="fg"><label class="fl" for="applicant-certificates">Certificates (PDF/image, multiple allowed)</label><input type="file" name="certificates[]" id="applicant-certificates" class="fc" multiple></div>
            <div class="fg"><label class="fl" for="applicant-cover_letter">Cover Letter</label><textarea name="cover_letter" id="applicant-cover_letter" class="fc" rows="2">{{ old('cover_letter') }}</textarea></div>
            <button type="submit" class="btn btn-p">Add Applicant</button>
        </form>
    </div>
</div>

<div class="card">
    <div class="ch">Applicants ({{ $applicants->total() }})</div>
    <div class="applicant-register"><table role="table">
        <thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Name</th><th scope="col" role="columnheader">Contact</th><th scope="col" role="columnheader">Status</th><th scope="col" role="columnheader">Documents</th><th scope="col" role="columnheader">Interviews</th><th scope="col" role="columnheader">Schedule Interview</th><th scope="col" role="columnheader">Offer Letter</th><th scope="col" role="columnheader">Messages</th></tr></thead>
        <tbody role="rowgroup">
        @forelse($applicants as $a)
        <tr role="row">
            <td role="cell" data-label="Applicant">
                <div style="font-weight:600">{{ $a->name }}</div>
                @if($a->resume_path)<a href="{{ asset('storage/' . $a->resume_path) }}" target="_blank" class="mini">📄 Resume</a>@endif
            </td>
            <td role="cell" data-label="Contact" class="mini">{{ $a->email }}<br>{{ $a->phone }}</td>
            <td role="cell" data-label="Status">
                <form method="POST" action="{{ route('recruitment.applicants.status', $a) }}">
                    @csrf @method('PATCH')
                    <select name="status" aria-label="Application status" class="inline" onchange="this.form.submit()">
                        @foreach(['applied','shortlisted','interview_scheduled','interviewed','offered','hired','rejected'] as $st)
                        <option value="{{ $st }}" {{ $a->status === $st ? 'selected' : '' }}>{{ ucwords(str_replace('_',' ',$st)) }}</option>
                        @endforeach
                    </select>
                </form>
            </td>
            <td role="cell" data-label="Documents" class="mini">
                <a href="{{ route('recruitment.applicants.documents', $a) }}" style="color:var(--indigo);text-decoration:none">
                    📂 {{ $a->documents_count ?? $a->documents()->count() }} doc{{ ($a->documents_count ?? $a->documents()->count()) === 1 ? '' : 's' }}
                </a>
            </td>
            <td role="cell" data-label="Interviews" class="mini">
                @forelse($a->interviews as $iv)
                    {{ $iv->interview_at->format('d M Y, h:ia') }} — {{ ucfirst($iv->outcome) }}<br>
                @empty
                    None scheduled
                @endforelse
            </td>
            <td role="cell" data-label="Schedule interview">
                <details>
                    <summary>Schedule</summary>
                    <form method="POST" action="{{ route('recruitment.applicants.interview', $a) }}" style="margin-top:6px">
                        @csrf
                        <input type="datetime-local" name="interview_at" aria-label="Interview date and time" class="fc" style="margin-bottom:6px" required>
                        <button type="submit" class="btn" style="background:#F1F5F9;color:#475569;padding:5px 10px;font-size:11px">Set</button>
                    </form>
                </details>
            </td>
            <td role="cell" data-label="Offer letter" class="mini">
                @if($a->offer_letter_sent)
                    <div style="margin-bottom:4px">✓ Sent {{ $a->offer_sent_at?->format('d M Y') }}</div>
                @endif
                <form method="POST" action="{{ route('recruitment.applicants.offer', $a) }}" style="margin-bottom:4px" onsubmit="return confirm('Send the offer letter to this applicant?')">
                    @csrf
                    <button type="submit" class="btn" style="background:#EEF2FF;color:var(--indigo);padding:5px 10px;font-size:11px">
                        {{ $a->offer_letter_sent ? 'Resend' : 'Send Offer' }}
                    </button>
                </form>
                <a href="{{ route('recruitment.applicants.offer.download', $a) }}" class="mini" style="color:var(--indigo)">⬇ Download PDF</a>
            </td>
            <td role="cell" data-label="Messages" class="applicant-messages">
                <details>
                    <summary>{{ $a->messages->count() }} message{{ $a->messages->count() === 1 ? '' : 's' }}</summary>
                    <div style="margin-top:8px;display:flex;flex-direction:column;gap:6px;max-height:180px;overflow-y:auto">
                        @forelse($a->messages as $m)
                            <div style="font-size:11px;padding:6px 8px;border-radius:6px;background:{{ $m->sender_type === 'school' ? '#EEF2FF' : '#F1F5F9' }}">
                                <strong>{{ $m->sender_type === 'school' ? 'You' : $a->name }}:</strong> {{ $m->body }}
                                <div class="mini">{{ $m->created_at->format('d M, h:ia') }}</div>
                            </div>
                        @empty
                            <div class="mini">No messages yet.</div>
                        @endforelse
                    </div>
                    <form method="POST" action="{{ route('recruitment.applicants.message', $a) }}" style="margin-top:6px">
                        @csrf
                        <textarea name="body" aria-label="Message applicant" class="fc" rows="2" placeholder="Message applicant..." required></textarea>
                        <button type="submit" class="btn" style="background:#F1F5F9;color:#475569;padding:5px 10px;font-size:11px;margin-top:4px">Send</button>
                    </form>
                </details>
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="8" style="text-align:center;padding:30px;color:#94A3B8">No applicants yet.</td></tr>
        @endforelse
        </tbody>
    </table></div>
    <div style="padding:14px">{{ $applicants->links() }}</div>
</div>
@endsection