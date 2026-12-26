@extends('layouts.admissions')
@section('title','New Application')
@section('page-title','Admissions')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.ch{padding:14px 20px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:14px;font-weight:700;color:var(--midnight)}
.cb{padding:20px}
.fr{display:grid;grid-template-columns:1fr 1fr;gap:14px}
.fr3{display:grid;grid-template-columns:1fr 1fr 1fr;gap:14px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:14px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fl span{color:var(--crimson)}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%;transition:border 200ms}
.fc:focus{border-color:var(--indigo);background:white}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;transition:all 150ms}
.btn-p{background:var(--indigo);color:white}.btn-ghost{background:white;color:var(--midnight);border:1px solid var(--border)}
.back{font-size:13px;color:var(--indigo);text-decoration:none;font-weight:500;display:inline-flex;align-items:center;gap:4px;margin-bottom:16px}
@media(max-width:768px){.fr,.fr3{grid-template-columns:1fr}}

.application-form {width:100%;max-width:1050px;min-width:0}
.application-form h1 {font:700 clamp(24px,4vw,34px)/1.15 Georgia,serif;margin:0 0 5px;color:var(--midnight)}
.application-form h2 {margin:0}
.application-hint {margin:0 0 16px;color:var(--slate);font-size:13px}
.application-form .fg {min-width:0}
.application-form .fc {box-sizing:border-box;min-width:0;min-height:42px}
.application-errors {padding:12px 16px;margin-bottom:16px;border:1px solid #fecaca;border-radius:8px;background:#fef2f2;color:#991b1b}
.application-errors ul {padding-inline-start:20px}
.application-submit {display:flex;gap:10px;flex-wrap:wrap}
.application-submit .btn {min-height:44px;justify-content:center}
@media(max-width:520px) {
    .application-form .cb {padding:14px}
    .application-submit .btn {flex:1 1 100%}
}
</style>
@endpush
@section('admissions-content')
<a href="{{ route('admissions.index') }}" class="back">← Back to Admissions</a>
<div class="application-form">
    <h1>New application</h1>
    <p class="application-hint">Fields marked with an asterisk are required.</p>
    @if($errors->any())
        <div class="application-errors" role="alert">
            <strong>Review the following fields</strong>
            <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
        </div>
    @endif
<form method="POST" action="{{ route('admissions.store') }}">
@csrf
<div class="card">
    <h2 class="ch">Applicant details</h2>
    <div class="cb">
        <div class="fr3">
            <div class="fg"><label class="fl" for="application-first_name">First Name <span>*</span></label><input type="text" name="first_name" id="application-first_name" class="fc" required value="{{ old('first_name') }}"></div>
            <div class="fg"><label class="fl" for="application-last_name">Last Name <span>*</span></label><input type="text" name="last_name" id="application-last_name" class="fc" required value="{{ old('last_name') }}"></div>
            <div class="fg"><label class="fl" for="application-other_names">Other Names</label><input type="text" name="other_names" id="application-other_names" class="fc" value="{{ old('other_names') }}"></div>
        </div>
        <div class="fr">
            <div class="fg"><label class="fl" for="application-date_of_birth">Date of Birth <span>*</span></label><input type="date" name="date_of_birth" id="application-date_of_birth" class="fc" required value="{{ old('date_of_birth') }}"></div>
            <div class="fg"><label class="fl" for="application-gender">Gender <span>*</span></label>
                <select name="gender" id="application-gender" class="fc" required><option value="">Select gender</option><option value="male" @selected(old('gender') === 'male')>Male</option><option value="female" @selected(old('gender') === 'female')>Female</option></select>
            </div>
            <div class="fg"><label class="fl" for="application-religion">Religion</label><select name="religion" id="application-religion" class="fc"><option value="">Select</option><option value="Islam" @selected(old('religion') === 'Islam')>Islam</option><option value="Christianity" @selected(old('religion') === 'Christianity')>Christianity</option><option value="Other" @selected(old('religion') === 'Other')>Other</option></select></div>
            @include('partials.nigeria-location',['uid'=>'admission_create','stateField'=>'state_of_origin','showLga'=>false,'showDistrict'=>false,'selectedState'=>old('state_of_origin',''),'labelClass'=>'fl','inputClass'=>'fc','wrapClass'=>'fg','stateLabel'=>'State of Origin'])
        </div>
        <div class="fr">
            <div class="fg"><label class="fl" for="application-applying_for_class_level_id">Applying for Class</label>
                <select name="applying_for_class_level_id" id="application-applying_for_class_level_id" class="fc">
                    <option value="">Select</option>
                    @foreach($classLevels as $l)<option value="{{ $l->id }}" @selected((string) old('applying_for_class_level_id') === (string) $l->id)>{{ $l->name }}</option>@endforeach
                </select>
            </div>
            <div class="fg"><label class="fl" for="application-previous_school">Previous School</label><input type="text" name="previous_school" id="application-previous_school" class="fc" value="{{ old('previous_school') }}"></div>
        </div>
        <div class="fg"><label class="fl" for="application-address">Home Address</label><input type="text" name="address" id="application-address" class="fc" value="{{ old('address') }}"></div>
    </div>
</div>
<div class="card">
    <h2 class="ch">Parent or guardian</h2>
    <div class="cb">
        <div class="fr">
            <div class="fg"><label class="fl" for="application-guardian_name">Full Name <span>*</span></label><input type="text" name="guardian_name" id="application-guardian_name" class="fc" required value="{{ old('guardian_name') }}"></div>
            <div class="fg"><label class="fl" for="application-guardian_phone">Phone <span>*</span></label><input type="tel" name="guardian_phone" id="application-guardian_phone" class="fc" required value="{{ old('guardian_phone') }}"></div>
            <div class="fg"><label class="fl" for="application-guardian_email">Email</label><input type="email" name="guardian_email" id="application-guardian_email" class="fc" value="{{ old('guardian_email') }}"></div>
            <div class="fg"><label class="fl" for="application-guardian_relationship">Relationship <span>*</span></label>
                <select name="guardian_relationship" id="application-guardian_relationship" class="fc" required>
                    <option value="">Select relationship</option>
                    <option value="parent" @selected(old('guardian_relationship') === 'parent')>Parent</option><option value="guardian" @selected(old('guardian_relationship') === 'guardian')>Guardian</option><option value="sibling" @selected(old('guardian_relationship') === 'sibling')>Sibling</option><option value="other" @selected(old('guardian_relationship') === 'other')>Other</option>
                </select>
            </div>
        </div>
        <div class="fr">
            <div class="fg"><label class="fl" for="application-guardian_occupation">Occupation</label><input type="text" name="guardian_occupation" id="application-guardian_occupation" class="fc" value="{{ old('guardian_occupation') }}"></div>
            <div class="fg"><label class="fl" for="application-guardian_address">Address</label><input type="text" name="guardian_address" id="application-guardian_address" class="fc" value="{{ old('guardian_address') }}"></div>
        </div>
    </div>
</div>
<div class="fg"><label class="fl" for="application-notes">Additional Notes</label><textarea name="notes" id="application-notes" class="fc" rows="3">{{ old('notes') }}</textarea></div>
<div class="application-submit">
    <button type="submit" class="btn btn-p">Submit Application</button>
    <a href="{{ route('admissions.index') }}" class="btn btn-ghost">Cancel</a>
</div>
</form>
</div>
@endsection