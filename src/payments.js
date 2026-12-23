import crypto from 'crypto';
import { db, PRICING, formatNaira } from './store.js';

const TERMLY_DAYS = 112;
const ANNUAL_DAYS = 365;

function round2(n) {
  return Math.round((Number(n) || 0) * 100) / 100;
}

function addDaysIso(baseDateStr, days) {
  const base = baseDateStr && /^\d{4}-\d{2}-\d{2}/.test(baseDateStr)
    ? new Date(`${baseDateStr.slice(0, 10)}T00:00:00Z`)
    : new Date();
  const now = new Date();
  const start = base > now ? base : now;
  const end = new Date(start.getTime() + days * 24 * 60 * 60 * 1000);
  return {
    startsAt: start.toISOString().slice(0, 10),
    endsAt: end.toISOString().slice(0, 10),
  };
}

export function verifyWebhookSignature(gateway, req) {
  const rawBody = req.rawBody ? String(req.rawBody) : JSON.stringify(req.body || {});
  if (gateway === 'paystack') {
    const sig = String(req.headers['x-paystack-signature'] || '').trim();
    if (!sig) return false;
    const cfg = db.gatewayConfigs.find((g) => g.gateway === 'paystack');
    const secrets = [cfg?.webhook_secret, db.subscriptionGateways.paystack.secret_key].filter(Boolean);
    return secrets.some((sec) => {
      const expected = crypto.createHmac('sha512', sec).update(rawBody).digest('hex');
      try {
        return crypto.timingSafeEqual(Buffer.from(sig), Buffer.from(expected));
      } catch {
        return false;
      }
    });
  }
  if (gateway === 'flutterwave') {
    const hash = String(req.headers['verif-hash'] || '').trim();
    if (!hash) return false;
    const cfg = db.gatewayConfigs.find((g) => g.gateway === 'flutterwave');
    const secrets = [cfg?.webhook_secret, db.subscriptionGateways.flutterwave.secret_key].filter(Boolean);
    return secrets.some((sec) => {
      try {
        return crypto.timingSafeEqual(Buffer.from(hash), Buffer.from(sec));
      } catch {
        return false;
      }
    });
  }
  if (gateway === 'monnify') {
    const sig = String(req.headers['monnify-signature'] || '').trim();
    if (!sig) return false;
    const cfg = db.gatewayConfigs.find((g) => g.gateway === 'monnify');
    const secrets = [cfg?.webhook_secret, db.subscriptionGateways.monnify.secret_key].filter(Boolean);
    return secrets.some((sec) => {
      const expected = crypto.createHmac('sha512', sec).update(rawBody).digest('hex');
      try {
        return crypto.timingSafeEqual(Buffer.from(sig), Buffer.from(expected));
      } catch {
        return false;
      }
    });
  }
  return false;
}

// ── School Fee Automation & Reconciliation ──────────────────────────────

export function computeSubaccountSplits(invoice, payAmount) {
  db.buildDefaultInvoiceStructure(invoice);
  const items = invoice.items || [];
  const total = Number(invoice.total_amount || 0);
  const amount = round2(payAmount);
  if (items.length === 0 || total <= 0 || amount <= 0) {
    return [];
  }

  const grouped = new Map();
  for (const item of items) {
    const subId = item.subaccount_id || 1;
    const prev = grouped.get(subId) || 0;
    grouped.set(subId, prev + Number(item.amount || 0));
  }

  const entries = Array.from(grouped.entries());
  const splits = [];
  let allocated = 0;

  entries.forEach(([subId, itemSum], idx) => {
    const sub = db.bankSubaccounts.find((s) => s.id === subId) || db.bankSubaccounts[0];
    let share;
    if (idx === entries.length - 1) {
      share = round2(amount - allocated);
    } else {
      share = round2((itemSum / total) * amount);
      allocated = round2(allocated + share);
    }
    if (share > 0) {
      splits.push({
        subaccount_id: sub?.id || subId,
        gateway_subaccount_code: sub?.gateway_subaccount_code || null,
        purpose_name: sub?.purpose_name || 'School Account',
        bank_name: sub?.bank_name || '',
        account_number: sub?.account_number || '',
        amount: share,
      });
    }
  });

  return splits;
}

export function allocatePaymentToInstallments(invoice, payAmount) {
  db.buildDefaultInvoiceStructure(invoice);
  let remaining = round2(payAmount);
  const today = db.todayIso();

  for (const inst of invoice.installments) {
    const instTotal = round2(inst.amount);
    const already = round2(inst.amount_paid || 0);
    const owed = round2(Math.max(0, instTotal - already));
    if (remaining > 0 && owed > 0) {
      const applyAmt = Math.min(owed, remaining);
      inst.amount_paid = round2(already + applyAmt);
      remaining = round2(remaining - applyAmt);
    }
    if (inst.amount_paid >= instTotal) {
      inst.status = 'paid';
    } else if (inst.amount_paid > 0) {
      inst.status = 'partial';
    } else if (inst.due_date && inst.due_date < today) {
      inst.status = 'overdue';
    } else {
      inst.status = 'pending';
    }
  }
  return invoice.installments;
}

export function initiateFeeCheckout({
  invoice,
  gateway = 'paystack',
  amount = null,
  payerName = null,
  payerPhone = null,
  isMobile = false,
  origin = '',
}) {
  if (!invoice) throw new Error('Invoice not found.');
  const outstanding = round2(Math.max(0, invoice.total_amount - invoice.amount_paid));
  if (outstanding <= 0) {
    throw new Error('This invoice is already fully paid.');
  }

  const cleanGateway = String(gateway || 'paystack').toLowerCase();
  const cfg = db.gatewayConfigs.find((g) => g.tenant_id === (invoice.tenant_id || 1) && g.gateway === cleanGateway);
  if (!cfg || !cfg.enabled) {
    throw new Error(`Payment gateway "${cleanGateway}" is not enabled for this school.`);
  }

  const chargeAmount = amount !== null && Number(amount) > 0
    ? round2(Math.min(outstanding, Number(amount)))
    : outstanding;

  if (chargeAmount <= 0) {
    throw new Error('Invalid checkout amount.');
  }

  const student = db.students.find((s) => s.id === invoice.student_id);
  const reference = `EC-FEE-${invoice.id}-${Date.now().toString(36).toUpperCase()}-${crypto.randomBytes(2).toString('hex').toUpperCase()}`;
  const splits = computeSubaccountSplits(invoice, chargeAmount);
  const baseUrl = origin ? origin.replace(/\/$/, '') : '';
  const checkoutUrl = `${baseUrl}/pay/checkout/${encodeURIComponent(reference)}${isMobile ? '?mobile=1' : ''}`;

  const log = {
    id: db.nextIds.onlineLog++,
    tenant_id: invoice.tenant_id || 1,
    invoice_id: invoice.id,
    reference,
    gateway: cleanGateway,
    amount: chargeAmount,
    currency: 'NGN',
    status: 'pending',
    provider_confirmed: false,
    is_mobile: Boolean(isMobile),
    payer_name: payerName || student?.guardian || 'Parent / Guardian',
    payer_phone: payerPhone || student?.phone || '',
    subaccount_splits: splits,
    verified_at: null,
    created_at: new Date().toISOString(),
  };
  db.onlinePaymentLogs.unshift(log);

  return {
    provider: cleanGateway,
    reference,
    amount: chargeAmount,
    currency: 'NGN',
    checkout_url: checkoutUrl,
    splits,
    log,
  };
}

export function settleFeePayment({
  reference,
  gateway = 'paystack',
  amountNgn,
  currency = 'NGN',
  channel = 'card',
  paidByName = null,
  paidByPhone = null,
  idempotencyKey = null,
  source = 'gateway_verify',
}) {
  const cleanRef = String(reference || '').trim();
  if (!cleanRef) throw new Error('Payment reference is required.');

  if (String(currency || 'NGN').toUpperCase() !== 'NGN') {
    throw new Error(`Unsupported payment currency: ${currency}`);
  }

  // Idempotency check across transactions and logs
  const existingTx = db.paymentTransactions.find(
    (t) => t.reference === cleanRef || (idempotencyKey && t.idempotency_key === idempotencyKey)
  );
  const log = db.onlinePaymentLogs.find((l) => l.reference === cleanRef) || null;

  if (existingTx) {
    if (log && log.status !== 'success') {
      log.status = 'success';
      log.provider_confirmed = true;
      log.verified_at = log.verified_at || existingTx.paid_at;
    }
    const invoice = db.invoices.find((i) => i.id === existingTx.invoice_id);
    return { alreadySettled: true, invoice, transaction: existingTx, log };
  }

  if (!log) {
    throw new Error(`No payment log found for reference ${cleanRef}.`);
  }

  const invoice = db.invoices.find((i) => i.id === log.invoice_id);
  if (!invoice) throw new Error('Associated student invoice not found.');

  const verifiedAmount = round2(amountNgn ?? log.amount);
  if (verifiedAmount + 0.01 < round2(log.amount)) {
    log.status = 'failed';
    throw new Error(`Amount mismatch: expected ₦${log.amount}, received ₦${verifiedAmount}.`);
  }

  const outstanding = round2(Math.max(0, invoice.total_amount - invoice.amount_paid));
  if (outstanding <= 0) {
    log.status = 'success';
    log.provider_confirmed = true;
    log.verified_at = new Date().toISOString();
    return { alreadySettled: true, invoice, transaction: null, log };
  }

  const applied = round2(Math.min(outstanding, verifiedAmount));
  invoice.amount_paid = round2(invoice.amount_paid + applied);
  invoice.status = invoice.amount_paid >= invoice.total_amount ? 'paid' : 'partially_paid';
  if (invoice.status === 'paid') {
    invoice.paid_at = new Date().toISOString();
  }

  allocatePaymentToInstallments(invoice, applied);
  const splits = log.subaccount_splits?.length ? log.subaccount_splits : computeSubaccountSplits(invoice, applied);
  const now = new Date().toISOString();

  log.status = 'success';
  log.provider_confirmed = true;
  log.verified_at = now;

  const student = db.students.find((s) => s.id === invoice.student_id);
  const tx = {
    id: db.nextIds.paymentTx++,
    tenant_id: invoice.tenant_id || 1,
    invoice_id: invoice.id,
    student_id: invoice.student_id,
    reference: cleanRef,
    gateway: String(gateway || log.gateway || 'paystack').toLowerCase(),
    channel: String(channel || 'online'),
    amount: applied,
    paid_by_name: paidByName || log.payer_name || student?.guardian || 'Parent / Guardian',
    paid_by_phone: paidByPhone || log.payer_phone || student?.phone || '',
    split_breakdown: splits,
    idempotency_key: idempotencyKey || `ref:${cleanRef}`,
    source,
    paid_at: now,
    created_at: now,
  };
  db.paymentTransactions.unshift(tx);

  db.pushNotification({
    title: 'Online tuition payment verified',
    body: `${formatNaira(applied)} settled via ${tx.gateway.toUpperCase()} (${cleanRef}) for ${student ? `${student.first_name} ${student.last_name}` : invoice.ref}.`,
    channel: 'fees',
    target_tab: 'payments',
    roles: ['staff', 'parent', 'super_admin'],
  });

  return { alreadySettled: false, invoice, transaction: tx, log };
}

export function recordManualFeePayment({
  invoice,
  amount,
  gateway = 'cash',
  paidByName = '',
  paidByPhone = '',
  idempotencyKey = null,
}) {
  if (!invoice) throw new Error('Invoice not found.');
  const cleanKey = idempotencyKey ? String(idempotencyKey).trim() : null;
  if (cleanKey) {
    const existing = db.paymentTransactions.find((t) => t.idempotency_key === cleanKey);
    if (existing) {
      return { duplicate: true, invoice, transaction: existing };
    }
  }

  const outstanding = round2(Math.max(0, invoice.total_amount - invoice.amount_paid));
  const payAmt = round2(Number(amount || 0));
  if (payAmt <= 0) throw new Error('Payment amount must be greater than zero.');
  if (outstanding <= 0) throw new Error('Invoice is already fully settled.');
  if (payAmt > outstanding) {
    throw new Error(`Payment amount (${formatNaira(payAmt)}) exceeds outstanding balance (${formatNaira(outstanding)}).`);
  }

  const allowedGateways = new Set(['cash', 'bank_transfer', 'pos', 'paystack', 'flutterwave', 'monnify']);
  const cleanGateway = allowedGateways.has(String(gateway).toLowerCase())
    ? String(gateway).toLowerCase()
    : 'cash';

  const now = new Date().toISOString();
  const ref = `EC-MAN-${invoice.id}-${Date.now().toString(36).toUpperCase()}`;

  invoice.amount_paid = round2(invoice.amount_paid + payAmt);
  invoice.status = invoice.amount_paid >= invoice.total_amount ? 'paid' : 'partially_paid';
  if (invoice.status === 'paid') {
    invoice.paid_at = now;
  }

  allocatePaymentToInstallments(invoice, payAmt);
  const splits = computeSubaccountSplits(invoice, payAmt);
  const student = db.students.find((s) => s.id === invoice.student_id);

  const tx = {
    id: db.nextIds.paymentTx++,
    tenant_id: invoice.tenant_id || 1,
    invoice_id: invoice.id,
    student_id: invoice.student_id,
    reference: ref,
    gateway: cleanGateway,
    channel: cleanGateway === 'cash' ? 'bursar_desk' : cleanGateway,
    amount: payAmt,
    paid_by_name: String(paidByName || student?.guardian || 'Guardian').trim().slice(0, 120),
    paid_by_phone: String(paidByPhone || student?.phone || '').trim().slice(0, 40),
    split_breakdown: splits,
    idempotency_key: cleanKey || `man:${ref}`,
    source: 'bursar_manual',
    paid_at: now,
    created_at: now,
  };
  db.paymentTransactions.unshift(tx);

  db.pushNotification({
    title: 'Tuition payment recorded',
    body: `${formatNaira(payAmt)} (${cleanGateway.replace('_', ' ')}) recorded for ${student ? `${student.first_name} ${student.last_name}` : invoice.ref}.`,
    channel: 'fees',
    target_tab: 'payments',
    roles: ['staff', 'parent', 'super_admin'],
  });

  return { duplicate: false, invoice, transaction: tx };
}

export function reconcilePendingFeePayments() {
  let checked = 0;
  let settled = 0;
  let abandoned = 0;
  let overdueUpdated = 0;
  const nowMs = Date.now();
  const today = db.todayIso();

  for (const log of db.onlinePaymentLogs) {
    if (log.status !== 'pending') continue;
    checked++;
    if (log.provider_confirmed) {
      const res = settleFeePayment({
        reference: log.reference,
        gateway: log.gateway,
        amountNgn: log.amount,
        source: 'reconciler',
      });
      if (!res.alreadySettled) settled++;
    } else {
      const ageMs = nowMs - new Date(log.created_at).getTime();
      if (ageMs > 2 * 60 * 60 * 1000) {
        log.status = 'abandoned';
        abandoned++;
      }
    }
  }

  for (const inv of db.invoices) {
    db.buildDefaultInvoiceStructure(inv);
    for (const inst of inv.installments) {
      if (inst.amount_paid < inst.amount && inst.due_date && inst.due_date < today && inst.status !== 'overdue') {
        inst.status = 'overdue';
        overdueUpdated++;
      }
    }
  }

  return { checked, settled, abandoned, overdue_updated: overdueUpdated };
}

// ── Tenant Subscription Billing & Reconciliation ────────────────────────

export function getTenantSubscriptionState(tenantId = 1) {
  const tenant = db.tenants.find((t) => t.id === Number(tenantId)) || db.tenants[0];
  const activeStudents = tenant.id === 1 ? db.students.filter((s) => s.status === 'active').length : Math.min(tenant.students_capacity, 42);
  const invoices = db.platformInvoices.filter((i) => i.tenant_id === tenant.id);
  const attempts = db.subscriptionPaymentAttempts.filter((a) => a.tenant_id === tenant.id);
  const payments = db.platformPayments.filter((p) => p.tenant_id === tenant.id);
  const periods = db.subscriptionPeriods.filter((p) => p.tenant_id === tenant.id);
  const outstandingInvoice = invoices.find((i) => i.status === 'pending') || null;
  const capacity = Number(tenant.students_capacity || 50);
  const isFree = capacity <= PRICING.FREE_THRESHOLD;
  const expired = tenant.subscription_expires_at ? tenant.subscription_expires_at < db.todayIso() : false;

  return {
    tenant,
    subscription: {
      state: isFree ? 'free' : expired ? 'payment_required' : 'paid',
      capacity,
      active_students: activeStudents,
      remaining_slots: Math.max(0, capacity - activeStudents),
      expires_at: tenant.subscription_expires_at,
      is_free_tier: isFree,
    },
    pricing: {
      free_threshold: PRICING.FREE_THRESHOLD,
      rate_per_student_ngn: PRICING.PAID_RATE_NGN,
      termly_days: TERMLY_DAYS,
      annual_days: ANNUAL_DAYS,
    },
    gateways: db.subscriptionGateways,
    invoices,
    outstanding_invoice: outstandingInvoice,
    attempts,
    payments,
    periods,
  };
}

export function computeSubscriptionQuote({ tenantId = 1, operation = 'renewal', billingCycle = 'termly', anticipatedEnrollment = 120 }) {
  const tenant = db.tenants.find((t) => t.id === Number(tenantId)) || db.tenants[0];
  const count = Math.max(1, Math.round(Number(anticipatedEnrollment) || tenant.students_capacity || 100));
  const cycle = billingCycle === 'annual' ? 'annual' : 'termly';
  const op = ['initial', 'renewal', 'top_up'].includes(operation) ? operation : 'renewal';

  let billableCount = count;
  if (op === 'top_up') {
    const currentCap = Number(tenant.students_capacity || 50);
    billableCount = Math.max(0, count - currentCap);
  }
  const amountNgn = billableCount <= PRICING.FREE_THRESHOLD && op !== 'top_up'
    ? 0
    : cycle === 'annual'
      ? billableCount * PRICING.PAID_RATE_NGN * 3
      : billableCount * PRICING.PAID_RATE_NGN;
  const amountMinor = Math.round(amountNgn * 100);
  const termsHash = crypto
    .createHash('sha256')
    .update(`${tenant.id}|${op}|${cycle}|${count}|${amountMinor}`)
    .digest('hex')
    .slice(0, 16);

  return {
    tenant_id: tenant.id,
    operation: op,
    billing_cycle: cycle,
    student_count: count,
    billable_count: billableCount,
    amount_ngn: amountNgn,
    amount_minor: amountMinor,
    terms_hash: termsHash,
  };
}

export function createSubscriptionInvoice({
  tenantId = 1,
  operation = 'renewal',
  billingCycle = 'termly',
  anticipatedEnrollment = 120,
  purchaseKey = null,
  termsHash = null,
}) {
  const key = String(purchaseKey || '').trim() || `pk-${tenantId}-${Date.now()}-${crypto.randomBytes(3).toString('hex')}`;
  const existing = db.platformInvoices.find((i) => i.purchase_key === key && i.tenant_id === Number(tenantId));
  if (existing) {
    return { duplicate: true, invoice: existing };
  }

  const quote = computeSubscriptionQuote({ tenantId, operation, billingCycle, anticipatedEnrollment });
  if (termsHash && termsHash !== quote.terms_hash) {
    throw new Error('Subscription pricing terms changed. Refresh your quote and try again.');
  }
  if (quote.amount_minor <= 0) {
    throw new Error('Selected capacity qualifies for the Free tier (up to 50 students) or requires a higher capacity top-up.');
  }

  const id = db.nextIds.platformInvoice++;
  const inv = {
    id,
    tenant_id: quote.tenant_id,
    invoice_number: `SUB-${new Date().getFullYear()}-${String(id).padStart(4, '0')}`,
    operation: quote.operation,
    billing_cycle: quote.billing_cycle,
    student_count: quote.student_count,
    amount_minor: quote.amount_minor,
    amount_ngn: quote.amount_ngn,
    currency: 'NGN',
    purchase_key: key,
    terms_hash: quote.terms_hash,
    status: 'pending',
    due_date: addDaysIso(db.todayIso(), 7).endsAt,
    paid_at: null,
    created_at: new Date().toISOString(),
  };
  db.platformInvoices.unshift(inv);
  return { duplicate: false, invoice: inv };
}

export function initiateSubscriptionCheckout({ invoice, gateway = 'paystack', origin = '' }) {
  if (!invoice) throw new Error('Subscription invoice not found.');
  if (invoice.status === 'paid') {
    throw new Error('Subscription invoice is already paid.');
  }

  const cleanGateway = String(gateway || 'paystack').toLowerCase();
  if (!['paystack', 'monnify', 'flutterwave'].includes(cleanGateway)) {
    throw new Error(`Unsupported online subscription gateway: ${cleanGateway}`);
  }

  const ref = `EC-SUB-${invoice.id}-${Date.now().toString(36).toUpperCase()}-${crypto.randomBytes(2).toString('hex').toUpperCase()}`;
  const baseUrl = origin ? origin.replace(/\/$/, '') : '';
  const checkoutUrl = `${baseUrl}/pay/subscription/${encodeURIComponent(ref)}`;

  const attempt = {
    id: db.nextIds.subscriptionAttempt++,
    tenant_id: invoice.tenant_id,
    invoice_id: invoice.id,
    reference: ref,
    provider_transaction_id: null,
    gateway: cleanGateway,
    amount_minor: invoice.amount_minor,
    amount_ngn: invoice.amount_ngn,
    currency: invoice.currency || 'NGN',
    status: 'pending',
    transfer_reference: null,
    provider_confirmed: false,
    checkout_url: checkoutUrl,
    verified_at: null,
    applied_at: null,
    created_at: new Date().toISOString(),
  };
  db.subscriptionPaymentAttempts.unshift(attempt);

  return {
    reference: ref,
    checkout_url: checkoutUrl,
    amount: invoice.amount_ngn,
    amount_minor: invoice.amount_minor,
    currency: invoice.currency || 'NGN',
    gateway: cleanGateway,
    attempt,
  };
}

export function submitSubscriptionBankTransfer({ invoice, transferReference }) {
  if (!invoice) throw new Error('Subscription invoice not found.');
  if (invoice.status === 'paid') throw new Error('Subscription invoice is already paid.');
  const cleanTransfer = String(transferReference || '').trim().slice(0, 100);
  if (!cleanTransfer) throw new Error('Bank transfer reference is required.');

  const duplicateSubmission = db.subscriptionPaymentAttempts.find(
    (a) => a.invoice_id === invoice.id && a.gateway === 'bank_transfer' && a.transfer_reference === cleanTransfer
  );
  if (duplicateSubmission) {
    return { duplicate: true, attempt: duplicateSubmission };
  }

  const ref = `EC-BANK-${invoice.id}-${Date.now().toString(36).toUpperCase()}`;
  const attempt = {
    id: db.nextIds.subscriptionAttempt++,
    tenant_id: invoice.tenant_id,
    invoice_id: invoice.id,
    reference: ref,
    provider_transaction_id: cleanTransfer,
    gateway: 'bank_transfer',
    amount_minor: invoice.amount_minor,
    amount_ngn: invoice.amount_ngn,
    currency: invoice.currency || 'NGN',
    status: 'submitted',
    transfer_reference: cleanTransfer,
    provider_confirmed: false,
    checkout_url: null,
    verified_at: null,
    applied_at: null,
    created_at: new Date().toISOString(),
  };
  db.subscriptionPaymentAttempts.unshift(attempt);

  db.pushNotification({
    title: 'Subscription bank transfer submitted',
    body: `Invoice ${invoice.invoice_number} (${formatNaira(invoice.amount_ngn)}) submitted with ref ${cleanTransfer}.`,
    channel: 'fees',
    target_tab: 'payments',
    roles: ['super_admin'],
  });

  return { duplicate: false, attempt };
}

export function processSubscriptionOutbox() {
  let processed = 0;
  for (const item of db.subscriptionOutbox) {
    if (item.status !== 'pending') continue;
    if (item.type === 'referral_commission') {
      const exists = db.agentReferrals.find((r) => r.invoice_id === item.payload.invoice_id);
      if (!exists) {
        const commNgn = Math.round(Number(item.payload.amount_ngn || 0) * 0.15);
        db.agentReferrals.unshift({
          id: db.nextIds.referral++,
          agent_id: item.payload.agent_id || 8,
          tenant_id: item.payload.tenant_id,
          invoice_id: item.payload.invoice_id,
          school_name: item.payload.school_name,
          commission_ngn: commNgn,
          status: 'pending',
          created_at: new Date().toISOString(),
        });
        db.pushNotification({
          title: 'New referral commission earned',
          body: `${formatNaira(commNgn)} commission logged for ${item.payload.school_name}.`,
          channel: 'agent_activity',
          target_tab: 'earnings',
          roles: ['agent', 'super_admin'],
        });
      }
    } else if (item.type === 'reversal_review') {
      db.pushNotification({
        title: 'Subscription payment reversal requires review',
        body: `Payment ${item.payload.reference} (${formatNaira(item.payload.amount_ngn)}) was reversed: ${item.payload.reason}.`,
        channel: 'fees',
        target_tab: 'payments',
        roles: ['super_admin'],
      });
    }
    item.status = 'processed';
    item.processed_at = new Date().toISOString();
    processed++;
  }
  return processed;
}

export function settleSubscriptionAttempt({
  reference,
  providerTransactionId = null,
  amountMinor = null,
  confirmedBy = 'gateway_webhook',
}) {
  const cleanRef = String(reference || '').trim();
  const attempt = db.subscriptionPaymentAttempts.find((a) => a.reference === cleanRef);
  if (!attempt) throw new Error(`Subscription attempt not found for ${cleanRef}.`);

  const invoice = db.platformInvoices.find((i) => i.id === attempt.invoice_id);
  if (!invoice) throw new Error('Associated subscription invoice not found.');
  const tenant = db.tenants.find((t) => t.id === invoice.tenant_id) || db.tenants[0];

  const existingPayment = db.platformPayments.find(
    (p) => p.attempt_id === attempt.id || p.reference === cleanRef
  );
  if (attempt.status === 'applied' || existingPayment) {
    return { alreadyApplied: true, invoice, attempt, payment: existingPayment, tenant };
  }

  const paidMinor = Number(amountMinor ?? attempt.amount_minor);
  if (paidMinor < invoice.amount_minor) {
    attempt.status = 'failed';
    throw new Error(`Underpayment detected on subscription reference ${cleanRef}.`);
  }

  const now = new Date().toISOString();
  attempt.status = 'applied';
  attempt.provider_confirmed = true;
  attempt.provider_transaction_id = providerTransactionId || attempt.provider_transaction_id || `TX_${cleanRef}`;
  attempt.verified_at = now;
  attempt.applied_at = now;

  invoice.status = 'paid';
  invoice.paid_at = now;

  const days = invoice.billing_cycle === 'annual' ? ANNUAL_DAYS : TERMLY_DAYS;
  const periodWindow = invoice.operation === 'top_up' && tenant.subscription_expires_at
    ? { startsAt: db.todayIso(), endsAt: tenant.subscription_expires_at }
    : addDaysIso(tenant.subscription_expires_at, days);

  const period = {
    id: db.nextIds.subscriptionPeriod++,
    tenant_id: tenant.id,
    invoice_id: invoice.id,
    starts_at: periodWindow.startsAt,
    ends_at: periodWindow.endsAt,
    capacity: Math.max(tenant.students_capacity || 50, invoice.student_count),
    status: 'active',
  };
  db.subscriptionPeriods.unshift(period);

  tenant.students_capacity = period.capacity;
  tenant.subscription_expires_at = period.endsAt;
  tenant.status = 'active';

  const payment = {
    id: db.nextIds.platformPayment++,
    tenant_id: tenant.id,
    invoice_id: invoice.id,
    attempt_id: attempt.id,
    reference: cleanRef,
    gateway: attempt.gateway,
    amount_minor: paidMinor,
    amount_ngn: round2(paidMinor / 100),
    status: 'confirmed',
    confirmed_by: confirmedBy,
    paid_at: now,
  };
  db.platformPayments.unshift(payment);

  db.subscriptionOutbox.push({
    id: db.nextIds.outbox++,
    type: 'referral_commission',
    status: 'pending',
    payload: {
      agent_id: 8,
      tenant_id: tenant.id,
      invoice_id: invoice.id,
      school_name: tenant.name,
      amount_ngn: payment.amount_ngn,
    },
    created_at: now,
    processed_at: null,
  });

  processSubscriptionOutbox();

  db.pushNotification({
    title: 'School subscription activated',
    body: `${tenant.name} subscription (${invoice.invoice_number}) confirmed for ${tenant.students_capacity} students until ${tenant.subscription_expires_at}.`,
    channel: 'fees',
    target_tab: 'payments',
    roles: ['staff', 'super_admin'],
  });

  return { alreadyApplied: false, invoice, attempt, payment, period, tenant };
}

export function reverseSubscriptionPayment({ paymentId, reason = 'Chargeback / reversal review' }) {
  const payment = db.platformPayments.find((p) => p.id === Number(paymentId));
  if (!payment) throw new Error('Platform payment record not found.');
  if (payment.status === 'reversed') return { alreadyReversed: true, payment };

  payment.status = 'reversed';
  const attempt = db.subscriptionPaymentAttempts.find((a) => a.id === payment.attempt_id);
  if (attempt) attempt.status = 'reversed';

  const invoice = db.platformInvoices.find((i) => i.id === payment.invoice_id);
  if (invoice) invoice.status = 'failed';

  const period = db.subscriptionPeriods.find((p) => p.invoice_id === payment.invoice_id && p.status === 'active');
  if (period) period.status = 'revoked';

  const tenant = db.tenants.find((t) => t.id === payment.tenant_id);
  if (tenant) {
    const activeFallback = db.subscriptionPeriods.find((p) => p.tenant_id === tenant.id && p.status === 'active');
    tenant.subscription_expires_at = activeFallback ? activeFallback.ends_at : null;
    if (!activeFallback) {
      tenant.students_capacity = 50;
    }
  }

  for (const ref of db.agentReferrals) {
    if (ref.invoice_id === payment.invoice_id && ref.status !== 'paid') {
      ref.status = 'reversed';
    }
  }

  db.subscriptionOutbox.push({
    id: db.nextIds.outbox++,
    type: 'reversal_review',
    status: 'pending',
    payload: {
      payment_id: payment.id,
      reference: payment.reference,
      amount_ngn: payment.amount_ngn,
      reason,
    },
    created_at: new Date().toISOString(),
    processed_at: null,
  });
  processSubscriptionOutbox();

  return { alreadyReversed: false, payment, tenant };
}

export function reconcilePendingSubscriptions() {
  let checked = 0;
  let settled = 0;
  let expired = 0;
  const nowMs = Date.now();

  for (const attempt of db.subscriptionPaymentAttempts) {
    if (attempt.status !== 'pending') continue;
    checked++;
    if (attempt.provider_confirmed) {
      const res = settleSubscriptionAttempt({
        reference: attempt.reference,
        confirmedBy: 'subscription_reconciler',
      });
      if (!res.alreadyApplied) settled++;
    } else if (nowMs - new Date(attempt.created_at).getTime() > 2 * 60 * 60 * 1000) {
      attempt.status = 'failed';
      expired++;
    }
  }

  const outboxProcessed = processSubscriptionOutbox();
  return { checked, settled, expired, outbox_processed: outboxProcessed };
}
