<?php

namespace App\Services\Notifications;

use App\Models\PlatformAgent;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Schema;

final class AgentActivityPush
{
    // Persist only an opaque event identifier, kind and recipient binding.
    // The financial amount, message content and device token are not copied.
    public function enqueue(PlatformAgent $agent, string $kind, string $eventKey): void
    {
        if (!$agent->is_active || $agent->trashed()) return;
        try {
            if (!Schema::hasTable('agent_activity_push_outbox') || !Schema::hasTable('agent_chat_push_devices')) {
                Log::warning('Agent activity push storage unavailable. Run migrations.');
                return;
            }
            DB::table('agent_chat_push_devices')->where('agent_id', $agent->id)->whereNull('admin_id')
                ->select('id')->chunkById(100, function ($devices) use ($agent, $kind, $eventKey) {
                    foreach ($devices as $device) {
                        DB::table('agent_activity_push_outbox')->insertOrIgnore([
                            'agent_id' => $agent->id, 'device_id' => $device->id,
                            'event_key' => $eventKey, 'kind' => $kind, 'available_at' => now(),
                            'created_at' => now(), 'updated_at' => now(),
                        ]);
                    }
                });
        } catch (\Throwable $error) {
            Log::warning('Could not enqueue agent activity push.', ['exception' => get_class($error)]);
        }
    }
}
