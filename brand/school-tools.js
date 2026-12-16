(() => {
    'use strict';
    const fmt = value => value.toLocaleString('en-NG', { maximumFractionDigits: 2 });
    const pct = (x, y) => fmt(100 * x / y) + '%';
    const invalid = 'Check the totals and limits in the example above.';
    function calculate(kind, values) {
        if (values.some(n => !Number.isFinite(n) || n < 0 || n > 1e12)) {
            return 'Enter a non-negative number in every field.';
        }
        const [a, b, c, d, e] = values;
        if (!['score', 'annual', 'collection', 'match', 'mean'].includes(kind) && !values.every(Number.isInteger)) {
            return 'Use whole numbers for counts and minutes.';
        }
        switch (kind) {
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

    document.querySelectorAll('.school-tool').forEach(tool => {
        const fields = [...tool.querySelectorAll('input')];
        const render = () => {
            tool.querySelector('output').textContent = calculate(tool.dataset.calculator, fields.map(field => field.valueAsNumber));
        };
        tool.addEventListener('input', render);
        tool.querySelector('button').addEventListener('click', () => {
            fields.forEach(field => { field.value = field.defaultValue; });
            render();
        });
        render();
        tool.hidden = false;
    });
})();
