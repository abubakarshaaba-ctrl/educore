<?php

namespace App\Http\Controllers;

use App\Models\PushSubscription;
use App\Services\Notifications\PushNotificationService;
use Illuminate\Http\Request;

/** Compatibility endpoints for the retired, undelivered VAPID queue. */
class PushNotificationController extends Controller
{
    public function subscribe(Request $request)
    {
        return response()->json(['message' => 'Use Enable school notifications in your portal to register this browser.'], 410);
    }

    public function unsubscribe(Request $request)
    {
        $endpoint = $request->validate(['endpoint' => ['required', 'string']])['endpoint'];
        PushSubscription::where('user_id', $request->user()->id)->where('endpoint', $endpoint)->delete();
        return response()->json(['status' => 'unsubscribed']);
    }

    public function sendTest(Request $request, PushNotificationService $push)
    {
        return app(SchoolPushController::class)->test($request, $push);
    }

    public function broadcast(Request $request)
    {
        abort_unless($request->user()?->isAdmin() && !session('impersonating_tenant_id'), 403);
        return redirect()->route('announcements.manage')->with('success', 'Publish an announcement to notify the authorized recipients.');
    }

    public function vapidKey()
    {
        return response()->json(['message' => 'Use the school notification enrollment in your portal.'], 410);
    }
}
