(() => {
  'use strict';

  const SCREENS = [
    {
      id: 'login',
      title: 'Login screen',
      role: 'All accounts',
      bottomNav: null,
      description: 'Clean entry surface on Cloud White with role selector, restrained brand wordmark, 48dp outlined fields, and optional biometric prompt.',
      highlights: [
        'Unified Midnight Navy primary action button',
        'No heavy dark header banners or nested cards',
        'Single-tap role preview for Staff, Parent, Agent, Admin',
        'Password visibility toggle and recovery link',
      ],
    },
    {
      id: 'staff',
      title: 'Staff dashboard',
      role: 'Staff portal',
      bottomNav: ['Home', 'Classes', 'Attend', 'Inbox', 'Me'],
      description: 'Balanced morning pulse card with attendance rate, class count, live clock-in/out card, Soft Blue quick actions, and digital staff ID sheet.',
      highlights: [
        'Termly summary card uses restrained Midnight Navy',
        'Interactive clock-in and clock-out toggle',
        '48dp Soft Blue quick action tiles',
        'Digital staff ID card accessible from top or profile',
      ],
    },
    {
      id: 'parent',
      title: 'Parent dashboard',
      role: 'Parent portal',
      bottomNav: ['Home', 'Children', 'Payments', 'Inbox', 'Profile'],
      description: 'Child profile switcher with school portraits, calm fee balance summary with Pay button, radial attendance ring, and WAEC-aligned subject grades.',
      highlights: [
        'Switch between Aisha (JSS 2A) and Yusuf (Primary 5B)',
        '20sp Medium 500 financial figures in Soft Red or Emerald',
        'SVG attendance progress ring with tabular percentages',
        'Latest grades, events, and school notices',
      ],
    },
    {
      id: 'agent',
      title: 'Agent dashboard',
      role: 'Agent portal',
      bottomNav: ['Home', 'Referrals', 'Earnings', 'Messages', 'Profile'],
      description: 'Fintech-inspired earnings summary with available and pending commissions, referral performance chart, copyable link, and transaction ledger.',
      highlights: [
        'Available vs. pending commissions cleanly separated',
        'Interactive monthly referral bar chart',
        'One-tap referral link copy with toast confirmation',
        'Existing agent notification architecture preserved',
      ],
    },
    {
      id: 'admin',
      title: 'Super Admin dashboard',
      role: 'Platform overview',
      bottomNav: ['Overview', 'Schools', 'Analytics', 'Messages', 'More'],
      description: 'Executive overview with compact 2×2 KPI strip, revenue & subscription chart, registered schools list, website conversion funnel, and activity feed.',
      highlights: [
        'Compact 20sp Medium 500 metrics — zero oversized numbers',
        'Termly revenue trend chart with hover tooltips',
        'Visitor-to-active-school conversion funnel',
        'Cross-school activity log without noisy badges',
      ],
    },
    {
      id: 'messaging',
      title: 'Messaging interface',
      role: 'Shared inbox',
      bottomNav: ['Home', 'Classes', 'Attend', 'Inbox', 'Me'],
      description: 'Unified inbox for school, parent, and agent conversations with clean thread switching, readable bubbles, timestamps, and live message composer.',
      highlights: [
        'Switch between Parent, Bursar, and Agent threads',
        'Send a test reply live inside the mockup',
        'Soft hairline borders instead of heavy shadows',
        'Read receipts and unboxed timestamps',
      ],
    },
    {
      id: 'profile',
      title: 'Profile and settings',
      role: 'All accounts',
      bottomNav: ['Home', 'Classes', 'Attend', 'Inbox', 'Me'],
      description: 'Calm account screen featuring portrait header, digital staff ID shortcut, working Material 3 toggles for dark mode, biometrics, and notifications.',
      highlights: [
        'Live Light / Dark mode toggle synced across studio',
        'Consistent 48dp+ list rows with hairline dividers',
        'Biometric sign-in, push alerts, and offline sync controls',
        'Clear sign-out separation at the bottom',
      ],
    },
    {
      id: 'drawer',
      title: 'Navigation drawer',
      role: 'Slide-over overlay',
      bottomNav: null,
      description: 'Clean Material 3 side drawer with profile summary, logically grouped destinations, subtle active indicator, and Alpha37 preview footer.',
      highlights: [
        'Light elevated sheet instead of heavy solid navy slab',
        'Accessible from the menu icon on any dashboard screen',
        'Maximum clarity with single-line 44dp+ destinations',
        'Includes quick switch to Dark Mode and Settings',
      ],
    },
  ];

  const CHILDREN = {
    aisha: {
      name: 'Aisha Danjuma',
      className: 'JSS 2A',
      photo: '/images/alpha37/aisha.jpg',
      termBalance: '₦145,000',
      balanceState: 'due',
      balanceLabel: 'Due 15 Oct 2026 · 1st Term tuition',
      attendance: 96,
      presentDays: '48 of 50 school days',
      grades: [
        { subject: 'Mathematics', score: '86 / 100', grade: 'A1', ok: true },
        { subject: 'English Language', score: '78 / 100', grade: 'A1', ok: true },
        { subject: 'Basic Science', score: '72 / 100', grade: 'B2', ok: true },
        { subject: 'Civic Education', score: '68 / 100', grade: 'B3', ok: true },
      ],
      event: 'Mid-term open day · Fri, 23 Oct · 09:00',
      message: 'Mrs. Bello shared Mathematics revision notes.',
    },
    yusuf: {
      name: 'Yusuf Danjuma',
      className: 'Primary 5B',
      photo: '/images/alpha37/yusuf.jpg',
      termBalance: '₦0',
      balanceState: 'ok',
      balanceLabel: 'Cleared · Receipt #REC-8821',
      attendance: 98,
      presentDays: '49 of 50 school days',
      grades: [
        { subject: 'Numeracy', score: '91 / 100', grade: 'A1', ok: true },
        { subject: 'Literacy', score: '82 / 100', grade: 'A1', ok: true },
        { subject: 'Social Studies', score: '76 / 100', grade: 'A1', ok: true },
        { subject: 'Creative Arts', score: '84 / 100', grade: 'A1', ok: true },
      ],
      event: 'Inter-house sports rehearsal · Wed, 21 Oct · 10:30',
      message: 'Class teacher confirmed spelling bee participation.',
    },
  };

  const THREADS = {
    zainab: {
      label: 'Zainab Musa',
      role: 'Parent · JSS 2A',
      avatar: '/images/alpha37/zainab.jpg',
      messages: [
        { from: 'them', text: 'Good morning, Mr. Ibrahim. Will the Mathematics worksheet be collected on Wednesday?', time: '08:14' },
        { from: 'me', text: 'Good morning, Mrs. Musa. Yes, collection is during 2nd period on Wednesday.', time: '08:17' },
        { from: 'them', text: 'Thank you. Aisha is almost done revising chapter four.', time: '08:19' },
      ],
    },
    bursar: {
      label: 'Bursar Office',
      role: 'Finance Desk',
      avatar: '/images/alpha37/ibrahim.jpg',
      messages: [
        { from: 'them', text: 'Termly payroll review closes tomorrow at 4:00 PM.', time: '09:05' },
        { from: 'me', text: 'Noted, I will verify my class duty allowances today.', time: '09:12' },
      ],
    },
    support: {
      label: 'Agent Desk',
      role: 'Platform Support',
      avatar: '/images/alpha37/zainab.jpg',
      messages: [
        { from: 'them', text: 'Victoria Island Model College completed onboarding. Commission credited.', time: 'Yesterday' },
        { from: 'me', text: 'Confirmed, thank you for the quick verification.', time: 'Yesterday' },
      ],
    },
  };

  const state = {
    activeScreen: 'staff',
    viewMode: 'focus',
    theme: localStorage.getItem('educore-alpha37-theme') || 'light',
    skeleton: false,
    loginRole: 'Staff',
    clockedIn: true,
    clockTime: '07:48 AM',
    activeChild: 'aisha',
    activeThread: 'zainab',
    biometric: true,
    pushAlerts: true,
    offlineSync: true,
  };

  const root = document.documentElement;
  const studioWrap = document.getElementById('studioWrap');
  const focusPhone = document.getElementById('focusPhone');
  const galleryGrid = document.getElementById('galleryGrid');
  const screenList = document.getElementById('screenList');
  const specPanel = document.getElementById('specPanel');
  const themeBtn = document.getElementById('themeToggle');
  const skeletonBtn = document.getElementById('skeletonToggle');
  const viewBtns = document.querySelectorAll('[data-view]');

  // Clean outlined SVG icon set
  const ICONS = {
    menu: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><line x1="4" y1="7" x2="20" y2="7"/><line x1="4" y1="12" x2="20" y2="12"/><line x1="4" y1="17" x2="20" y2="17"/></svg>',
    bell: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/></svg>',
    home: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/></svg>',
    grid: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg>',
    check: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="m8.5 12 2.4 2.4 4.8-4.8"/></svg>',
    chat: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>',
    user: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="4"/><path d="M4 20c0-4 3.6-6 8-6s8 2 8 6"/></svg>',
    scores: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="3" width="16" height="18" rx="2"/><line x1="8" y1="8" x2="16" y2="8"/><line x1="8" y1="12" x2="16" y2="12"/><line x1="8" y1="16" x2="12" y2="16"/></svg>',
    clock: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>',
    wallet: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="6" width="18" height="13" rx="2"/><path d="M3 10h18"/><circle cx="16.5" cy="14" r="1"/></svg>',
    chart: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 20V10"/><path d="M10 20V4"/><path d="M16 20v-7"/><path d="M22 20H2"/></svg>',
    copy: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="12" height="12" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>',
    send: '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/></svg>',
    eye: '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M1 12s4-7 11-7 11 7 11 7-4 7-11 7S1 12 1 12z"/><circle cx="12" cy="12" r="3"/></svg>',
    finger: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"><path d="M12 11c0 3-1 6-3 8"/><path d="M8 8a4 4 0 0 1 8 0c0 4-1 8-3 11"/><path d="M5 11a7 7 0 0 1 14 0c0 2-.3 4-1 6"/></svg>',
    card: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="5" width="18" height="14" rx="2"/><circle cx="8.5" cy="12" r="2"/><line x1="13" y1="10" x2="18" y2="10"/><line x1="13" y1="14" x2="17" y2="14"/></svg>',
    school: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="m3 9 9-5 9 5-9 5-9-5z"/><path d="M7 11.5v5.5c0 1.4 2.2 2.5 5 2.5s5-1.1 5-2.5v-5.5"/></svg>',
    chevron: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"/></svg>',
    close: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>',
  };

  function statusBar() {
    return `
      <div class="status-bar">
        <span class="tnum">09:41</span>
        <div class="status-icons" aria-hidden="true">
          <svg width="14" height="10" viewBox="0 0 14 10" fill="currentColor"><rect x="0" y="6" width="2.2" height="4" rx=".5"/><rect x="3.8" y="4" width="2.2" height="6" rx=".5"/><rect x="7.6" y="2" width="2.2" height="8" rx=".5"/><rect x="11.4" y="0" width="2.2" height="10" rx=".5"/></svg>
          <svg width="18" height="10" viewBox="0 0 18 10" fill="none" stroke="currentColor" stroke-width="1.1"><rect x=".7" y="1" width="14" height="8" rx="2"/><rect x="2.2" y="2.5" width="9.5" height="5" rx="1" fill="currentColor" stroke="none"/><path d="M16 3.5v3" stroke-linecap="round"/></svg>
        </div>
      </div>
    `;
  }

  function topBar(avatar = '/images/alpha37/ibrahim.jpg', showNotif = true, titleHtml = 'Edu<span>CoreNG</span>') {
    return `
      <div class="m-topbar">
        <div class="m-topbar-left">
          <button class="m-icon-btn" type="button" data-action="open-drawer" aria-label="Open menu">${ICONS.menu}</button>
          <span class="m-app-title">${titleHtml}</span>
        </div>
        <div class="m-topbar-right">
          ${showNotif ? `<button class="m-icon-btn" type="button" data-action="toast" data-msg="3 unread school updates" aria-label="Notifications">${ICONS.bell}<span class="m-notif-count">3</span></button>` : ''}
          <button class="m-icon-btn" type="button" data-action="goto" data-target="profile" aria-label="Profile">
            <img class="m-avatar-sm" src="${avatar}" alt="Profile" referrerPolicy="no-referrer" />
          </button>
        </div>
      </div>
    `;
  }

  function bottomNav(items, activeIndex = 0) {
    if (!items) return '';
    const iconOrder = [ICONS.home, ICONS.grid, ICONS.check, ICONS.chat, ICONS.user];
    return `
      <nav class="m-bottom-nav" aria-label="Bottom navigation">
        ${items.map((label, idx) => {
          let icon = iconOrder[idx] || ICONS.grid;
          if (label === 'Payments' || label === 'Earnings') icon = ICONS.wallet;
          if (label === 'Analytics') icon = ICONS.chart;
          if (label === 'Schools') icon = ICONS.school;
          if (label === 'Messages' || label === 'Inbox') icon = ICONS.chat;
          if (label === 'Attend') icon = ICONS.clock;
          const badge = (label === 'Inbox' || label === 'Messages') ? '<span class="m-nav-badge">2</span>' : '';
          const targetMap = {
            Home: state.activeScreen === 'parent' ? 'parent' : state.activeScreen === 'agent' ? 'agent' : 'staff',
            Overview: 'admin',
            Inbox: 'messaging',
            Messages: 'messaging',
            Me: 'profile',
            Profile: 'profile',
            More: 'drawer',
          };
          const target = targetMap[label] || '';
          return `
            <button type="button" class="m-nav-item ${idx === activeIndex ? 'active' : ''}" ${target ? `data-action="goto" data-target="${target}"` : `data-action="toast" data-msg="${label} module selected"`}>
              <span class="m-nav-pill">${icon}</span>
              ${badge}
              <span>${label}</span>
            </button>
          `;
        }).join('')}
      </nav>
    `;
  }

  function escapeHtml(str) {
    return String(str).replace(/[&<>"']/g, (ch) => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
    }[ch]));
  }

  function renderLogin() {
    const roles = ['Staff', 'Parent', 'Agent', 'Admin'];
    const emailMap = {
      Staff: 'ibrahim.bello@greenfield.edu.ng',
      Parent: 'zainab.danjuma@gmail.com',
      Agent: 'zainab.partner@educore.ng',
      Admin: 'super@educore.ng',
    };
    return `
      ${statusBar()}
      <div class="m-scroll" style="padding: 28px 20px 24px; justify-content: space-between;">
        <div style="display:grid; gap:24px;">
          <div style="display:flex; align-items:center; gap:10px; margin-top:8px;">
            <img src="/brand/educore-icon.svg" alt="EduCoreNG" width="38" height="38" style="border-radius:10px; border:1px solid var(--border);" />
            <div>
              <div style="font-size:18px; font-weight:500; letter-spacing:-0.015em;">Edu<span style="color:var(--gold);">CoreNG</span></div>
              <div style="font-size:12px; color:var(--muted);">School management suite</div>
            </div>
          </div>

          <div class="m-greeting">
            <h2>Sign in to your account</h2>
            <p>Choose a role to preview the Alpha37 workspace</p>
          </div>

          <div class="segmented" style="display:grid; grid-template-columns:repeat(4,1fr); width:100%;">
            ${roles.map((r) => `<button type="button" class="seg-btn ${state.loginRole === r ? 'active' : ''}" data-action="login-role" data-role="${r}">${r}</button>`).join('')}
          </div>

          <div style="display:grid; gap:14px;">
            <div class="m-field">
              <label>Email or staff ID</label>
              <input class="m-input" type="email" value="${emailMap[state.loginRole]}" readonly />
            </div>
            <div class="m-field">
              <label>Password</label>
              <div class="m-input-wrap">
                <input class="m-input" type="password" value="••••••••••" data-pw-field readonly />
                <button type="button" class="m-input-icon-btn" data-action="toggle-pw" aria-label="Show password">${ICONS.eye}</button>
              </div>
            </div>
            <div style="display:flex; justify-content:flex-end;">
              <button type="button" class="m-link-btn" data-action="toast" data-msg="Password reset link sent">Forgot password?</button>
            </div>
            <button type="button" class="m-btn m-btn-primary" data-action="goto" data-target="${state.loginRole === 'Admin' ? 'admin' : state.loginRole.toLowerCase()}">Continue as ${state.loginRole}</button>
            <button type="button" class="m-btn m-btn-outline" data-action="toast" data-msg="Biometric sign-in verified">${ICONS.finger} Sign in with fingerprint</button>
          </div>
        </div>
        <div style="text-align:center; font-size:12px; color:var(--muted); padding-top:16px;">
          Protected by institution SSO · Alpha37 preview
        </div>
      </div>
    `;
  }

  function renderStaff() {
    return `
      ${statusBar()}
      ${topBar('/images/alpha37/ibrahim.jpg')}
      <div class="m-scroll">
        <div class="m-greeting">
          <h2>Good morning, Ibrahim</h2>
          <p>Greenfield International School</p>
        </div>

        <section class="m-hero-card">
          <div class="m-hero-top">
            <span>First Term</span>
            <span class="tnum">2026/2027</span>
          </div>
          <div class="m-hero-metrics">
            <div class="m-hero-metric">
              <span>Attendance</span>
              <strong class="emerald">96%</strong>
            </div>
            <div class="m-hero-metric">
              <span>Classes today</span>
              <strong class="gold">08</strong>
            </div>
          </div>
          <div class="m-hero-foot">
            <span>Monday, 14 September</span>
            <button type="button" data-action="open-id" style="border:0;background:transparent;color:#F5CE6B;font-size:12px;font-weight:500;cursor:pointer;padding:0;display:inline-flex;align-items:center;gap:5px;">${ICONS.card} Staff ID</button>
          </div>
        </section>

        <section class="m-card m-card-pad">
          <div class="m-clock-row">
            <div>
              <div class="m-row-title">Staff attendance</div>
              <div class="m-clock-status ${state.clockedIn ? '' : 'out'}">${state.clockedIn ? `Clocked in · ${state.clockTime}` : 'Not clocked in yet'}</div>
            </div>
            <button type="button" class="m-btn m-btn-sm ${state.clockedIn ? 'm-btn-outline' : 'm-btn-gold'}" data-action="toggle-clock">${state.clockedIn ? 'Clock out' : 'Clock in'}</button>
          </div>
        </section>

        <section style="display:grid; gap:10px;">
          <div class="m-section-head"><h3>Quick actions</h3></div>
          <div class="m-quick-grid">
            <button type="button" class="m-quick-btn" data-action="toast" data-msg="Attendance roll call opened"><span class="m-quick-icon">${ICONS.check}</span><span>Attend</span></button>
            <button type="button" class="m-quick-btn" data-action="toast" data-msg="Score entry opened"><span class="m-quick-icon">${ICONS.scores}</span><span>Scores</span></button>
            <button type="button" class="m-quick-btn" data-action="toast" data-msg="Weekly schedule opened"><span class="m-quick-icon">${ICONS.clock}</span><span>Schedule</span></button>
            <button type="button" class="m-quick-btn" data-action="goto" data-target="messaging"><span class="m-quick-icon">${ICONS.chat}</span><span>Chat</span></button>
          </div>
        </section>

        <section style="display:grid; gap:10px;">
          <div class="m-section-head">
            <h3>Today's schedule</h3>
            <button type="button" class="m-link-btn" data-action="toast" data-msg="Full timetable view">View all</button>
          </div>
          <div class="m-card">
            <div class="m-list-row">
              <span class="m-row-time">08:00</span>
              <div class="m-row-main">
                <div class="m-row-title">Mathematics</div>
                <div class="m-row-sub">JSS 2A · 40 students · Block A</div>
              </div>
              <span style="color:var(--muted);">${ICONS.chevron}</span>
            </div>
            <div class="m-list-row">
              <span class="m-row-time">09:00</span>
              <div class="m-row-main">
                <div class="m-row-title">Basic Science</div>
                <div class="m-row-sub">JSS 1B · 32 students · Lab 1</div>
              </div>
              <span style="color:var(--muted);">${ICONS.chevron}</span>
            </div>
            <div class="m-list-row">
              <span class="m-row-time">11:00</span>
              <div class="m-row-main">
                <div class="m-row-title">Further Mathematics</div>
                <div class="m-row-sub">SSS 2A · 28 students · Block C</div>
              </div>
              <span style="color:var(--muted);">${ICONS.chevron}</span>
            </div>
          </div>
        </section>

        <section style="display:grid; gap:10px;">
          <div class="m-section-head"><h3>Recent announcements</h3></div>
          <div class="m-card m-card-pad" style="display:grid; gap:4px;">
            <div class="m-row-title">CA 1 score entry closes Friday</div>
            <div class="m-row-sub">Vice Principal Academics · 2h ago</div>
          </div>
        </section>
      </div>
      ${bottomNav(['Home', 'Classes', 'Attend', 'Inbox', 'Me'], 0)}
    `;
  }

  function renderParent() {
    const child = CHILDREN[state.activeChild];
    const circumference = 2 * Math.PI * 22;
    const offset = circumference - (child.attendance / 100) * circumference;
    return `
      ${statusBar()}
      ${topBar('/images/alpha37/zainab.jpg')}
      <div class="m-scroll">
        <div class="m-greeting">
          <h2>Hello, Mrs. Danjuma</h2>
          <p>Family overview · First Term 2026/2027</p>
        </div>

        <section class="m-child-carousel" aria-label="Select child">
          ${Object.entries(CHILDREN).map(([key, c]) => `
            <button type="button" class="m-child-btn ${state.activeChild === key ? 'active' : ''}" data-action="select-child" data-child="${key}">
              <img class="m-child-photo" src="${c.photo}" alt="${c.name}" referrerPolicy="no-referrer" />
              <div style="min-width:0;">
                <span class="m-child-name">${c.name.split(' ')[0]}</span>
                <span class="m-child-class">${c.className}</span>
              </div>
            </button>
          `).join('')}
        </section>

        <section class="m-card m-card-pad" style="display:flex; align-items:center; justify-content:space-between; gap:12px;">
          <div>
            <div style="font-size:12px; color:var(--muted);">Outstanding fees · ${child.name.split(' ')[0]}</div>
            <div class="m-fee-figure ${child.balanceState}">${child.termBalance}</div>
            <div style="font-size:12px; color:var(--muted); margin-top:2px;">${child.balanceLabel}</div>
          </div>
          ${child.balanceState === 'due'
            ? `<button type="button" class="m-btn m-btn-sm m-btn-gold" data-action="toast" data-msg="Payment checkout for ${child.termBalance}">Pay now</button>`
            : `<span style="font-size:12px; font-weight:500; color:var(--emerald);">Paid</span>`
          }
        </section>

        <section class="m-card m-card-pad" style="display:flex; align-items:center; gap:14px;">
          <svg class="m-progress-ring" viewBox="0 0 58 58" aria-label="Attendance ${child.attendance}%">
            <circle cx="29" cy="29" r="22" fill="none" stroke="var(--border)" stroke-width="5"></circle>
            <circle cx="29" cy="29" r="22" fill="none" stroke="var(--emerald)" stroke-width="5" stroke-linecap="round"
              stroke-dasharray="${circumference.toFixed(1)}" stroke-dashoffset="${offset.toFixed(1)}"
              transform="rotate(-90 29 29)"></circle>
            <text x="29" y="33" text-anchor="middle" font-size="12" font-weight="500" fill="var(--text)" class="tnum">${child.attendance}%</text>
          </svg>
          <div>
            <div class="m-row-title">Term attendance</div>
            <div class="m-row-sub">${child.presentDays}</div>
          </div>
        </section>

        <section style="display:grid; gap:10px;">
          <div class="m-section-head">
            <h3>Latest academic performance</h3>
            <button type="button" class="m-link-btn" data-action="toast" data-msg="Report card PDF opened">Report card</button>
          </div>
          <div class="m-card">
            ${child.grades.map((g) => `
              <div class="m-list-row">
                <div class="m-row-main">
                  <div class="m-row-title">${g.subject}</div>
                  <div class="m-row-sub tnum">${g.score}</div>
                </div>
                <span class="m-row-value emerald">${g.grade}</span>
              </div>
            `).join('')}
          </div>
        </section>

        <section class="m-card">
          <div class="m-list-row">
            <div class="m-row-main">
              <div class="m-row-title">Upcoming event</div>
              <div class="m-row-sub">${child.event}</div>
            </div>
          </div>
          <div class="m-list-row">
            <div class="m-row-main">
              <div class="m-row-title">School message</div>
              <div class="m-row-sub">${child.message}</div>
            </div>
          </div>
        </section>
      </div>
      ${bottomNav(['Home', 'Children', 'Payments', 'Inbox', 'Profile'], 0)}
    `;
  }

  function renderAgent() {
    const bars = [
      { m: 'Apr', v: 3, h: 36 },
      { m: 'May', v: 5, h: 58 },
      { m: 'Jun', v: 4, h: 48 },
      { m: 'Jul', v: 7, h: 78 },
      { m: 'Aug', v: 6, h: 66 },
      { m: 'Sep', v: 9, h: 96 },
    ];
    return `
      ${statusBar()}
      ${topBar('/images/alpha37/zainab.jpg', true, 'Edu<span>CoreNG</span>')}
      <div class="m-scroll">
        <div class="m-greeting">
          <h2>Partner earnings</h2>
          <p>Zainab Musa · Abuja Region</p>
        </div>

        <section class="m-hero-card">
          <div class="m-hero-top">
            <span>Available commission</span>
            <span class="tnum">NGN</span>
          </div>
          <div style="font-size:20px; font-weight:500; color:#FFFFFF; font-variant-numeric:tabular-nums;">₦428,500.00</div>
          <div class="m-hero-metrics" style="padding-top:12px; border-top:1px solid rgba(255,255,255,0.12);">
            <div class="m-hero-metric">
              <span>Pending payout</span>
              <strong class="gold">₦112,000</strong>
            </div>
            <div class="m-hero-metric">
              <span>Active schools</span>
              <strong>34</strong>
            </div>
          </div>
        </section>

        <section class="m-card m-card-pad" style="display:grid; gap:10px;">
          <div class="m-section-head"><h3>Your referral link</h3></div>
          <div class="m-copy-box">
            <span class="m-copy-link">https://educore.ng/r/zainab-26</span>
            <button type="button" class="m-btn m-btn-sm m-btn-soft" data-action="copy-ref">${ICONS.copy} Copy</button>
          </div>
        </section>

        <section class="m-card m-card-pad" style="display:grid; gap:12px;">
          <div class="m-section-head">
            <h3>Monthly referrals</h3>
            <span style="font-size:12px; color:var(--emerald); font-weight:500;">+28% vs Q2</span>
          </div>
          <svg viewBox="0 0 300 120" width="100%" height="120" role="img" aria-label="Monthly referral chart from April to September">
            ${bars.map((b, i) => {
              const x = 14 + i * 48;
              const y = 100 - b.h;
              const fill = i === bars.length - 1 ? 'var(--gold)' : 'var(--soft-blue)';
              const stroke = i === bars.length - 1 ? 'var(--gold)' : 'var(--border-strong)';
              return `
                <rect x="${x}" y="${y}" width="26" height="${b.h}" rx="6" fill="${fill}" stroke="${stroke}" stroke-width="0.6"></rect>
                <text x="${x + 13}" y="${y - 5}" text-anchor="middle" font-size="10" fill="var(--muted)" class="tnum">${b.v}</text>
                <text x="${x + 13}" y="116" text-anchor="middle" font-size="10" fill="var(--muted)">${b.m}</text>
              `;
            }).join('')}
          </svg>
        </section>

        <section style="display:grid; gap:10px;">
          <div class="m-section-head">
            <h3>Recent transactions</h3>
            <button type="button" class="m-link-btn" data-action="goto" data-target="messaging">Message desk</button>
          </div>
          <div class="m-card">
            <div class="m-list-row">
              <div class="m-row-main">
                <div class="m-row-title">VI Model College</div>
                <div class="m-row-sub">First Term onboarding · 12 Sep</div>
              </div>
              <span class="m-row-value emerald">+₦48,000</span>
            </div>
            <div class="m-list-row">
              <div class="m-row-main">
                <div class="m-row-title">Crescent Heights</div>
                <div class="m-row-sub">Renewal commission · 08 Sep</div>
              </div>
              <span class="m-row-value emerald">+₦32,500</span>
            </div>
            <div class="m-list-row">
              <div class="m-row-main">
                <div class="m-row-title">Bank payout</div>
                <div class="m-row-sub">GTBank ••4821 · 02 Sep</div>
              </div>
              <span class="m-row-value">-₦150,000</span>
            </div>
          </div>
        </section>
      </div>
      ${bottomNav(['Home', 'Referrals', 'Earnings', 'Messages', 'Profile'], 0)}
    `;
  }

  function renderAdmin() {
    const funnel = [
      { label: 'Website visitors', val: '12,480', pct: 100 },
      { label: 'Demo requests', val: '642', pct: 46 },
      { label: 'Active schools', val: '142', pct: 22 },
    ];
    return `
      ${statusBar()}
      ${topBar('/images/alpha37/ibrahim.jpg', true, 'Edu<span>CoreNG</span>')}
      <div class="m-scroll">
        <div class="m-greeting">
          <h2>Platform overview</h2>
          <p>First Term 2026/2027 · All tenants</p>
        </div>

        <section class="m-kpi-grid">
          <div class="m-kpi-card">
            <div class="m-kpi-label">Registered schools</div>
            <div class="m-kpi-value">142</div>
            <div class="m-kpi-delta">+14 this term</div>
          </div>
          <div class="m-kpi-card">
            <div class="m-kpi-label">Termly revenue</div>
            <div class="m-kpi-value">₦20.5M</div>
            <div class="m-kpi-delta">+18.4% YoY</div>
          </div>
          <div class="m-kpi-card">
            <div class="m-kpi-label">Active students</div>
            <div class="m-kpi-value">68,420</div>
            <div class="m-kpi-delta">94.2% renewal</div>
          </div>
          <div class="m-kpi-card">
            <div class="m-kpi-label">Top agent</div>
            <div class="m-kpi-value">34</div>
            <div class="m-kpi-delta">Zainab · Abuja</div>
          </div>
        </section>

        <section class="m-card m-card-pad" style="display:grid; gap:10px;">
          <div class="m-section-head">
            <h3>Subscription trend</h3>
            <span style="font-size:12px; color:var(--muted);">Apr – Sep 2026</span>
          </div>
          <svg viewBox="0 0 300 94" width="100%" height="94" role="img" aria-label="Subscription revenue line trend">
            <path d="M10 74 L68 64 L126 52 L184 44 L242 28 L290 16 L290 88 L10 88 Z" fill="var(--soft-blue)" opacity="0.7"></path>
            <path d="M10 74 L68 64 L126 52 L184 44 L242 28 L290 16" fill="none" stroke="var(--emerald)" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"></path>
            <circle cx="290" cy="16" r="4" fill="var(--gold)"></circle>
            <text x="10" y="92" font-size="9" fill="var(--muted)">Apr</text>
            <text x="122" y="92" font-size="9" fill="var(--muted)">Jun</text>
            <text x="236" y="92" font-size="9" fill="var(--muted)">Aug</text>
            <text x="276" y="92" font-size="9" fill="var(--muted)">Sep</text>
          </svg>
        </section>

        <section class="m-card m-card-pad" style="display:grid; gap:12px;">
          <div class="m-section-head"><h3>Website conversion</h3></div>
          <div class="m-funnel">
            ${funnel.map((f) => `
              <div class="m-funnel-row">
                <div class="m-funnel-labels">
                  <span>${f.label}</span>
                  <span class="tnum" style="font-weight:500;">${f.val}</span>
                </div>
                <div class="m-funnel-track"><div class="m-funnel-fill" style="width:${f.pct}%;"></div></div>
              </div>
            `).join('')}
          </div>
        </section>

        <section class="m-card">
          <div class="m-list-row">
            <div class="m-row-main">
              <div class="m-row-title">Greenfield Academy</div>
              <div class="m-row-sub">Abuja · 500 seats · Renewed</div>
            </div>
            <span class="m-row-value emerald">₦150k</span>
          </div>
          <div class="m-list-row">
            <div class="m-row-main">
              <div class="m-row-title">VI Model College</div>
              <div class="m-row-sub">Lagos · 850 seats · Active</div>
            </div>
            <span class="m-row-value emerald">₦255k</span>
          </div>
        </section>
      </div>
      ${bottomNav(['Overview', 'Schools', 'Analytics', 'Messages', 'More'], 0)}
    `;
  }

  function renderMessaging() {
    const thread = THREADS[state.activeThread];
    return `
      ${statusBar()}
      <div class="m-topbar" style="border-bottom:1px solid var(--border); background:var(--surface);">
        <div class="m-topbar-left">
          <button class="m-icon-btn" type="button" data-action="open-drawer" aria-label="Menu">${ICONS.menu}</button>
          <img class="m-avatar-sm" src="${thread.avatar}" alt="${thread.label}" referrerPolicy="no-referrer" />
          <div style="min-width:0; margin-left:4px;">
            <div class="m-row-title" style="font-size:14px;">${thread.label}</div>
            <div style="font-size:11px; color:var(--muted);">${thread.role}</div>
          </div>
        </div>
      </div>
      <div class="m-scroll" style="gap:12px; padding-top:12px;">
        <div class="m-chat-tabs" aria-label="Conversations">
          ${Object.entries(THREADS).map(([key, t]) => `
            <button type="button" class="m-chat-thread-btn ${state.activeThread === key ? 'active' : ''}" data-action="select-thread" data-thread="${key}">${t.label}</button>
          `).join('')}
        </div>
        <div class="m-msg-stream">
          ${thread.messages.map((msg) => `
            <div class="m-bubble ${msg.from}">
              ${escapeHtml(msg.text)}
              <span class="m-bubble-time">${msg.time}${msg.from === 'me' ? ' · Read' : ''}</span>
            </div>
          `).join('')}
        </div>
      </div>
      <form class="m-composer" data-chat-form>
        <input type="text" placeholder="Write a message..." name="message" autocomplete="off" />
        <button type="submit" class="m-send-btn" aria-label="Send message">${ICONS.send}</button>
      </form>
      ${bottomNav(['Home', 'Classes', 'Attend', 'Inbox', 'Me'], 3)}
    `;
  }

  function renderProfile() {
    return `
      ${statusBar()}
      ${topBar('/images/alpha37/ibrahim.jpg', false, 'Profile &amp; Settings')}
      <div class="m-scroll">
        <section class="m-card m-card-pad" style="display:flex; align-items:center; gap:14px;">
          <img src="/images/alpha37/ibrahim.jpg" alt="Ibrahim Danjuma" width="54" height="54" style="border-radius:999px; object-fit:cover;" referrerPolicy="no-referrer" />
          <div style="min-width:0; flex:1;">
            <div style="font-size:16px; font-weight:500;">Ibrahim Danjuma</div>
            <div style="font-size:12px; color:var(--muted);">Senior Mathematics Teacher · GFA-STF-014</div>
          </div>
        </section>

        <section class="m-card">
          <div class="m-list-row">
            <div class="m-row-main">
              <div class="m-row-title">Dark appearance</div>
              <div class="m-row-sub">Matches system or manual override</div>
            </div>
            <button type="button" class="m-switch ${state.theme === 'dark' ? 'on' : ''}" data-action="toggle-theme" aria-label="Toggle dark mode"><span class="m-switch-knob"></span></button>
          </div>
          <div class="m-list-row">
            <div class="m-row-main">
              <div class="m-row-title">Biometric sign-in</div>
              <div class="m-row-sub">Require fingerprint on app launch</div>
            </div>
            <button type="button" class="m-switch ${state.biometric ? 'on' : ''}" data-action="toggle-setting" data-key="biometric" aria-label="Toggle biometric sign-in"><span class="m-switch-knob"></span></button>
          </div>
          <div class="m-list-row">
            <div class="m-row-main">
              <div class="m-row-title">Push notifications</div>
              <div class="m-row-sub">Messages, attendance, and approvals</div>
            </div>
            <button type="button" class="m-switch ${state.pushAlerts ? 'on' : ''}" data-action="toggle-setting" data-key="pushAlerts" aria-label="Toggle push notifications"><span class="m-switch-knob"></span></button>
          </div>
          <div class="m-list-row">
            <div class="m-row-main">
              <div class="m-row-title">Offline cache sync</div>
              <div class="m-row-sub">Queue registers when signal drops</div>
            </div>
            <button type="button" class="m-switch ${state.offlineSync ? 'on' : ''}" data-action="toggle-setting" data-key="offlineSync" aria-label="Toggle offline cache sync"><span class="m-switch-knob"></span></button>
          </div>
        </section>

        <section class="m-card">
          <div class="m-list-row" style="cursor:pointer;" data-action="open-id">
            <div class="m-row-main">
              <div class="m-row-title">Digital staff ID card</div>
              <div class="m-row-sub">Show QR pass for campus clock-in</div>
            </div>
            <span style="color:var(--muted);">${ICONS.chevron}</span>
          </div>
          <div class="m-list-row" style="cursor:pointer;" data-action="goto" data-target="login">
            <div class="m-row-main">
              <div class="m-row-title" style="color:var(--red);">Sign out</div>
              <div class="m-row-sub">Return to role login screen</div>
            </div>
          </div>
        </section>
      </div>
      ${bottomNav(['Home', 'Classes', 'Attend', 'Inbox', 'Me'], 4)}
    `;
  }

  function renderDrawerMarkup(embedded = true) {
    const items = [
      { group: 'Workspace', links: [
        { label: 'Staff dashboard', target: 'staff', icon: ICONS.home },
        { label: 'Parent portal', target: 'parent', icon: ICONS.user },
        { label: 'Agent portal', target: 'agent', icon: ICONS.wallet },
        { label: 'Super Admin', target: 'admin', icon: ICONS.chart },
      ]},
      { group: 'Tools & Account', links: [
        { label: 'Messaging inbox', target: 'messaging', icon: ICONS.chat },
        { label: 'Profile & settings', target: 'profile', icon: ICONS.scores },
        { label: 'Switch login role', target: 'login', icon: ICONS.finger },
      ]},
    ];
    return `
      <div class="m-drawer-backdrop" ${embedded ? '' : 'data-action="close-overlay"'}>
        <aside class="m-drawer-sheet" onclick="event.stopPropagation()">
          <div class="m-drawer-profile">
            <img src="/images/alpha37/ibrahim.jpg" alt="Ibrahim Danjuma" width="44" height="44" style="border-radius:999px; object-fit:cover;" referrerPolicy="no-referrer" />
            <div style="min-width:0; flex:1;">
              <div style="font-size:14px; font-weight:500;">Ibrahim Danjuma</div>
              <div style="font-size:12px; color:var(--muted);">Greenfield School</div>
            </div>
            ${embedded ? '' : `<button type="button" class="m-icon-btn" data-action="close-overlay" aria-label="Close drawer">${ICONS.close}</button>`}
          </div>
          ${items.map((g) => `
            <div class="m-drawer-group-label">${g.group}</div>
            ${g.links.map((lnk) => `
              <button type="button" class="m-drawer-link ${state.activeScreen === lnk.target ? 'active' : ''}" data-action="goto" data-target="${lnk.target}">
                <span class="m-drawer-link-left">${lnk.icon}<span>${lnk.label}</span></span>
                <span style="color:var(--muted);">${ICONS.chevron}</span>
              </button>
            `).join('')}
          `).join('')}
          <div style="margin-top:auto; padding:12px 10px 0; border-top:1px solid var(--border); display:flex; align-items:center; justify-content:space-between; font-size:12px; color:var(--muted);">
            <span>Alpha37 preview</span>
            <button type="button" class="m-link-btn" data-action="toggle-theme">${state.theme === 'dark' ? 'Light mode' : 'Dark mode'}</button>
          </div>
        </aside>
      </div>
    `;
  }

  function renderDrawerScreen() {
    return `${renderStaff()}${renderDrawerMarkup(true)}`;
  }

  function renderScreen(id) {
    switch (id) {
      case 'login': return renderLogin();
      case 'staff': return renderStaff();
      case 'parent': return renderParent();
      case 'agent': return renderAgent();
      case 'admin': return renderAdmin();
      case 'messaging': return renderMessaging();
      case 'profile': return renderProfile();
      case 'drawer': return renderDrawerScreen();
      default: return renderStaff();
    }
  }

  function renderIdSheet() {
    return `
      <div class="m-modal-backdrop" data-action="close-overlay">
        <div class="m-sheet" onclick="event.stopPropagation()">
          <div class="m-grab"></div>
          <div class="m-section-head">
            <h3>Digital staff identity card</h3>
            <button type="button" class="m-icon-btn" style="width:32px;height:32px;" data-action="close-overlay" aria-label="Close">${ICONS.close}</button>
          </div>
          <div class="m-id-card">
            <div style="display:flex; justify-content:space-between; align-items:center; font-size:12px; opacity:.8;">
              <span>Greenfield International</span>
              <span style="color:#F5CE6B;">Verified staff</span>
            </div>
            <div style="display:flex; align-items:center; gap:14px;">
              <img src="/images/alpha37/ibrahim.jpg" alt="Ibrahim Danjuma" width="56" height="56" style="border-radius:12px; object-fit:cover; border:1px solid rgba(255,255,255,0.2);" referrerPolicy="no-referrer" />
              <div>
                <div style="font-size:16px; font-weight:500;">Ibrahim Danjuma</div>
                <div style="font-size:12px; opacity:.8; margin-top:2px;">Senior Mathematics Teacher</div>
                <div class="tnum" style="font-size:12px; color:#F5CE6B; margin-top:4px;">ID · GFA-STF-014</div>
              </div>
            </div>
            <div style="background:#FFFFFF; border-radius:12px; padding:12px; display:flex; align-items:center; justify-content:space-between; color:#102A4C;">
              <div>
                <div style="font-size:12px; font-weight:500;">Scan to clock in</div>
                <div style="font-size:11px; color:#64748B;">Valid for 2026/2027 session</div>
              </div>
              <svg width="46" height="46" viewBox="0 0 24 24" fill="#102A4C" aria-label="Staff QR code">
                <rect x="2" y="2" width="7" height="7" rx="1"/><rect x="4" y="4" width="3" height="3" fill="#FFF"/>
                <rect x="15" y="2" width="7" height="7" rx="1"/><rect x="17" y="4" width="3" height="3" fill="#FFF"/>
                <rect x="2" y="15" width="7" height="7" rx="1"/><rect x="4" y="17" width="3" height="3" fill="#FFF"/>
                <rect x="11" y="11" width="3" height="3"/><rect x="15" y="11" width="3" height="3"/>
                <rect x="19" y="11" width="3" height="3"/><rect x="11" y="15" width="3" height="3"/>
                <rect x="15" y="19" width="7" height="3"/><rect x="19" y="15" width="3" height="3"/>
              </svg>
            </div>
          </div>
          <button type="button" class="m-btn m-btn-primary" data-action="close-overlay">Done</button>
        </div>
      </div>
    `;
  }

  function showToast(phoneEl, message) {
    let toast = phoneEl.querySelector('.m-toast');
    if (!toast) {
      toast = document.createElement('div');
      toast.className = 'm-toast';
      phoneEl.appendChild(toast);
    }
    toast.textContent = message;
    toast.classList.add('show');
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => toast.classList.remove('show'), 2200);
  }

  function renderStudio() {
    root.setAttribute('data-theme', state.theme);
    localStorage.setItem('educore-alpha37-theme', state.theme);
    themeBtn.textContent = state.theme === 'dark' ? 'Light theme' : 'Dark theme';
    skeletonBtn.classList.toggle('active', state.skeleton);
    studioWrap.classList.toggle('gallery-mode', state.viewMode === 'gallery');
    viewBtns.forEach((b) => b.classList.toggle('active', b.dataset.view === state.viewMode));

    const current = SCREENS.find((s) => s.id === state.activeScreen) || SCREENS[1];

    // Sidebar screen selector
    screenList.innerHTML = `<div class="panel-title">Alpha37 screens (8)</div>` + SCREENS.map((s) => `
      <button type="button" class="screen-item ${s.id === state.activeScreen ? 'active' : ''}" data-select-screen="${s.id}">
        <div>
          <span class="screen-item-title">${s.title}</span>
          <span class="screen-item-sub">${s.role}</span>
        </div>
        <span aria-hidden="true">${ICONS.chevron}</span>
      </button>
    `).join('');

    // Focus phone screen
    focusPhone.innerHTML = renderScreen(state.activeScreen) + `<div class="m-toast"></div>`;
    focusPhone.classList.toggle('skeleton-active', state.skeleton);

    // Spec panel
    specPanel.innerHTML = `
      <div>
        <h2>${current.title}</h2>
        <p class="spec-desc">${current.description}</p>
      </div>
      <div class="spec-group">
        <div class="spec-row"><span>Account scope</span><span>${current.role}</span></div>
        <div class="spec-row"><span>Primary font</span><span>Inter (400 / 500)</span></div>
        <div class="spec-row"><span>Page margins</span><span>16dp horizontal</span></div>
        <div class="spec-row"><span>Card radius</span><span>16dp / 1dp border</span></div>
        <div class="spec-row"><span>Touch targets</span><span>48dp minimum</span></div>
        ${current.bottomNav ? `<div class="spec-row"><span>Bottom nav</span><span>${current.bottomNav.join(' · ')}</span></div>` : ''}
      </div>
      <div class="spec-group">
        <div style="font-size:12px; font-weight:500; color:var(--text);">Redesign highlights</div>
        <ul class="spec-checklist">
          ${current.highlights.map((h) => `<li>${h}</li>`).join('')}
        </ul>
      </div>
    `;

    // Gallery grid (all 8 screens simultaneously)
    galleryGrid.innerHTML = SCREENS.map((s) => `
      <article class="gallery-card">
        <div class="gallery-card-head">
          <h3>${s.title} · <span style="color:var(--muted); font-weight:400;">${s.role}</span></h3>
          <button type="button" class="gallery-inspect" data-inspect="${s.id}">Inspect &rarr;</button>
        </div>
        <div class="phone-frame">
          <div class="phone-screen ${state.skeleton ? 'skeleton-active' : ''}" data-gallery-phone="${s.id}">
            ${renderScreen(s.id)}
          </div>
        </div>
      </article>
    `).join('');
  }

  // Event delegation for studio & phone interactions
  document.addEventListener('click', (e) => {
    const selectBtn = e.target.closest('[data-select-screen]');
    if (selectBtn) {
      state.activeScreen = selectBtn.dataset.selectScreen;
      state.viewMode = 'focus';
      renderStudio();
      return;
    }

    const inspectBtn = e.target.closest('[data-inspect]');
    if (inspectBtn) {
      state.activeScreen = inspectBtn.dataset.inspect;
      state.viewMode = 'focus';
      renderStudio();
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return;
    }

    const viewBtn = e.target.closest('[data-view]');
    if (viewBtn) {
      state.viewMode = viewBtn.dataset.view;
      renderStudio();
      return;
    }

    const actionEl = e.target.closest('[data-action]');
    if (!actionEl) return;
    const action = actionEl.dataset.action;
    const phoneScreen = actionEl.closest('.phone-screen') || focusPhone;

    if (action === 'toast') {
      showToast(phoneScreen, actionEl.dataset.msg || 'Done');
    } else if (action === 'goto') {
      const target = actionEl.dataset.target;
      if (SCREENS.some((s) => s.id === target)) {
        state.activeScreen = target;
        if (state.viewMode === 'focus') renderStudio();
        else showToast(phoneScreen, `Viewing ${target}`);
      }
    } else if (action === 'login-role') {
      state.loginRole = actionEl.dataset.role;
      renderStudio();
    } else if (action === 'toggle-pw') {
      const pw = phoneScreen.querySelector('[data-pw-field]');
      if (pw) pw.type = pw.type === 'password' ? 'text' : 'password';
    } else if (action === 'toggle-clock') {
      state.clockedIn = !state.clockedIn;
      state.clockTime = new Date().toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' });
      renderStudio();
      showToast(focusPhone, state.clockedIn ? 'Clocked in successfully' : 'Clocked out');
    } else if (action === 'select-child') {
      state.activeChild = actionEl.dataset.child;
      renderStudio();
    } else if (action === 'select-thread') {
      state.activeThread = actionEl.dataset.thread;
      renderStudio();
    } else if (action === 'copy-ref') {
      navigator.clipboard?.writeText('https://educore.ng/r/zainab-26').catch(() => {});
      showToast(phoneScreen, 'Referral link copied');
    } else if (action === 'toggle-theme') {
      state.theme = state.theme === 'dark' ? 'light' : 'dark';
      renderStudio();
    } else if (action === 'toggle-setting') {
      const key = actionEl.dataset.key;
      state[key] = !state[key];
      renderStudio();
    } else if (action === 'open-drawer') {
      phoneScreen.querySelector('.m-drawer-backdrop')?.remove();
      phoneScreen.insertAdjacentHTML('beforeend', renderDrawerMarkup(false));
    } else if (action === 'open-id') {
      phoneScreen.querySelector('.m-modal-backdrop')?.remove();
      phoneScreen.insertAdjacentHTML('beforeend', renderIdSheet());
    } else if (action === 'close-overlay') {
      phoneScreen.querySelector('.m-drawer-backdrop')?.remove();
      phoneScreen.querySelector('.m-modal-backdrop')?.remove();
    }
  });

  document.addEventListener('submit', (e) => {
    const form = e.target.closest('[data-chat-form]');
    if (!form) return;
    e.preventDefault();
    const input = form.querySelector('input[name="message"]');
    const text = input.value.trim();
    if (!text) return;
    const now = new Date().toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit', hour12: false });
    THREADS[state.activeThread].messages.push({ from: 'me', text, time: now });
    input.value = '';
    renderStudio();
    const stream = focusPhone.querySelector('.m-scroll');
    if (stream) stream.scrollTop = stream.scrollHeight;
  });

  themeBtn.addEventListener('click', () => {
    state.theme = state.theme === 'dark' ? 'light' : 'dark';
    renderStudio();
  });

  skeletonBtn.addEventListener('click', () => {
    state.skeleton = !state.skeleton;
    renderStudio();
  });

  renderStudio();
})();
