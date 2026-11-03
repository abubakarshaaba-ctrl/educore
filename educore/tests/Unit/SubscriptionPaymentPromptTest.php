<?php
namespace Tests\Unit;
use Illuminate\Support\Facades\DB;
class SubscriptionPaymentPromptTest extends \Tests\Support\BillingTestCase
{
    public function test_prompt_uses_the_current_period_and_reappears_at_its_capacity(): void
    {
        for($i=0;$i<49;$i++)DB::table('students')->insert(['tenant_id'=>1,'status'=>'active']);
        self::assertFalse($this->accounts->summary($this->school())['payment_required']);
        DB::table('students')->insert(['tenant_id'=>1,'status'=>'active']);
        self::assertTrue($this->accounts->summary($this->school())['payment_required']);
        $this->pay($this->invoice(51));self::assertFalse($this->accounts->summary($this->school())['payment_required']);
        DB::table('students')->insert(['tenant_id'=>1,'status'=>'active']);
        self::assertTrue($this->accounts->summary($this->school())['payment_required']);
    }
}
