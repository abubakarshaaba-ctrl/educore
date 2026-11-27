@extends('layouts.app')
@section('title','New SMS Campaign')
@section('page-title','SMS Campaigns')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;width:100%}
.card-head{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC}
.card-title{font-size:13px;font-weight:700}
.card-body{padding:22px}
.fg{display:flex;flex-direction:column;gap:6px;margin-bottom:14px}
.fl{font-size:11px;font-weight:700;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fl span{color:var(--crimson)}
.fc{padding:10px 12px;font-size:13px;font-family:inherit;border:1.5px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;transition:border-color 200ms;width:100%}
.fc:focus{border-color:var(--indigo);background:white}
.btn{display:inline-flex;align-items:center;gap:5px;padding:10px 18px;font-size:13px;font-weight:600;font-family:inherit;border:none;border-radius:8px;cursor:pointer;text-decoration:none}
.btn-primary{background:var(--indigo);color:white}.btn-ghost{background:#F1F5F9;color:var(--slate);border:1px solid var(--border)}
.char-count{font-size:11px;color:var(--slate-light);text-align:right;margin-top:3px}
</style>
@endpush
@section('content')
<div class="communication-workspace">
@if($errors->any())
    <div class="communication-error" role="alert">
        <strong>Review the information below</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif
<div class="communication-heading">
    <a href="{{ route('sms.index') }}" class="btn btn-ghost">← Back</a>
    <h2 style="font-size:15px;font-weight:700">New SMS Campaign</h2>
</div>
<div class="card">
    <div class="card-head"><span class="card-title">📱 Compose Message</span></div>
    <div class="card-body">
    <form method="POST" action="{{ route('sms.store') }}" onsubmit="return this.elements.schedule_at.value || confirm('Send this SMS campaign now?')">@csrf
        <div class="fg"><label class="fl" for="sms-title">Campaign Title <span>*</span></label><input id="sms-title" name="title" value="{{ old('title') }}" class="fc" required placeholder="e.g. End of Term Fee Reminder"></div>
        <div class="fg">
            <label class="fl" for="audienceSel">Audience <span>*</span></label>
            <select name="audience" class="fc" id="audienceSel" required>
                <option value="all_parents" @selected(old('audience', 'all_parents') === 'all_parents')>All Parents / Guardians</option>
                <option value="all_staff" @selected(old('audience', 'all_parents') === 'all_staff')>All Staff</option>
                <option value="class_parents" @selected(old('audience', 'all_parents') === 'class_parents')>Parents of a Specific Class</option>
                <option value="custom" @selected(old('audience', 'all_parents') === 'custom')>Custom Phone Numbers</option>
            </select>
        </div>
        <div id="classRow" class="fg" style="display:none">
            <label class="fl" for="sms-class">Class</label>
            <select id="sms-class" name="class_arm_id" class="fc">
                <option value="">Select class...</option>
                @foreach($classArms as $arm)<option value="{{ $arm->id }}" @selected((string) old('class_arm_id') === (string) $arm->id)>{{ optional($arm->classLevel)->name }} {{ $arm->name }}</option>@endforeach
            </select>
        </div>
        <div id="customRow" class="fg" style="display:none">
            <label class="fl" for="sms-phones">Phone Numbers (comma-separated)</label>
            <textarea id="sms-phones" name="phones" class="fc" rows="3" placeholder="08012345678, 07098765432, ...">{{ old('phones') }}</textarea>
        </div>
        <div class="fg">
            <label class="fl" for="msgArea">Message <span>*</span></label>
            <textarea name="message" class="fc" id="msgArea" rows="5" required maxlength="1600" placeholder="Type your message here...">{{ old('message') }}</textarea>
            <div class="char-count"><span id="charCount">0</span> / 160 chars · <span id="smsCount">1</span> SMS</div>
        </div>
        <div class="fg">
            <label class="fl" for="sms-schedule">Schedule date (optional)</label>
            <input type="datetime-local" id="sms-schedule" name="schedule_at" value="{{ old('schedule_at') }}" class="fc" aria-describedby="sms-schedule-help">
            <small id="sms-schedule-help">A scheduled campaign can be sent manually once its date arrives. Custom recipients are available for immediate sends.</small>
        </div>
        <div style="display:flex;gap:10px;margin-top:6px">
            <button type="submit" class="btn btn-primary" id="sms-submit">Send now</button>
            <a href="{{ route('sms.index') }}" class="btn btn-ghost">Cancel</a>
        </div>
    </form>
    </div>
</div>
</div>
@endsection
@push('scripts')
<script>
const sel = document.getElementById('audienceSel');
function updateAudience() {
    document.getElementById('classRow').style.display = sel.value === 'class_parents' ? '' : 'none';
    document.getElementById('customRow').style.display = sel.value === 'custom' ? '' : 'none';
    document.getElementById('sms-class').required = sel.value === 'class_parents';
    document.getElementById('sms-phones').required = sel.value === 'custom';
}
const schedule = document.querySelector('[name=schedule_at]');
sel.addEventListener('change', () => {
    updateAudience();
    updateSubmit();
});
updateAudience();
function updateSubmit() {
    schedule.disabled = sel.value === 'custom';
    if (schedule.disabled) schedule.value = '';
    document.getElementById('sms-submit').textContent = schedule.value ? 'Save scheduled campaign' : 'Send now';
}
schedule.addEventListener('input', updateSubmit);
updateSubmit();
const msg = document.getElementById('msgArea');
function updateCount() {
    const l = msg.value.length;
    document.getElementById('charCount').textContent = l;
    document.getElementById('smsCount').textContent = Math.max(1, Math.ceil(l/160));
}
msg.addEventListener('input', updateCount);
updateCount();
</script>
@endpush
