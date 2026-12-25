import bcrypt from 'bcryptjs';

/**
 * In-memory data store replacing Laravel Eloquent / MySQL.
 * Seeded from educore/database/seeders/DemoTenantSeeder.php:
 * - Tenant: Greenfield Academy (Abuja, FCT)
 * - Session: 2025/2026 (1st Term active)
 * - Classes: JSS 1–3 & SSS 1–3 with arms
 * - Grading: Configurable school grading scale (A1–F9)
 * - Pricing: Free up to 50 students, ₦300 / student / term beyond 50
 */

export const PRICING = {
  FREE_THRESHOLD: 50,
  PAID_RATE_NGN: 300,
  tiers: [
    { range: 'Up to 50 students', rate: 'Free', cycle: 'Full feature access' },
    { range: '51+ students', rate: '₦300 / student', cycle: 'Per term' },
  ],
  termlyAmount(studentCount) {
    if (studentCount <= this.FREE_THRESHOLD) return 0;
    return studentCount * this.PAID_RATE_NGN;
  },
  annualAmount(studentCount) {
    return this.termlyAmount(studentCount) * 3;
  },
};

export const WAEC_GRADES = [
  { grade_letter: 'A1', min_score: 75, max_score: 100, remark: 'Excellent', is_pass_grade: true, grade_point: 1 },
  { grade_letter: 'B2', min_score: 70, max_score: 74, remark: 'Very Good', is_pass_grade: true, grade_point: 2 },
  { grade_letter: 'B3', min_score: 65, max_score: 69, remark: 'Good', is_pass_grade: true, grade_point: 3 },
  { grade_letter: 'C4', min_score: 60, max_score: 64, remark: 'Credit', is_pass_grade: true, grade_point: 4 },
  { grade_letter: 'C5', min_score: 55, max_score: 59, remark: 'Credit', is_pass_grade: true, grade_point: 5 },
  { grade_letter: 'C6', min_score: 50, max_score: 54, remark: 'Credit', is_pass_grade: true, grade_point: 6 },
  { grade_letter: 'D7', min_score: 45, max_score: 49, remark: 'Pass', is_pass_grade: true, grade_point: 7 },
  { grade_letter: 'E8', min_score: 40, max_score: 44, remark: 'Pass', is_pass_grade: true, grade_point: 8 },
  { grade_letter: 'F9', min_score: 0, max_score: 39, remark: 'Fail', is_pass_grade: false, grade_point: 9 },
];

export function resolveGrade(score) {
  const numeric = Math.max(0, Math.min(100, Math.round(Number(score) || 0)));
  return WAEC_GRADES.find((g) => numeric >= g.min_score && numeric <= g.max_score) || WAEC_GRADES[WAEC_GRADES.length - 1];
}

export function formatNaira(amount) {
  return '₦' + Number(amount || 0).toLocaleString('en-NG', { maximumFractionDigits: 2 });
}

export const ROLE_EXPERIENCE = {
  super_admin: {
    label: 'Platform Administrator',
    homeEmphasis: 'Platform pulse',
    quickActions: [
      { key: 'schools', title: 'Manage Schools', href: '/dashboard#schools', desc: 'Monitor active tenants and subscriptions' },
      { key: 'billing', title: 'Platform Billing', href: '/billing', desc: 'Review school subscriptions and transfers' },
      { key: 'announcements', title: 'Send Broadcast', href: '/announcements', desc: 'Publish announcements across schools' },
      { key: 'admissions', title: 'Admissions Queue', href: '/admissions', desc: 'Review incoming onboarding requests' },
    ],
  },
  admin: {
    label: 'School Administrator',
    homeEmphasis: 'School pulse',
    quickActions: [
      { key: 'attendance', title: 'Student Attendance', href: '/attendance', desc: 'Record today’s class roll call' },
      { key: 'scores', title: 'Enter Scores', href: '/scores', desc: 'Record CA and exam scores with automatic grading' },
      { key: 'students', title: 'Students', href: '/students', desc: 'Manage student profiles and class arms' },
      { key: 'fees', title: 'Fees & Invoices', href: '/fees', desc: 'Track collections and record payments' },
      { key: 'admissions', title: 'Admissions', href: '/admissions', desc: 'Process new student applications' },
      { key: 'announcements', title: 'Messages', href: '/announcements', desc: 'Communicate with staff and families' },
    ],
  },
  teacher: {
    label: 'Teacher',
    homeEmphasis: 'Today at a glance',
    quickActions: [
      { key: 'attendance', title: 'Mark Attendance', href: '/attendance', desc: 'Update daily attendance register' },
      { key: 'scores', title: 'Enter Scores', href: '/scores', desc: 'Submit continuous assessment and exam scores' },
      { key: 'timetable', title: 'My Timetable', href: '/timetable', desc: 'View weekly teaching periods' },
      { key: 'announcements', title: 'Messages', href: '/announcements', desc: 'Read school notices and updates' },
    ],
  },
  accountant: {
    label: 'Accountant / Bursar',
    homeEmphasis: 'Finance workspace',
    quickActions: [
      { key: 'fees', title: 'Fees & Invoices', href: '/fees', desc: 'Reconcile tuition invoices and payments' },
      { key: 'billing', title: 'Subscription Billing', href: '/billing', desc: 'Manage school plan, capacity & invoices' },
      { key: 'students', title: 'Student Ledger', href: '/students', desc: 'Check enrollment and fee standing' },
      { key: 'announcements', title: 'Notices', href: '/announcements', desc: 'Send fee reminders and announcements' },
    ],
  },
  admission_officer: {
    label: 'Admission Officer',
    homeEmphasis: 'Admissions pipeline',
    quickActions: [
      { key: 'admissions', title: 'Review Applications', href: '/admissions', desc: 'Shortlist, admit, or defer applicants' },
      { key: 'students', title: 'Enrolled Students', href: '/students', desc: 'Confirm class arm placements' },
      { key: 'apply', title: 'Online Apply Form', href: '/apply', desc: 'Open the parent admissions intake form' },
      { key: 'announcements', title: 'Messages', href: '/announcements', desc: 'View institutional updates' },
    ],
  },
  parent: {
    label: 'Parent / Guardian',
    homeEmphasis: 'Family overview',
    quickActions: [
      { key: 'scores', title: 'Child Results', href: '/scores', desc: 'View term scores and grades' },
      { key: 'fees', title: 'Fees & Payments', href: '/fees', desc: 'Check invoice balance and payment history' },
      { key: 'timetable', title: 'Child Timetable', href: '/timetable', desc: 'See weekly lesson schedule' },
      { key: 'announcements', title: 'Messages', href: '/announcements', desc: 'Read school notices' },
    ],
  },
  student: {
    label: 'Student',
    homeEmphasis: 'My progress',
    quickActions: [
      { key: 'timetable', title: 'My Timetable', href: '/timetable', desc: 'View today’s classes and rooms' },
      { key: 'scores', title: 'My Results', href: '/scores', desc: 'Check subject scores and grades' },
      { key: 'fees', title: 'School Fees', href: '/fees', desc: 'View termly invoices and receipts' },
      { key: 'announcements', title: 'Notices', href: '/announcements', desc: 'Latest school announcements' },
    ],
  },
  agent: {
    label: 'Referral Agent',
    homeEmphasis: 'Partner earnings',
    quickActions: [
      { key: 'referrals', title: 'My Referrals', href: '/app#referrals', desc: 'Track referred schools and onboarding status' },
      { key: 'earnings', title: 'Commissions', href: '/app#earnings', desc: 'Review available and pending payouts' },
      { key: 'chat', title: 'Partner Chat', href: '/app#chat', desc: 'Message EduCoreNG onboarding desk' },
      { key: 'announcements', title: 'Messages', href: '/app#inbox', desc: 'Updates from school onboarding teams' },
    ],
  },
};

export const ACADEMIC_SESSIONS = ['2024/2025', '2025/2026', '2026/2027'];
export const ACADEMIC_TERMS = ['1st Term', '2nd Term', '3rd Term'];

export function normalizeAcademicSession(raw, fallback = '2025/2026') {
  const value = String(raw || '').trim();
  const match = value.match(/^(\d{4})\s*\/\s*(\d{4})$/);
  if (!match) return fallback;
  const start = Number(match[1]);
  const end = Number(match[2]);
  if (end !== start + 1) return fallback;
  return `${start}/${end}`;
}

export function normalizeAcademicTerm(raw, fallback = '1st Term') {
  const value = String(raw || '').trim().toLowerCase().replace(/\s+/g, ' ');
  if (['1', '1st', 'first', '1st term', 'first term', 'term 1'].includes(value)) return '1st Term';
  if (['2', '2nd', 'second', '2nd term', 'second term', 'term 2'].includes(value)) return '2nd Term';
  if (['3', '3rd', 'third', '3rd term', 'third term', 'term 3'].includes(value)) return '3rd Term';
  return fallback;
}

export function formatTermLabel(tenant) {
  const term = normalizeAcademicTerm(tenant?.current_term, '1st Term');
  const session = normalizeAcademicSession(tenant?.current_session, '2025/2026');
  return `${term} ${session}`;
}

function todayIso() {
  return new Date().toISOString().slice(0, 10);
}

const seedUsers = [
  {
    id: 1,
    name: 'School Administrator',
    email: 'admin@greenfieldacademy.ng',
    passwordHash: bcrypt.hashSync('Admin@2025!', 10),
    role: 'admin',
    tenant_id: 1,
    title: 'Principal / Administrator',
    is_active: true,
  },
  {
    id: 2,
    name: 'Amina Bello',
    email: 'teacher@greenfieldacademy.ng',
    passwordHash: bcrypt.hashSync('Teacher@2025!', 10),
    role: 'teacher',
    tenant_id: 1,
    title: 'Senior Mathematics Teacher',
    is_active: true,
  },
  {
    id: 3,
    name: 'Chinedu Okafor',
    email: 'bursar@greenfieldacademy.ng',
    passwordHash: bcrypt.hashSync('Bursar@2025!', 10),
    role: 'accountant',
    tenant_id: 1,
    title: 'School Bursar',
    is_active: true,
  },
  {
    id: 4,
    name: 'Zainab Musa',
    email: 'admissions@greenfieldacademy.ng',
    passwordHash: bcrypt.hashSync('Admit@2025!', 10),
    role: 'admission_officer',
    tenant_id: 1,
    title: 'Admission Officer',
    is_active: true,
  },
  {
    id: 5,
    name: 'Ibrahim Danjuma',
    email: 'parent@greenfieldacademy.ng',
    passwordHash: bcrypt.hashSync('Parent@2025!', 10),
    role: 'parent',
    tenant_id: 1,
    title: 'Guardian (JSS 1 A)',
    student_id: 1,
    is_active: true,
  },
  {
    id: 6,
    name: 'Aisha Danjuma',
    email: 'student@greenfieldacademy.ng',
    passwordHash: bcrypt.hashSync('Student@2025!', 10),
    role: 'student',
    tenant_id: 1,
    title: 'Student — JSS 1 A',
    student_id: 1,
    is_active: true,
  },
  {
    id: 7,
    name: 'Platform Administrator',
    email: 'super@educore.ng',
    passwordHash: bcrypt.hashSync('Super@2025!', 10),
    role: 'super_admin',
    tenant_id: null,
    title: 'EduCoreNG Platform Operations',
    is_active: true,
  },
  {
    id: 8,
    name: 'Tunde Bakare',
    email: 'agent@educore.ng',
    passwordHash: bcrypt.hashSync('Agent@2025!', 10),
    role: 'agent',
    tenant_id: null,
    title: 'Partner Referral Agent',
    referral_code: 'EDU-TB42',
    is_active: true,
  },
];

const tenants = [
  {
    id: 1,
    name: 'Greenfield Academy',
    slug: 'greenfield-academy',
    subdomain: 'greenfield',
    address: '12 School Road, Maitama, Abuja, FCT',
    phone: '08012345678',
    email: 'info@greenfieldacademy.ng',
    status: 'active',
    students_capacity: 500,
    subscription_expires_at: '2027-07-31',
    current_session: '2025/2026',
    current_term: '1st Term',
  },
  {
    id: 2,
    name: 'Victoria Island Model College',
    slug: 'vi-model-college',
    subdomain: 'vimodel',
    address: '28 Adeola Odeku Street, Victoria Island, Lagos',
    phone: '08098765432',
    email: 'admin@vimodel.edu.ng',
    status: 'active',
    students_capacity: 850,
    subscription_expires_at: '2027-04-30',
    current_session: '2025/2026',
    current_term: '1st Term',
  },
  {
    id: 3,
    name: 'Crescent Heights School',
    slug: 'crescent-heights',
    subdomain: 'crescentheights',
    address: '7 Independence Layout, Enugu',
    phone: '08034561290',
    email: 'hello@crescentheights.ng',
    status: 'active',
    students_capacity: 50,
    subscription_expires_at: null,
    current_session: '2025/2026',
    current_term: '1st Term',
  },
];

const classLevels = [
  { id: 1, name: 'JSS 1', section: 'junior_secondary', order_index: 7, arms: ['A', 'B', 'C'] },
  { id: 2, name: 'JSS 2', section: 'junior_secondary', order_index: 8, arms: ['A', 'B'] },
  { id: 3, name: 'JSS 3', section: 'junior_secondary', order_index: 9, arms: ['A', 'B'] },
  { id: 4, name: 'SSS 1', section: 'senior_secondary', order_index: 10, arms: ['Science', 'Arts', 'Commercial'] },
  { id: 5, name: 'SSS 2', section: 'senior_secondary', order_index: 11, arms: ['Science', 'Arts', 'Commercial'] },
  { id: 6, name: 'SSS 3', section: 'senior_secondary', order_index: 12, arms: ['Science', 'Arts', 'Commercial'] },
];

const subjects = [
  { id: 1, name: 'Mathematics', code: 'MTH' },
  { id: 2, name: 'English Language', code: 'ENG' },
  { id: 3, name: 'Basic Science', code: 'BSC' },
  { id: 4, name: 'Civic Education', code: 'CIV' },
  { id: 5, name: 'Computer Studies', code: 'ICT' },
  { id: 6, name: 'Physics', code: 'PHY' },
  { id: 7, name: 'Chemistry', code: 'CHM' },
  { id: 8, name: 'Biology', code: 'BIO' },
  { id: 9, name: 'Economics', code: 'ECO' },
  { id: 10, name: 'Literature-in-English', code: 'LIT' },
];

const students = [
  { id: 1, admission_no: 'GFA/2025/001', first_name: 'Aisha', last_name: 'Danjuma', gender: 'Female', class_name: 'JSS 1 A', status: 'active', guardian: 'Ibrahim Danjuma', phone: '08031112233', admission_date: '2025-09-08' },
  { id: 2, admission_no: 'GFA/2025/002', first_name: 'Emeka', last_name: 'Nwosu', gender: 'Male', class_name: 'JSS 1 A', status: 'active', guardian: 'Ngozi Nwosu', phone: '08032223344', admission_date: '2025-09-08' },
  { id: 3, admission_no: 'GFA/2025/003', first_name: 'Folake', last_name: 'Adeyemi', gender: 'Female', class_name: 'JSS 1 B', status: 'active', guardian: 'Tunde Adeyemi', phone: '08033334455', admission_date: '2025-09-09' },
  { id: 4, admission_no: 'GFA/2025/004', first_name: 'Sadiq', last_name: 'Garba', gender: 'Male', class_name: 'JSS 2 A', status: 'active', guardian: 'Malam Garba', phone: '08034445566', admission_date: '2024-09-10' },
  { id: 5, admission_no: 'GFA/2025/005', first_name: 'Chiamaka', last_name: 'Eze', gender: 'Female', class_name: 'JSS 2 B', status: 'active', guardian: 'Obinna Eze', phone: '08035556677', admission_date: '2024-09-10' },
  { id: 6, admission_no: 'GFA/2025/006', first_name: 'Tobi', last_name: 'Ogunleye', gender: 'Male', class_name: 'JSS 3 A', status: 'active', guardian: 'Bola Ogunleye', phone: '08036667788', admission_date: '2023-09-11' },
  { id: 7, admission_no: 'GFA/2025/007', first_name: 'Hauwa', last_name: 'Usman', gender: 'Female', class_name: 'SSS 1 Science', status: 'active', guardian: 'Abubakar Usman', phone: '08037778899', admission_date: '2025-09-08' },
  { id: 8, admission_no: 'GFA/2025/008', first_name: 'David', last_name: 'Okoro', gender: 'Male', class_name: 'SSS 1 Commercial', status: 'active', guardian: 'Grace Okoro', phone: '08038889900', admission_date: '2025-09-08' },
  { id: 9, admission_no: 'GFA/2025/009', first_name: 'Mariam', last_name: 'Suleiman', gender: 'Female', class_name: 'SSS 2 Arts', status: 'active', guardian: 'Halima Suleiman', phone: '08039990011', admission_date: '2024-09-12' },
  { id: 10, admission_no: 'GFA/2025/010', first_name: 'Samuel', last_name: 'Balogun', gender: 'Male', class_name: 'SSS 3 Science', status: 'active', guardian: 'Femi Balogun', phone: '08030001122', admission_date: '2023-09-12' },
];

const attendanceRecords = new Map([
  [`${todayIso()}:morning:1`, 'present'],
  [`${todayIso()}:morning:2`, 'present'],
  [`${todayIso()}:morning:3`, 'present'],
  [`${todayIso()}:morning:4`, 'present'],
  [`${todayIso()}:morning:5`, 'present'],
  [`${todayIso()}:morning:6`, 'present'],
  [`${todayIso()}:morning:7`, 'present'],
  [`${todayIso()}:morning:8`, 'absent'],
  [`${todayIso()}:morning:9`, 'present'],
  [`${todayIso()}:morning:10`, 'present'],
]);

const scores = [
  { id: 1, student_id: 1, subject: 'Mathematics', ca1: 14, ca2: 18, exam: 54 },
  { id: 2, student_id: 1, subject: 'English Language', ca1: 13, ca2: 16, exam: 49 },
  { id: 3, student_id: 1, subject: 'Basic Science', ca1: 15, ca2: 17, exam: 52 },
  { id: 4, student_id: 2, subject: 'Mathematics', ca1: 11, ca2: 14, exam: 43 },
  { id: 5, student_id: 2, subject: 'English Language', ca1: 12, ca2: 15, exam: 46 },
  { id: 6, student_id: 3, subject: 'Mathematics', ca1: 13, ca2: 13, exam: 41 },
  { id: 7, student_id: 7, subject: 'Physics', ca1: 14, ca2: 17, exam: 51 },
  { id: 8, student_id: 7, subject: 'Chemistry', ca1: 12, ca2: 16, exam: 44 },
  { id: 9, student_id: 10, subject: 'Mathematics', ca1: 15, ca2: 18, exam: 55 },
  { id: 10, student_id: 10, subject: 'Biology', ca1: 14, ca2: 16, exam: 47 },
];

const gatewayConfigs = [
  {
    id: 1,
    tenant_id: 1,
    gateway: 'paystack',
    label: 'Paystack',
    enabled: true,
    is_live: false,
    public_key: 'pk_test_educore_greenfield_01',
    secret_key: 'sk_test_educore_greenfield_secret',
    webhook_secret: 'sk_test_educore_greenfield_secret',
    contract_code: null,
  },
  {
    id: 2,
    tenant_id: 1,
    gateway: 'flutterwave',
    label: 'Flutterwave',
    enabled: true,
    is_live: false,
    public_key: 'FLWPUBK_TEST-EDUCORE-01',
    secret_key: 'FLWSECK_TEST-EDUCORE-SECRET',
    webhook_secret: 'flw_verif_hash_greenfield_01',
    contract_code: null,
  },
  {
    id: 3,
    tenant_id: 1,
    gateway: 'monnify',
    label: 'Monnify',
    enabled: true,
    is_live: false,
    public_key: 'MK_TEST_EDUCORE_01',
    secret_key: 'monnify_secret_greenfield_01',
    webhook_secret: 'monnify_secret_greenfield_01',
    contract_code: '6590123456',
  },
];

const bankSubaccounts = [
  {
    id: 1,
    tenant_id: 1,
    purpose_name: 'Tuition & Academic Fees',
    bank_name: 'Zenith Bank',
    account_number: '1014829301',
    account_name: 'Greenfield Academy Tuition',
    gateway: 'paystack',
    gateway_subaccount_code: 'ACCT_gfa_tuition_01',
    is_default: true,
  },
  {
    id: 2,
    tenant_id: 1,
    purpose_name: 'ICT & Science Lab Levy',
    bank_name: 'Guaranty Trust Bank',
    account_number: '0248910342',
    account_name: 'Greenfield Academy Development',
    gateway: 'paystack',
    gateway_subaccount_code: 'ACCT_gfa_lab_02',
    is_default: false,
  },
];

const feeCategories = [
  { id: 1, tenant_id: 1, name: 'Tuition Fee', subaccount_id: 1 },
  { id: 2, tenant_id: 1, name: 'ICT & Science Lab Levy', subaccount_id: 2 },
  { id: 3, tenant_id: 1, name: 'Exam & Stationery', subaccount_id: 1 },
];

const invoices = [
  { id: 1, tenant_id: 1, ref: 'INV-2025-1001', student_id: 1, term: '1st Term 2025/2026', total_amount: 145000, amount_paid: 145000, status: 'paid', due_date: '2025-10-15', paid_at: '2025-09-18T10:15:00Z' },
  { id: 2, tenant_id: 1, ref: 'INV-2025-1002', student_id: 2, term: '1st Term 2025/2026', total_amount: 145000, amount_paid: 90000, status: 'partially_paid', due_date: '2025-10-15', paid_at: null },
  { id: 3, tenant_id: 1, ref: 'INV-2025-1003', student_id: 3, term: '1st Term 2025/2026', total_amount: 145000, amount_paid: 0, status: 'unpaid', due_date: '2025-10-15', paid_at: null },
  { id: 4, tenant_id: 1, ref: 'INV-2025-1004', student_id: 4, term: '1st Term 2025/2026', total_amount: 150000, amount_paid: 150000, status: 'paid', due_date: '2025-10-15', paid_at: '2025-09-20T09:10:00Z' },
  { id: 5, tenant_id: 1, ref: 'INV-2025-1005', student_id: 5, term: '1st Term 2025/2026', total_amount: 150000, amount_paid: 100000, status: 'partially_paid', due_date: '2025-10-15', paid_at: null },
  { id: 6, tenant_id: 1, ref: 'INV-2025-1006', student_id: 7, term: '1st Term 2025/2026', total_amount: 185000, amount_paid: 185000, status: 'paid', due_date: '2025-10-15', paid_at: '2025-09-22T14:20:00Z' },
  { id: 7, tenant_id: 1, ref: 'INV-2025-1007', student_id: 8, term: '1st Term 2025/2026', total_amount: 185000, amount_paid: 75000, status: 'partially_paid', due_date: '2025-10-15', paid_at: null },
  { id: 8, tenant_id: 1, ref: 'INV-2025-1008', student_id: 10, term: '1st Term 2025/2026', total_amount: 195000, amount_paid: 195000, status: 'paid', due_date: '2025-10-15', paid_at: '2025-09-25T11:45:00Z' },
];

export function buildDefaultInvoiceStructure(inv) {
  const total = Number(inv.total_amount || 0);
  const labShare = Math.min(25000, Math.round(total * 0.17));
  const examShare = Math.min(10000, Math.round(total * 0.07));
  const tuitionShare = Math.max(0, total - labShare - examShare);

  if (!Array.isArray(inv.items) || inv.items.length === 0) {
    inv.items = [
      { id: 1, category_id: 1, category_name: 'Tuition Fee', subaccount_id: 1, amount: tuitionShare },
      { id: 2, category_id: 2, category_name: 'ICT & Science Lab Levy', subaccount_id: 2, amount: labShare },
      { id: 3, category_id: 3, category_name: 'Exam & Stationery', subaccount_id: 1, amount: examShare },
    ];
  }

  if (!Array.isArray(inv.installments) || inv.installments.length === 0) {
    const firstAmt = Math.round(total * 0.6);
    const secondAmt = Math.max(0, total - firstAmt);
    const paid = Number(inv.amount_paid || 0);
    const firstPaid = Math.min(firstAmt, paid);
    const secondPaid = Math.min(secondAmt, Math.max(0, paid - firstPaid));
    inv.installments = [
      {
        id: 1,
        label: '1st Installment (60%)',
        due_date: '2025-09-30',
        amount: firstAmt,
        amount_paid: firstPaid,
        status: firstPaid >= firstAmt ? 'paid' : firstPaid > 0 ? 'partial' : 'pending',
      },
      {
        id: 2,
        label: '2nd Installment (40%)',
        due_date: inv.due_date || '2025-10-15',
        amount: secondAmt,
        amount_paid: secondPaid,
        status: secondPaid >= secondAmt ? 'paid' : secondPaid > 0 ? 'partial' : 'pending',
      },
    ];
  }
  return inv;
}

invoices.forEach(buildDefaultInvoiceStructure);

const onlinePaymentLogs = [
  {
    id: 1,
    tenant_id: 1,
    invoice_id: 1,
    reference: 'EC-FEE-1001-PS',
    gateway: 'paystack',
    amount: 145000,
    currency: 'NGN',
    status: 'success',
    provider_confirmed: true,
    payer_name: 'Ibrahim Danjuma',
    payer_phone: '08031112233',
    subaccount_splits: [
      { subaccount_id: 1, gateway_subaccount_code: 'ACCT_gfa_tuition_01', purpose_name: 'Tuition & Academic Fees', amount: 120000 },
      { subaccount_id: 2, gateway_subaccount_code: 'ACCT_gfa_lab_02', purpose_name: 'ICT & Science Lab Levy', amount: 25000 },
    ],
    verified_at: '2025-09-18T10:15:00Z',
    created_at: '2025-09-18T10:12:00Z',
  },
  {
    id: 2,
    tenant_id: 1,
    invoice_id: 2,
    reference: 'EC-FEE-1002-PEND',
    gateway: 'monnify',
    amount: 55000,
    currency: 'NGN',
    status: 'pending',
    provider_confirmed: true, // Ready for background reconciler simulation or verification
    payer_name: 'Ngozi Nwosu',
    payer_phone: '08032223344',
    subaccount_splits: [
      { subaccount_id: 1, gateway_subaccount_code: 'ACCT_gfa_tuition_01', purpose_name: 'Tuition & Academic Fees', amount: 45517 },
      { subaccount_id: 2, gateway_subaccount_code: 'ACCT_gfa_lab_02', purpose_name: 'ICT & Science Lab Levy', amount: 9483 },
    ],
    verified_at: null,
    created_at: new Date(Date.now() - 1000 * 60 * 12).toISOString(),
  },
];

const paymentTransactions = [
  {
    id: 1,
    tenant_id: 1,
    invoice_id: 1,
    student_id: 1,
    reference: 'EC-FEE-1001-PS',
    gateway: 'paystack',
    channel: 'card',
    amount: 145000,
    paid_by_name: 'Ibrahim Danjuma',
    paid_by_phone: '08031112233',
    split_breakdown: [
      { subaccount_id: 1, gateway_subaccount_code: 'ACCT_gfa_tuition_01', purpose_name: 'Tuition & Academic Fees', amount: 120000 },
      { subaccount_id: 2, gateway_subaccount_code: 'ACCT_gfa_lab_02', purpose_name: 'ICT & Science Lab Levy', amount: 25000 },
    ],
    idempotency_key: 'seed-tx-1',
    paid_at: '2025-09-18T10:15:00Z',
    created_at: '2025-09-18T10:15:00Z',
  },
  {
    id: 2,
    tenant_id: 1,
    invoice_id: 2,
    student_id: 2,
    reference: 'EC-CASH-1002-01',
    gateway: 'cash',
    channel: 'bursar_desk',
    amount: 90000,
    paid_by_name: 'Ngozi Nwosu',
    paid_by_phone: '08032223344',
    split_breakdown: [
      { subaccount_id: 1, gateway_subaccount_code: 'ACCT_gfa_tuition_01', purpose_name: 'Tuition & Academic Fees', amount: 74483 },
      { subaccount_id: 2, gateway_subaccount_code: 'ACCT_gfa_lab_02', purpose_name: 'ICT & Science Lab Levy', amount: 15517 },
    ],
    idempotency_key: 'seed-tx-2',
    paid_at: '2025-09-19T12:00:00Z',
    created_at: '2025-09-19T12:00:00Z',
  },
];

// ── Tenant Subscription & Platform Billing Store ─────────────────────────
const subscriptionGateways = {
  paystack: { key: 'paystack', label: 'Paystack', enabled: true, secret_key: 'sk_test_platform_paystack' },
  monnify: { key: 'monnify', label: 'Monnify', enabled: true, secret_key: 'monnify_platform_secret', contract_code: '9910002211' },
  flutterwave: { key: 'flutterwave', label: 'Flutterwave', enabled: true, secret_key: 'flw_platform_verif_hash' },
  bank_transfer: {
    key: 'bank_transfer',
    label: 'Bank Transfer (Manual Confirmation)',
    enabled: true,
    bank_name: 'Zenith Bank Plc',
    account_name: 'EduCoreNG Technologies Ltd',
    account_number: '1220948172',
  },
};

const platformInvoices = [
  {
    id: 1,
    tenant_id: 1,
    invoice_number: 'SUB-2025-0001',
    operation: 'renewal',
    billing_cycle: 'annual',
    student_count: 500,
    amount_minor: 45000000,
    amount_ngn: 450000,
    currency: 'NGN',
    purchase_key: 'seed-sub-inv-1',
    terms_hash: 'v1-500-annual',
    status: 'paid',
    due_date: '2025-09-15',
    paid_at: '2025-09-12T10:00:00Z',
    created_at: '2025-09-10T09:00:00Z',
  },
  {
    id: 2,
    tenant_id: 2,
    invoice_number: 'SUB-2025-0002',
    operation: 'renewal',
    billing_cycle: 'termly',
    student_count: 850,
    amount_minor: 25500000,
    amount_ngn: 255000,
    currency: 'NGN',
    purchase_key: 'seed-sub-inv-2',
    terms_hash: 'v1-850-termly',
    status: 'paid',
    due_date: '2025-09-18',
    paid_at: '2025-09-14T15:30:00Z',
    created_at: '2025-09-12T11:00:00Z',
  },
];

const subscriptionPeriods = [
  {
    id: 1,
    tenant_id: 1,
    invoice_id: 1,
    starts_at: '2026-07-31',
    ends_at: '2027-07-31',
    capacity: 500,
    status: 'active',
  },
  {
    id: 2,
    tenant_id: 2,
    invoice_id: 2,
    starts_at: '2027-01-08',
    ends_at: '2027-04-30',
    capacity: 850,
    status: 'active',
  },
];

const subscriptionPaymentAttempts = [
  {
    id: 1,
    tenant_id: 1,
    invoice_id: 1,
    reference: 'EC-SUB-2025-0001',
    provider_transaction_id: 'PS_SUB_991001',
    gateway: 'paystack',
    amount_minor: 45000000,
    amount_ngn: 450000,
    currency: 'NGN',
    status: 'applied',
    transfer_reference: null,
    provider_confirmed: true,
    verified_at: '2025-09-12T10:00:00Z',
    applied_at: '2025-09-12T10:00:00Z',
    created_at: '2025-09-12T09:58:00Z',
  },
  {
    id: 2,
    tenant_id: 2,
    invoice_id: 2,
    reference: 'EC-SUB-2025-0002',
    provider_transaction_id: 'MNFY_SUB_882001',
    gateway: 'monnify',
    amount_minor: 25500000,
    amount_ngn: 255000,
    currency: 'NGN',
    status: 'applied',
    transfer_reference: null,
    provider_confirmed: true,
    verified_at: '2025-09-14T15:30:00Z',
    applied_at: '2025-09-14T15:30:00Z',
    created_at: '2025-09-14T15:27:00Z',
  },
];

const platformPayments = [
  {
    id: 1,
    tenant_id: 1,
    invoice_id: 1,
    attempt_id: 1,
    reference: 'EC-SUB-2025-0001',
    gateway: 'paystack',
    amount_minor: 45000000,
    amount_ngn: 450000,
    status: 'confirmed',
    confirmed_by: 'paystack_webhook',
    paid_at: '2025-09-12T10:00:00Z',
  },
  {
    id: 2,
    tenant_id: 2,
    invoice_id: 2,
    attempt_id: 2,
    reference: 'EC-SUB-2025-0002',
    gateway: 'monnify',
    amount_minor: 25500000,
    amount_ngn: 255000,
    status: 'confirmed',
    confirmed_by: 'monnify_webhook',
    paid_at: '2025-09-14T15:30:00Z',
  },
];

const subscriptionOutbox = [];

const agentReferrals = [
  {
    id: 1,
    agent_id: 8,
    tenant_id: 2,
    invoice_id: 2,
    school_name: 'Victoria Island Model College',
    commission_ngn: 38500,
    status: 'paid',
    created_at: '2025-09-14T15:30:05Z',
  },
  {
    id: 2,
    agent_id: 8,
    tenant_id: 1,
    invoice_id: 1,
    school_name: 'Greenfield Academy',
    commission_ngn: 24000,
    status: 'paid',
    created_at: '2025-09-12T10:00:05Z',
  },
];

const admissions = [
  { id: 1, ref: 'ADM-2025-041', applicant_name: 'Kemi Adeola', target_class: 'JSS 1', guardian_name: 'Mr. Femi Adeola', phone: '08051234567', email: 'femi.adeola@example.ng', application_date: '2025-09-02', status: 'pending', fee_status: 'paid' },
  { id: 2, ref: 'ADM-2025-042', applicant_name: 'Umar Farouk', target_class: 'SSS 1', guardian_name: 'Hajiya Amina Farouk', phone: '08052345678', email: 'amina.farouk@example.ng', application_date: '2025-09-04', status: 'shortlisted', fee_status: 'paid' },
  { id: 3, ref: 'ADM-2025-043', applicant_name: 'Nadia Osei', target_class: 'JSS 2', guardian_name: 'Dr. Kwame Osei', phone: '08053456789', email: 'kwame.osei@example.ng', application_date: '2025-09-05', status: 'admitted', fee_status: 'paid' },
  { id: 4, ref: 'ADM-2025-044', applicant_name: 'Victor Ibe', target_class: 'SSS 1', guardian_name: 'Mrs. Ada Ibe', phone: '08054567890', email: 'ada.ibe@example.ng', application_date: '2025-09-07', status: 'pending', fee_status: 'awaiting_verification' },
];

const timetable = [
  { day: 'Monday', period: '08:00 – 08:45', class_name: 'JSS 1 A', subject: 'Mathematics', teacher: 'Amina Bello', room: 'Block A · 101' },
  { day: 'Monday', period: '08:45 – 09:30', class_name: 'JSS 1 A', subject: 'English Language', teacher: 'Grace Ojo', room: 'Block A · 101' },
  { day: 'Monday', period: '10:00 – 10:45', class_name: 'SSS 1 Science', subject: 'Physics', teacher: 'Dr. Musa Tanko', room: 'Science Lab 1' },
  { day: 'Tuesday', period: '08:00 – 08:45', class_name: 'JSS 1 A', subject: 'Basic Science', teacher: 'Emmanuel Eze', room: 'Lab 2' },
  { day: 'Tuesday', period: '09:30 – 10:15', class_name: 'JSS 2 A', subject: 'Computer Studies', teacher: 'Yusuf Ali', room: 'CBT Hall' },
  { day: 'Wednesday', period: '08:00 – 08:45', class_name: 'SSS 3 Science', subject: 'Mathematics', teacher: 'Amina Bello', room: 'Block C · 302' },
  { day: 'Wednesday', period: '11:00 – 11:45', class_name: 'JSS 1 B', subject: 'Civic Education', teacher: 'Halima Bello', room: 'Block A · 102' },
  { day: 'Thursday', period: '08:45 – 09:30', class_name: 'SSS 1 Science', subject: 'Chemistry', teacher: 'Nkechi Obi', room: 'Chem Lab' },
  { day: 'Friday', period: '08:00 – 08:45', class_name: 'JSS 1 A', subject: 'Computer Studies', teacher: 'Yusuf Ali', room: 'CBT Hall' },
];

const announcements = [
  { id: 1, title: '1st Term Mid-Term Break Notice', body: 'Mid-term break runs from Thursday 23rd October to Friday 24th October 2025. Classes resume promptly on Monday 27th October.', audience: 'All Parents & Staff', author: 'School Administrator', date: '2025-10-12' },
  { id: 2, title: 'CA 1 Score Entry Deadline', body: 'All subject teachers should finalize First Continuous Assessment scores in the Scorebook before Friday 5:00 PM.', audience: 'Academic Staff', author: 'Vice Principal (Academics)', date: '2025-10-09' },
  { id: 3, title: 'CBT Mock Examination Schedule', body: 'SSS 3 Science, Arts, and Commercial arms will complete local-network CBT rehearsals in the ICT Lab next week.', audience: 'SSS 3 Students & Parents', author: 'ICT Coordinator', date: '2025-10-05' },
];

const inquiries = [];

const notifications = [
  {
    id: 1,
    title: '1st Term Mid-Term Break Notice',
    body: 'Mid-term break runs from Thursday 23rd October to Friday 24th October 2025.',
    channel: 'notices',
    target_tab: 'inbox',
    roles: ['all'],
    read: false,
    created_at: new Date().toISOString(),
  },
  {
    id: 2,
    title: 'CA 1 Score Entry Reminder',
    body: 'Please finalize First Continuous Assessment scores before Friday 5:00 PM.',
    channel: 'scores',
    target_tab: 'scores',
    roles: ['staff', 'super_admin'],
    read: false,
    created_at: new Date().toISOString(),
  },
  {
    id: 3,
    title: 'Fee Collection Summary Ready',
    body: 'Termly collection progress has been updated on your dashboard.',
    channel: 'fees',
    target_tab: 'payments',
    roles: ['staff', 'parent', 'super_admin'],
    read: false,
    created_at: new Date().toISOString(),
  },
  {
    id: 4,
    title: 'Referral Payout Approved',
    body: 'Commission payout for Victoria Island Model College has been credited.',
    channel: 'agent_activity',
    target_tab: 'earnings',
    roles: ['agent', 'super_admin'],
    read: false,
    created_at: new Date().toISOString(),
  },
  {
    id: 5,
    title: 'New message from Onboarding Desk',
    body: 'Your referral code EDU-TB42 has been linked to Crescent Heights School.',
    channel: 'agent_chat',
    target_tab: 'chat',
    roles: ['agent', 'super_admin'],
    read: false,
    created_at: new Date().toISOString(),
  },
];

const chatThreads = [
  {
    id: 1,
    title: 'Partner Onboarding Desk',
    subtitle: 'Direct support with EduCoreNG Operations',
    roles: ['agent', 'super_admin'],
    created_by: 7,
    created_at: new Date(Date.now() - 3600 * 1000 * 5).toISOString(),
    updated_at: new Date(Date.now() - 3600 * 1000 * 1).toISOString(),
  },
  {
    id: 2,
    title: 'Victoria Island Model College',
    subtitle: 'Referral follow-up & termly payout confirmation',
    roles: ['agent', 'super_admin'],
    created_by: 8,
    created_at: new Date(Date.now() - 3600 * 1000 * 24).toISOString(),
    updated_at: new Date(Date.now() - 3600 * 1000 * 6).toISOString(),
  },
];

const chatMessages = [
  {
    id: 1,
    thread_id: 1,
    sender_id: 7,
    sender_name: 'Platform Administrator',
    sender_role: 'super_admin',
    body: 'Welcome to the Partner Support channel. Let us know if any referred school needs onboarding assistance.',
    created_at: new Date(Date.now() - 3600 * 1000 * 5).toISOString(),
    read_by: [7],
  },
  {
    id: 2,
    thread_id: 1,
    sender_id: 7,
    sender_name: 'Platform Administrator',
    sender_role: 'super_admin',
    body: 'Your referral code EDU-TB42 has been linked to Crescent Heights School.',
    created_at: new Date(Date.now() - 3600 * 1000 * 1).toISOString(),
    read_by: [7],
  },
  {
    id: 3,
    thread_id: 2,
    sender_id: 8,
    sender_name: 'Tunde Bakare',
    sender_role: 'agent',
    body: 'Confirming that Victoria Island Model College completed first term onboarding.',
    created_at: new Date(Date.now() - 3600 * 1000 * 8).toISOString(),
    read_by: [8, 7],
  },
  {
    id: 4,
    thread_id: 2,
    sender_id: 7,
    sender_name: 'Platform Administrator',
    sender_role: 'super_admin',
    body: 'Confirmed — commission TXN-901 (₦38,500) has been marked paid.',
    created_at: new Date(Date.now() - 3600 * 1000 * 6).toISOString(),
    read_by: [7, 8],
  },
];

const deviceTokens = new Map();

export const db = {
  users: seedUsers,
  tenants,
  classLevels,
  subjects,
  students,
  attendanceRecords,
  scores,
  gatewayConfigs,
  bankSubaccounts,
  feeCategories,
  invoices,
  onlinePaymentLogs,
  paymentTransactions,
  subscriptionGateways,
  platformInvoices,
  subscriptionPeriods,
  subscriptionPaymentAttempts,
  platformPayments,
  subscriptionOutbox,
  agentReferrals,
  idempotencyKeys: new Map(),
  admissions,
  timetable,
  announcements,
  inquiries,
  notifications,
  chatThreads,
  chatMessages,
  deviceTokens,
  sessions: new Map(),
  nextIds: {
    student: students.length + 1,
    score: scores.length + 1,
    invoice: invoices.length + 1,
    subaccount: bankSubaccounts.length + 1,
    onlineLog: onlinePaymentLogs.length + 1,
    paymentTx: paymentTransactions.length + 1,
    platformInvoice: platformInvoices.length + 1,
    subscriptionPeriod: subscriptionPeriods.length + 1,
    subscriptionAttempt: subscriptionPaymentAttempts.length + 1,
    platformPayment: platformPayments.length + 1,
    outbox: 1,
    referral: agentReferrals.length + 1,
    admission: admissions.length + 1,
    announcement: announcements.length + 1,
    notification: notifications.length + 1,
    chatThread: chatThreads.length + 1,
    chatMessage: chatMessages.length + 1,
    inquiry: 1,
  },
  academicSessions: [...ACADEMIC_SESSIONS],
  academicTerms: [...ACADEMIC_TERMS],
  todayIso,
  buildDefaultInvoiceStructure,
  getTenantForUser(user) {
    if (user?.tenant_id) {
      const match = this.tenants.find((t) => t.id === Number(user.tenant_id));
      if (match) return match;
    }
    return this.tenants[0];
  },
  setActiveAcademicPeriod(tenantId, { session, term } = {}) {
    const tenant = this.tenants.find((t) => t.id === Number(tenantId)) || this.tenants[0];
    if (session !== undefined && String(session).trim() !== '') {
      const normalizedSession = normalizeAcademicSession(session, '');
      if (!normalizedSession) {
        throw new Error('Invalid academic session format. Use YYYY/YYYY (for example 2025/2026).');
      }
      tenant.current_session = normalizedSession;
      if (!this.academicSessions.includes(normalizedSession)) {
        this.academicSessions.push(normalizedSession);
        this.academicSessions.sort();
      }
    }
    if (term !== undefined && String(term).trim() !== '') {
      const normalizedTerm = normalizeAcademicTerm(term, '');
      if (!normalizedTerm) {
        throw new Error('Invalid academic term. Choose 1st Term, 2nd Term, or 3rd Term.');
      }
      tenant.current_term = normalizedTerm;
    }
    return tenant;
  },
  pushNotification({ title, body, channel = 'notices', target_tab = 'inbox', roles = ['all'] }) {
    const item = {
      id: this.nextIds.notification++,
      title: String(title || '').slice(0, 120),
      body: String(body || '').slice(0, 400),
      channel,
      target_tab,
      roles,
      read: false,
      created_at: new Date().toISOString(),
    };
    this.notifications.unshift(item);
    return item;
  },
  getAllClassArms() {
    const arms = [];
    for (const level of this.classLevels) {
      for (const arm of level.arms) {
        arms.push(`${level.name} ${arm}`);
      }
    }
    return arms;
  },
  getDashboardStats() {
    const activeStudents = this.students.filter((s) => s.status === 'active').length;
    const totalInvoiced = this.invoices.reduce((sum, inv) => sum + inv.total_amount, 0);
    const totalCollected = this.invoices.reduce((sum, inv) => sum + inv.amount_paid, 0);
    const totalOutstanding = Math.max(0, totalInvoiced - totalCollected);
    const collectionRate = totalInvoiced > 0 ? Math.round((totalCollected / totalInvoiced) * 1000) / 10 : 0;

    const today = todayIso();
    let presentToday = 0;
    let lateToday = 0;
    let absentToday = 0;
    const defaultSession = new Date().getHours() < 12 ? 'morning' : 'afternoon';
    for (const st of this.students) {
      const mark =
        this.attendanceRecords.get(`${today}:${defaultSession}:${st.id}`) ||
        this.attendanceRecords.get(`${today}:morning:${st.id}`) ||
        this.attendanceRecords.get(`${today}:afternoon:${st.id}`) ||
        'unmarked';
      if (mark === 'present') presentToday++;
      else if (mark === 'absent') absentToday++;
    }
    const markedTotal = presentToday + absentToday;
    const attendanceRate = markedTotal > 0 ? Math.round((presentToday / markedTotal) * 1000) / 10 : 0;

    return {
      activeStudents,
      totalStaff: 42,
      totalClasses: this.getAllClassArms().length,
      totalInvoiced,
      totalCollected,
      totalOutstanding,
      collectionRate,
      presentToday,
      lateToday,
      absentToday,
      attendanceRate,
      pendingAdmissions: this.admissions.filter((a) => a.status === 'pending').length,
      shortlistedAdmissions: this.admissions.filter((a) => a.status === 'shortlisted').length,
      admittedCount: this.admissions.filter((a) => a.status === 'admitted').length,
      pendingOnlineLogs: this.onlinePaymentLogs.filter((l) => l.status === 'pending').length,
      confirmedPlatformRevenue: this.platformPayments
        .filter((p) => p.status === 'confirmed')
        .reduce((sum, p) => sum + Number(p.amount_ngn || 0), 0),
    };
  },
};
