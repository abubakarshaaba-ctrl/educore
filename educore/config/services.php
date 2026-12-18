<?php

return [

    /*
    |--------------------------------------------------------------------------
    | Third Party Services
    |--------------------------------------------------------------------------
    |
    | This file is for storing the credentials for third party services such
    | as Mailgun, Postmark, AWS and more. This file provides the de facto
    | location for this type of information, allowing packages to have
    | a conventional file to locate the various service credentials.
    |
    */

    'postmark' => [
        'key' => env('POSTMARK_API_KEY'),
    ],

    'resend' => [
        'key' => env('RESEND_API_KEY'),
    ],

    'ses' => [
        'key' => env('AWS_ACCESS_KEY_ID'),
        'secret' => env('AWS_SECRET_ACCESS_KEY'),
        'region' => env('AWS_DEFAULT_REGION', 'us-east-1'),
    ],

    'slack' => [
        'notifications' => [
            'bot_user_oauth_token' => env('SLACK_BOT_USER_OAUTH_TOKEN'),
            'channel' => env('SLACK_BOT_USER_DEFAULT_CHANNEL'),
        ],
    ],

    // Sole external AI provider for Lesson Planner and student notes.
    'groq' => [
        'key'   => env('GROQ_API_KEY'),
        'model' => env('GROQ_MODEL', 'llama-3.3-70b-versatile'),
    ],

    'fcm' => [
        'project_id'  => env('FCM_PROJECT_ID', 'educore-35d95'),
        'credentials' => env('FCM_CREDENTIALS_PATH', storage_path('app/firebase-service-account.json')),
        'credentials_json' => env('FCM_CREDENTIALS_JSON'),
    ],

    'chat_push' => [
        'apiKey' => env('FCM_WEB_API_KEY'),
        'appId' => env('FCM_WEB_APP_ID'),
        'messagingSenderId' => env('FCM_WEB_SENDER_ID'),
        'projectId' => env('FCM_PROJECT_ID', 'educore-35d95'),
        'vapidKey' => env('FCM_WEB_VAPID_PUBLIC_KEY'),
    ],

    'mobile_release' => [
        // Shared only between the live EduCoreNG server and the protected
        // Codemagic production environment. Never commit the actual token.
        'webhook_token' => env('MOBILE_RELEASE_WEBHOOK_TOKEN'),
    ],

];
