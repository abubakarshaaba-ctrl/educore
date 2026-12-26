<?php

namespace App\Models\Concerns;

trait StoresAttendanceDay
{
    // Store the register key as a calendar day even on databases that do
    // not implicitly truncate a timestamp written to a DATE column.
    public function setAttendanceDateAttribute($value): void
    {
        $this->attributes['attendance_date'] = $value === null
            ? null
            : $this->asDateTime($value)->toDateString();
    }
}
