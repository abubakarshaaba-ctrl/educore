self.addEventListener('push', event => {
    let message;
    try { message = event.data?.json()?.data; } catch { return; }
    if (message?.type !== 'agent_chat') return;
    const link = new URL(message.path, self.location.origin);
    if (link.origin !== self.location.origin || !/^\/(agent\/portal|super\/agents)\/chat\/(group|private)(\/\d+)?$/.test(link.pathname)) return;
    event.waitUntil(self.registration.showNotification('EduCoreNG', {
        body: 'You have a new chat message.',
        tag: message.tag,
        data: {path:link.pathname}
    }));
});

self.addEventListener('notificationclick', event => {
    event.notification.close();
    const url = new URL(event.notification.data.path, self.location.origin);
    if (url.origin !== self.location.origin) return;
    event.waitUntil((async () => {
        const windows = await self.clients.matchAll({type:'window',includeUncontrolled:true});
        const conversation = windows.find(client => client.url === url.href);
        return conversation ? conversation.focus() : self.clients.openWindow(url.href);
    })());
});
