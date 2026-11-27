<?php

namespace App\Http\Controllers;

use App\Models\VisitorLog;
use Illuminate\Http\Request;

class VisitorLogController extends Controller
{
    public function index(Request $request)
    {
        $search = trim($request->string('q')->limit(150, '')->toString());
        $status = $request->string('status')->toString();
        $visitors = VisitorLog::query()
            ->when($status === 'in', fn ($query) => $query->whereNull('check_out_at'))
            ->when($status === 'out', fn ($query) => $query->whereNotNull('check_out_at'))
            ->when($search !== '', fn ($query) => $query->where(fn ($fields) => $fields
                ->where('visitor_name', 'like', "%{$search}%")
                ->orWhere('badge_number', 'like', "%{$search}%")
                ->orWhere('host_name', 'like', "%{$search}%")))
            ->latest('check_in_at')->orderByDesc('id')->paginate(25)->withQueryString();
        $checkedIn = VisitorLog::whereNull('check_out_at')->count();

        return view('visitors.index', compact('visitors', 'checkedIn', 'search', 'status'));
    }

    public function store(Request $request)
    {
        $data = $request->validate([
            'visitor_name' => ['required', 'string', 'max:150'],
            'phone'        => ['nullable', 'string', 'max:30'],
            'purpose'      => ['nullable', 'string', 'max:200'],
            'host_name'    => ['nullable', 'string', 'max:150'],
            'badge_number' => ['nullable', 'string', 'max:40'],
        ]);

        $data['check_in_at'] = now();
        $data['recorded_by'] = auth()->id();

        VisitorLog::create($data);

        return back()->with('success', 'Visitor checked in.');
    }

    public function checkOut(VisitorLog $visitor)
    {
        abort_unless((int) $visitor->tenant_id === (int) auth()->user()->tenant_id, 404);
        $updated = VisitorLog::whereKey($visitor->id)->whereNull('check_out_at')
            ->update(['check_out_at' => now()]);

        if (!$updated) {
            return back()->with('error', 'This visitor has already checked out.');
        }

        return back()->with('success', 'Visitor checked out.');
    }
}
