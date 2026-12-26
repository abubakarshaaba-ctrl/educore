@extends('layouts.app')
@section('title','Health Record')
@section('page-title','Health Records')
@push('styles')
<style>
.page-grid{display:grid;grid-template-columns:minmax(0,260px) minmax(0,1fr);gap:16px}
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:14px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.cb{padding:18px}
.fr{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%}
.fc:focus{border-color:var(--indigo);background:white}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;transition:all 150ms}
.btn-p{background:var(--indigo);color:white}
.info-row{display:flex;justify-content:space-between;padding:8px 0;border-bottom:1px solid var(--border);font-size:13px}
.info-row:last-child{border-bottom:none}
.ik{color:var(--slate);font-weight:500}.iv{font-weight:600;color:var(--midnight)}
.big-av{width:64px;height:64px;border-radius:50%;background:var(--indigo);color:white;font-size:24px;font-weight:700;display:flex;align-items:center;justify-content:center;margin:0 auto 12px}
.back{font-size:13px;color:var(--indigo);text-decoration:none;display:inline-flex;align-items:center;gap:4px;margin-bottom:16px}
.alert-s{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--emerald);margin-bottom:14px}
@media(max-width:768px){.page-grid{grid-template-columns:1fr}.fr{grid-template-columns:1fr}}
.health-detail .fc{box-sizing:border-box;min-width:0;max-width:100%}
.health-detail .fg{min-width:0}
.health-detail .btn,.health-detail .back{min-height:44px}
.health-detail .info-row{gap:12px;overflow-wrap:anywhere}
.health-detail .iv{text-align:end}
.health-detail h1{font-size:17px;margin:0;overflow-wrap:anywhere}
.health-detail h2{margin:0}
.health-detail fieldset{border:0;padding:0;margin:0 0 16px;min-inline-size:0}
.health-detail legend{font-size:14px;font-weight:700;color:var(--midnight);margin-bottom:12px}
.health-detail fieldset+fieldset{border-top:1px solid var(--border);padding-top:12px}
@media(max-width:560px){.health-detail button[type=submit]{width:100%;justify-content:center}}
</style>
@endpush
@section('content')
<div class="health-detail">
@if(session('success'))<div class="alert-s" role="status">{{ session('success') }}</div>@endif
@if($errors->any())
    <div class="card cb" role="alert"><strong>Review the health record</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif
<a href="{{ route('health.index', ['q' => request()->query('q')]) }}" class="back">← Back to Health Records</a>
<div class="page-grid">
  <div>
    <div class="card">
      <div style="padding:20px;text-align:center;border-bottom:1px solid var(--border)">
        <div class="big-av">{{ strtoupper(substr($student->first_name,0,1)) }}</div>
        <h1>{{ $student->full_name }}</h1>
        <div style="font-size:12px;color:var(--slate-light);margin-top:3px">{{ $student->admission_number }}</div>
        <div style="font-size:11px;color:var(--slate);margin-top:3px">{{ optional(optional($student->currentClassArm)->classLevel)->name }} {{ optional($student->currentClassArm)->name }}</div>
      </div>
      <div style="padding:12px 16px">
        <div class="info-row"><span class="ik">Blood Group</span><span class="iv" style="color:var(--crimson)">{{ $record->blood_group ?? '—' }}</span></div>
        <div class="info-row"><span class="ik">Genotype</span><span class="iv">{{ $record->genotype ?? '—' }}</span></div>
        <div class="info-row"><span class="ik">Emergency</span><span class="iv" style="font-size:11px">{{ $record->emergency_contact_phone ?? '—' }}</span></div>
      </div>
    </div>
  </div>
  <div>
    <div class="card">
      <h2 class="ch">Health record</h2>
      <div class="cb">
        <form method="POST" action="{{ route('health.upsert', ['student' => $student, 'q' => request()->query('q')]) }}">
        @csrf
        <fieldset><legend>Medical information</legend>
        <div class="fr">
          <div class="fg"><label class="fl" for="health-blood_group">Blood Group</label>
            <select id="health-blood_group" name="blood_group" class="fc">
              <option value="">Unknown</option>
              @foreach(['A+','A-','B+','B-','O+','O-','AB+','AB-'] as $bg)<option value="{{ $bg }}" @selected(old('blood_group', $record->blood_group) === $bg)>{{ $bg }}</option>@endforeach
            </select>
          </div>
          <div class="fg"><label class="fl" for="health-genotype">Genotype</label>
            <select id="health-genotype" name="genotype" class="fc">
              <option value="">Unknown</option>
              @foreach(['AA','AS','SS','AC','SC'] as $g)<option value="{{ $g }}" @selected(old('genotype', $record->genotype) === $g)>{{ $g }}</option>@endforeach
            </select>
          </div>
        </div>
        <div class="fg"><label class="fl" for="health-allergies">Known Allergies</label><textarea id="health-allergies" name="allergies" class="fc" rows="2" placeholder="e.g. Penicillin, peanuts">{{ old('allergies', $record->allergies) }}</textarea></div>
        <div class="fg"><label class="fl" for="health-chronic_conditions">Chronic Conditions</label><textarea id="health-chronic_conditions" name="chronic_conditions" class="fc" rows="2" placeholder="e.g. Asthma, diabetes">{{ old('chronic_conditions', $record->chronic_conditions) }}</textarea></div>
        <div class="fg"><label class="fl" for="health-current_medications">Current Medications</label><textarea id="health-current_medications" name="current_medications" class="fc" rows="2">{{ old('current_medications', $record->current_medications) }}</textarea></div>
        <div class="fg"><label class="fl" for="health-disability">Disability / Special Needs</label><input type="text" id="health-disability" name="disability" class="fc" value="{{ old('disability', $record->disability) }}"></div>
        </fieldset>
        <fieldset><legend>Emergency and medical contacts</legend>
        <div class="fr">
          <div class="fg"><label class="fl" for="health-emergency_contact_name">Contact Name</label><input type="text" id="health-emergency_contact_name" name="emergency_contact_name" class="fc" value="{{ old('emergency_contact_name', $record->emergency_contact_name) }}"></div>
          <div class="fg"><label class="fl" for="health-emergency_contact_phone">Phone</label><input type="tel" id="health-emergency_contact_phone" name="emergency_contact_phone" class="fc" value="{{ old('emergency_contact_phone', $record->emergency_contact_phone) }}"></div>
          <div class="fg"><label class="fl" for="health-emergency_contact_relationship">Relationship</label><input type="text" id="health-emergency_contact_relationship" name="emergency_contact_relationship" class="fc" value="{{ old('emergency_contact_relationship', $record->emergency_contact_relationship) }}"></div>
          <div class="fg"><label class="fl" for="health-doctor_name">Doctor Name</label><input type="text" id="health-doctor_name" name="doctor_name" class="fc" value="{{ old('doctor_name', $record->doctor_name) }}"></div>
          <div class="fg"><label class="fl" for="health-doctor_phone">Doctor Phone</label><input type="tel" id="health-doctor_phone" name="doctor_phone" class="fc" value="{{ old('doctor_phone', $record->doctor_phone) }}"></div>
        </div>
        </fieldset>
        <div class="fg"><label class="fl" for="health-notes">Additional Notes</label><textarea id="health-notes" name="notes" class="fc" rows="2">{{ old('notes', $record->notes) }}</textarea></div>
        <button type="submit" class="btn btn-p">Save Health Record</button>
        </form>
      </div>
    </div>
  </div>
</div>
</div>
@endsection