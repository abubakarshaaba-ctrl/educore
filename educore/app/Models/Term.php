<?php

namespace App\Models;

use App\Models\BaseTenantModel;
use App\Services\AssessmentTemplateService;
use App\Services\FinalClassGraduationService;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Support\Facades\Schema;

class Term extends BaseTenantModel
{
    protected $fillable = [
        'tenant_id',
        'session_id',
        'name',
        'start_date',
        'end_date',
        'next_term_begins',
        'is_current',
    ];

    protected function casts(): array
    {
        return [
            'start_date'       => 'date',
            'end_date'         => 'date',
            'next_term_begins' => 'date',
            'is_current'       => 'boolean',
        ];
    }

    protected static function booted(): void
    {
        parent::booted();

        static::created(function (Term $term): void {
            // Keep the historical/global 30:70 fallback for schools or class
            // levels that have not adopted Assessment Templates yet.
            if (! $term->assessmentTypes()->whereDoesntHave('classLevels')->exists()) {
                $term->assessmentTypes()->createMany([
                    [
                        'tenant_id' => $term->tenant_id,
                        'name' => 'Continuous Assessment',
                        'weight_percentage' => 30,
                        'is_exam' => false,
                    ],
                    [
                        'tenant_id' => $term->tenant_id,
                        'name' => 'Examination',
                        'weight_percentage' => 70,
                        'is_exam' => true,
                    ],
                ]);
            }

            // Any class-level template assignments already made for this
            // academic session are inherited automatically by the new term.
            // The table guards keep isolated tests and partial migration states safe.
            if (Schema::hasTable('assessment_template_assignments')
                && Schema::hasTable('assessment_templates')
                && Schema::hasTable('assessment_template_components')) {
                app(AssessmentTemplateService::class)->materializeAssignmentsForTerm($term);
            }
        });

        static::updated(function (Term $term): void {
            if (!$term->wasChanged('is_current') || $term->is_current) {
                return;
            }

            app(FinalClassGraduationService::class)
                ->transitionForClosedTerm($term, auth()->user());
        });
    }

    public function tenant(): BelongsTo
    {
        return $this->belongsTo(Tenant::class);
    }

    public function session(): BelongsTo
    {
        return $this->belongsTo(AcademicSession::class, 'session_id');
    }

    /** Resolve from the report's calendar, even before the next term is activated. */
    public function nextReportTermStart(): ?\Illuminate\Support\Carbon
    {
        $number = $this->termNumber();
        if (!$number || !$this->end_date || !$this->tenant_id || !$this->session_id) {
            return null;
        }

        $candidates = self::query()
            ->where('tenant_id', $this->tenant_id)
            ->where('start_date', '>', $this->end_date->toDateString())
            ->orderBy('start_date');

        if ($number === 3) {
            $candidates->where('session_id', '!=', $this->session_id)->with('session');
        } else {
            $candidates->where('session_id', $this->session_id);
        }

        $next = $candidates->first();
        if (!$next || $next->termNumber() !== ($number % 3) + 1) {
            return null;
        }

        // Do not jump over a missing academic year when sessions have year labels.
        if ($number === 3
            && preg_match('/\b(\d{4})\b/', (string) $this->session?->name, $currentYear)
            && preg_match('/\b(\d{4})\b/', (string) $next->session?->name, $nextYear)
            && (int) $nextYear[1] !== (int) $currentYear[1] + 1) {
            return null;
        }

        return $next->start_date;
    }

    private function termNumber(): ?int
    {
        $name = strtolower(trim($this->name));

        return match (true) {
            (bool) preg_match('/\b(first|1st|one|1)\b/', $name) => 1,
            (bool) preg_match('/\b(second|2nd|two|2)\b/', $name) => 2,
            (bool) preg_match('/\b(third|3rd|three|3)\b/', $name) => 3,
            default => null,
        };
    }

    public function assessmentTypes(): HasMany
    {
        return $this->hasMany(AssessmentType::class);
    }

    public function invoices(): HasMany
    {
        return $this->hasMany(Invoice::class);
    }

    public function scores(): HasMany
    {
        return $this->hasMany(Score::class);
    }

    public function termSummaries(): HasMany
    {
        return $this->hasMany(TermlySummary::class);
    }

    public function termlySummaries(): HasMany
    {
        return $this->termSummaries();
    }

    public function termySummaries(): HasMany
    {
        return $this->termSummaries();
    }

    public function scopeCurrent($query)
    {
        return $query->where('is_current', true);
    }
}
