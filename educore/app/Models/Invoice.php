<?php

namespace App\Models;

use App\Models\BaseTenantModel;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Database\Eloquent\SoftDeletes;

class Invoice extends BaseTenantModel
{
    use SoftDeletes;

    protected $fillable = [
        'tenant_id', 'student_id', 'term_id', 'session_id',
        'invoice_number', 'total_amount', 'amount_paid', 'status', 'due_date',
        'generation_batch_id', 'discount_template_id', 'discount_amount', 'notes',
        'has_payment_plan', 'next_installment_due',
    ];

    protected function casts(): array
    {
        return [
            'total_amount' => 'float',
            'amount_paid'  => 'float',
            'due_date'     => 'date',
        ];
    }

    public function tenant(): BelongsTo { return $this->belongsTo(Tenant::class); }
    public function student(): BelongsTo { return $this->belongsTo(Student::class); }
    public function term(): BelongsTo { return $this->belongsTo(Term::class); }
    public function session(): BelongsTo { return $this->belongsTo(AcademicSession::class, 'session_id'); }
    public function items(): HasMany { return $this->hasMany(InvoiceItem::class); }
    public function transactions(): HasMany { return $this->hasMany(PaymentTransaction::class); }
    public function discounts(): HasMany { return $this->hasMany(InvoiceDiscount::class); }

    public function getBalanceAttribute(): float
    {
        return max(0, $this->total_amount - $this->amount_paid);
    }

    // Called inside the transaction that locks and updates this invoice.
    public function allocatePaymentToInstallments(float $amount, \DateTimeInterface $paidAt): void
    {
        if (!$this->has_payment_plan) {
            return;
        }

        $installments = FeeInstallment::where('invoice_id', $this->id)
            ->orderBy('installment_number')->lockForUpdate()->get();
        $remaining = (int) round($amount * 100);

        foreach ($installments as $installment) {
            $applied = min($remaining, (int) round($installment->balance * 100));
            if ($applied <= 0) {
                continue;
            }

            $remaining -= $applied;
            $installment->amount_paid = round($installment->amount_paid + $applied / 100, 2);
            $installment->status = round($installment->balance, 2) <= 0 ? 'paid' : 'partial';
            if ($installment->status === 'paid') {
                $installment->paid_date = $paidAt;
            }
            $installment->save();
        }

        $this->next_installment_due = $installments->where('status', '!=', 'paid')->sortBy('due_date')->first()?->due_date;
    }

    public function isPaid(): bool { return $this->status === 'paid'; }
    public function isUnpaid(): bool { return $this->status === 'unpaid'; }
    public function isPartial(): bool { return $this->status === 'partially_paid'; }
}
