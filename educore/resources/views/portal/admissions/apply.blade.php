<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Apply — {{ $tenant->name }}</title>
<style>
*{margin:0;padding:0;box-sizing:border-box}
body{background:#F1F5F9;color:#1E293B;overflow-x:hidden}
.topbar{background:#102b4e;color:white;padding:16px 20px;display:flex;align-items:center;gap:12px;position:sticky;top:0;z-index:50;min-width:0}
.topbar .logo{width:40px;height:40px;border-radius:50%;background:rgba(255,255,255,0.2);display:flex;align-items:center;justify-content:center;font-weight:800;font-size:16px;overflow:hidden;flex-shrink:0}
.topbar .logo img{width:100%;height:100%;object-fit:cover}
.topbar>div:nth-child(2){min-width:0;flex:1}
.topbar h1{font-size:16px;font-weight:700;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.topbar p{font-size:12px;opacity:.75;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.back{margin-left:auto;color:rgba(255,255,255,0.8);text-decoration:none;font-size:13px;white-space:nowrap;flex-shrink:0}
.container{max-width:800px;margin:0 auto;padding:24px 16px 60px;min-width:0}
.progress{display:flex;gap:0;margin-bottom:28px;background:white;border-radius:12px;overflow:hidden;border:1px solid #E2E8F0;max-width:100%}
.step{flex:1;min-width:0;padding:12px 8px;text-align:center;font-size:12px;font-weight:600;color:#526782;border-right:1px solid #E2E8F0;transition:all 200ms}
.step:last-child{border-right:none}
.step.active{background:#fff3d8;color:#714900}
.step.done{background:#ECFDF5;color:#059669}
.step-num{width:22px;height:22px;border-radius:50%;background:currentColor;color:white;font-size:11px;display:inline-flex;align-items:center;justify-content:center;margin:0 auto 4px;opacity:.3}
.step.active .step-num{opacity:1;background:#102b4e}
.step.done .step-num{opacity:1;background:#059669}
.card{background:white;border-radius:14px;overflow:hidden;margin-bottom:18px;border:1px solid #E2E8F0;box-shadow:0 1px 3px rgba(0,0,0,0.05);min-width:0}
.card-header{padding:16px 20px;border-bottom:1px solid #E2E8F0;background:#F8FAFC;display:flex;align-items:center;gap:10px;min-width:0}
.card-header .num{width:28px;height:28px;border-radius:50%;background:#102b4e;color:white;font-size:13px;font-weight:700;display:flex;align-items:center;justify-content:center;flex-shrink:0}
.card-header h2{font-size:15px;font-weight:700;color:#1E293B;min-width:0;overflow-wrap:anywhere}
.card-body{padding:20px;min-width:0}
.row{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px}
.row3{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:14px;min-width:0}
.fg:last-child{margin-bottom:0}
label{font-size:12px;font-weight:600;color:#475569;text-transform:uppercase;letter-spacing:.04em;overflow-wrap:anywhere}
label span{color:#EF4444}
input,select,textarea{padding:10px 13px;font-size:14px;font-family:inherit;border:1.5px solid #E2E8F0;border-radius:9px;background:#F8FAFC;outline:none;width:100%;max-width:100%;min-width:0;transition:border 200ms,background 200ms;color:#1E293B}
input:focus,select:focus,textarea:focus{border-color:#2563EB;background:white;box-shadow:0 0 0 3px rgba(37,99,235,0.08)}
input[type="file"]{padding:7px 12px;font-size:13px;overflow:hidden}
.req{font-size:11px;color:#94A3B8;margin-top:3px;overflow-wrap:anywhere}
.submit-bar{background:white;border-top:1px solid #E2E8F0;padding:16px 20px;display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap;min-width:0}
.submit-bar>div{min-width:0;overflow-wrap:anywhere}
.btn{display:inline-flex;align-items:center;justify-content:center;gap:7px;padding:12px 28px;font-size:14px;font-weight:700;border-radius:10px;border:none;cursor:pointer;text-decoration:none;transition:all 200ms;font-family:inherit}
.btn-primary{background:#D79A21;color:#071e45;box-shadow:0 2px 8px rgba(215,154,33,0.3)}
.btn-primary:hover{background:#efb64c}
.btn-ghost{background:#F1F5F9;color:#475569}
.error{background:#FEF2F2;border:1px solid #FECACA;border-radius:10px;padding:12px 16px;font-size:13px;color:#B91C1C;margin-bottom:16px;overflow-wrap:anywhere}
.note{background:#EFF6FF;border:1px solid #BFDBFE;border-radius:10px;padding:12px 16px;font-size:13px;color:#1E40AF;margin-bottom:18px;line-height:1.5;overflow-wrap:anywhere}
.divider{border:none;border-top:1px solid #F1F5F9;margin:14px 0}
@media(max-width:600px){
    .topbar{padding:12px 14px;gap:9px}
    .topbar .logo{width:36px;height:36px}
    .topbar h1{font-size:14px}
    .topbar p{font-size:10px}
    .back{font-size:12px}
    .container{padding:16px 10px 44px}
    .row,.row3{grid-template-columns:1fr}
    .card-body{padding:16px 14px}
    .card-header{padding:14px}
    input,select,textarea{font-size:16px}
    input[type="file"]{font-size:13px;padding:8px}
    .submit-bar{padding:14px;flex-direction:column;align-items:stretch}
    .btn{width:100%;min-height:44px;justify-content:center}
}
@media(max-width:420px){
    .topbar{align-items:flex-start;flex-wrap:wrap}
    .topbar>div:nth-child(2){flex:1 1 calc(100% - 50px)}
    .back{margin-left:48px;margin-top:-4px}
    .container{padding-left:8px;padding-right:8px}
    .card{border-radius:12px}
    .note,.error{padding:11px 12px;font-size:12px}
}
@media(max-width:340px){.topbar{padding:10px}.back{margin-left:45px}.card-body{padding:14px 10px}.submit-bar{padding:12px 10px}}

.application-workspace .card { border-color:#d7e1ee; box-shadow:0 2px 9px rgb(15 39 72 / 5%); }
.application-workspace .card-header { background:#fff; padding-block:16px; }
.application-workspace .card-body { padding:clamp(14px,3vw,24px); }
.application-workspace .fg { gap:7px; }
.application-workspace .fg label { font-size:var(--ec-type-label); font-weight:var(--ec-weight-semibold); text-transform:none; letter-spacing:normal; }
.application-workspace .fg :is(input,select,textarea) { min-height:44px; }
.application-workspace .card[id] { scroll-margin-top:110px; }
.application-workspace .submit-bar { border:1px solid #d7e1ee; border-radius:12px; }
.application-workspace .error ul { padding-inline-start:20px; margin-top:6px; }
</style>
    <link rel="stylesheet" href="{{ asset('brand/educore-admissions.css') }}?v=3">
@include('portal.admissions.portal-theme')
</head>
<body class="admission-page admission-flow admission-apply">

<div class="topbar">
    <div class="logo">
        @if($tenant->logo_path)<img src="{{ asset('storage/'.ltrim($tenant->logo_path, '/')) }}" alt="">
        @else{{ strtoupper(substr($tenant->name,0,1)) }}@endif
    </div>
    <div>
        <strong>{{ $tenant->name }}</strong>
        <p>Online admissions</p>
    </div>
    <a href="{{ url('/apply') }}" class="back">&#8592; Admissions</a>
</div>

<main class="application-workspace">
    <header class="application-heading">
        @if($settings->academic_year)<p class="application-year">{{ $settings->academic_year }} admissions</p>@endif
        <h1>Student application</h1>
        <p>Complete the sections below. Required fields are marked with an asterisk.</p>
    </header>
    <div class="application-layout">
    <aside class="application-sidebar">
        <nav aria-label="Application sections">
            <a href="#applicant-details"><span aria-hidden="true">01</span> Student details</a>
            <a href="#guardian-details"><span aria-hidden="true">02</span> Parent or guardian</a>
            <a href="#supporting-documents"><span aria-hidden="true">03</span> Supporting documents</a>
        </nav>
        <div class="application-fee">
            <span>Application fee</span>
            <strong>{{ $settings->application_fee > 0 ? '₦'.number_format($settings->application_fee, $settings->application_fee == floor($settings->application_fee) ? 0 : 2) : 'Free' }}</strong>
            @if($settings->application_fee > 0)<p>Payment details appear after submission.</p>@endif
        </div>
    </aside>
    <div class="application-fields">

@if($errors->any())
<div class="error" role="alert" id="application-errors">
    <strong>Review the following fields</strong>
    <ul>@foreach($errors->all() as $e)<li>{{ $e }}</li>@endforeach</ul>
</div>
@endif

<form method="POST" action="{{ url('/apply/submit') }}" enctype="multipart/form-data">
@csrf

{{-- STUDENT INFO --}}
<div class="card" id="applicant-details">
    <div class="card-header">
        <div class="num">1</div>
        <h2>Student details</h2>
    </div>
    <div class="card-body">
        <div class="row3">
            <div class="fg"><label for="applicant-last-name">Last name <span>*</span></label><input id="applicant-last-name" type="text" name="last_name" value="{{ old('last_name') }}" required autocomplete="section-applicant family-name"></div>
            <div class="fg"><label for="applicant-first-name">First name <span>*</span></label><input id="applicant-first-name" type="text" name="first_name" value="{{ old('first_name') }}" required autocomplete="section-applicant given-name"></div>
            <div class="fg"><label for="applicant-other-names">Other names</label><input id="applicant-other-names" type="text" name="other_names" value="{{ old('other_names') }}" autocomplete="section-applicant additional-name"></div>
        </div>
        <div class="row">
            <div class="fg"><label for="application-date-of-birth">Date of Birth <span>*</span></label><input id="application-date-of-birth" type="date" name="date_of_birth" value="{{ old('date_of_birth') }}" required></div>
            <div class="fg"><label for="application-gender">Gender <span>*</span></label>
                <select id="application-gender" name="gender" required>
                    <option value="">Select gender</option>
                    <option value="male" {{ old('gender')==='male'?'selected':'' }}>Male</option>
                    <option value="female" {{ old('gender')==='female'?'selected':'' }}>Female</option>
                </select>
            </div>
        </div>
        <div class="row3">
            <div class="fg"><label for="application-religion">Religion</label>
                <select id="application-religion" name="religion">
                    <option value="">Select</option>
                    <option value="Islam" {{ old('religion')==='Islam'?'selected':'' }}>Islam</option>
                    <option value="Christianity" {{ old('religion')==='Christianity'?'selected':'' }}>Christianity</option>
                    <option value="Other" {{ old('religion')==='Other'?'selected':'' }}>Other</option>
                </select>
            </div>
            <div class="fg"><label for="stateOfOrigin">State of Origin</label>
                <select name="state_of_origin" id="stateOfOrigin" onchange="updateOriginLgas(this.value)">
                    <option value="">Select state</option>
                    @foreach(array_keys(\App\Data\NigeriaGeo::all()) as $state)
                    <option value="{{ $state }}" {{ old('state_of_origin')===$state?'selected':'' }}>{{ $state }}</option>
                    @endforeach
                </select>
            </div>
            <div class="fg"><label for="lgaOfOrigin">LGA of Origin</label>
                <select name="lga_of_origin" id="lgaOfOrigin" data-selected="{{ old('lga_of_origin') }}">
                    <option value="">Select state first</option>
                </select>
            </div>
        </div>
        <div class="fg"><label for="application-address">Home Address <span>*</span></label><input id="application-address" type="text" name="address" value="{{ old('address') }}" required placeholder="Full residential address"></div>
        <hr class="divider">
        <div class="row">
            <div class="fg"><label for="application-applying-for-class-level-id">Class Applying For <span>*</span></label>
                <select id="application-applying-for-class-level-id" name="applying_for_class_level_id" required>
                    <option value="">Select class</option>
                    @foreach($classLevels as $level)
                    <option value="{{ $level->id }}" {{ old('applying_for_class_level_id')==$level->id?'selected':'' }}>{{ $level->name }}</option>
                    @endforeach
                </select>
            </div>
            <div class="fg"><label for="application-academic-year">Academic Year</label>
                <input id="application-academic-year" type="text" name="academic_year" value="{{ old('academic_year', $settings->academic_year) }}" placeholder="e.g. 2025/2026">
            </div>
        </div>
        <div class="fg">
            <label for="isBeginner">Is the applicant a beginner? <span>*</span></label>
            <select name="is_beginner" id="isBeginner" required>
                <option value="">Select an answer</option>
                <option value="1" {{ old('is_beginner')==='1'?'selected':'' }}>Yes — this is the applicant's first school enrollment</option>
                <option value="0" {{ old('is_beginner')==='0'?'selected':'' }}>No — the applicant attended another school</option>
            </select>
            <span class="req">Previous-school details and transfer documents are not required for beginners.</span>
        </div>
        <div class="row" id="previousSchoolFields">
            <div class="fg"><label for="previousSchool">Previous School <span>*</span></label><input type="text" id="previousSchool" name="previous_school" value="{{ old('previous_school') }}" placeholder="Last school attended"></div>
            <div class="fg"><label for="application-previous-class">Previous Class</label><input id="application-previous-class" type="text" name="previous_class" value="{{ old('previous_class') }}" placeholder="e.g. Primary 5, JSS2"></div>
        </div>
    </div>
</div>

{{-- GUARDIAN INFO --}}
<div class="card" id="guardian-details">
    <div class="card-header">
        <div class="num">2</div>
        <h2>Parent or guardian details</h2>
    </div>
    <div class="card-body">
        <div class="row">
            <div class="fg"><label for="application-guardian-name">Full Name <span>*</span></label><input id="application-guardian-name" type="text" name="guardian_name" value="{{ old('guardian_name') }}" required placeholder="Guardian full name"></div>
            <div class="fg"><label for="application-guardian-relationship">Relationship <span>*</span></label>
                <select id="application-guardian-relationship" name="guardian_relationship" required>
                    <option value="">Select</option>
                    <option value="father" {{ old('guardian_relationship')==='father'?'selected':'' }}>Father</option>
                    <option value="mother" {{ old('guardian_relationship')==='mother'?'selected':'' }}>Mother</option>
                    <option value="guardian" {{ old('guardian_relationship')==='guardian'?'selected':'' }}>Guardian</option>
                    <option value="sibling" {{ old('guardian_relationship')==='sibling'?'selected':'' }}>Sibling</option>
                    <option value="other" {{ old('guardian_relationship')==='other'?'selected':'' }}>Other</option>
                </select>
            </div>
        </div>
        <div class="row">
            <div class="fg">
                <label for="application-guardian-phone">Phone Number <span>*</span></label>
                <input id="application-guardian-phone" type="tel" name="guardian_phone" value="{{ old('guardian_phone') }}" required placeholder="08012345678">
                <span class="req">&#x26A0;&#xFE0F; SMS confirmation will be sent to this number</span>
            </div>
            <div class="fg"><label for="application-guardian-email">Email Address</label><input id="application-guardian-email" type="email" name="guardian_email" value="{{ old('guardian_email') }}" placeholder="parent@email.com"></div>
        </div>
        <div class="row">
            <div class="fg"><label for="application-guardian-occupation">Occupation</label><input id="application-guardian-occupation" type="text" name="guardian_occupation" value="{{ old('guardian_occupation') }}" placeholder="e.g. Teacher, Trader"></div>
            <div class="fg"><label for="application-guardian-address">Guardian Address</label><input id="application-guardian-address" type="text" name="guardian_address" value="{{ old('guardian_address') }}" placeholder="If different from student"></div>
        </div>
    </div>
</div>

{{-- DOCUMENTS --}}
<div class="card" id="supporting-documents">
    <div class="card-header">
        <div class="num">3</div>
        <h2>Supporting documents</h2>
    </div>
    <div class="card-body">
        @if($settings->require_passport)
        <div class="fg">
            <label>Passport Photograph @if($settings->require_passport)<span>*</span>@endif</label>
            <input type="file" name="passport_photo" accept="image/*" @if($settings->require_passport) required @endif>
            <span class="req">JPG or PNG, max 2MB. Recent photo with white background.</span>
        </div>
        @endif
        @if($settings->require_birth_cert)
        <div class="fg">
            <label>Birth Certificate @if($settings->require_birth_cert)<span>*</span>@endif</label>
            <input type="file" name="birth_certificate" accept=".pdf,.jpg,.jpeg,.png" @if($settings->require_birth_cert) required @endif>
            <span class="req">PDF or image, max 4MB.</span>
        </div>
        @endif
        <div class="fg">
            <label for="application-nin-document">NIN Document</label>
            <input id="application-nin-document" type="file" name="nin_document" accept=".pdf,.jpg,.jpeg,.png">
            <span class="req">Optional NIN slip or card. PDF or image, max 4MB.</span>
        </div>
        <div id="previousSchoolDocuments">
            <div class="fg">
                <label for="lastReportCard">Last School Report Card <span>*</span></label>
                <input type="file" name="last_report_card" id="lastReportCard" accept=".pdf,.jpg,.jpeg,.png">
                <span class="req">Required for applicants who previously attended a school. PDF or image, max 4MB.</span>
            </div>
            <div class="fg">
                <label for="transferLetter">Transfer Letter <span>*</span></label>
                <input type="file" name="transfer_letter" id="transferLetter" accept=".pdf,.jpg,.jpeg,.png">
                <span class="req">Required for applicants transferring from another school. PDF or image, max 4MB.</span>
            </div>
        </div>
    </div>
</div>

<div class="submit-bar">
    <div style="font-size:13px;color:#64748B">
        @if($settings->application_fee > 0)
            Application fee <strong>₦{{ number_format($settings->application_fee, 2) }}</strong>. Pay after saving your application.
        @else
            There is no application fee.
        @endif
    </div>
    <button type="submit" class="btn btn-primary">{{ $settings->application_fee > 0 ? 'Save application' : 'Submit application' }}</button>
</div>
</form>

</div>
</div>
</main>
<script>
var nigeriaGeo = @json(\App\Data\NigeriaGeo::all());

function updateOriginLgas(state) {
    var select = document.getElementById('lgaOfOrigin');
    var selected = select.dataset.selected || '';
    var lgas = nigeriaGeo[state] ? nigeriaGeo[state].lgas : [];
    select.innerHTML = '<option value="">' + (state ? 'Select LGA' : 'Select state first') + '</option>';
    lgas.forEach(function (lga) {
        var option = document.createElement('option');
        option.value = lga;
        option.textContent = lga;
        option.selected = lga === selected;
        select.appendChild(option);
    });
    select.dataset.selected = '';
}

function updateBeginnerFields() {
    var value = document.getElementById('isBeginner').value;
    var isBeginner = value === '1';
    var priorFields = document.getElementById('previousSchoolFields');
    var priorDocuments = document.getElementById('previousSchoolDocuments');
    priorFields.style.display = isBeginner ? 'none' : '';
    priorDocuments.style.display = isBeginner ? 'none' : '';
    priorFields.querySelectorAll('input').forEach(function (input) {
        input.disabled = isBeginner;
    });
    document.getElementById('previousSchool').required = value === '0';
    ['lastReportCard', 'transferLetter'].forEach(function (id) {
        var input = document.getElementById(id);
        input.disabled = isBeginner;
        input.required = value === '0';
    });
}

document.addEventListener('DOMContentLoaded', function () {
    var state = document.getElementById('stateOfOrigin');
    var beginner = document.getElementById('isBeginner');
    updateOriginLgas(state.value);
    updateBeginnerFields();
    beginner.addEventListener('change', updateBeginnerFields);
});
</script>
</body>
</html>
