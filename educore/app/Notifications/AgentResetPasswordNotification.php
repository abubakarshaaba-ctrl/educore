<?php

namespace App\Notifications;

use App\Services\Notifications\MailBranding;
use Illuminate\Notifications\Messages\MailMessage;
use Illuminate\Notifications\Notification;

final class AgentResetPasswordNotification extends Notification
{
    public function __construct(private readonly string $token)
    {
    }

    public function via(object $notifiable): array
    {
        return ['mail'];
    }

    public function toMail(object $notifiable): MailMessage
    {
        $path = route('agent.portal.password.reset', ['token' => $this->token, 'email' => $notifiable->email], false);
        $expires = config('auth.passwords.agents.expire');

        return MailBranding::platform((new MailMessage)
            ->subject('Reset your EduCoreNG agent password')
            ->line('We received a request to reset the password for your EduCoreNG agent account.')
            ->action('Reset password', rtrim(config('app.url'), '/').$path)
            ->line("This link expires in {$expires} minutes. If you did not request it, you can ignore this email."));
    }
}

