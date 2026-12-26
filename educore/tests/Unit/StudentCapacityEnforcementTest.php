<?php

namespace Tests\Unit;

use App\Models\Student;
use Illuminate\Container\Container;
use Illuminate\Database\Capsule\Manager as Capsule;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Events\Dispatcher;
use Illuminate\Support\Facades\Facade;
use Illuminate\Translation\ArrayLoader;
use Illuminate\Translation\Translator;
use Illuminate\Validation\Factory;
use Illuminate\Validation\ValidationException;
use PHPUnit\Framework\TestCase;

class StudentCapacityEnforcementTest extends TestCase
{
    private $previousFacadeApp;
    private $previousResolver;
    private $previousDispatcher;
    private Capsule $database;

    protected function setUp(): void
    {
        parent::setUp();
        $this->previousFacadeApp = Facade::getFacadeApplication();
        $this->previousResolver = Model::getConnectionResolver();
        $this->previousDispatcher = Model::getEventDispatcher();
        $container = new Container();
        $this->database = new Capsule($container);
        $this->database->addConnection(['driver' => 'sqlite', 'database' => ':memory:']);
        $this->database->setEventDispatcher(new Dispatcher($container));
        $this->database->bootEloquent();
        $container->instance('auth', new class {
            public function check() { return false; }
            public function user() { return null; }
        });
        $container->instance('db.schema', $this->database->getConnection()->getSchemaBuilder());
        $container->instance('validator', new Factory(new Translator(new ArrayLoader(), 'en'), $container));
        Facade::clearResolvedInstances();
        Facade::setFacadeApplication($container);
        Model::clearBootedModels();
        $schema = $this->database->getConnection()->getSchemaBuilder();
        $schema->create('tenants', function (Blueprint $table) {
            $table->id(); $table->string('name'); $table->integer('students_capacity')->nullable();
            $table->timestamps(); $table->softDeletes();
        });
        $schema->create('students', function (Blueprint $table) {
            $table->id(); $table->integer('tenant_id'); $table->string('first_name');
            $table->string('status')->default('active'); $table->timestamps(); $table->softDeletes();
        });
        $schema->create('platform_invoices', function (Blueprint $table) {
            $table->id(); $table->integer('tenant_id'); $table->integer('student_count');
            $table->string('status'); $table->string('payment_ref')->nullable();
        });
        $this->db()->table('tenants')->insert([
            ['id' => 1, 'name' => 'Free School', 'students_capacity' => null],
            ['id' => 2, 'name' => 'Other School', 'students_capacity' => 100],
        ]);
    }

    protected function tearDown(): void
    {
        if ($this->previousResolver) Model::setConnectionResolver($this->previousResolver);
        else Model::unsetConnectionResolver();
        if ($this->previousDispatcher) Model::setEventDispatcher($this->previousDispatcher);
        else Model::unsetEventDispatcher();
        Model::clearBootedModels();
        Facade::clearResolvedInstances();
        Facade::setFacadeApplication($this->previousFacadeApp);
        parent::tearDown();
    }

    public function test_last_free_slot_is_allowed_and_next_admission_is_blocked(): void
    {
        $this->seedStudents(49);
        $this->admit();
        self::assertSame(50, $this->activeCount());
        $this->assertBlocked(fn () => $this->admit());
        self::assertSame(50, $this->activeCount());
    }

    public function test_pending_invoice_and_transfer_reference_do_not_unlock_capacity(): void
    {
        $this->seedStudents(50);
        $this->db()->table('platform_invoices')->insert([
            'tenant_id' => 1, 'student_count' => 100, 'status' => 'pending', 'payment_ref' => 'AWAITING-VERIFICATION',
        ]);
        $this->assertBlocked(fn () => $this->admit());
        self::assertNull($this->db()->table('tenants')->where('id', 1)->value('students_capacity'));
    }

    public function test_confirmed_capacity_increase_unlocks_slots_and_stops_at_new_limit(): void
    {
        $this->seedStudents(50);
        $this->assertBlocked(fn () => $this->admit());
        // SubscriptionPaymentService applies this value only after verification.
        $this->db()->table('tenants')->where('id', 1)->update(['students_capacity' => 52]);
        $this->admit(); $this->admit();
        $this->assertBlocked(fn () => $this->admit());
        self::assertSame(52, $this->activeCount());
    }

    public function test_reactivation_and_restore_cannot_bypass_capacity(): void
    {
        $this->seedStudents(50);
        $student = Student::create(['tenant_id' => 1, 'first_name' => 'Inactive', 'status' => 'withdrawn']);
        $this->assertBlocked(fn () => $student->update(['status' => 'active']));
        self::assertSame('withdrawn', $student->fresh()->status);
        $id = $this->db()->table('students')->insertGetId([
            'tenant_id' => 1, 'first_name' => 'Deleted', 'status' => 'active', 'deleted_at' => '2020-01-01',
        ]);
        $deleted = Student::withTrashed()->findOrFail($id);
        $this->assertBlocked(fn () => $deleted->restore());
        self::assertNotNull($deleted->fresh()->deleted_at);
    }

    public function test_bulk_transaction_rolls_back_when_it_exceeds_capacity(): void
    {
        $this->seedStudents(49);
        $this->assertBlocked(function () {
            $this->db()->transaction(function () { $this->admit(); $this->admit(); });
        });
        self::assertSame(49, $this->activeCount());
    }

    public function test_existing_records_remain_editable_and_other_schools_keep_their_slots(): void
    {
        $this->seedStudents(51);
        $student = Student::firstOrFail();
        $student->update(['first_name' => 'Corrected']);
        self::assertSame('Corrected', $student->fresh()->first_name);
        Student::create(['tenant_id' => 2, 'first_name' => 'Other', 'status' => 'active']);
        self::assertSame(1, $this->db()->table('students')->where('tenant_id', 2)->count());
        $this->assertBlocked(fn () => $this->admit());
    }

    private function db() { return $this->database->getConnection(); }
    private function activeCount(): int { return $this->db()->table('students')->where('tenant_id', 1)->where('status', 'active')->whereNull('deleted_at')->count(); }
    private function seedStudents(int $count): void
    {
        for ($i = 0; $i < $count; $i++) {
            $this->db()->table('students')->insert(['tenant_id' => 1, 'first_name' => 'Existing', 'status' => 'active']);
        }
    }
    private function admit(): Student { return Student::create(['tenant_id' => 1, 'first_name' => 'New', 'status' => 'active']); }
    private function assertBlocked(callable $action): void
    {
        try { $action(); self::fail('Enrollment should have been blocked until payment confirmation.'); }
        catch (ValidationException $exception) {
            self::assertStringContainsString('until payment is confirmed', $exception->errors()['limit'][0]);
        }
    }
}

