<?php

namespace Tests\Support;

use App\Models\Student;
use App\Models\Tenant;
use App\Models\PlatformSetting;
use App\Services\Billing\BillingAccountService;
use App\Services\Billing\SubscriptionBillingService;
use App\Services\Billing\SubscriptionGatewayService;
use App\Services\Billing\BillingAccessService;
use App\Services\Billing\BillingMaintenanceService;
use Carbon\Carbon;
use Carbon\CarbonImmutable;
use Illuminate\Container\Container;
use Illuminate\Config\Repository;
use Illuminate\Database\Capsule\Manager as Capsule;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Events\Dispatcher;
use Illuminate\Support\Facades\Facade;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Str;
use Illuminate\Translation\ArrayLoader;
use Illuminate\Translation\Translator;
use Illuminate\Validation\Factory;
use Illuminate\Validation\ValidationException;
use PHPUnit\Framework\TestCase;

abstract class BillingTestCase extends TestCase
{
    protected $oldApp; protected $oldContainer; protected $oldResolver; protected $oldDispatcher;
    protected Capsule $database;
    protected SubscriptionBillingService $billing;
    protected BillingAccountService $accounts;
    protected SubscriptionGatewayService $gateways;

    protected function setUp(): void
    {
        parent::setUp();
        $this->oldApp = Facade::getFacadeApplication(); $this->oldContainer = Container::getInstance();
        $this->oldResolver = Model::getConnectionResolver(); $this->oldDispatcher = Model::getEventDispatcher();
        $container = new class extends Container {
            public function abort($code,$message='',$headers=[]) { throw new \Symfony\Component\HttpKernel\Exception\HttpException($code,$message,null,$headers); }
        }; Container::setInstance($container);
        $container->instance('config', new Repository(['app' => ['url' => 'https://educoreng.online', 'timezone' => 'UTC']]));
        $this->database = new Capsule($container); $this->database->addConnection(['driver'=>'sqlite','database'=>':memory:']);
        $this->database->setEventDispatcher(new Dispatcher($container)); $this->database->bootEloquent();
        $container->instance('db', $this->database->getDatabaseManager());
        $container->instance('db.schema', $this->database->getConnection()->getSchemaBuilder());
        $container->instance('auth', new class { public function check(){return false;} public function user(){return null;} });
        $container->instance('validator', new Factory(new Translator(new ArrayLoader(), 'en'), $container));
        $container->instance('encrypter', new \Illuminate\Encryption\Encrypter(str_repeat('x',32),'AES-256-CBC'));
        $container->instance('url', new class { public function route($name,$parameters=[],$absolute=true){return 'https://educoreng.online/billing/payment-return?'.http_build_query($parameters);} });
        $container->instance(\Illuminate\Contracts\Routing\ResponseFactory::class, new class {
            public function make($content='',$status=200,$headers=[]) { return new \Illuminate\Http\Response($content,$status,$headers); }
            public function json($data=[],$status=200,$headers=[]) { return new \Illuminate\Http\JsonResponse($data,$status,$headers); }
        });
        $container->instance(\Illuminate\Contracts\Debug\ExceptionHandler::class, new class { public function report(\Throwable $e){} });
        $container->instance(\Illuminate\Http\Client\Factory::class, new \Illuminate\Http\Client\Factory());
        Facade::clearResolvedInstances(); Facade::setFacadeApplication($container); Model::clearBootedModels();
        Carbon::setTestNow('2026-11-02 12:00:00'); CarbonImmutable::setTestNow('2026-11-02 12:00:00');
        $schema = $this->database->getConnection()->getSchemaBuilder();
        $schema->create('tenants', function(Blueprint $t){$t->id();$t->string('name');$t->string('status')->default('active');$t->unsignedInteger('students_capacity')->nullable();$t->date('subscription_expires_at')->nullable();$t->timestamps();$t->softDeletes();});
        $schema->create('students',function(Blueprint $t){$t->id();$t->unsignedBigInteger('tenant_id');$t->string('first_name')->default('Student');$t->string('status')->default('active');$t->timestamps();$t->softDeletes();});
        $schema->create('platform_invoices',function(Blueprint $t){$t->id();$t->unsignedBigInteger('tenant_id');$t->unsignedBigInteger('plan_id')->nullable();$t->string('invoice_number')->unique();$t->decimal('amount',12,2);$t->unsignedInteger('student_count')->nullable();$t->string('billing_cycle');$t->string('status');$t->date('due_date')->nullable();$t->timestamp('paid_at')->nullable();$t->string('payment_method')->nullable();$t->string('payment_ref')->nullable();$t->string('payment_reference')->nullable();$t->text('notes')->nullable();$t->timestamps();});
        $schema->create('platform_payments',function(Blueprint $t){$t->id();$t->unsignedBigInteger('tenant_id');$t->unsignedBigInteger('subscription_id')->nullable();$t->string('reference')->unique();$t->decimal('amount',12,2);$t->string('currency');$t->string('status');$t->string('payment_method');$t->text('description');$t->unsignedBigInteger('confirmed_by')->nullable();$t->timestamp('paid_at');$t->timestamps();});
        $schema->create('platform_settings',function(Blueprint $t){$t->id();$t->string('key')->unique();$t->text('value')->nullable();$t->string('type')->default('string');$t->string('group')->default('general');$t->string('label')->nullable();$t->timestamps();});
        $migration = require __DIR__.'/../../database/migrations/2026_11_02_000001_unify_subscription_billing.php'; $migration->up();
        DB::table('tenants')->insert(['id'=>1,'name'=>'School One','status'=>'active']);
        DB::table('tenants')->insert(['id'=>2,'name'=>'School Two','status'=>'active']);
        $this->accounts = new BillingAccountService(); $this->billing = new SubscriptionBillingService($this->accounts); $this->gateways = new SubscriptionGatewayService();
        $container->instance(BillingAccountService::class,$this->accounts); $container->instance(SubscriptionBillingService::class,$this->billing); $container->instance(SubscriptionGatewayService::class,$this->gateways);
    }

    protected function tearDown(): void
    {
        Carbon::setTestNow(); CarbonImmutable::setTestNow();
        if($this->oldResolver) Model::setConnectionResolver($this->oldResolver); else Model::unsetConnectionResolver();
        if($this->oldDispatcher) Model::setEventDispatcher($this->oldDispatcher); else Model::unsetEventDispatcher();
        Model::clearBootedModels(); Facade::clearResolvedInstances(); Facade::setFacadeApplication($this->oldApp); Container::setInstance($this->oldContainer);
        parent::tearDown();
    }

    protected function school(): Tenant { return Tenant::findOrFail(1); }
    protected function invoice(int $capacity=100,string $operation='initial',string $cycle='termly'): object { return $this->billing->createInvoice($this->school(),$operation,$cycle,$capacity,(string)Str::uuid()); }
    protected function pay(object $invoice): object
    {
        $attempt=$this->billing->submitTransfer($invoice->id,'BANK-'.Str::uuid());
        $this->billing->confirmTransfer($attempt->id,9,$attempt->evidence_reference,'Verified exact funds on the bank statement.');
        return DB::table('subscription_payment_attempts')->find($attempt->id);
    }
    protected function rejected(callable $action): void
    {
        try{$action();self::fail('Expected the operation to be rejected.');}catch(ValidationException $e){self::assertNotEmpty($e->errors());}
    }

}
