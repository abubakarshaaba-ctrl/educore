@extends('layouts.admissions')
@section('title','Application Details')
@section('page-title','Admissions')
@push('styles')
<style>
.admission-review-grid{display:grid;grid-template-columns:minmax(260px,300px) minmax(0,1fr);gap:16px;align-items:start}.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:14px;min-width:0}.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}.cb{padding:18px}.info-row{display:flex;justify-content:space-between;align-items:flex-start;gap:14px;padding:8px 0;border-bottom:1px solid var(--border);font-size:13px}.info-row:last-child{border-bottom:none}.ik{color:var(--slate);font-size:12px;flex:0 0 auto}.iv{font-weight:600;color:var(--midnight);text-align:right;min-width:0;overflow-wrap:anywhere}.status-big{display:inline-flex;font-size:13px;font-weight:700;padding:6px 16px;border-radius:20px;margin-bottom:14px}.s-pending{background:#FFFBEB;color:#92400E}.s-admitted{background:#ECFDF5;color:#065F46}.s-shortlisted{background:#EFF6FF;color:#1E40AF}.s-rejected{background:#FEF2F2;color:#991B1B}.s-withdrawn{background:#F1F5F9;color:var(--slate)}.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%;max-width:100%}.fc:focus{border-color:var(--indigo);background:white}.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 16px;font-size:13px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;transition:all 150ms;width:100%;justify-content:center;text-decoration:none;min-height:40px;white-space:normal;text-align:center}.btn-p{background:var(--indigo);color:white}.btn-g{background:var(--emerald);color:white}.btn-r{background:#FEF2F2;color:var(--crimson);border:1px solid #FECACA}.btn-ghost{background:white;border:1px solid var(--border);color:var(--midnight)}.enrolled-notice{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:10px;padding:14px 16px;font-size:13px;color:#065F46;margin-bottom:14px;line-height:1.5;overflow-wrap:anywhere}.back{font-size:13px;color:var(--indigo);text-decoration:none;display:inline-flex;align-items:center;gap:4px;margin-bottom:16px}.alert-s{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--emerald);margin-bottom:14px}
@media(max-width:900px){.admission-review-grid{grid-template-columns:1fr}.admission-review-grid>div{min-width:0}}
@media(max-width:640px){.cb{padding:14px}.ch{padding:11px 14px}.info-row{gap:10px}.ik{font-size:11px}.iv{font-size:11px;max-width:62%}.status-big{font-size:11px;padding:5px 12px}.enrolled-notice{padding:12px;font-size:12px}.btn{font-size:12px;padding:9px 12px}}
@media(max-width:380px){.info-row{flex-direction:column;gap:3px}.iv{text-align:left;max-width:100%}}

.admission-review {width:100%;min-width:0;max-width:100%}
.admission-review-grid > div,.review-header > div {min-width:0}
.review-header {display:flex;justify-content:space-between;align-items:center;gap:14px;margin:0 0 18px;padding:18px;background:#fff;border:1px solid var(--border);border-radius:12px}
.review-header h1 {margin:3px 0 8px;font:700 clamp(22px,4vw,32px)/1.1 Georgia,serif;color:var(--midnight);overflow-wrap:anywhere}
.review-header .status-big {margin:0}
.review-header .btn {width:auto;max-width:100%}
.review-id {margin:0;color:var(--slate);font-size:12px;overflow-wrap:anywhere}
.review-heading {margin:0}
.review-errors {padding:10px 16px;margin-bottom:14px;border:1px solid #fecaca;border-radius:8px;background:#fef2f2;color:#991b1b}
.review-errors ul {padding-inline-start:20px}
@media(max-width:900px) {.review-workflow {order:-1}}
@media(max-width:550px) {.review-header {align-items:stretch;flex-direction:column;padding:14px}}
</style>
@endpush
@section('admissions-content')
<div class="admission-review">
@if($admission->transfer_reference)
<section class="card" style="margin-bottom:16px">
    <div class="ch"><h2>Application fee transfer</h2></div>
    <div class="cb">
    <p><strong>Reference</strong> {{ $admission->transfer_reference }}</p>
    @if($transferBank)<p><strong>School account</strong> {{ $transferBank->bank_name }} · {{ $transferBank->account_number }}</p>@endif
    <p><strong>Expected amount</strong> ₦{{ number_format($admission->application_fee_due, 2) }}</p>
    @if($admission->payment_status === 'pending' && auth()->user()->isAdmin())
        <form method="POST" action="{{ route('admissions.transfer.verify', $admission) }}" style="display:grid;gap:10px;margin-top:10px">
            @csrf
            <label for="verified-transfer-amount">Amount received (₦)</label>
            <input id="verified-transfer-amount" class="fc" type="number" name="amount" min="0.01" step="0.01" required>
            <label><input type="checkbox" name="bank_checked" value="1" required> I matched this reference and amount to the school’s bank statement.</label>
            <button class="btn btn-primary" type="submit">Verify bank transfer</button>
        </form>
    @elseif($admission->payment_status === 'paid')
        <p>Verified bank transfer</p>
    @endif
    </div>
</section>
@endif

@if(session('success'))<div class="alert-s" role="status">{{ session('success') }}</div>@endif
<a href="{{ route('admissions.index') }}" class="back">← Back to Admissions</a>

@if($admission->enrolled_as_student_id)
<div class="enrolled-notice">✅ This applicant has been enrolled as a student. <a href="{{ route('students.show',$admission->enrolled_as_student_id) }}" style="font-weight:700;color:inherit">View student record →</a></div>
@endif

<div class="review-header">
    <div>
        <p class="review-id">{{ $admission->application_number }}</p>
        <h1>{{ $admission->first_name }} {{ $admission->last_name }}</h1>
        <span class="status-big s-{{ $admission->status }}">{{ ucfirst($admission->status) }}</span>
    </div>
    <a href="{{ route('admissions.documents', $admission) }}" class="btn btn-ghost">Review submitted documents</a>
</div>

@if($errors->any())
    <div class="review-errors" role="alert">
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif

<div class="admission-review-grid">
  <div>
    <div class="card">
      <h2 class="ch review-heading">Applicant details</h2>
      <div style="padding:12px 16px">
        <div class="info-row"><span class="ik">Applied</span><span class="iv">{{ \Carbon\Carbon::parse($admission->application_date)->format('d M Y') }}</span></div>
        <div class="info-row"><span class="ik">DOB</span><span class="iv">{{ \Carbon\Carbon::parse($admission->date_of_birth)->format('d M Y') }}</span></div>
        <div class="info-row"><span class="ik">Gender</span><span class="iv">{{ ucfirst($admission->gender) }}</span></div>
        <div class="info-row"><span class="ik">Religion</span><span class="iv">{{ $admission->religion ?? '—' }}</span></div>
        <div class="info-row"><span class="ik">State</span><span class="iv">{{ $admission->state_of_origin ?? '—' }}</span></div>
        <div class="info-row"><span class="ik">LGA</span><span class="iv">{{ $admission->lga_of_origin ?? '—' }}</span></div>
        <div class="info-row"><span class="ik">Beginner</span><span class="iv">{{ $admission->is_beginner ? 'Yes' : 'No' }}</span></div>
        <div class="info-row"><span class="ik">For Class</span><span class="iv">{{ optional($admission->applyingForClassLevel)->name ?? '—' }}</span></div>
        <div class="info-row"><span class="ik">Prev School</span><span class="iv">{{ $admission->previous_school ?? '—' }}</span></div>
      </div>
    </div>

    <div class="card"><div class="ch">Guardian</div><div style="padding:12px 16px">
        <div class="info-row"><span class="ik">Name</span><span class="iv">{{ $admission->guardian_name }}</span></div>
        <div class="info-row"><span class="ik">Phone</span><span class="iv">{{ $admission->guardian_phone }}</span></div>
        <div class="info-row"><span class="ik">Email</span><span class="iv">{{ $admission->guardian_email ?? '—' }}</span></div>
        <div class="info-row"><span class="ik">Relationship</span><span class="iv">{{ ucfirst($admission->guardian_relationship) }}</span></div>
        <div class="info-row"><span class="ik">Occupation</span><span class="iv">{{ $admission->guardian_occupation ?? '—' }}</span></div>
    </div></div>
  </div>

  <div class="review-workflow">

    @if($admission->status !== 'admitted')
    <div class="card"><h2 class="ch review-heading">Application decision</h2><div class="cb">
        <form method="POST" action="{{ route('admissions.status',$admission) }}">@csrf @method('PATCH')
          <div class="fg"><label class="fl" for="review-status">New status</label><select id="review-status" name="status" class="fc">@foreach(['pending','shortlisted','admitted','rejected','withdrawn'] as $s)<option value="{{ $s }}" {{ old('status', $admission->status) === $s ? 'selected' : '' }}>{{ ucfirst($s) }}</option>@endforeach</select></div>
          @if($admission->status !== 'admitted')<div class="fg"><label class="fl" for="review-class">Class arm on admission</label><select id="review-class" name="class_arm_id" class="fc"><option value="">— Assign later —</option>@foreach($classArms as $arm)<option value="{{ $arm->id }}" @selected((string) old('class_arm_id') === (string) $arm->id)>{{ $arm->classLevel->name }} {{ $arm->name }}</option>@endforeach</select></div>@endif
          <div class="fg"><label class="fl" for="review-notes">Notes or decision reason</label><textarea id="review-notes" name="notes" class="fc" rows="3" placeholder="Optional reason for this decision">{{ old('notes', $admission->notes) }}</textarea></div>
          <button type="submit" class="btn btn-p">Update Status</button>
        </form>
    </div></div>
    @endif

    @if($admission->notes)<div class="card"><h2 class="ch review-heading">Notes</h2><div class="cb" style="overflow-wrap:anywhere">{{ $admission->notes }}</div></div>@endif

    @if($admission->status === 'admitted')
    <div class="card"><div class="ch">Admission Offer Letter</div><div class="cb" style="display:flex;flex-direction:column;gap:8px">
        @if($admission->offer_letter_sent)<div style="font-size:12px;color:var(--slate)">✓ Offer sent {{ $admission->offer_sent_at?->format('d M Y, h:ia') }}</div>@endif
        <form method="POST" action="{{ route('admissions.offer',$admission) }}">@csrf<button type="submit" class="btn btn-p">{{ $admission->offer_letter_sent ? 'Resend Offer Letter' : 'Send Offer Letter' }}</button></form>
        <a href="{{ route('admissions.offer.download',$admission) }}" class="btn btn-ghost">⬇ Download Offer Letter PDF</a>
    </div></div>
    @endif

    <div class="card"><div class="ch">Other actions</div><div class="cb" style="display:flex;flex-direction:column;gap:8px">
        <a href="{{ route('admissions.create') }}" class="btn btn-ghost">+ New Application</a>
        @if($admission->status==='rejected' || $admission->status==='withdrawn')<form method="POST" action="{{ route('admissions.destroy',$admission) }}" onsubmit="return confirm('Permanently delete this application?')">@csrf @method('DELETE')<button type="submit" class="btn btn-r">Delete Application</button></form>@endif
    </div></div>
  </div>
</div>
</div>
@endsection
