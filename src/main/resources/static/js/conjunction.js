import * as THREE from 'three';
import {OrbitControls} from 'three/addons/controls/OrbitControls.js';
import {Line2} from 'three/addons/lines/Line2.js';
import {LineGeometry} from 'three/addons/lines/LineGeometry.js';
import {LineMaterial} from 'three/addons/lines/LineMaterial.js';

const EARTH_RADIUS_KM = 6371;
const START = -750, END = 300, PLAY_SECONDS = 20;
const COLORS = [0xd4a34a, 0x8fcaf5];
// Solid, because the segments of a see-through line overlap into bright beads
const ORBIT_COLORS = [0x7f622c, 0x567993];

const viewer = document.getElementById('viewer');
const scrubber = document.getElementById('time');
const clock = document.getElementById('clock');
const playButton = document.getElementById('play');

// All times are seconds from TCA. A JS Date only holds milliseconds, which is 15 m of travel at 15 km/s.
const {tcaMs} = conjunction;
const tcaJd = tcaMs / 86400000 + 2440587.5;
const satrecs = conjunction.objects.map(o => satellite.twoline2satrec(o.tle1, o.tle2));
const tcaMinutes = satrecs.map(s => (tcaMs - (s.jdsatepoch - 2440587.5) * 86400000) / 60000);

// ECI to three.js axes: the pole points up
function position(i, t) {
    const {position: r} = satellite.sgp4(satrecs[i], tcaMinutes[i] + t / 60);
    return new THREE.Vector3(r.x, r.z, -r.y);
}

function orbitalPeriod(satrec) {
    return 2 * Math.PI / satrec.no * 60;
}

const renderer = new THREE.WebGLRenderer({antialias: true});
renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
viewer.prepend(renderer.domElement);
const scene = new THREE.Scene();
const lineMaterials = [];

new THREE.TextureLoader().load('/stars.webp', tex => {
    tex.mapping = THREE.EquirectangularReflectionMapping;
    tex.colorSpace = THREE.SRGBColorSpace;
    scene.background = tex;
    scene.backgroundIntensity = 0.3;
    scene.backgroundRotation.set(1.0973, 4.9368, 0, 'YXZ');
});

function line(points, color) {
    const material = new LineMaterial({color, linewidth: 2});
    lineMaterials.push(material);
    return new Line2(new LineGeometry().setPositions(points.flatMap(p => p.toArray())), material);
}

function dot(color) {
    return new THREE.Mesh(new THREE.SphereGeometry(1, 24, 16), new THREE.MeshBasicMaterial({color}));
}

const earthMaterial = new THREE.MeshPhongMaterial({shininess: 12, specular: 0x222222});
new THREE.TextureLoader().load('/earth.webp', tex => {
    tex.anisotropy = renderer.capabilities.getMaxAnisotropy();
    earthMaterial.map = tex;
    earthMaterial.needsUpdate = true;
});
const earth = new THREE.Mesh(new THREE.SphereGeometry(EARTH_RADIUS_KM, 256, 128), earthMaterial);
const sunAngle = 4.895 + 0.01721 * (tcaMs / 86400000 - 10957.5);
const sun = new THREE.PointLight(0xffffff, 1.4 * 50000 * 50000, 0, 2);
sun.position.set(50000 * Math.cos(sunAngle), 19880 * Math.sin(sunAngle), -45870 * Math.sin(sunAngle));
scene.add(earth, sun, new THREE.AmbientLight(0x808080));

const dots = COLORS.map(dot);
const missLine = new THREE.Line(
    new THREE.BufferGeometry().setFromPoints([new THREE.Vector3(), new THREE.Vector3()]),
    new THREE.LineBasicMaterial({color: 0xffffff}));
missLine.frustumCulled = false;
scene.add(...dots, missLine);

const labels = conjunction.objects.map(({name}, i) => {
    const el = document.createElement('div');
    el.className = 'label';
    el.textContent = name;
    el.style.color = '#' + COLORS[i].toString(16);
    viewer.append(el);
    return el;
});

satrecs.forEach((satrec, i) => {
    const period = orbitalPeriod(satrec);
    scene.add(line(Array.from({length: 501}, (_, k) => position(i, (k / 500 - 0.5) * period)), ORBIT_COLORS[i]));
});

// Facing the meeting point, but from off to the side of the orbital plane, or both orbits collapse into a line
const camera = new THREE.PerspectiveCamera(50, 1, 50, 200000);
const meeting = position(0, 0), later = position(0, orbitalPeriod(satrecs[0]) / 5);
camera.position.copy(meeting).add(meeting.clone().cross(later).setLength(meeting.length()))
    .setLength(Math.max(19000, meeting.length() * 2.2));
const controls = new OrbitControls(camera, renderer.domElement);
controls.enablePan = false;
controls.enableDamping = true;
controls.minDistance = 7500;
controls.maxDistance = 150000;

let t = START, playing = true;

function resize() {
    const w = viewer.clientWidth, h = viewer.clientHeight;
    renderer.setSize(w, h);
    camera.aspect = w / h;
    // Hold the horizontal field of view on narrow screens
    camera.fov = w >= h ? 50 : 2 * Math.atan(Math.tan(25 * Math.PI / 180) * h / w) * 180 / Math.PI;
    camera.updateProjectionMatrix();
    for (const m of lineMaterials) m.resolution.set(w, h);
}

function setPlaying(value) {
    playing = value;
    playButton.textContent = playing ? 'Pause' : 'Play';
}

function moveLabel(el, point, dy) {
    const p = point.clone().project(camera);
    // Hidden when Earth is in the way
    const ray = new THREE.Ray(camera.position, point.clone().sub(camera.position).normalize());
    const hit = ray.intersectSphere(new THREE.Sphere(new THREE.Vector3(), EARTH_RADIUS_KM), new THREE.Vector3());
    el.hidden = p.z > 1 || (hit !== null && hit.distanceTo(camera.position) < point.distanceTo(camera.position));
    const x = (p.x + 1) / 2 * viewer.clientWidth + 14, y = (1 - p.y) / 2 * viewer.clientHeight + dy;
    el.style.transform = `translate(${x}px, ${y}px)`;
}

function formatOffset(seconds) {
    const abs = Math.abs(seconds), sign = seconds < 0 ? '\u2212' : '+';
    return `${sign}${Math.floor(abs / 60)} min ${String(Math.floor(abs % 60)).padStart(2, '0')} s`;
}

function formatDistance(km) {
    return km < 10 ? km.toFixed(3) + ' km' : Math.round(km).toLocaleString('en') + ' km';
}

let last = performance.now();

function frame(now) {
    const elapsed = Math.min((now - last) / 1000, 0.1);
    last = now;
    if (playing) {
        t += elapsed * (END - START) / PLAY_SECONDS;
        if (t > END) t = START;
    }
    scrubber.value = (t - START) / (END - START);

    earth.rotation.y = satellite.gstime(tcaJd + t / 86400);
    dots.forEach((d, i) => {
        d.position.copy(position(i, t));
        d.scale.setScalar(camera.position.distanceTo(d.position) * 0.006);
    });

    const [a, b] = dots.map(d => d.position);
    const aAbove = a.clone().project(camera).y > b.clone().project(camera).y;
    moveLabel(labels[0], a, aAbove ? -20 : 8);
    moveLabel(labels[1], b, aAbove ? 8 : -20);
    missLine.geometry.attributes.position.copyArray([...a.toArray(), ...b.toArray()]).needsUpdate = true;
    clock.textContent = `${formatOffset(t)} from closest approach, ${formatDistance(a.distanceTo(b))} apart`;

    controls.update();
    renderer.render(scene, camera);
    requestAnimationFrame(frame);
}

playButton.addEventListener('click', () => setPlaying(!playing));
scrubber.addEventListener('input', () => {
    setPlaying(false);
    t = START + scrubber.valueAsNumber * (END - START);
});
new ResizeObserver(resize).observe(viewer);

resize();
if (matchMedia('(prefers-reduced-motion: reduce)').matches) {
    t = 0;
    setPlaying(false);
}
requestAnimationFrame(frame);
