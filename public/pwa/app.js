/* EduCoreNG Alpha37 — Live Installable Mobile Web App / PWA */
(function () {
  'use strict';

  const root = document.getElementById('appRoot');
  const drawerEl = document.getElementById('appDrawer');
  const drawerBackdrop = document.getElementById('drawerBackdrop');
  const sheetEl = document.getElementById('bottomSheet');
  const sheetBackdrop = document.getElementById('sheetBackdrop');
  const toastEl = document.getElementById('appToast');

  const ICONS = {
    menu: '<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><line x1="4" y1="7" x2="20" y2="7"/><line x1="4" y1="12" x2="20" y2="12"/><line x1="4" y1="17" x2="20" y2="17"/></svg>',
    bell: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/></svg>',
    home: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M3 10.5 12 3l9 7.5"/><path d="M5 10v10h14V10"/></svg>',
    grid: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg>',
    check: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="3"/><path d="m8.5 12 2.5 2.5 4.5-5"/></svg>',
    mail: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="5" width="18" height="14" rx="2.5"/><path d="m3.5 7 8.5 6 8.5-6"/></svg>',
    user: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><circle cx="12" cy="8" r="4"/><path d="M4.5 20a7.5 7.5 0 0 1 15 0"/></svg>',
    users: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><circle cx="9" cy="8" r="3.5"/><path d="M2.5 19a6.5 6.5 0 0 1 13 0"/><circle cx="17" cy="9" r="2.8"/><path d="M16 14.2a5.2 5.2 0 0 1 5.5 4.8"/></svg>',
    wallet: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="6" width="18" height="13" rx="2.5"/><path d="M16 12.5h5"/><path d="M3 9.5h18"/></svg>',
    chart: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19h16"/><path d="M7 15v-4"/><path d="M12 15V7"/><path d="M17 15v-6"/></svg>',
    score: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M5 4h14v16H5z"/><path d="M9 9h6M9 13h6M9 17h4"/></svg>',
    clock: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>',
    download: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3v12"/><path d="m7 10 5 5 5-5"/><path d="M5 20h14"/></svg>',
    search: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg>',
    eye: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M2 12s3.5-6.5 10-6.5S22 12 22 12s-3.5 6.5-10 6.5S2 12 2 12Z"/><circle cx="12" cy="12" r="2.8"/></svg>',
    school: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="m3 9 9-5 9 5-9 5-9-5Z"/><path d="M6 11v6c0 1.5 2.7 3 6 3s6-1.5 6-3v-6"/></svg>',
    link: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M10 13a5 5 0 0 0 7 0l2-2a5 5 0 0 0-7-7l-1 1"/><path d="M14 11a5 5 0 0 0-7 0l-2 2a5 5 0 0 0 7 7l1-1"/></svg>',
    id: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><rect x="3" y="5" width="18" height="14" rx="2.5"/><circle cx="9" cy="11" r="2"/><path d="M6.5 16a3 3 0 0 1 5 0M14 10h4M14 14h3"/></svg>',
    moon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M20 14.5A8.5 8.5 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5Z"/></svg>',
    logout: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5"/><path d="M21 12H9"/></svg>',
    plus: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>',
    refresh: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a9 9 0 1 1-2.6-6.3L21 8"/><path d="M21 3v5h-5"/></svg>',
  };

  const state = {
    user: null,
    tenant: null,
    tenants: [],
    stats: null,
    students: [],
    attendance: [],
    attendanceDate: new Date().toISOString().slice(0, 10),
    attendanceSession: new Date().getHours() < 12 ? 'morning' : 'afternoon',
    scores: [],
    subjects: [],
    fees: [],
    admissions: [],
    timetable: [],
    announcements: [],
    agentSummary: null,
    activeTab: 'home',
    selectedChildIdx: 0,
    studentSearch: '',
    clockedInAt: localStorage.getItem('educore-clock-in') || null,
    deferredInstallPrompt: null,
    isStandalone:
      window.matchMedia('(display-mode: standalone)').matches ||
      window.navigator.standalone === true,
    isIos: /iphone|ipad|ipod/i.test(window.navigator.userAgent),
    loginError: '',
    loginEmail: '',
    loginPass: '',
    loginSubmitting: false,
    showPass: false,
    classArms: [],
    notifications: [],
    unreadCount: 0,
    notifPermission: typeof Notification !== 'undefined' ? Notification.permission : 'unsupported',
    chatThreads: [],
    activeChatThreadId: null,
    chatMessages: [],
    chatUnreadCount: 0,
    chatEventSource: null,
  };

  function esc(val) {
    return String(val ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function naira(amount) {
    return '₦' + Number(amount || 0).toLocaleString('en-NG', { maximumFractionDigits: 0 });
  }

  function toast(msg) {
    toastEl.textContent = msg;
    toastEl.hidden = false;
    clearTimeout(toast._t);
    toast._t = setTimeout(() => {
      toastEl.hidden = true;
    }, 2600);
  }

  function getRoleGroup(role) {
    if (role === 'parent') return 'parent';
    if (role === 'agent') return 'agent';
    if (role === 'super_admin') return 'super_admin';
    if (role === 'student') return 'student';
    return 'staff';
  }

  function getAvatarForUser(user) {
    if (!user) return '';
    if (user.role === 'teacher' || user.role === 'admin') return '/images/alpha37/ibrahim.jpg';
    if (user.role === 'parent') return '/images/alpha37/zainab.jpg';
    if (user.role === 'student') return '/images/alpha37/aisha.jpg';
    return '';
  }

  function getGreeting() {
    const h = new Date().getHours();
    if (h < 12) return 'Good morning';
    if (h < 17) return 'Good afternoon';
    return 'Good evening';
  }

  function getNavTabs(roleOrGroup) {
    if (roleOrGroup === 'parent') {
      return [
        { id: 'home', label: 'Home', icon: ICONS.home },
        { id: 'children', label: 'Children', icon: ICONS.users },
        { id: 'payments', label: 'Payments', icon: ICONS.wallet },
        { id: 'inbox', label: 'Inbox', icon: ICONS.mail },
        { id: 'profile', label: 'Profile', icon: ICONS.user },
      ];
    }
    if (roleOrGroup === 'agent') {
      return [
        { id: 'home', label: 'Home', icon: ICONS.home },
        { id: 'referrals', label: 'Referrals', icon: ICONS.users },
        { id: 'earnings', label: 'Earnings', icon: ICONS.wallet },
        { id: 'chat', label: 'Chat', icon: ICONS.mail },
        { id: 'profile', label: 'Profile', icon: ICONS.user },
      ];
    }
    if (roleOrGroup === 'super_admin') {
      return [
        { id: 'home', label: 'Overview', icon: ICONS.home },
        { id: 'schools', label: 'Schools', icon: ICONS.school },
        { id: 'analytics', label: 'Analytics', icon: ICONS.chart },
        { id: 'inbox', label: 'Messages', icon: ICONS.mail },
        { id: 'profile', label: 'Profile', icon: ICONS.user },
      ];
    }
    if (roleOrGroup === 'student') {
      return [
        { id: 'home', label: 'Home', icon: ICONS.home },
        { id: 'classes', label: 'Classes', icon: ICONS.grid },
        { id: 'scores', label: 'Results', icon: ICONS.score },
        { id: 'inbox', label: 'Inbox', icon: ICONS.mail },
        { id: 'profile', label: 'Me', icon: ICONS.user },
      ];
    }
    if (roleOrGroup === 'accountant') {
      return [
        { id: 'home', label: 'Home', icon: ICONS.home },
        { id: 'payments', label: 'Fees', icon: ICONS.wallet },
        { id: 'classes', label: 'Students', icon: ICONS.users },
        { id: 'inbox', label: 'Inbox', icon: ICONS.mail },
        { id: 'profile', label: 'Me', icon: ICONS.user },
      ];
    }
    if (roleOrGroup === 'admission_officer') {
      return [
        { id: 'home', label: 'Home', icon: ICONS.home },
        { id: 'schools', label: 'Admit', icon: ICONS.school },
        { id: 'classes', label: 'Students', icon: ICONS.users },
        { id: 'inbox', label: 'Inbox', icon: ICONS.mail },
        { id: 'profile', label: 'Me', icon: ICONS.user },
      ];
    }
    if (roleOrGroup === 'teacher') {
      return [
        { id: 'home', label: 'Home', icon: ICONS.home },
        { id: 'classes', label: 'Classes', icon: ICONS.grid },
        { id: 'attend', label: 'Attend', icon: ICONS.check },
        { id: 'scores', label: 'Scores', icon: ICONS.score },
        { id: 'profile', label: 'Me', icon: ICONS.user },
      ];
    }
    return [
      { id: 'home', label: 'Home', icon: ICONS.home },
      { id: 'classes', label: 'Classes', icon: ICONS.grid },
      { id: 'attend', label: 'Attend', icon: ICONS.check },
      { id: 'inbox', label: 'Inbox', icon: ICONS.mail },
      { id: 'profile', label: 'Me', icon: ICONS.user },
    ];
  }

  async function api(url, opts = {}) {
    const res = await fetch(url, {
      credentials: 'same-origin',
      headers: {
        'Content-Type': 'application/json',
        ...(opts.headers || {}),
      },
      ...opts,
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(data.error || `Request failed (${res.status})`);
    }
    return data;
  }

  async function loadAllData() {
    const [dash, meta, students, attendance, scores, fees, admissions, timetable, announcements, agent, notifs, chatRes] =
      await Promise.all([
        api('/api/dashboard'),
        api('/api/meta'),
        api('/api/students'),
        api(`/api/attendance?date=${encodeURIComponent(state.attendanceDate)}&session=${encodeURIComponent(state.attendanceSession)}`),
        api('/api/scores'),
        api('/api/fees'),
        api('/api/admissions'),
        api('/api/timetable'),
        api('/api/announcements'),
        api('/api/agent/summary'),
        api('/api/notifications').catch(() => ({ data: [], unreadCount: 0 })),
        api('/api/chat/threads').catch(() => ({ data: [], totalUnread: 0 })),
      ]);

    state.user = dash.user;
    state.tenant = dash.tenant;
    state.tenants = dash.tenants || [];
    state.classArms = meta.classArms || [];
    state.stats = dash.stats;
    state.students = students.data || [];
    state.attendance = attendance.data || [];
    state.scores = scores.data || [];
    state.subjects = scores.subjects || [];
    state.fees = fees.data || [];
    state.admissions = admissions.data || [];
    state.timetable = timetable.data || [];
    state.announcements = announcements.data || [];
    state.agentSummary = agent;
    state.notifications = notifs.data || [];
    state.unreadCount = Number(notifs.unreadCount || 0);
    state.chatThreads = chatRes.data || [];
    state.chatUnreadCount = Number(chatRes.totalUnread || 0);
  }

  async function reloadNotifications() {
    const notifs = await api('/api/notifications').catch(() => null);
    if (!notifs) return;
    state.notifications = notifs.data || [];
    state.unreadCount = Number(notifs.unreadCount || 0);
  }

  async function reloadChatThreads() {
    const chatRes = await api('/api/chat/threads').catch(() => null);
    if (!chatRes) return;
    state.chatThreads = chatRes.data || [];
    state.chatUnreadCount = Number(chatRes.totalUnread || 0);
  }

  function startChatStream() {
    if (state.chatEventSource || typeof EventSource === 'undefined' || !state.user) return;
    try {
      const es = new EventSource('/api/chat/stream');
      state.chatEventSource = es;

      es.addEventListener('chat:message', async (ev) => {
        try {
          const payload = JSON.parse(ev.data || '{}');
          const msg = payload.message;
          if (!msg) return;
          if (state.activeChatThreadId === msg.thread_id) {
            if (!state.chatMessages.some((m) => m.id === msg.id)) {
              state.chatMessages.push(msg);
            }
          }
          if (msg.sender_id !== state.user?.id) {
            showBrowserNotification(
              `${msg.sender_name} · ${payload.threadTitle || 'Partner chat'}`,
              msg.body,
              'chat'
            );
            toast(`New chat: ${msg.sender_name}`);
          }
          await Promise.all([reloadChatThreads(), reloadNotifications()]);
          if (state.user) renderApp();
        } catch {
          // Ignore malformed SSE payload
        }
      });

      es.addEventListener('chat:thread', async (ev) => {
        try {
          const payload = JSON.parse(ev.data || '{}');
          if (payload.message && payload.message.sender_id !== state.user?.id) {
            showBrowserNotification(
              payload.notification?.title || 'New partner chat',
              payload.notification?.body || 'A new conversation was started.',
              'chat'
            );
          }
          await Promise.all([reloadChatThreads(), reloadNotifications()]);
          if (state.user) renderApp();
        } catch {
          // Ignore malformed SSE payload
        }
      });
    } catch {
      // SSE unavailable; REST actions still work
    }
  }

  function stopChatStream() {
    if (state.chatEventSource) {
      state.chatEventSource.close();
      state.chatEventSource = null;
    }
  }

  async function openChatThread(threadId) {
    state.activeChatThreadId = threadId;
    state.chatMessages = [];
    renderApp();
    try {
      const res = await api(`/api/chat/threads/${threadId}/messages`);
      if (state.activeChatThreadId === threadId) {
        state.chatMessages = res.data || [];
      }
      await reloadChatThreads();
      renderApp();
    } catch (err) {
      toast(err.message);
    }
  }

  function openNewChatSheet() {
    openSheet(
      'Start Partner Chat',
      `<form id="newChatForm" style="display:flex;flex-direction:column;gap:12px;">
        <div class="field">
          <label for="chatTitle">Topic or school name</label>
          <input class="input" id="chatTitle" required placeholder="e.g. Crescent Heights Onboarding" />
        </div>
        <div class="field">
          <label for="chatMessage">Message</label>
          <textarea class="textarea" id="chatMessage" required placeholder="Write your message…"></textarea>
        </div>
        <button type="submit" class="btn-primary">Start conversation</button>
      </form>`
    );
    sheetEl.querySelector('#newChatForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const res = await api('/api/chat/threads', {
          method: 'POST',
          body: JSON.stringify({
            title: sheetEl.querySelector('#chatTitle').value,
            message: sheetEl.querySelector('#chatMessage').value,
          }),
        });
        closeSheet();
        await Promise.all([reloadChatThreads(), reloadNotifications()]);
        state.activeTab = 'chat';
        await openChatThread(res.data.id);
      } catch (err) {
        toast(err.message);
      }
    });
  }

  function channelLabel(ch) {
    const labels = {
      attendance: 'Attendance',
      scores: 'Results',
      fees: 'Fees',
      admissions: 'Admissions',
      agent_activity: 'Agent',
      agent_chat: 'Agent Chat',
      notices: 'Notices',
    };
    return labels[ch] || 'Notices';
  }

  function formatNotifTime(iso) {
    const str = String(iso || '');
    if (str.length >= 16) return `${str.slice(0, 10)} · ${str.slice(11, 16)}`;
    return str || 'Just now';
  }

  async function showBrowserNotification(title, body, targetTab = 'notifications') {
    if (typeof Notification === 'undefined' || Notification.permission !== 'granted') return;
    const options = {
      body: body || 'You have a new school update.',
      icon: '/icons/pwa-192x192.png',
      badge: '/icons/pwa-192x192.png',
      data: { url: `/app#${targetTab}` },
    };
    try {
      if ('serviceWorker' in navigator) {
        const reg = await navigator.serviceWorker.getRegistration();
        if (reg && reg.showNotification) {
          await reg.showNotification(title, options);
          return;
        }
      }
      new Notification(title, options);
    } catch {
      // Ignore browser notification errors in restricted contexts
    }
  }

  async function requestBrowserNotifPermission() {
    if (typeof Notification === 'undefined') {
      toast('Notifications are not supported in this browser');
      return;
    }
    try {
      const cfg = await api('/api/notifications/config').catch(() => null);
      if (cfg && cfg.configured === false) {
        toast('Browser push is not configured on the server; using local alerts.');
      }
      const result = await Notification.requestPermission();
      state.notifPermission = result;
      if (result === 'granted') {
        toast('Notifications enabled');
        showBrowserNotification('EduCoreNG alerts enabled', 'You will receive school updates here.', 'notifications');
      } else if (result === 'denied') {
        toast('Notifications blocked in browser settings');
      }
      renderApp();
    } catch {
      toast('Could not update notification permission');
    }
  }

  // ── PWA Install & Offline Lifecycle ───────────────────────────────
  function updateOfflineBanner() {
    const banner = document.getElementById('offlineBanner');
    if (banner) banner.hidden = navigator.onLine;
  }

  window.addEventListener('online', () => {
    updateOfflineBanner();
    toast('Back online');
  });
  window.addEventListener('offline', () => {
    updateOfflineBanner();
  });

  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    state.deferredInstallPrompt = e;
    if (state.user) renderApp();
  });

  window.addEventListener('appinstalled', () => {
    state.deferredInstallPrompt = null;
    state.isStandalone = true;
    toast('EduCoreNG installed');
    if (state.user) renderApp();
  });

  async function triggerInstall() {
    if (state.deferredInstallPrompt) {
      state.deferredInstallPrompt.prompt();
      const choice = await state.deferredInstallPrompt.userChoice;
      if (choice.outcome === 'accepted') {
        state.deferredInstallPrompt = null;
      }
      renderApp();
      return;
    }
    openSheet(
      state.isIos ? 'Install on iPhone or iPad' : 'Install EduCoreNG App',
      state.isIos
        ? `<p style="font-size:14px;color:var(--text-muted);margin:0 0 12px;">Add EduCoreNG directly to your home screen for full-screen access:</p>
           <div class="card">
             <div class="list-row"><div class="row-time">01</div><div class="row-body"><div class="row-title">Tap the Share button</div><div class="row-sub">Square icon with an upward arrow in Safari.</div></div></div>
             <div class="list-row"><div class="row-time">02</div><div class="row-body"><div class="row-title">Choose "Add to Home Screen"</div><div class="row-sub">Confirm the name EduCoreNG and tap Add.</div></div></div>
           </div>`
        : `<p style="font-size:14px;color:var(--text-muted);margin:0 0 12px;">Install EduCoreNG from your browser menu to run it like a native Android app:</p>
           <div class="card">
             <div class="list-row"><div class="row-time">01</div><div class="row-body"><div class="row-title">Open the browser menu (⋮)</div><div class="row-sub">Top-right corner of Chrome, Edge, or Samsung Internet.</div></div></div>
             <div class="list-row"><div class="row-time">02</div><div class="row-body"><div class="row-title">Tap "Install app" or "Add to Home screen"</div><div class="row-sub">Works offline for cached screens and schedule views.</div></div></div>
           </div>`
    );
  }

  function toggleTheme() {
    const next = document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', next);
    localStorage.setItem('educore-alpha37-theme', next);
    renderApp();
  }

  // ── Drawer & Sheet Helpers ────────────────────────────────────────
  function openDrawer() {
    const avatar = getAvatarForUser(state.user);
    const group = getRoleGroup(state.user.role);
    const role = state.user.role;
    const navItems = getNavTabs(role);
    drawerEl.innerHTML = `
      <div class="drawer-header">
        <div class="drawer-avatar">
          ${avatar ? `<img src="${esc(avatar)}" alt="${esc(state.user.name)}" />` : esc(state.user.name.slice(0, 1))}
        </div>
        <div style="min-width:0;">
          <div style="font-size:15px;font-weight:500;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(state.user.name)}</div>
          <div style="font-size:12px;color:rgba(255,255,255,0.75);">${esc(state.user.title || state.user.role)}</div>
        </div>
      </div>
      <div class="drawer-menu">
        <div class="drawer-section">Workspace</div>
        ${navItems
          .map(
            (item) => `<button type="button" class="drawer-item ${state.activeTab === item.id ? 'active' : ''}" data-drawer-tab="${esc(item.id)}">
              ${item.icon}<span>${esc(item.label)}</span>
            </button>`
          )
          .join('')}
        ${role === 'teacher' ? `<button type="button" class="drawer-item" data-drawer-tab="inbox">${ICONS.mail}<span>Inbox &amp; Notices</span></button>` : ''}
        ${role === 'admin' ? `<button type="button" class="drawer-item" data-drawer-tab="scores">${ICONS.score}<span>Scorebook &amp; Assessment</span></button>` : ''}
        ${role === 'admin' ? `<button type="button" class="drawer-item" data-drawer-tab="payments">${ICONS.wallet}<span>Fees &amp; Invoices</span></button>` : ''}
        ${role === 'admin' ? `<button type="button" class="drawer-item" data-drawer-tab="schools">${ICONS.school}<span>Admissions</span></button>` : ''}
        ${role === 'agent' ? `<button type="button" class="drawer-item" data-drawer-tab="inbox">${ICONS.mail}<span>Partner Notices</span></button>` : ''}
        <div class="drawer-section">App &amp; Settings</div>
        ${role === 'super_admin'
          ? `<button type="button" class="drawer-item ${state.activeTab === 'chat' ? 'active' : ''}" data-drawer-tab="chat">${ICONS.mail}<span>${state.chatUnreadCount > 0 ? `Partner chat (${state.chatUnreadCount})` : 'Partner chat'}</span></button>`
          : ''}
        <button type="button" class="drawer-item ${state.activeTab === 'notifications' ? 'active' : ''}" data-drawer-tab="notifications">${ICONS.bell}<span>${state.unreadCount > 0 ? `Notifications (${state.unreadCount})` : 'Notifications'}</span></button>
        ${['super_admin', 'admin', 'accountant'].includes(role)
          ? `<button type="button" class="drawer-item" id="drawerPricingBtn">${ICONS.chart}<span>Fee Estimator</span></button>`
          : ''}
        ${!state.isStandalone ? `<button type="button" class="drawer-item" id="drawerInstallBtn">${ICONS.download}<span>Install App</span></button>` : ''}
        <button type="button" class="drawer-item" id="drawerIdBtn">${ICONS.id}<span>Digital ID Card</span></button>
        <button type="button" class="drawer-item" id="drawerThemeBtn">${ICONS.moon}<span>${document.documentElement.getAttribute('data-theme') === 'dark' ? 'Light theme' : 'Dark theme'}</span></button>
        <a class="drawer-item" href="/dashboard">${ICONS.grid}<span>Full Web ERP</span></a>
        <div style="margin-top:auto;padding-top:12px;border-top:1px solid var(--border-subtle);">
          <button type="button" class="drawer-item" id="drawerLogoutBtn" style="color:var(--red);">${ICONS.logout}<span>Sign out</span></button>
        </div>
      </div>
    `;
    drawerEl.hidden = false;
    drawerBackdrop.hidden = false;

    drawerEl.querySelectorAll('[data-drawer-tab]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.activeTab = btn.dataset.drawerTab;
        closeDrawer();
        renderApp();
      });
    });
    drawerEl.querySelector('#drawerPricingBtn')?.addEventListener('click', () => {
      closeDrawer();
      openPricingSheet();
    });
    drawerEl.querySelector('#drawerInstallBtn')?.addEventListener('click', () => {
      closeDrawer();
      triggerInstall();
    });
    drawerEl.querySelector('#drawerIdBtn')?.addEventListener('click', () => {
      closeDrawer();
      openDigitalIdSheet();
    });
    drawerEl.querySelector('#drawerThemeBtn')?.addEventListener('click', () => {
      toggleTheme();
      closeDrawer();
    });
    drawerEl.querySelector('#drawerLogoutBtn')?.addEventListener('click', handleLogout);
  }

  function closeDrawer() {
    drawerEl.hidden = true;
    drawerBackdrop.hidden = true;
  }

  function openSheet(title, htmlContent) {
    sheetEl.innerHTML = `
      <div class="sheet-handle"></div>
      <h3 class="sheet-title">${esc(title)}</h3>
      ${htmlContent}
    `;
    sheetEl.hidden = false;
    sheetBackdrop.hidden = false;
  }

  function closeSheet() {
    sheetEl.hidden = true;
    sheetBackdrop.hidden = true;
  }

  drawerBackdrop.addEventListener('click', closeDrawer);
  sheetBackdrop.addEventListener('click', closeSheet);

  function openDigitalIdSheet() {
    const avatar = getAvatarForUser(state.user) || '/icons/pwa-192x192.png';
    const idCode = state.user.staff_id || state.user.admission_number || state.user.referral_code || 'Not assigned';
    openSheet(
      'Digital Identity Card',
      `<div class="id-card">
        <div class="id-card-head">
          <img src="${esc(avatar)}" alt="${esc(state.user.name)}" />
          <div>
            <div style="font-size:15px;font-weight:500;">${esc(state.user.name)}</div>
            <div style="font-size:12px;color:rgba(255,255,255,0.78);">${esc(state.user.title || state.user.role)}</div>
          </div>
        </div>
        <div class="id-card-body">
          <div class="id-meta">
            <div>School<strong>${esc(state.tenant?.name || 'EduCoreNG Platform')}</strong></div>
            <div>ID Number<strong class="tnum">${esc(idCode)}</strong></div>
            <div>Status<strong style="color:var(--emerald);">Verified active</strong></div>
          </div>
          <svg width="78" height="78" viewBox="0 0 21 21" aria-label="Verification QR code" style="border:1px solid var(--border);border-radius:8px;padding:4px;background:#fff;flex-shrink:0;">
            <rect x="0" y="0" width="7" height="7" fill="#102A4C"/><rect x="1" y="1" width="5" height="5" fill="#fff"/><rect x="2" y="2" width="3" height="3" fill="#102A4C"/>
            <rect x="14" y="0" width="7" height="7" fill="#102A4C"/><rect x="15" y="1" width="5" height="5" fill="#fff"/><rect x="16" y="2" width="3" height="3" fill="#102A4C"/>
            <rect x="0" y="14" width="7" height="7" fill="#102A4C"/><rect x="1" y="15" width="5" height="5" fill="#fff"/><rect x="2" y="16" width="3" height="3" fill="#102A4C"/>
            <rect x="9" y="1" width="2" height="2" fill="#102A4C"/><rect x="11" y="3" width="2" height="2" fill="#D6A32E"/>
            <rect x="9" y="6" width="4" height="2" fill="#102A4C"/><rect x="2" y="9" width="2" height="2" fill="#102A4C"/>
            <rect x="6" y="9" width="3" height="3" fill="#102A4C"/><rect x="11" y="9" width="2" height="2" fill="#102A4C"/>
            <rect x="15" y="9" width="2" height="4" fill="#102A4C"/><rect x="18" y="10" width="2" height="2" fill="#D6A32E"/>
            <rect x="9" y="14" width="3" height="2" fill="#102A4C"/><rect x="13" y="13" width="2" height="3" fill="#102A4C"/>
            <rect x="17" y="15" width="3" height="2" fill="#102A4C"/><rect x="10" y="18" width="4" height="2" fill="#102A4C"/>
            <rect x="16" y="18" width="2" height="2" fill="#102A4C"/>
          </svg>
        </div>
      </div>`
    );
  }

  function openComposeSheet() {
    openSheet(
      'Send Announcement',
      `<form id="composeForm" style="display:flex;flex-direction:column;gap:12px;">
        <div class="field">
          <label for="msgTitle">Subject</label>
          <input class="input" id="msgTitle" required placeholder="e.g. PTA Meeting Reminder" />
        </div>
        <div class="field">
          <label for="msgAudience">Audience</label>
          <select class="select" id="msgAudience">
            <option value="All Parents & Staff">All Parents &amp; Staff</option>
            <option value="Academic Staff">Academic Staff</option>
            <option value="Parents">Parents</option>
            <option value="SSS 3 Students & Parents">SSS 3 Students &amp; Parents</option>
          </select>
        </div>
        <div class="field">
          <label for="msgBody">Message</label>
          <textarea class="textarea" id="msgBody" required placeholder="Write a clear message…"></textarea>
        </div>
        <button type="submit" class="btn-primary">Publish notice</button>
      </form>`
    );
    sheetEl.querySelector('#composeForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await api('/api/announcements', {
          method: 'POST',
          body: JSON.stringify({
            title: sheetEl.querySelector('#msgTitle').value,
            audience: sheetEl.querySelector('#msgAudience').value,
            body: sheetEl.querySelector('#msgBody').value,
          }),
        });
        const res = await api('/api/announcements');
        state.announcements = res.data || [];
        await reloadNotifications();
        showBrowserNotification(
          sheetEl.querySelector('#msgTitle').value,
          sheetEl.querySelector('#msgBody').value,
          'inbox'
        );
        closeSheet();
        toast('Announcement published');
        renderApp();
      } catch (err) {
        toast(err.message);
      }
    });
  }

  function openScoreSheet() {
    openSheet(
      'Record Score',
      `<form id="scoreForm" style="display:flex;flex-direction:column;gap:12px;">
        <div class="field">
          <label for="scStudent">Student</label>
          <select class="select" id="scStudent">
            ${state.students.map((s) => `<option value="${s.id}">${esc(s.first_name)} ${esc(s.last_name)} (${esc(s.class_name)})</option>`).join('')}
          </select>
        </div>
        <div class="field">
          <label for="scSubject">Subject</label>
          <select class="select" id="scSubject">
            ${state.subjects.map((sub) => `<option value="${esc(sub.name)}">${esc(sub.name)}</option>`).join('')}
          </select>
        </div>
        <div class="form-grid-3">
          <div class="field"><label for="scCa1">CA 1 (20)</label><input class="input tnum" id="scCa1" type="number" min="0" max="20" value="15" required /></div>
          <div class="field"><label for="scCa2">CA 2 (20)</label><input class="input tnum" id="scCa2" type="number" min="0" max="20" value="16" required /></div>
          <div class="field"><label for="scExam">Exam (60)</label><input class="input tnum" id="scExam" type="number" min="0" max="60" value="48" required /></div>
        </div>
        <button type="submit" class="btn-primary">Save score</button>
      </form>`
    );
    sheetEl.querySelector('#scoreForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const res = await api('/api/scores', {
          method: 'POST',
          body: JSON.stringify({
            student_id: Number(sheetEl.querySelector('#scStudent').value),
            subject: sheetEl.querySelector('#scSubject').value,
            ca1: Number(sheetEl.querySelector('#scCa1').value),
            ca2: Number(sheetEl.querySelector('#scCa2').value),
            exam: Number(sheetEl.querySelector('#scExam').value),
          }),
        });
        state.scores.unshift(res.data);
        await reloadNotifications();
        showBrowserNotification(
          `New ${res.data.subject} score`,
          `${res.data.student_name} scored ${res.data.total}/100 (${res.data.grade.grade_letter}).`,
          'scores'
        );
        closeSheet();
        toast(`Saved ${res.data.subject} (${res.data.total}/100 · ${res.data.grade.grade_letter})`);
        renderApp();
      } catch (err) {
        toast(err.message);
      }
    });
  }

  function openPaymentSheet(inv) {
    const group = getRoleGroup(state.user?.role);
    const isParent = group === 'parent';
    const idempKey = `pwa-${inv.id}-${Date.now()}`;
    openSheet(
      `Pay ${inv.ref}`,
      `<p style="font-size:13px;color:var(--text-muted);margin:0 0 12px;">
         ${esc(inv.student_name)} · Outstanding balance: <strong class="tnum" style="color:var(--red);">${naira(inv.outstanding)}</strong>
       </p>
       <form id="payForm" style="display:flex;flex-direction:column;gap:12px;">
         <div class="field">
           <label for="payMethod">${isParent ? 'Online Gateway' : 'Payment Channel'}</label>
           <select class="input" id="payMethod">
             <option value="paystack">Paystack (Online Checkout)</option>
             <option value="monnify">Monnify (Online Checkout)</option>
             <option value="flutterwave">Flutterwave (Online Checkout)</option>
             ${!isParent ? '<option value="cash">Cash (Bursar Desk)</option><option value="bank_transfer">Bank Transfer (Manual)</option><option value="pos">POS Terminal</option>' : ''}
           </select>
         </div>
         <div class="field">
           <label for="payAmount">Amount (₦)</label>
           <input class="input tnum" id="payAmount" type="number" min="100" max="${inv.outstanding}" value="${inv.outstanding}" required />
         </div>
         <button type="submit" class="btn-primary" id="paySubmitBtn">${isParent ? 'Continue to Online Checkout' : 'Process Payment'}</button>
       </form>`
    );
    sheetEl.querySelector('#payForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      const method = sheetEl.querySelector('#payMethod').value;
      const amount = Number(sheetEl.querySelector('#payAmount').value);
      const isOnline = ['paystack', 'monnify', 'flutterwave'].includes(method);
      const btn = sheetEl.querySelector('#paySubmitBtn');
      btn.disabled = true;
      try {
        if (isOnline) {
          const checkout = await api(`/api/fees/${inv.id}/checkout`, {
            method: 'POST',
            body: JSON.stringify({ gateway: method, amount }),
          });
          closeSheet();
          if (checkout.checkout_url) {
            window.location.href = checkout.checkout_url;
            return;
          }
          toast(`Checkout initialized (${checkout.reference})`);
          return;
        }
        const res = await api(`/api/fees/${inv.id}/pay`, {
          method: 'POST',
          headers: { 'Idempotency-Key': idempKey },
          body: JSON.stringify({ amount, gateway: method }),
        });
        const idx = state.fees.findIndex((f) => f.id === inv.id);
        if (idx >= 0) state.fees[idx] = res.data;
        if (res.summary) state.stats = res.summary;
        await reloadNotifications();
        showBrowserNotification(
          'Tuition payment recorded',
          `${naira(amount)} received for ${inv.student_name} (${inv.ref}).`,
          'payments'
        );
        closeSheet();
        toast(`Payment recorded on ${inv.ref}`);
        renderApp();
      } catch (err) {
        btn.disabled = false;
        toast(err.message);
      }
    });
  }

  function openAddStudentSheet() {
    const arms = state.classArms.length ? state.classArms : ['JSS 1 A', 'JSS 2 A', 'SSS 1 Science'];
    openSheet(
      'Enroll New Student',
      `<form id="addStudentForm" style="display:flex;flex-direction:column;gap:12px;">
        <div class="form-grid-3" style="grid-template-columns:1fr 1fr;">
          <div class="field"><label for="stFirst">First name</label><input class="input" id="stFirst" required placeholder="First name" /></div>
          <div class="field"><label for="stLast">Last name</label><input class="input" id="stLast" required placeholder="Last name" /></div>
        </div>
        <div class="form-grid-3" style="grid-template-columns:1fr 1fr;">
          <div class="field">
            <label for="stGender">Gender</label>
            <select class="select" id="stGender"><option value="Female">Female</option><option value="Male">Male</option></select>
          </div>
          <div class="field">
            <label for="stClass">Class arm</label>
            <select class="select" id="stClass">${arms.map((c) => `<option value="${esc(c)}">${esc(c)}</option>`).join('')}</select>
          </div>
        </div>
        <div class="field"><label for="stGuardian">Guardian name</label><input class="input" id="stGuardian" required placeholder="Parent or guardian" /></div>
        <div class="field"><label for="stPhone">Phone number</label><input class="input" id="stPhone" type="tel" placeholder="080..." /></div>
        <button type="submit" class="btn-primary">Enroll student</button>
      </form>`
    );
    sheetEl.querySelector('#addStudentForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const res = await api('/api/students', {
          method: 'POST',
          body: JSON.stringify({
            first_name: sheetEl.querySelector('#stFirst').value,
            last_name: sheetEl.querySelector('#stLast').value,
            gender: sheetEl.querySelector('#stGender').value,
            class_name: sheetEl.querySelector('#stClass').value,
            guardian: sheetEl.querySelector('#stGuardian').value,
            phone: sheetEl.querySelector('#stPhone').value,
          }),
        });
        state.students.unshift(res.data);
        await reloadNotifications();
        showBrowserNotification(
          'New student enrolled',
          `${res.data.first_name} ${res.data.last_name} added to ${res.data.class_name}.`,
          'classes'
        );
        closeSheet();
        toast(`Enrolled ${res.data.first_name} ${res.data.last_name}`);
        renderApp();
      } catch (err) {
        toast(err.message);
      }
    });
  }

  function openPricingSheet() {
    openSheet(
      'Subscription Estimator',
      `<form id="pricingForm" style="display:flex;flex-direction:column;gap:12px;">
        <div class="field">
          <label for="prStudents">Active student count</label>
          <input class="input tnum" id="prStudents" type="number" min="1" value="120" required />
        </div>
        <button type="submit" class="btn-primary">Calculate quote</button>
      </form>
      <div id="pricingResult" style="margin-top:14px;"></div>`
    );
    sheetEl.querySelector('#pricingForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      const count = Math.max(1, Number(sheetEl.querySelector('#prStudents').value) || 1);
      try {
        const res = await api(`/api/pricing?students=${encodeURIComponent(count)}`);
        const q = res.quote;
        sheetEl.querySelector('#pricingResult').innerHTML = `
          <div class="card">
            <div class="list-row"><div class="row-body"><div class="row-title">Termly fee</div><div class="row-sub">${q.students} active students</div></div><div class="row-val emerald">${q.isFree ? 'Free' : naira(q.termlyNgn)}</div></div>
            <div class="list-row"><div class="row-body"><div class="row-title">Annual (3 terms)</div><div class="row-sub">Standard billing rate</div></div><div class="row-val">${q.isFree ? 'Free' : naira(q.annualNgn)}</div></div>
          </div>`;
      } catch (err) {
        toast(err.message);
      }
    });
  }

  // ── Authentication Views & Actions ────────────────────────────────
  async function handleLogin(e) {
    if (e) e.preventDefault();
    state.loginError = '';
    state.loginSubmitting = true;
    renderLogin();
    try {
      await api('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email: state.loginEmail.trim(), password: state.loginPass }),
      });
      await loadAllData();
      startChatStream();
      state.activeTab = 'home';
      state.loginPass = '';
      toast(`Welcome, ${state.user.name}`);
      renderApp();
    } catch (err) {
      state.loginError = 'Invalid email or password. Please try again.';
      renderLogin();
    } finally {
      state.loginSubmitting = false;
    }
  }

  async function handleLogout() {
    closeDrawer();
    stopChatStream();
    await api('/api/auth/logout', { method: 'POST' }).catch(() => {});
    state.user = null;
    state.chatThreads = [];
    state.chatMessages = [];
    state.activeChatThreadId = null;
    state.chatUnreadCount = 0;
    state.loginError = '';
    state.loginPass = '';
    renderLogin();
  }

  function renderLogin() {
    const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
    root.innerHTML = `
      <div class="offline-banner" id="offlineBanner" ${navigator.onLine ? 'hidden' : ''}>
        Offline mode — reconnect to sign in.
      </div>
      <div class="login-screen">
        <div class="login-hero">
          <div class="login-hero-row">
            <div class="login-brand">
              <img src="/icons/pwa-192x192.png" alt="EduCoreNG" />
              <strong>Edu<span>CoreNG</span></strong>
            </div>
            <button type="button" class="login-theme-chip" id="loginThemeBtn">${isDark ? 'Light' : 'Dark'}</button>
          </div>
          <div class="login-head">
            <h1>Welcome back</h1>
            <p>Sign in with your school account to access attendance, results, fees, and messages.</p>
          </div>
        </div>

        <div class="login-body">
          <div class="login-card">
            <form id="loginForm" style="display:flex;flex-direction:column;gap:14px;">
              ${state.loginError ? `<div class="error-msg">${esc(state.loginError)}</div>` : ''}
              <div class="field">
                <label for="emailInput">Email address</label>
                <div class="input-icon-wrap">
                  <span class="input-lead">${ICONS.mail}</span>
                  <input class="input" id="emailInput" type="email" value="${esc(state.loginEmail)}" placeholder="you@school.edu.ng" required autocomplete="email" />
                </div>
              </div>
              <div class="field">
                <label for="passInput">Password</label>
                <div class="password-wrap">
                  <input class="input" id="passInput" type="${state.showPass ? 'text' : 'password'}" value="${esc(state.loginPass)}" placeholder="Enter your password" required autocomplete="current-password" />
                  <button type="button" class="password-toggle" id="togglePass" aria-label="Toggle password visibility">${ICONS.eye}</button>
                </div>
              </div>
              <div class="login-row-meta">
                <button type="button" class="text-link-btn" id="forgotPwBtn">Forgot password?</button>
              </div>
              <button type="submit" class="btn-primary" ${state.loginSubmitting ? 'disabled' : ''}>
                ${state.loginSubmitting ? 'Signing in…' : 'Sign in'}
              </button>
            </form>
          </div>

          <div class="login-help">
            Need an account? Contact your school administrator for portal access.
          </div>

          ${
            !state.isStandalone
              ? `<button type="button" class="btn-secondary" id="loginInstallBtn">${ICONS.download}<span>Install EduCoreNG App</span></button>`
              : ''
          }

          <div class="login-footer-links">
            <a href="/apply">Admissions</a>
            <a href="/privacy">Privacy</a>
            <a href="/terms">Terms</a>
          </div>
        </div>
      </div>
    `;

    root.querySelector('#emailInput').addEventListener('input', (e) => { state.loginEmail = e.target.value; });
    root.querySelector('#passInput').addEventListener('input', (e) => { state.loginPass = e.target.value; });
    root.querySelector('#togglePass').addEventListener('click', () => {
      state.showPass = !state.showPass;
      renderLogin();
    });
    root.querySelector('#loginThemeBtn').addEventListener('click', () => {
      const next = document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
      document.documentElement.setAttribute('data-theme', next);
      localStorage.setItem('educore-alpha37-theme', next);
      renderLogin();
    });
    root.querySelector('#forgotPwBtn').addEventListener('click', () => {
      openSheet(
        'Reset Password',
        `<p style="margin:0;font-size:14px;color:var(--text-muted);line-height:1.5;">
          For school security, password resets are issued by your school administrator or ICT coordinator. Please contact your school office to regain access.
        </p>`
      );
    });
    root.querySelector('#loginForm').addEventListener('submit', handleLogin);
    root.querySelector('#loginInstallBtn')?.addEventListener('click', triggerInstall);
  }

  // ── SVG Performance Bar Chart ─────────────────────────────────────
  function renderBarChart(points) {
    const max = Math.max(...points.map((p) => p.value), 1);
    const barW = 30;
    const gap = 18;
    const width = points.length * (barW + gap) + gap;
    const height = 112;
    return `
      <svg class="chart-svg" viewBox="0 0 ${width} ${height}" aria-label="Monthly referral performance">
        ${points
          .map((p, idx) => {
            const h = Math.round((p.value / max) * 70);
            const x = gap + idx * (barW + gap);
            const y = 86 - h;
            const fill = idx === points.length - 1 ? '#D6A32E' : '#102A4C';
            return `<rect x="${x}" y="${y}" width="${barW}" height="${h}" rx="7" fill="${fill}" />
                    <text x="${x + barW / 2}" y="104" text-anchor="middle" font-size="11" fill="#64748B" font-family="Inter, sans-serif">${esc(p.label)}</text>`;
          })
          .join('')}
      </svg>
    `;
  }

  // ── Screen Renderers ──────────────────────────────────────────────
  function renderStaffHome() {
    const firstName = state.user.name.split(' ')[0];
    const stats = state.stats || {};
    const isClockedIn = Boolean(state.clockedInAt);
    return `
      <div class="greeting-block">
        <h1>${getGreeting()}, ${esc(firstName)}</h1>
        <p>${esc(state.tenant?.name || 'Greenfield Academy')}</p>
      </div>

      <section class="hero-card">
        <div class="hero-top">
          <span data-academic-period>${esc(periodLabel())}</span>
          <span class="hero-gold">${isClockedIn ? 'Clocked in' : 'Ready'}</span>
        </div>
        <div class="hero-metrics">
          <div>
            <div class="hero-metric-label">Attendance</div>
            <div class="hero-metric-value">${stats.attendanceRate ?? 0}%</div>
          </div>
          <div>
            <div class="hero-metric-label">Classes</div>
            <div class="hero-metric-value">${String(stats.totalClasses ?? 0).padStart(2, '0')}</div>
          </div>
        </div>
        <div class="hero-bottom">
          <span>${isClockedIn ? `Since ${esc(state.clockedInAt)}` : new Date().toLocaleDateString('en-NG', { weekday: 'long', day: 'numeric', month: 'long' })}</span>
          <button type="button" class="hero-btn ${isClockedIn ? '' : 'gold'}" id="clockToggleBtn">
            ${isClockedIn ? 'Clock out' : 'Clock in'}
          </button>
        </div>
      </section>

      <section>
        <div class="section-head"><h2>Quick actions</h2></div>
        <div class="quick-grid">
          <button type="button" class="quick-tile" data-go-tab="attend"><span class="quick-icon">${ICONS.check}</span><span>Attend</span></button>
          <button type="button" class="quick-tile" data-go-tab="scores"><span class="quick-icon">${ICONS.score}</span><span>Scores</span></button>
          <button type="button" class="quick-tile" data-go-tab="classes"><span class="quick-icon">${ICONS.clock}</span><span>Schedule</span></button>
          <button type="button" class="quick-tile" data-go-tab="inbox"><span class="quick-icon">${ICONS.mail}</span><span>Chat</span></button>
        </div>
      </section>

      <section>
        <div class="section-head">
          <h2>Today's schedule</h2>
          <button type="button" class="text-link-btn" data-go-tab="classes">View all</button>
        </div>
        <div class="card">
          ${state.timetable
            .slice(0, 3)
            .map(
              (entry) => `<div class="list-row">
                <div class="row-time">${esc(entry.period.split('–')[0].trim())}</div>
                <div class="row-body">
                  <div class="row-title">${esc(entry.subject)}</div>
                  <div class="row-sub">${esc(entry.class_name)} · ${esc(entry.room)}</div>
                </div>
              </div>`
            )
            .join('')}
        </div>
      </section>

      <section>
        <div class="section-head">
          <h2>Recent announcements</h2>
          <button type="button" class="text-link-btn" data-go-tab="inbox">Inbox</button>
        </div>
        <div class="card">
          ${state.announcements
            .slice(0, 2)
            .map(
              (a) => `<div class="list-row">
                <div class="row-body">
                  <div class="row-title">${esc(a.title)}</div>
                  <div class="row-sub">${esc(a.audience)} · ${esc(a.date)}</div>
                </div>
              </div>`
            )
            .join('')}
        </div>
      </section>
    `;
  }

  function renderParentHome() {
    const children = [
      { id: 1, name: 'Aisha Danjuma', class_name: 'JSS 1 A', photo: '/images/alpha37/aisha.jpg', attend: 96 },
      { id: 2, name: 'Yusuf Danjuma', class_name: 'JSS 2 A', photo: '/images/alpha37/yusuf.jpg', attend: 91 },
    ];
    const active = children[state.selectedChildIdx] || children[0];
    const childInvoice = state.fees.find((f) => f.student_id === active.id) || state.fees[0];
    const childScores = state.scores.filter((s) => s.student_id === active.id).slice(0, 3);
    const outstanding = childInvoice ? childInvoice.outstanding : 0;

    return `
      <div class="greeting-block">
        <h1>${getGreeting()}, ${esc(state.user.name.split(' ')[0])}</h1>
        <p>${esc(state.tenant?.name || 'Greenfield Academy')} · Parent Portal</p>
      </div>

      <section class="child-carousel" aria-label="Children">
        ${children
          .map(
            (c, idx) => `<button type="button" class="child-chip ${idx === state.selectedChildIdx ? 'active' : ''}" data-child-idx="${idx}">
              <img src="${esc(c.photo)}" alt="${esc(c.name)}" />
              <div><strong>${esc(c.name)}</strong><span>${esc(c.class_name)}</span></div>
            </button>`
          )
          .join('')}
      </section>

      <section class="hero-card">
        <div class="hero-top">
          <span>Fee summary · ${esc(active.name)}</span>
          <span class="hero-gold">${outstanding > 0 ? 'Balance due' : 'Cleared'}</span>
        </div>
        <div class="hero-metrics">
          <div>
            <div class="hero-metric-label">Outstanding</div>
            <div class="hero-metric-value">${naira(outstanding)}</div>
          </div>
          <div>
            <div class="hero-metric-label">Attendance</div>
            <div class="hero-metric-value">${active.attend}%</div>
          </div>
        </div>
        <div class="hero-bottom">
          <span>${esc(childInvoice ? childInvoice.ref : 'No active invoice')}</span>
          ${outstanding > 0
            ? `<button type="button" class="hero-btn gold" data-pay-inv="${childInvoice.id}">Pay now</button>`
            : `<button type="button" class="hero-btn" data-go-tab="payments">History</button>`}
        </div>
      </section>

      <section class="card card-pad">
        <div class="section-head" style="margin-bottom:8px;">
          <h2 style="font-size:14px;">Attendance progress</h2>
          <span class="tnum" style="font-size:13px;font-weight:500;color:var(--emerald);">${active.attend}%</span>
        </div>
        <div class="progress-track"><div class="progress-fill" style="width:${active.attend}%;"></div></div>
        <div style="margin-top:6px;font-size:12px;color:var(--text-muted);"><span data-academic-period>${esc(periodLabel())}</span> · Consistent punctuality</div>
      </section>

      <section>
        <div class="section-head">
          <h2>Latest performance</h2>
          <button type="button" class="text-link-btn" data-go-tab="children">Full results</button>
        </div>
        <div class="card">
          ${(childScores.length ? childScores : state.scores.slice(0, 3))
            .map(
              (sc) => `<div class="list-row">
                <div class="row-body">
                  <div class="row-title">${esc(sc.subject)}</div>
                  <div class="row-sub">CA ${sc.ca1 + sc.ca2} · Exam ${sc.exam}</div>
                </div>
                <div class="row-val ${sc.grade?.is_pass_grade ? 'emerald' : 'red'}">${sc.total} · ${esc(sc.grade?.grade_letter || '—')}</div>
              </div>`
            )
            .join('')}
        </div>
      </section>
    `;
  }

  function renderAgentHome() {
    const a = state.agentSummary || { availableCommission: 0, pendingCommission: 0, activeSchools: 0, conversionRate: 0, monthlyTrend: [], transactions: [], referralUrl: 'https://educore.ng/apply' };
    return `
      <div class="greeting-block">
        <h1>${getGreeting()}, ${esc(state.user.name.split(' ')[0])}</h1>
        <p>Partner Referral Agent · Code ${esc(a.referralCode || 'EDU-TB42')}</p>
      </div>

      <section class="hero-card">
        <div class="hero-top">
          <span>Partner wallet</span>
          <span class="hero-gold">${a.activeSchools} active schools</span>
        </div>
        <div class="hero-metrics">
          <div>
            <div class="hero-metric-label">Available</div>
            <div class="hero-metric-value">${naira(a.availableCommission)}</div>
          </div>
          <div>
            <div class="hero-metric-label">Pending</div>
            <div class="hero-metric-value">${naira(a.pendingCommission)}</div>
          </div>
        </div>
        <div class="hero-bottom">
          <span>Conversion rate: ${a.conversionRate}%</span>
          <button type="button" class="hero-btn gold" id="copyRefHeroBtn">${ICONS.link}<span>Copy link</span></button>
        </div>
      </section>

      <section class="card card-pad">
        <div class="section-head" style="margin-bottom:8px;">
          <h2 style="font-size:14px;">Share referral link</h2>
        </div>
        <div class="copy-box">
          <span>${esc(a.referralUrl)}</span>
          <button type="button" class="btn-primary btn-sm" id="copyRefBtn">Copy</button>
        </div>
      </section>

      <section class="card">
        <button type="button" class="notif-row ${state.chatUnreadCount > 0 ? 'unread' : ''}" data-go-tab="chat">
          <span class="notif-dot ${state.chatUnreadCount > 0 ? 'unread' : ''}"></span>
          <div class="row-body">
            <div class="row-title">Partner support chat</div>
            <div class="row-sub">${state.chatUnreadCount > 0 ? `${state.chatUnreadCount} unread message(s) from Onboarding Desk` : 'Message EduCoreNG Operations in real time'}</div>
          </div>
          ${state.chatUnreadCount > 0 ? `<span class="chat-unread-count">${state.chatUnreadCount}</span>` : `<span class="status-text ok">Open</span>`}
        </button>
      </section>

      <section class="card card-pad">
        <div class="section-head">
          <h2>Referral performance</h2>
          <span class="status-text ok">+18% QoQ</span>
        </div>
        ${renderBarChart(a.monthlyTrend || [])}
      </section>

      <section>
        <div class="section-head">
          <h2>Recent transactions</h2>
          <button type="button" class="text-link-btn" data-go-tab="earnings">All payouts</button>
        </div>
        <div class="card">
          ${(a.transactions || [])
            .map(
              (tx) => `<div class="list-row">
                <div class="row-body">
                  <div class="row-title">${esc(tx.school)}</div>
                  <div class="row-sub">${esc(tx.id)} · ${esc(tx.date)}</div>
                </div>
                <div style="text-align:right;">
                  <div class="row-val ${tx.status === 'paid' ? 'emerald' : 'amber'}">${naira(tx.amount)}</div>
                  <div class="status-text ${tx.status === 'paid' ? 'ok' : 'warn'}">${esc(tx.status)}</div>
                </div>
              </div>`
            )
            .join('')}
        </div>
      </section>
    `;
  }

  function renderAgentReferrals() {
    const a = state.agentSummary || { referralCode: 'EDU-TB42', referralUrl: 'https://educore.ng/apply', activeSchools: 0, conversionRate: 0 };
    const schools = state.tenants || [];
    return `
      <div class="section-head">
        <h2>Referred schools</h2>
        <span class="status-text ok tnum">${schools.length} total</span>
      </div>
      <section class="hero-card">
        <div class="hero-top">
          <span>Partner pipeline</span>
          <span class="hero-gold">${esc(a.referralCode || '')}</span>
        </div>
        <div class="hero-metrics">
          <div>
            <div class="hero-metric-label">Active schools</div>
            <div class="hero-metric-value">${a.activeSchools ?? schools.length}</div>
          </div>
          <div>
            <div class="hero-metric-label">Conversion rate</div>
            <div class="hero-metric-value">${a.conversionRate ?? 0}%</div>
          </div>
        </div>
        <div class="hero-bottom">
          <span>Share link to onboard schools</span>
          <button type="button" class="hero-btn gold" id="copyRefHeroBtn">${ICONS.link}<span>Copy link</span></button>
        </div>
      </section>
      <div class="card">
        ${schools.length === 0
          ? '<div class="empty-state">No referred schools yet. Share your link to begin onboarding schools.</div>'
          : schools.map((t) => `<div class="list-row">
              <div class="row-body">
                <div class="row-title">${esc(t.name)}</div>
                <div class="row-sub">${esc(t.address || t.subdomain || '')}</div>
              </div>
              <span class="status-text ${t.status === 'active' ? 'ok' : 'warn'}">${esc(t.status || 'active')}</span>
            </div>`).join('')}
      </div>
    `;
  }

  function renderAgentEarnings() {
    const a = state.agentSummary || { availableCommission: 0, pendingCommission: 0, activeSchools: 0, transactions: [] };
    const txns = a.transactions || [];
    return `
      <div class="section-head">
        <h2>Earnings &amp; payouts</h2>
        <span class="status-text ok tnum">${txns.length} records</span>
      </div>
      <section class="hero-card">
        <div class="hero-top">
          <span>Commission wallet</span>
          <span class="hero-gold">${a.activeSchools ?? 0} active schools</span>
        </div>
        <div class="hero-metrics">
          <div>
            <div class="hero-metric-label">Available</div>
            <div class="hero-metric-value">${naira(a.availableCommission)}</div>
          </div>
          <div>
            <div class="hero-metric-label">Pending</div>
            <div class="hero-metric-value">${naira(a.pendingCommission)}</div>
          </div>
        </div>
      </section>
      <div class="section-head"><h2>Commission ledger</h2></div>
      <div class="card">
        ${txns.length === 0
          ? '<div class="empty-state">Commission payouts will appear here once settled.</div>'
          : txns.map((tx) => `<div class="list-row">
              <div class="row-body">
                <div class="row-title">${esc(tx.school)}</div>
                <div class="row-sub">${esc(tx.id)} · ${esc(tx.date)}</div>
              </div>
              <div style="text-align:right;">
                <div class="row-val ${tx.status === 'paid' ? 'emerald' : 'amber'}">${naira(tx.amount)}</div>
                <div class="status-text ${tx.status === 'paid' ? 'ok' : 'warn'}">${esc(tx.status)}</div>
              </div>
            </div>`).join('')}
      </div>
    `;
  }

  function renderSuperAdminHome() {
    const stats = state.stats || {};
    const funnel = [
      { label: 'Website visitors', count: '1,240', pct: 100 },
      { label: 'School demos booked', count: '186', pct: 62 },
      { label: 'Onboarded tenants', count: String(state.tenants.length || 3), pct: 34 },
    ];
    return `
      <div class="greeting-block">
        <h1>Platform Overview</h1>
        <p>EduCoreNG Multi-Tenant Operations</p>
      </div>

      <section class="hero-card">
        <div class="hero-top">
          <span>Subscription &amp; fees pulse</span>
          <span class="hero-gold">${state.tenants.length} schools</span>
        </div>
        <div class="hero-metrics">
          <div>
            <div class="hero-metric-label">Collected</div>
            <div class="hero-metric-value">${naira(stats.totalCollected)}</div>
          </div>
          <div>
            <div class="hero-metric-label">Collection rate</div>
            <div class="hero-metric-value">${stats.collectionRate ?? 0}%</div>
          </div>
        </div>
        <div class="hero-bottom">
          <span>${stats.activeStudents ?? 0} students in active demo tenant</span>
          <button type="button" class="hero-btn gold" data-go-tab="schools">Schools</button>
        </div>
      </section>

      <div class="kpi-2">
        <div class="kpi-tile"><label>Pending admissions</label><strong>${stats.pendingAdmissions ?? 0}</strong></div>
        <div class="kpi-tile"><label>Attendance today</label><strong style="color:var(--emerald);">${stats.attendanceRate ?? 0}%</strong></div>
      </div>

      <section class="card card-pad">
        <div class="section-head"><h2 style="font-size:15px;">Conversion funnel</h2></div>
        <div style="display:flex;flex-direction:column;gap:12px;">
          ${funnel
            .map(
              (f, i) => `<div>
                <div style="display:flex;justify-content:space-between;font-size:13px;margin-bottom:5px;">
                  <span>${esc(f.label)}</span><strong class="tnum" style="font-weight:500;">${esc(f.count)}</strong>
                </div>
                <div class="progress-track"><div class="progress-fill ${i === 1 ? 'navy' : i === 2 ? 'gold' : ''}" style="width:${f.pct}%;"></div></div>
              </div>`
            )
            .join('')}
        </div>
      </section>

      <section>
        <div class="section-head">
          <h2>Registered schools</h2>
          <button type="button" class="text-link-btn" data-go-tab="schools">View all</button>
        </div>
        <div class="card">
          ${state.tenants
            .map(
              (t) => `<div class="list-row">
                <div class="row-body">
                  <div class="row-title">${esc(t.name)}</div>
                  <div class="row-sub">${esc(t.subdomain)}.educore.ng · Cap ${t.students_capacity}</div>
                </div>
                <span class="status-text ok">${esc(t.status)}</span>
              </div>`
            )
            .join('')}
        </div>
      </section>
    `;
  }

  function renderAttendanceTab() {
    const presentCount = state.attendance.filter((r) => r.status !== 'absent').length;
    const absentCount = state.attendance.filter((r) => r.status === 'absent').length;
    const sessionLabel = state.attendanceSession === 'afternoon' ? 'Afternoon' : 'Morning';
    return `
      <div class="section-head">
        <h2>Attendance register</h2>
        <span class="status-text muted tnum">${esc(state.attendanceDate)}</span>
      </div>
      <div class="mark-group" style="display:flex;gap:8px;margin-bottom:10px;" role="group" aria-label="Attendance session">
        <button type="button" class="mark-btn ${state.attendanceSession === 'morning' ? 'active present' : ''}" style="flex:1;" data-att-session="morning">Morning session</button>
        <button type="button" class="mark-btn ${state.attendanceSession === 'afternoon' ? 'active present' : ''}" style="flex:1;" data-att-session="afternoon">Afternoon session</button>
      </div>
      <div class="kpi-2">
        <div class="kpi-tile"><label>Present</label><strong style="color:var(--emerald);">${presentCount}</strong></div>
        <div class="kpi-tile"><label>Absent</label><strong style="color:var(--red);">${absentCount}</strong></div>
      </div>
      <div class="card">
        ${state.attendance
          .map(
            (r) => `<div class="list-row">
              <div class="row-body">
                <div class="row-title">${esc(r.first_name)} ${esc(r.last_name)}</div>
                <div class="row-sub">${esc(r.class_name)} · ${esc(r.admission_no)}</div>
              </div>
              <div class="mark-group" role="group" aria-label="Attendance for ${esc(r.first_name)}">
                <button type="button" class="mark-btn present ${r.status !== 'absent' ? 'active' : ''}" data-att-id="${r.id}" data-att-status="present">Present</button>
                <button type="button" class="mark-btn absent ${r.status === 'absent' ? 'active' : ''}" data-att-id="${r.id}" data-att-status="absent">Absent</button>
              </div>
            </div>`
          )
          .join('')}
      </div>
      <button type="button" class="btn-primary" id="saveAttendanceBtn">Save ${sessionLabel} roll call</button>
    `;
  }

  function renderClassesTab() {
    const q = state.studentSearch.trim().toLowerCase();
    const filtered = state.students.filter(
      (s) => !q || `${s.first_name} ${s.last_name} ${s.class_name} ${s.admission_no}`.toLowerCase().includes(q)
    );
    const group = getRoleGroup(state.user.role);
    return `
      <div class="section-head">
        <h2>Classes &amp; roster</h2>
        ${group === 'staff' ? `<button type="button" class="btn-primary btn-sm" id="addStudentBtn">${ICONS.plus}<span>Enroll</span></button>` : `<span class="status-text muted tnum">${filtered.length} students</span>`}
      </div>
      <div class="search-bar">
        ${ICONS.search}
        <input class="input" id="studentSearchInput" placeholder="Search name, class, or ID…" value="${esc(state.studentSearch)}" />
      </div>
      <div class="card">
        ${filtered.length
          ? filtered
              .map(
                (s) => `<div class="list-row">
                  <div class="row-body">
                    <div class="row-title">${esc(s.first_name)} ${esc(s.last_name)}</div>
                    <div class="row-sub">${esc(s.class_name)} · ${esc(s.admission_no)}</div>
                  </div>
                  <span class="status-text ok">${esc(s.status)}</span>
                </div>`
              )
              .join('')
          : `<div class="empty-state">No students match "${esc(state.studentSearch)}".</div>`}
      </div>
      <div class="section-head"><h2>Weekly timetable</h2></div>
      <div class="card">
        ${state.timetable
          .map(
            (t) => `<div class="list-row">
              <div class="row-time">${esc(t.day.slice(0, 3))}</div>
              <div class="row-body">
                <div class="row-title">${esc(t.subject)}</div>
                <div class="row-sub">${esc(t.period)} · ${esc(t.class_name)} · ${esc(t.room)}</div>
              </div>
            </div>`
          )
          .join('')}
      </div>
    `;
  }

  function renderScoresTab() {
    const group = getRoleGroup(state.user.role);
    return `
      <div class="section-head">
        <h2>Scorebook &amp; Assessment</h2>
        ${group === 'staff' ? `<button type="button" class="btn-primary btn-sm" id="addScoreBtn">${ICONS.plus}<span>Add</span></button>` : ''}
      </div>
      <div class="card">
        ${state.scores
          .map(
            (sc) => `<div class="list-row">
              <div class="row-body">
                <div class="row-title">${esc(sc.subject)}</div>
                <div class="row-sub">${esc(sc.student_name)} · ${esc(sc.class_name)} (CA ${sc.ca1 + sc.ca2} · Exam ${sc.exam})</div>
              </div>
              <div style="text-align:right;">
                <div class="row-val ${sc.grade?.is_pass_grade ? 'emerald' : 'red'}">${sc.total}</div>
                <div class="status-text ${sc.grade?.is_pass_grade ? 'ok' : 'err'}">${esc(sc.grade?.grade_letter || '—')}</div>
              </div>
            </div>`
          )
          .join('')}
      </div>
    `;
  }

  function renderPaymentsTab() {
    const stats = state.stats || {};
    return `
      <div class="section-head"><h2>Fees &amp; invoices</h2></div>
      <section class="hero-card">
        <div class="hero-top"><span>Termly collection summary</span><span class="hero-gold">${stats.collectionRate ?? 0}%</span></div>
        <div class="hero-metrics">
          <div><div class="hero-metric-label">Collected</div><div class="hero-metric-value">${naira(stats.totalCollected)}</div></div>
          <div><div class="hero-metric-label">Outstanding</div><div class="hero-metric-value">${naira(stats.totalOutstanding)}</div></div>
        </div>
      </section>
      <div class="card">
        ${state.fees
          .map(
            (inv) => `<div class="list-row">
              <div class="row-body">
                <div class="row-title">${esc(inv.student_name)}</div>
                <div class="row-sub">${esc(inv.ref)} · ${esc(inv.class_name)} · Due ${esc(inv.due_date)}</div>
              </div>
              <div style="text-align:right;">
                <div class="row-val ${inv.outstanding > 0 ? 'red' : 'emerald'}">${inv.outstanding > 0 ? naira(inv.outstanding) : 'Paid'}</div>
                ${inv.outstanding > 0
                  ? `<button type="button" class="text-link-btn" style="font-size:12px;" data-pay-inv="${inv.id}">Record pay</button>`
                  : `<div class="status-text ok">Cleared</div>`}
              </div>
            </div>`
          )
          .join('')}
      </div>
    `;
  }

  function renderNotificationsTab() {
    return `
      <div class="section-head">
        <h2>Notifications</h2>
        ${state.unreadCount > 0 ? `<button type="button" class="text-link-btn" id="markAllReadBtn">Mark all read</button>` : `<span class="status-text muted">All caught up</span>`}
      </div>
      <div class="card">
        ${state.notifications.length
          ? state.notifications
              .map(
                (n) => `<button type="button" class="notif-row ${n.read ? '' : 'unread'}" data-notif-id="${n.id}" data-notif-tab="${esc(n.target_tab || 'inbox')}">
                  <span class="notif-dot ${n.read ? '' : 'unread'}"></span>
                  <div class="row-body">
                    <div class="notif-meta">
                      <span class="notif-channel">${esc(channelLabel(n.channel))}</span>
                      <span class="notif-time">${esc(formatNotifTime(n.created_at))}</span>
                    </div>
                    <div class="row-title">${esc(n.title)}</div>
                    <div class="row-sub">${esc(n.body)}</div>
                  </div>
                </button>`
              )
              .join('')
          : `<div class="empty-state">No notifications yet. School updates will appear here.</div>`}
      </div>
    `;
  }

  function renderChatTab() {
    const active = state.chatThreads.find((t) => t.id === state.activeChatThreadId);
    if (active) {
      return `
        <div class="chat-header">
          <button type="button" class="chat-back-btn" id="chatBackBtn" aria-label="Back to conversations">←</button>
          <div class="row-body">
            <div class="row-title">${esc(active.title)}</div>
            <div class="row-sub">${esc(active.subtitle || 'Live partner support')}</div>
          </div>
        </div>
        <div class="chat-thread-body">
          ${state.chatMessages.length
            ? state.chatMessages
                .map((m) => {
                  const mine = m.sender_id === state.user.id;
                  return `<div class="chat-bubble ${mine ? 'outgoing' : 'incoming'}">
                    ${!mine ? `<div class="chat-sender">${esc(m.sender_name)}</div>` : ''}
                    <div>${esc(m.body)}</div>
                    <div class="chat-ts">${esc(String(m.created_at || '').slice(11, 16))}</div>
                  </div>`;
                })
                .join('')
            : `<div class="empty-state">No messages yet. Start the conversation below.</div>`}
        </div>
        <form class="chat-composer" id="chatSendForm">
          <input class="input" id="chatDraftInput" placeholder="Write a message…" required autocomplete="off" />
          <button type="submit" class="btn-primary btn-sm">Send</button>
        </form>
      `;
    }

    return `
      <div class="section-head">
        <h2>Partner chat</h2>
        <button type="button" class="btn-primary btn-sm" id="newChatBtn">${ICONS.plus}<span>New</span></button>
      </div>
      <div class="card">
        ${state.chatThreads.length
          ? state.chatThreads
              .map(
                (t) => `<button type="button" class="notif-row ${t.unread_count > 0 ? 'unread' : ''}" data-chat-thread-id="${t.id}">
                  <span class="notif-dot ${t.unread_count > 0 ? 'unread' : ''}"></span>
                  <div class="row-body">
                    <div class="notif-meta">
                      <span class="notif-channel">${esc(t.title)}</span>
                      <span class="notif-time">${esc(formatNotifTime(t.last_message_at))}</span>
                    </div>
                    <div class="row-sub">${esc(t.last_message || t.subtitle)}</div>
                  </div>
                  ${t.unread_count > 0 ? `<span class="chat-unread-count">${t.unread_count}</span>` : ''}
                </button>`
              )
              .join('')
          : `<div class="empty-state">No conversations yet. Tap New to message the Onboarding Desk.</div>`}
      </div>
    `;
  }

  function renderInboxTab() {
    const group = getRoleGroup(state.user.role);
    return `
      <div class="section-head">
        <h2>Inbox &amp; notices</h2>
        <div style="display:flex;gap:8px;">
          ${(group === 'agent' || group === 'super_admin')
            ? `<button type="button" class="btn-secondary btn-sm" data-go-tab="chat">${state.chatUnreadCount > 0 ? `Chat (${state.chatUnreadCount})` : 'Live chat'}</button>`
            : ''}
          <button type="button" class="btn-primary btn-sm" id="composeMsgBtn">${ICONS.plus}<span>New</span></button>
        </div>
      </div>
      <div class="card">
        ${state.announcements
          .map(
            (a) => `<div class="list-row" style="align-items:flex-start;">
              <div class="row-body">
                <div class="row-title">${esc(a.title)}</div>
                <div class="row-sub" style="margin-top:4px;color:var(--text);opacity:0.86;">${esc(a.body)}</div>
                <div class="row-sub" style="margin-top:6px;">${esc(a.author)} · ${esc(a.audience)} · ${esc(a.date)}</div>
              </div>
            </div>`
          )
          .join('')}
      </div>
    `;
  }

  function renderSchoolsTab() {
    return `
      <div class="section-head">
        <h2>Registered schools</h2>
        <span class="status-text muted tnum">${state.tenants.length} active</span>
      </div>
      <div class="card">
        ${state.tenants
          .map(
            (t) => `<div class="list-row">
              <div class="row-body">
                <div class="row-title">${esc(t.name)}</div>
                <div class="row-sub">${esc(t.address)}</div>
                <div class="row-sub">${esc(t.current_term)} ${esc(t.current_session)} · Cap ${t.students_capacity}</div>
              </div>
              <span class="status-text ok">${esc(t.status)}</span>
            </div>`
          )
          .join('')}
      </div>
      <div class="section-head"><h2>Admissions queue</h2></div>
      <div class="card">
        ${state.admissions
          .map(
            (adm) => `<div class="list-row">
              <div class="row-body">
                <div class="row-title">${esc(adm.applicant_name)}</div>
                <div class="row-sub">${esc(adm.ref)} · ${esc(adm.target_class)} · ${esc(adm.guardian_name)}</div>
              </div>
              <select class="select" style="width:auto;min-height:36px;padding:4px 8px;font-size:12px;" data-adm-id="${adm.id}">
                ${['pending', 'shortlisted', 'admitted', 'rejected']
                  .map((st) => `<option value="${st}" ${adm.status === st ? 'selected' : ''}>${st}</option>`)
                  .join('')}
              </select>
            </div>`
          )
          .join('')}
      </div>
    `;
  }

  function renderProfileTab() {
    const avatar = getAvatarForUser(state.user);
    const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
    return `
      <div class="card card-pad" style="display:flex;align-items:center;gap:14px;">
        <div class="drawer-avatar" style="width:56px;height:56px;background:var(--soft-blue);color:var(--navy);">
          ${avatar ? `<img src="${esc(avatar)}" alt="${esc(state.user.name)}" />` : esc(state.user.name.slice(0, 1))}
        </div>
        <div style="min-width:0;">
          <div style="font-size:16px;font-weight:500;">${esc(state.user.name)}</div>
          <div style="font-size:13px;color:var(--text-muted);">${esc(state.user.title || state.user.role)}</div>
          <div style="font-size:12px;color:var(--text-muted);">${esc(state.user.email)}</div>
        </div>
      </div>

      <div class="card">
        <div class="list-row">
          <div class="row-body"><div class="row-title">Dark appearance</div><div class="row-sub">Alpha37 Navy night theme</div></div>
          <button type="button" class="switch ${isDark ? 'on' : ''}" id="profileThemeSwitch" aria-label="Toggle dark appearance"></button>
        </div>
        <button type="button" class="list-row" id="profileNotifBtn" style="width:100%;border:none;border-top:1px solid var(--border-subtle);background:transparent;text-align:left;">
          <div class="row-body"><div class="row-title">Push alerts</div><div class="row-sub">${
            state.notifPermission === 'granted'
              ? 'Browser alerts active for school updates'
              : state.notifPermission === 'denied'
                ? 'Blocked in browser settings'
                : 'Enable instant school update alerts'
          }</div></div>
          <span class="status-text ${state.notifPermission === 'granted' ? 'ok' : state.notifPermission === 'denied' ? 'err' : 'muted'}">${
            state.notifPermission === 'granted' ? 'Enabled' : state.notifPermission === 'denied' ? 'Blocked' : 'Enable'
          }</span>
        </button>
        <button type="button" class="list-row" id="profileIdBtn" style="width:100%;border:none;border-top:1px solid var(--border-subtle);background:transparent;text-align:left;">
          <div class="row-body"><div class="row-title">Digital Identity Card</div><div class="row-sub">Show QR-verified ID card</div></div>
          <span class="status-text muted">View</span>
        </button>
        ${!state.isStandalone
          ? `<button type="button" class="list-row" id="profileInstallBtn" style="width:100%;border:none;border-top:1px solid var(--border-subtle);background:transparent;text-align:left;">
              <div class="row-body"><div class="row-title">Install EduCoreNG App</div><div class="row-sub">Add to Android or iOS home screen</div></div>
              <span class="status-text ok">Install</span>
            </button>`
          : `<div class="list-row"><div class="row-body"><div class="row-title">Installed app</div><div class="row-sub">Running in standalone mode</div></div><span class="status-text ok">Active</span></div>`}
        <a class="list-row" href="/dashboard" style="text-decoration:none;color:inherit;">
          <div class="row-body"><div class="row-title">Open Web ERP</div><div class="row-sub">Desktop multi-column workspace</div></div>
          <span class="status-text muted">Open</span>
        </a>
      </div>

      <button type="button" class="btn-secondary btn-danger" id="profileLogoutBtn">Sign out</button>
    `;
  }

  function renderMainContent() {
    const group = getRoleGroup(state.user.role);
    const tab = state.activeTab;

    if (tab === 'chat') return renderChatTab();
    if (tab === 'notifications') return renderNotificationsTab();
    if (tab === 'inbox') return renderInboxTab();
    if (tab === 'profile') return renderProfileTab();
    if (tab === 'attend') return renderAttendanceTab();
    if (tab === 'classes') return renderClassesTab();
    if (tab === 'scores') return renderScoresTab();
    if (tab === 'payments') return renderPaymentsTab();
    if (tab === 'earnings') return renderAgentEarnings();
    if (tab === 'children') return renderScoresTab();
    if (tab === 'referrals') return renderAgentReferrals();
    if (tab === 'schools' || tab === 'analytics') return renderSchoolsTab();

    // Home / Overview tab
    if (group === 'parent') return renderParentHome();
    if (group === 'agent') return renderAgentHome();
    if (group === 'super_admin') return renderSuperAdminHome();
    if (group === 'student') return renderParentHome();
    return renderStaffHome();
  }

  function bindHandlers() {
    root.querySelector('#menuBtn')?.addEventListener('click', openDrawer);
    root.querySelector('#bellBtn')?.addEventListener('click', () => {
      state.activeTab = 'notifications';
      renderApp();
    });
    root.querySelector('#markAllReadBtn')?.addEventListener('click', async () => {
      state.notifications = state.notifications.map((n) => ({ ...n, read: true }));
      state.unreadCount = 0;
      renderApp();
      await api('/api/notifications/read-all', { method: 'POST' }).catch(() => {});
      toast('All notifications marked as read');
    });
    root.querySelectorAll('[data-notif-id]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const id = Number(btn.dataset.notifId);
        const tab = btn.dataset.notifTab || 'inbox';
        const target = state.notifications.find((n) => n.id === id);
        if (target && !target.read) {
          target.read = true;
          state.unreadCount = state.notifications.filter((n) => !n.read).length;
          api(`/api/notifications/${id}/read`, { method: 'POST' }).catch(() => {});
        }
        if (tab && tab !== 'notifications') state.activeTab = tab;
        renderApp();
      });
    });
    root.querySelectorAll('[data-chat-thread-id]').forEach((btn) => {
      btn.addEventListener('click', () => {
        openChatThread(Number(btn.dataset.chatThreadId));
      });
    });
    root.querySelector('#chatBackBtn')?.addEventListener('click', () => {
      state.activeChatThreadId = null;
      state.chatMessages = [];
      renderApp();
    });
    root.querySelector('#newChatBtn')?.addEventListener('click', openNewChatSheet);
    root.querySelector('#chatSendForm')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const input = root.querySelector('#chatDraftInput');
      const body = input ? input.value.trim() : '';
      if (!body || !state.activeChatThreadId) return;
      input.value = '';
      try {
        const res = await api(`/api/chat/threads/${state.activeChatThreadId}/messages`, {
          method: 'POST',
          body: JSON.stringify({ body, client_id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}` }),
        });
        if (res.data && !state.chatMessages.some((m) => m.id === res.data.id)) {
          state.chatMessages.push(res.data);
        }
        await Promise.all([reloadChatThreads(), reloadNotifications()]);
        renderApp();
      } catch (err) {
        toast(err.message);
      }
    });
    root.querySelector('#avatarBtn')?.addEventListener('click', () => {
      state.activeTab = 'profile';
      renderApp();
    });
    root.querySelector('#refreshBtn')?.addEventListener('click', async () => {
      try {
        await loadAllData();
        toast('Refreshed');
        renderApp();
      } catch (err) {
        toast(err.message);
      }
    });
    root.querySelector('#topInstallBtn')?.addEventListener('click', triggerInstall);

    root.querySelectorAll('[data-tab]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.activeTab = btn.dataset.tab;
        renderApp();
      });
    });
    root.querySelectorAll('[data-go-tab]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.activeTab = btn.dataset.goTab;
        renderApp();
      });
    });

    root.querySelector('#clockToggleBtn')?.addEventListener('click', () => {
      if (state.clockedInAt) {
        state.clockedInAt = null;
        localStorage.removeItem('educore-clock-in');
        toast('Clocked out');
      } else {
        const now = new Date().toLocaleTimeString('en-NG', { hour: '2-digit', minute: '2-digit' });
        state.clockedInAt = now;
        localStorage.setItem('educore-clock-in', now);
        toast(`Clocked in at ${now}`);
      }
      renderApp();
    });

    root.querySelectorAll('[data-child-idx]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.selectedChildIdx = Number(btn.dataset.childIdx);
        renderApp();
      });
    });

    root.querySelectorAll('[data-pay-inv]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const inv = state.fees.find((f) => f.id === Number(btn.dataset.payInv));
        if (inv) openPaymentSheet(inv);
      });
    });

    const copyHandler = async () => {
      const url = state.agentSummary?.referralUrl || 'https://educore.ng/apply';
      if (navigator.share) {
        navigator.share({ title: 'EduCoreNG School ERP', url }).catch(() => {});
      }
      try {
        await navigator.clipboard.writeText(url);
        toast('Referral link copied');
      } catch {
        toast('Copy link: ' + url);
      }
    };
    root.querySelector('#copyRefBtn')?.addEventListener('click', copyHandler);
    root.querySelector('#copyRefHeroBtn')?.addEventListener('click', copyHandler);

    root.querySelectorAll('[data-att-session]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const nextSession = btn.dataset.attSession === 'afternoon' ? 'afternoon' : 'morning';
        if (nextSession === state.attendanceSession) return;
        state.attendanceSession = nextSession;
        try {
          const att = await api(`/api/attendance?date=${encodeURIComponent(state.attendanceDate)}&session=${encodeURIComponent(state.attendanceSession)}`);
          state.attendance = att.data || [];
        } catch (err) {
          toast(err.message);
        }
        renderApp();
      });
    });

    root.querySelectorAll('[data-att-id]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const id = Number(btn.dataset.attId);
        const st = btn.dataset.attStatus;
        const row = state.attendance.find((r) => r.id === id);
        if (row) row.status = st;
        renderApp();
      });
    });

    root.querySelector('#saveAttendanceBtn')?.addEventListener('click', async () => {
      try {
        const res = await api('/api/attendance', {
          method: 'POST',
          body: JSON.stringify({
            date: state.attendanceDate,
            session: state.attendanceSession,
            records: state.attendance.map((r) => ({ student_id: r.id, status: r.status })),
          }),
        });
        if (res.stats) state.stats = res.stats;
        const sessionLabel = state.attendanceSession === 'afternoon' ? 'Afternoon' : 'Morning';
        await reloadNotifications();
        showBrowserNotification(
          `${sessionLabel} attendance saved`,
          `${res.updated} ${state.attendanceSession} mark(s) recorded for ${state.attendanceDate}.`,
          'attend'
        );
        toast(`Saved ${res.updated} ${state.attendanceSession} marks`);
        renderApp();
      } catch (err) {
        toast(err.message);
      }
    });

    const searchInput = root.querySelector('#studentSearchInput');
    if (searchInput) {
      searchInput.addEventListener('input', (e) => {
        state.studentSearch = e.target.value;
        const pos = e.target.selectionStart;
        renderApp();
        const nextInput = root.querySelector('#studentSearchInput');
        if (nextInput) {
          nextInput.focus();
          nextInput.setSelectionRange(pos, pos);
        }
      });
    }

    root.querySelector('#addStudentBtn')?.addEventListener('click', openAddStudentSheet);
    root.querySelector('#addScoreBtn')?.addEventListener('click', openScoreSheet);
    root.querySelector('#composeMsgBtn')?.addEventListener('click', openComposeSheet);

    root.querySelectorAll('[data-adm-id]').forEach((sel) => {
      sel.addEventListener('change', async () => {
        try {
          const id = Number(sel.dataset.admId);
          await api(`/api/admissions/${id}/status`, {
            method: 'POST',
            body: JSON.stringify({ status: sel.value }),
          });
          const item = state.admissions.find((a) => a.id === id);
          if (item) {
            item.status = sel.value;
            await reloadNotifications();
            showBrowserNotification(
              'Admission status updated',
              `${item.applicant_name} is now ${sel.value}.`,
              'schools'
            );
          }
          toast(`Updated status to ${sel.value}`);
          renderApp();
        } catch (err) {
          toast(err.message);
        }
      });
    });

    root.querySelector('#profileThemeSwitch')?.addEventListener('click', toggleTheme);
    root.querySelector('#profileNotifBtn')?.addEventListener('click', requestBrowserNotifPermission);
    root.querySelector('#profileIdBtn')?.addEventListener('click', openDigitalIdSheet);
    root.querySelector('#profileInstallBtn')?.addEventListener('click', triggerInstall);
    root.querySelector('#profileLogoutBtn')?.addEventListener('click', handleLogout);
  }

  function renderApp() {
    if (!state.user) {
      renderLogin();
      return;
    }
    const group = getRoleGroup(state.user.role);
    const tabs = getNavTabs(state.user.role);
    const avatar = getAvatarForUser(state.user);

    root.innerHTML = `
      <div class="offline-banner" id="offlineBanner" ${navigator.onLine ? 'hidden' : ''}>
        Offline mode — showing saved data. Changes require a connection.
      </div>
      <header class="app-topbar">
        <div class="topbar-left">
          <button type="button" class="icon-btn" id="menuBtn" aria-label="Open navigation menu">${ICONS.menu}</button>
          <div class="topbar-title-group">
            <span class="topbar-brand">Edu<span>CoreNG</span></span>
          </div>
        </div>
        <div class="topbar-right">
          ${!state.isStandalone && state.deferredInstallPrompt
            ? `<button type="button" class="install-chip" id="topInstallBtn">${ICONS.download}<span>Install</span></button>`
            : ''}
          <button type="button" class="icon-btn" id="refreshBtn" aria-label="Refresh data">${ICONS.refresh}</button>
          <button type="button" class="icon-btn" id="bellBtn" aria-label="Notifications">
            ${ICONS.bell}
            ${state.unreadCount > 0 ? `<span class="icon-badge">${state.unreadCount > 9 ? '9+' : state.unreadCount}</span>` : ''}
          </button>
          <button type="button" class="avatar-btn" id="avatarBtn" aria-label="Profile">
            ${avatar ? `<img src="${esc(avatar)}" alt="${esc(state.user.name)}" />` : esc(state.user.name.slice(0, 1))}
          </button>
        </div>
      </header>
      <main class="app-scroll">
        ${renderMainContent()}
      </main>
      <nav class="bottom-nav" aria-label="Primary navigation">
        ${tabs
          .map(
            (t) => `<button type="button" class="nav-tab ${state.activeTab === t.id ? 'active' : ''}" data-tab="${esc(t.id)}">
              <span class="nav-indicator">${t.icon}</span>
              <span>${esc(t.label)}</span>
            </button>`
          )
          .join('')}
      </nav>
    `;
    bindHandlers();
  }

  function periodLabel() {
    return [state.tenant?.current_term, state.tenant?.current_session].filter(Boolean).join(' · ') || 'Academic period unavailable';
  }

  async function refreshPeriod() {
    const school = state.tenant;
    if (!state.user || !school || !navigator.onLine) return;
    try {
      const period = await api('/api/academic-period');
      if (school !== state.tenant || school.id !== period.tenant?.id) return;
      school.current_term = period.current_term;
      school.current_session = period.current_session;
      document.querySelectorAll('[data-academic-period]').forEach(el => {
        el.textContent = periodLabel();
      });
    } catch {
      // Retain the last known period while the server is unreachable.
    }
  }

  async function boot() {
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) refreshPeriod();
    });
    window.addEventListener('online', refreshPeriod);
    if ('serviceWorker' in navigator) {
      navigator.serviceWorker.register('/sw.js', { scope: '/' }).catch(() => {});
    }
    const hashTab = window.location.hash.replace('#', '');
    if (hashTab) state.activeTab = hashTab;

    window.addEventListener('hashchange', () => {
      const nextTab = window.location.hash.replace('#', '');
      if (nextTab && state.user) {
        state.activeTab = nextTab;
        renderApp();
      }
    });

    const minSplash = new Promise((resolve) => setTimeout(resolve, 650));
    try {
      await api('/api/auth/me');
      await Promise.all([loadAllData(), minSplash]);
      startChatStream();
      renderApp();
    } catch {
      await minSplash;
      renderLogin();
    }
    updateOfflineBanner();
  }

  boot();
})();
