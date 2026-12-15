<?php
namespace App\Notifications\Tenant;
use App\Models\Tenant;
use App\Services\Notifications\MailBranding;
use Illuminate\Bus\Queueable;
use Illuminate\Notifications\Messages\MailMessage;
use Illuminate\Notifications\Notification;
class TenantWelcomeNotification extends Notification
{
    use Queueable;
    public function __construct(public readonly Tenant $tenant, public readonly ?string $trialEndsAt = null) {}
    public function via(object $notifiable): array { return ['mail']; }
    public function toMail(object $notifiable): MailMessage
    {
        $mail = (new MailMessage)
            ->subject('Welcome to EduCoreNG — '.$this->tenant->name)
            ->greeting('Welcome, '.$notifiable->name.'!')
            ->line($this->tenant->name.' is now active on EduCoreNG.')
            ->line('Your administrator login is '.($notifiable->email ?: 'your registered email address').'.')
            ->action('Sign in to EduCoreNG', route('login'));
        if ($this->trialEndsAt) $mail->line('Trial access is available until '.$this->trialEndsAt.'.');
        $mail->line('Next: add your school settings, academic session, classes, subjects and staff.')
            ->line('Need help? Reply to this email or contact EduCoreNG Support on WhatsApp: +234 706 559 5768.');
        return MailBranding::platform($mail);
    }
}
