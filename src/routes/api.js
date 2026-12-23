import express from 'express';
import { db, PRICING, WAEC_GRADES, ROLE_EXPERIENCE, resolveGrade } from '../store.js';
import { verifyCredentials, createSession, clearSession, requireAuthApi } from '../auth.js';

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
  res.json({
    user: req.user,
    tenant: db.tenants[0],
    experience: ROLE_EXPERIENCE[req.user.role] || ROLE_EXPERIENCE.admin,
  });
});

router.get('/meta', requireAuthApi, (req, res) => {
  res.json({
    tenant: db.tenants[0],
    tenants: db.tenants,
    classLevels: db.classLevels,
    classArms: db.getAllClassArms(),
    subjects: db.subjects,
    waecScale: WAEC_GRADES,
    pricing: {
      freeThreshold: PRICING.FREE_THRESHOLD,
      ratePerStudentNgn: PRICING.PAID_RATE_NGN,
    },
  });
});

router.get('/dashboard', requireAuthApi, (req, res) => {
  res.json({
    user: req.user,
    tenant: db.tenants[0],
    tenants: db.tenants,
    stats: db.getDashboardStats(),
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
  db.pushNotification({
    title: 'New student enrolled',
    body: `${first_name} ${last_name} added to ${class_name}.`,
    channel: 'admissions',
    target_tab: 'classes',
    roles: ['staff', 'super_admin'],
  });
  return res.status(201).json({ data: student });
});

router.get('/attendance', requireAuthApi, (req, res) => {
  const date = /^\d{4}-\d{2}-\d{2}$/.test(String(req.query.date || '')) ? String(req.query.date) : db.todayIso();
  const rows = db.students.map((s) => ({
    ...s,
    status: db.attendanceRecords.get(`${date}:${s.id}`) || 'unmarked',
  }));
  res.json({ date, data: rows, stats: db.getDashboardStats() });
});

router.post('/attendance', requireAuthApi, (req, res) => {
  const date = /^\d{4}-\d{2}-\d{2}$/.test(String(req.body?.date || '')) ? String(req.body.date) : db.todayIso();
  const allowed = new Set(['present', 'late', 'absent', 'excused']);
  let updated = 0;

  if (Array.isArray(req.body?.records)) {
    for (const entry of req.body.records) {
      const sid = Number(entry?.student_id);
      const status = String(entry?.status || '').toLowerCase();
      if (db.students.some((s) => s.id === sid) && allowed.has(status)) {
        db.attendanceRecords.set(`${date}:${sid}`, status);
        updated++;
      }
    }
  } else if (req.body?.student_id && req.body?.status) {
    const sid = Number(req.body.student_id);
    const status = String(req.body.status).toLowerCase();
    if (!db.students.some((s) => s.id === sid) || !allowed.has(status)) {
      return res.status(422).json({ error: 'Invalid student_id or status' });
    }
    db.attendanceRecords.set(`${date}:${sid}`, status);
    updated = 1;
  }

  db.pushNotification({
    title: 'Attendance roll call saved',
    body: `${updated} attendance mark(s) recorded for ${date}.`,
    channel: 'attendance',
    target_tab: 'attend',
    roles: ['staff', 'parent', 'super_admin'],
  });
  return res.json({ ok: true, date, updated, stats: db.getDashboardStats() });
});

router.get('/scores', requireAuthApi, (req, res) => {
  const data = db.scores.map((sc) => {
    const st = db.students.find((s) => s.id === sc.student_id);
    const total = sc.ca1 + sc.ca2 + sc.exam;
    return {
      ...sc,
      student_name: st ? `${st.first_name} ${st.last_name}` : 'Unknown',
      class_name: st ? st.class_name : '—',
      total,
      grade: resolveGrade(total),
    };
  });
  res.json({ data, waecScale: WAEC_GRADES, subjects: db.subjects });
});

router.post('/scores', requireAuthApi, (req, res) => {
  const student_id = Number(req.body?.student_id);
  const subject = String(req.body?.subject || '').trim().slice(0, 80);
  const ca1 = Math.max(0, Math.min(20, Number(req.body?.ca1) || 0));
  const ca2 = Math.max(0, Math.min(20, Number(req.body?.ca2) || 0));
  const exam = Math.max(0, Math.min(60, Number(req.body?.exam) || 0));
  const student = db.students.find((s) => s.id === student_id);
  if (!student || !subject) {
    return res.status(422).json({ error: 'Valid student_id and subject are required' });
  }
  const score = { id: db.nextIds.score++, student_id, subject, ca1, ca2, exam };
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

router.get('/fees', requireAuthApi, (req, res) => {
  const data = db.invoices.map((inv) => {
    const st = db.students.find((s) => s.id === inv.student_id);
    return {
      ...inv,
      student_name: st ? `${st.first_name} ${st.last_name}` : 'Unknown',
      class_name: st ? st.class_name : '—',
      outstanding: Math.max(0, inv.total_amount - inv.amount_paid),
    };
  });
  res.json({ data, summary: db.getDashboardStats() });
});

router.post('/fees/:id/pay', requireAuthApi, (req, res) => {
  const inv = db.invoices.find((item) => item.id === Number(req.params.id));
  const amount = Math.max(0, Number(req.body?.amount) || 0);
  if (!inv || amount <= 0) {
    return res.status(422).json({ error: 'Valid invoice id and positive payment amount are required' });
  }
  inv.amount_paid = Math.min(inv.total_amount, inv.amount_paid + amount);
  inv.status = inv.amount_paid >= inv.total_amount ? 'paid' : 'partially_paid';
  const st = db.students.find((s) => s.id === inv.student_id);
  db.pushNotification({
    title: 'Tuition payment recorded',
    body: `₦${amount.toLocaleString('en-NG')} received for ${st ? `${st.first_name} ${st.last_name}` : inv.ref}.`,
    channel: 'fees',
    target_tab: 'payments',
    roles: ['staff', 'parent', 'super_admin'],
  });
  return res.json({
    ok: true,
    data: {
      ...inv,
      student_name: st ? `${st.first_name} ${st.last_name}` : 'Unknown',
      class_name: st ? st.class_name : '—',
      outstanding: Math.max(0, inv.total_amount - inv.amount_paid),
    },
    summary: db.getDashboardStats(),
  });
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

router.get('/agent/summary', requireAuthApi, (req, res) => {
  res.json({
    referralCode: req.user.referral_code || 'EDU-TB42',
    referralUrl: `https://educore.ng/apply?ref=${req.user.referral_code || 'EDU-TB42'}`,
    availableCommission: 148500,
    pendingCommission: 42000,
    activeSchools: 14,
    conversionRate: 68,
    monthlyTrend: [
      { label: 'May', value: 42 },
      { label: 'Jun', value: 58 },
      { label: 'Jul', value: 52 },
      { label: 'Aug', value: 76 },
      { label: 'Sep', value: 89 },
      { label: 'Oct', value: 94 },
    ],
    transactions: [
      { id: 'TXN-901', school: 'Victoria Island Model College', amount: 38500, status: 'paid', date: '2025-10-10' },
      { id: 'TXN-902', school: 'Greenfield Academy', amount: 24000, status: 'paid', date: '2025-10-04' },
      { id: 'TXN-903', school: 'Crescent Heights School', amount: 18000, status: 'pending', date: '2025-10-01' },
    ],
  });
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
