// Draws conjunctions or orbits as one dot each, only those matching the filters in the page URL.
(() => {
    'use strict';

    // Dots past the end of a scale sit at its edge
    const clamp = v => Math.min(Math.max(v, 0), 1);

    const FIELDS = {
        conjunctions: {
            url: '/points/conjunctions',
            page: '/conjunctions/',
            columns: ['speedMS', 'missKm'],
            describe: p => `${p.object1} and ${p.object2}, ` +
                `${p.speedMS.toLocaleString('en')} m/s, ${p.missKm.toFixed(3)} km`,
            x: v => clamp(v / 18000),
            y: v => clamp(v / 5),
            xTicks: [[0, '0'], [3000, '3'], [6000, '6'], [9000, '9'], [12000, '12'], [15000, '15'], [18000, '18']],
            xLabel: 'Relative speed (km/s)',
            yTicks: [[0, '0'], [1, '1'], [2, '2'], [3, '3'], [4, '4'], [5, '5']],
            yLabel: 'Miss distance (km)',
            alpha: 0.42
        },
        orbits: {
            url: '/points/orbits',
            page: '/satellites/',
            columns: ['apogeeKm', 'inclination'],
            describe: p => `${p.name}, ${p.apogeeKm.toLocaleString('en')} km apogee, ${p.inclination.toFixed(1)}°`,
            x: v => clamp(Math.log(v / 150) / Math.log(60000 / 150)),
            y: v => clamp(v / 150),
            xTicks: [[300, '300'], [1000, '1,000'], [3000, '3,000'], [10000, '10,000'], [35786, '36,000']],
            xLabel: 'Apogee (km, log scale, capped at 60,000)',
            yTicks: [[0, '0°'], [30, '30°'], [60, '60°'], [90, '90°'], [120, '120°'], [150, '150°']],
            yLabel: 'Inclination',
            alpha: 0.5
        }
    };

    function place(parent, className, text, left, bottom) {
        const el = document.createElement('div');
        el.className = className;
        el.textContent = text;
        if (left !== null) el.style.left = left * 100 + '%';
        if (bottom !== null) el.style.top = (1 - bottom) * 100 + '%';
        parent.append(el);
    }

    function setup(host) {
        const field = FIELDS[host.dataset.field];
        for (const [v, label] of field.xTicks) place(host, 'tick x', label, field.x(v), null);
        for (const [v, label] of field.yTicks) place(host, 'tick y', label, null, field.y(v));

        place(host, 'axis x', field.xLabel, null, null);
        place(host, 'axis y', field.yLabel, null, null);

        const here = host.querySelector('.here');
        if (here) {
            here.style.left = field.x(+here.dataset.x) * 100 + '%';
            here.style.top = (1 - field.y(+here.dataset.y)) * 100 + '%';
        }

        const canvas = document.createElement('canvas');
        host.prepend(canvas);
        const ctx = canvas.getContext('2d');
        let points = [], xs = [], ys = [];
        let wanted, frame;

        async function load(ms) {
            const filters = new URLSearchParams([...new URLSearchParams(location.search)]
                .filter(([name, value]) => value && name !== 'sort' && name !== 'page')).toString();
            const url = field.url + (filters && '?' + filters);
            if (url === wanted) return;
            wanted = url;
            const loaded = await fetch(url).then(r => r.ok ? r.json() : []).catch(() => []);
            if (url !== wanted) return; // The filters changed again in the meantime
            points = loaded;
            [xs, ys] = field.columns.map(name => points.map(p => p[name]));
            pick(-1);
            draw(ms);
        }

        function draw(ms) {
            cancelAnimationFrame(frame);
            const dpr = window.devicePixelRatio || 1;
            const w = canvas.width = Math.round(canvas.clientWidth * dpr);
            const h = canvas.height = Math.round(canvas.clientHeight * dpr);
            const rows = points.length;
            // Fewer dots are drawn bigger and more solid
            const boost = Math.min(Math.max(90 / Math.sqrt(rows), 1), 3.2);
            const size = 1.25 * boost * dpr;
            ctx.fillStyle = getComputedStyle(host).getPropertyValue('--obj1');
            ctx.globalAlpha = Math.min(field.alpha * boost, 1);
            const start = performance.now();
            let i = 0;
            (function chunk() {
                const done = ms ? Math.min(1, (performance.now() - start) / ms) : 1;
                for (const end = Math.floor(rows * done); i < end; i++) {
                    ctx.fillRect(field.x(xs[i]) * w - size / 2, (1 - field.y(ys[i])) * h - size / 2, size, size);
                }
                if (i < rows) frame = requestAnimationFrame(chunk);
            })();
        }

        // One real link that sits on whichever dot is nearest, so every kind of click works
        const mark = document.createElement('a');
        const label = document.createElement('span');
        mark.className = 'mark';
        mark.hidden = true;
        mark.append(label);
        host.append(mark);
        let current = -1;

        function pick(i) {
            if (i === current) return;
            current = i;
            mark.hidden = i < 0;
            if (i < 0) return;
            const x = field.x(xs[i]);
            mark.style.left = x * 100 + '%';
            mark.style.top = (1 - field.y(ys[i])) * 100 + '%';
            mark.classList.toggle('flip', x < 0.5);
            mark.href = field.page + points[i].id;
            label.textContent = field.describe(points[i]);
        }

        function nearest(event) {
            const box = canvas.getBoundingClientRect();
            const px = event.clientX - box.left, py = event.clientY - box.top;
            let best = -1, bestSq = 11 * 11;
            for (let i = 0; i < points.length; i++) {
                const dx = field.x(xs[i]) * box.width - px;
                if (dx > 11 || dx < -11) continue;
                const dy = (1 - field.y(ys[i])) * box.height - py;
                const sq = dx * dx + dy * dy;
                if (sq < bestSq) {
                    bestSq = sq;
                    best = i;
                }
            }
            return best;
        }

        // A finger can't hover, so its first tap picks a dot and a second one on the ring or label opens it
        const opening = e => e.pointerType === 'touch' && mark.contains(e.target);
        let justPicked = false;
        host.addEventListener('pointermove', e => opening(e) || pick(nearest(e)));
        host.addEventListener('pointerdown', e => {
            justPicked = e.pointerType === 'touch' && !opening(e);
            if (!opening(e)) pick(nearest(e));
        });
        mark.addEventListener('click', e => justPicked && e.preventDefault());
        host.addEventListener('pointerleave', e => e.pointerType === 'mouse' && pick(-1));

        // Hovering a row of the closest passes shows its dot
        document.querySelectorAll('#closest tr[data-id]').forEach(row => {
            row.addEventListener('mouseenter', () => pick(points.findIndex(p => p.id === +row.dataset.id)));
            row.addEventListener('mouseleave', () => pick(-1));
        });

        // The first drawing develops over a second, except on a satellite's page; redraws are immediate
        const still = here || matchMedia('(prefers-reduced-motion: reduce)').matches;
        load(still ? 0 : 1000);
        document.addEventListener('themechange', () => draw(0));
        new ResizeObserver(() => draw(0)).observe(host);
        document.body.addEventListener('htmx:pushedIntoHistory', () => load(0));
        window.addEventListener('popstate', () => load(0));
    }

    document.querySelectorAll('.field').forEach(setup);
})();
