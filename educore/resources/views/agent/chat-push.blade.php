@if(count(array_filter(config('services.chat_push', []))) === 5)
<div class="chat-push">
    <button type="button" id="chat-push-toggle" hidden>Enable chat notifications</button>
    <small id="chat-push-status" role="status"></small>
</div>
@push('styles')
<style>
.chat-push button {min-height:42px;padding:.4rem .8rem;margin-bottom:.5rem;border:1px solid #a5b5c1;border-radius:7px;background:white;color:#142e46;font:inherit;cursor:pointer}
</style>
@endpush
@push('scripts')
<script type="module">
const toggle = document.getElementById('chat-push-toggle');
const status = document.getElementById('chat-push-status');
const settings = @json(config('services.chat_push'));
const endpoint = @json(route($agent ? 'agent.portal.chat.device' : 'super.agents.chat.device'));
const csrf = @json(csrf_token());
let enabled = @json((bool) session($agent ? 'agent_chat_device' : 'admin_chat_device'));
let messaging, sdk, registration;
async function firebase() {
    if (!messaging) {
        const [app, modules] = await Promise.all([
            import('https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js'),
            import('https://www.gstatic.com/firebasejs/10.14.1/firebase-messaging.js')
        ]);
        if (!await modules.isSupported()) throw new Error('unsupported');
        sdk = modules;
        messaging = sdk.getMessaging(app.initializeApp(settings, 'agent-chat'));
    }
}
async function save(method, token) {
    const response = await fetch(endpoint, {method, headers: {'Content-Type':'application/json','Accept':'application/json','X-CSRF-TOKEN':csrf}, body:JSON.stringify({token})});
    if (!response.ok || response.redirected) throw new Error('registration');
}
async function register() {
    await firebase();
    registration = await navigator.serviceWorker.register('/agent-chat-notifications/sw.js');
    if (!registration.active) {
        const worker = registration.installing || registration.waiting;
        if (worker && worker.state !== 'activated') await new Promise((resolve,reject) => {
            worker.addEventListener('statechange', () => {
                if (worker.state === 'activated') resolve();
                if (worker.state === 'redundant') reject(new Error('worker'));
            });
        });
    }
    const token = await sdk.getToken(messaging, {vapidKey:settings.vapidKey, serviceWorkerRegistration:registration});
    await save('POST', token);
}
function label() {
    toggle.textContent = enabled ? 'Disable chat notifications' : 'Enable chat notifications';
}
if ('Notification' in window && 'serviceWorker' in navigator && 'PushManager' in window && window.isSecureContext) {
    toggle.hidden = false;
    label();
    toggle.onclick = async () => {
        toggle.disabled = true;
        try {
            if (enabled) {
                await save('DELETE', null);
                enabled = false;
                status.textContent = 'Chat notifications are off on this browser.';
            } else if (await Notification.requestPermission() === 'granted') {
                await register();
                enabled = true;
                status.textContent = 'Chat notifications are on.';
            } else {
                status.textContent = 'Allow notifications in your browser settings to receive chat alerts.';
            }
        } catch {
            status.textContent = 'Could not update notifications. Please try again.';
        } finally {
            toggle.disabled = false;
            label();
        }
    };
    if (enabled && Notification.permission === 'granted') {
        toggle.disabled = true;
        try { await register(); } catch { status.textContent = 'Could not refresh your notification registration.'; }
        toggle.disabled = false;
    }
}
</script>
@endpush
@endif
