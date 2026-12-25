<%-- The page puts the objects to show in a global called orbits --%>
@param boolean stars = false
<div id="viewer">
    <p class="status" role="status">Loading the 3D view</p>
    <div class="hud" id="clock"></div>
    <p class="hud credit">
        @if(stars)
            Stars: <a href="https://www.eso.org/public/images/eso0932a/" target="_blank">ESO/S. Brunier</a><br>
        @endif
        Earth: <a href="https://science.nasa.gov/earth/earth-observatory/blue-marble-next-generation/" target="_blank">NASA Earth Observatory</a>
    </p>
    <div class="hud scrubber">
        <button id="play">Pause</button>
        <input aria-label="Time" id="time" max="1" min="0" step="any" type="range" value="0">
    </div>
</div>
<script>
    // Catches failed downloads, no import map support and no WebGL alike
    addEventListener('error', () => {
        document.querySelector('#viewer .status').textContent =
            "The 3D view couldn't load. It needs WebGL and a recent browser.";
    }, true);
</script>
<link rel="preload" as="image" href="/earth-${stars ? "8k" : "4k"}.avif" crossorigin>
<script type="importmap">
    {"imports":{"three":"/vendor/three/three.module.js","three/addons/":"/vendor/three/addons/"}}
</script>
<script defer src="/vendor/satellite.min.js"></script>
<script src="/js/orbits.js" type="module"></script>
