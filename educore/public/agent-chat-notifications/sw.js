self.addEventListener('install', event => event.waitUntil(self.skipWaiting()));
self.addEventListener('activate', event => event.waitUntil(self.clients.claim()));

function conversationURL(value) {
    try {
        const link = new URL(value, self.location.origin);
        if (link.origin === self.location.origin &&
            /^\/(agent\/portal|super\/agents)\/chat\/(group|private)(\/\d+)?$/.test(link.pathname)) return link;
    } catch (_) { /* malformed payload */ }
    return null;
}

self.addEventListener('push', event => {
    let payload;
    try { payload = event.data?.json(); } catch (_) { return; }
    const message = payload?.data || payload;
    if (message?.type !== 'agent_chat') return;
    const link = conversationURL(message.path);
    if (!link) return;
    event.waitUntil(self.registration.showNotification('EduCoreNG Chats', {
        body: 'You have a new chat message.',
        tag: message.tag || 'agent-chat',
        data: {path:link.pathname}
    }));
});

self.addEventListener('notificationclick', event => {
    event.notification.close();
    const url = conversationURL(event.notification.data?.path);
    if (!url) return;
    event.waitUntil((async () => {
        const windows = await self.clients.matchAll({type:'window',includeUncontrolled:true});
        const conversation = windows.find(client => client.url === url.href);
        if (conversation) return conversation.focus();
        return self.clients.openWindow(url.href);
    })());
});
