<?php
namespace App\Http\Controllers;

use App\Models\AgentPayout;
use App\Notifications\AgentUpdateNotification;
use App\Models\PlatformAgent;
use App\Models\AgentReferral;
use App\Models\PlatformSetting;
use App\Models\Tenant;
use App\Services\AgentChat\AgentChatService;
use Illuminate\Http\Request;
use Illuminate\Support\Str;
use Illuminate\Support\Facades\DB;

class AgentController extends Controller
{
    private function guard(): void
    {
        abort_unless(auth()->user()?->is_super_admin, 403);
    }

    public function index(Request $request)
    {
        $this->guard();

        $filters = $request->validate(['q' => ['nullable', 'string', 'max:150'], 'status' => ['nullable', 'in:active,inactive,removed']]);
        $agents = PlatformAgent::withCount('referrals')
            ->when($filters['q'] ?? null, function ($query, $search) {
                $query->where(fn ($match) => $match->where('name', 'like', "%{$search}%")
                    ->orWhere('email', 'like', "%{$search}%")->orWhere('referral_code', 'like', "%{$search}%"));
            })
            ->when($filters['status'] ?? null, fn ($query, $status) => $status === 'removed'
                ? $query->onlyTrashed()
                : $query->where('is_active', $status === 'active'))
            ->latest()->paginate(20)->withQueryString();
        $stats  = [
            'total_agents'      => PlatformAgent::count(),
            'active_agents'     => PlatformAgent::where('is_active', true)->count(),
            'total_commissions' => PlatformAgent::withTrashed()->sum('total_earned') ?? 0,
            'unpaid'            => PlatformAgent::withTrashed()->selectRaw('SUM(total_earned - total_paid) as unpaid')->value('unpaid') ?? 0,
        ];
        $settings = $this->getSettings();
        $chatUnread = app(AgentChatService::class)->unread(AgentChatService::RECIPIENT_ADMIN, (int) auth()->id());
        return view('super.agents', compact('agents', 'stats', 'settings', 'chatUnread'));
    }

    public function store(Request $request)
    {
        $this->guard();

        $data = $request->validate([
            'name'            => ['required', 'string', 'max:150'],
            'email'           => ['required', 'email', 'unique:platform_agents'],
            'phone'           => ['nullable', 'string'],
            'state'           => ['nullable', 'string'],
            'commission_rate' => ['required', 'numeric', 'min:1', 'max:50'],
        ]);
        $data['referral_code'] = strtoupper(Str::random(8));
        PlatformAgent::create($data);
        return back()->with('success', 'Agent created. Referral code: ' . $data['referral_code']);
    }

    public function show(PlatformAgent $agent)
    {
        $this->guard();

        $referrals = AgentReferral::where('agent_id', $agent->id)
            ->with('tenant')->latest()->paginate(20);
        $payouts = $agent->payouts()->latest()->paginate(15, ['*'], 'payouts_page')->withQueryString();

        return view('super.agent-show', compact('agent', 'referrals', 'payouts'));
    }

    public function destroy(PlatformAgent $agent)
    {
        $this->guard();

        DB::transaction(function () use ($agent) {
            $record = PlatformAgent::query()->lockForUpdate()->findOrFail($agent->id);
            $record->update(['is_active' => false]);
            DB::table('agent_password_reset_tokens')->where('email', $record->email)->delete();
            $record->delete();
        });

        return redirect()->route('super.agents.index')->with('success', 'Agent removed. Commission and payout history is retained.');
    }

    public function toggle(PlatformAgent $agent)
    {
        $this->guard();

        $agent->update(['is_active' => !$agent->is_active]);
        if ($agent->is_active) {
            AgentUpdateNotification::send($agent, 'Your EduCoreNG agent account is active', 'You can now sign in to your agent portal.');
        }

        return back()->with('success', 'Agent status updated.');
    }

    public function updatePassword(Request $request, PlatformAgent $agent)
    {
        $this->guard();

        $data = $request->validate([
            'password' => ['required', 'string', 'min:8', 'confirmed'],
        ]);

        $agent->update([
            'password' => \Illuminate\Support\Facades\Hash::make($data['password']),
        ]);

        return back()->with('success', 'Agent password updated.');
    }

    public function approveCommission(AgentReferral $referral)
    {
        $this->guard();

        $approved = DB::transaction(function () use ($referral) {
            $locked = AgentReferral::query()->whereKey($referral->id)->lockForUpdate()->firstOrFail();
            if ($locked->status !== 'pending') {
                return false;
            }

            $locked->update(['status' => 'approved']);
            PlatformAgent::withTrashed()->whereKey($locked->agent_id)->increment('total_earned', $locked->commission_amount);

            return true;
        });

        if (!$approved) {
            return back()->withErrors(['commission' => 'This commission has already been reviewed. No duplicate credit was added.']);
        }
        if (!$referral->agent->trashed()) AgentUpdateNotification::send($referral->agent, 'Agent commission approved', 'A commission of ₦'.number_format($referral->commission_amount, 2).' was added to your earnings.', $referral->agent->is_active);

        if ($referral->agent && !$referral->agent->trashed()) {
            app(\App\Services\Notifications\AgentActivityPush::class)->enqueue($referral->agent, 'commission', 'commission-'.$referral->id);
        }
        return back()->with('success', 'Commission approved.');
    }

    public function recordPayment(Request $request, PlatformAgent $agent)
    {
        $this->guard();

        $data = $request->validate([
            'amount' => ['required', 'numeric', 'decimal:0,2', 'min:1'],
            'note'   => ['nullable', 'string', 'max:255'],
        ]);
        $result = DB::transaction(function () use ($agent, $data) {
            $locked = PlatformAgent::withTrashed()->whereKey($agent->id)->lockForUpdate()->firstOrFail();
            $max = $locked->unpaidBalance();
            if ($data['amount'] > $max) {
                return $max;
            }

            $locked->increment('total_paid', $data['amount']);
            return AgentPayout::create([
                'agent_id' => $locked->id,
                'amount' => $data['amount'],
                'reference' => 'PAYOUT-' . strtoupper(Str::random(12)),
                'bank_name' => $locked->bank_name,
                'account_number' => $locked->bank_account_number,
                'status' => 'paid',
                'note' => $data['note'] ?? 'Recorded manually by Platform Super Admin.',
                'processed_by' => auth()->id(),
            ]);
        });

        if (!$result instanceof AgentPayout) {
            return back()->withErrors(['amount' => 'Cannot pay more than unpaid balance of NGN ' . number_format($result)]);
        }
        if (!$agent->trashed()) AgentUpdateNotification::send($agent, 'Agent payout recorded', 'EduCoreNG recorded a payout of ₦'.number_format($data['amount'], 2).'. See your payout history for details.', $agent->is_active);

        app(\App\Services\Notifications\AgentActivityPush::class)->enqueue($agent, 'payout', 'payout-'.$result->id);
        return back()->with('success', '₦' . number_format($data['amount'], 2) . ' recorded as paid to ' . $agent->name . '.');
    }

    // ── Broadcast Message to Agents ──────────────────────────────────
    public function sendMessage(Request $request)
    {
        $this->guard();

        $data = $request->validate([
            'subject'  => ['required','string','max:200'],
            'body'     => ['required','string'],
            'audience' => ['required','in:all,active,inactive'],
        ]);
        $data['sent_by'] = auth()->id();
        $data['sent_at'] = now();
        $message = \App\Models\AgentMessage::create($data);
        PlatformAgent::query()
            ->when($data['audience'] !== 'all', fn ($query) => $query->where('is_active', $data['audience'] === 'active'))
            ->eachById(function (PlatformAgent $agent) use ($data, $message) {
                AgentUpdateNotification::send($agent, $data['subject'], $data['body'], $agent->is_active);
                app(\App\Services\Notifications\AgentActivityPush::class)->enqueue($agent, 'announcement', 'announcement-'.$message->id);
            });

        return back()->with('success', 'Announcement saved; email delivery attempted and opted-in active agent push alerts queued.');
    }

    // ── Activate Agent + Set Password ────────────────────────────────
    public function activate(Request $request, PlatformAgent $agent)
    {
        $this->guard();

        $agent->update(['is_active' => true]);

        AgentUpdateNotification::send($agent, 'Your EduCoreNG agent account is active', 'Your account has been approved. Sign in to the Agent Portal or use Forgot your password to set your credentials.');

        return back()->with('success', "Agent {$agent->name} activated. They can now log in to the portal.");
    }

    // ── Record Commission from subscription payment ───────────────────
    // Called from PaymentGatewayController::paystackWebhook() on successful subscription.
    // Commission is calculated as a PERCENTAGE of the subscription sale amount.
    // If agent has reached the bonus threshold (number of schools), their bonus
    // commission rate is applied instead of the base rate.
    public static function recordReferralCommission(int $tenantId, float $saleAmount): void
    {
        $tenant = \App\Models\Tenant::find($tenantId);
        if (!$tenant || !$tenant->referred_by_agent_id) return;

        $agent = PlatformAgent::find($tenant->referred_by_agent_id);
        if (!$agent || !$agent->is_active) return;

        // Get programme settings to check bonus rate
        $settings = PlatformSetting::valueFor('agent_programme_settings', [
            'bonus_threshold' => 5,
            'bonus_amount'    => 0, // bonus_amount stores bonus % rate
        ]);

        // Count approved referrals for this agent to determine which rate applies
        $approvedCount = \App\Models\AgentReferral::where('agent_id', $agent->id)
            ->where('status', 'approved')->count();

        $bonusThreshold = (int) ($settings['bonus_threshold'] ?? 5);
        $bonusRate      = (float) ($settings['bonus_amount'] ?? 0);

        // Apply bonus % rate if agent has hit threshold and bonus rate > base rate
        $applicableRate = $agent->commission_rate;
        $rateNote       = "Base rate {$applicableRate}%";

        if ($bonusRate > 0 && $approvedCount >= $bonusThreshold && $bonusRate > $agent->commission_rate) {
            $applicableRate = $bonusRate;
            $rateNote       = "Bonus rate {$applicableRate}% (reached {$bonusThreshold} referrals)";
        }

        $commission = round($saleAmount * ($applicableRate / 100), 2);
        $autoApprove = (bool) ($settings['auto_approve'] ?? false);

        \App\Models\AgentReferral::create([
            'agent_id'          => $agent->id,
            'tenant_id'         => $tenantId,
            'sale_amount'       => $saleAmount,
            'commission_amount' => $commission,
            'status'            => $autoApprove ? 'approved' : 'pending',
            'sale_date'         => now()->toDateString(),
            'notes'             => ($autoApprove ? 'Auto-approved' : 'Awaiting Platform Super Admin review') . " after subscription payment. {$rateNote}.",
        ]);

        if (!$autoApprove) {
            return;
        }

        // Approval credits earnings only. A bank account on file is not proof
        // that money was transferred; payouts remain a separately recorded
        // Super Admin action with a durable AgentPayout audit record.
        $agent->increment('total_earned', $commission);
    }

    // ── Agent Programme Settings ──────────────────────────────────────
    public function settings()
    {
        $this->guard();

        $settings = $this->getSettings();
        return view('super.agent-settings', compact('settings'));
    }

    public function saveSettings(Request $request)
    {
        $this->guard();

        $data = $request->validate([
            'default_commission_rate' => ['required', 'numeric', 'min:1', 'max:50'],
            'bonus_threshold'         => ['nullable', 'numeric', 'min:0'],
            'bonus_amount'            => ['nullable', 'numeric', 'min:0', 'max:50'],
            'auto_approve'            => ['boolean'],
            'payment_cycle'           => ['required', 'in:weekly,monthly,manual'],
            'min_payout'              => ['nullable', 'numeric', 'min:0'],
            'programme_name'          => ['nullable', 'string', 'max:100'],
            'programme_description'   => ['nullable', 'string'],
            'terms_text'              => ['nullable', 'string'],
        ]);
        $data['auto_approve'] = $request->boolean('auto_approve');
        PlatformSetting::setValue(
            'agent_programme_settings',
            $data,
            'json',
            'agents',
            'Agent Programme Settings'
        );
        return back()->with('success', 'Agent programme settings saved.');
    }

    private function getSettings(): array
    {
        return PlatformSetting::valueFor('agent_programme_settings', [
            'default_commission_rate' => 10,
            'bonus_threshold'         => 5,
            'bonus_amount'            => 15,
            'auto_approve'            => false,
            'payment_cycle'           => 'monthly',
            'min_payout'              => 5000,
            'programme_name'          => 'EduCoreNG School Referral Programme',
            'programme_description'   => 'Earn commission when a school you refer pays for its EduCoreNG termly or annual student subscription.',
            'terms_text'              => '',
        ]);
    }
}


