<!DOCTYPE html>
<html lang="en">
@template.fragments.head(title = "Playground")
<body>

<header class="top">
    @template.fragments.nav(activePage = "playground")
    <h1>How a conjunction is found</h1>
    <p class="lede">Two satellites, one orbit, and the same steps the scanner runs on the whole catalog. Drag the time,
        change the parameters, and see where the algorithm's positions drift from the true ones.
        <a href="https://github.com/Salad109/SIMPLETON/blob/master/src/main/java/io/salad109/conjunctiondetector/conjunction/ConjunctionService.java"
           target="_blank">Read the real code</a></p>
</header>

<main class="lab">
    <div>
        <div class="segmented" id="preset-row"></div>
        <ol class="stages">
            <li id="grid-stage">Same or neighboring cell</li>
            <li id="coarse-stage">Closer than the tolerance</li>
            <li id="conjunction-stage">Closer than 5 km</li>
        </ol>
        <canvas id="scene"></canvas>
        <div class="scrubber">
            <button id="play">Play</button>
            <input aria-label="Time" id="time" max="1000" min="0" type="range" value="500">
            <span id="time-label" style="min-width:7ch;text-align:right"></span>
        </div>
        <div class="toggles">
            <label><input checked id="show-knots" type="checkbox">SGP4 knots (large dots)</label>
            <label><input checked id="show-interp" type="checkbox">Interpolated steps (small dots)</label>
            <label><input checked id="show-truth" type="checkbox">True positions (rings)</label>
            <label><input checked id="show-grid" type="checkbox">Grid cells</label>
            <label><input checked id="show-tolerance" type="checkbox">Tolerance radius</label>
            <label><input checked id="show-refine" type="checkbox">Distance between them</label>
        </div>
    </div>

    <div>
        <div class="section-head"><h2>Distance over one orbit</h2></div>
        <canvas id="refine"></canvas>
        <p class="muted" style="margin-top:10px">The amber line is what the algorithm sees, joining its steps with
            straight lines. The line under it is the true distance. The dot is the closest approach it computes near the current
            time.</p>

        <div class="section-head" style="margin:32px 0 0">
            <h2>Parameters</h2>
            <button class="plain-btn" id="reset-defaults">Reset</button>
        </div>
        <div class="param">
            <div><label for="step-seconds">Step</label><span><span id="step-seconds-val">12.0</span> s</span></div>
            <input id="step-seconds" max="30" min="1" step="0.1" type="range" value="12">
            <p>Time between position checks. Smaller steps mean more work.</p>
        </div>
        <div class="param">
            <div><label for="knot-gap">Knot gap</label><span><span id="knot-gap-val">252.0</span> s</span></div>
            <input id="knot-gap" max="1080" min="1" step="0.1" type="range" value="252">
            <p>Time between real SGP4 calls, rounded to whole steps. Cubic Hermite interpolation on position and
                velocity fills the steps between.</p>
        </div>
        <div class="param">
            <div><span>Tolerance</span><span><span id="tolerance-val">93.7</span> km</span></div>
            <p>Pairs closer than this at any step get refined. It follows from the step: a pair passing within 5 km at up
                to 15.6 km/s is always inside it at the nearest step. Grid cells are equally wide, so such a pair always
                sits in the same cell or a neighboring one.</p>
        </div>
    </div>
</main>

@template.fragments.footer()
<script src="/js/playground.js"></script>
</body>
</html>
