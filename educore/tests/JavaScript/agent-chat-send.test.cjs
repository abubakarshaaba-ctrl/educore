// Run: node --test educore/tests/JavaScript/agent-chat-send.test.cjs
const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const view = fs.readFileSync(path.resolve(__dirname, '../../resources/views/agent/chat.blade.php'), 'utf8');
const script = view.match(/<script>([\s\S]*?)<\/script>/)[1];

function setup({failFirst = false, attachment = null} = {}) {
    const requests = [], handlers = {}, retries = [];
    const node = () => ({
        dataset: {}, style: {setProperty() {}}, append() {}, remove() {},
        addEventListener(event, callback) { if (event === 'click' && this.className === 'chat-retry') retries.push(callback); },
        querySelector: () => node(), querySelectorAll: () => [],
        closest: () => room, getBoundingClientRect: () => ({top: 0, bottom: 1}),
        scrollTop: 0, scrollHeight: 0, clientHeight: 0, innerHTML: ''
    });
    const room = node();
    room.parentElement = node();
    const history = node(), viewer = node(), field = node(), form = node(), file = node(), button = node();
    field.value = attachment ? '' : 'Test message';
    field.dispatchEvent = file.dispatchEvent = () => {};
    form.querySelector = selector => selector.includes('attachment') ? file : selector.includes('_token') ? {value: 'csrf'} : button;
    form.addEventListener = (type, callback) => { handlers[type] = callback; };
    form.reset = () => { field.value = ''; attachment = null; };
    form.dispatchEvent = () => {};
    const document = {
        getElementById: id => ({'chat-history': history, 'chat-body': field, 'chat-photo-viewer': viewer}[id] || null),
        querySelector: () => form, createElement: node, addEventListener() {},
        hidden: false, visibilityState: 'visible', hasFocus: () => true
    };
    const location = {href: 'https://example.test/chat/private', search: '', reload() {}};
    class FormData {
        constructor() { this.fields = {body: field.value, attachment, _token: 'csrf'}; }
        get(key) { return this.fields[key]; }
        set(key, value) { this.fields[key] = value; }
    }
    const fetch = async (url, opts) => {
        requests.push({url, opts});
        if (opts.method === 'POST' && failFirst) {
            failFirst = false;
            return {ok: false, status: 500, json: async () => ({message: 'Server Error'})};
        }
        return {ok: true, status: 201, json: async () => ({item: {id: 1}}), text: async () => ''};
    };
    const window = {fetch, FormData, crypto: {randomUUID: () => 'test-id'}, addEventListener() {}};
    vm.runInNewContext(script, {window, document, location, innerHeight: 800, FormData, fetch,
        Event: class {}, URLSearchParams, setInterval() {}, localStorage: {setItem() {}}});
    return {submit: () => handlers.submit({preventDefault() {}}), posts: () => requests.filter(r => r.opts.method === 'POST'), retries};
}

const flush = () => new Promise(resolve => setImmediate(resolve));

test('new text message dispatches exactly one POST with an idempotency key', async () => {
    const chat = setup();
    chat.submit();
    await flush();
    assert.equal(chat.posts().length, 1);
    assert.equal(chat.posts()[0].opts.body.get('body'), 'Test message');
    assert.equal(chat.posts()[0].opts.body.get('client_message_id'), 'test-id');
});

test('attachment-only send retains file after composer reset', async () => {
    const file = {name: 'voice.ogg'};
    const chat = setup({attachment: file});
    chat.submit();
    await flush();
    assert.equal(chat.posts().length, 1);
    assert.equal(chat.posts()[0].opts.body.get('attachment'), file);
});

test('failed send can retry once with the same idempotency key', async () => {
    const chat = setup({failFirst: true});
    chat.submit();
    await flush();
    assert.equal(chat.posts().length, 1);
    assert.ok(chat.retries.length > 0);
    const retry = chat.retries.at(-1);
    retry();
    retry(); // double tap must not issue concurrent POSTs
    await flush();
    assert.equal(chat.posts().length, 2);
    assert.equal(chat.posts()[1].opts.body.get('client_message_id'), chat.posts()[0].opts.body.get('client_message_id'));
    assert.equal(chat.posts()[1].opts.body.get('body'), 'Test message');
});
