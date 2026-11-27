@extends('layouts.app')
@section('title','Offer Letter Templates')
@section('page-title','Offer Letter Templates')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.cb{padding:18px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:14px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%;resize:vertical}
.fc:focus{border-color:var(--indigo);background:white}
.fr{display:grid;grid-template-columns:1fr 1fr;gap:12px}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;border-radius:8px;border:none;cursor:pointer;font-family:inherit}
.btn-p{background:var(--indigo);color:white}
.hint{background:#F8FAFC;border:1px solid var(--border);border-radius:10px;padding:12px 16px;font-size:12px;color:var(--slate);margin-bottom:16px;line-height:1.7}
.hint code{background:#EEF2FF;color:var(--indigo);padding:1px 6px;border-radius:4px;font-size:11px}
@media(max-width:700px){.fr{grid-template-columns:1fr}}
</style>
@endpush
@section('content')
<div class="settings-workspace">
<header class="settings-page-heading"><div><h1>Offer letter templates</h1><p>Edit the wording and signatory labels used in admission and employment offers.</p></div>
<nav class="settings-jump" aria-label="Offer templates"><a href="#admission-template">Admission offer</a><a href="#job-template">Job offer</a></nav></header>
@if($errors->any())<div class="settings-form-error" role="alert">{{ $errors->first() }}</div>@endif
@if(session('success'))
<div style="background:#D1FAE5;color:#065F46;border:1px solid #A7F3D0;border-radius:10px;padding:12px 16px;margin-bottom:16px;font-size:13px;font-weight:600">
    ✓ {{ session('success') }}
</div>
@endif

<div class="card" id="admission-template">
    <div class="ch">Admission Offer Letter</div>
    <div class="cb">
        <div class="hint">
            Placeholders you can use: <code>{applicant_name}</code> <code>{guardian_name}</code>
            <code>{school_name}</code> <code>{class}</code> <code>{academic_year}</code> <code>{application_number}</code>
        </div>
        <form method="POST" action="{{ route('settings.letter-templates.update', 'admission_offer') }}">
            @csrf @method('PUT')
            <input type="hidden" name="_template_type" value="admission_offer">
            <div class="fg"><label class="fl" for="admission_offer-intro_text">Opening Line</label><textarea id="admission_offer-intro_text" name="intro_text" class="fc" rows="2">{{ old('_template_type') === 'admission_offer' ? old('intro_text', $admissionOffer->intro_text) : $admissionOffer->intro_text }}</textarea></div>
            <div class="fg"><label class="fl" for="admission_offer-body_text">Main Paragraph</label><textarea id="admission_offer-body_text" name="body_text" class="fc" rows="5">{{ old('_template_type') === 'admission_offer' ? old('body_text', $admissionOffer->body_text) : $admissionOffer->body_text }}</textarea></div>
            <div class="fg"><label class="fl" for="admission_offer-closing_text">Closing Paragraph</label><textarea id="admission_offer-closing_text" name="closing_text" class="fc" rows="3">{{ old('_template_type') === 'admission_offer' ? old('closing_text', $admissionOffer->closing_text) : $admissionOffer->closing_text }}</textarea></div>
            <div class="fr">
                <div class="fg"><label class="fl" for="admission_offer-signatory_1_label">Signatory 1 Label</label><input type="text" id="admission_offer-signatory_1_label" name="signatory_1_label" class="fc" value="{{ old('_template_type') === 'admission_offer' ? old('signatory_1_label', $admissionOffer->signatory_1_label) : $admissionOffer->signatory_1_label }}"></div>
                <div class="fg"><label class="fl" for="admission_offer-signatory_2_label">Signatory 2 Label</label><input type="text" id="admission_offer-signatory_2_label" name="signatory_2_label" class="fc" value="{{ old('_template_type') === 'admission_offer' ? old('signatory_2_label', $admissionOffer->signatory_2_label) : $admissionOffer->signatory_2_label }}"></div>
            </div>
            <button type="submit" class="btn btn-p">Save Admission Offer Template</button>
        </form>
    </div>
</div>

<div class="card" id="job-template">
    <div class="ch">Job Offer Letter</div>
    <div class="cb">
        <div class="hint">
            Placeholders you can use: <code>{applicant_name}</code> <code>{school_name}</code>
            <code>{position}</code> <code>{department}</code>
        </div>
        <form method="POST" action="{{ route('settings.letter-templates.update', 'job_offer') }}">
            @csrf @method('PUT')
            <input type="hidden" name="_template_type" value="job_offer">
            <div class="fg"><label class="fl" for="job_offer-intro_text">Opening Line</label><textarea id="job_offer-intro_text" name="intro_text" class="fc" rows="2">{{ old('_template_type') === 'job_offer' ? old('intro_text', $jobOffer->intro_text) : $jobOffer->intro_text }}</textarea></div>
            <div class="fg"><label class="fl" for="job_offer-body_text">Main Paragraph</label><textarea id="job_offer-body_text" name="body_text" class="fc" rows="5">{{ old('_template_type') === 'job_offer' ? old('body_text', $jobOffer->body_text) : $jobOffer->body_text }}</textarea></div>
            <div class="fg"><label class="fl" for="job_offer-closing_text">Closing Paragraph</label><textarea id="job_offer-closing_text" name="closing_text" class="fc" rows="3">{{ old('_template_type') === 'job_offer' ? old('closing_text', $jobOffer->closing_text) : $jobOffer->closing_text }}</textarea></div>
            <div class="fr">
                <div class="fg"><label class="fl" for="job_offer-signatory_1_label">Signatory 1 Label</label><input type="text" id="job_offer-signatory_1_label" name="signatory_1_label" class="fc" value="{{ old('_template_type') === 'job_offer' ? old('signatory_1_label', $jobOffer->signatory_1_label) : $jobOffer->signatory_1_label }}"></div>
                <div class="fg"><label class="fl" for="job_offer-signatory_2_label">Signatory 2 Label</label><input type="text" id="job_offer-signatory_2_label" name="signatory_2_label" class="fc" value="{{ old('_template_type') === 'job_offer' ? old('signatory_2_label', $jobOffer->signatory_2_label) : $jobOffer->signatory_2_label }}"></div>
            </div>
            <button type="submit" class="btn btn-p">Save Job Offer Template</button>
        </form>
    </div>
</div>
</div>
@endsection
