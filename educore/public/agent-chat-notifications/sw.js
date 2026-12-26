self.addEventListener('install', event => event.waitUntil(self.skipWaiting()));
self.addEventListener('activate', event => event.waitUntil(self.clients.claim()));

function destinationURL(value) {
    try {
        const link = new URL(value, self.location.origin);
        if (link.origin !== self.location.origin) return null;
        if (/^\/agent\/portal\/(messages|earnings)$/.test(link.pathname)) return new URL(link.pathname, self.location.origin);
        if (!/^\/(agent\/portal|super\/agents)\/chat\/(group|private)(\/\d+)?$/.test(link.pathname)) return null;
        const target = new URL(link.pathname, self.location.origin);
        const agent = link.searchParams.get('agent');
        if (link.pathname === '/super/agents/chat/private' && /^\d+$/.test(agent || '')) target.searchParams.set('agent', agent);
        return target;
    } catch (_) { return null; }
}
// Bound plain-text previews; never embed HTML, attachments or receipt capabilities
// in the notification's navigation data.
function shortPreview(value, max, fallback) {
    if (typeof value !== 'string') return fallback;
    const clean = value.replace(/[\u0000-\u001f\u007f\u202a-\u202e\u2066-\u2069]/g, ' ').replace(/\s+/gu, ' ').trim();
    if (!clean) return fallback;
    const chars = Array.from(clean);
    return chars.length > max ? chars.slice(0, max - 1).join('').trimEnd() + '…' : clean;
}
self.addEventListener('push', event => {
    let payload;
    try { payload = event.data?.json(); } catch (_) { return; }
    const message = payload?.data || payload;
    if (!['agent_chat','agent_activity'].includes(message?.type)) return;
    const link = destinationURL(message.path);
    if (!link) return;
    const chat = message.type === 'agent_chat';
    const title = chat ? shortPreview(message.title, 60, 'EduCoreNG') : 'EduCoreNG';
    const body = chat ? shortPreview(message.body, 80, 'You have a new chat message.') : link.pathname.endsWith('/earnings') ? 'Your agent earnings have an update.' : 'A new agent announcement is available.';
    event.waitUntil(self.registration.showNotification(title, {
        body, tag: message.tag || 'agent-update', data: {path:link.pathname + link.search}
    }));
});
self.addEventListener('notificationclick', event => {
    event.notification.close();
    const url = destinationURL(event.notification.data?.path);
    if (!url) return;
    event.waitUntil((async () => {
        const windows = await self.clients.matchAll({type:'window',includeUncontrolled:true});
        const existing = windows.find(client => client.url === url.href);
        if (existing) return existing.focus();
        return self.clients.openWindow(url.href);
    })());
});
