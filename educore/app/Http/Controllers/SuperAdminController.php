<?php

namespace App\Http\Controllers;

use App\Models\Student;
use App\Models\AuditLog;
use App\Models\ApiToken;
use App\Models\PlatformSetting;
use App\Models\StaffWorkHistory;
use App\Models\Tenant;
use App\Models\User;
use App\Services\Auth\AdministrativePasswordResetService;
use App\Services\Auth\AuthAuditLogger;
use App\Services\StaffIdGenerator;
use App\Services\TenantHostResolver;
use App\Services\TenantOnboardingService;
use App\Services\TenantUrlGenerator;
use App\Services\Notifications\PlatformAdminAlertService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Schema;
use Illuminate\Validation\Rule;
use Illuminate\Validation\ValidationException;
use Illuminate\Support\Str;

class SuperAdminController extends Controller
{
    private function guard(): void
    {
        abort_unless(auth()->user()?->is_super_admin, 403, 'Super Admin access required.');
    }

    // ═══════════════════════════════════════════════════════════════
    // DASHBOARD
    // ═══════════════════════════════════════════════════════════════
    public function dashboard()
    {
        $this->guard();

        $stats = [
            'tenants'           => Tenant::count(),
            'active'            => Tenant::where('status', 'active')->count(),
            'expired'           => Tenant::where('status', 'subscription_expired')->count(),
            'suspended'         => Tenant::where('status', 'suspended')->count(),
            'pending'           => Tenant::where('status', 'pending')->count(),
            'total_students'    => Student::withoutTenantScope()->count(),
            'total_users'       => User::whereNotNull('tenant_id')->count(),
            'revenue_this_month'=> DB::table('platform_payments')->whereNull('platform_payments.reversed_at')
                                     ->where('status', 'confirmed')
                                     ->whereMonth('paid_at', now()->month)->whereYear('paid_at', now()->year)
                                     ->whereYear('paid_at', now()->year)
                                     ->sum(DB::raw('platform_payments.amount - platform_payments.refunded_amount')),
            'revenue_total'     => DB::table('platform_payments')->whereNull('platform_payments.reversed_at')
                                     ->where('status', 'confirmed')
                                     ->sum(DB::raw('platform_payments.amount - platform_payments.refunded_amount')),
            'expiring_soon'     => Tenant::where('subscription_expires_at', '<=', now()->addDays(14))
                                         ->where('subscription_expires_at', '>=', now())
                                         ->count(),
        ];

        $recentTenants  = Tenant::latest()->limit(8)->get();
        $recentPayments = DB::table('platform_payments')->whereNull('platform_payments.reversed_at')
                            ->join('tenants', 'tenants.id', '=', 'platform_payments.tenant_id')
                            ->select('platform_payments.*', 'tenants.name as school_name')
                            ->orderByDesc('platform_payments.created_at')
                            ->limit(6)->get();

        $expiringTenants = Tenant::where('subscription_expires_at', '<=', now()->addDays(14))
                                 ->where('subscription_expires_at', '>=', now())
                                 ->orderBy('subscription_expires_at')
                                 ->get();

        return view('super.dashboard', compact('stats', 'recentTenants', 'recentPayments', 'expiringTenants'));
    }

    // ═══════════════════════════════════════════════════════════════
    // SCHOOLS / TENANTS
    // ═══════════════════════════════════════════════════════════════
    public function tenants(Request $request)
    {
        $this->guard();
        $query = Tenant::withCount(['users', 'students'])->latest();

        if ($request->filled('search'))  $query->where('name', 'like', '%'.$request->search.'%');
        if ($request->filled('status'))  $query->where('status', $request->status);

        $tenants = $query->paginate(20)->withQueryString();

        return view('super.tenants', compact('tenants'));
    }

    public function createTenant()
    {
        $this->guard();

        return view('super.tenant-create');
    }

    public function storeTenant(Request $request, TenantOnboardingService $onboarding, AuthAuditLogger $audit, StaffIdGenerator $staffIdGenerator)
    {
        $this->guard();
        $request->merge([
            'slug' => Tenant::normalizeSlug($request->input('slug')),
            'subdomain' => Tenant::normalizeSlug($request->input('subdomain')),
        ]);

        $validated = $request->validate([
            'name'                    => ['required', 'string', 'max:150'],
            'slug'                    => Tenant::slugRules(),
            'subdomain'               => ['nullable', 'string', 'max:80', 'regex:/^[a-z0-9]+(?:-[a-z0-9]+)*$/', Rule::unique('tenants', 'subdomain')],
            'email'                   => ['required', 'email'],
            'phone'                   => ['nullable', 'string'],
            'address'                 => ['nullable', 'string'],
            'admin_name'              => ['required', 'string'],
            'admin_email'             => ['required', 'email', 'unique:users,email'],
            'admin_password'          => ['required', 'string', 'min:8'],
            'admin_employment_started_at' => ['required', 'date', 'before_or_equal:today'],
        ]);

        try {
            $tenant = DB::transaction(function () use ($validated, $onboarding, $audit, $staffIdGenerator) {
                $tenant = Tenant::create([
                    'name'                    => $validated['name'],
                    'slug'                    => $validated['slug'],
                    'subdomain'               => $validated['subdomain'] ?: null,
                    'email'                   => $validated['email'],
                    'phone'                   => $validated['phone'] ?? null,
                    'address'                 => $validated['address'] ?? null,
                    'status'                  => Tenant::STATUS_ACTIVE,
                    'subscription_expires_at' => null,
                    'theme_primary'           => '#071E45',
                    'theme_accent'            => '#D79A21',
                    'theme_sidebar'           => '#071E45',
                ]);

                $audit->recordForTenant($tenant, 'tenant.provisioning.started', [
                    'slug' => $tenant->slug,
                    'subdomain' => $tenant->subdomain,
                ], request(), null, auth()->user());

                // Pay-per-student capacity defaults to the free tier;
                // raise it afterward via Billing & Invoicing once the school pays.
                $admin = User::create([
                    'tenant_id'  => $tenant->id,
                    'name'       => $validated['admin_name'],
                    'email'      => $validated['admin_email'],
                    'password'   => Hash::make($validated['admin_password']),
                    'role'       => 'admin',
                    'is_super_admin' => false,
                    'is_active'  => true,
                    'employment_status' => User::STAFF_STATUS_ACTIVE,
                    'employment_started_at' => $validated['admin_employment_started_at'],
                    'staff_id' => $staffIdGenerator->generate(),
                    'status_changed_at' => now(),
                ]);
                $admin->assignRole('admin');

                if (Schema::hasTable('staff_work_histories')) {
                    StaffWorkHistory::create([
                        'tenant_id' => $tenant->id,
                        'user_id' => $admin->id,
                        'position_title' => 'School Administrator',
                        'functional_role' => 'admin',
                        'employment_type' => 'full_time',
                        'appointment_type' => 'initial_admin',
                        'start_date' => $validated['admin_employment_started_at'],
                        'change_type' => 'appointment',
                        'reason' => 'Initial tenant administrator provisioned.',
                        'recorded_by' => auth()->id(),
                        'approved_by' => auth()->id(),
                        'approved_at' => now(),
                    ]);
                }

                $audit->recordForTenant($tenant, 'tenant.provisioning.tenant_created', [
                    'slug' => $tenant->slug,
                    'status' => $tenant->status,
                ], request(), null, auth()->user());
                $audit->recordForTenant($tenant, 'tenant.provisioning.administrator_created', [
                    'admin_user_id' => $admin->id,
                    'admin_email_hash' => hash('sha256', strtolower($admin->email)),
                ], request(), null, auth()->user());

                $onboarding->createProvisioningDefaults($tenant);
                $audit->recordForTenant($tenant, 'tenant.provisioning.default_settings_created', [
                    'defaults' => ['school_settings', 'admission_portal_settings'],
                ], request(), null, auth()->user());

                return $tenant;
            });
        } catch (\Throwable $e) {
            if (Schema::hasTable('audit_logs')) {
                AuditLog::create([
                    'tenant_id' => null,
                    'actor_user_id' => auth()->id(),
                    'auditable_type' => Tenant::class,
                    'auditable_id' => 0,
                    'action' => 'tenant.provisioning.failed',
                    'old_values' => [],
                    'new_values' => [
                        'slug' => $validated['slug'] ?? null,
                        'admin_email_hash' => isset($validated['admin_email']) ? hash('sha256', strtolower($validated['admin_email'])) : null,
                    ],
                    'reason' => class_basename($e),
                    'ip_address' => $request->ip(),
                    'user_agent' => $request->userAgent(),
                ]);
            }

            throw $e;
        }

        app(PlatformAdminAlertService::class)->tenantRegistered(
            $tenant,
            User::where('tenant_id', $tenant->id)->whereIn('role', User::roleAliasesFor('admin'))->first(),
            null,
            'platform_admin'
        );

        try {
            $tenant->notifyAdmins(new \App\Notifications\Tenant\TenantWelcomeNotification(
                $tenant,
                $tenant->subscription_expires_at?->format('d M Y')
            ));
        } catch (\Throwable $e) {
            \Illuminate\Support\Facades\Log::error('Tenant welcome notification failed: ' . $e->getMessage());
        }

        return redirect()
            ->route('super.tenant.show', $tenant)
            ->with('success', 'School provisioned successfully. The school portal and login links are now available below.');
    }

    public function showTenant(Tenant $tenant, TenantOnboardingService $onboarding)
    {
        $this->guard();
        $tenant->load(['users', 'students']);
        $payments = DB::table('platform_payments')->whereNull('platform_payments.reversed_at')->where('tenant_id', $tenant->id)
                      ->orderByDesc('created_at')->get();
        $onboardingStatus = $onboarding->status($tenant);
        $tenantAdmins = User::query()
            ->where('tenant_id', $tenant->id)
            ->whereIn('role', User::roleAliasesFor('admin'))
            ->orderBy('name')
            ->get();

        return view('super.tenant-show', compact('tenant', 'payments', 'onboardingStatus', 'tenantAdmins'));
    }

    public function editTenant(Tenant $tenant, TenantUrlGenerator $urls, TenantHostResolver $hosts)
    {
        $this->guard();

        return view('super.tenant-edit', [
            'tenant' => $tenant,
            'statuses' => $this->tenantStatusValues(),
            'urls' => $this->tenantManagementUrls($tenant, $urls, $hosts),
        ]);
    }

    public function updateTenant(
        Request $request,
        Tenant $tenant,
        TenantHostResolver $hosts,
        TenantUrlGenerator $urls,
        TenantOnboardingService $onboarding,
        AuthAuditLogger $audit
    ) {
        $this->guard();

        $request->merge([
            'slug' => Tenant::normalizeSlug($request->input('slug')),
            'subdomain' => $request->filled('subdomain') ? Tenant::normalizeSlug($request->input('subdomain')) : null,
            'custom_domain' => $request->filled('custom_domain')
                ? strtolower(trim((string) $request->input('custom_domain')))
                : null,
        ]);

        $validated = $request->validate([
            'name' => ['required', 'string', 'max:150'],
            'slug' => Tenant::slugRules($tenant->id),
            'subdomain' => [
                'nullable',
                'string',
                'max:80',
                'regex:/^[a-z0-9]+(?:-[a-z0-9]+)*$/',
                Rule::unique('tenants', 'subdomain')->ignore($tenant->id),
            ],
            'email' => ['nullable', 'email', 'max:150'],
            'phone' => ['nullable', 'string', 'max:50'],
            'address' => ['nullable', 'string', 'max:255'],
            'status' => ['required', Rule::in($this->tenantStatusValues())],
            'subscription_expires_at' => ['nullable', 'date'],
            'motto' => ['nullable', 'string', 'max:255'],
            'logo_path' => ['nullable', 'string', 'max:255', function ($attribute, $value, $fail) {
                $path = strtolower((string) $value);
                if (str_contains($path, '<') || str_contains($path, '>') || str_contains($path, 'javascript:') || str_contains($path, 'data:')) {
                    $fail('The logo path must be a safe relative asset path.');
                }
            }],
            'theme_primary' => ['nullable', 'regex:/^#[0-9A-Fa-f]{6}$/'],
            'theme_accent' => ['nullable', 'regex:/^#[0-9A-Fa-f]{6}$/'],
            'theme_sidebar' => ['nullable', 'regex:/^#[0-9A-Fa-f]{6}$/'],
            'primary_color' => ['nullable', 'regex:/^#[0-9A-Fa-f]{6}$/'],
            'secondary_color' => ['nullable', 'regex:/^#[0-9A-Fa-f]{6}$/'],
            'custom_domain' => ['nullable', 'string', 'max:200', function ($attribute, $value, $fail) use ($hosts, $tenant) {
                if (!$value) {
                    return;
                }

                $normalized = $hosts->validateCustomDomain($value);
                if (!$normalized) {
                    $fail('Enter a valid local custom domain that is not a central EduCore host.');
                    return;
                }

                $taken = Tenant::query()
                    ->whereRaw('LOWER(custom_domain) = ?', [$normalized])
                    ->whereKeyNot($tenant->id)
                    ->exists();

                if ($taken) {
                    $fail('This custom domain is already assigned to another school.');
                }
            }],
        ]);

        if (!empty($validated['custom_domain'])) {
            $validated['custom_domain'] = $hosts->validateCustomDomain($validated['custom_domain']);
        }

        unset($validated['subscription_expires_at']);


        if (($validated['status'] ?? null) === Tenant::STATUS_ACTIVE && $tenant->status !== Tenant::STATUS_ACTIVE) {
            $status = $onboarding->status($tenant);
            $audit->recordForTenant($tenant, 'tenant.onboarding.activation_attempted', [
                'source' => 'super_tenant_edit',
                'blocking_count' => count($status->blocking_items),
                'warning_count' => count($status->warning_items),
            ], $request, null, auth()->user());

            if (!$status->can_activate) {
                $audit->recordForTenant($tenant, 'tenant.onboarding.activation_overridden', [
                    'source' => 'super_tenant_edit',
                    'blocking_items' => $status->blocking_items,
                ], $request, 'platform_super_admin_override', auth()->user());
            }
        }

        $auditFields = $this->tenantAuditFields();
        $before = $tenant->only($auditFields);

        DB::transaction(function () use ($tenant, $validated, $auditFields, $request, $before) {
            $updates = collect($validated)
                ->only($auditFields)
                ->map(fn ($value) => $value === '' ? null : $value)
                ->all();

            $customDomainChanged = array_key_exists('custom_domain', $updates)
                && ($updates['custom_domain'] ?? null) !== $tenant->custom_domain;

            if ($customDomainChanged) {
                $updates['domain_verified'] = false;
            }

            $tenant->update($updates);
            $tenant->refresh();

            if (Schema::hasTable('audit_logs')) {
                AuditLog::create([
                    'tenant_id' => $tenant->id,
                    'actor_user_id' => auth()->id(),
                    'auditable_type' => Tenant::class,
                    'auditable_id' => $tenant->id,
                    'action' => 'tenant.updated',
                    'old_values' => $before,
                    'new_values' => $tenant->only($auditFields),
                    'reason' => 'super_admin_tenant_edit',
                    'ip_address' => $request->ip(),
                    'user_agent' => $request->userAgent(),
                ]);
            }
        });

        $tenant->refresh();

        return redirect()
            ->route('super.tenant.edit', $tenant)
            ->with('success', 'School details updated. The portal links below reflect the current slug, subdomain and verified domain state.')
            ->with('tenant_urls', $this->tenantManagementUrls($tenant, $urls, $hosts));
    }

    // ═══════════════════════════════════════════════════════════════
    // SUBSCRIPTION PLANS
    // ═══════════════════════════════════════════════════════════════
    public function plans()
    {
        $this->guard();
        $rate = \App\Services\PricingService::paidRate();

        return view('super.plans', compact('rate'));
    }

    public function savePricing(Request $request)
    {
        $this->guard();

        $validated = $request->validate([
            'term_rate' => ['required', 'integer', 'min:1', 'max:'.\App\Services\PricingService::MAX_TERM_RATE],
        ]);

        PlatformSetting::setValue(
            \App\Services\PricingService::TERM_RATE_KEY,
            $validated['term_rate'],
            'integer',
            'billing',
            'Subscription rate per student per term (NGN)'
        );

        return redirect()->route('super.plans')->with('success', 'Subscription pricing saved.');
    }

    // ═══════════════════════════════════════════════════════════════
    // PAYMENTS / REVENUE
    // ═══════════════════════════════════════════════════════════════
    public function payments(Request $request)
    {
        $this->guard();
        $query = DB::table('platform_payments')->whereNull('platform_payments.reversed_at')
                   ->join('tenants', 'tenants.id', '=', 'platform_payments.tenant_id')
                   ->select('platform_payments.*', 'tenants.name as school_name')
                   ->orderByDesc('platform_payments.created_at');

        if ($request->filled('status')) $query->where('platform_payments.status', $request->status);

        $payments = $query->paginate(25)->withQueryString();

        $revenue = [
            'today'     => DB::table('platform_payments')->whereNull('platform_payments.reversed_at')->where('status','confirmed')->whereDate('paid_at', today())->sum(DB::raw('platform_payments.amount - platform_payments.refunded_amount')),
            'this_month'=> DB::table('platform_payments')->whereNull('platform_payments.reversed_at')->where('status','confirmed')->whereMonth('paid_at', now()->month)->whereYear('paid_at', now()->year)->sum(DB::raw('platform_payments.amount - platform_payments.refunded_amount')),
            'this_year' => DB::table('platform_payments')->whereNull('platform_payments.reversed_at')->where('status','confirmed')->whereYear('paid_at', now()->year)->sum(DB::raw('platform_payments.amount - platform_payments.refunded_amount')),
            'total'     => DB::table('platform_payments')->whereNull('platform_payments.reversed_at')->where('status','confirmed')->sum(DB::raw('platform_payments.amount - platform_payments.refunded_amount')),
        ];

        return view('super.payments', compact('payments', 'revenue'));
    }

    // ═══════════════════════════════════════════════════════════════
    // DELETE TENANT
    // ═══════════════════════════════════════════════════════════════
    public function destroyTenant(Request $request, Tenant $tenant)
    {
        $this->guard();

        $validated = $request->validate([
            'confirmation' => ['required', 'string', Rule::in([$tenant->name])],
            'current_password' => ['required', 'string'],
            'reason' => ['required', 'string', 'min:10', 'max:500'],
        ], [
            'confirmation.in' => 'Type the school name exactly to confirm removal.',
        ]);

        if (!Hash::check($validated['current_password'], auth()->user()->password)) {
            return back()->withErrors(['current_password' => 'Your current password is incorrect.']);
        }

        DB::transaction(function () use ($tenant, $request, $validated) {
            $userIds = User::query()->where('tenant_id', $tenant->id)->pluck('id');

            if ($userIds->isNotEmpty() && Schema::hasTable('api_tokens')) {
                ApiToken::query()->whereIn('user_id', $userIds)->delete();
            }

            User::query()->where('tenant_id', $tenant->id)->update([
                'is_active' => false,
                'status_changed_at' => now(),
            ]);

            if (Schema::hasTable('audit_logs')) {
                AuditLog::create([
                    'tenant_id' => $tenant->id,
                    'actor_user_id' => auth()->id(),
                    'auditable_type' => Tenant::class,
                    'auditable_id' => $tenant->id,
                    'action' => 'tenant.removed',
                    'old_values' => $tenant->only($this->tenantAuditFields()),
                    'new_values' => ['status' => Tenant::STATUS_SUSPENDED, 'removed_at' => now()->toIso8601String()],
                    'reason' => $validated['reason'],
                    'ip_address' => $request->ip(),
                    'user_agent' => $request->userAgent(),
                ]);
            }

            $tenant->update(['status' => Tenant::STATUS_SUSPENDED]);
            $tenant->delete();
        });

        return redirect()->route('super.tenants')->with('success', 'School removed safely. Its accounts and mobile sessions were disabled, while records remain recoverable for audit purposes.');
    }

    // ═══════════════════════════════════════════════════════════════
    // TOGGLE + IMPERSONATE
    // ═══════════════════════════════════════════════════════════════
    public function toggleTenant(Request $request, Tenant $tenant, TenantOnboardingService $onboarding, AuthAuditLogger $audit)
    {
        $this->guard();
        $request->validate([
            'status' => ['required', Rule::in($this->tenantStatusValues())],
            'reason' => ['nullable', 'string', 'max:500'],
        ]);

        if ($request->status === Tenant::STATUS_ACTIVE) {
            $status = $onboarding->status($tenant);
            $audit->recordForTenant($tenant, 'tenant.onboarding.activation_attempted', [
                'blocking_count' => count($status->blocking_items),
                'warning_count' => count($status->warning_items),
            ], $request, null, auth()->user());

            $audit->recordForTenant($tenant, $status->can_activate
                ? 'tenant.onboarding.activation_allowed'
                : 'tenant.onboarding.activation_overridden', [
                'warning_count' => count($status->warning_items),
                'blocking_items' => $status->blocking_items,
            ], $request, $status->can_activate ? null : 'platform_super_admin_override', auth()->user());
        }

        $previousStatus = $tenant->status;
        $tenant->update(['status' => $request->status]);
        $audit->recordForTenant($tenant, 'tenant.status_changed', [
            'from' => $previousStatus,
            'to' => $request->status,
        ], $request, $request->input('reason'), auth()->user());

        if ($previousStatus !== $request->status) {
            app(PlatformAdminAlertService::class)->tenantStatusChanged(
                $tenant,
                (string) $previousStatus,
                (string) $request->status,
                $request->input('reason')
            );
        }

        if ($request->status === Tenant::STATUS_SUSPENDED && $previousStatus !== Tenant::STATUS_SUSPENDED) {
            try {
                $tenant->notifyAdmins(new \App\Notifications\Tenant\TenantSuspendedNotification($tenant, reactivated: false));
            } catch (\Throwable $e) {
                \Log::error("Tenant suspended notification failed for tenant {$tenant->id}: " . $e->getMessage());
            }
        } elseif ($request->status === Tenant::STATUS_ACTIVE && $previousStatus === Tenant::STATUS_SUSPENDED) {
            try {
                $tenant->notifyAdmins(new \App\Notifications\Tenant\TenantSuspendedNotification($tenant, reactivated: true));
            } catch (\Throwable $e) {
                \Log::error("Tenant reactivated notification failed for tenant {$tenant->id}: " . $e->getMessage());
            }
        }

        return back()->with('success', "Status updated to: {$request->status}");
    }

    private function tenantStatusValues(): array
    {
        return [
            Tenant::STATUS_PENDING,
            Tenant::STATUS_ACTIVE,
            Tenant::STATUS_SUSPENDED,
            Tenant::STATUS_SUBSCRIPTION_EXPIRED,
        ];
    }

    private function tenantAuditFields(): array
    {
        return [
            'name',
            'slug',
            'subdomain',
            'email',
            'phone',
            'address',
            'status',
            'subscription_expires_at',
            'motto',
            'logo_path',
            'theme_primary',
            'theme_accent',
            'theme_sidebar',
            'primary_color',
            'secondary_color',
            'custom_domain',
            'domain_verified',
        ];
    }

    private function tenantManagementUrls(Tenant $tenant, TenantUrlGenerator $urls, TenantHostResolver $hosts): array
    {
        $scheme = config('tenancy.scheme', 'http');
        $localKey = $tenant->subdomain ?: $tenant->slug;
        $localHost = $localKey ? $localKey . '.' . $hosts->localBaseDomain() : null;

        return [
            'school_portal' => $urls->landing($tenant),
            'school_login' => $urls->login($tenant),
            'admissions' => $urls->apply($tenant),
            'local_subdomain' => $localHost ? "{$scheme}://{$localHost}" : null,
            'local_subdomain_login' => $localHost ? "{$scheme}://{$localHost}/login" : null,
            'account_status' => $urls->accountStatus($tenant),
            'preferred_login' => $urls->login($tenant),
            'custom_domain' => $tenant->custom_domain && $tenant->domain_verified
                ? $urls->landing($tenant)
                : null,
        ];
    }

    public function resetTenantAdminPassword(
        Request $request,
        Tenant $tenant,
        User $admin,
        AdministrativePasswordResetService $resets
    ) {
        $this->guard();

        abort_unless(
            (int) $admin->tenant_id === (int) $tenant->id
                && ! $admin->isSuperAdmin()
                && $admin->isAdmin(),
            404
        );

        if (! $admin->is_active || ! $admin->isEmploymentActive()) {
            throw ValidationException::withMessages([
                'admin' => 'This tenant administrator account is inactive. Reactivate the account before resetting its password.',
            ]);
        }

        $validated = $request->validate([
            'reason' => ['required', 'string', 'min:10', 'max:500'],
            'current_password' => ['required', 'string'],
        ]);

        $actor = $request->user();
        if (! $actor || ! Hash::check($validated['current_password'], $actor->password)) {
            throw ValidationException::withMessages([
                'current_password' => 'Your current Platform Super Admin password is incorrect.',
            ]);
        }

        $result = $resets->reset(
            target: $admin,
            actor: $actor,
            reason: $validated['reason'],
            request: $request,
        );

        return redirect()
            ->route('super.tenant.show', $tenant)
            ->with('success', "Temporary password created for {$admin->name}.")
            ->with('password_reset_result', [
                'user_id' => $admin->id,
                'name' => $admin->name,
                'email' => $admin->email,
                'temporary_password' => $result['temporary_password'],
                'sessions_revoked' => $result['sessions_revoked'],
                'api_tokens_revoked' => $result['api_tokens_revoked'],
            ]);
    }

    public function impersonate(Tenant $tenant)
    {
        $this->guard();
        $admin = User::where('tenant_id', $tenant->id)
            ->whereIn('role', User::roleAliasesFor('admin'))
            ->first();
        if (!$admin) return back()->withErrors(['error' => 'No admin found for this school.']);

        session(['impersonating_tenant_id' => $tenant->id, 'super_admin_id' => auth()->id()]);
        auth()->login($admin);
        return redirect()->route('dashboard')->with('info', 'Now viewing as: '.$tenant->name);
    }

    public function stopImpersonating()
    {
        $superAdminId = (int) session('super_admin_id');
        $impersonatingTenantId = (int) session('impersonating_tenant_id');
        $user = auth()->user();
        $superAdmin = User::query()
            ->whereKey($superAdminId)
            ->where('is_super_admin', true)
            ->where('is_active', true)
            ->first();

        abort_unless(
            $superAdmin
            && $user
            && !$user->isSuperAdmin()
            && (int) $user->tenant_id === $impersonatingTenantId,
            403,
            'No verified Super Admin impersonation session was found.'
        );

        session()->forget(['impersonating_tenant_id', 'super_admin_id']);
        auth()->login($superAdmin);
        request()->session()->regenerate();

        return redirect()->route('super.dashboard');
    }

    // ═══════════════════════════════════════════════════════════════
    // PLATFORM SETTINGS
    // ═══════════════════════════════════════════════════════════════
    public function paymentGateways()
    {
        $this->guard();
        $keys = [
            'paystack_public_key', 'paystack_secret_key', 'paystack_is_live',
            'monnify_api_key', 'monnify_secret_key', 'monnify_contract_code', 'monnify_is_live',
            'flutterwave_public_key', 'flutterwave_secret_key', 'flutterwave_is_live',
        ];
        $settings = collect(PlatformSetting::valuesFor($keys));

        return view('super.payment-gateways', compact('settings'));
    }

    public function savePaymentGateways(Request $request)
    {
        $this->guard();

        $validated = $request->validate([
            'settings' => ['required', 'array:paystack_public_key,paystack_secret_key,paystack_is_live,monnify_api_key,monnify_secret_key,monnify_contract_code,monnify_is_live,flutterwave_public_key,flutterwave_secret_key,flutterwave_is_live'],
            'settings.paystack_public_key' => ['nullable', 'string', 'max:255', 'regex:/^pk_(test|live)_[A-Za-z0-9]+$/'],
            'settings.paystack_secret_key' => ['nullable', 'string', 'max:255', 'regex:/^sk_(test|live)_[A-Za-z0-9]+$/'],
            'settings.monnify_api_key' => ['nullable', 'string', 'max:255'],
            'settings.monnify_secret_key' => ['nullable', 'string', 'max:255'],
            'settings.monnify_contract_code' => ['nullable', 'string', 'max:100'],
            'settings.flutterwave_public_key' => ['nullable', 'string', 'max:255'],
            'settings.flutterwave_secret_key' => ['nullable', 'string', 'max:255'],
            'settings.paystack_is_live' => ['nullable', 'boolean'],
            'settings.monnify_is_live' => ['nullable', 'boolean'],
            'settings.flutterwave_is_live' => ['nullable', 'boolean'],
        ]);

        $secretKeys = PlatformSetting::SECRET_KEYS;
        $values = $validated['settings'];
        foreach ($values as $key => $value) {
            if (in_array($key, $secretKeys, true) && blank($value)) {
                continue;
            }

            PlatformSetting::setValue(
                $key,
                $value ?? '',
                in_array($key, $secretKeys, true) ? 'encrypted' : (str_ends_with($key, '_is_live') ? 'boolean' : 'string'),
                'payments',
                Str::headline($key)
            );
        }

        foreach (['paystack_is_live', 'monnify_is_live', 'flutterwave_is_live'] as $flag) {
            PlatformSetting::setValue($flag, $request->boolean("settings.{$flag}"), 'boolean', 'payments', Str::headline($flag));
        }

        return back()->with('success', 'Payment gateway settings saved successfully.');
    }

    public function settings()
    {
        $this->guard();
        try {
            $settings = DB::table('platform_settings')
                ->orderBy('group')->orderBy('key')
                ->get()->keyBy('key');
        } catch (\Exception $e) {
            $settings = collect(); // table may not exist yet
        }
        return view('super.settings', compact('settings'));
    }

    public function saveSettings(Request $request)
    {
        $this->guard();

        $validated = $request->validate([
            'settings' => ['required', 'array:platform_name,support_email,support_phone,support_whatsapp,support_website,office_address,grace_period_days,bank_transfer_bank_name,bank_transfer_account_name,bank_transfer_account_number,default_sms_gateway,sms_sender_id,maintenance_mode'],
            'settings.platform_name' => ['required', 'string', 'max:100'],
            'settings.support_email' => ['required', 'email', 'max:180'],
            'settings.support_phone' => ['required', 'string', 'max:30'],
            'settings.support_whatsapp' => ['required', 'string', 'max:30'],
            'settings.support_website' => ['required', 'url:http,https', 'max:200'],
            'settings.office_address' => ['required', 'string', 'max:255'],
            'settings.grace_period_days' => ['required', 'integer', 'min:0', 'max:90'],
            'settings.bank_transfer_bank_name' => ['nullable', 'required_with:settings.bank_transfer_account_name,settings.bank_transfer_account_number', 'string', 'max:120'],
            'settings.bank_transfer_account_name' => ['nullable', 'required_with:settings.bank_transfer_bank_name,settings.bank_transfer_account_number', 'string', 'max:160'],
            'settings.bank_transfer_account_number' => ['nullable', 'required_with:settings.bank_transfer_bank_name,settings.bank_transfer_account_name', 'string', 'max:30', 'regex:/^[0-9]+$/'],
            'settings.default_sms_gateway' => ['required', Rule::in(['termii', 'africas_talking', 'twilio'])],
            'settings.sms_sender_id' => ['required', 'string', 'min:3', 'max:11', 'regex:/^[A-Za-z0-9 ]+$/'],
            'settings.maintenance_mode' => ['required', 'boolean'],
        ]);

        $definitions = $this->platformSettingDefinitions();
        foreach ($validated['settings'] as $key => $value) {
            $definition = $definitions[$key];
            PlatformSetting::setValue($key, $value, $definition['type'], $definition['group'], $definition['label']);
        }

        return back()->with('success', 'Platform operations settings saved and applied.');
    }

    private function platformSettingDefinitions(): array
    {
        return [
            'platform_name' => ['type' => 'string', 'group' => 'general', 'label' => 'Platform Name'],
            'support_email' => ['type' => 'string', 'group' => 'contact', 'label' => 'Support Email'],
            'support_phone' => ['type' => 'string', 'group' => 'contact', 'label' => 'Support Phone'],
            'support_whatsapp' => ['type' => 'string', 'group' => 'contact', 'label' => 'Support WhatsApp'],
            'support_website' => ['type' => 'string', 'group' => 'contact', 'label' => 'Support Website'],
            'office_address' => ['type' => 'string', 'group' => 'contact', 'label' => 'Office Address'],
            'grace_period_days' => ['type' => 'integer', 'group' => 'billing', 'label' => 'Grace Period'],
            'bank_transfer_bank_name' => ['type' => 'string', 'group' => 'payments', 'label' => 'Bank Transfer Bank Name'],
            'bank_transfer_account_name' => ['type' => 'string', 'group' => 'payments', 'label' => 'Bank Transfer Account Name'],
            'bank_transfer_account_number' => ['type' => 'string', 'group' => 'payments', 'label' => 'Bank Transfer Account Number'],
            'default_sms_gateway' => ['type' => 'string', 'group' => 'notifications', 'label' => 'Default SMS Gateway'],
            'sms_sender_id' => ['type' => 'string', 'group' => 'notifications', 'label' => 'SMS Sender ID'],
            'maintenance_mode' => ['type' => 'boolean', 'group' => 'system', 'label' => 'Maintenance Mode'],
        ];
    }

    // ── Super Admin Analytics ─────────────────────────────────────
    public function analytics()
    {
        $this->guard();
        $tenants = \App\Models\Tenant::query()->latest('id')->get();

        $currentYear = (int) now()->year;
        $growth = \App\Models\Tenant::query()
            ->whereNotNull('created_at')
            ->whereBetween('created_at', [
                now()->copy()->startOfYear(),
                now()->copy()->endOfYear(),
            ])
            ->get(['created_at'])
            ->groupBy(fn ($tenant) => (int) $tenant->created_at->month)
            ->map(fn ($items, $month) => (object) [
                'month' => (int) $month,
                'year' => $currentYear,
                'count' => $items->count(),
            ])
            ->sortBy('month')
            ->values();

        // Distribution across the pay-per-student pricing tiers, in place of
        // the old fixed-plan distribution — there are no more plan tiers,
        // just where each school's active enrollment falls on PricingService.
        $studentCounts = collect();
        if (\Illuminate\Support\Facades\Schema::hasTable('students')) {
            $students = DB::table('students');
            if (\Illuminate\Support\Facades\Schema::hasColumn('students', 'status')) {
                $students->where('status', \App\Models\Student::STATUS_ACTIVE);
            }
            if (\Illuminate\Support\Facades\Schema::hasColumn('students', 'deleted_at')) {
                $students->whereNull('deleted_at');
            }
            $studentCounts = $students
                ->selectRaw('tenant_id, COUNT(*) as cnt')
                ->groupBy('tenant_id')
                ->pluck('cnt', 'tenant_id');
        }
        $tierCounts = collect(['Free plan' => 0, 'Paid plan' => 0]);
        foreach ($tenants as $t) {
            $count = (int) ($studentCounts[$t->id] ?? 0);
            $label = \App\Services\PricingService::isFree($count) ? 'Free plan' : 'Paid plan';
            $tierCounts->put($label, (int) $tierCounts->get($label, 0) + 1);
        }
        $planDist = $tierCounts->map(fn ($count, $label) => (object) ['plan' => $label, 'count' => $count])->values();
        $activeSubscriptions = $tenants->where('status', \App\Models\Tenant::STATUS_ACTIVE)->count();
        $topTier = $planDist->sortByDesc('count')->first();
        $topTierLabel = $topTier && $topTier->count > 0 ? $topTier->plan : 'None';

        return view('super.analytics', compact(
            'tenants',
            'growth',
            'planDist',
            'activeSubscriptions',
            'topTierLabel'
        ));
    }

    // ── Send Renewal Reminders ────────────────────────────────────
    public function sendRenewalReminders()
    {
        $this->guard();
        $count = app(\App\Services\Billing\BillingMaintenanceService::class)->enqueueReminders();
        return back()->with('success', $count.' new reminder(s) queued. Previously queued thresholds will not be duplicated.');
    }

    public function extendTenant(Request $request, \App\Models\Tenant $tenant)
    {
        abort_unless(auth()->user()?->isSuperAdmin(), 403);
        return redirect()->route('billing.v3.workspace', ['tenant_id' => $tenant->id])
            ->withErrors(['billing' => 'Renewal dates are derived from confirmed invoice payments. Use the shared billing review screen.']);
    }

    // ═══════════════════════════════════════════════════════════════
    // BILLING & INVOICING
    // ═══════════════════════════════════════════════════════════════
    public function billingInvoices(Request $request)
    {
        $this->guard();
        return app(BillingWorkspaceController::class)->index($request);
    }

    public function generateInvoice(Request $request)
    {
        $this->guard();
        if ($request->has('capacity')) $request->merge(['anticipated_enrollment' => $request->input('capacity')]);
        return app(BillingWorkspaceController::class)->generateInvoice($request);
    }

    public function markInvoicePaid(Request $request, $invoiceId)
    {
        $this->guard();
        $attempt = DB::table('subscription_payment_attempts')->where('invoice_id', $invoiceId)->where('gateway', 'bank_transfer')->where('status', 'submitted')->first();
        abort_unless($attempt, 422, 'Review the submitted bank transfer in Subscription & Billing first.');
        return app(BillingWorkspaceController::class)->confirm($request, $attempt->id);
    }

    public function invoicePdf($invoiceId)
    {
        $this->guard();
        $invoice = DB::table('platform_invoices')
            ->join('tenants','tenants.id','=','platform_invoices.tenant_id')
            ->select('platform_invoices.*','tenants.name as school_name','tenants.address as school_address','tenants.email as school_email')
            ->where('platform_invoices.id',$invoiceId)->first();

        if (!$invoice) abort(404);

        $superSettings = DB::table('platform_settings')->pluck('value','key');

        return view('super.invoice-pdf', compact('invoice','superSettings'));
    }
    // ── Tenant Self-Service Subscription Payment ─────────────────────
    // School admin sees their invoice and pays online via Paystack
    public function tenantPayInitiate($invoiceId)
    {
        $request = request();
        $account = app(BillingWorkspaceController::class)->account($request, (int) $invoiceId);
        return redirect()->route('billing.v3.workspace', ['tenant_id' => $account->id]);
    }

    public function tenantPayCallback(\Illuminate\Http\Request $request)
    {
        return app(BillingWorkspaceController::class)->callback($request);
    }

    /**
     * Mark an invoice paid, record the payment, and extend the tenant's subscription.
     * Shared by the Paystack and Monnify verification callbacks.
     */




    /**
     * Read Monnify credentials and resolve the correct API base URL (sandbox vs live).
     */




    /**
     * Start a Monnify checkout for an invoice and redirect the payer to Monnify.
     */
    public function monnifyPayInitiate($invoiceId)
    {
        return $this->tenantPayInitiate($invoiceId);
    }

    /**
     * Monnify redirects back here after payment; verify the transaction then credit it.
     */
    public function monnifyPayCallback(\Illuminate\Http\Request $request)
    {
        return app(BillingWorkspaceController::class)->callback($request);
    }



    // ── Support Tickets (school → super admin) ────────────────────
    public function supportInbox(Request $request)
    {
        $this->guard();
        $status  = $request->get('status', 'open');
        $tickets = DB::table('platform_support_tickets')
            ->leftJoin('tenants', 'tenants.id', '=', 'platform_support_tickets.tenant_id')
            ->leftJoin('users', 'users.id', '=', 'platform_support_tickets.user_id')
            ->select('platform_support_tickets.*', 'tenants.name as school_name', 'users.name as sender_name')
            ->when($status !== 'all', fn($q) => $q->where('platform_support_tickets.status', $status))
            ->orderByDesc('platform_support_tickets.created_at')
            ->paginate(25);

        return view('super.support', compact('tickets', 'status'));
    }

    public function replyTicket(Request $request, $ticketId)
    {
        $this->guard();
        $data = $request->validate(['reply' => ['required', 'string', 'max:3000']]);

        DB::table('platform_support_tickets')->where('id', $ticketId)->update([
            'admin_reply' => $data['reply'],
            'replied_by'  => auth()->id(),
            'replied_at'  => now(),
            'status'      => 'answered',
            'updated_at'  => now(),
        ]);

        return back()->with('success', 'Reply sent to school.');
    }

    public function closeTicket($ticketId)
    {
        $this->guard();
        DB::table('platform_support_tickets')->where('id', $ticketId)->update([
            'status'     => 'closed',
            'updated_at' => now(),
        ]);
        return back()->with('success', 'Ticket closed.');
    }

    // ── Broadcasts (super admin → schools) ───────────────────────
    public function broadcasts()
    {
        $this->guard();
        $broadcasts = DB::table('platform_broadcasts')
            ->leftJoin('users', 'users.id', '=', 'platform_broadcasts.created_by')
            ->select('platform_broadcasts.*', 'users.name as creator_name')
            ->orderByDesc('platform_broadcasts.created_at')
            ->paginate(20);

        return view('super.broadcasts', compact('broadcasts'));
    }

    public function deleteBroadcast($id)
    {
        $this->guard();
        DB::table('platform_broadcast_dismissals')->where('broadcast_id', $id)->delete();
        DB::table('platform_broadcasts')->where('id', $id)->delete();
        return back()->with('success', 'Broadcast deleted.');
    }

}

