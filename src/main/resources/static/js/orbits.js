// Draws one object's orbit, or two objects around their closest approach.
import * as THREE from 'three';
import {OrbitControls} from 'three/addons/controls/OrbitControls.js';
import {Line2} from 'three/addons/lines/Line2.js';
import {LineGeometry} from 'three/addons/lines/LineGeometry.js';
import {LineMaterial} from 'three/addons/lines/LineMaterial.js';

const EARTH_RADIUS_KM = 6371;
const PLAY_SECONDS = 20;
const COLORS = [0xd4a34a, 0x8fcaf5];
// Solid, because the segments of a see-through line overlap into bright beads
const ORBIT_COLORS = [0x7f622c, 0x567993];

const viewer = document.getElementById('viewer');
const scrubber = document.getElementById('time');
const clock = document.getElementById('clock');
const playButton = document.getElementById('play');

const {objects, tcaMs} = orbits;
const isPair = objects.length === 2;
const satrecs = objects.map(o => satellite.twoline2satrec(o.tle1, o.tle2));
const epochsMs = satrecs.map(s => (s.jdsatepoch - 2440587.5) * 86400000);
const periods = satrecs.map(s => 2 * Math.PI / s.no * 60);
const [START, END] = isPair ? [-750, 300] : [0, periods[0]];

// All times are seconds from this one: the closest approach, or now for a single object.
// A JS Date only holds milliseconds, which is 15 m of travel at 15 km/s.
let originMs = isPair ? tcaMs : Date.now();

function propagate(i, t) {
    return satellite.sgp4(satrecs[i], (originMs - epochsMs[i]) / 60000 + t / 60);
}

// ECI to three.js axes: the pole points up
function position(i, t) {
    const {position: r} = propagate(i, t);
    return new THREE.Vector3(r.x, r.z, -r.y);
}

function orbitTimes(i) {
    const from = isPair ? -periods[i] / 2 : 0;
    return Array.from({length: 501}, (_, k) => from + k / 500 * periods[i]);
}

// SGP4 gives no position for an object that should have burned up by now
if (!isPair && orbitTimes(0).some(t => !propagate(0, t))) originMs = epochsMs[0];
const originJd = originMs / 86400000 + 2440587.5;

const renderer = new THREE.WebGLRenderer({antialias: true, alpha: !isPair});
renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
viewer.prepend(renderer.domElement);
const scene = new THREE.Scene();
const lineMaterials = [];

// Not scene.background, which would copy the stars into a cube map three times their size
const sky = new THREE.Mesh(
    new THREE.SphereGeometry(1000, 128, 64).scale(1, 1, -1),
    new THREE.MeshBasicMaterial({depthTest: false, depthWrite: false}));
// Galactic to equatorial, fitted to eight bright objects in the image
sky.rotation.set(2.0414, -0.5009, 1.5726);
sky.renderOrder = -1;
sky.material.color.setScalar(0.3);
if (isPair) new THREE.TextureLoader().load('/stars.avif', tex => {
    tex.colorSpace = THREE.SRGBColorSpace;
    // Mipmaps smear the stars into streaks at the poles
    tex.generateMipmaps = false;
    tex.minFilter = THREE.LinearFilter;
    sky.material.map = tex;
    scene.add(sky);
});

function line(points, color) {
    const material = new LineMaterial({color, linewidth: 2});
    lineMaterials.push(material);
    return new Line2(new LineGeometry().setPositions(points.flatMap(p => p.toArray())), material);
}

function dot(color) {
    return new THREE.Mesh(new THREE.SphereGeometry(1, 24, 16), new THREE.MeshBasicMaterial({color}));
}

const earthMaterial = new THREE.MeshPhongMaterial({color: 0x1d3a5f, shininess: 12, specular: 0x222222});
new THREE.TextureLoader().load(isPair ? '/earth-8k.avif' : '/earth-4k.avif', tex => {
    tex.anisotropy = renderer.capabilities.getMaxAnisotropy();
    earthMaterial.map = tex;
    earthMaterial.color.set(0xffffff);
    earthMaterial.needsUpdate = true;
});
const earth = new THREE.Mesh(new THREE.SphereGeometry(EARTH_RADIUS_KM, 256, 128), earthMaterial);
const sunAngle = 4.895 + 0.0172028 * (originMs / 86400000 - 10957.5);
const sun = new THREE.DirectionalLight(0xffffff, 1.8);
sun.position.set(50000 * Math.cos(sunAngle), 19880 * Math.sin(sunAngle), -45870 * Math.sin(sunAngle));
scene.add(earth, sun, new THREE.AmbientLight(isPair ? 0x808080 : 0xd0d0d0));

const dots = objects.map((_, i) => dot(COLORS[i]));
const missLine = new THREE.Line(
    new THREE.BufferGeometry().setFromPoints([new THREE.Vector3(), new THREE.Vector3()]),
    new THREE.LineBasicMaterial({color: 0xffffff}));
missLine.frustumCulled = false;
missLine.visible = isPair;
scene.add(...dots, missLine);

function matchTheme() {
    dots[0].material.color.set(getComputedStyle(viewer).getPropertyValue('--obj1'));
}

if (!isPair) {
    matchTheme();
    document.addEventListener('themechange', matchTheme);
}

const labels = !isPair ? [] : objects.map(({name}, i) => {
    const el = document.createElement('div');
    el.className = 'label';
    el.textContent = name;
    el.style.color = '#' + COLORS[i].toString(16);
    viewer.append(el);
    return el;
});

const paths = objects.map((_, i) => orbitTimes(i).map(t => position(i, t)));
paths.forEach((path, i) => scene.add(line(path, ORBIT_COLORS[i])));

// Facing the object or the meeting point, but from off to the side of the orbital plane, or an orbit collapses into a line
const meeting = position(0, 0), later = position(0, periods[0] / 5);
// A stretched orbit reaches far out on one side of Earth, so a single one is centered instead of Earth
const center = new THREE.Vector3();
if (!isPair) new THREE.Box3().setFromPoints(paths[0]).getCenter(center);
const reach = isPair ? meeting.length() : Math.max(...paths[0].map(p => p.distanceTo(center)));
const camera = new THREE.PerspectiveCamera(50, 1, 50, Math.max(200000, reach * 4));
camera.position.copy(meeting).add(meeting.clone().cross(later).setLength(meeting.length()))
    .setLength(isPair ? Math.max(19000, reach * 2.2) : reach * 2.4).add(center);
const controls = new OrbitControls(camera, renderer.domElement);
controls.target.copy(center);
controls.enablePan = false;
controls.enableDamping = true;
controls.minDistance = 7500;
controls.maxDistance = Math.max(150000, reach * 3);
if (!isPair) {
    // The view sits in the middle of a page, which has to keep scrolling
    controls.enableZoom = false;
    renderer.domElement.style.touchAction = 'pan-y';
}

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

function describePair() {
    const [a, b] = dots.map(d => d.position);
    const aAbove = a.clone().project(camera).y > b.clone().project(camera).y;
    moveLabel(labels[0], a, aAbove ? -20 : 8);
    moveLabel(labels[1], b, aAbove ? 8 : -20);
    missLine.geometry.attributes.position.copyArray([...a.toArray(), ...b.toArray()]).needsUpdate = true;
    clock.textContent = `${formatOffset(t)} from closest approach, ${formatDistance(a.distanceTo(b))} apart`;
}

const dateFormat = new Intl.DateTimeFormat('en-GB', {dateStyle: 'medium', timeStyle: 'short', timeZone: 'UTC'});

function describeSingle(gmst) {
    const {position: r, velocity: v} = propagate(0, t);
    const altitude = Math.round(satellite.eciToGeodetic(r, gmst).height).toLocaleString('en');
    const speed = Math.hypot(v.x, v.y, v.z).toFixed(2);
    clock.textContent = `${dateFormat.format(originMs + t * 1000)} UTC, ${altitude} km up, ${speed} km/s`;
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

    const gmst = earth.rotation.y = satellite.gstime(originJd + t / 86400);
    dots.forEach((d, i) => {
        d.position.copy(position(i, t));
        d.scale.setScalar(camera.position.distanceTo(d.position) * 0.006);
    });

    if (isPair) describePair(); else describeSingle(gmst);

    controls.update();
    sky.position.copy(camera.position);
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
