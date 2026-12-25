import express from 'express';
import { db, PRICING, WAEC_GRADES, ROLE_EXPERIENCE, resolveGrade, formatNaira, formatTermLabel } from '../store.js';
import { verifyCredentials, createSession, clearSession, requireAuthApi } from '../auth.js';
import {
  verifyWebhookSignature,
  initiateFeeCheckout,
  settleFeePayment,
  recordManualFeePayment,
  reconcilePendingFeePayments,
  getTenantSubscriptionState,
  computeSubscriptionQuote,
  createSubscriptionInvoice,
  initiateSubscriptionCheckout,
  submitSubscriptionBankTransfer,
  settleSubscriptionAttempt,
  reverseSubscriptionPayment,
  reconcilePendingSubscriptions,
} from '../payments.js';

const router = express.Router();

router.get('/health', (req, res) => {
  res.json({
    status: 'ok',
    service: 'EduCoreNG',
    runtime: 'node-express',
    database: 'in-memory-mock',
    tenant: db.tenants[0].name,
  });
});

router.get('/pricing', (req, res) => {
  const students = Math.max(0, Number(req.query.students) || 0);
  res.json({
    freeThreshold: PRICING.FREE_THRESHOLD,
    ratePerStudentNgn: PRICING.PAID_RATE_NGN,
    tiers: PRICING.tiers,
    quote: students
      ? {
          students,
          termlyNgn: PRICING.termlyAmount(students),
          annualNgn: PRICING.annualAmount(students),
          isFree: students <= PRICING.FREE_THRESHOLD,
        }
      : null,
  });
});

// ── Public Admissions & Contact (for Android & Mobile parity) ────────
router.get('/public/classes', (req, res) => {
  res.json({ data: db.classLevels, tenant: db.tenants[0] });
});

router.post('/public/apply', (req, res) => {
  const applicant_name = String(req.body?.applicant_name || '').trim().slice(0, 120);
  const target_class = String(req.body?.target_class || '').trim().slice(0, 40);
  const guardian_name = String(req.body?.guardian_name || '').trim().slice(0, 120);
  const phone = String(req.body?.phone || '').trim().slice(0, 40);
  const email = String(req.body?.email || '').trim().slice(0, 180);

  if (!applicant_name || !target_class || !guardian_name || !phone) {
    return res.status(422).json({ error: 'Applicant name, class, guardian name, and phone are required.' });
  }

  const ref = `ADM-2025-${String(40 + db.nextIds.admission).padStart(3, '0')}`;
  const record = {
    id: db.nextIds.admission++,
    ref,
    applicant_name,
    target_class,
    guardian_name,
    phone,
    email,
    application_date: db.todayIso(),
    status: 'pending',
    fee_status: 'awaiting_verification',
  };
  db.admissions.unshift(record);
  db.pushNotification({
    title: 'New admission application',
    body: `${applicant_name} applied for ${target_class} (${ref}).`,
    channel: 'admissions',
    target_tab: 'schools',
    roles: ['staff', 'super_admin'],
  });
  return res.status(201).json({ ok: true, data: record });
});

router.post('/public/contact', (req, res) => {
  const name = String(req.body?.name || '').trim().slice(0, 120);
  const email = String(req.body?.email || '').trim().slice(0, 180);
  const message = String(req.body?.message || '').trim().slice(0, 2000);
  if (!name || !email || !message) {
    return res.status(422).json({ error: 'Name, email, and message are required.' });
  }
  const inquiry = {
    id: db.nextIds.inquiry++,
    name,
    email,
    message,
    createdAt: new Date().toISOString(),
  };
  db.inquiries.unshift(inquiry);
  db.pushNotification({
    title: `New inquiry from ${name}`,
    body: message.slice(0, 140),
    channel: 'notices',
    target_tab: 'notifications',
    roles: ['staff', 'super_admin'],
  });
  return res.status(201).json({ ok: true, data: inquiry });
});

router.post('/auth/login', (req, res) => {
  const user = verifyCredentials(req.body?.email, req.body?.password);
  if (!user) {
    return res.status(401).json({ error: 'Invalid credentials' });
  }
  const token = createSession(res, user);
  return res.json({ user, token, experience: ROLE_EXPERIENCE[user.role] || null });
});

router.post('/auth/logout', (req, res) => {
  clearSession(req, res);
  return res.json({ ok: true });
});

router.get('/auth/me', requireAuthApi, (req, res) => {
  const tenant = db.getTenantForUser(req.user);
  res.json({
    user: req.user,
    tenant,
    academicSessions: db.academicSessions,
    academicTerms: db.academicTerms,
    experience: ROLE_EXPERIENCE[req.user.role] || ROLE_EXPERIENCE.admin,
  });
});

router.get('/meta', requireAuthApi, (req, res) => {
  const tenant = db.getTenantForUser(req.user);
  res.json({
    tenant,
    tenants: db.tenants,
    academicSessions: db.academicSessions,
    academicTerms: db.academicTerms,
    classLevels: db.classLevels,
    classArms: db.getAllClassArms(),
    subjects: db.subjects,
    gradingScale: WAEC_GRADES,
    waecScale: WAEC_GRADES,
    pricing: {
      freeThreshold: PRICING.FREE_THRESHOLD,
      ratePerStudentNgn: PRICING.PAID_RATE_NGN,
    },
  });
});

router.get('/academic-period', requireAuthApi, (req, res) => {
  const tenant = db.getTenantForUser(req.user);
  res.json({
    tenant,
    current_session: tenant.current_session,
    current_term: tenant.current_term,
    label: formatTermLabel(tenant),
    academicSessions: db.academicSessions,
    academicTerms: db.academicTerms,
  });
});

router.post('/academic-period', requireAuthApi, (req, res) => {
  if (!['admin', 'super_admin'].includes(req.user.role)) {
    return res.status(403).json({ error: 'Only school or platform administrators can change the active session and term.' });
  }
  const requestedTenantId = req.user.role === 'super_admin' && req.body?.tenant_id
    ? Number(req.body.tenant_id)
    : db.getTenantForUser(req.user).id;
  try {
    const tenant = db.setActiveAcademicPeriod(requestedTenantId, {
      session: req.body?.session ?? req.body?.current_session,
      term: req.body?.term ?? req.body?.current_term,
    });
    return res.json({
      ok: true,
      tenant,
      current_session: tenant.current_session,
      current_term: tenant.current_term,
      label: formatTermLabel(tenant),
      academicSessions: db.academicSessions,
      academicTerms: db.academicTerms,
    });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.get('/dashboard', requireAuthApi, (req, res) => {
  const tenant = db.getTenantForUser(req.user);
  const classSummary = db.classLevels.map((lvl) => {
    const count = db.students.filter((s) => s.class_name.startsWith(lvl.name)).length;
    return { name: lvl.name, arms: lvl.arms.join(', '), count };
  });
  res.json({
    user: req.user,
    tenant,
    tenants: db.tenants,
    academicSessions: db.academicSessions,
    academicTerms: db.academicTerms,
    stats: db.getDashboardStats(),
    classSummary,
    timetable: db.timetable,
    announcements: db.announcements.slice(0, 5),
    experience: ROLE_EXPERIENCE[req.user.role] || ROLE_EXPERIENCE.admin,
  });
});

router.get('/students', requireAuthApi, (req, res) => {
  res.json({ data: db.students, total: db.students.length });
});

router.post('/students', requireAuthApi, (req, res) => {
  const first_name = String(req.body?.first_name || '').trim().slice(0, 60);
  const last_name = String(req.body?.last_name || '').trim().slice(0, 60);
  if (!first_name || !last_name) {
    return res.status(422).json({ error: 'first_name and last_name are required' });
  }
  const id = db.nextIds.student++;
  const class_name = String(req.body?.class_name || 'JSS 1 A').trim().slice(0, 40);
  const student = {
    id,
    admission_no: `GFA/2025/${String(id).padStart(3, '0')}`,
    first_name,
    last_name,
    gender: req.body?.gender === 'Male' ? 'Male' : 'Female',
    class_name,
    status: 'active',
    guardian: String(req.body?.guardian || 'Guardian').trim().slice(0, 120),
    phone: String(req.body?.phone || '').trim().slice(0, 40),
    admission_date: db.todayIso(),
  };
  db.students.unshift(student);

  // Mirror web POST /students: create initial termly invoice automatically
  const tenant = db.getTenantForUser(req.user);
  const invId = db.nextIds.invoice++;
  const invoice = {
    id: invId,
    tenant_id: tenant.id,
    ref: `INV-2025-${1000 + invId}`,
    student_id: student.id,
    term: formatTermLabel(tenant),
    total_amount: class_name.startsWith('SSS') ? 185000 : 145000,
    amount_paid: 0,
    status: 'unpaid',
    due_date: '2025-10-15',
  };
  db.invoices.unshift(invoice);

  db.pushNotification({
    title: 'New student enrolled',
    body: `${first_name} ${last_name} added to ${class_name} (invoice ${invoice.ref}).`,
    channel: 'admissions',
    target_tab: 'classes',
    roles: ['staff', 'super_admin'],
  });
  return res.status(201).json({ data: student, invoice });
});

function normalizeAttendanceSession(raw) {
  return String(raw || '').toLowerCase() === 'afternoon' ? 'afternoon' : 'morning';
}

router.get('/attendance', requireAuthApi, (req, res) => {
  const date = /^\d{4}-\d{2}-\d{2}$/.test(String(req.query.date || '')) ? String(req.query.date) : db.todayIso();
  const session = req.query.session
    ? normalizeAttendanceSession(req.query.session)
    : (new Date().getHours() < 12 ? 'morning' : 'afternoon');
  const rows = db.students.map((s) => ({
    ...s,
    status: db.attendanceRecords.get(`${date}:${session}:${s.id}`) || 'unmarked',
    session,
  }));
  res.json({ date, session, data: rows, stats: db.getDashboardStats() });
});

router.post('/attendance', requireAuthApi, (req, res) => {
  const date = /^\d{4}-\d{2}-\d{2}$/.test(String(req.body?.date || '')) ? String(req.body.date) : db.todayIso();
  const session = normalizeAttendanceSession(req.body?.session);
  const allowed = new Set(['present', 'absent']);
  let updated = 0;

  if (Array.isArray(req.body?.records)) {
    for (const entry of req.body.records) {
      const sid = Number(entry?.student_id);
      const status = String(entry?.status || '').toLowerCase();
      if (db.students.some((s) => s.id === sid) && allowed.has(status)) {
        db.attendanceRecords.set(`${date}:${session}:${sid}`, status);
        updated++;
      }
    }
  } else if (req.body?.student_id && req.body?.status) {
    const sid = Number(req.body.student_id);
    const status = String(req.body.status).toLowerCase();
    if (!db.students.some((s) => s.id === sid) || !allowed.has(status)) {
      return res.status(422).json({ error: 'Invalid student_id or status' });
    }
    db.attendanceRecords.set(`${date}:${session}:${sid}`, status);
    updated = 1;
  }

  const sessionLabel = session === 'afternoon' ? 'Afternoon' : 'Morning';
  db.pushNotification({
    title: `${sessionLabel} attendance saved`,
    body: `${updated} ${session} mark(s) recorded for ${date}.`,
    channel: 'attendance',
    target_tab: 'attend',
    roles: ['staff', 'parent', 'super_admin'],
  });
  return res.json({ ok: true, date, session, updated, stats: db.getDashboardStats() });
});

router.get('/scores', requireAuthApi, (req, res) => {
  const tenant = db.getTenantForUser(req.user);
  const data = db.scores.map((sc) => {
    const st = db.students.find((s) => s.id === sc.student_id);
    const total = sc.ca1 + sc.ca2 + sc.exam;
    return {
      ...sc,
      session: sc.session || tenant.current_session,
      term: sc.term || tenant.current_term,
      student_name: st ? `${st.first_name} ${st.last_name}` : 'Unknown',
      class_name: st ? st.class_name : '—',
      total,
      grade: resolveGrade(total),
    };
  });
  res.json({
    data,
    tenant,
    academicSessions: db.academicSessions,
    academicTerms: db.academicTerms,
    gradingScale: WAEC_GRADES,
    waecScale: WAEC_GRADES,
    subjects: db.subjects,
  });
});

router.post('/scores', requireAuthApi, (req, res) => {
  const tenant = db.getTenantForUser(req.user);
  const student_id = Number(req.body?.student_id);
  const subject = String(req.body?.subject || '').trim().slice(0, 80);
  const ca1 = Math.max(0, Math.min(20, Number(req.body?.ca1) || 0));
  const ca2 = Math.max(0, Math.min(20, Number(req.body?.ca2) || 0));
  const exam = Math.max(0, Math.min(60, Number(req.body?.exam) || 0));
  const student = db.students.find((s) => s.id === student_id);
  if (!student || !subject) {
    return res.status(422).json({ error: 'Valid student_id and subject are required' });
  }
  const score = {
    id: db.nextIds.score++,
    student_id,
    subject,
    ca1,
    ca2,
    exam,
    session: tenant.current_session,
    term: tenant.current_term,
  };
  db.scores.unshift(score);
  const total = ca1 + ca2 + exam;
  const grade = resolveGrade(total);
  db.pushNotification({
    title: `New ${subject} score`,
    body: `${student.first_name} ${student.last_name} scored ${total}/100 (${grade.grade_letter}).`,
    channel: 'scores',
    target_tab: 'scores',
    roles: ['staff', 'parent', 'student'],
  });
  return res.status(201).json({
    data: {
      ...score,
      student_name: `${student.first_name} ${student.last_name}`,
      class_name: student.class_name,
      total,
      grade,
    },
  });
});

function enrichInvoice(inv) {
  db.buildDefaultInvoiceStructure(inv);
  const st = db.students.find((s) => s.id === inv.student_id);
  return {
    ...inv,
    student_name: st ? `${st.first_name} ${st.last_name}` : 'Unknown',
    class_name: st ? st.class_name : '—',
    outstanding: Math.max(0, Math.round((inv.total_amount - inv.amount_paid) * 100) / 100),
  };
}

router.get('/fees', requireAuthApi, (req, res) => {
  const data = db.invoices.map(enrichInvoice);
  res.json({
    data,
    transactions: db.paymentTransactions,
    onlineLogs: db.onlinePaymentLogs,
    gateways: db.gatewayConfigs.map(({ secret_key, webhook_secret, ...pub }) => ({ ...pub, has_secret: Boolean(secret_key) })),
    subaccounts: db.bankSubaccounts,
    summary: db.getDashboardStats(),
  });
});

router.post('/fees/:id/pay', requireAuthApi, (req, res) => {
  const inv = db.invoices.find((item) => item.id === Number(req.params.id));
  if (!inv) return res.status(404).json({ error: 'Invoice not found' });
  const idempotencyKey = req.headers['idempotency-key'] || req.body?.idempotency_key || null;
  try {
    const result = recordManualFeePayment({
      invoice: inv,
      amount: req.body?.amount,
      gateway: req.body?.gateway || 'cash',
      paidByName: req.body?.paid_by_name,
      paidByPhone: req.body?.paid_by_phone,
      idempotencyKey,
    });
    return res.json({
      ok: true,
      duplicate: result.duplicate,
      data: enrichInvoice(result.invoice),
      transaction: result.transaction,
      summary: db.getDashboardStats(),
    });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.post(['/fees/:id/checkout', '/v1/parent/fees/:id/checkout'], requireAuthApi, (req, res) => {
  const inv = db.invoices.find((item) => item.id === Number(req.params.id));
  if (!inv) return res.status(404).json({ error: 'Invoice not found' });
  const origin = `${req.protocol}://${req.get('host')}`;
  try {
    const checkout = initiateFeeCheckout({
      invoice: inv,
      gateway: req.body?.gateway || 'paystack',
      amount: req.body?.amount ? Number(req.body.amount) : null,
      payerName: req.user?.name,
      isMobile: req.path.startsWith('/v1/'),
      origin,
    });
    return res.json({
      ok: true,
      provider: checkout.provider,
      reference: checkout.reference,
      amount: checkout.amount,
      currency: checkout.currency,
      checkout_url: checkout.checkout_url,
      splits: checkout.splits,
    });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.post(['/fees/verify', '/v1/parent/fees/verify'], requireAuthApi, (req, res) => {
  const reference = String(req.body?.reference || '').trim();
  if (!reference) return res.status(422).json({ error: 'Payment reference is required' });
  const log = db.onlinePaymentLogs.find((l) => l.reference === reference);
  if (!log) return res.status(404).json({ error: 'Payment reference not found' });
  if (!log.provider_confirmed && req.body?.simulate_confirm !== true) {
    return res.status(202).json({
      verified: false,
      status: log.status,
      message: 'Payment is still pending confirmation at the gateway.',
      invoice: enrichInvoice(db.invoices.find((i) => i.id === log.invoice_id)),
    });
  }
  try {
    const settled = settleFeePayment({
      reference,
      gateway: log.gateway,
      amountNgn: log.amount,
      source: 'api_verify',
    });
    return res.json({
      verified: true,
      already_settled: settled.alreadySettled,
      invoice: enrichInvoice(settled.invoice),
      latest_payment: settled.transaction,
    });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.get('/v1/parent/fees', requireAuthApi, (req, res) => {
  const childIds = db.students
    .filter((s) => !req.user.student_id || s.id === req.user.student_id)
    .map((s) => s.id);
  const invoices = db.invoices.filter((i) => childIds.includes(i.student_id)).map(enrichInvoice);
  res.json({ invoices });
});

router.get('/v1/parent/fees/invoices/:id/status', requireAuthApi, (req, res) => {
  const inv = db.invoices.find((item) => item.id === Number(req.params.id));
  if (!inv) return res.status(404).json({ error: 'Invoice not found' });
  const latestPayment = db.paymentTransactions.find((t) => t.invoice_id === inv.id) || null;
  return res.json({ invoice: enrichInvoice(inv), latest_payment: latestPayment });
});

router.get('/v1/parent/fees/payments', requireAuthApi, (req, res) => {
  const payments = db.paymentTransactions.filter((t) => !req.user.student_id || t.student_id === req.user.student_id);
  return res.json({ payments });
});

router.get('/v1/fees', requireAuthApi, (req, res) => {
  return res.json({
    invoices: db.invoices.map(enrichInvoice),
    transactions: db.paymentTransactions,
    metrics: db.getDashboardStats(),
  });
});

router.post('/v1/fees/invoices/:id/payments', requireAuthApi, (req, res) => {
  const inv = db.invoices.find((item) => item.id === Number(req.params.id));
  if (!inv) return res.status(404).json({ error: 'Invoice not found' });
  try {
    const resPay = recordManualFeePayment({
      invoice: inv,
      amount: req.body?.amount,
      gateway: req.body?.gateway || 'cash',
      paidByName: req.body?.paid_by_name,
      paidByPhone: req.body?.paid_by_phone,
      idempotencyKey: req.headers['idempotency-key'] || req.body?.idempotency_key || null,
    });
    return res.status(201).json({
      ok: true,
      duplicate: resPay.duplicate,
      invoice: enrichInvoice(resPay.invoice),
      payment: resPay.transaction,
    });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.post('/payments/reconcile', requireAuthApi, (req, res) => {
  const feesSummary = reconcilePendingFeePayments();
  const subscriptionSummary = reconcilePendingSubscriptions();
  return res.json({ ok: true, fees: feesSummary, subscriptions: subscriptionSummary });
});

// ── Payment Webhooks (Paystack, Flutterwave, Monnify) ────────────────
router.post('/webhooks/:gateway(paystack|flutterwave|monnify)', (req, res) => {
  const gateway = req.params.gateway;
  if (!verifyWebhookSignature(gateway, req)) {
    return res.status(401).json({ error: 'Invalid webhook signature' });
  }

  let reference = '';
  let statusOk = false;
  let amountNgn = null;
  let channel = 'online';

  if (gateway === 'paystack') {
    const ev = String(req.body?.event || '');
    const data = req.body?.data || {};
    reference = String(data.reference || '');
    statusOk = ev === 'charge.success' && String(data.status || '').toLowerCase() === 'success';
    if (data.amount !== undefined) amountNgn = Number(data.amount) / 100;
    channel = String(data.channel || 'card');
  } else if (gateway === 'flutterwave') {
    const data = req.body?.data || {};
    reference = String(data.tx_ref || data.flw_ref || '');
    statusOk = String(data.status || '').toLowerCase() === 'successful';
    if (data.amount !== undefined) amountNgn = Number(data.amount);
    channel = String(data.payment_type || 'card');
  } else if (gateway === 'monnify') {
    const data = req.body?.eventData || req.body?.data || {};
    reference = String(data.paymentReference || data.transactionReference || '');
    statusOk = String(data.paymentStatus || '').toUpperCase() === 'PAID';
    if (data.amountPaid !== undefined) amountNgn = Number(data.amountPaid);
    channel = String(data.paymentMethod || 'account_transfer');
  }

  if (!reference || !statusOk) {
    return res.json({ received: true, ignored: true });
  }

  // Route automatically based on subscription vs student fee reference
  const subAttempt = db.subscriptionPaymentAttempts.find((a) => a.reference === reference);
  if (subAttempt) {
    try {
      const settled = settleSubscriptionAttempt({
        reference,
        amountMinor: amountNgn !== null ? Math.round(amountNgn * 100) : subAttempt.amount_minor,
        confirmedBy: `${gateway}_webhook`,
      });
      return res.json({ received: true, type: 'subscription', already_applied: settled.alreadyApplied });
    } catch (err) {
      return res.status(422).json({ error: err.message });
    }
  }

  try {
    const settled = settleFeePayment({
      reference,
      gateway,
      amountNgn,
      channel,
      source: `${gateway}_webhook`,
    });
    return res.json({ received: true, type: 'school_fee', already_settled: settled.alreadySettled });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

// ── Tenant Subscription & Platform Billing API ───────────────────────
router.get(['/billing', '/v1/admin/subscription'], requireAuthApi, (req, res) => {
  const tenantId = Number(req.query.tenant_id || req.user.tenant_id || 1);
  return res.json({
    contract_version: 2,
    ...getTenantSubscriptionState(tenantId),
    billing_url: '/billing',
  });
});

router.post(['/billing/quote', '/v1/admin/subscription/quote'], requireAuthApi, (req, res) => {
  const tenantId = Number(req.body?.tenant_id || req.user.tenant_id || 1);
  const quote = computeSubscriptionQuote({
    tenantId,
    operation: req.body?.operation || 'renewal',
    billingCycle: req.body?.billing_cycle || 'termly',
    anticipatedEnrollment: req.body?.anticipated_enrollment,
  });
  return res.json({ ok: true, quote });
});

router.post(['/billing/invoices', '/v1/admin/subscription/invoices'], requireAuthApi, (req, res) => {
  const tenantId = Number(req.body?.tenant_id || req.user.tenant_id || 1);
  try {
    const created = createSubscriptionInvoice({
      tenantId,
      operation: req.body?.operation || 'renewal',
      billingCycle: req.body?.billing_cycle || 'termly',
      anticipatedEnrollment: req.body?.anticipated_enrollment,
      purchaseKey: req.body?.purchase_key || req.headers['idempotency-key'] || null,
      termsHash: req.body?.terms_hash || null,
    });
    return res.status(created.duplicate ? 200 : 201).json({
      ok: true,
      duplicate: created.duplicate,
      invoice: created.invoice,
    });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.post(['/billing/invoices/:id/checkout', '/v1/admin/subscription/invoices/:id/checkout'], requireAuthApi, (req, res) => {
  const inv = db.platformInvoices.find((i) => i.id === Number(req.params.id));
  if (!inv) return res.status(404).json({ error: 'Subscription invoice not found' });
  const origin = `${req.protocol}://${req.get('host')}`;
  try {
    const checkout = initiateSubscriptionCheckout({
      invoice: inv,
      gateway: req.body?.gateway || 'paystack',
      origin,
    });
    return res.json({ ok: true, ...checkout });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.post(['/billing/invoices/:id/bank-transfer', '/v1/admin/subscription/invoices/:id/bank-transfer'], requireAuthApi, (req, res) => {
  const inv = db.platformInvoices.find((i) => i.id === Number(req.params.id));
  if (!inv) return res.status(404).json({ error: 'Subscription invoice not found' });
  try {
    const result = submitSubscriptionBankTransfer({
      invoice: inv,
      transferReference: req.body?.transfer_reference,
    });
    return res.status(result.duplicate ? 200 : 201).json({ ok: true, ...result });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.get('/v1/admin/subscription/invoices/:id/status', requireAuthApi, (req, res) => {
  const inv = db.platformInvoices.find((i) => i.id === Number(req.params.id));
  if (!inv) return res.status(404).json({ error: 'Subscription invoice not found' });
  const state = getTenantSubscriptionState(inv.tenant_id);
  return res.json({ invoice: inv, subscription: state.subscription });
});

router.post(['/billing/verify', '/v1/admin/subscription/verify'], requireAuthApi, (req, res) => {
  const reference = String(req.body?.reference || '').trim();
  const attempt = db.subscriptionPaymentAttempts.find((a) => a.reference === reference);
  if (!attempt) return res.status(404).json({ error: 'Payment attempt not found' });
  if (!attempt.provider_confirmed && req.body?.simulate_confirm !== true) {
    return res.status(202).json({
      verified: false,
      message: 'Awaiting gateway confirmation.',
      attempt,
    });
  }
  try {
    const settled = settleSubscriptionAttempt({ reference, confirmedBy: 'api_verify' });
    return res.json({
      verified: true,
      already_applied: settled.alreadyApplied,
      message: `Subscription activated (${settled.invoice.invoice_number}).`,
      invoice: settled.invoice,
      subscription: getTenantSubscriptionState(settled.tenant.id).subscription,
    });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.get('/v1/platform/billing', requireAuthApi, (req, res) => {
  const totalRevenue = db.platformPayments
    .filter((p) => p.status === 'confirmed')
    .reduce((sum, p) => sum + Number(p.amount_ngn || 0), 0);
  res.json({
    metrics: {
      total_revenue: totalRevenue,
      confirmed_payments: db.platformPayments.filter((p) => p.status === 'confirmed').length,
      pending_transfers: db.subscriptionPaymentAttempts.filter((a) => a.status === 'submitted').length,
      pending_invoices: db.platformInvoices.filter((i) => i.status === 'pending').length,
    },
    invoices: db.platformInvoices,
    attempts: db.subscriptionPaymentAttempts,
    payments: db.platformPayments,
  });
});

router.post('/billing/attempts/:reference/confirm', requireAuthApi, (req, res) => {
  if (req.user.role !== 'super_admin') {
    return res.status(403).json({ error: 'Only platform administrators can confirm bank transfers.' });
  }
  try {
    const settled = settleSubscriptionAttempt({
      reference: req.params.reference,
      confirmedBy: `super_admin:${req.user.email}`,
    });
    return res.json({ ok: true, ...settled });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.post('/billing/payments/:id/reverse', requireAuthApi, (req, res) => {
  if (req.user.role !== 'super_admin') {
    return res.status(403).json({ error: 'Only platform administrators can reverse platform payments.' });
  }
  try {
    const result = reverseSubscriptionPayment({
      paymentId: req.params.id,
      reason: req.body?.reason || 'Manual reversal',
    });
    return res.json({ ok: true, ...result });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.post('/webhooks/subscriptions/:gateway(paystack|monnify|flutterwave)', (req, res) => {
  const gateway = req.params.gateway;
  if (!verifyWebhookSignature(gateway, req)) {
    return res.status(401).json({ error: 'Invalid subscription webhook signature' });
  }
  const reference = String(
    req.body?.data?.reference ||
    req.body?.data?.tx_ref ||
    req.body?.eventData?.paymentReference ||
    req.body?.reference ||
    ''
  ).trim();
  if (!reference) return res.status(422).json({ error: 'Reference missing in webhook payload' });
  try {
    const settled = settleSubscriptionAttempt({
      reference,
      confirmedBy: `${gateway}_subscription_webhook`,
    });
    return res.json({ received: true, already_applied: settled.alreadyApplied, invoice: settled.invoice });
  } catch (err) {
    return res.status(422).json({ error: err.message });
  }
});

router.get('/admissions', requireAuthApi, (req, res) => {
  res.json({ data: db.admissions });
});

router.post('/admissions/:id/status', requireAuthApi, (req, res) => {
  const record = db.admissions.find((item) => item.id === Number(req.params.id));
  const status = String(req.body?.status || '').toLowerCase();
  const allowed = new Set(['pending', 'shortlisted', 'admitted', 'rejected']);
  if (!record || !allowed.has(status)) {
    return res.status(422).json({ error: 'Invalid admission id or status' });
  }
  record.status = status;
  db.pushNotification({
    title: 'Admission status updated',
    body: `${record.applicant_name} is now ${status}.`,
    channel: 'admissions',
    target_tab: 'schools',
    roles: ['staff', 'super_admin'],
  });
  return res.json({ ok: true, data: record });
});

router.get('/timetable', requireAuthApi, (req, res) => {
  res.json({ data: db.timetable });
});

router.get('/announcements', requireAuthApi, (req, res) => {
  res.json({ data: db.announcements });
});

router.post('/announcements', requireAuthApi, (req, res) => {
  const title = String(req.body?.title || '').trim().slice(0, 140);
  const body = String(req.body?.body || '').trim().slice(0, 1500);
  const audience = String(req.body?.audience || 'All Parents & Staff').trim().slice(0, 80);
  if (!title || !body) {
    return res.status(422).json({ error: 'title and body are required' });
  }
  const item = {
    id: db.nextIds.announcement++,
    title,
    body,
    audience,
    author: req.user.name,
    date: db.todayIso(),
  };
  db.announcements.unshift(item);
  db.pushNotification({
    title,
    body,
    channel: 'notices',
    target_tab: 'inbox',
    roles: ['all'],
  });
  return res.status(201).json({ data: item });
});

router.post(['/announcements/:id/read', '/v1/announcements/:id/read'], requireAuthApi, (req, res) => {
  const id = Number(req.params.id);
  const item = db.announcements.find((a) => a.id === id);
  if (!item) return res.status(404).json({ error: 'Announcement not found' });
  item.is_read = true;
  return res.json({ ok: true, id });
});

router.post(['/messages/:id/read', '/v1/messages/:id/read'], requireAuthApi, (req, res) => {
  const id = Number(req.params.id);
  const msg = db.chatMessages.find((m) => m.id === id);
  if (msg) {
    if (!Array.isArray(msg.read_by)) msg.read_by = [];
    if (!msg.read_by.includes(req.user.id)) msg.read_by.push(req.user.id);
  }
  return res.json({ ok: true, id });
});

router.post(['/messages/read-all', '/v1/messages/read-all'], requireAuthApi, (req, res) => {
  for (const m of db.chatMessages) {
    if (!Array.isArray(m.read_by)) m.read_by = [];
    if (!m.read_by.includes(req.user.id)) m.read_by.push(req.user.id);
  }
  return res.json({ ok: true });
});

// ── Notifications & Device Push Tokens ───────────────────────────────
function roleGroupFor(role) {
  if (role === 'parent') return 'parent';
  if (role === 'agent') return 'agent';
  if (role === 'super_admin') return 'super_admin';
  if (role === 'student') return 'student';
  return 'staff';
}

router.get('/notifications', requireAuthApi, (req, res) => {
  const group = roleGroupFor(req.user.role);
  const items = db.notifications.filter(
    (n) => n.roles.includes('all') || n.roles.includes(group)
  );
  const unreadCount = items.filter((n) => !n.read).length;
  res.json({ data: items, unreadCount });
});

router.post('/notifications/:id/read', requireAuthApi, (req, res) => {
  const id = Number(req.params.id);
  const item = db.notifications.find((n) => n.id === id);
  if (!item) return res.status(404).json({ error: 'Notification not found' });
  item.read = true;
  return res.json({ ok: true, data: item });
});

router.post('/notifications/read-all', requireAuthApi, (req, res) => {
  const group = roleGroupFor(req.user.role);
  for (const n of db.notifications) {
    if (n.roles.includes('all') || n.roles.includes(group)) {
      n.read = true;
    }
  }
  return res.json({ ok: true });
});

router.post('/notifications/token', requireAuthApi, (req, res) => {
  const token = String(req.body?.token || '').trim().slice(0, 512);
  const platform = String(req.body?.platform || 'android').trim().slice(0, 32);
  if (!token) return res.status(422).json({ error: 'token is required' });
  const existing = db.deviceTokens.get(req.user.id) || [];
  const filtered = existing.filter((entry) => entry.token !== token);
  filtered.unshift({ token, platform, updatedAt: new Date().toISOString() });
  db.deviceTokens.set(req.user.id, filtered.slice(0, 10));
  return res.json({ ok: true, registeredCount: filtered.length });
});

router.delete('/notifications/token', requireAuthApi, (req, res) => {
  const token = String(req.body?.token || '').trim();
  if (token) {
    const existing = db.deviceTokens.get(req.user.id) || [];
    db.deviceTokens.set(req.user.id, existing.filter((entry) => entry.token !== token));
  }
  return res.json({ ok: true });
});

router.get(['/notifications/config', '/v1/notifications/config'], requireAuthApi, (req, res) => {
  const apiKey = String(process.env.FCM_WEB_API_KEY || '').trim();
  const appId = String(process.env.FCM_WEB_APP_ID || '').trim();
  const senderId = String(process.env.FCM_WEB_SENDER_ID || '').trim();
  const projectId = String(process.env.FCM_PROJECT_ID || '').trim();
  const vapidPublicKey = String(process.env.FCM_WEB_VAPID_PUBLIC_KEY || '').trim();
  const hasServiceCreds = Boolean(
    String(process.env.FCM_CREDENTIALS_JSON || '').trim() ||
      String(process.env.FCM_CREDENTIALS_PATH || '').trim()
  );
  const configured = Boolean(apiKey && appId && senderId && projectId && vapidPublicKey && hasServiceCreds);
  return res.json({
    configured,
    provider: 'fcm',
    message: configured
      ? 'Browser notifications are configured on the server.'
      : 'Browser notifications are not configured on the server. Set FCM_PROJECT_ID, FCM_WEB_API_KEY, FCM_WEB_APP_ID, FCM_WEB_SENDER_ID, FCM_WEB_VAPID_PUBLIC_KEY, and FCM_CREDENTIALS_JSON or FCM_CREDENTIALS_PATH.',
    webConfig: configured
      ? { apiKey, appId, messagingSenderId: senderId, projectId, vapidPublicKey }
      : null,
  });
});

router.post(['/messages/:id/reply', '/v1/messages/:id/reply'], requireAuthApi, (req, res) => {
  const id = Number(req.params.id);
  const body = String(req.body?.body || req.body?.message || '').trim();
  if (!body) return res.status(422).json({ error: 'Reply body is required' });
  const reply = {
    id: Date.now(),
    message_id: id,
    sender_id: req.user.id,
    sender_name: req.user.name,
    sender_role: req.user.role,
    body,
    created_at: new Date().toISOString(),
    is_mine: true,
  };
  return res.status(201).json({ ok: true, reply });
});

// ── Real-Time Agent & Support Chat (SSE + REST) ──────────────────────
const chatClients = new Set();

function broadcastChatEvent(eventName, payload, allowedRoles = ['agent', 'super_admin']) {
  const frame = `event: ${eventName}\ndata: ${JSON.stringify(payload)}\n\n`;
  for (const client of chatClients) {
    if (allowedRoles.includes('all') || allowedRoles.includes(client.roleGroup)) {
      try {
        client.res.write(frame);
      } catch {
        chatClients.delete(client);
      }
    }
  }
}

function summarizeThread(thread, userId) {
  const msgs = db.chatMessages.filter((m) => m.thread_id === thread.id);
  const last = msgs[msgs.length - 1] || null;
  const unreadCount = msgs.filter((m) => m.sender_id !== userId && !(m.read_by || []).includes(userId)).length;
  return {
    ...thread,
    last_message: last ? last.body : '',
    last_sender_name: last ? last.sender_name : '',
    last_message_at: last ? last.created_at : thread.updated_at,
    unread_count: unreadCount,
  };
}

function canAccessThread(thread, roleGroup) {
  if (!thread) return false;
  if (thread.roles.includes('all')) return true;
  if (thread.roles.includes(roleGroup)) return true;
  return roleGroup === 'super_admin';
}

router.get('/chat/stream', requireAuthApi, (req, res) => {
  res.setHeader('Content-Type', 'text/event-stream');
  res.setHeader('Cache-Control', 'no-cache');
  res.setHeader('Connection', 'keep-alive');
  res.setHeader('X-Accel-Buffering', 'no');
  if (typeof res.flushHeaders === 'function') res.flushHeaders();

  const client = {
    res,
    userId: req.user.id,
    roleGroup: roleGroupFor(req.user.role),
  };
  chatClients.add(client);
  res.write(`event: connected\ndata: ${JSON.stringify({ ok: true, userId: req.user.id })}\n\n`);

  const heartbeat = setInterval(() => {
    try {
      res.write(': ping\n\n');
    } catch {
      clearInterval(heartbeat);
      chatClients.delete(client);
    }
  }, 25000);

  req.on('close', () => {
    clearInterval(heartbeat);
    chatClients.delete(client);
  });
});

router.get('/chat/threads', requireAuthApi, (req, res) => {
  const group = roleGroupFor(req.user.role);
  const threads = db.chatThreads
    .filter((t) => canAccessThread(t, group))
    .map((t) => summarizeThread(t, req.user.id))
    .sort((a, b) => String(b.last_message_at).localeCompare(String(a.last_message_at)));
  const totalUnread = threads.reduce((sum, t) => sum + t.unread_count, 0);
  res.json({ data: threads, totalUnread });
});

router.post('/chat/threads', requireAuthApi, (req, res) => {
  const title = String(req.body?.title || '').trim().slice(0, 120);
  const subtitle = String(req.body?.subtitle || 'Partner support conversation').trim().slice(0, 180);
  const initialMessage = String(req.body?.message || '').trim().slice(0, 1500);
  if (!title) return res.status(422).json({ error: 'title is required' });

  const now = new Date().toISOString();
  const roles = ['agent', 'super_admin'];
  const thread = {
    id: db.nextIds.chatThread++,
    title,
    subtitle,
    roles,
    created_by: req.user.id,
    created_at: now,
    updated_at: now,
  };
  db.chatThreads.unshift(thread);

  let firstMsg = null;
  if (initialMessage) {
    firstMsg = {
      id: db.nextIds.chatMessage++,
      thread_id: thread.id,
      sender_id: req.user.id,
      sender_name: req.user.name,
      sender_role: req.user.role,
      body: initialMessage,
      created_at: now,
      read_by: [req.user.id],
    };
    db.chatMessages.push(firstMsg);
  }

  const notification = db.pushNotification({
    title: `New chat: ${title}`,
    body: initialMessage || `${req.user.name} started a conversation.`,
    channel: 'agent_chat',
    target_tab: 'chat',
    roles,
  });

  const summary = summarizeThread(thread, req.user.id);
  broadcastChatEvent('chat:thread', { thread: summary, message: firstMsg, notification }, roles);
  return res.status(201).json({ data: summary, message: firstMsg });
});

router.get('/chat/threads/:id/messages', requireAuthApi, (req, res) => {
  const threadId = Number(req.params.id);
  const group = roleGroupFor(req.user.role);
  const thread = db.chatThreads.find((t) => t.id === threadId);
  if (!thread) return res.status(404).json({ error: 'Thread not found' });
  if (!canAccessThread(thread, group)) return res.status(403).json({ error: 'Forbidden' });

  const messages = db.chatMessages.filter((m) => m.thread_id === threadId);
  for (const m of messages) {
    if (!Array.isArray(m.read_by)) m.read_by = [];
    if (!m.read_by.includes(req.user.id)) m.read_by.push(req.user.id);
  }
  res.json({ thread: summarizeThread(thread, req.user.id), data: messages });
});

router.post('/chat/threads/:id/messages', requireAuthApi, (req, res) => {
  const threadId = Number(req.params.id);
  const group = roleGroupFor(req.user.role);
  const thread = db.chatThreads.find((t) => t.id === threadId);
  if (!thread) return res.status(404).json({ error: 'Thread not found' });
  if (!canAccessThread(thread, group)) return res.status(403).json({ error: 'Forbidden' });

  const body = String(req.body?.body || '').trim().slice(0, 1500);
  const clientId = String(req.body?.client_id || '').trim().slice(0, 80) || null;
  if (!body) return res.status(422).json({ error: 'Message body is required' });

  if (clientId) {
    const existing = db.chatMessages.find((m) => m.thread_id === threadId && m.client_id === clientId);
    if (existing) {
      return res.json({ data: existing, duplicate: true });
    }
  }

  const now = new Date().toISOString();
  const message = {
    id: db.nextIds.chatMessage++,
    thread_id: threadId,
    sender_id: req.user.id,
    sender_name: req.user.name,
    sender_role: req.user.role,
    body,
    client_id: clientId,
    created_at: now,
    read_by: [req.user.id],
  };
  db.chatMessages.push(message);
  thread.updated_at = now;

  const notification = db.pushNotification({
    title: `${req.user.name} · ${thread.title}`,
    body,
    channel: 'agent_chat',
    target_tab: 'chat',
    roles: thread.roles,
  });

  broadcastChatEvent(
    'chat:message',
    { threadId, message, notification, threadTitle: thread.title },
    thread.roles
  );

  return res.status(201).json({ data: message, notification });
});

router.get('/agent/summary', requireAuthApi, (req, res) => {
  const referrals = db.agentReferrals;
  const availableCommission = referrals
    .filter((r) => r.status === 'paid')
    .reduce((sum, r) => sum + Number(r.commission_ngn || 0), 0) || 148500;
  const pendingCommission = referrals
    .filter((r) => r.status === 'pending')
    .reduce((sum, r) => sum + Number(r.commission_ngn || 0), 0);

  res.json({
    referralCode: req.user.referral_code || 'EDU-TB42',
    referralUrl: `https://educore.ng/apply?ref=${req.user.referral_code || 'EDU-TB42'}`,
    availableCommission,
    pendingCommission,
    activeSchools: Math.max(14, referrals.length),
    conversionRate: 68,
    monthlyTrend: [
      { label: 'May', value: 42 },
      { label: 'Jun', value: 58 },
      { label: 'Jul', value: 52 },
      { label: 'Aug', value: 76 },
      { label: 'Sep', value: 89 },
      { label: 'Oct', value: 94 },
    ],
    transactions: referrals.map((r) => ({
      id: `REF-${String(r.id).padStart(3, '0')}`,
      school: r.school_name,
      amount: r.commission_ngn,
      status: r.status,
      date: String(r.created_at || '').slice(0, 10),
    })),
  });
});

// Authenticated Support Inquiries
router.post('/v1/support/inquiries', requireAuthApi, (req, res) => {
  const name = String(req.body?.name || req.user?.name || '').trim().slice(0, 120);
  const email = String(req.body?.email || req.user?.email || '').trim().slice(0, 180);
  const message = String(req.body?.message || '').trim().slice(0, 2000);
  if (!name || !email || !message) {
    return res.status(422).json({ message: 'Name, email, and message are required.' });
  }
  const inquiry = {
    id: db.nextIds.inquiry++,
    name,
    email,
    message,
    role: req.user?.role || 'user',
    createdAt: new Date().toISOString(),
  };
  db.inquiries.unshift(inquiry);
  return res.status(201).json({ status: 'ok', message: 'Support inquiry received.', data: inquiry });
});

// ── Timetables, Calendar Events & Messages Mirror Routes ─────────────
const calendarEventsStore = [];
let nextCalendarEventId = 1;

router.get('/v1/exam-timetable', requireAuthApi, (req, res) => {
  res.json({ data: Array.isArray(db.examTimetable) ? db.examTimetable : [] });
});

router.get('/v1/duty-timetable', requireAuthApi, (req, res) => {
  res.json({ data: Array.isArray(db.dutyTimetable) ? db.dutyTimetable : [] });
});

router.get('/v1/calendar/events', requireAuthApi, (req, res) => {
  const existing = Array.isArray(db.calendarEvents) ? db.calendarEvents : [];
  res.json({ data: [...calendarEventsStore, ...existing] });
});

router.post('/v1/calendar/events', requireAuthApi, (req, res) => {
  const title = String(req.body?.title || '').trim().slice(0, 140);
  const description = String(req.body?.description || '').trim().slice(0, 1000);
  const start_date = String(req.body?.start_date || db.todayIso()).trim().slice(0, 20);
  const end_date = String(req.body?.end_date || start_date).trim().slice(0, 20);
  const category = String(req.body?.category || 'event').trim().slice(0, 40);
  const audience = String(req.body?.audience || 'all').trim().slice(0, 40);
  if (!title) {
    return res.status(422).json({ error: 'title is required' });
  }
  const event = {
    id: nextCalendarEventId++,
    title,
    description,
    start_date,
    end_date,
    category,
    audience,
    created_by: req.user?.name || 'Admin',
  };
  calendarEventsStore.unshift(event);
  return res.status(201).json({ data: event });
});

router.get('/v1/messages', requireAuthApi, (req, res) => {
  const msgs = Array.isArray(db.chatMessages) ? db.chatMessages : [];
  const data = msgs.map((m) => ({
    id: m.id,
    subject: m.subject || 'Direct message',
    body: m.body || '',
    sender_name: m.sender_name || 'School',
    created_at: m.created_at || new Date().toISOString(),
    is_read: Array.isArray(m.read_by) && m.read_by.includes(req.user.id),
  }));
  res.json({ data });
});

// Stub remaining Laravel API routes cleanly with HTTP 501
router.all('*', (req, res) => {
  res.status(501).json({
    error: 'Not yet migrated',
    route: `/api${req.path}`,
    method: req.method,
    note: 'Core school ERP routes are active in-memory. Connect Cloud SQL / persistent DB for full Laravel API parity.',
  });
});

export default router;
