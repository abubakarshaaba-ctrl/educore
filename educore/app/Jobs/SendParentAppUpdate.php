<?php

namespace App\Jobs;

use App\Models\DeviceToken;
use App\Models\Student;
use App\Models\User;
use App\Services\Notifications\PushNotificationService;
use Illuminate\Contracts\Queue\ShouldQueue;
use Illuminate\Foundation\Queue\Queueable;
use Illuminate\Support\Facades\DB;

final class SendParentAppUpdate implements ShouldQueue
{
    use Queueable;

    public const RESULTS = 'parent_results';
    public const FEES = 'parent_fees';

    public function __construct(
        private readonly int $tenantId,
        private readonly int $studentId,
        private readonly string $destination,
        private readonly int $eventId,
    ) {}

    public static function schedule(Student $student, string $destination, int $eventId): void
    {
        $job = new self($student->tenant_id, $student->id, $destination, $eventId);
        DB::afterCommit(static function () use ($job) {
            // A notification outage must never undo or invalidate a settlement.
            try {
                dispatch($job);
            } catch (\Throwable $error) {
                report($error);
            }
        });
    }

    public function handle(PushNotificationService $push): void
    {
        $title = match ($this->destination) {
            self::RESULTS => 'New report card available',
            self::FEES => 'School fee payment received',
        };
        // Resolve links at delivery time in case a guardian has lost access.
        $student = Student::where('tenant_id', $this->tenantId)->find($this->studentId);
        if (! $student) {
            return;
        }

        $parents = $student->guardians()->where('guardians.tenant_id', $this->tenantId)
            ->whereNotNull('guardians.user_id')->pluck('guardians.user_id');
        $users = User::where('tenant_id', $this->tenantId)->where('role', 'parent')
            ->where('is_active', true)->whereIn('id', $parents)->pluck('id');
        $devices = DeviceToken::where('platform', 'android')->whereIn('user_id', $users)->get();
        foreach ($devices as $device) {
            $recipient = $this->tenantId.':'.$device->user_id;
            $push->send($device->token, $title, 'Open the parent portal to see details.', [
                'school_recipient' => $recipient,
                'type' => $this->destination,
                'destination_type' => $this->destination,
                'destination_id' => (string) $this->studentId,
                'tag' => $this->destination.':'.$this->studentId.':'.$this->eventId,
            ]);
        }
    }
}
