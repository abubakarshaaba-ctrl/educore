@extends('layouts.app')
@section('title','Library Loans')
@section('page-title','Library — Loans & Returns')
@push('styles')
<style>
.page-grid{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,340px);gap:16px}
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:14px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.cb{padding:16px}
table{width:100%;border-collapse:collapse}
thead th{font-size:10px;font-weight:700;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:8px 14px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border)}
tbody td{padding:10px 14px;border-bottom:1px solid var(--border);font-size:12.5px}
tbody tr:last-child td{border-bottom:none}tbody tr:hover td{background:#F8FAFC}
.btn{display:inline-flex;align-items:center;gap:5px;padding:8px 14px;font-size:13px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;transition:all 150ms;width:100%;justify-content:center}
.btn-p{background:var(--indigo);color:white}.btn-g{background:var(--emerald);color:white}
.btn-sm{padding:4px 10px;font-size:11px;width:auto}
.badge{display:inline-flex;font-size:10px;font-weight:600;padding:2px 7px;border-radius:20px}
.b-issued{background:#EFF6FF;color:var(--indigo)}.b-returned{background:#ECFDF5;color:var(--emerald)}.b-overdue{background:#FEF2F2;color:var(--crimson)}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%;transition:border 200ms}
.fc:focus{border-color:var(--indigo);background:white}
.back-link{font-size:13px;color:var(--indigo);text-decoration:none;font-weight:500;display:inline-flex;align-items:center;gap:4px;margin-bottom:16px}
.alert-s{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--emerald);margin-bottom:14px}
@media(max-width:1060px){.page-grid{grid-template-columns:1fr}}
.library-workspace .fc{min-width:0;max-width:100%;box-sizing:border-box}
.library-workspace .btn{min-height:44px}
.library-workspace h1,.library-workspace h2{margin:0}
.library-heading{display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;margin-bottom:16px}
.library-heading p{margin:4px 0;color:#475569}
.library-pagination{padding:12px 16px}
.library-loan-filter{display:flex;gap:10px;align-items:center;flex-wrap:wrap}
.library-loan-filter select{width:auto;flex:1;min-width:120px}
</style>
@endpush
@section('content')
<div class="library-workspace">
@if($errors->any())
    <div class="card" role="alert" style="padding:16px"><strong>Review the library information</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif
@if(session('success'))<div class="alert-s">{{ session('success') }}</div>@endif
<a href="{{ route('library.index') }}" class="back-link">← Back to Library</a>
<header class="library-heading">
    <div><h1>Loans &amp; returns</h1><p>Issue available copies and record returns.</p></div>
    <a class="btn btn-p btn-sm" href="#library-issue">Issue book</a>
</header>
<div class="page-grid">
  <div>
    <div class="card">
      <h2 class="ch">Loan register</h2>
      <form method="GET" class="cb library-loan-filter">
        <label class="fl" for="loan-status">Loan status</label>
        <select class="fc" id="loan-status" name="status">
            <option value="">All statuses</option>
            @foreach(['issued', 'overdue', 'returned'] as $status)
                <option value="{{ $status }}" @selected(request()->query('status') === $status)>{{ ucfirst($status) }}</option>
            @endforeach
        </select>
        <button class="btn btn-p btn-sm" type="submit">Filter</button>
      </form>
      <div class="tbl"><table class="finance-responsive-table" role="table">
        <thead role="rowgroup"><tr role="row">
            <th scope="col" role="columnheader">Book</th>
            <th scope="col" role="columnheader">Student</th>
            <th scope="col" role="columnheader">Issued</th>
            <th scope="col" role="columnheader">Due</th>
            <th scope="col" role="columnheader">Status</th>
            <th scope="col" role="columnheader">Action</th>
        </tr></thead>
        <tbody role="rowgroup">
        @forelse($loans as $loan)
        <tr role="row">
            <td role="cell" data-label="Book"><strong>{{ optional($loan->book)->title }}</strong></td>
            <td role="cell" data-label="Student">{{ optional($loan->student)->full_name ?? '—' }}</td>
            <td role="cell" data-label="Issued" style="font-size:11px">{{ \Carbon\Carbon::parse($loan->issue_date)->format('d M Y') }}</td>
            <td role="cell" data-label="Due" style="font-size:11px;color:{{ $loan->status==='overdue'?'var(--crimson)':'' }}">{{ \Carbon\Carbon::parse($loan->due_date)->format('d M Y') }}</td>
            <td role="cell" data-label="Status"><span class="badge b-{{ $loan->status }}">{{ ucfirst($loan->status) }}</span></td>
            <td role="cell" data-label="Action">
                @if(in_array($loan->status, ['issued', 'overdue'], true))
                <form method="POST" action="{{ route('library.return',$loan) }}">
                    @csrf @method('PATCH')
                    <button type="submit" class="btn btn-g btn-sm">Return</button>
                </form>
                @endif
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="6" style="text-align:center;padding:30px;color:var(--slate-light)">No loans found</td></tr>
        @endforelse
        </tbody>
      </table></div>
      @if($loans->hasPages())<div class="library-pagination">{{ $loans->links() }}</div>@endif
    </div>
  </div>
  <div>
    <div class="card" id="library-issue">
      <h2 class="ch">Issue book</h2>
      <div class="cb">
        <form method="POST" action="{{ route('library.issue') }}">
          @csrf
          <div class="fg"><label class="fl" for="library-book_id">Book *</label>
            <select id="library-book_id" name="book_id" class="fc" required>
                <option value="">Select book</option>
                @foreach($books as $b)<option value="{{ $b->id }}" @selected((string) old('book_id') === (string) $b->id)>{{ $b->title }} ({{ $b->available_copies }} avail.)</option>@endforeach
            </select>
          </div>
          <div class="fg"><label class="fl" for="library-student_id">Student *</label>
            <select id="library-student_id" name="student_id" class="fc" required>
                <option value="">Select student</option>
                @foreach($students as $s)<option value="{{ $s->id }}" @selected((string) old('student_id') === (string) $s->id)>{{ $s->full_name }} - {{ $s->admission_number }}</option>@endforeach
            </select>
          </div>
          <div class="fg"><label class="fl" for="library-due_date">Due Date *</label><input type="date" id="library-due_date" name="due_date" class="fc" required min="{{ today()->addDay()->toDateString() }}" value="{{ old('due_date', today()->addDays(14)->toDateString()) }}"></div>
          <button type="submit" class="btn btn-p">Issue Book</button>
        </form>
      </div>
    </div>
  </div>
</div>
</div>
@endsection