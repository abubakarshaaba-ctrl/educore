(() => {
    'use strict';
    const fmt = value => value.toLocaleString('en-NG', { maximumFractionDigits: 2 });
    const pct = (x, y) => fmt(100 * x / y) + '%';
    const invalid = 'Check the totals and limits in the guide.';
    function calculate(kind, values) {
        if (values.some(n => !Number.isFinite(n) || n < 0 || n > 1e12)) {
            return 'Enter a non-negative number in every field.';
        }
        const [a, b, c, d, e] = values;
        if (!['score', 'annual', 'collection', 'match', 'mean'].includes(kind) && !values.every(Number.isInteger)) {
            return 'Use whole numbers for counts and minutes.';
        }
        switch (kind) {
            case 'fees': {
                if (c > a) return 'Discount exceeds current charges.';
                const bill = a+b-c;
                return 'Net bill ₦' + fmt(bill) + (d > bill ? ' · Credit ₦' + fmt(d-bill) : ' · Outstanding ₦' + fmt(bill-d));
            }
            case 'staff': {
                if (!a || b+c+d > a) return 'Check expected staff and avoid counting anyone twice.';
                const missing = a-b-c-d;
                return pct(b+c+d,a) + ' with at least one scan · ' + fmt(b) + ' complete · ' +
                    fmt(missing) + ' with no scans · ' + fmt(2*missing+c+d) + ' missing scans';
            }
            case 'lab': {
                const minutes = values[5];
                if (!a || b <= c || !d || !e || values.some(x => x > 1000000)) return invalid;
                const seats = b-c;
                const ports = seats+2;
                const network = d < ports ? ' · Add ' + (ports-d) + (ports-d === 1 ? ' usable port' : ' usable ports') : ' · Port count sufficient';
                return seats + ' active seats · ' + ports + ' ports needed' + network + ' · ' +
                    calculate('batches',[a,b,c,e,minutes]);
            }
            case 'score':
                if (!b || a > b || c > 100 || d > 100 - c) return invalid;
                return 'Exam contribution ' + fmt(a / b * c) + ' · Term total ' + fmt(a / b * c + d) + '/100';
            case 'mean':
                return b && Number.isInteger(b) && a <= 100 * b ? 'Subject average ' + fmt(a / b) + '/100' : invalid;
            case 'annual':
                return Math.max(a,b,c) <= 100 ? 'Annual average ' + fmt((a + b + c) / 3) + '/100' : invalid;
            case 'match':
                return a >= b ? 'Unallocated ₦' + fmt(a-b) : 'Recorded payments exceed credits by ₦' + fmt(b-a);
            case 'collection':
                return a > b && c <= a-b ? pct(c,a-b) + ' collected · ₦' + fmt(a-b-c) + ' outstanding' : invalid;
            case 'ratio':
                return b && a <= b ? pct(a,b) + ' attendance · ' + fmt(b-a) + ' sessions missed' : invalid;
            case 'places':
                return b+c <= a ? fmt(a-b-c) + ' available places' : 'Over capacity by ' + fmt(b+c-a);
            case 'offers':
                if (!a || b > a || c > b) return invalid;
                return pct(b,a) + ' accepted · ' + (b ? pct(c,b) : 'N/A') + ' of acceptances enrolled · ' + pct(c,a) + ' overall';
            case 'batches': {
                if (!a || b <= c || !d || values.some(x => x > 1000000)) return invalid;
                const groups = Math.ceil(a / (b-c));
                const mins = groups * d + (groups-1) * e;
                return fmt(groups) + ' sittings · ' + fmt(Math.floor(mins/60)) + ' h ' + mins%60 + ' min';
            }
            case 'scripts':
                if (c > b) return invalid;
                return a === b-c ? 'Counts match. Check candidate identities.' :
                    fmt(Math.abs(a-b+c)) + (a > b-c ? ' missing' : ' extra') + (Math.abs(a-b+c) === 1 ? ' submission to check' : ' submissions to check');
            case 'periods': {
                if (a < b || !c) return invalid;
                const count = Math.floor((a-b+d)/(c+d));
                return count + ' lessons · ' + (a-b-count*c-Math.max(0,count-1)*d) + ' minutes left';
            }
            case 'load':
                if (b > a) return invalid;
                return a-b >= c ? fmt(a-b-c) + ' periods available' : 'Short by ' + fmt(c-a+b) + (c-a+b === 1 ? ' teaching period' : ' teaching periods');
            case 'parallel':
                return a <= 7 && b >= c && d ? fmt(a * Math.floor((b-c)/d)) + ' weekly periods' : invalid;
            case 'families':
                return a && b <= a ? pct(b,a) + ' confirmed · ' + fmt(a-b) + ' families to follow up' : invalid;
            case 'pilot':
                if (!Number.isSafeInteger((a-b)*c)) return invalid;
                return fmt(Math.abs(a-b)*c) + (a >= b ? ' fewer' : ' additional') + ' staff-minutes per term';
            default: return invalid;
        }
    }

    const whole = (n, max) => Number.isInteger(n) && n >= 1 && n <= max;
    function marks(text, policy) {
        const parts = text.split(',').map(v => v.trim());
        if (parts.length > 100 || parts.some(v => !/^\d{1,3}(?:\.\d{1,2})?$/.test(v) || Number(v) > 100)) {
            throw Error('Use 1–100 scores from 0 to 100 with up to two decimal places. Fill any gaps between commas.');
        }
        // Store hundredths so threshold checks never depend on a rounded average.
        const scores = parts.map(v => Math.round(Number(v) * 100));
        const sum = scores.reduce((x,y) => x + y, 0);
        const count = scores.length;
        const summary = 'Total ' + fmt(sum / 100) + ' across ' + count + (count === 1 ? ' subject' : ' subjects') + ' · Average ' +
            (Math.round(sum / (count * (policy.length ? 1 : 10))) / (policy.length ? 100 : 10)).toFixed(policy.length ? 2 : 1) + '/100';
        if (!policy.length) return { summary };
        const [minimum, pass, required] = policy;
        if (![minimum, pass].every(n => Number.isFinite(n) && n >= 0 && n <= 100 &&
            Number(n.toFixed(2)) === n) || !whole(required,count)) {
            throw Error('Set thresholds from 0 to 100 with up to two decimals. Required passes must be between 1 and the subject count.');
        }
        const passed = scores.filter(n => n >= Math.round(pass * 100)).length;
        const checks = [];
        if (sum < Math.round(minimum * 100) * count) checks.push('average below minimum');
        if (passed < required) checks.push((required - passed) + (required - passed === 1 ? ' more pass needed' : ' more passes needed'));
        return {summary: summary + ' · ' + passed + ' passed · ' +
            (checks.length ? checks.join(' · ') : 'Meets these criteria. Review other school rules.')};
    }

    function parseRows(text, max, columns) {
        const rows = text.trim().split(/\r?\n/).map(line => line.split(',').map(s => s.trim()));
        const names = new Set();
        if (rows.length > max) throw Error('Use up to ' + max + ' lines.');
        rows.forEach(([name, ...rest], i) => {
            const key = name.toLowerCase().replace(/\s+/g, ' ');
            if (!name || name.length > 48 || names.has(key) || !columns.includes(rest.length + 1) ||
                rest.some((field,j) => j < 2 && !/^\d+$/.test(field))) {
                throw Error('Check line ' + (i+1) + '. Use a unique label and whole numbers in the example format.');
            }
            names.add(key);
        });
        return rows;
    }

    function week(days, periods, text) {
        if (!whole(days,7) || !whole(periods,16)) throw Error('Use 1–7 days and 1–16 periods per day.');
        const capacity = days * periods;
        const subjects = parseRows(text, capacity, [2]).map(([name, quantity]) => {
            if (!whole(+quantity,capacity)) throw Error('Each subject needs 1–' + capacity + ' weekly periods.');
            return {name, quantity:+quantity};
        });
        const total = subjects.reduce((s,x) => s + x.quantity, 0);
        if (total > capacity) throw Error('Short by ' + (total-capacity) + ' periods. Reduce allocations or add teaching time.');
        const daysOfWeek = ['Mon','Tue','Wed','Thu','Fri','Sat','Sun'].slice(0,days);
        const slots = daysOfWeek.map(() => []);
        // Continuous round robin balances day loads and spreads each subject over distinct days first.
        let cursor = 0;
        for (const {name,quantity} of subjects) {
            for (let i=0; i<quantity; i++) slots[cursor++ % days].push(name);
        }
        slots.forEach((day,i) => {
            while (day.length < periods) day.push('—');
            day.push(...day.splice(0, i % periods));
        });
        return {summary: total + ' lessons · ' + (capacity-total) + ' open periods',
            headers:['Period',...daysOfWeek], rows:Array.from({length:periods},(_,i) => [i+1,...slots.map(d=>d[i])])};
    }

    function roster(pool, text) {
        if (!whole(pool,100)) throw Error('Use a staff pool of 1–100.');
        const staff = Array.from({length:pool}, (_,i) => ({id:'T'+(i+1), minutes:0, duties:0}));
        let gaps = 0;
        const rows = parseRows(text,60,[3,4]).map(([label,time,need,away=''],index) => {
            const unavailable = new Set(away.toUpperCase().split(/\s+/).filter(Boolean));
            if (!whole(+time,720) || !whole(+need,100) || [...unavailable].some(id => !staff.some(s=>s.id===id))) {
                throw Error('Line ' + (index+1) + ' needs 1–720 minutes, 1–100 duties and valid staff codes.');
            }
            const picked = staff.filter(s=>!unavailable.has(s.id))
                .sort((a,b)=>a.minutes-b.minutes || a.duties-b.duties).slice(0,+need);
            picked.forEach(s => { s.minutes += +time; s.duties++; });
            gaps += +need - picked.length;
            return [label,time,picked.map(s=>s.id).join(', ') || '—',+need-picked.length];
        });
        return {summary:gaps ? gaps + (gaps === 1 ? ' uncovered duty.' : ' uncovered duties.') + ' Arrange cover before use.' : 'All requested duties covered.',
            headers:['Sitting','Minutes','Assigned','Unfilled'],rows,
            totals:staff.map(s=>s.id+' · '+s.minutes+' min').join('  /  ')};
    }

    function plan(kind, values) {
        if (kind === 'week') return week(...values);
        if (kind === 'roster') return roster(...values);
        if (kind === 'promotion' || kind === 'average') return marks(values[0],values.slice(1));
        return {summary:calculate(kind,values)};
    }

    if (typeof module !== 'undefined' && module.exports) module.exports = {plan};
    if (typeof document === 'undefined') return;
    document.querySelectorAll('.school-tool').forEach(tool => {
        const fields = [...tool.querySelectorAll('input,textarea')];
        const output = tool.querySelector('output');
        const result = tool.querySelector('.tool-result') ?? document.createElement('div');
        function render() {
            result.replaceChildren();
            try {
                const values = fields.map(f => f.type === 'number' ? f.valueAsNumber : f.value);
                const data = plan(tool.dataset.calculator,values);
                output.textContent = data.summary;
                if (!data.rows) return;
                const table = document.createElement('table');
                table.setAttribute('aria-label', tool.querySelector('h2').textContent);
                const head = table.createTHead();
                const body = table.createTBody();
                [data.headers,...data.rows].forEach((cells,i) => {
                    const row = (i ? body : head).insertRow();
                    cells.forEach((value,j) => {
                        const cell = document.createElement(i && j ? 'td' : 'th');
                        if (!i || !j) cell.scope = i ? 'row' : 'col';
                        cell.textContent = value;
                        row.append(cell);
                    });
                });
                result.append(table);
                if (data.totals) {
                    const totals = document.createElement('p');
                    totals.textContent = data.totals;
                    result.append(totals);
                }
            } catch (error) {
                output.textContent = error.message;
            }
        }
        tool.addEventListener('input', render);
        tool.querySelector('button').addEventListener('click', () => {
            fields.forEach(field => { field.value = field.defaultValue; });
            render();
        });
        render();
        tool.hidden = false;
    });
})();
