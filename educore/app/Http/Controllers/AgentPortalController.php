<?php
namespace App\Http\Controllers;

use App\Models\PlatformAgent;
use App\Models\PlatformSetting;
use App\Notifications\AgentUpdateNotification;
use App\Models\AgentReferral;
use App\Models\AgentMessage;
use App\Models\AgentMessageRead;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Session;

class AgentPortalController extends Controller
{
    // ── Helper ────────────────────────────────────────────────────────
    use ResolvesAgentSession;

    // ── Auth ──────────────────────────────────────────────────────────
    public function loginForm()
    {
        if (request()->wantsJson()) return response()->json(['csrf' => csrf_token()])->header('Cache-Control', 'no-store');
        if (Session::get('agent_id')) return redirect()->route('agent.portal.dashboard');
        return view('agent.login');
    }

    public function login(Request $request)
    {
        $request->validate([
            'email'    => ['required','email'],
            'password' => ['required'],
        ]);

        $agent = PlatformAgent::where('email', $request->email)->first();
        if (!$agent || !$agent->password || !Hash::check($request->password, $agent->password)) {
            if ($request->wantsJson()) return response()->json(['message' => 'Invalid email or password.'], 422);
            return back()->withErrors(['email' => 'Invalid credentials. Contact platform admin if you need access.']);
        }
        if (!$agent->is_active) {
            if ($request->wantsJson()) return response()->json(['message' => 'Your agent account is inactive.'], 403);
            return back()->withErrors(['email' => 'Your agent account has been deactivated.']);
        }

        $request->session()->regenerate();
        Session::put(['agent_id' => $agent->id, 'agent_password_version' => hash('sha256', $agent->password)]);
        $agent->update(['last_login_at' => now()]);
        if ($request->wantsJson()) return response()->json(['csrf' => csrf_token(), 'name' => $agent->name, 'agent_id' => $agent->id]);
        return redirect()->route('agent.portal.dashboard');
    }

    public function logout(Request $request)
    {
        if (($hash = $request->session()->pull('agent_chat_device')) && \Illuminate\Support\Facades\Schema::hasTable('agent_chat_push_devices')) {
            \Illuminate\Support\Facades\DB::table('agent_chat_push_devices')->where('token_hash', $hash)
                ->where('agent_id', $request->session()->get('agent_id'))->delete();
        }
        Session::forget(['agent_id', 'agent_password_version']);
        if ($request->wantsJson()) return response()->json(['message' => 'Signed out.']);
        return redirect()->route('agent.portal.login');
    }

    // ── Register (public onboarding) ──────────────────────────────────
    public function registerForm()
    {
        return view('agent.register');
    }

    public function register(Request $request)
    {
        $data = $request->validate([
            'name'     => ['required','string','max:150'],
            'email'    => ['required','email','unique:platform_agents,email'],
            'phone'    => ['required','string','max:30'],
            'state'    => ['required','string','max:80'],
            'password' => ['required','min:8','confirmed'],
        ]);

        $settings = PlatformSetting::valueFor('agent_programme_settings', [
            'default_commission_rate' => 10,
        ]);

        $agent = PlatformAgent::create([
            'name'            => $data['name'],
            'email'           => $data['email'],
            'phone'           => $data['phone'],
            'state'           => $data['state'],
            'password'        => Hash::make($data['password']),
            'commission_rate' => $settings['default_commission_rate'] ?? 10,
            'is_active'       => false, // pending approval
            'referral_code'   => strtoupper(\Illuminate\Support\Str::random(8)),
        ]);

        // A saved application is a conversion; it does not mean approval.
        app(\App\Services\MarketingAnalytics::class)->registration($request, 'agent_applied');

        AgentUpdateNotification::send($agent, 'Agent application received', 'The EduCoreNG team will review your application and email you when your account is approved.', false);

        if ($request->wantsJson()) return response()->json(['message' => 'Application received and awaiting approval.'], 201);
        return view('agent.registered', compact('agent'));
    }

    // ── Dashboard ─────────────────────────────────────────────────────
    public function dashboard()
    {
        $agent = $this->agent();
        $referrals = AgentReferral::where('agent_id', $agent->id)
            ->with('tenant')->latest()->limit(10)->get();
        $stats = [
            'total_schools'   => AgentReferral::where('agent_id', $agent->id)->count(),
            'approved'        => AgentReferral::where('agent_id', $agent->id)->whereIn('status', ['approved', 'paid'])->count(),
            'total_earned'    => $agent->total_earned ?? 0,
            'unpaid'          => $agent->unpaidBalance(),
        ];
        $unreadCount = AgentMessage::whereIn('audience', ['all', 'active'])->whereNotIn('id',
            AgentMessageRead::where('agent_id', $agent->id)->pluck('message_id')
        )->count();
        $chatUnread = app(\App\Services\AgentChat\AgentChatService::class)->unread('agent', (int) $agent->id);

        if (request()->wantsJson()) return response()->json($stats + [
            'name' => $agent->name, 'referral' => $agent->referralLink(), 'unread' => $unreadCount,
            'chat_unread' => $chatUnread['total'],
            'chat_group_unread' => $chatUnread['group'],
            'chat_private_unread' => $chatUnread['private'],
        ]);
        return view('agent.dashboard', compact('agent','referrals','stats','unreadCount'));
    }

    // ── My Schools ────────────────────────────────────────────────────
    public function schools()
    {
        $agent     = $this->agent();
        $referrals = AgentReferral::where('agent_id', $agent->id)
            ->with('tenant')->latest()->paginate(20)->withQueryString();
        if (request()->wantsJson()) return response()->json([
            'items' => $referrals->getCollection()->map(fn ($row) => ['title' => $row->tenant?->name, 'detail' => $row->status]),
            'more' => $referrals->hasMorePages(),
        ]);
        return view('agent.schools', compact('agent','referrals'));
    }

    // ── Earnings ─────────────────────────────────────────────────────
    public function earnings()
    {
        $agent    = $this->agent();
        $referrals= AgentReferral::where('agent_id', $agent->id)->whereIn('status', ['approved', 'paid'])
            ->with('tenant')->latest()->paginate(20)->withQueryString();
        $payouts  = \App\Models\AgentPayout::where('agent_id', $agent->id)->latest()->paginate(20, ['*'], 'payouts_page')->withQueryString();
        if (request()->wantsJson()) return response()->json([
            'items' => $payouts->getCollection()->map(fn ($row) => ['title' => '₦'.number_format($row->amount, 2), 'detail' => $row->status]),
            'more' => $payouts->hasMorePages(),
        ]);
        return view('agent.earnings', compact('agent','referrals','payouts'));
    }

    // ── Messages ──────────────────────────────────────────────────────
    public function messages()
    {
        $agent    = $this->agent();
        $messages = AgentMessage::whereIn('audience', ['all', 'active'])->latest()->paginate(20);
        // Mark all as read
        foreach ($messages as $msg) {
            AgentMessageRead::firstOrCreate(
                ['message_id' => $msg->id, 'agent_id' => $agent->id],
                ['read_at' => now()]
            );
        }
        if (request()->wantsJson()) return response()->json([
            'items' => $messages->getCollection()->map(fn ($row) => ['title' => $row->subject, 'detail' => $row->body]),
            'more' => $messages->hasMorePages(),
        ]);
        return view('agent.messages', compact('agent','messages'));
    }

    // ── Profile ───────────────────────────────────────────────────────
    public function profile()
    {
        $agent = $this->agent();
        if (request()->wantsJson()) return response()->json($agent->only(['phone', 'state', 'bank_name', 'bank_account_number', 'bank_account_name']));
        return view('agent.profile', compact('agent'));
    }

    public function updateProfile(Request $request)
    {
        $agent = $this->agent();
        $data  = $request->validate([
            'phone'               => ['nullable','string','max:30'],
            'state'               => ['nullable','string','max:80'],
            'bank_name'           => ['nullable','string','max:100'],
            'bank_account_number' => ['nullable','string','max:30'],
            'bank_account_name'   => ['nullable','string','max:150'],
        ]);
        $agent->update($data);
        if ($request->wantsJson()) return response()->json(['message' => 'Profile updated.']);
        return back()->with('success', 'Profile updated.');
    }

    public function updatePassword(Request $request)
    {
        $agent = $this->agent();
        $data  = $request->validate([
            'current_password' => ['required'],
            'password'         => ['required','min:8','confirmed'],
        ]);
        if (!Hash::check($data['current_password'], $agent->password)) {
            if ($request->wantsJson()) return response()->json(['message' => 'Current password is incorrect.'], 422);
            return back()->withErrors(['current_password' => 'Current password is incorrect.']);
        }
        $agent->update(['password' => Hash::make($data['password'])]);
        Session::put('agent_password_version', hash('sha256', $agent->password));
        $request->session()->regenerate(true);

        if ($request->wantsJson()) return response()->json(['csrf' => csrf_token(), 'message' => 'Password changed.']);
        return back()->with('success', 'Password changed.');
    }
}



