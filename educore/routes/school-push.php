<?php

use App\Http\Controllers\SchoolPushController;
use Illuminate\Support\Facades\Route;

// Serve workers from stable same-origin URLs even when the shared-host
// document root is above Laravel's public directory.
foreach (['school-push-notifications', 'agent-chat-notifications'] as $directory) {
    Route::get("/{$directory}/sw.js", function () use ($directory) {
        return response()->file(public_path($directory.'/sw.js'), [
            'Content-Type' => 'application/javascript; charset=UTF-8',
            'Cache-Control' => 'no-cache',
        ]);
    });
}

Route::middleware(['auth', 'active.account', 'tenant', 'tenant.access'])
    ->prefix('school-push')->name('school-push.')->group(function () {
        Route::match(['post', 'delete'], 'device', [SchoolPushController::class, 'device'])
            ->middleware('throttle:30,1')->name('device');
        Route::post('test', [SchoolPushController::class, 'test'])
            ->middleware('throttle:5,1')->name('test');
        Route::get('open/{kind}/{id?}', [SchoolPushController::class, 'open'])
            ->whereIn('kind', ['announcement', 'message_thread', 'calendar_event', 'attendance', 'exam_supervision', 'platform_broadcast', 'test'])
            ->whereNumber('id')->name('open');
    });
