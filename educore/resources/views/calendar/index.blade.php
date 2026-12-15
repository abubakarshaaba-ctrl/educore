@extends('layouts.app')
@section('title','Academic Calendar')
@section('page-title','Academic Calendar')
@push('styles')
<style>
.page-grid{display:grid;grid-template-columns:1fr 340px;gap:16px}.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden}.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}.cb{padding:16px}.event-list{padding:0}.event-item{display:flex;align-items:flex-start;gap:12px;padding:12px 18px;border-bottom:1px solid var(--border);transition:background 150ms}.event-item:last-child{border-bottom:none}.event-item:hover{background:#F8FAFC}.event-dot{width:12px;height:12px;border-radius:50%;flex-shrink:0;margin-top:3px}.event-title{font-size:13px;font-weight:600;color:var(--midnight)}.event-date{font-size:11px;color:var(--slate-light);margin-top:2px}.event-type{font-size:10px;font-weight:600;padding:2px 7px;border-radius:20px;margin-top:3px;display:inline-block}.type-holiday{background:#FEF2F2;color:var(--crimson)}.type-exam{background:#EFF6FF;color:var(--indigo)}.type-pta{background:#F5F3FF;color:#7C3AED}.type-event{background:#ECFDF5;color:var(--emerald)}.type-resumption{background:#FFFBEB;color:var(--amber)}.type-closing{background:#FEF2F2;color:var(--crimson)}.type-other{background:#F1F5F9;color:var(--slate)}.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%;transition:border 200ms;resize:vertical}.fc:focus{border-color:var(--indigo);background:white}.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;width:100%;justify-content:center}.btn-p{background:var(--indigo);color:white}.alert-s{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--emerald);margin-bottom:14px}.notice-note{background:#EFF6FF;border:1px solid #BFDBFE;border-radius:8px;padding:10px 12px;font-size:12px;color:#1E40AF;line-height:1.5;margin-bottom:14px}@media(max-width:768px){.page-grid{grid-template-columns:1fr}}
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
@if(session('success'))<div class="alert-s">{{ session('success') }}</div>@endif
<header class="communication-heading"><div><h1>School calendar</h1><p>Review event dates and notices for the current session.</p></div>
@if(auth()->user()->canManage('calendar'))<a class="btn btn-p" style="width:auto" href="#calendar-create">Create event</a>@endif
</header>
<div class="page-grid">
<div class="card"><div class="ch">Calendar Events — {{ optional($current)->name ?? 'Current Session' }}</div><div class="event-list">
@forelse($events as $event)
<div class="event-item"><div class="event-dot" style="background:{{ $event->color }}"></div><div style="flex:1"><div class="event-title">{{ $event->title }}</div><div class="event-date">{{ \Carbon\Carbon::parse($event->start_date)->format('d M Y') }}@if($event->end_date && $event->end_date !== $event->start_date) → {{ \Carbon\Carbon::parse($event->end_date)->format('d M Y') }}@endif</div>@if($event->description)<div style="font-size:12px;color:var(--slate);margin-top:5px;line-height:1.45">{{ $event->description }}</div>@endif<span class="event-type type-{{ $event->type }}">{{ ucfirst($event->type) }}</span>@if($event->is_public)<span class="event-type" style="background:#ECFDF5;color:#047857;margin-left:4px">Notice published</span>@endif</div>@if(auth()->user()->canManage('calendar'))<form method="POST" action="{{ route('calendar.destroy',$event) }}">@csrf @method('DELETE')<button type="submit" style="background:none;border:none;color:var(--slate-light);cursor:pointer;font-size:16px" onclick="return confirm('Delete this event?')" aria-label="Delete event">×</button></form>@endif</div>
@empty<div style="padding:40px;text-align:center;color:var(--slate-light)">No events in this session.</div>@endforelse
</div></div>
<div><div class="card"><div class="ch" id="calendar-create">Create event</div><div class="cb">
@if(auth()->user()->canManage('calendar'))
<div class="notice-note">Published events also appear as read-only Notices for recipients. Events do not require replies or RSVP.</div>
<form method="POST" action="{{ route('calendar.store') }}">@csrf
<div class="fg"><label class="fl" for="calendar-title">Title *</label><input type="text" id="calendar-title" name="title" value="{{ old('title') }}" class="fc" maxlength="150" required placeholder="e.g. First Term Examination"></div>
<div class="fg"><label class="fl" for="calendar-description">Description</label><textarea id="calendar-description" name="description" class="fc" rows="4" placeholder="Event details for the notice">{{ old('description') }}</textarea></div>
<div class="fg"><label class="fl" for="calendar-type">Type *</label><select id="calendar-type" name="type" class="fc"><option value="event" @selected(old('type', 'event') === 'event')>Event</option><option value="holiday" @selected(old('type', 'event') === 'holiday')>Holiday</option><option value="exam" @selected(old('type', 'event') === 'exam')>Examination</option><option value="pta" @selected(old('type', 'event') === 'pta')>PTA Meeting</option><option value="resumption" @selected(old('type', 'event') === 'resumption')>Resumption</option><option value="closing" @selected(old('type', 'event') === 'closing')>Closing</option><option value="other" @selected(old('type', 'event') === 'other')>Other</option></select></div>
<div class="fg"><label class="fl" for="calendar-start_date">Start Date *</label><input type="date" id="calendar-start_date" name="start_date" value="{{ old('start_date') }}" class="fc" required></div><div class="fg"><label class="fl" for="calendar-end_date">End Date</label><input type="date" id="calendar-end_date" name="end_date" value="{{ old('end_date') }}" class="fc"></div>
<div class="fg"><label class="fl">Colour</label><div style="display:flex;gap:8px;flex-wrap:wrap">@foreach(['#2563EB'=>'Blue','#DC2626'=>'Red','#059669'=>'Green','#D97706'=>'Amber','#7C3AED'=>'Purple','#0891B2'=>'Cyan'] as $hex=>$name)<label style="cursor:pointer;display:flex;flex-direction:column;align-items:center;gap:2px;font-size:9px;color:var(--slate)"><input type="radio" name="color" value="{{ $hex }}" @checked(old('color', '#2563EB') === $hex)><span style="width:22px;height:22px;border-radius:50%;background:{{ $hex }};display:block;border:2px solid transparent"></span>{{ $name }}</label>@endforeach</div></div>
<input type="hidden" name="session_id" value="{{ optional($current)->id }}"><input type="hidden" name="is_public" value="0">
<label class="fl"><input type="checkbox" name="is_public" value="1" @checked(old('is_public', true))> Publish as a notice</label>
<button type="submit" class="btn btn-p">Create event</button>
</form>
@else<div style="background:#F8FAFC;border:1px solid var(--border);border-radius:8px;padding:20px;text-align:center;font-size:13px;color:var(--slate-light)">You can view calendar events but cannot add or modify them.</div>@endif
</div></div></div>
</div>
</div>
@endsection
