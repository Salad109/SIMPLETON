<%-- The page puts the objects to show in a global called orbits --%>
<div id="viewer">
    <div class="hud" id="clock"></div>
    <div class="hud scrubber">
        <button id="play">Pause</button>
        <input aria-label="Time" id="time" max="1" min="0" step="any" type="range" value="0">
    </div>
</div>
<script type="importmap">
    {"imports":{"three":"/vendor/three/three.module.js","three/addons/":"/vendor/three/addons/"}}
</script>
<script defer src="/vendor/satellite.min.js"></script>
<script src="/js/orbits.js" type="module"></script>
