import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync, readdirSync} from 'node:fs';
import {createRequire} from 'node:module';
const {plan} = createRequire(import.meta.url)('../../brand/school-tools.js');
const read = path => readFileSync(new URL(path,import.meta.url),'utf8');
const dir = '../marketing/blog/';
const posts = readdirSync(new URL(dir,import.meta.url)).filter(f=>f.endsWith('.md'))
    .map(f=>JSON.parse(read(dir+f).replaceAll('\r','').split('\n---\n')[0].slice(4)));
const calc = (kind,...values)=>plan(kind,values).summary;

test('each calculator example runs and all eight directory links have a working target',()=>{
    const links = [...read('../resources/views/blog/index.blade.php').matchAll(/href="\/blog\/([\w-]+)#tool"/g)];
    assert.equal(new Set(links.map(m=>m[1])).size,8);
    for(const [,slug] of links) assert.ok(posts.find(p=>p.slug===slug)?.fields,slug);
    for(const p of posts.filter(p=>p.fields)){
        assert.ok(p.product,p.slug);
        assert.ok(read('../public/sitemap.xml').includes('/blog/'+p.slug+'</loc>'));
        assert.doesNotMatch(calc(p.calculator??p.planner,...p.fields.map(f=>f.value)),/NaN|undefined|Check the totals|Infinity/);
    }
});
test('fees include previous debt, concessions and excess payments',()=>{
    assert.match(calc('fees',100000,5000,5000,85000),/Outstanding ₦15,000/);
    assert.match(calc('fees',100,0,0,110),/Credit ₦10/);
    assert.match(calc('fees',100,0,101,0),/Discount exceeds/);
});
test('staff counts distinguish missing scans from staff with no events',()=>{
    assert.match(calc('staff',24,21,2,0),/1 with no scans · 4 missing scans/);
    assert.match(calc('staff',2,1,1,1),/Check expected/);
    assert.match(calc('staff',5,1.2,0,0),/whole/);
});
test('CBT excludes reserves, counts two network connections and no final changeover',()=>{
    assert.match(calc('lab',84,32,2,31,60,15),/32 ports needed · Add 1 usable port · 3 sittings · 3 h 30 min/);
    assert.match(calc('lab',1,1,1,8,30,0),/Check/);
    assert.match(calc('load',40,8,33),/Short by 1 teaching period/);
});
test('report marks include zeroes and reject missing or invalid scores',()=>{
    assert.match(calc('average','72,65,81,58,0'),/55.2/);
    assert.match(calc('average','0,0.1'),/0.1/);
    for(const raw of ['','44,,70','70,','-1','101','45.555']) assert.throws(()=>calc('average',raw));
    assert.match(calc('promotion','80,70,60,45,45',50,50,4),/1 more pass/);
    assert.match(calc('promotion','50,50',50,50,2),/Meets/);
    assert.match(calc('promotion','50,50,49.99',50,50,2),/below minimum/);
    assert.throws(()=>calc('promotion','90',50,50,2));
});
test('timetables conserve subject counts and balance days even at full capacity',()=>{
    for(let d=1;d<=7;d++) for(let p=2;p<=16;p++) {
        const {rows}=plan('week',[d,p,'English, '+d+'\nICT, '+(d*(p-1))]);
        assert.equal(rows.length,p);
        for(let i=1;i<=d;i++){
            assert.equal(rows.filter(row=>row[i]==='English').length,1);
            assert.equal(rows.filter(row=>row[i]==='ICT').length,p-1);
        }
    }
    assert.throws(()=>plan('week',[5,2,'A, 9\nB, 2']),/Short by 1/);
    assert.throws(()=>plan('week',[5,2,'ICT, 1\nict, 2']),/unique/);
});
test('staff are unique, eligible and assigned by accumulated minutes with visible gaps',()=>{
    const {rows,summary}=plan('roster',[3,'A, 120, 1\nB, 60, 2\nC, 60, 2, T2 T1']);
    assert.equal(rows[1][2],'T2, T3');
    assert.equal(rows[2][2],'T3');
    assert.match(summary,/1 uncovered duty/);
    assert.throws(()=>plan('roster',[2,'A, 60, 2, T3']),/valid staff/);
    assert.throws(()=>plan('roster',[2,'A, 60, 2\nA, 45, 2']),/unique/);
});

test('editing and restoring each interactive example clears stale results',async()=>{
    const {runInNewContext}=await import('node:vm');
    const script=read('../../brand/school-tools.js');
    for(const post of posts.filter(p=>p.fields)){
        const fields=post.fields.map(({value})=>({
            value, defaultValue:value, type:typeof value==='number'?'number':'textarea',
            get valueAsNumber(){return this.value===''?NaN:Number(this.value);}
        }));
        const events={};
        const elements={
            h2:{textContent:post.tool_title},output:{},
            button:{addEventListener:(name,fn)=>events[name]=fn},
            '.tool-result':{items:[],replaceChildren(){this.items=[];},append(node){this.items.push(node);}}
        };
        const tool={
            dataset:{calculator:post.calculator??post.planner},hidden:true,
            querySelector:s=>elements[s],querySelectorAll:()=>fields,
            addEventListener:(name,fn)=>events[name]=fn
        };
        const section=()=>({insertRow:()=>({append(){}})});
        const document={
            querySelectorAll:()=>[tool],
            createElement:tag=>tag==='table'?{setAttribute(){},createTHead:section,createTBody:section}:{}
        };
        runInNewContext(script,{document});
        assert.equal(tool.hidden,false);
        const initial=elements.output.textContent;
        const count=elements['.tool-result'].items.length;
        if(['week','roster'].includes(post.planner))assert.ok(count>0);
        fields[0].value='';
        events.input();
        assert.notEqual(elements.output.textContent,initial,post.slug);
        assert.equal(elements['.tool-result'].items.length,0);
        events.click();
        assert.equal(elements.output.textContent,initial);
        assert.equal(elements['.tool-result'].items.length,count);
    }
});
