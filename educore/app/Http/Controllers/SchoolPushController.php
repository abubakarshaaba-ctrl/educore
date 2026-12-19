<?php

namespace App\Http\Controllers;

use App\Models\DeviceToken;
use App\Models\MessageThread;
use App\Services\Auth\StrictWebRbacPolicy;
use App\Services\Notifications\PushNotificationService;
use Illuminate\Http\Request;

final class SchoolPushController extends Controller
{
    public function device(Request $request)
    {
        $user = $request->user();
        abort_unless($user && $user->tenant_id && $user->is_active && !$user->isSuperAdmin() && !session('impersonating_tenant_id'), 403);
        $owned = DeviceToken::where('user_id', $user->id)->where('platform', 'web');
        $previous = $request->session()->get('school_push_device');
        if ($request->isMethod('delete')) {
            if ($previous) (clone $owned)->whereKey($previous)->delete();
            $request->session()->forget('school_push_device');
            return response()->noContent();
        }
        $token = $request->validate(['token' => ['required', 'string', 'max:512']])['token'];
        $device = DeviceToken::updateOrCreate(['token' => $token], [
            'user_id' => $user->id, 'platform' => 'web', 'last_seen_at' => now(),
        ]);
        if ($previous && (int) $previous !== (int) $device->id) {
            (clone $owned)->whereKey($previous)->delete();
        }
        $request->session()->put('school_push_device', $device->id);
        return response()->noContent();
    }

    public function test(Request $request, PushNotificationService $push)
    {
        $user = $request->user();
        abort_unless($user && $user->tenant_id && $user->is_active && !$user->isSuperAdmin() && !session('impersonating_tenant_id'), 403);
        $device = DeviceToken::where('user_id', $user->id)->where('platform', 'web')
            ->find($request->session()->get('school_push_device'));
        abort_unless($device, 422, 'Enable notifications on this browser first.');
        $accepted = $push->sendSchoolBrowserAlert($device, ['type' => 'test']);
        return response()->json(['message' => $accepted
            ? 'Test accepted by Firebase. Check this browser for the alert.'
            : 'Firebase did not accept the test. Check the notification health page.'], $accepted ? 200 : 503);
    }

    // No account or school identifiers in the URL. Normal portal authorization
    // applies at the destination, including thread-level access checks.
    public function open(Request $request, string $kind, ?int $id = null)
    {
        $user = $request->user();
        abort_unless($user && $user->tenant_id && $user->is_active && !$user->isSuperAdmin() && !session('impersonating_tenant_id'), 403);
        if ($kind === 'message_thread' && $id && ($user->isParent() || $user->isStudent())) {
            $thread = MessageThread::where('tenant_id', $user->tenant_id)->findOrFail($id);
            $thread->loadMissing('student.guardians');
            $participant = (int) $thread->initiated_by === (int) $user->id
                || (int) $thread->recipient_user_id === (int) $user->id
                || $thread->replies()->where('sender_id', $user->id)->exists();
            $linked = $user->isParent()
                ? ($thread->audience === 'all_parents' || $thread->student?->guardians?->contains(fn ($guardian) =>
                    (int) $guardian->user_id === (int) $user->id && (int) $guardian->tenant_id === (int) $user->tenant_id))
                : ((int) $thread->student?->user_id === (int) $user->id);
            abort_unless($participant || $linked, 403);
            $thread->load(['replies.sender']);
            return view('portal.school-push-message', compact('thread'));
        }
        if ($user->isParent()) {
            return redirect()->route(match ($kind) {
                'attendance' => 'parent.attendance',
                'calendar_event' => 'parent.calendar',
                default => 'parent.notifications',
            });
        }
        if ($user->isStudent()) {
            return redirect()->route($kind === 'attendance' ? 'student.portal.attendance' : 'student.portal.dashboard');
        }
        $policy = app(StrictWebRbacPolicy::class);
        if ($kind === 'message_thread' && $id && $policy->moduleAllowed($user, 'messages')) {
            return redirect()->route('messages.thread', ['thread' => $id]);
        }
        if ($kind === 'calendar_event' && $policy->moduleAllowed($user, 'calendar.view')) {
            return redirect()->route('calendar.index');
        }
        if ($kind === 'exam_supervision' && $policy->moduleAllowed($user, 'exam-timetable')) {
            return redirect()->route('exam-timetable.my-supervision');
        }
        if ($kind === 'announcement' || $kind === 'platform_broadcast') {
            return redirect()->route('announcements.index');
        }
        return redirect()->route('staff.portal.dashboard');
    }
}
