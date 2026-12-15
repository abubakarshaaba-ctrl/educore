<?php

namespace App\Notifications\Tenant;

use Illuminate\Notifications\Notification;
use Illuminate\Notifications\Messages\MailMessage;

class SubscriptionBillingNotification extends Notification
{
    public function __construct(private string $type, private array $payload, private string $schoolName) {}
    public function via(object $notifiable): array { return ['mail']; }
    public function toMail(object $notifiable): MailMessage
    {
        $mail = (new MailMessage)->greeting('Hello '.$notifiable->name.',');
        if ($this->type === 'payment_confirmed') {
            $mail->subject('EduCoreNG payment confirmed — '.$this->schoolName)
                ->line('Your verified payment of ₦'.number_format($this->payload['amount'], 2).' has been recorded.')
                ->line('Your billing page shows the capacity, effective dates and payment history. Top-ups do not extend your subscription expiry.');
        } else {
            $mail->subject('EduCoreNG subscription reminder — '.$this->schoolName)
                ->line('Your paid subscription runs through '.$this->payload['paid_through'].'.')
                ->line('Please review your renewal. Additional student capacity is activated only after payment confirmation.');
        }
        return $mail->action('Review Subscription & Billing', route('billing.subscription'));
    }
}
