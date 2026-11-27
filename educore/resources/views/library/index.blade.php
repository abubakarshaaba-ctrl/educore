@extends('layouts.app')
@section('title','Library')
@section('page-title','Library')
@push('styles')
<style>
.ph{display:flex;align-items:center;justify-content:space-between;margin-bottom:16px;flex-wrap:wrap;gap:10px}
.sg{display:grid;grid-template-columns:repeat(4,1fr);gap:12px;margin-bottom:16px}
.sc{background:white;border:1px solid var(--border);border-radius:10px;padding:14px 16px;text-align:center}
.sv{font-size:22px;font-weight:800;letter-spacing:-0.02em}.sl{font-size:10px;font-weight:600;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;margin-top:2px}
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:14px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight);display:flex;align-items:center;justify-content:space-between}
table{width:100%;border-collapse:collapse}
thead th{font-size:10px;font-weight:700;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:8px 14px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border)}
tbody td{padding:10px 14px;border-bottom:1px solid var(--border);font-size:13px}
tbody tr:last-child td{border-bottom:none}tbody tr:hover td{background:#F8FAFC}
.btn{display:inline-flex;align-items:center;gap:5px;padding:8px 14px;font-size:12.5px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;text-decoration:none;transition:all 150ms}
.btn-p{background:var(--indigo);color:white}.btn-sm{padding:4px 10px;font-size:11px}
.badge{display:inline-flex;font-size:10px;font-weight:600;padding:2px 7px;border-radius:20px}
.bg{background:#ECFDF5;color:var(--emerald)}.br{background:#FEF2F2;color:var(--crimson)}.ba{background:#FFFBEB;color:var(--amber)}
.filter-bar{background:white;border:1px solid var(--border);border-radius:10px;padding:12px 16px;margin-bottom:14px;display:flex;gap:12px;align-items:flex-end;flex-wrap:wrap}
.fg{display:flex;flex-direction:column;gap:4px}.fl{font-size:10px;font-weight:700;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:8px 11px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none}
.alert-s{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--emerald);margin-bottom:14px}
@media(max-width:1024px){.sg{grid-template-columns:repeat(2,1fr)}}
.library-workspace .fc{min-width:0;max-width:100%;box-sizing:border-box}
.library-workspace .btn{min-height:44px}
.library-workspace h1,.library-workspace h2{margin:0}
.library-heading{display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;margin-bottom:16px}
.library-heading p{margin:4px 0;color:#475569}
.library-pagination{padding:12px 16px}
.library-book-fields{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px}
.library-condition{color:#475569;font-size:12px}
@media(max-width:600px){.library-book-fields{grid-template-columns:minmax(0,1fr)}.filter-bar .fg{width:100%}}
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
<header class="library-heading">
    <div><h1>Library catalogue</h1><p>Find books, shelf locations, and available copies.</p></div>
    <a href="{{ route('library.loans') }}" class="btn btn-p">Loans &amp; returns</a>
</header>
<div class="sg">
    <div class="sc"><div class="sv" style="color:var(--indigo)">{{ $stats['total_books'] }}</div><div class="sl">Total Copies</div></div>
    <div class="sc"><div class="sv" style="color:var(--emerald)">{{ $stats['available'] }}</div><div class="sl">Available</div></div>
    <div class="sc"><div class="sv" style="color:var(--amber)">{{ $stats['issued'] }}</div><div class="sl">On loan</div></div>
    <div class="sc"><div class="sv" style="color:var(--crimson)">{{ $stats['overdue'] }}</div><div class="sl">Overdue</div></div>
</div>
<form method="GET">
<div class="filter-bar">
    <div class="fg"><label class="fl" for="library-search">Search books</label><input id="library-search" type="search" name="search" class="fc" value="{{ $search }}" placeholder="Title, author, or ISBN"></div>
    <div class="fg"><label class="fl" for="library-filter-category">Category</label>
        <select id="library-filter-category" name="category" class="fc">
            <option value="">All</option>
            @foreach($categories as $cat)<option value="{{ $cat }}" {{ $category===$cat?'selected':'' }}>{{ ucfirst(str_replace('_',' ',$cat)) }}</option>@endforeach
        </select>
    </div>
    <button type="submit" class="btn btn-p">Search</button>
</div>
</form>
<div class="card">
    <div class="ch">Book inventory <a href="#add-book" class="btn btn-p btn-sm">Add book</a></div>
    <div class="tbl"><table class="finance-responsive-table" role="table">
        <thead role="rowgroup"><tr role="row">
            <th scope="col" role="columnheader">Title</th>
            <th scope="col" role="columnheader">Author</th>
            <th scope="col" role="columnheader">Category</th>
            <th scope="col" role="columnheader" data-numeric>Copies</th>
            <th scope="col" role="columnheader" data-numeric>Available</th>
            <th scope="col" role="columnheader">Shelf location</th>
        </tr></thead>
        <tbody role="rowgroup">
        @forelse($books as $book)
        <tr role="row">
            <td role="cell" data-label="Title"><strong>{{ $book->title }}</strong>@if($book->isbn)<br><span style="font-size:10px;color:var(--slate-light)">ISBN: {{ $book->isbn }}</span>@endif</td>
            <td role="cell" data-label="Author">{{ $book->author }}</td>
            <td role="cell" data-label="Category" style="text-transform:capitalize;font-size:11px">{{ str_replace('_',' ',$book->category) }}</td>
            <td role="cell" data-label="Copies" data-numeric>{{ $book->total_copies }}</td>
            <td role="cell" data-label="Available" data-numeric><span class="badge {{ $book->available_copies>0?'bg':'br' }}">{{ $book->available_copies }}</span></td>
            <td role="cell" data-label="Shelf location">{{ $book->location ?: '—' }}@if($book->condition)<div class="library-condition">{{ ucfirst($book->condition) }} condition</div>@endif</td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="6" style="text-align:center;padding:30px;color:var(--slate-light)">{{ $search !== '' || $category !== '' ? 'No books match your filters.' : 'No books in the library yet.' }}</td></tr>
        @endforelse
        </tbody>
    </table></div>
    @if($books->hasPages())<div class="library-pagination">{{ $books->links() }}</div>@endif
</div>
<div class="card" id="add-book">
    <div class="ch">Add a book</div>
    <div style="padding:16px">
        <form method="POST" action="{{ route('library.books.store') }}">
        @csrf
        <div class="library-book-fields">
            <div class="fg"><label class="fl" for="library-title">Title *</label><input type="text" id="library-title" name="title" value="{{ old('title') }}" class="fc" required></div>
            <div class="fg"><label class="fl" for="library-author">Author *</label><input type="text" id="library-author" name="author" value="{{ old('author') }}" class="fc" required></div>
            <div class="fg"><label class="fl" for="library-isbn">ISBN</label><input type="text" id="library-isbn" name="isbn" value="{{ old('isbn') }}" class="fc"></div>
            <div class="fg"><label class="fl" for="library-category">Category *</label>
                <select id="library-category" name="category" class="fc" required>
                    @foreach($categories as $cat)<option value="{{ $cat }}" @selected(old('category') === $cat)>{{ ucfirst(str_replace('_',' ',$cat)) }}</option>@endforeach
                </select>
            </div>
            <div class="fg"><label class="fl" for="library-total_copies">Total Copies *</label><input type="number" id="library-total_copies" name="total_copies" class="fc" value="{{ old('total_copies', 1) }}" min="1" required></div>
            <div class="fg"><label class="fl" for="library-location">Location</label><input type="text" id="library-location" name="location" value="{{ old('location') }}" class="fc" placeholder="Shelf/Rack"></div>
        </div>
        <button type="submit" class="btn btn-p" style="width:auto;margin-top:8px">Add book</button>
        </form>
    </div>
</div>
</div>
@endsection