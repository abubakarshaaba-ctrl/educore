import bcrypt from 'bcryptjs';

/**
 * In-memory data store replacing Laravel Eloquent / MySQL.
 * Seeded from educore/database/seeders/DemoTenantSeeder.php:
 * - Tenant: Greenfield Academy (Abuja, FCT)
 * - Session: 2025/2026 (1st Term active)
 * - Classes: JSS 1–3 & SSS 1–3 with arms
 * - Grading: Nigerian WAEC scale (A1–F9)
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
      { key: 'announcements', title: 'Send Broadcast', href: '/announcements', desc: 'Publish announcements across schools' },
      { key: 'admissions', title: 'Admissions Queue', href: '/admissions', desc: 'Review incoming onboarding requests' },
      { key: 'tools', title: 'School Tools', href: '/tools', desc: 'Open planning and reconciliation calculators' },
    ],
  },
  admin: {
    label: 'School Administrator',
    homeEmphasis: 'School pulse',
    quickActions: [
      { key: 'attendance', title: 'Student Attendance', href: '/attendance', desc: 'Record today’s class roll call' },
      { key: 'scores', title: 'Enter Scores', href: '/scores', desc: 'Record CA and exam scores with WAEC grading' },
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
      { key: 'students', title: 'Student Ledger', href: '/students', desc: 'Check enrollment and fee standing' },
      { key: 'tools', title: 'Fee Calculators', href: '/tools', desc: 'Run fee reconciliation and collection checks' },
      { key: 'announcements', title: 'Notices', href: '/announcements', desc: 'Send fee reminders and announcements' },
    ],
  },
  admission_officer: {
    label: 'Admission Officer',
    homeEmphasis: 'Admissions pipeline',
    quickActions: [
      { key: 'admissions', title: 'Review Applications', href: '/admissions', desc: 'Shortlist, admit, or defer applicants' },
      { key: 'students', title: 'Enrolled Students', href: '/students', desc: 'Confirm class arm placements' },
      { key: 'tools', title: 'Capacity Planner', href: '/tools#admission-capacity', desc: 'Estimate available seats per class' },
      { key: 'announcements', title: 'Messages', href: '/announcements', desc: 'View institutional updates' },
    ],
  },
  parent: {
    label: 'Parent / Guardian',
    homeEmphasis: 'Family overview',
    quickActions: [
      { key: 'scores', title: 'Child Results', href: '/scores', desc: 'View term scores and WAEC grades' },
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
      { key: 'announcements', title: 'Notices', href: '/announcements', desc: 'Latest school announcements' },
      { key: 'tools', title: 'Score Calculator', href: '/tools#weighted-score', desc: 'Estimate weighted exam totals' },
    ],
  },
  agent: {
    label: 'Referral Agent',
    homeEmphasis: 'Partner earnings',
    quickActions: [
      { key: 'referrals', title: 'My Referrals', href: '/app#referrals', desc: 'Track referred schools and onboarding status' },
      { key: 'earnings', title: 'Commissions', href: '/app#earnings', desc: 'Review available and pending payouts' },
      { key: 'announcements', title: 'Messages', href: '/app#inbox', desc: 'Updates from school onboarding teams' },
      { key: 'tools', title: 'Pricing Estimator', href: '/tools', desc: 'Calculate school termly subscription value' },
    ],
  },
};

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
  [`${todayIso()}:1`, 'present'],
  [`${todayIso()}:2`, 'present'],
  [`${todayIso()}:3`, 'present'],
  [`${todayIso()}:4`, 'late'],
  [`${todayIso()}:5`, 'present'],
  [`${todayIso()}:6`, 'present'],
  [`${todayIso()}:7`, 'present'],
  [`${todayIso()}:8`, 'absent'],
  [`${todayIso()}:9`, 'present'],
  [`${todayIso()}:10`, 'present'],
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

const invoices = [
  { id: 1, ref: 'INV-2025-1001', student_id: 1, term: '1st Term 2025/2026', total_amount: 145000, amount_paid: 145000, status: 'paid', due_date: '2025-10-15' },
  { id: 2, ref: 'INV-2025-1002', student_id: 2, term: '1st Term 2025/2026', total_amount: 145000, amount_paid: 90000, status: 'partially_paid', due_date: '2025-10-15' },
  { id: 3, ref: 'INV-2025-1003', student_id: 3, term: '1st Term 2025/2026', total_amount: 145000, amount_paid: 0, status: 'unpaid', due_date: '2025-10-15' },
  { id: 4, ref: 'INV-2025-1004', student_id: 4, term: '1st Term 2025/2026', total_amount: 150000, amount_paid: 150000, status: 'paid', due_date: '2025-10-15' },
  { id: 5, ref: 'INV-2025-1005', student_id: 5, term: '1st Term 2025/2026', total_amount: 150000, amount_paid: 100000, status: 'partially_paid', due_date: '2025-10-15' },
  { id: 6, ref: 'INV-2025-1006', student_id: 7, term: '1st Term 2025/2026', total_amount: 185000, amount_paid: 185000, status: 'paid', due_date: '2025-10-15' },
  { id: 7, ref: 'INV-2025-1007', student_id: 8, term: '1st Term 2025/2026', total_amount: 185000, amount_paid: 75000, status: 'partially_paid', due_date: '2025-10-15' },
  { id: 8, ref: 'INV-2025-1008', student_id: 10, term: '1st Term 2025/2026', total_amount: 195000, amount_paid: 195000, status: 'paid', due_date: '2025-10-15' },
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
  invoices,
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
    admission: admissions.length + 1,
    announcement: announcements.length + 1,
    notification: notifications.length + 1,
    chatThread: chatThreads.length + 1,
    chatMessage: chatMessages.length + 1,
    inquiry: 1,
  },
  todayIso,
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
    for (const st of this.students) {
      const mark = this.attendanceRecords.get(`${today}:${st.id}`) || 'unmarked';
      if (mark === 'present') presentToday++;
      else if (mark === 'late') lateToday++;
      else if (mark === 'absent') absentToday++;
    }
    const markedTotal = presentToday + lateToday + absentToday;
    const attendanceRate = markedTotal > 0 ? Math.round(((presentToday + lateToday) / markedTotal) * 1000) / 10 : 0;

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
    };
  },
};
