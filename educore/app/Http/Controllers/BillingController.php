<?php
namespace App\Http\Controllers;
use Illuminate\Http\Request;
class BillingController extends BillingWorkspaceController
{
    public function submitBankTransfer(Request $request, int $invoice)
    {
        return $this->transfer($request, $invoice);
    }
}
