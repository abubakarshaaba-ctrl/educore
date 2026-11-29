@extends($layout)
@section('title', 'Subscription & Billing')
@section('page-title', 'Subscription & Billing')

@push('styles')
<link rel="stylesheet" href="{{ asset('brand/educore-subscription.css') }}">
<style>
.billing-shell{--billing-ink:#102641;--billing-muted:#65748a;--billing-line:#dfe6ee;max-width:1280px;margin:auto;color:var(--billing-ink)}
.billing-header{display:flex;justify-content:space-between;align-items:flex-start;gap:20px;margin:0 0 22px}.billing-eyebrow{font-size:11px;letter-spacing:.13em;font-weight:800;text-transform:uppercase;color:#957012;margin-bottom:7px}.billing-header h1{font-size:27px;letter-spacing:-.04em;margin:0 0 8px}.billing-muted{font-size:13px;line-height:1.6;color:var(--billing-muted)}
.billing-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px;margin-bottom:20px}.billing-stat,.billing-panel{background:white;border:1px solid var(--billing-line);border-radius:12px;box-shadow:0 2px 5px #10264104}.billing-stat{padding:20px}.billing-stat span{display:block;font-size:11px;font-weight:700;color:var(--billing-muted);text-transform:uppercase;letter-spacing:.04em}.billing-stat strong{display:block;font-size:28px;letter-spacing:-.04em;margin-top:8px}.billing-panel{padding:22px;margin-bottom:20px}.billing-panel h2{font-size:17px;margin:0 0 6px}.billing-row{display:flex;gap:12px;align-items:center;flex-wrap:wrap}.billing-space{justify-content:space-between}.billing-form{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:14px;margin-top:20px}.billing-field label{display:block;font-size:12px;font-weight:700;margin-bottom:7px}.billing-field input,.billing-field select,.billing-field textarea,.billing-school{padding:10px 12px;border:1px solid #cbd5e1;border-radius:8px;width:100%;font:inherit;background:#fff;box-sizing:border-box}.billing-field textarea{min-height:78px}.billing-wide{grid-column:1/-1}.billing-btn{display:inline-flex;justify-content:center;align-items:center;padding:10px 15px;border-radius:8px;border:1px solid #cbd5e1;background:white;color:#102641;font:inherit;font-size:12px;font-weight:800;cursor:pointer;text-decoration:none;min-height:40px}.billing-btn.primary{background:#102641;border-color:#102641;color:white}.billing-btn.danger{color:#a12828;border-color:#edcccc}.billing-chip{display:inline-block;background:#edf3f8;color:#31526d;padding:4px 9px;border-radius:20px;font-size:11px;font-weight:800}.billing-chip.paid,.billing-chip.applied{background:#e7f5ee;color:#176b49}.billing-chip.cancelled,.billing-chip.reversed{background:#fceaea;color:#a12828}.billing-note{padding:14px 16px;background:#f5f8fb;border-radius:9px;margin-top:14px;font-size:13px;line-height:1.6}.billing-warning{background:#fff7df;border:1px solid #ead69a}.billing-error{background:#fff0f0;border:1px solid #efc5c5}.billing-table{overflow-x:auto;margin-top:16px}.billing-table table{border-collapse:collapse;width:100%;min-width:790px}.billing-table th{font-size:10px;color:#65748a;text-transform:uppercase;letter-spacing:.05em;text-align:left;padding:11px 10px;border-bottom:1px solid #dfe6ee}.billing-table td{padding:14px 10px;border-bottom:1px solid #eef2f7;font-size:12px;vertical-align:top}.billing-table small{display:block;margin-top:4px;color:#65748a}.billing-review{padding:16px;border:1px solid #dfe6ee;border-radius:10px;margin-top:14px}.billing-review summary{font-weight:800;cursor:pointer;font-size:13px}.billing-review form{margin-top:16px}.billing-checkbox{display:flex;gap:8px;align-items:flex-start;font-size:12px;line-height:1.6}.billing-checkbox input{width:auto;margin-top:4px}.billing-empty{padding:22px;text-align:center;color:#65748a;font-size:13px}.billing-quote{border-left:3px solid #d79a21}.billing-school{min-width:220px;max-width:330px}.billing-help{border-top:1px solid #dfe6ee;padding-top:14px;margin-top:16px}.billing-code{font-family:ui-monospace,monospace;overflow-wrap:anywhere;font-size:11px}
@media(max-width:900px){.billing-grid{grid-template-columns:repeat(2,minmax(0,1fr))}.billing-form{grid-template-columns:repeat(2,minmax(0,1fr))}.billing-header{flex-direction:column}.billing-header h1{font-size:23px}}
@media(max-width:540px){.billing-panel{padding:16px}.billing-stat{padding:15px}.billing-form{grid-template-columns:1fr}.billing-wide{grid-column:auto}.billing-stat strong{font-size:24px}.billing-row>.billing-btn{flex:1}.billing-header{gap:12px}.billing-school{max-width:100%}}
</style>
@include('partials.billing-workspace-styles')
@endpush

@section('content')
<div class="billing-shell subscription-workspace billing-redesign">
    <header class="billing-header">
        <div>
            @if($account)<p class="billing-account-name">{{ $account->name }}</p>@endif
            <h1>Subscription &amp; Billing</h1>
            <p class="billing-muted">Manage student capacity, renewals, and billing records for this account.</p>
        </div>
        @if($isSuper && $schools->isNotEmpty())
        <form method="GET" action="{{ route('billing.v3.workspace') }}" class="billing-account-picker"><label for="billing-school" class="billing-muted">Billing account<select id="billing-school" name="tenant_id" class="billing-school">@foreach($schools as $school)<option value="{{ $school->id }}" @selected($account && $school->id === (int) request('tenant_id', $account->id))>{{ $school->name }}</option>@endforeach</select></label><button class="billing-btn" type="submit">View school</button></form>
        @endif
    </header>
    @if(session('success'))<div class="billing-note" role="status">{{ session('success') }}</div>@endif
    @if($errors->any())<div class="billing-note billing-error" role="alert"><strong>We could not complete that action.</strong><ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul></div>@endif
    @if(!$account)<div class="billing-empty">No school accounts are available yet.</div>@else
    <div class="billing-console">
    <nav class="billing-view-nav console-rail" aria-label="Subscription sections">
        <a href="#subscription-overview">Overview</a>
        <a href="#subscription-invoices">Invoices <span>{{ number_format($invoices->total()) }}</span></a>
        <a href="#subscription-payments">Payments</a>
        <a href="#subscription-periods">History</a>
    </nav>
    <div class="console-content">
    @if(count($summary['campus_ids']) > 1)<div class="billing-note">Shared billing account: <strong>{{ $account->name }}</strong>. Student usage and paid capacity are pooled across {{ count($summary['campus_ids']) }} campuses. Payments and renewals apply to this billing account.</div>@endif
    <div class="billing-view" data-billing-view="overview">
    <div class="console-overview">
    <div class="console-account-summary">
    <section id="subscription-overview" aria-label="Subscription overview">
        <div class="console-plan">
            <div class="console-plan-label">{{ $summary['period'] ? 'Current subscription' : 'Subscription status' }}</div>
            <h2>{{ $summary['period'] ? 'Paid through '.\Carbon\CarbonImmutable::parse($summary['period']->ends_at)->subSecond()->format('d M Y') : 'No active paid period' }}</h2>
            @if($summary['period'])<p>{{ $summary['days_remaining'] }} days remaining</p>@endif
            <div class="console-usage">
                <strong>{{ number_format($summary['active_students']) }} <small>/ {{ number_format($summary['students_capacity']) }}</small></strong>
                <span>Student slots in use</span>
                <progress aria-label="Student capacity used" value="{{ min($summary['active_students'], $summary['students_capacity']) }}" max="{{ max(1, $summary['students_capacity']) }}"></progress>
            </div>
        </div>
        @include('agent.metrics', ['summaryLabel' => 'Student capacity', 'items' => [
            ['Active students', number_format($summary['active_students']), 'people'],
            ['Available slots', number_format($summary['remaining_slots']), 'check'],
        ]])
    </section>
    @if($summary['payment_required'])<div class="billing-note billing-warning" role="alert"><strong>{{ $summary['over_capacity'] ? 'Your school is above its current capacity.' : 'Your school has reached its student capacity.' }}</strong> Additional enrollment remains blocked until payment is confirmed. Existing student records are preserved.</div>@endif
    @if($summary['upcoming_period'])<div class="billing-note">A renewal is scheduled from <strong>{{ \Carbon\CarbonImmutable::parse($summary['upcoming_period']->starts_at)->format('d M Y') }}</strong> for <strong>{{ number_format($summary['upcoming_period']->capacity) }} students</strong>. Current-period capacity does not change before that date.</div>@endif

        <aside class="billing-rules" aria-labelledby="billing-rules-title">
            <h2 id="billing-rules-title">How capacity is billed</h2>
            <dl>
                <div><dt>Free capacity</dt><dd>Up to {{ number_format(\App\Services\PricingService::FREE_THRESHOLD) }} active students.</dd></div>
                <div><dt>Initial purchase or renewal</dt><dd>You pay for the full selected capacity. A term lasts 112 days, and the 365-day plan costs three termly rates.</dd></div>
                <div><dt>Adding student slots</dt><dd>Top-ups are prorated by whole days and keep your current expiry date.</dd></div>
            </dl>
        </aside>
    </div>
    <section class="billing-panel subscription-purchase" id="subscription-purchase" aria-labelledby="purchase-title">
        <header class="console-purchase-head"><h2 id="purchase-title">Renew or add capacity</h2><p class="billing-muted">Choose a purchase type and preview the cost before creating an invoice.</p></header>
        <form id="billing-purchase" method="POST" action="{{ route('billing.v3.invoices') }}" class="subscription-quote-layout">
            @csrf<input type="hidden" name="tenant_id" value="{{ $account->id }}"><input type="hidden" name="purchase_key" value="{{ $purchaseKey }}"><input type="hidden" name="terms_hash" id="billing-terms-hash" value="">
            <div class="subscription-quote-fields">
            <div class="billing-field console-purchase-type"><label for="billing-operation">Purchase type</label><select id="billing-operation" name="operation"><option value="initial" @disabled($summary['period'])>Initial paid subscription</option><option value="renewal" @selected($summary['period'])>Renew subscription</option><option value="top_up" @disabled(!$summary['period'])>Add student capacity</option></select></div>
            <div class="billing-field"><label for="billing-cycle">Subscription period</label><select id="billing-cycle" name="billing_cycle"><option value="termly">112 days · ₦{{ number_format(\App\Services\PricingService::paidRate()) }} / student</option><option value="annual">365 days · ₦{{ number_format(\App\Services\PricingService::paidRate() * 3) }} / student</option></select></div>
            <div class="billing-field"><label for="billing-capacity">Total capacity after purchase</label><input id="billing-capacity" type="number" name="anticipated_enrollment" min="{{ max(51, $summary['active_students']) }}" max="1000000" value="{{ max(51, $summary['active_students'], $summary['students_capacity']) }}" required><small class="billing-muted">This is the total capacity, not the number of additional slots.</small></div>
            </div>
            <div class="subscription-quote-review">
                <h3>Price and dates</h3>
                <div id="billing-quote" class="billing-note billing-quote" role="status" aria-live="polite">Preview your selection to see the amount due and the period it covers.</div>
                <div class="billing-row console-quote-actions"><button type="button" id="billing-preview" class="billing-btn">Preview price &amp; dates</button><button type="submit" class="billing-btn primary">Create invoice</button></div>
                <p class="billing-muted">Payment is handled separately after the invoice is created.</p>
            </div>
        </form>

    </section>
    </div>
    </div>
    <div class="billing-view" data-billing-view="invoices">
    <section class="billing-panel" id="subscription-invoices"><h2>Invoices &amp; payment</h2><p class="billing-muted">Open an invoice to view its dates or payment options.</p>
        @forelse($invoices as $invoice)
        <details class="billing-review" @if($invoice->status !== 'paid' && $invoice->status !== 'cancelled') open @endif>
            <summary><span class="billing-code">{{ $invoice->invoice_number }}</span> · ₦{{ number_format($invoice->amount, 2) }} · <span class="billing-chip {{ $invoice->reversed_at ? 'reversed' : $invoice->status }}">{{ $invoice->reversed_at ? 'Reversed' : ucfirst($invoice->status) }}</span></summary>
            <div class="billing-note"><strong>{{ ucfirst(str_replace('_', ' ', $invoice->operation ?? 'Legacy invoice — review needed')) }}</strong> · {{ number_format($invoice->student_count ?? 0) }} students<br>@if($invoice->start_on_confirmation)Starts on payment confirmation; dates below are an estimate. @endif @if($invoice->period_starts_at){{ \Carbon\CarbonImmutable::parse($invoice->period_starts_at)->format('d M Y') }} through {{ \Carbon\CarbonImmutable::parse($invoice->period_ends_at)->subSecond()->format('d M Y') }}. @endif Due {{ $invoice->due_date }}.@if($invoice->cancellation_reason)<br>Cancellation: {{ $invoice->cancellation_reason }}@endif</div>
            <a class="billing-btn" href="{{ route('billing.v3.invoice.pdf', $invoice->id) }}">Download invoice PDF</a>
            @if(!$invoice->terms_hash)<p class="billing-muted">This invoice predates immutable payment attempts. Platform support must reconcile its original payment references before collecting or crediting it.</p>
            @if($isSuper && $invoice->status !== 'cancelled')<details class="billing-review"><summary>Reconcile verified legacy payment</summary><p class="billing-note billing-warning">Match the original ledger receipt to the bank/provider statement first. Link an existing preserved period to avoid granting access twice. This action records evidence and repairs entitlement; it does not charge or refund money.</p><form method="POST" action="{{ route('billing.v3.legacy', $invoice->id) }}" class="billing-form">@csrf<div class="billing-field"><label>Original confirmed ledger / bank reference</label><input name="reference" required minlength="3" maxlength="150" value="{{ $invoice->payment_ref }}"></div><div class="billing-field"><label>Verified paid capacity</label><input name="capacity" type="number" min="51" required value="{{ $invoice->student_count }}"></div><div class="billing-field"><label>Link preserved legacy period</label><select name="legacy_period_id"><option value="">Create missing entitlement only</option>@foreach($periods as $legacyPeriod)@if($legacyPeriod->legacy && !$legacyPeriod->reversed_at)<option value="{{ $legacyPeriod->id }}">Period #{{ $legacyPeriod->id }} · {{ $legacyPeriod->capacity }} students</option>@endif @endforeach</select></div><div class="billing-field"><label>Verified original start date</label><input name="start_date" type="date" required></div><div class="billing-field"><label>Verified paid-through date</label><input name="end_date" type="date" required></div><div class="billing-field billing-wide"><label>Evidence and explanation</label><textarea name="reason" minlength="20" maxlength="2000" required></textarea></div><label class="billing-checkbox billing-wide"><input name="funds_verified" type="checkbox" value="1" required>I independently verified the full payment and original period, checked for existing entitlement, and matched the receipt to this invoice.</label><button class="billing-btn primary">Record evidence &amp; reconcile legacy entitlement</button></form></details>@endif
            @elseif(in_array($invoice->status, ['pending','overdue'], true) && !$invoice->reversed_at)
            <div class="billing-row" style="margin-top:14px">@foreach($gateways as $gateway)@if($gateway['available'] && $gateway['name'] !== 'bank_transfer')<form method="POST" action="{{ route('billing.v3.checkout', $invoice->id) }}">@csrf<input type="hidden" name="gateway" value="{{ $gateway['name'] }}"><button class="billing-btn primary">Continue with {{ ucfirst($gateway['name']) }}</button></form>@endif @endforeach</div>
            @foreach($gateways as $gateway)@if($gateway['name'] === 'bank_transfer')<div class="billing-note">Bank transfer · <strong>{{ $gateway['bank_name'] }}</strong><br>{{ $gateway['account_name'] }} · <span class="billing-code">{{ $gateway['account_number'] }}</span><br>Transfer exactly ₦{{ number_format($invoice->amount, 2) }}. Capacity remains blocked while the transfer is being reviewed.</div><form method="POST" action="{{ route('billing.v3.transfer', $invoice->id) }}" class="billing-row">@csrf<label class="billing-field" style="flex:1">Bank transfer reference<input name="transfer_reference" required minlength="3" maxlength="150" autocomplete="off"></label><button class="billing-btn">Submit for verification</button></form>@endif @endforeach
            @if(!$attempts->contains(fn($a) => $a->invoice_id === $invoice->id && !in_array($a->status, ['failed','cancelled','refunded'], true)))<details class="billing-review"><summary>Cancel this unpaid invoice</summary><form method="POST" action="{{ route('billing.v3.cancel', $invoice->id) }}">@csrf<label class="billing-field">Reason<textarea name="reason" required minlength="10" maxlength="2000"></textarea></label><button class="billing-btn danger">Cancel invoice</button></form></details>@endif
            @endif
        </details>
        @empty<div class="billing-empty">No invoices yet. <a href="#subscription-purchase">Preview a purchase</a> to get started.</div>@endforelse
        <div style="margin-top:16px">{{ $invoices->links() }}</div>
    </section>

    </div>
    <div class="billing-view" data-billing-view="payments">
    @if($isSuper)
    <details class="billing-panel"><summary><strong>Payment recovery & delivery health</strong></summary><div class="billing-note">Last scheduled recovery run: <strong>{{ $health['last_run']?->updated_at ?? 'Not yet recorded — configure the scheduler' }}</strong><br>Pending platform notifications: {{ $health['pending_notifications'] }} · Delivery failures awaiting retry: {{ $health['failed_deliveries'] }}.<br>Run the documented scheduler setup if the recovery timestamp is more than 10 minutes old.</div>@foreach($gateways as $configuredGateway)@if(!$configuredGateway['available'])<p class="billing-note billing-warning">{{ ucfirst($configuredGateway['name']) }} is configured in test mode and cannot activate production subscriptions. Configure live gateway credentials in platform payment settings.</p>@endif @endforeach</details>
    @endif
    <section class="billing-panel" id="subscription-payments"><h2>{{ $isSuper ? 'Payment verification & recovery' : 'Payment status & references' }}</h2><p class="billing-muted">Online payments are verified with the provider. Bank transfers stay pending until receipt of funds is confirmed.</p>
        @forelse($attempts as $attempt)<details class="billing-review"><summary>{{ ucfirst(str_replace('_', ' ', $attempt->gateway)) }} · ₦{{ number_format($attempt->amount_minor / 100, 2) }} · <span class="billing-chip {{ $attempt->status }}">{{ ucfirst($attempt->status) }}</span></summary>
            <p class="billing-note">Payment reference: <span class="billing-code">{{ $attempt->reference }}</span><br>Bank/receipt reference: <strong>{{ $attempt->evidence_reference ?? 'Not submitted' }}</strong><br>Confirmed by: {{ $attempt->confirmed_by ?? 'Provider / not confirmed' }} @if($attempt->confirmation_reason)<br>Evidence note: {{ $attempt->confirmation_reason }}@endif @if($attempt->last_error)<br><strong>Review:</strong> {{ $attempt->last_error }}@endif @if($attempt->verified_amount_minor && $attempt->verified_amount_minor > $attempt->amount_minor)<br><strong>Overpayment for review:</strong> ₦{{ number_format(($attempt->verified_amount_minor - $attempt->amount_minor) / 100, 2) }}@endif</p>
            @if(!$attempt->applied_at && !$attempt->refunded_at && $attempt->gateway !== 'bank_transfer')<form method="POST" action="{{ route('billing.v3.verify') }}">@csrf<input type="hidden" name="reference" value="{{ $attempt->reference }}"><button class="billing-btn">Check with payment provider</button></form>@endif
            @if($isSuper && $attempt->status === 'submitted' && $attempt->gateway === 'bank_transfer')
            <form method="POST" action="{{ route('billing.v3.confirm', $attempt->id) }}" class="billing-form">@csrf<div class="billing-field"><label>Submitted bank reference</label><input name="reference" value="{{ $attempt->evidence_reference }}" readonly></div><div class="billing-field billing-wide"><label for="evidence-{{ $attempt->id }}">Verification evidence / bank receipt details</label><textarea id="evidence-{{ $attempt->id }}" name="reason" minlength="10" maxlength="2000" required placeholder="Record how the funds were matched to this invoice."></textarea></div><label class="billing-checkbox billing-wide"><input type="checkbox" name="funds_verified" value="1" required>I have independently verified receipt of the full invoice amount, matched this reference, and reviewed the invoice capacity and dates above.</label><button class="billing-btn primary">Confirm payment &amp; apply entitlement</button></form>
            @endif
            @if($attempt->refunded_at)<p class="billing-note">Recorded external refund: ₦{{ number_format($attempt->refunded_minor / 100, 2) }} · {{ $attempt->refund_reference }}</p>@endif
            @if($isSuper && $attempt->verified_at && !$attempt->refunded_at && (!$attempt->applied_at || $attempt->verified_amount_minor > $attempt->amount_minor))
            <details class="billing-review"><summary>Record verified external refund</summary><p class="billing-note">Record a refund of an unapplied charge or the excess overpayment only. Valid paid capacity remains unchanged. This does not transfer money.</p><form method="POST" action="{{ route('billing.v3.refund', $attempt->id) }}" class="billing-form">@csrf<div class="billing-field"><label>External refund reference</label><input name="reference" minlength="3" maxlength="150" required></div><div class="billing-field billing-wide"><label>Independent verification evidence</label><textarea name="reason" minlength="20" maxlength="2000" required></textarea></div><label class="billing-checkbox billing-wide"><input type="checkbox" name="refund_verified" value="1" required>I verified that the external refund completed and matched it to this charge.</label><button class="billing-btn danger">Record completed refund</button></form></details>
            @endif
        </details>@empty<div class="billing-empty">No payment attempts recorded.</div>@endforelse
    </section>
    @if($isSuper && $alerts->isNotEmpty())<section class="billing-panel"><h2>Provider payment / reversal alerts</h2>@foreach($alerts as $alert)<p class="billing-note billing-warning">A provider payment, overpayment, refund or dispute needs review. Match it against the provider dashboard, then record the verified reversal above. Reference: <span class="billing-code">{{ $alert->event_key }}</span></p><form method="POST" action="{{ route('billing.v3.resolve-alert', $alert->id) }}" class="billing-row">@csrf<label class="billing-field" style="flex:1">Resolution evidence<textarea name="reason" minlength="20" maxlength="2000" required placeholder="Record the provider outcome and related reversal event, or why no entitlement change was needed."></textarea></label><button class="billing-btn">Record alert resolution</button></form>@endforeach</section>@endif
    </div>
    <div class="billing-view" data-billing-view="history">
    <section class="billing-panel" id="subscription-periods"><h2>Subscription periods</h2><div class="billing-table"><table class="finance-responsive-table" role="table"><thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Start</th><th scope="col" role="columnheader">Paid through</th><th scope="col" role="columnheader" data-numeric>Capacity</th><th scope="col" role="columnheader">Cycle</th><th scope="col" role="columnheader">Record</th></tr></thead><tbody role="rowgroup">@forelse($periods as $period)<tr role="row"><td role="cell" data-label="Start">{{ \Carbon\CarbonImmutable::parse($period->starts_at)->format('d M Y') }}</td><td role="cell" data-label="Paid through">{{ \Carbon\CarbonImmutable::parse($period->ends_at)->subSecond()->format('d M Y') }}</td><td role="cell" data-label="Capacity" data-numeric>{{ number_format($period->capacity) }}</td><td role="cell" data-label="Cycle">{{ $period->billing_cycle }}</td><td role="cell" data-label="Record">{{ $period->reversed_at ? 'Reversed' : ($period->legacy ? 'Preserved legacy entitlement' : 'Confirmed payment') }}</td></tr>@empty<tr role="row"><td role="cell" colspan="5">Free capacity; no paid period recorded.</td></tr>@endforelse</tbody></table></div></section>
    <section class="billing-panel"><h2>Entitlement history</h2><p class="billing-muted">Changes record the invoice, payment attempt, actor, effective dates and any reversal.</p><div class="billing-table"><table class="finance-responsive-table" role="table"><thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Recorded</th><th scope="col" role="columnheader">Operation</th><th scope="col" role="columnheader" data-numeric>Capacity</th><th scope="col" role="columnheader">Actor / evidence</th><th scope="col" role="columnheader">Action</th></tr></thead><tbody role="rowgroup">@forelse($events as $event)<tr role="row"><td role="cell" data-label="Recorded">{{ $event->created_at }}</td><td role="cell" data-label="Operation">{{ str_replace('_',' ', $event->operation) }}<small>Invoice #{{ $event->invoice_id ?? '—' }}</small></td><td role="cell" data-label="Capacity" data-numeric>{{ $event->capacity_before }} → {{ $event->capacity_after }}</td><td role="cell" data-label="Actor / evidence">{{ $event->actor_id ?? 'Verified provider' }}<small>{{ $event->evidence_reference }} {{ $event->reason }}</small></td><td role="cell" data-label="Action">@if($isSuper && in_array($event->operation, ['initial','renewal','top_up','legacy_reconciled'], true) && !$events->contains('reversal_of_id', $event->id))<details><summary>Record confirmed reversal</summary><form method="POST" action="{{ route('billing.v3.reverse', $event->id) }}">@csrf<label class="billing-field">External refund/chargeback reference<input name="reference" minlength="3" maxlength="150" required></label><label class="billing-field">Evidence and reason<textarea name="reason" minlength="10" maxlength="2000" required></textarea></label><label class="billing-checkbox"><input type="checkbox" name="refund_verified" value="1" required>I verified the external reversal. This records its entitlement effect and does not transfer money.</label><button class="billing-btn danger">Record reversal</button></form></details>@else — @endif</td></tr>@empty<tr role="row"><td role="cell" colspan="5">No entitlement changes yet.</td></tr>@endforelse</tbody></table></div></section>
    </div>
    </div>
    </div>
    @endif
</div>
@endsection

@push('scripts')

<script>
(() => {
    const nav = document.querySelector('.billing-view-nav');
    if (!nav) return;

    const views = {
        '#subscription-overview': 'overview',
        '#subscription-purchase': 'overview',
        '#subscription-invoices': 'invoices',
        '#subscription-payments': 'payments',
        '#subscription-periods': 'history',
    };
    const sections = document.querySelectorAll('[data-billing-view]');
    const links = nav.querySelectorAll('a');
    const updateView = () => {
        const hash = window.location.hash;
        const destination = hash ? document.getElementById(hash.slice(1)) : null;
        const selected = views[hash] || destination?.closest('[data-billing-view]')?.dataset.billingView
            || (new URLSearchParams(window.location.search).has('page') ? 'invoices' : 'overview');

        sections.forEach(section => { section.hidden = section.dataset.billingView !== selected; });
        links.forEach(link => {
            if (views[link.hash] === selected) link.setAttribute('aria-current', 'page');
            else link.removeAttribute('aria-current');
        });
        if (hash === '#subscription-purchase' || (destination && !views[hash])) {
            destination?.scrollIntoView({block: 'start'});
        } else if (hash) {
            nav.scrollIntoView({block: 'nearest'});
        }
    };

    window.addEventListener('hashchange', updateView);
    updateView();
})();
</script>

@if($account)
<script>
(()=>{const form=document.getElementById('billing-purchase'),preview=document.getElementById('billing-preview'),box=document.getElementById('billing-quote'),hash=document.getElementById('billing-terms-hash');if(!form)return;let revision=0;form.addEventListener('input',()=>{revision++;hash.value='';box.textContent='Your selection changed. Preview the updated price and dates.'});preview.addEventListener('click',async()=>{if(!form.reportValidity())return;const requestRevision=revision;preview.disabled=true;box.textContent='Calculating…';try{const response=await fetch(@json(route('billing.v3.quote')),{method:'POST',headers:{'Accept':'application/json','X-CSRF-TOKEN':form.querySelector('[name="_token"]').value},body:new FormData(form)});const data=await response.json();if(requestRevision!==revision)return;if(!response.ok)throw new Error(Object.values(data.errors||{}).flat().join(' ')||data.message||'The quote could not be calculated.');hash.value=data.terms_hash;box.textContent='₦'+Number(data.amount).toLocaleString('en-NG',{minimumFractionDigits:2,maximumFractionDigits:2})+' · '+data.student_count+' total students · '+data.period_starts_at.slice(0,10)+' through '+data.paid_through+'; '+(data.start_on_confirmation?'starts when payment is confirmed. ':'')+(data.operation==='top_up'?'Only extra slots are billed; existing expiry stays the same.':'Capacity applies to this new period, not every future renewal.')}catch(error){if(requestRevision===revision)box.textContent=error.message}finally{preview.disabled=false}})})();
</script>
@endif
@endpush

