<?php

return [
    'page' => (string) env('EDU_FB_PAGE_ID', ''),
    'version' => env('EDU_FB_VERSION', ''),
    'token' => env('EDU_FB_PAGE_TOKEN', ''),
    'secret' => env('EDU_FB_APP_SECRET', ''),
    'verify' => env('EDU_FB_VERIFY_TOKEN', ''),
    'publish' => env('EDU_FB_PUBLISH', false) === true,
    'replies' => env('EDU_FB_REPLIES', false) === true,
];
