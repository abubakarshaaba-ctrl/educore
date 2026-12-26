<?php
namespace Tests\Unit;
use App\Models\PlatformSetting;
use Illuminate\Container\Container;
use Illuminate\Events\Dispatcher;
use Illuminate\Filesystem\Filesystem;
use Illuminate\Pagination\LengthAwarePaginator;
use Illuminate\Routing\Router;
use Illuminate\Routing\UrlGenerator;
use Illuminate\Session\ArraySessionHandler;
use Illuminate\Session\Store;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Route;
use Illuminate\Support\MessageBag;
use Illuminate\Support\ViewErrorBag;
use Illuminate\View\Compilers\BladeCompiler;
use Illuminate\View\Engines\CompilerEngine;
use Illuminate\View\Engines\EngineResolver;
use Illuminate\View\Factory;
use Illuminate\View\FileViewFinder;

class SubscriptionBillingViewTest extends \Tests\Support\BillingTestCase
{
    private $oldPaginatorResolver;
    protected function setUp(): void
    {
        parent::setUp();
        $this->oldPaginatorResolver=(new \ReflectionProperty(\Illuminate\Pagination\AbstractPaginator::class,'viewFactoryResolver'))->getValue();
    }
    protected function tearDown(): void
    {
        (new \ReflectionProperty(\Illuminate\Pagination\AbstractPaginator::class,'viewFactoryResolver'))->setValue(null,$this->oldPaginatorResolver);
        parent::tearDown();
    }
    public function test_school_and_superadmin_render_the_same_workspace_with_appropriate_controls(): void
    {
        $account=$this->school();$this->pay($this->invoice());
        for($i=0;$i<100;$i++)DB::table('students')->insert(['tenant_id'=>1,'status'=>'active']);
        $invoice=$this->invoice(130,'top_up');$this->billing->submitTransfer($invoice->id,'BANK-2026-0148');
        PlatformSetting::setValue('bank_transfer_bank_name','Example Bank');PlatformSetting::setValue('bank_transfer_account_name','EduCoreNG Collection');PlatformSetting::setValue('bank_transfer_account_number','0123456789');
        $container=Container::getInstance();$request=\Illuminate\Http\Request::create('http://127.0.0.1:8988/billing/manage?tenant_id=1');$container->instance('request',$request);
        $session=new Store('billing-view',new ArraySessionHandler(120));$session->start();$session->regenerateToken();$container->instance('session',$session);
        $router=new Router(new Dispatcher($container),$container);$container->instance('router',$router);Route::clearResolvedInstance('router');
        require __DIR__.'/../../routes/subscription-billing.php';$router->get('billing/subscription',fn()=>null)->name('billing.subscription');
        $router->getRoutes()->refreshNameLookups();$container->instance('url',new UrlGenerator($router->getRoutes(),$request));
        $scratch=sys_get_temp_dir().'/educore-billing-view-'.getmypid();if(!is_dir($scratch))mkdir($scratch,0777,true);
        file_put_contents($scratch.'/billing-test-layout.blade.php','<!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>EduCoreNG Billing Preview</title><style>body{margin:0;background:#f4f6fa;font-family:Arial,sans-serif;color:#102641}header.preview-bar{background:#102641;color:white;padding:17px 28px;font-weight:bold}main.preview-main{padding:28px}.preview-note{background:#fff7df;color:#694c0a;padding:10px 28px;font-size:12px}@media(max-width:540px){main.preview-main{padding:12px}}</style>@stack("styles")</head><body><header class="preview-bar">EduCoreNG · {{ $isSuper ? "Superadmin" : "School administrator" }}</header><div class="preview-note">Local preview with sample billing data. This page does not process real payments.</div><main class="preview-main">@yield("content")</main>@stack("scripts")</body></html>');
        $files=new Filesystem();$compiler=new BladeCompiler($files,$scratch);$engines=new EngineResolver();$engines->register('blade',fn()=>new CompilerEngine($compiler,$files));
        $finder=new FileViewFinder($files,[$scratch,__DIR__.'/../../resources/views']);$finder->addNamespace('pagination',dirname((new \ReflectionClass(LengthAwarePaginator::class))->getFileName()).'/resources/views');
        $factory=new Factory($engines,$finder,new Dispatcher($container));$factory->setContainer($container);$container->instance('view',$factory);$factory->share('errors',(new ViewErrorBag())->put('default',new MessageBag()));
        LengthAwarePaginator::viewFactoryResolver(fn()=>$factory);
        $invoices=DB::table('platform_invoices')->where('tenant_id',1)->latest('id')->get();
        $data=['account'=>$account,'schools'=>collect([$account]),'summary'=>$this->accounts->summary($account),
            'invoices'=>new LengthAwarePaginator($invoices,$invoices->count(),15,1),
            'attempts'=>DB::table('subscription_payment_attempts')->get(),'events'=>DB::table('subscription_entitlement_events')->get(),
            'periods'=>DB::table('subscription_periods')->get(),'alerts'=>collect(),'gateways'=>$this->gateways->available(),
            'purchaseKey'=>'preview-purchase-0001','layout'=>'billing-test-layout','health'=>['last_run'=>null,'pending_notifications'=>0,'failed_deliveries'=>0]];
        foreach([false,true] as $super){
            $html=$factory->make('billing.workspace',$data+['isSuper'=>$super])->render();
            self::assertStringContainsString('Additional enrollment remains blocked',$html);
            self::assertStringContainsString('BANK-2026-0148',$html);self::assertStringContainsString('Total capacity after purchase',$html);
            if($super)self::assertStringContainsString('Confirm payment &amp; apply entitlement',$html);else self::assertStringNotContainsString('Confirm payment &amp; apply entitlement',$html);
            self::assertStringNotContainsString('name="students_capacity"',$html);
            if($output=getenv('BILLING_PREVIEW_DIR')){if(!is_dir($output))mkdir($output,0777,true);file_put_contents($output.'/billing-'.($super?'superadmin':'school-admin').'.html',$html);}
        }
        $routes=$router->getRoutes();self::assertSame(\App\Http\Controllers\BillingWorkspaceController::class.'@confirm',$routes->getByName('billing.v3.confirm')->getActionName());
        self::assertContains('super.admin',$routes->getByName('billing.v3.confirm')->gatherMiddleware());
        self::assertContains('super.admin',$routes->getByName('billing.v3.reverse')->gatherMiddleware());
    }
}

function base_path_for_billing_test(): string
{
    // Locate the active Composer dependency root without assuming the repository's vendor path in CI.
    return dirname((new \ReflectionClass(\Illuminate\Foundation\Application::class))->getFileName(),5);
}
