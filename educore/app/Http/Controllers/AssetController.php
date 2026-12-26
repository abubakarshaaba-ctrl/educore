<?php

namespace App\Http\Controllers;

use App\Models\SchoolAsset;
use App\Models\User;
use Illuminate\Http\Request;

class AssetController extends Controller
{
    public function index(Request $request)
    {
        $search = trim($request->string('q')->limit(150, '')->toString());
        $status = $request->string('status')->toString();
        $editing = $request->filled('edit') ? SchoolAsset::where('tenant_id', $request->user()->tenant_id)->findOrFail($request->integer('edit')) : null;

        $assets = SchoolAsset::with('assignedTo')
            ->when($status !== '', fn ($query) => $query->where('status', $status))
            ->when($search !== '', fn ($query) => $query->where(function ($query) use ($search) {
                $query->where('name', 'like', "%{$search}%")
                    ->orWhere('serial_number', 'like', "%{$search}%")
                    ->orWhere('location', 'like', "%{$search}%");
            }))
            ->latest()
            ->paginate(25)
            ->appends(array_filter(['q' => $search, 'status' => $status], fn ($value) => $value !== ''));

        $staff = User::activeStaff(auth()->user()->tenant_id)->orderBy('name')->get();

        return view('assets.index', compact('assets', 'staff', 'search', 'status', 'editing'));
    }

    public function store(Request $request)
    {
        $data = $this->validateAsset($request);

        SchoolAsset::create($data);

        return back()->with('success', 'Asset added to inventory.');
    }

    public function update(Request $request, SchoolAsset $asset)
    {
        abort_unless((int) $asset->tenant_id === (int) $request->user()->tenant_id, 404);
        $data = $this->validateAsset($request, $asset);

        $asset->update($data);

        return redirect()->route('inventory.index')->with('success', 'Asset updated.');
    }

    public function destroy(SchoolAsset $asset)
    {
        abort_unless((int) $asset->tenant_id === (int) auth()->user()->tenant_id, 404);
        $asset->delete();
        return back()->with('success', 'Asset removed.');
    }

    private function validateAsset(Request $request, ?SchoolAsset $asset = null): array
    {
        return $request->validate([
            'name'           => [...($asset ? ['sometimes'] : []), 'required', 'string', 'max:150'],
            'category'       => ['nullable', 'string', 'max:100'],
            'serial_number'  => ['nullable', 'string', 'max:100'],
            'location'       => ['nullable', 'string', 'max:150'],
            'assigned_to'    => ['nullable', 'integer', function ($attribute, $value, $fail) use ($request, $asset) {
                if ($asset && (string) $asset->assigned_to === (string) $value) {
                    return;
                }

                if (!User::activeStaff($request->user()->tenant_id)->whereKey($value)->exists()) {
                    $fail('Choose an active staff member from your school.');
                }
            }],
            'purchase_date'  => ['nullable', 'date'],
            'purchase_cost'  => ['nullable', 'numeric', 'min:0', 'max:9999999999.99', 'decimal:0,2'],
            'condition'      => ['required', 'in:new,good,fair,poor,damaged'],
            'status'         => ['required', 'in:in_use,in_storage,under_repair,disposed'],
            'notes'          => ['nullable', 'string'],
        ]);
    }
}
