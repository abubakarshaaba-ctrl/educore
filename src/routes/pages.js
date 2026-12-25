import express from 'express';
import { db, PRICING, WAEC_GRADES, ROLE_EXPERIENCE, resolveGrade, formatNaira, formatTermLabel } from '../store.js';
import { verifyCredentials, createSession, clearSession, requireAuth } from '../auth.js';
import {
  initiateFeeCheckout,
  settleFeePayment,
  recordManualFeePayment,
  reconcilePendingFeePayments,
  getTenantSubscriptionState,
  createSubscriptionInvoice,
  initiateSubscriptionCheckout,
  submitSubscriptionBankTransfer,
  settleSubscriptionAttempt,
  reverseSubscriptionPayment,
  reconcilePendingSubscriptions,
} from '../payments.js';

const router = express.Router();

function safeNextUrl(raw) {
  const value = String(raw || '').trim();
  if (value.startsWith('/') && !value.startsWith('//')) return value;
  return '/dashboard';
}

function findStudentName(studentId) {
  const s = db.students.find((item) => item.id === Number(studentId));
  return s ? `${s.first_name} ${s.last_name}` : 'Unknown Student';
}

function findStudent(studentId) {
  return db.students.find((item) => item.id === Number(studentId)) || null;
}

// ── Alpha37 Mobile Redesign Visual Mockups (Approval Showcase) ───────
router.get(['/', '/alpha37'], (req, res) => {
  res.render('alpha37', {
    title: 'EduCoreNG Alpha37 — Visual Redesign Mockups',
    pricing: PRICING,
    stats: db.getDashboardStats(),
  });
});

// ── Live Installable Mobile Web App / PWA (Alpha37) ──────────────────
router.get('/app', (req, res) => {
  res.render('mobile-app', {
    title: 'EduCoreNG Mobile',
  });
});

// ── Public Marketing & Info ─────────────────────────────────────────
router.get('/erp', (req, res) => {
  res.render('home', {
    title: 'EduCoreNG — School ERP for Nigerian Schools',
    pricing: PRICING,
    stats: db.getDashboardStats(),
  });
});

router.get('/tools', (req, res) => {
  res.redirect(req.user ? '/dashboard' : '/erp');
});

router.get('/privacy', (req, res) => {
  res.render('legal', {
    title: 'Privacy Policy — EduCoreNG',
    heading: 'Privacy Policy',
    updated: 'December 2026',
    sections: [
      {
        title: 'Institutional Data Stewardship',
        body: 'Each school tenant on EduCoreNG owns its student, staff, attendance, assessment, and fee records. Role-based access controls limit visibility to authorized administrators, teachers, bursars, parents, and students.',
      },
      {
        title: 'Runtime Environment Note',
        body: 'This migrated Node.js runtime stores demonstration data in memory for preview purposes. Records reset when the server restarts. Connect a persistent database to retain live institutional records.',
      },
      {
        title: 'Contact',
        body: 'For privacy requests or institutional onboarding questions, submit a message using the contact form on the homepage.',
      },
    ],
  });
});

router.get('/terms', (req, res) => {
  res.render('legal', {
    title: 'Terms of Service — EduCoreNG',
    heading: 'Terms of Service',
    updated: 'December 2026',
    sections: [
      {
        title: 'Pricing & Capacity',
        body: 'EduCoreNG provides full feature access free of charge for schools with up to 50 active students. Above 50 active students, standard billing is ₦300 per active student per term.',
      },
      {
        title: 'Acceptable Use',
        body: 'Authorized school users agree to protect login credentials, verify student records before publication, and use communication tools solely for legitimate school operations.',
      },
    ],
  });
});

router.post('/contact', (req, res) => {
  const name = String(req.body.name || '').trim().slice(0, 120);
  const email = String(req.body.email || '').trim().slice(0, 180);
  const message = String(req.body.message || '').trim().slice(0, 2000);
  if (!name || !email || !message) {
    return res.render('home', {
      title: 'EduCoreNG — School ERP for Nigerian Schools',
      pricing: PRICING,
      stats: db.getDashboardStats(),
      contactError: 'Please fill in your name, email, and message.',
    });
  }
  db.inquiries.unshift({
    id: db.nextIds.inquiry++,
    name,
    email,
    message,
    createdAt: new Date().toISOString(),
  });
  return res.render('home', {
    title: 'EduCoreNG — School ERP for Nigerian Schools',
    pricing: PRICING,
    stats: db.getDashboardStats(),
    contactSuccess: 'Thanks. Your inquiry has been logged for Greenfield Academy / EduCoreNG.',
  });
});

// ── Public Admissions Form ──────────────────────────────────────────
router.get('/apply', (req, res) => {
  res.render('apply', {
    title: 'Online Admissions — Greenfield Academy',
    classLevels: db.classLevels,
    submitted: null,
    error: null,
  });
});

router.post('/apply', (req, res) => {
  const applicant_name = String(req.body.applicant_name || '').trim().slice(0, 120);
  const target_class = String(req.body.target_class || '').trim().slice(0, 40);
  const guardian_name = String(req.body.guardian_name || '').trim().slice(0, 120);
  const phone = String(req.body.phone || '').trim().slice(0, 40);
  const email = String(req.body.email || '').trim().slice(0, 180);

  if (!applicant_name || !target_class || !guardian_name || !phone) {
    return res.status(400).render('apply', {
      title: 'Online Admissions — Greenfield Academy',
      classLevels: db.classLevels,
      submitted: null,
      error: 'Please complete all required applicant and guardian fields.',
    });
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

  return res.render('apply', {
    title: 'Online Admissions — Greenfield Academy',
    classLevels: db.classLevels,
    submitted: record,
    error: null,
  });
});

// ── Authentication ──────────────────────────────────────────────────
router.get('/login', (req, res) => {
  if (req.user) return res.redirect('/dashboard');
  res.render('login', {
    title: 'Sign In — EduCoreNG',
    error: null,
    email: '',
    next: safeNextUrl(req.query.next),
  });
});

router.post('/login', (req, res) => {
  const email = String(req.body.email || '').trim();
  const password = String(req.body.password || '');
  const nextUrl = safeNextUrl(req.body.next);

  const user = verifyCredentials(email, password);
  if (!user) {
    return res.status(401).render('login', {
      title: 'Sign In — EduCoreNG',
      error: 'Invalid email or password. Use one of the demo role accounts listed below.',
      email,
      next: nextUrl,
    });
  }

  createSession(res, user);
  return res.redirect(nextUrl);
});

router.post('/logout', (req, res) => {
  clearSession(req, res);
  return res.redirect('/');
});

router.get('/logout', (req, res) => {
  clearSession(req, res);
  return res.redirect('/');
});

// Academic Session & Term Selection
router.post('/academic-period', requireAuth, (req, res) => {
  const returnTo = safeNextUrl(req.body.return_to || req.get('referer')?.replace(/^https?:\/\/[^/]+/, '') || '/dashboard');
  if (!['admin', 'super_admin'].includes(req.user.role)) {
    const sep = returnTo.includes('?') ? '&' : '?';
    return res.redirect(`${returnTo}${sep}msg=${encodeURIComponent('Only administrators can change the active session and term.')}`);
  }
  try {
    const tenantId = req.user.role === 'super_admin' && req.body.tenant_id
      ? Number(req.body.tenant_id)
      : db.getTenantForUser(req.user).id;
    db.setActiveAcademicPeriod(tenantId, {
      session: req.body.session ?? req.body.current_session,
      term: req.body.term ?? req.body.current_term,
    });
    return res.redirect(returnTo);
  } catch (err) {
    const sep = returnTo.includes('?') ? '&' : '?';
    return res.redirect(`${returnTo}${sep}msg=${encodeURIComponent(err.message)}`);
  }
});

// ── Protected Workspace Routes ──────────────────────────────────────
router.get('/dashboard', requireAuth, (req, res) => {
  const experience = ROLE_EXPERIENCE[req.user.role] || ROLE_EXPERIENCE.admin;
  const stats = db.getDashboardStats();
  const classSummary = db.classLevels.map((lvl) => {
    const count = db.students.filter((s) => s.class_name.startsWith(lvl.name)).length;
    return { name: lvl.name, arms: lvl.arms.join(', '), count };
  });

  res.render('dashboard', {
    title: `${experience.label} Dashboard — EduCoreNG`,
    experience,
    stats,
    classSummary,
    recentAdmissions: db.admissions.slice(0, 5),
    recentInvoices: db.invoices.slice(0, 5).map((inv) => ({
      ...inv,
      student_name: findStudentName(inv.student_id),
      outstanding: Math.max(0, inv.total_amount - inv.amount_paid),
    })),
    announcements: db.announcements.slice(0, 3),
    tenants: db.tenants,
    formatNaira,
    pricing: PRICING,
  });
});

// Students
router.get('/students', requireAuth, (req, res) => {
  const search = String(req.query.q || '').trim().toLowerCase();
  const classFilter = String(req.query.class || '').trim();
  const filtered = db.students.filter((s) => {
    const matchesSearch =
      !search ||
      `${s.first_name} ${s.last_name}`.toLowerCase().includes(search) ||
      s.admission_no.toLowerCase().includes(search) ||
      s.guardian.toLowerCase().includes(search);
    const matchesClass = !classFilter || s.class_name === classFilter;
    return matchesSearch && matchesClass;
  });

  res.render('students', {
    title: 'Students — EduCoreNG',
    students: filtered,
    classArms: db.getAllClassArms(),
    search: String(req.query.q || ''),
    classFilter,
    flash: req.query.msg ? String(req.query.msg) : null,
  });
});

router.post('/students', requireAuth, (req, res) => {
  const first_name = String(req.body.first_name || '').trim().slice(0, 60);
  const last_name = String(req.body.last_name || '').trim().slice(0, 60);
  const gender = req.body.gender === 'Male' ? 'Male' : 'Female';
  const class_name = String(req.body.class_name || 'JSS 1 A').trim().slice(0, 40);
  const guardian = String(req.body.guardian || '').trim().slice(0, 120);
  const phone = String(req.body.phone || '').trim().slice(0, 40);

  if (!first_name || !last_name || !guardian) {
    return res.redirect('/students?msg=' + encodeURIComponent('First name, last name, and guardian are required.'));
  }

  const nextNum = db.nextIds.student++;
  const admission_no = `GFA/2025/${String(nextNum).padStart(3, '0')}`;
  const student = {
    id: nextNum,
    admission_no,
    first_name,
    last_name,
    gender,
    class_name,
    status: 'active',
    guardian,
    phone,
    admission_date: db.todayIso(),
  };
  db.students.unshift(student);

  // Create initial termly invoice automatically
  const tenant = db.getTenantForUser(req.user);
  const invId = db.nextIds.invoice++;
  db.invoices.unshift({
    id: invId,
    tenant_id: tenant.id,
    ref: `INV-2025-${1000 + invId}`,
    student_id: student.id,
    term: formatTermLabel(tenant),
    total_amount: class_name.startsWith('SSS') ? 185000 : 145000,
    amount_paid: 0,
    status: 'unpaid',
    due_date: '2025-10-15',
  });

  return res.redirect('/students?msg=' + encodeURIComponent(`Added ${first_name} ${last_name} (${admission_no}).`));
});

// Attendance (twice daily: morning & afternoon, Present / Absent only)
function normalizeAttendanceSession(raw) {
  return String(raw || '').toLowerCase() === 'afternoon' ? 'afternoon' : 'morning';
}

router.get('/attendance', requireAuth, (req, res) => {
  const date = /^\d{4}-\d{2}-\d{2}$/.test(String(req.query.date || '')) ? String(req.query.date) : db.todayIso();
  const session = req.query.session
    ? normalizeAttendanceSession(req.query.session)
    : (new Date().getHours() < 12 ? 'morning' : 'afternoon');
  const rows = db.students.map((s) => ({
    ...s,
    mark: db.attendanceRecords.get(`${date}:${session}:${s.id}`) || 'unmarked',
  }));
  res.render('attendance', {
    title: 'Attendance Register — EduCoreNG',
    date,
    session,
    rows,
    stats: db.getDashboardStats(),
    flash: req.query.msg ? String(req.query.msg) : null,
  });
});

router.post('/attendance', requireAuth, (req, res) => {
  const date = /^\d{4}-\d{2}-\d{2}$/.test(String(req.body.date || '')) ? String(req.body.date) : db.todayIso();
  const session = normalizeAttendanceSession(req.body.session);
  const allowed = new Set(['present', 'absent']);
  for (const s of db.students) {
    const mark = String(req.body[`status_${s.id}`] || '').toLowerCase();
    if (allowed.has(mark)) {
      db.attendanceRecords.set(`${date}:${session}:${s.id}`, mark);
    }
  }
  const sessionLabel = session === 'afternoon' ? 'Afternoon' : 'Morning';
  return res.redirect(`/attendance?date=${encodeURIComponent(date)}&session=${encodeURIComponent(session)}&msg=${encodeURIComponent(`${sessionLabel} attendance register saved.`)}`);
});

// Scores & Assessment Report Card View
router.get('/scores', requireAuth, (req, res) => {
  const enriched = db.scores.map((sc) => {
    const st = findStudent(sc.student_id);
    const total = sc.ca1 + sc.ca2 + sc.exam;
    const grade = resolveGrade(total);
    return {
      ...sc,
      student_name: st ? `${st.first_name} ${st.last_name}` : 'Unknown',
      class_name: st ? st.class_name : '—',
      total,
      grade_letter: grade.grade_letter,
      remark: grade.remark,
      is_pass: grade.is_pass_grade,
    };
  });
  res.render('scores', {
    title: 'Scorebook & Assessment — EduCoreNG',
    scores: enriched,
    students: db.students,
    subjects: db.subjects,
    grades: WAEC_GRADES,
    flash: req.query.msg ? String(req.query.msg) : null,
  });
});

router.post('/scores', requireAuth, (req, res) => {
  const student_id = Number(req.body.student_id);
  const subject = String(req.body.subject || '').trim().slice(0, 80);
  const ca1 = Math.max(0, Math.min(20, Number(req.body.ca1) || 0));
  const ca2 = Math.max(0, Math.min(20, Number(req.body.ca2) || 0));
  const exam = Math.max(0, Math.min(60, Number(req.body.exam) || 0));

  if (!findStudent(student_id) || !subject) {
    return res.redirect('/scores?msg=' + encodeURIComponent('Select a valid student and subject.'));
  }

  const tenant = db.getTenantForUser(req.user);
  db.scores.unshift({
    id: db.nextIds.score++,
    student_id,
    subject,
    ca1,
    ca2,
    exam,
    session: tenant.current_session,
    term: tenant.current_term,
  });
  return res.redirect('/scores?msg=' + encodeURIComponent(`Recorded ${subject} score (${ca1 + ca2 + exam}/100).`));
});

// Fees & Invoices (with Gateways, Subaccounts, Installments & Reconciliation)
router.get('/fees', requireAuth, (req, res) => {
  const rows = db.invoices.map((inv) => {
    db.buildDefaultInvoiceStructure(inv);
    const st = findStudent(inv.student_id);
    return {
      ...inv,
      student_name: st ? `${st.first_name} ${st.last_name}` : 'Unknown',
      class_name: st ? st.class_name : '—',
      outstanding: Math.max(0, inv.total_amount - inv.amount_paid),
    };
  });
  res.render('fees', {
    title: 'Fees & Invoices — EduCoreNG',
    invoices: rows,
    gateways: db.gatewayConfigs,
    subaccounts: db.bankSubaccounts,
    onlineLogs: db.onlinePaymentLogs,
    transactions: db.paymentTransactions,
    stats: db.getDashboardStats(),
    formatNaira,
    flash: req.query.msg ? String(req.query.msg) : null,
  });
});

router.post('/fees/:id/pay', requireAuth, (req, res) => {
  const inv = db.invoices.find((item) => item.id === Number(req.params.id));
  if (!inv) return res.redirect('/fees?msg=' + encodeURIComponent('Invoice not found.'));
  try {
    const result = recordManualFeePayment({
      invoice: inv,
      amount: req.body.amount,
      gateway: req.body.gateway || 'cash',
      paidByName: req.body.paid_by_name,
      paidByPhone: req.body.paid_by_phone,
      idempotencyKey: req.body.idempotency_key || null,
    });
    const note = result.duplicate
      ? `Duplicate submission ignored (${result.transaction.reference} already applied).`
      : `Recorded ${formatNaira(result.transaction.amount)} (${result.transaction.gateway.replace('_', ' ')}) on ${inv.ref}.`;
    return res.redirect('/fees?msg=' + encodeURIComponent(note));
  } catch (err) {
    return res.redirect('/fees?msg=' + encodeURIComponent(err.message));
  }
});

router.post('/fees/:id/checkout', requireAuth, (req, res) => {
  const inv = db.invoices.find((item) => item.id === Number(req.params.id));
  if (!inv) return res.redirect('/fees?msg=' + encodeURIComponent('Invoice not found.'));
  try {
    const origin = `${req.protocol}://${req.get('host')}`;
    const checkout = initiateFeeCheckout({
      invoice: inv,
      gateway: req.body.gateway || 'paystack',
      amount: req.body.amount ? Number(req.body.amount) : null,
      payerName: req.user?.name,
      origin,
    });
    return res.redirect(checkout.checkout_url);
  } catch (err) {
    return res.redirect('/fees?msg=' + encodeURIComponent(err.message));
  }
});

router.post('/fees/gateways', requireAuth, (req, res) => {
  const gateway = String(req.body.gateway || '').toLowerCase();
  const cfg = db.gatewayConfigs.find((g) => g.gateway === gateway);
  if (!cfg) return res.redirect('/fees?msg=' + encodeURIComponent('Unknown gateway.'));
  cfg.enabled = req.body.enabled === 'on' || req.body.enabled === 'true' || req.body.enabled === '1';
  cfg.is_live = req.body.is_live === 'on' || req.body.is_live === 'true';
  if (req.body.public_key) cfg.public_key = String(req.body.public_key).trim();
  if (req.body.secret_key) {
    cfg.secret_key = String(req.body.secret_key).trim();
    cfg.webhook_secret = cfg.secret_key;
  }
  if (req.body.contract_code) cfg.contract_code = String(req.body.contract_code).trim();
  return res.redirect('/fees?msg=' + encodeURIComponent(`Updated ${cfg.label} gateway configuration.`));
});

router.post('/fees/subaccounts', requireAuth, (req, res) => {
  const purpose_name = String(req.body.purpose_name || '').trim().slice(0, 80);
  const bank_name = String(req.body.bank_name || '').trim().slice(0, 80);
  const account_number = String(req.body.account_number || '').trim().slice(0, 20);
  const account_name = String(req.body.account_name || '').trim().slice(0, 120);
  const gateway = String(req.body.gateway || 'paystack').trim().toLowerCase();
  const gateway_subaccount_code = String(req.body.gateway_subaccount_code || '').trim().slice(0, 80);
  if (!purpose_name || !bank_name || !account_number || !account_name) {
    return res.redirect('/fees?msg=' + encodeURIComponent('All bank subaccount fields are required.'));
  }
  db.bankSubaccounts.push({
    id: db.nextIds.subaccount++,
    tenant_id: 1,
    purpose_name,
    bank_name,
    account_number,
    account_name,
    gateway,
    gateway_subaccount_code: gateway_subaccount_code || `ACCT_${Date.now().toString(36)}`,
    is_default: false,
  });
  return res.redirect('/fees?msg=' + encodeURIComponent(`Added bank subaccount: ${purpose_name}.`));
});

router.post('/fees/reconcile', requireAuth, (req, res) => {
  const summary = reconcilePendingFeePayments();
  return res.redirect(
    '/fees?msg=' +
      encodeURIComponent(
        `Reconciler checked ${summary.checked} pending logs: ${summary.settled} settled, ${summary.abandoned} expired, ${summary.overdue_updated} overdue installments flagged.`
      )
  );
});

// Hosted Gateway Checkout & Callback Routes (for automated online verification)
router.get('/pay/checkout/:reference', (req, res) => {
  const log = db.onlinePaymentLogs.find((l) => l.reference === req.params.reference);
  if (!log) return res.status(404).send('Payment session not found.');
  const inv = db.invoices.find((i) => i.id === log.invoice_id);
  const student = inv ? findStudent(inv.student_id) : null;
  res.render('gateway-checkout', {
    title: `Online Fee Checkout — ${log.gateway.toUpperCase()}`,
    mode: 'fee',
    reference: log.reference,
    gateway: log.gateway,
    amountNgn: log.amount,
    status: log.status,
    itemTitle: `${inv?.ref || 'Invoice'} · ${student ? `${student.first_name} ${student.last_name}` : ''}`,
    splits: log.subaccount_splits || [],
    isMobile: Boolean(log.is_mobile || req.query.mobile === '1'),
    formatNaira,
  });
});

router.post('/pay/checkout/:reference/complete', (req, res) => {
  const log = db.onlinePaymentLogs.find((l) => l.reference === req.params.reference);
  if (!log) return res.status(404).send('Payment session not found.');
  const outcome = String(req.body.outcome || 'success').toLowerCase();
  if (outcome === 'success') {
    log.provider_confirmed = true;
    return res.redirect(`/fees/gateway/${encodeURIComponent(log.gateway)}/callback?reference=${encodeURIComponent(log.reference)}`);
  }
  log.status = outcome === 'cancel' ? 'abandoned' : 'failed';
  if (log.is_mobile || req.query.mobile === '1') {
    return res.redirect(`educore://payment/return?type=fee&reference=${encodeURIComponent(log.reference)}&status=${encodeURIComponent(log.status)}`);
  }
  return res.redirect('/fees?msg=' + encodeURIComponent(`Checkout ${log.status} for reference ${log.reference}.`));
});

router.get('/fees/gateway/:gateway/callback', (req, res) => {
  const reference = String(req.query.reference || req.query.tx_ref || req.query.paymentReference || '').trim();
  const log = db.onlinePaymentLogs.find((l) => l.reference === reference);
  if (!log) {
    return res.redirect('/fees?msg=' + encodeURIComponent('Unable to locate checkout reference.'));
  }
  try {
    const settled = settleFeePayment({
      reference,
      gateway: req.params.gateway,
      amountNgn: log.amount,
      source: 'gateway_callback',
    });
    if (log.is_mobile) {
      return res.redirect(`educore://payment/return?type=fee&reference=${encodeURIComponent(reference)}&status=success`);
    }
    const msg = settled.alreadySettled
      ? `Payment ${reference} was already verified and reconciled.`
      : `Verified ${formatNaira(log.amount)} via ${log.gateway.toUpperCase()} (${reference}).`;
    return res.redirect('/fees?msg=' + encodeURIComponent(msg));
  } catch (err) {
    return res.redirect('/fees?msg=' + encodeURIComponent(err.message));
  }
});

// ── Tenant Subscription Billing & Reconciliation Workspace ───────────
router.get('/billing', requireAuth, (req, res) => {
  const selectedTenantId = req.user.role === 'super_admin'
    ? Number(req.query.tenant_id || db.tenants[0].id)
    : Number(req.user.tenant_id || db.tenants[0].id);
  const subState = getTenantSubscriptionState(selectedTenantId);
  res.render('billing', {
    title: 'Subscription & Platform Billing — EduCoreNG',
    subState,
    tenants: db.tenants,
    allInvoices: db.platformInvoices,
    allAttempts: db.subscriptionPaymentAttempts,
    allPayments: db.platformPayments,
    outbox: db.subscriptionOutbox,
    referrals: db.agentReferrals,
    formatNaira,
    flash: req.query.msg ? String(req.query.msg) : null,
  });
});

router.post('/billing/invoices', requireAuth, (req, res) => {
  const tenantId = Number(req.body.tenant_id || req.user.tenant_id || 1);
  try {
    const created = createSubscriptionInvoice({
      tenantId,
      operation: req.body.operation || 'renewal',
      billingCycle: req.body.billing_cycle || 'termly',
      anticipatedEnrollment: Number(req.body.anticipated_enrollment || 120),
      purchaseKey: req.body.purchase_key || null,
    });
    const note = created.duplicate
      ? `Existing invoice ${created.invoice.invoice_number} returned (duplicate purchase key).`
      : `Generated subscription invoice ${created.invoice.invoice_number} (${formatNaira(created.invoice.amount_ngn)}).`;
    return res.redirect(`/billing?tenant_id=${tenantId}&msg=${encodeURIComponent(note)}`);
  } catch (err) {
    return res.redirect(`/billing?tenant_id=${tenantId}&msg=${encodeURIComponent(err.message)}`);
  }
});

router.post('/billing/invoices/:id/checkout', requireAuth, (req, res) => {
  const inv = db.platformInvoices.find((i) => i.id === Number(req.params.id));
  if (!inv) return res.redirect('/billing?msg=' + encodeURIComponent('Subscription invoice not found.'));
  try {
    const origin = `${req.protocol}://${req.get('host')}`;
    const checkout = initiateSubscriptionCheckout({
      invoice: inv,
      gateway: req.body.gateway || 'paystack',
      origin,
    });
    return res.redirect(checkout.checkout_url);
  } catch (err) {
    return res.redirect(`/billing?tenant_id=${inv.tenant_id}&msg=${encodeURIComponent(err.message)}`);
  }
});

router.post('/billing/invoices/:id/bank-transfer', requireAuth, (req, res) => {
  const inv = db.platformInvoices.find((i) => i.id === Number(req.params.id));
  if (!inv) return res.redirect('/billing?msg=' + encodeURIComponent('Subscription invoice not found.'));
  try {
    const resSub = submitSubscriptionBankTransfer({
      invoice: inv,
      transferReference: req.body.transfer_reference,
    });
    const msg = resSub.duplicate
      ? `Bank transfer reference ${resSub.attempt.transfer_reference} already submitted.`
      : `Submitted bank transfer reference ${resSub.attempt.transfer_reference} for confirmation.`;
    return res.redirect(`/billing?tenant_id=${inv.tenant_id}&msg=${encodeURIComponent(msg)}`);
  } catch (err) {
    return res.redirect(`/billing?tenant_id=${inv.tenant_id}&msg=${encodeURIComponent(err.message)}`);
  }
});

router.post('/billing/attempts/:reference/confirm', requireAuth, (req, res) => {
  if (req.user.role !== 'super_admin') {
    return res.redirect('/billing?msg=' + encodeURIComponent('Super Admin privileges required to confirm transfers.'));
  }
  try {
    const settled = settleSubscriptionAttempt({
      reference: req.params.reference,
      confirmedBy: `super_admin:${req.user.email}`,
    });
    return res.redirect(
      `/billing?tenant_id=${settled.tenant.id}&msg=${encodeURIComponent(`Confirmed ${settled.attempt.reference} and activated subscription.`)}`
    );
  } catch (err) {
    return res.redirect('/billing?msg=' + encodeURIComponent(err.message));
  }
});

router.post('/billing/payments/:id/reverse', requireAuth, (req, res) => {
  if (req.user.role !== 'super_admin') {
    return res.redirect('/billing?msg=' + encodeURIComponent('Super Admin privileges required to reverse payments.'));
  }
  try {
    const result = reverseSubscriptionPayment({
      paymentId: req.params.id,
      reason: req.body.reason || 'Admin reversal / refund',
    });
    return res.redirect(
      `/billing?tenant_id=${result.payment.tenant_id}&msg=${encodeURIComponent(`Reversed payment ${result.payment.reference} and revoked entitlement.`)}`
    );
  } catch (err) {
    return res.redirect('/billing?msg=' + encodeURIComponent(err.message));
  }
});

router.post('/billing/reconcile', requireAuth, (req, res) => {
  const summary = reconcilePendingSubscriptions();
  return res.redirect(
    '/billing?msg=' +
      encodeURIComponent(
        `Subscription reconciler checked ${summary.checked} pending attempts: ${summary.settled} settled, ${summary.expired} expired, ${summary.outbox_processed} outbox events processed.`
      )
  );
});

router.get('/pay/subscription/:reference', (req, res) => {
  const attempt = db.subscriptionPaymentAttempts.find((a) => a.reference === req.params.reference);
  if (!attempt) return res.status(404).send('Subscription checkout session not found.');
  const inv = db.platformInvoices.find((i) => i.id === attempt.invoice_id);
  const tenant = db.tenants.find((t) => t.id === attempt.tenant_id);
  res.render('gateway-checkout', {
    title: `Subscription Checkout — ${attempt.gateway.toUpperCase()}`,
    mode: 'subscription',
    reference: attempt.reference,
    gateway: attempt.gateway,
    amountNgn: attempt.amount_ngn,
    status: attempt.status,
    itemTitle: `${inv?.invoice_number || 'Subscription'} · ${tenant?.name || 'School'} (${inv?.billing_cycle || 'termly'}, ${inv?.student_count || 0} students)`,
    splits: [],
    isMobile: req.query.mobile === '1',
    formatNaira,
  });
});

router.post('/pay/subscription/:reference/complete', (req, res) => {
  const attempt = db.subscriptionPaymentAttempts.find((a) => a.reference === req.params.reference);
  if (!attempt) return res.status(404).send('Subscription checkout session not found.');
  const outcome = String(req.body.outcome || 'success').toLowerCase();
  if (outcome === 'success') {
    attempt.provider_confirmed = true;
    return res.redirect(`/billing/payment-return?reference=${encodeURIComponent(attempt.reference)}`);
  }
  attempt.status = 'failed';
  return res.redirect(`/billing?tenant_id=${attempt.tenant_id}&msg=${encodeURIComponent(`Subscription checkout failed for ${attempt.reference}.`)}`);
});

router.get('/billing/payment-return', (req, res) => {
  const reference = String(req.query.reference || req.query.tx_ref || '').trim();
  if (!reference) return res.redirect('/billing?msg=' + encodeURIComponent('Missing payment reference.'));
  try {
    const settled = settleSubscriptionAttempt({
      reference,
      confirmedBy: 'billing_return',
    });
    const msg = settled.alreadyApplied
      ? `Subscription payment ${reference} was already verified and applied.`
      : `Subscription payment ${reference} verified — ${settled.tenant.name} active until ${settled.tenant.subscription_expires_at}.`;
    return res.redirect(`/billing?tenant_id=${settled.tenant.id}&msg=${encodeURIComponent(msg)}`);
  } catch (err) {
    return res.redirect('/billing?msg=' + encodeURIComponent(err.message));
  }
});

// Admissions Management
router.get('/admissions', requireAuth, (req, res) => {
  res.render('admissions', {
    title: 'Admissions Queue — EduCoreNG',
    admissions: db.admissions,
    flash: req.query.msg ? String(req.query.msg) : null,
  });
});

router.post('/admissions/:id/status', requireAuth, (req, res) => {
  const record = db.admissions.find((item) => item.id === Number(req.params.id));
  const status = String(req.body.status || '').toLowerCase();
  const allowed = new Set(['pending', 'shortlisted', 'admitted', 'rejected']);
  if (!record || !allowed.has(status)) {
    return res.redirect('/admissions?msg=' + encodeURIComponent('Invalid admission status update.'));
  }
  record.status = status;
  return res.redirect('/admissions?msg=' + encodeURIComponent(`Updated ${record.applicant_name} to ${status}.`));
});

// Timetable
router.get('/timetable', requireAuth, (req, res) => {
  res.render('timetable', {
    title: 'Timetable — EduCoreNG',
    entries: db.timetable,
  });
});

// Announcements
router.get('/announcements', requireAuth, (req, res) => {
  res.render('announcements', {
    title: 'Announcements & Notices — EduCoreNG',
    announcements: db.announcements,
    flash: req.query.msg ? String(req.query.msg) : null,
  });
});

router.post('/announcements', requireAuth, (req, res) => {
  const title = String(req.body.title || '').trim().slice(0, 140);
  const body = String(req.body.body || '').trim().slice(0, 1500);
  const audience = String(req.body.audience || 'All Parents & Staff').trim().slice(0, 80);
  if (!title || !body) {
    return res.redirect('/announcements?msg=' + encodeURIComponent('Title and message body are required.'));
  }
  db.announcements.unshift({
    id: db.nextIds.announcement++,
    title,
    body,
    audience,
    author: req.user.name,
    date: db.todayIso(),
  });
  return res.redirect('/announcements?msg=' + encodeURIComponent('Announcement published.'));
});

export default router;
