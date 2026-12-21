<?php

namespace Tests\Concerns;

use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

trait CreatesOnboardingDependencies
{
    private function createOnboardingDependencies(): void
    {
        // Billing checks active enrolment even for newly provisioned schools.
        Schema::create('students', function (Blueprint $table) {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->string('status');
            $table->softDeletes();
        });

        // Term creation seeds default assessments for unassigned class levels.
        Schema::create('assessment_types', function (Blueprint $table) {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('term_id');
            $table->string('name');
            $table->decimal('weight_percentage');
            $table->boolean('is_exam');
            $table->timestamps();
        });

        Schema::create('assessment_type_class_level', function (Blueprint $table) {
            $table->unsignedBigInteger('assessment_type_id');
            $table->unsignedBigInteger('class_level_id');
            $table->timestamps();
        });
    }
}
