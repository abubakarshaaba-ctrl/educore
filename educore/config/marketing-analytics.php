<?php

return [
    // Public production host only. No analytics cookie, external vendor or API key.
    'enabled' => env('MARKETING_ANALYTICS_ENABLED', true),
    'hosts' => ['educoreng.online', 'www.educoreng.online'],
];
