@import io.salad109.conjunctiondetector.conjunction.VisualizationData
@import io.salad109.conjunctiondetector.ui.internal.View

@param VisualizationData c
<!DOCTYPE html>
<html lang="en">
@template.fragments.head(title = c.object1Name() + " and " + c.object2Name())
<body>

<header class="top">
    @template.fragments.nav()
    <h1><a href="/satellites/${c.object1NoradId()}">${c.object1Name()}</a>
        and
        <a href="/satellites/${c.object2NoradId()}">${c.object2Name()}</a></h1>
    <dl class="facts">
        <div>
            <dt>Closest approach</dt>
            <dd>${View.second(c.tca())} UTC</dd>
        </div>
        <div>
            <dt>Miss distance</dt>
            <dd>${View.decimal(c.missDistanceKm(), 3)} km</dd>
        </div>
        <div>
            <dt>Relative speed</dt>
            <dd>${View.decimal(c.relativeVelocityMS(), 1)} m/s</dd>
        </div>
        <div>
            <dt>Estimated collision probability</dt>
            <dd>${View.probability(c.collisionProbability())}</dd>
        </div>
    </dl>
    <p class="lede" style="max-width:none">The probability is a rough guess: it assumes the same position error for every object, because public
        data comes without one.</p>
</header>

<main style="padding:0">
    <div id="viewer">
        <div class="hud" id="clock"></div>
        <div class="hud scrubber">
            <button id="play">Pause</button>
            <input aria-label="Time" id="time" max="1" min="0" step="any" type="range" value="0">
        </div>
    </div>
</main>

<script>
    const conjunction = {
        tcaMs: ${c.tca().toEpochSecond() * 1000 + c.tca().getNano() / 1000000.0},
        objects: [
            {name: "${c.object1Name()}", tle1: "${c.object1Tle1()}", tle2: "${c.object1Tle2()}"},
            {name: "${c.object2Name()}", tle1: "${c.object2Tle1()}", tle2: "${c.object2Tle2()}"}
        ]
    };
</script>
<script type="importmap">
    {"imports":{"three":"/vendor/three/three.module.js","three/addons/":"/vendor/three/addons/"}}
</script>
<script src="/vendor/satellite.min.js"></script>
<script src="/js/conjunction.js" type="module"></script>

@template.fragments.footer()
</body>
</html>
