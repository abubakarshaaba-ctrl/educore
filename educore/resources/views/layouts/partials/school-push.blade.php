@if(auth()->check() && auth()->user()->tenant_id && !auth()->user()->isSuperAdmin() && !session('impersonating_tenant_id'))
<div class="school-push">
    <button type="button" id="school-push-test" hidden>Send test alert</button>
    <button type="button" id="school-push-toggle" hidden>Enable school notifications</button>
    <small id="school-push-status" role="status">@if(count(array_filter(config('services.chat_push', []))) !== 5) Browser notifications are not configured on the server. @endif</small>
</div>
<style>
.school-push {display:flex;align-items:center;gap:.5rem;flex-wrap:wrap;margin-bottom:.5rem}
.school-push button {min-height:42px;padding:.4rem .8rem;margin-bottom:.5rem;border:1px solid #a5b5c1;border-radius:7px;background:white;color:#142e46;font:inherit;cursor:pointer}
</style>
@if(count(array_filter(config('services.chat_push', []))) === 5)
@push('scripts')
<script type="module">
const toggle = document.getElementById('school-push-toggle');
const test = document.getElementById('school-push-test');
const status = document.getElementById('school-push-status');
const settings = @json(config('services.chat_push'));
const endpoint = @json(route('school-push.device'));
const csrf = @json(csrf_token());
let enabled = @json((bool) session('school_push_device'));
let messaging, sdk, registration, currentToken;
async function firebase() {
    if (!messaging) {
        const [app, modules] = await Promise.all([
            import('https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js'),
            import('https://www.gstatic.com/firebasejs/10.14.1/firebase-messaging.js')
        ]);
        if (!await modules.isSupported()) throw new Error('Push notifications are not supported in this browser.');
        sdk = modules;
        messaging = sdk.getMessaging(app.initializeApp(settings, 'school-push'));
    }
}
async function save(method, token) {
    const response = await fetch(endpoint, {
        method, credentials:'same-origin',
        headers: {'Content-Type':'application/json','Accept':'application/json','X-CSRF-TOKEN':csrf},
        body:JSON.stringify({token})
    });
    if (response.ok && !response.redirected) return;
    const reply = await response.json().catch(() => null);
    if (response.status === 419 || response.status === 401 || response.redirected) throw new Error('Session expired. Reload the page and sign in again.');
    throw new Error(reply?.message && reply.message !== 'Server Error'
        ? reply.message : 'Could not register notifications. Please try again (HTTP ' + response.status + ').');
}
async function activeWorker() {
    registration = await navigator.serviceWorker.register('/school-push-notifications/sw.js', {updateViaCache:'none'});
    if (registration.active) return registration;
    const worker = registration.installing || registration.waiting;
    if (!worker) throw new Error('The notification worker could not start. Reload and retry.');
    await new Promise((resolve,reject) => {
        let timer;
        const done = () => {
            if (worker.state === 'activated' || registration.active) finish(resolve);
            else if (worker.state === 'redundant') finish(() => reject(new Error('Notification worker failed to activate.')));
        };
        function finish(callback) { clearTimeout(timer); worker.removeEventListener('statechange', done); callback(); }
        timer = setTimeout(() => finish(() => reject(new Error('Notification worker did not activate in time. Reload and retry.'))), 15000);
        worker.addEventListener('statechange', done);
        done();
    });
    return registration;
}
async function register() {
    await firebase();
    await activeWorker();
    currentToken = await sdk.getToken(messaging, {vapidKey:settings.vapidKey, serviceWorkerRegistration:registration});
    if (!currentToken) throw new Error('Firebase did not return a browser notification token.');
    await save('POST', currentToken);
}
test.onclick = async () => {
    test.disabled = true;
    try {
        const response = await fetch(@json(route('school-push.test')), {method:'POST',credentials:'same-origin',headers:{'Accept':'application/json','X-CSRF-TOKEN':csrf}});
        const reply = await response.json();
        status.textContent = reply.message || 'Test failed.';
    } catch (_) { status.textContent = 'Could not request a test alert.'; } finally { test.disabled = false; }
};
function label() { test.hidden = !enabled; toggle.textContent = enabled ? 'Disable school notifications' : 'Enable school notifications'; }
function failure(error) {
    const message = error?.message || '';
    // Never expose detailed SDK internals or registration tokens in the page.
    status.textContent = message.startsWith('Session expired') || message.startsWith('Could not register') ||
        message.startsWith('School notifications') || message.startsWith('The notification worker') ||
        message.startsWith('Notification worker') || message.startsWith('Push notifications are not supported') ||
        message.startsWith('Firebase did not return') ? message : 'Could not connect to browser push services. Check browser permissions and retry.';
}
if ('Notification' in window && 'serviceWorker' in navigator && 'PushManager' in window && window.isSecureContext) {
    toggle.hidden = false;
    label();
    toggle.onclick = async () => {
        toggle.disabled = true;
        status.textContent = 'Connecting…';
        try {
            if (enabled) {
                await save('DELETE', currentToken || null);
                if (messaging) await sdk.deleteToken(messaging).catch(() => {});
                enabled = false;
                status.textContent = 'School notifications are off on this browser.';
            } else if (await Notification.requestPermission() === 'granted') {
                await register();
                enabled = true;
                status.textContent = 'School notifications enabled. Alerts depend on the server delivery service.';
            } else {
                status.textContent = 'Allow notifications in your browser settings to receive chat alerts.';
            }
        } catch (error) {
            failure(error);
        } finally {
            toggle.disabled = false;
            label();
        }
    };
    if (enabled && Notification.permission === 'granted') {
        toggle.disabled = true;
        try {
            await register();
            status.textContent = 'School notifications are enabled.';
        } catch (error) { failure(error); }
        toggle.disabled = false;
    } else if (enabled) {
        status.textContent = 'Browser permission is blocked. Enable notifications in your browser settings.';
    }
} else {
    status.textContent = 'This browser or connection does not support background push notifications.';
}
</script>
@endpush
@endif


@endif
