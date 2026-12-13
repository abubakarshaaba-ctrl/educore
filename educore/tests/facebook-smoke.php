<?php
if (PHP_SAPI !== 'cli') {
    exit;
}
require __DIR__.'/../app/Services/FacebookWebhook.php';
use App\Services\FacebookWebhook as Hook;

function checkFacebook(bool $ok): void {
    if (!$ok) { throw new RuntimeException('Facebook check failed'); }
}
$signature = 'sha256='.hash_hmac('sha256', 'body', 'test');
checkFacebook(Hook::signed('body', $signature, 'test'));
checkFacebook(!Hook::signed('modified', $signature, 'test'));
checkFacebook(!Hook::signed('body', $signature, ''));
$event = ['sender'=>['id'=>'45'], 'recipient'=>['id'=>'123'], 'timestamp'=>2000000,
    'message'=>['mid'=>'id1','text'=>'Demo!']];
$deliver = fn ($e, $now = 2001) => iterator_to_array(Hook::events(
    ['object'=>'page','entry'=>[['id'=>'123','messaging'=>[$e]]]], '123', $now));
checkFacebook($deliver($event)[0][2]['recipient']['id'] === '45');
checkFacebook(!$deliver($event, 3800));
checkFacebook(!$deliver(['recipient'=>['id'=>'99']] + $event));
checkFacebook(!$deliver(['sender'=>['id'=>'123']] + $event));
$event['message']['is_echo'] = true;
checkFacebook(!$deliver($event));
foreach (['payment dispute', 'hi please refund', 'reset password', 'school fees', ''] as $text) {
    checkFacebook(Hook::answer($text) === null);
}
checkFacebook(str_contains(Hook::answer('AGENT'), '10%'));
echo "Facebook checks passed\n";
