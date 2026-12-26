self.addEventListener('install', event => event.waitUntil(self.skipWaiting()));
self.addEventListener('activate', event => event.waitUntil(self.clients.claim()));

function schoolURL(value) {
    try {
        const url = new URL(value, self.location.origin);
        if (url.origin === self.location.origin && /^\/school-push\/open\/(announcement|message_thread|calendar_event|attendance|exam_supervision|platform_broadcast|test)(\/\d+)?$/.test(url.pathname)) return url;
    } catch (_) {}
    return null;
}
const labels = {
    announcement:'New school announcement', platform_broadcast:'New platform announcement',
    message_thread:'New school message', calendar_event:'School calendar updated',
    attendance:'Attendance update', exam_supervision:'Exam supervision schedule',
    test:'Test notification'
};
self.addEventListener('push', event => {
    let payload;
    try { payload = event.data?.json(); } catch (_) { return; }
    const message = payload?.data || payload;
    const url = schoolURL(message?.path);
    if (message?.type !== 'school_web' || !url || !Object.hasOwn(labels, message.kind)) return;
    event.waitUntil(self.registration.showNotification('EduCoreNG', {
        body: labels[message.kind] + '. Open EduCoreNG to view.',
        tag: typeof message.tag === 'string' ? message.tag : 'school-update',
        data: {path: url.pathname}
    }));
});
self.addEventListener('notificationclick', event => {
    event.notification.close();
    const url = schoolURL(event.notification.data?.path);
    if (!url) return;
    event.waitUntil((async () => {
        const windows = await self.clients.matchAll({type:'window',includeUncontrolled:true});
        const existing = windows.find(client => client.url === url.href);
        if (existing) return existing.focus();
        return self.clients.openWindow(url.href);
    })());
});
