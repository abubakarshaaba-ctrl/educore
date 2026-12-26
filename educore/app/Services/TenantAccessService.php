<?php
namespace App\Services;
use App\Models\Tenant;
class TenantAccessService
{
    public function applicationAccess(?Tenant $tenant): TenantAccessDecision
    {
        return app(\App\Services\Billing\BillingAccessService::class)->decision($tenant);
    }
    public function genericUnavailableMessage(): string
    {
        return 'This school portal is currently unavailable. Please contact the school administration.';
    }
}
