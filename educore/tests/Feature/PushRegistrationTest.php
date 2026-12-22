<?php

namespace Tests\Feature;

use App\Http\Controllers\Api\PushController;
use App\Models\DeviceToken;
use App\Models\User;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Schema;
use Tests\TestCase;

class PushRegistrationTest extends TestCase
{
    protected function setUp(): void
    {
        parent::setUp();

        if (config('database.default') !== 'sqlite' || config('database.connections.sqlite.database') !== ':memory:') {
            $this->markTestSkipped('Push registration tests require sqlite :memory:.');
        }

        Schema::dropIfExists('device_tokens');
        Schema::dropIfExists('users');

        Schema::create('users', function (Blueprint $table) {
            $table->id();
            $table->unsignedBigInteger('tenant_id')->nullable();
            $table->string('name');
            $table->string('email')->nullable();
            $table->string('password')->nullable();
            $table->boolean('is_active')->default(true);
            $table->timestamps();
            $table->softDeletes();
        });

        Schema::create('device_tokens', function (Blueprint $table) {
            $table->id();
            $table->unsignedBigInteger('user_id');
            $table->string('token', 255)->unique();
            $table->string('platform', 20)->default('android');
            $table->timestamp('last_seen_at')->nullable();
            $table->timestamps();
        });
    }

    public function test_canonical_and_legacy_mobile_payloads_register_and_unregister_the_device(): void
    {
        $first = User::create(['tenant_id' => 1, 'name' => 'First User', 'is_active' => true]);
        $second = User::create(['tenant_id' => 1, 'name' => 'Second User', 'is_active' => true]);
        $controller = app(PushController::class);

        $canonical = Request::create('/api/v1/push/register', 'POST', [
            'token' => 'fcm-device-token',
            'platform' => 'android',
        ]);
        $canonical->setUserResolver(fn () => $first);
        $this->assertSame(200, $controller->registerToken($canonical)->status());
        $this->assertDatabaseHas('device_tokens', [
            'user_id' => $first->id,
            'token' => 'fcm-device-token',
            'platform' => 'android',
        ]);

        $legacy = Request::create('/api/v1/devices/register', 'POST', [
            'fcm_token' => 'fcm-device-token',
            'platform' => 'android',
        ]);
        $legacy->setUserResolver(fn () => $second);
        $this->assertSame(200, $controller->registerToken($legacy)->status());
        $this->assertSame($second->id, DeviceToken::where('token', 'fcm-device-token')->value('user_id'));
        $this->assertSame(1, DeviceToken::count());

        $unregister = Request::create('/api/v1/devices/unregister', 'POST', [
            'fcm_token' => 'fcm-device-token',
        ]);
        $unregister->setUserResolver(fn () => $second);
        $this->assertSame(200, $controller->unregisterToken($unregister)->status());
        $this->assertDatabaseMissing('device_tokens', ['token' => 'fcm-device-token']);
    }
    public function test_browser_registration_rebinds_and_unsubscribe_cannot_delete_another_users_device(): void
    {
        $first = User::create(['tenant_id' => 1, 'name' => 'First Browser User', 'is_active' => true]);
        $second = User::create(['tenant_id' => 2, 'name' => 'Second Browser User', 'is_active' => true]);
        $controller = app(\App\Http\Controllers\SchoolPushController::class);

        $firstSession = new \Illuminate\Session\Store('first', new \Illuminate\Session\ArraySessionHandler(120));
        $secondSession = new \Illuminate\Session\Store('second', new \Illuminate\Session\ArraySessionHandler(120));
        $request = Request::create('/school-push/device', 'POST', ['token' => 'web-token']);
        $request->setLaravelSession($firstSession);
        $request->setUserResolver(fn () => $first);
        $this->assertSame(204, $controller->device($request)->status());
        $this->assertDatabaseHas('device_tokens', ['token' => 'web-token', 'user_id' => $first->id, 'platform' => 'web']);

        $request = Request::create('/school-push/device', 'POST', ['token' => 'web-token']);
        $request->setLaravelSession($secondSession);
        $request->setUserResolver(fn () => $second);
        $this->assertSame(204, $controller->device($request)->status());

        $request = Request::create('/school-push/device', 'DELETE');
        $request->setLaravelSession($firstSession);
        $request->setUserResolver(fn () => $first);
        $this->assertSame(204, $controller->device($request)->status());
        $this->assertDatabaseHas('device_tokens', ['token' => 'web-token', 'user_id' => $second->id, 'platform' => 'web']);

        $request = Request::create('/school-push/device', 'DELETE');
        $request->setLaravelSession($secondSession);
        $request->setUserResolver(fn () => $second);
        $this->assertSame(204, $controller->device($request)->status());
        $this->assertDatabaseMissing('device_tokens', ['token' => 'web-token']);
    }

    public function test_android_alerts_are_scoped_to_each_active_device_owner(): void
    {
        $push = new class extends \App\Services\Notifications\PushNotificationService {
            public array $sent = [];

            public function send(string $deviceToken, string $title, string $body, array $data = []): bool
            {
                $this->sent[$deviceToken] = $data;

                return true;
            }
        };
        $first = User::create(['tenant_id' => 1, 'name' => 'Parent', 'is_active' => true]);
        $next = User::create(['tenant_id' => 2, 'name' => 'Teacher', 'is_active' => true]);
        foreach ([[$first, 'phone'], [$first, 'tablet'], [$next, 'other']] as [$user, $token]) {
            $request = Request::create('/api/v1/push/register', 'POST', ['token' => $token, 'platform' => 'android']);
            $request->setUserResolver(fn () => $user);
            app(PushController::class)->registerToken($request);
        }
        $data = ['destination_type' => 'attendance', 'destination_id' => '25'];
        $this->assertSame(2, $push->sendToUser($first, 'Attendance', 'Update', $data)['sent']);
        $this->assertSame($data + ['school_recipient' => '1:'.$first->id], $push->sent['phone']);
        $this->assertSame($push->sent['phone'], $push->sent['tablet']);
        $this->assertArrayNotHasKey('other', $push->sent);
    }
}
