import express from 'express';
import { db, PRICING, WAEC_GRADES, ROLE_EXPERIENCE, resolveGrade, formatNaira } from '../store.js';
import { verifyCredentials, createSession, clearSession, requireAuth } from '../auth.js';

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
  res.render('tools', {
    title: 'School Operations Calculators — EduCoreNG',
  });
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
  const invId = db.nextIds.invoice++;
  db.invoices.unshift({
    id: invId,
    ref: `INV-2025-${1000 + invId}`,
    student_id: student.id,
    term: '1st Term 2025/2026',
    total_amount: class_name.startsWith('SSS') ? 185000 : 145000,
    amount_paid: 0,
    status: 'unpaid',
    due_date: '2025-10-15',
  });

  return res.redirect('/students?msg=' + encodeURIComponent(`Added ${first_name} ${last_name} (${admission_no}).`));
});

// Attendance
router.get('/attendance', requireAuth, (req, res) => {
  const date = /^\d{4}-\d{2}-\d{2}$/.test(String(req.query.date || '')) ? String(req.query.date) : db.todayIso();
  const rows = db.students.map((s) => ({
    ...s,
    mark: db.attendanceRecords.get(`${date}:${s.id}`) || 'unmarked',
  }));
  res.render('attendance', {
    title: 'Attendance Register — EduCoreNG',
    date,
    rows,
    stats: db.getDashboardStats(),
    flash: req.query.msg ? String(req.query.msg) : null,
  });
});

router.post('/attendance', requireAuth, (req, res) => {
  const date = /^\d{4}-\d{2}-\d{2}$/.test(String(req.body.date || '')) ? String(req.body.date) : db.todayIso();
  const allowed = new Set(['present', 'late', 'absent', 'excused']);
  for (const s of db.students) {
    const mark = String(req.body[`status_${s.id}`] || '').toLowerCase();
    if (allowed.has(mark)) {
      db.attendanceRecords.set(`${date}:${s.id}`, mark);
    }
  }
  return res.redirect(`/attendance?date=${encodeURIComponent(date)}&msg=${encodeURIComponent('Attendance register saved.')}`);
});

// Scores & WAEC Report Card View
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
    title: 'Scorebook & WAEC Grading — EduCoreNG',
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

  db.scores.unshift({
    id: db.nextIds.score++,
    student_id,
    subject,
    ca1,
    ca2,
    exam,
  });
  return res.redirect('/scores?msg=' + encodeURIComponent(`Recorded ${subject} score (${ca1 + ca2 + exam}/100).`));
});

// Fees & Invoices
router.get('/fees', requireAuth, (req, res) => {
  const rows = db.invoices.map((inv) => {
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
    stats: db.getDashboardStats(),
    formatNaira,
    flash: req.query.msg ? String(req.query.msg) : null,
  });
});

router.post('/fees/:id/pay', requireAuth, (req, res) => {
  const inv = db.invoices.find((item) => item.id === Number(req.params.id));
  const amount = Math.max(0, Number(req.body.amount) || 0);
  if (!inv || amount <= 0) {
    return res.redirect('/fees?msg=' + encodeURIComponent('Enter a valid positive payment amount.'));
  }
  inv.amount_paid = Math.min(inv.total_amount, inv.amount_paid + amount);
  inv.status = inv.amount_paid >= inv.total_amount ? 'paid' : 'partially_paid';
  return res.redirect('/fees?msg=' + encodeURIComponent(`Recorded payment of ${formatNaira(amount)} on ${inv.ref}.`));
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
