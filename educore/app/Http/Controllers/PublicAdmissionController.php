<?php
namespace App\Http\Controllers;

use App\Models\Admission;
use App\Models\AdmissionPortalSetting;
use App\Models\AdmissionDocument;
use App\Models\ClassLevel;
use App\Models\Tenant;
use App\Services\Payments\GatewayPaymentVerifier;
use App\Services\TenantUrlGenerator;
use Illuminate\Http\Request;
use Illuminate\Support\Str;
use Illuminate\Support\Facades\Storage;
use Illuminate\Support\Facades\Schema;
use Illuminate\Validation\Rule;

/**
 * PUBLIC Admissions Portal — NO AUTH REQUIRED
 * Access via: /apply/{school_slug}
 * Check status: /apply/{school_slug}/status/{application_number}
 */
class PublicAdmissionController extends Controller
{
    public function __construct(private readonly TenantUrlGenerator $tenantUrls)
    {
    }

    // ── Find tenant from slug ────────────────────────────────────────
    private function getTenant(string $slug): Tenant
    {
        return Tenant::where('slug', $slug)
            ->where('status', 'active')
            ->firstOrFail();
    }

    // ── Portal Landing Page ──────────────────────────────────────────
    public function landing(string $slug)
    {
        $tenant   = $this->getTenant($slug);
        $settings = AdmissionPortalSetting::where('tenant_id', $tenant->id)->first()
                    ?? new AdmissionPortalSetting(['is_open' => true]);

        $classLevels = ClassLevel::withoutTenantScope()
            ->where('tenant_id', $tenant->id)
            ->orderBy('name')->get();

        return view('portal.admissions.landing',
            compact('tenant', 'settings', 'classLevels'));
    }

    // ── Application Form ─────────────────────────────────────────────
    public function form(string $slug)
    {
        $tenant   = $this->getTenant($slug);
        $settings = AdmissionPortalSetting::where('tenant_id', $tenant->id)->first()
                    ?? new AdmissionPortalSetting(['is_open' => true]);

        if (!$settings->isCurrentlyOpen()) {
            return redirect()->away($this->tenantUrls->apply($tenant))
                ->with('error', 'The admissions portal is currently closed.');
        }

        $classLevels = ClassLevel::withoutTenantScope()
            ->where('tenant_id', $tenant->id)
            ->orderBy('name')->get();

        return view('portal.admissions.apply',
            compact('tenant', 'settings', 'classLevels'));
    }

    // ── Submit Application ───────────────────────────────────────────
    public function submit(Request $request, string $slug)
    {
        $tenant   = $this->getTenant($slug);
        $settings = AdmissionPortalSetting::where('tenant_id', $tenant->id)->first()
                    ?? new AdmissionPortalSetting(['is_open' => true]);

        if (!$settings->isCurrentlyOpen()) {
            return back()->withErrors(['error' => 'Admissions are currently closed.']);
        }

        $requiresPayment = $settings->application_fee > 0;
        if ($requiresPayment && !Schema::hasColumns('admissions', ['application_fee_due', 'application_fee_gateway', 'application_fee_paid_at'])) {
            report(new \RuntimeException('Admission fee migration is missing for public application submission.'));

            return back()->withInput()->withErrors([
                'error' => 'Applications with a fee are temporarily unavailable. Please try again later or contact the school.',
            ]);
        }

        $isBeginner = $request->boolean('is_beginner');
        $data = $request->validate([
            'first_name'                  => ['required','string','max:80'],
            'last_name'                   => ['required','string','max:80'],
            'other_names'                 => ['nullable','string','max:80'],
            'date_of_birth'               => ['required','date','before:today'],
            'gender'                      => ['required','in:male,female'],
            'religion'                    => ['nullable','string','max:50'],
            'state_of_origin'             => ['nullable','string','max:50', Rule::in(array_keys(\App\Data\NigeriaGeo::all()))],
            'lga_of_origin'               => [
                'nullable',
                'string',
                'max:100',
                Rule::in(\App\Data\NigeriaGeo::all()[$request->input('state_of_origin')]['lgas'] ?? []),
            ],
            'is_beginner'                 => ['required','boolean'],
            'nationality'                 => ['nullable','string','max:50'],
            'address'                     => ['required','string','max:300'],
            'applying_for_class_level_id' => [
                'required',
                'integer',
                Rule::exists('class_levels', 'id')->where(fn ($query) => $query->where('tenant_id', $tenant->id)),
            ],
            'previous_school'             => ['exclude_if:is_beginner,1', Rule::requiredIf(!$isBeginner), 'string','max:200'],
            'previous_class'              => ['exclude_if:is_beginner,1', 'nullable','string','max:50'],
            'guardian_name'               => ['required','string','max:120'],
            'guardian_phone'              => ['required','string','max:20'],
            'guardian_email'              => ['nullable','email','max:120'],
            'guardian_relationship'       => ['required','string'],
            'guardian_occupation'         => ['nullable','string','max:100'],
            'guardian_address'            => ['nullable','string','max:300'],
            'academic_year'               => ['nullable','string','max:20'],
            // Documents
            'passport_photo'              => [Rule::requiredIf((bool) $settings->require_passport), 'nullable','image','max:2048'],
            'birth_certificate'           => [Rule::requiredIf((bool) $settings->require_birth_cert), 'nullable','file','mimes:pdf,jpg,jpeg,png','max:4096'],
            'nin_document'                => ['nullable','file','mimes:pdf,jpg,jpeg,png','max:4096'],
            'last_report_card'            => ['exclude_if:is_beginner,1', Rule::requiredIf(!$isBeginner), 'file','mimes:pdf,jpg,jpeg,png','max:4096'],
            'transfer_letter'             => ['exclude_if:is_beginner,1', Rule::requiredIf(!$isBeginner), 'file','mimes:pdf,jpg,jpeg,png','max:4096'],
        ]);

        $documentTypes = [
            'passport_photo',
            'birth_certificate',
            'nin_document',
            'last_report_card',
            'transfer_letter',
        ];
        $recordData = $data;
        foreach ($documentTypes as $documentType) {
            unset($recordData[$documentType]);
        }

        // Generate unique application number
        $appNumber = 'APP-' . strtoupper($slug) . '-' . date('Y') . '-' . strtoupper(Str::random(6));
        $token     = Str::random(32);

        $admission = Admission::withoutTenantScope()->create([
            ...$recordData,
            'tenant_id'          => $tenant->id,
            'application_number' => $appNumber,
            'portal_token'       => $token,
            'application_date'   => today()->toDateString(),
            'status'             => 'pending',
            'source'             => 'portal',
            ...($requiresPayment ? [
                'payment_status' => 'pending',
                'application_fee_due' => $settings->application_fee,
            ] : []),
            'academic_year'      => $data['academic_year'] ?? $settings->academic_year,
            'nationality'        => $data['nationality'] ?? 'Nigerian',
        ]);

        // Store uploaded documents
        foreach ($documentTypes as $docType) {
            if ($request->hasFile($docType)) {
                $file = $request->file($docType);
                $path = $file->store("admissions/{$tenant->id}/{$admission->id}", 'public');
                AdmissionDocument::create([
                    'admission_id'  => $admission->id,
                    'tenant_id'     => $tenant->id,
                    'document_type' => $docType,
                    'file_path'     => $path,
                    'original_name' => $file->getClientOriginalName(),
                ]);
            }
        }

        try {
            $guardianContact = new \App\Models\Guardian([
                'first_name' => $data['guardian_name'],
                'email'      => $settings->notify_guardian_email ? ($data['guardian_email'] ?? null) : null,
                'phone'      => $settings->notify_guardian_sms ? ($data['guardian_phone'] ?? null) : null,
            ]);
            $guardianContact->tenant_id = $tenant->id;

            app(\App\Services\GuardianNotifier::class)->send(
                $guardianContact,
                'Application received — ' . $tenant->name,
                [
                    "Your application for {$data['first_name']} {$data['last_name']} has been received.",
                    "Application number: {$appNumber}",
                    'You can track your application status at any time using this number.',
                ],
                smsBody: "Dear {$data['guardian_name']}, your application for {$data['first_name']} {$data['last_name']} to {$tenant->name} has been received. App No: {$appNumber}.",
                actionLabel: 'Track Application',
                actionUrl: $this->tenantUrls->admissionStatus($tenant),
                schoolName: $tenant->name,
            );
        } catch (\Throwable $e) {
            \Illuminate\Support\Facades\Log::error('Admission-received guardian notification failed: ' . $e->getMessage());
        }

        try {
            if ($admission->payment_status !== 'pending') {
                $tenant->notifyAdmins(new \App\Notifications\Tenant\NewAdmissionApplicationNotification($admission));
            }
        } catch (\Throwable $e) {
            \Illuminate\Support\Facades\Log::error('New admission admin notification failed: ' . $e->getMessage());
        }

        // Auto-shortlist if configured
        if ($settings->auto_shortlist && $admission->payment_status !== 'pending') {
            $admission->update(['status' => 'shortlisted']);
        }

        return redirect()->away($this->tenantUrls->admissionSuccess($tenant, $appNumber));
    }

    private function checkout(Admission $admission, Tenant $tenant)
    {
        $settings = AdmissionPortalSetting::withoutTenantScope()->where('tenant_id', $tenant->id)->first();
        $config = $this->applicationGateway($tenant, $admission->application_fee_gateway);
        $amount = (float) ($admission->application_fee_due ?? $settings?->application_fee ?? 0);

        if (!$config || $amount <= 0) {
            return back()->withErrors(['error' => 'Online payment is unavailable. Contact the school with your application number.']);
        }

        if (!$admission->application_fee_gateway || !$admission->payment_reference) {
            $admission = \Illuminate\Support\Facades\DB::transaction(function () use ($admission, $config, $amount) {
                $record = Admission::withoutTenantScope()->lockForUpdate()->findOrFail($admission->id);
                if ($record->payment_status === 'pending' && !$record->transfer_reference && (!$record->application_fee_gateway || !$record->payment_reference)) {
                    $record->update([
                        'application_fee_gateway' => $record->application_fee_gateway ?? $config->gateway,
                        'application_fee_due' => $record->application_fee_due ?? $amount,
                        'payment_reference' => $record->payment_reference ?? 'APPFEE-'.Str::upper(Str::random(24)),
                    ]);
                }
                return $record;
            });
        }

        if ($admission->payment_status !== 'pending' || $admission->transfer_reference) {
            return redirect()->away($this->tenantUrls->admissionStatus($tenant));
        }

        $config = $this->applicationGateway($tenant, $admission->application_fee_gateway);
        if (!$config) {
            return back()->withErrors(['error' => 'Online payment is unavailable. Contact the school with your application number.']);
        }

        return response()->view('portal.admissions.pay-'.$config->gateway, [
            'admission' => $admission,
            'config' => $config,
            'reference' => $admission->payment_reference,
            'amount' => (float) $admission->application_fee_due,
            'email' => $admission->guardian_email ?: 'applicant@school.ng',
            'slug' => $tenant->slug,
        ])->header('Cache-Control', 'private, no-store');
    }

    private function applicationGateway(Tenant $tenant, ?string $gateway = null, bool $active = true)
    {
        return \App\Models\PaymentGatewayConfig::withoutTenantScope()->where('tenant_id', $tenant->id)
            ->whereIn('gateway', ['paystack', 'flutterwave'])
            ->when($gateway, fn ($query) => $query->where('gateway', $gateway))
            ->when($active, fn ($query) => $query->where('is_active', true))
            ->orderByDesc('is_active')->first();
    }

    public function feeCallback(Request $request)
    {
        $reference = $request->query('reference');
        abort_unless(is_string($reference) && preg_match('/^APPFEE-[A-Z0-9]{10,24}$/D', $reference), 404);

        $admission = Admission::withoutTenantScope()->where('source', 'portal')
            ->where('payment_reference', $reference)->firstOrFail();
        $tenant = Tenant::findOrFail($admission->tenant_id);
        $success = $this->tenantUrls->admissionSuccess($tenant, $admission->application_number);

        if ($admission->payment_status === 'paid') {
            return redirect()->away($success);
        }
        abort_unless($admission->payment_status === 'pending', 404);

        $settings = AdmissionPortalSetting::withoutTenantScope()->where('tenant_id', $tenant->id)->first();
        $amount = (float) ($admission->application_fee_due ?? $settings?->application_fee ?? 0);
        $config = $this->applicationGateway($tenant, $admission->application_fee_gateway, false);
        $verified = false;

        if ($config && $amount > 0) {
            try {
                $http = \Illuminate\Support\Facades\Http::withToken($config->secret_key)->timeout(12);
                if ($config->gateway === 'flutterwave') {
                    $transactionId = $request->query('transaction_id');
                    if (is_string($transactionId) && ctype_digit($transactionId)) {
                        $response = $http->get("https://api.flutterwave.com/v3/transactions/{$transactionId}/verify");
                        $verified = $response->successful()
                            && GatewayPaymentVerifier::flutterwave($response->json() ?: [], $reference, $amount);
                    }
                } else {
                    $response = $http->get("https://api.paystack.co/transaction/verify/{$reference}");
                    $verified = $response->successful()
                        && GatewayPaymentVerifier::paystack($response->json() ?: [], $reference, $amount);
                }
            } catch (\Illuminate\Http\Client\ConnectionException $exception) {
                report($exception);
            }
        }

        if (!$verified) {
            return redirect()->away($this->tenantUrls->admissionStatus($tenant))
                ->withErrors(['error' => 'Payment is not yet verified. Track your application to check or resume payment.']);
        }

        $updated = \Illuminate\Support\Facades\DB::transaction(function () use ($admission, $amount, $config, $settings) {
            $record = Admission::withoutTenantScope()->lockForUpdate()->findOrFail($admission->id);
            if ($record->payment_status !== 'pending') {
                return false;
            }
            $record->update([
                'payment_status' => 'paid',
                'application_fee_due' => $amount,
                'application_fee_gateway' => $config->gateway,
                'application_fee_paid_at' => now(),
                'status' => $settings?->auto_shortlist && $record->status === 'pending' ? 'shortlisted' : $record->status,
            ]);
            return true;
        });
        if ($updated) {
            try {
                $tenant->notifyAdmins(new \App\Notifications\Tenant\NewAdmissionApplicationNotification($admission->refresh()));
            } catch (\Throwable $exception) {
                report($exception);
            }
        }

        return redirect()->away($success)->with('success', 'Application fee verified.');
    }

    private function normalizedGuardianPhone(string $phone): string
    {
        $digits = preg_replace('/\D/', '', $phone);
        return strlen($digits) === 13 && str_starts_with($digits, '234')
            ? '0'.substr($digits, 3)
            : $digits;
    }

    // ── Success Page ─────────────────────────────────────────────────
    public function success(string $slug, string $appNumber)
    {
        $tenant    = $this->getTenant($slug);
        $admission = Admission::withoutTenantScope()
            ->where('tenant_id', $tenant->id)
            ->where('application_number', $appNumber)
            ->firstOrFail();
        return view('portal.admissions.success', compact('tenant', 'admission'));
    }

    // ── Application Status Check ─────────────────────────────────────
    public function statusForm(string $slug)
    {
        $tenant = $this->getTenant($slug);
        return view('portal.admissions.status-check', compact('tenant'));
    }

    public function checkStatus(Request $request, string $slug)
    {
        $tenant = $this->getTenant($slug);
        $request->validate([
            'application_number' => ['required','string'],
            'guardian_phone'     => ['required','string','max:30'],
            'action'             => ['nullable','in:pay,receipt,transfer'],
            'transfer_reference' => ['required_if:action,transfer','nullable','string','regex:/^[A-Za-z0-9][A-Za-z0-9._ -]{4,99}$/D'],
            'transfer_bank_id' => ['required_if:action,transfer','nullable','integer'],
        ]);

        $admission = Admission::withoutTenantScope()
            ->where('tenant_id', $tenant->id)
            ->where('application_number', strtoupper($request->application_number))
            ->first();

        $phone = $this->normalizedGuardianPhone($request->input('guardian_phone'));
        if (!$admission || strlen($phone) < 7 || !hash_equals($this->normalizedGuardianPhone((string) $admission->guardian_phone), $phone)) {
            return back()->withErrors(['error' => 'Application not found. Check your application number and phone number.']);
        }

        $settings = AdmissionPortalSetting::withoutTenantScope()->where('tenant_id', $tenant->id)->first();
        $bank = $settings?->transfer_bank_id ? \App\Models\SchoolBankSubaccount::withoutTenantScope()->where('tenant_id', $tenant->id)->where('is_active', true)->find($settings->transfer_bank_id) : null;
        if ($request->input('action') === 'transfer') {
            $reference = strtoupper(trim($request->input('transfer_reference')));
            $recorded = \Illuminate\Support\Facades\DB::transaction(function () use ($admission, $tenant, $bank, $reference, $request) {
                Tenant::lockForUpdate()->findOrFail($tenant->id);
                $record = Admission::withoutTenantScope()->lockForUpdate()->findOrFail($admission->id);
                if (!$bank || (int) $bank->id !== $request->integer('transfer_bank_id') || $record->payment_status !== 'pending'
                    || !$record->application_fee_due || $record->payment_reference || $record->transfer_reference
                    || in_array($record->status, ['withdrawn', 'rejected'], true)
                    || Admission::withoutTenantScope()->where('tenant_id', $tenant->id)->where('transfer_reference', $reference)->exists()) {
                    return false;
                }
                $record->update(['transfer_reference' => $reference, 'transfer_bank_id' => $bank->id]);
                return true;
            });
            if (!$recorded) {
                return back()->withErrors(['payment' => 'Transfer could not be recorded. Check the reference or contact the school if you already started online checkout.']);
            }
            $admission->refresh();
        }

        if ($request->input('action') === 'pay' && !$admission->transfer_reference && $admission->payment_status === 'pending' && !in_array($admission->status, ['withdrawn', 'rejected'], true)) {
            return $this->checkout($admission, $tenant);
        }
        if ($request->input('action') === 'receipt' && $admission->payment_status === 'paid' && $admission->application_fee_paid_at) {
            $response = app('dompdf.wrapper')->loadView('portal.admissions.fee-receipt', compact('tenant', 'admission'))
                ->setPaper('a4')->download('Application-fee-receipt-'.$admission->id.'.pdf');
            $response->headers->set('Cache-Control', 'private, no-store');
            return $response;
        }

        $documents = AdmissionDocument::where('tenant_id', $tenant->id)->where('admission_id', $admission->id)->get();
        $classLevel = ClassLevel::withoutTenantScope()->find($admission->applying_for_class_level_id);

        return response()->view('portal.admissions.status', compact('tenant', 'admission', 'documents', 'classLevel', 'phone', 'bank'))
            ->header('Cache-Control', 'private, no-store');
    }

    // ── Admin: Portal Settings ───────────────────────────────────────
    public function portalSettings()
    {
        $tenant   = auth()->user()->tenant;
        $settings = AdmissionPortalSetting::firstOrCreate(
            ['tenant_id' => $tenant->id],
            ['is_open' => false, 'academic_year' => date('Y') . '/' . (date('Y') + 1)]
        );
        $banks = \App\Models\SchoolBankSubaccount::withoutTenantScope()->where('tenant_id', $tenant->id)->where('is_active', true)->orderBy('purpose_name')->get();
        return view('admissions.portal-settings', compact('settings', 'banks'));
    }

    public function savePortalSettings(Request $request)
    {
        $tenantId = $request->user()->tenant_id;
        $data = $request->validate([
            'is_open'              => ['boolean'],
            'opens_on'             => ['nullable','date'],
            'closes_on'            => ['nullable','date','after_or_equal:opens_on'],
            'academic_year'        => ['nullable','string','max:20'],
            'transfer_bank_id' => ['nullable', 'integer', Rule::exists('school_bank_subaccounts', 'id')->where(fn ($query) => $query->where('tenant_id', $tenantId)->where('is_active', true))],
            'application_fee'      => ['nullable','numeric','min:0'],
            'welcome_message'      => ['nullable','string','max:1000'],
            'requirements'         => ['nullable','string'],
            'require_passport'     => ['boolean'],
            'require_birth_cert'   => ['boolean'],
            'require_report_card'  => ['boolean'],
            'notify_guardian_sms'  => ['boolean'],
            'notify_guardian_email'=> ['boolean'],
            'auto_shortlist'       => ['boolean'],
            'footer_note'          => ['nullable','string','max:500'],
        ]);

        foreach (['is_open','require_passport','require_birth_cert',
                  'require_report_card','notify_guardian_sms',
                  'notify_guardian_email','auto_shortlist'] as $bool) {
            $data[$bool] = $request->boolean($bool);
        }

        AdmissionPortalSetting::updateOrCreate(
            ['tenant_id' => auth()->user()->tenant_id],
            $data
        );

        return back()->with('success', 'Admission portal settings saved.');
    }

    // ── Admin: List by portal source ────────────────────────────────
    public function portalApplications(Request $request)
    {
        $applications = Admission::where('source', 'portal')
            ->latest()->paginate(25);
        $settings = AdmissionPortalSetting::where('tenant_id', auth()->user()->tenant_id)->first();
        $portalUrl = $this->tenantUrls->apply(auth()->user()->tenant);
        $portalStats = [
            'pending'     => Admission::where('source','portal')->where('status','pending')->count(),
            'shortlisted' => Admission::where('source','portal')->where('status','shortlisted')->count(),
            'admitted'    => Admission::where('source','portal')->where('status','admitted')->count(),
            'rejected'    => Admission::where('source','portal')->where('status','rejected')->count(),
        ];
        return view('admissions.portal-list',
            compact('applications', 'settings', 'portalUrl', 'portalStats'));
    }

}

