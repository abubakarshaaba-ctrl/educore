<?php

namespace App\Models;

use Illuminate\Database\Eloquent\SoftDeletes;

class Admission extends BaseTenantModel
{
    use SoftDeletes;

    protected $table = 'admissions';

    protected $fillable = [
        'tenant_id',
        'application_number',
        'first_name',
        'last_name',
        'other_names',
        'date_of_birth',
        'gender',
        'religion',
        'nationality',
        'state_of_origin',
        'lga_of_origin',
        'is_beginner',
        'address',
        'applying_for_class_level_id',
        'previous_school',
        'previous_class',
        'guardian_name',
        'guardian_phone',
        'guardian_email',
        'guardian_relationship',
        'guardian_occupation',
        'guardian_address',
        'academic_year',
        'passport_photo',
        'birth_certificate',
        'last_report_card',
        'portal_token',
        'portal_email_verified',
        'source',
        'status',
        'notes',
        'application_date',
        'reviewed_by',
        'decision_date',
        'enrolled_as_student_id',
        'payment_reference', 'payment_status', 'application_fee_due', 'application_fee_gateway', 'application_fee_paid_at', 'transfer_reference', 'transfer_bank_id', 'transfer_verified_by',
        'interview_date', 'interview_score', 'interview_notes',
        'offer_letter_sent', 'offer_sent_at',
    ];

    protected $casts = [
        'date_of_birth' => 'date',
        'application_date' => 'date',
        'decision_date' => 'date',
        'interview_date' => 'date',
        'interview_score' => 'float',
        'is_beginner' => 'boolean',
        'portal_email_verified' => 'boolean',
        'offer_letter_sent' => 'boolean',
        'offer_sent_at' => 'datetime',
    ];

    public function applyingForClassLevel()
    {
        return $this->belongsTo(\App\Models\ClassLevel::class, 'applying_for_class_level_id');
    }

    public function tenant()
    {
        return $this->belongsTo(Tenant::class);
    }

    public function enrolledStudent()
    {
        return $this->belongsTo(\App\Models\Student::class, 'enrolled_as_student_id');
    }
}

