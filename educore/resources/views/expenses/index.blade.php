@extends('layouts.app')
@section('title','Expenses')
@section('page-title','School Expenses')
@push('styles')
@include('partials.dashboard-metric-styles')
<style>
.page-grid{display:grid;grid-template-columns:minmax(0,1fr) minmax(300px,360px);gap:16px}
.page-grid>*{min-width:0}
.sg{display:grid;grid-template-columns:repeat(4,1fr);gap:12px;margin-bottom:16px}
.sc{background:white;border:1px solid var(--border);border-radius:10px;padding:14px 16px;text-align:center}
.sv{font-size:20px;font-weight:800;letter-spacing:-0.02em}
.sl{font-size:10px;font-weight:600;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;margin-top:2px}
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:14px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.cb{padding:16px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%;transition:border 200ms}
.fc:focus{border-color:var(--indigo);background:white}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;transition:all 150ms;width:100%;justify-content:center}
.btn-p{background:var(--indigo);color:white}
.btn-sm{padding:4px 10px;font-size:11px;width:auto}
.btn-r{background:#FEF2F2;color:var(--crimson);border:1px solid #FECACA}
table{width:100%;border-collapse:collapse}
thead th{font-size:10px;font-weight:700;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:8px 14px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border)}
tbody td{padding:10px 14px;border-bottom:1px solid var(--border);font-size:13px}
tbody tr:last-child td{border-bottom:none}
.cat-badge{display:inline-flex;font-size:10px;font-weight:600;padding:2px 7px;border-radius:20px;background:#F1F5F9;color:var(--slate);text-transform:capitalize}
.alert-s{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--emerald);margin-bottom:14px}
@media(max-width:1024px){.sg{grid-template-columns:repeat(2,1fr)}.page-grid{grid-template-columns:1fr}}
@media(max-width:520px){.sg{grid-template-columns:1fr}.kc,.sc{min-width:0}}

.expense-errors {margin-bottom:14px;padding:10px 14px;border:1px solid #fecaca;border-radius:8px;background:#fef2f2;color:#991b1b}
.expense-errors ul {margin:0;padding-inline-start:20px}
.page-grid > * {min-width:0}
.page-grid .fc {box-sizing:border-box;min-width:0;max-width:100%}
@media(max-width:900px) {.expense-register td[data-label="Title"] {grid-column:1/-1;order:-1}.expense-register td[data-label="Date"] {grid-column:auto}}
@media(max-width:520px) {.page-grid {grid-template-columns:minmax(0,1fr)}.page-grid form .btn-p {width:100%;justify-content:center;min-height:44px}}
</style>
@endpush
@section('content')
@if($errors->any())
    <div class="expense-errors" role="alert"><ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul></div>
@endif
@if(session('success'))<div class="alert-s" role="status">{{ session('success') }}</div>@endif
@include('agent.metrics', ['gridClass' => 'school-kpi-grid', 'summaryLabel' => 'Expense summary', 'items' => array_merge([['Total expenses', '₦'.number_format($grandTotal, 2), 'money']], collect(array_slice($categories,0,3))->map(fn ($cat) => [ucfirst($cat), '₦'.number_format($totals[$cat] ?? 0, 2), 'money'])->all())])
<div class="page-grid">
  <div>
    <div class="card">
      <div class="ch">Expense Records</div>
      <div class="tbl"><table class="finance-responsive-table expense-register" role="table">
        <thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Date</th><th scope="col" role="columnheader">Title</th><th scope="col" role="columnheader">Category</th><th scope="col" role="columnheader" data-numeric>Amount</th><th scope="col" role="columnheader">Action</th></tr></thead>
        <tbody role="rowgroup">
        @forelse($expenses as $exp)
        <tr role="row">
            <td role="cell" data-label="Date" style="font-size:11px">{{ \Carbon\Carbon::parse($exp->expense_date)->format('d M Y') }}</td>
            <td role="cell" data-label="Title"><strong>{{ $exp->title }}</strong><br><span style="font-size:11px;color:var(--slate-light)">{{ $exp->description }}</span></td>
            <td role="cell" data-label="Category"><span class="cat-badge">{{ ucfirst($exp->category) }}</span></td>
            <td role="cell" data-label="Amount" data-numeric><strong style="color:var(--crimson)">₦{{ number_format($exp->amount, 2) }}</strong></td>
            <td role="cell" data-label="Action">
                <form method="POST" action="{{ route('expenses.destroy',$exp) }}" style="display:inline">
                    @csrf @method('DELETE')
                    <button type="submit" class="btn btn-r btn-sm" onclick="return confirm('Delete this expense?')">Delete</button>
                </form>
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="5" style="text-align:center;padding:30px;color:var(--slate-light)">No expenses recorded yet</td></tr>
        @endforelse
        </tbody>
      </table></div>
      {{ $expenses->links() }}
    </div>
  </div>
  <div>
    <div class="card">
      <div class="ch">Record Expense</div>
      <div class="cb">
        <form method="POST" action="{{ route('expenses.store') }}">
          @csrf
          <div class="fg"><label class="fl" for="expense-title">Title *</label><input type="text" name="title" id="expense-title" class="fc" required placeholder="e.g. Generator fuel" value="{{ old('title') }}"></div>
          <div class="fg"><label class="fl" for="expense-category">Category *</label>
            <select name="category" id="expense-category" class="fc" required>
                @foreach($categories as $cat)<option value="{{ $cat }}" @selected(old('category') === $cat)>{{ ucfirst($cat) }}</option>@endforeach
            </select>
          </div>
          <div class="fg"><label class="fl" for="expense-amount">Amount (₦) *</label><input type="number" name="amount" id="expense-amount" class="fc" step="0.01" min="1" required value="{{ old('amount') }}"></div>
          <div class="fg"><label class="fl" for="expense-expense_date">Date *</label><input type="date" name="expense_date" id="expense-expense_date" class="fc" value="{{ old('expense_date', now()->toDateString()) }}" required></div>
          <div class="fg"><label class="fl" for="expense-payment_method">Payment Method</label>
            <select name="payment_method" id="expense-payment_method" class="fc">
                <option value="cash" @selected(old('payment_method') === 'cash')>Cash</option>
                <option value="bank_transfer" @selected(old('payment_method') === 'bank_transfer')>Bank Transfer</option>
                <option value="cheque" @selected(old('payment_method') === 'cheque')>Cheque</option>
            </select>
          </div>
          <div class="fg"><label class="fl" for="expense-description">Description</label><textarea name="description" id="expense-description" class="fc" rows="2" placeholder="Optional details">{{ old('description') }}</textarea></div>
          <button type="submit" class="btn btn-p">Record Expense</button>
        </form>
      </div>
    </div>
  </div>
</div>
@endsection