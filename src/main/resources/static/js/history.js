// Draws the scan history: one chart per series over the same time axis, read together with one cursor.
(() => {
    'use strict';

    const {times, ...series} = scanHistory;
    const DAY = 86400;
    const n = times.length;
    const start = times[0], span = times[n - 1] - start;
    const x = t => (t - start) / span * 100;
    const readout = document.getElementById('history-readout');
    const summary = readout.textContent;
    const cursors = [];

    function add(host, className, left, top, text = '') {
        const el = document.createElement('div');
        el.className = className;
        el.textContent = text;
        if (left !== null) el.style.left = left + '%';
        if (top !== null) el.style.top = top + '%';
        host.append(el);
        return el;
    }

    // The round step closest to a quarter of the range
    function niceStep(range) {
        const raw = Math.max(range / 4, 1), power = 10 ** Math.floor(Math.log10(raw));
        const off = step => Math.abs(Math.log(step / raw));
        return Math.max(1, [1, 2, 2.5, 5, 10].map(m => m * power).reduce((a, b) => off(b) < off(a) ? b : a));
    }

    function dateTicks() {
        const format = new Intl.DateTimeFormat('en-GB', {
            timeZone: 'UTC', month: 'short', ...(span < 75 * DAY && {day: 'numeric'})
        });
        const ticks = [];
        if (span < 75 * DAY) {
            const step = [1, 2, 7, 14].find(days => span / days / DAY <= 7) * DAY;
            for (let t = Math.ceil(start / step) * step; t <= times[n - 1]; t += step) ticks.push(t);
        } else {
            const months = span > 200 * DAY ? 2 : 1;
            const first = new Date(start * 1000);
            for (let m = first.getUTCMonth() + 1; ; m += months) {
                const t = Date.UTC(first.getUTCFullYear(), m) / 1000;
                if (t > times[n - 1]) break;
                ticks.push(t);
            }
        }
        return ticks.map(t => [t, format.format(t * 1000)]);
    }

    function setup(host) {
        const values = series[host.dataset.series];
        // Conjunctions count from zero. Objects barely move, so their axis is fitted, ignoring the odd broken sync.
        const low = host.dataset.series === 'objects' ? values.toSorted((a, b) => a - b)[Math.floor(n * 0.005)] : 0;
        const high = Math.max(...values);
        const step = niceStep(high - low);
        const bottom = Math.floor(low / step) * step;
        const top = Math.max(Math.ceil(high / step) * step, bottom + step);
        const y = v => (top - v) / (top - bottom) * 100;

        for (let v = bottom; v <= top; v += step) {
            add(host, 'line', null, y(v));
            add(host, 'tick y', null, y(v), v.toLocaleString('en'));
        }
        for (const [t, label] of dateTicks()) {
            add(host, 'line x', x(t), null);
            add(host, 'tick x', x(t), null, label);
        }

        // A day without scans leaves a gap in the line
        const path = values.map((v, i) =>
            `${i && times[i] - times[i - 1] <= DAY ? 'L' : 'M'}${x(times[i]).toFixed(3)},${y(v).toFixed(2)}h0`).join('');
        host.insertAdjacentHTML('beforeend',
            `<svg aria-hidden="true" preserveAspectRatio="none" viewBox="0 0 100 100"><path d="${path}"/></svg>`);
        values.forEach((v, i) => v < bottom && add(host, 'tick below', x(times[i]), null, v.toLocaleString('en')));

        const cursor = add(host, 'cursor', null, null);
        const dot = add(cursor, 'dot', null, null);
        cursor.hidden = true;
        cursors.push(i => {
            cursor.hidden = i < 0;
            if (i < 0) return;
            cursor.style.left = x(times[i]) + '%';
            dot.style.top = Math.min(y(values[i]), 100) + '%';
        });

        host.addEventListener('pointermove', e => {
            const box = host.getBoundingClientRect();
            const t = start + (e.clientX - box.left) / box.width * span;
            const after = times.findIndex(time => time >= t);
            show(after < 0 ? n - 1 : after > 0 && t - times[after - 1] < times[after] - t ? after - 1 : after);
        });
        host.addEventListener('pointerleave', () => show(-1));
    }

    const moment = new Intl.DateTimeFormat('en-GB', {
        timeZone: 'UTC', day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit'
    });

    function show(i) {
        for (const move of cursors) move(i);
        readout.textContent = i < 0 ? summary : `${moment.format(times[i] * 1000)} UTC: ` +
            `${series.conjunctions[i].toLocaleString('en')} conjunctions among ${series.objects[i].toLocaleString('en')} objects`;
    }

    document.querySelectorAll('.history').forEach(setup);
})();
