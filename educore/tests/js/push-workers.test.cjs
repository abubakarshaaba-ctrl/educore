const vm = require('node:vm');
const fs = require('node:fs');
const assert = require('node:assert/strict');
function worker(file) {
    const handlers = {}, shown = [], opened = [];
    const origin = 'https://educoreng.online';
    const self = {
        location: {origin},
        addEventListener: (type, handler) => { handlers[type] = handler; },
        registration: {showNotification: async (title, options) => { shown.push({title, options}); }},
        clients: {matchAll: async () => [], openWindow: async url => opened.push(url), claim: async () => {} },
        skipWaiting: async () => {},
    };
    vm.runInNewContext(fs.readFileSync(file, 'utf8'), {URL, self, Object});
    async function push(data) { let pending; handlers.push({data: {json: () => ({data})}, waitUntil: promise => { pending = promise; }}); await pending; }
    async function click(options) { let pending; handlers.notificationclick({notification:{data:options.data,close(){}},waitUntil: promise=>{pending=promise;}}); await pending; }
    return {shown, opened, push, click};
}
(async () => {
    const school = worker(require('node:path').join(__dirname,'../../public/school-push-notifications/sw.js'));
    await school.push({type:'school_web',kind:'message_thread',path:'/school-push/open/message_thread/42',tag:'school-1',body:'Private info'});
    assert.equal(school.shown.length, 1);
    assert(!school.shown[0].options.body.includes('Private info'));
    await school.click(school.shown[0].options);
    assert.equal(school.opened[0], 'https://educoreng.online/school-push/open/message_thread/42');
    await school.push({type:'school_web',kind:'message_thread',path:'https://evil.test/school-push/open/message_thread/42'});
    await school.push({type:'school_web',kind:'fake',path:'/school-push/open/test'});
    assert.equal(school.shown.length, 1);
    const agent = worker(require('node:path').join(__dirname,'../../public/agent-chat-notifications/sw.js'));
    await agent.push({type:'agent_chat',path:'/super/agents/chat/private?agent=17',tag:'chat-22',title:'Haruna',body:'Good morning!'});
    assert.equal(agent.shown[0].title, 'Haruna');
    assert.equal(agent.shown[0].options.body, 'Good morning!');
    await agent.click(agent.shown[0].options);
    assert.equal(agent.opened[0], 'https://educoreng.online/super/agents/chat/private?agent=17');
    await agent.push({type:'agent_activity',path:'/agent/portal/earnings',tag:'agent-1'});
    assert.equal(agent.shown.length, 2);
    assert.equal(agent.shown[1].title, 'EduCoreNG');
    await agent.click(agent.shown[1].options);
    assert.equal(agent.opened[1], 'https://educoreng.online/agent/portal/earnings');
    await agent.push({type:'agent_activity',path:'https://evil.test/agent/portal/earnings'});
    assert.equal(agent.shown.length, 2);
    await agent.push({type:'agent_chat',path:'/agent/portal/chat/group',title:'EduCoreNG Agents',body:'Haruna: ' + 'é'.repeat(100),receipt_ticket:'non-navigation-capability'});
    assert.equal(agent.shown[2].title, 'EduCoreNG Agents');
    assert.equal(Array.from(agent.shown[2].options.body).length, 80);
    assert(agent.shown[2].options.body.endsWith('…'));
    assert.equal(agent.shown[2].options.data.receipt_ticket, undefined);
    await agent.push({type:'agent_chat',path:'/agent/portal/chat/private',tag:'legacy'});
    assert.equal(agent.shown[3].title, 'EduCoreNG');
    assert.equal(agent.shown[3].options.body, 'You have a new chat message.');
    console.log('School and agent workers: private/group previews, limits, generic fallback, safe click and external URL rejection passed.');
})().catch(e=>{console.error(e);process.exitCode=1});
