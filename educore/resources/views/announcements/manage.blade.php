@extends('layouts.app')
@section('title','Manage Announcements')
@section('page-title','Announcements')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight);display:flex;align-items:center;justify-content:space-between}
table{width:100%;border-collapse:collapse}
thead th{font-size:10px;font-weight:700;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:8px 14px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border)}
tbody td{padding:11px 14px;border-bottom:1px solid var(--border);font-size:13px}
tbody tr:last-child td{border-bottom:none}tbody tr:hover td{background:#F8FAFC}
.btn{display:inline-flex;align-items:center;gap:5px;padding:7px 12px;font-size:11.5px;font-weight:600;font-family:inherit;border-radius:7px;border:none;cursor:pointer;text-decoration:none;transition:all 150ms}
.btn-p{background:var(--indigo);color:white}.btn-r{background:#FEF2F2;color:var(--crimson);border:1px solid #FECACA}.btn-g{background:#ECFDF5;color:var(--emerald);border:1px solid #A7F3D0}
.pri{display:inline-flex;font-size:10px;font-weight:600;padding:2px 7px;border-radius:20px}
.pri-normal{background:#F1F5F9;color:var(--slate)}.pri-important{background:#FFFBEB;color:var(--amber)}.pri-urgent{background:#FEF2F2;color:var(--crimson)}
.back{font-size:13px;color:var(--indigo);text-decoration:none;display:inline-flex;align-items:center;gap:4px;margin-bottom:16px}
.alert-s{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--emerald);margin-bottom:14px}
</style>
@endpush
@section('content')
<div class="communication-workspace">
@if(session('success'))<div class="alert-s">{{ session('success') }}</div>@endif
<a href="{{ route('announcements.index') }}" class="back">← Back to Board</a>
<div class="card">
    <div class="ch">All Announcements</div>
    <div class="tbl"><table class="finance-responsive-table" role="table">
        <thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Title</th><th scope="col" role="columnheader">Audience</th><th scope="col" role="columnheader">Priority</th><th scope="col" role="columnheader">Published</th><th scope="col" role="columnheader">Expires</th><th scope="col" role="columnheader">Status</th><th scope="col" role="columnheader">Actions</th></tr></thead>
        <tbody role="rowgroup">
        @forelse($announcements as $ann)
        <tr role="row">
            <td role="cell" data-label="Title"><strong>{{ $ann->title }}</strong><br><span style="font-size:11px;color:var(--slate-light)">{{ Str::limit(\App\Support\EduCoreRichText::plainText($ann->body),60) }}</span></td>
            <td role="cell" data-label="Audience" style="font-size:11px;text-transform:capitalize">{{ $ann->audience }}</td>
            <td role="cell" data-label="Priority"><span class="pri pri-{{ $ann->priority }}">{{ ucfirst($ann->priority) }}</span></td>
            <td role="cell" data-label="Published" style="font-size:11px">{{ \Carbon\Carbon::parse($ann->publish_date)->format('d M Y') }}</td>
            <td role="cell" data-label="Expires" style="font-size:11px">{{ $ann->expire_date ? \Carbon\Carbon::parse($ann->expire_date)->format('d M Y') : 'No expiry' }}</td>
            <td role="cell" data-label="Status"><strong>{{ $ann->is_published ? 'Published' : 'Draft' }}</strong></td>
            <td role="cell" data-label="Action">
                <details><summary>Actions</summary>
                    <form method="POST" action="{{ route('announcements.toggle', $ann) }}">
                        @csrf @method('PATCH')
                        <button type="submit" class="btn btn-p">{{ $ann->is_published ? 'Unpublish' : 'Publish' }}</button>
                    </form>
                <form method="POST" action="{{ route('announcements.destroy',$ann) }}" style="display:inline" onsubmit="return confirm('Delete?')">
                    @csrf @method('DELETE')
                    <button type="submit" class="btn btn-r">Delete announcement</button>
                </form>
                </details>
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="7" style="text-align:center;padding:30px;color:var(--slate-light)">No announcements</td></tr>
        @endforelse
        </tbody>
    </table></div>
    {{ $announcements->links() }}
</div>
</div>
@endsection