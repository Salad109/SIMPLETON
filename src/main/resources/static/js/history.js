// Draws the scan and sync history: one chart each over the same time axis, read together with one cursor.
(() => {
    'use strict';

    const HOUR = 3600, DAY = 24 * HOUR;
    // The server sends the newest first. Syncs much older than the first scan are left out.
    const firstScan = scanHistory.conjunctions.at(-1)[0];
    const series = {
        conjunctions: scanHistory.conjunctions.toReversed(),
        objects: scanHistory.objects.filter(([t]) => t > firstScan - HOUR).reverse()
    };
    const all = Object.values(series).flat().sort((a, b) => a[0] - b[0]);
    const start = all[0][0], end = all.at(-1)[0], span = end - start;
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
            for (let t = Math.ceil(start / step) * step; t <= end; t += step) ticks.push(t);
        } else {
            const months = span > 200 * DAY ? 2 : 1;
            const first = new Date(start * 1000);
            for (let m = first.getUTCMonth() + 1; ; m += months) {
                const t = Date.UTC(first.getUTCFullYear(), m) / 1000;
                if (t > end) break;
                ticks.push(t);
            }
        }
        return ticks.map(t => [t, format.format(t * 1000)]);
    }

    const nearest = (points, t) => points.reduce((a, b) => Math.abs(b[0] - t) < Math.abs(a[0] - t) ? b : a);

    // The scan or sync that ran around this time, if any did
    function at(name, t) {
        const close = series[name].filter(point => Math.abs(point[0] - t) < 3 * HOUR);
        return close.length ? nearest(close, t) : null;
    }

    function setup(host) {
        const name = host.dataset.series;
        const points = series[name];
        if (!points.length) return;
        const values = points.map(([, v]) => v);
        // Conjunctions count from zero. Objects barely move, so their axis is fitted, ignoring the odd broken sync.
        const low = name === 'objects' ? values.toSorted((a, b) => a - b)[Math.floor(values.length * 0.005)] : 0;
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

        // They run every six hours, so a single missing one leaves a hole in the line
        const path = points.map(([t, v], i) =>
            `${i && t - points[i - 1][0] < 9 * HOUR ? 'L' : 'M'}${x(t).toFixed(3)},${y(v).toFixed(2)}h0`).join('');
        host.insertAdjacentHTML('beforeend',
            `<svg aria-hidden="true" preserveAspectRatio="none" viewBox="0 0 100 100"><path d="${path}"/></svg>`);
        points.forEach(([t, v]) => v < bottom && add(host, 'tick below', x(t), null, v.toLocaleString('en')));

        const cursor = add(host, 'cursor', null, null);
        const dot = add(cursor, 'dot', null, null);
        cursor.hidden = true;
        cursors.push(t => {
            cursor.hidden = t === null;
            if (t === null) return;
            cursor.style.left = x(t) + '%';
            const point = at(name, t);
            dot.hidden = !point;
            if (point) dot.style.top = Math.min(y(point[1]), 100) + '%';
        });

        host.addEventListener('pointermove', e => {
            const box = host.getBoundingClientRect();
            show(nearest(all, start + (e.clientX - box.left) / box.width * span)[0]);
        });
        host.addEventListener('pointerleave', () => show(null));
    }

    const moment = new Intl.DateTimeFormat('en-GB', {
        timeZone: 'UTC', day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit'
    });

    function show(t) {
        for (const move of cursors) move(t);
        const count = (name, missing) => {
            const point = at(name, t);
            return point ? `${point[1].toLocaleString('en')} ${name}` : missing;
        };
        readout.textContent = t === null ? summary :
            `${moment.format(t * 1000)} UTC: ${count('conjunctions', 'no scan')}, ${count('objects', 'no sync')}`;
    }

    document.querySelectorAll('.history').forEach(setup);
})();
