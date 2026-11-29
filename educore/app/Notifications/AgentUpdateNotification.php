<?php

namespace App\Notifications;

use App\Models\PlatformAgent;
use App\Services\Notifications\MailBranding;
use Illuminate\Notifications\Messages\MailMessage;
use Illuminate\Notifications\Notification;
use Throwable;

final class AgentUpdateNotification extends Notification
{
    public function __construct(
        private readonly string $title,
        private readonly string $body,
        private readonly bool $showPortalLink = true,
    ) {}

    public static function send(PlatformAgent $agent, string $title, string $body, bool $showPortalLink = true): void
    {
        try {
            $agent->notify(new self($title, $body, $showPortalLink));
        } catch (Throwable $exception) {
            report($exception);
        }
    }

    public function via(object $notifiable): array
    {
        return ['mail'];
    }

    public function toMail(object $notifiable): MailMessage
    {
        $mail = (new MailMessage)->subject($this->title)->line(e($this->body));
        if ($this->showPortalLink) {
            $mail->action('Open Agent Portal', rtrim(config('app.url'), '/').route('agent.portal.login', [], false));
        }

        return MailBranding::platform($mail);
    }
}

