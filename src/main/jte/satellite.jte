@import io.salad109.conjunctiondetector.conjunction.ConjunctionInfo
@import io.salad109.conjunctiondetector.satellite.SatelliteDetails
@import io.salad109.conjunctiondetector.ui.internal.View
@import java.util.List

@param SatelliteDetails satellite
@param List<ConjunctionInfo> conjunctions
<!DOCTYPE html>
<html lang="en">
@template.fragments.head(title = satellite.objectName())
<body>

<header class="top with-field">
    @template.fragments.nav()
    <div>
        <h1>${satellite.objectName()}</h1>
        <dl class="facts">
            <div>
                <dt>NORAD ID</dt>
                <dd>${satellite.noradCatId()}</dd>
            </div>
            @if(satellite.objectId() != null)
                <div>
                    <dt>International designator</dt>
                    <dd>${satellite.objectId()}</dd>
                </div>
            @endif
            <div>
                <dt>Conjunctions</dt>
                <dd>${conjunctions.size()}</dd>
            </div>
        </dl>
    </div>
    <div class="field" data-field="orbits">
        @if(satellite.apogeeKm() != null && satellite.inclination() != null)
            <div class="mark here" data-x="${satellite.apogeeKm()}" data-y="${satellite.inclination()}"></div>
        @endif
    </div>
</header>

<main>
    <section class="cols" style="--col:300px">
        <div>
            <div class="section-head"><h2>Object</h2></div>
            <dl>
                <dt>Type</dt>
                <dd>${View.capitalized(satellite.objectType())}</dd>
                <dt>Country</dt>
                <dd>${View.orDash(satellite.countryCode())}</dd>
                <dt>Radar size</dt>
                <dd>${View.capitalized(satellite.rcsSize())}</dd>
                <dt>Launched</dt>
                <dd>${View.orDash(satellite.launchDate())}</dd>
                <dt>Launch site</dt>
                <dd>${View.orDash(satellite.site())}</dd>
            </dl>
        </div>
        <div>
            <div class="section-head"><h2>Orbit</h2></div>
            <dl>
                <dt>Perigee</dt>
                <dd>${View.decimal(satellite.perigeeKm(), 2, " km")}</dd>
                <dt>Apogee</dt>
                <dd>${View.decimal(satellite.apogeeKm(), 2, " km")}</dd>
                <dt>Semi-major axis</dt>
                <dd>${View.decimal(satellite.semiMajorAxisKm(), 2, " km")}</dd>
                <dt>Period</dt>
                <dd>${View.decimal(satellite.period(), 2, " min")}</dd>
                <dt>Inclination</dt>
                <dd>${View.decimal(satellite.inclination(), 4, "°")}</dd>
                <dt>RAAN</dt>
                <dd>${View.decimal(satellite.raan(), 4, "°")}</dd>
                <dt>Arg. of perigee</dt>
                <dd>${View.decimal(satellite.argPerigee(), 4, "°")}</dd>
                <dt>Eccentricity</dt>
                <dd>${View.decimal(satellite.eccentricity(), 8)}</dd>
            </dl>
        </div>
        <div>
            <div class="section-head"><h2>Element set</h2></div>
            <dl>
                <dt>Epoch</dt>
                <dd>${View.second(satellite.epoch())} UTC</dd>
                <dt>Published</dt>
                <dd>${View.timestamp(satellite.creationDate())}</dd>
                <dt>Mean motion</dt>
                <dd>${View.decimal(satellite.meanMotion(), 8, " rev/day")}</dd>
                <dt>B*</dt>
                <dd>${View.orDash(satellite.bstar())}</dd>
                <dt>Rev at epoch</dt>
                <dd>${View.orDash(satellite.revAtEpoch())}</dd>
                <dt>GP ID</dt>
                <dd>${View.orDash(satellite.gpId())}</dd>
                <dt>File</dt>
                <dd>${View.orDash(satellite.fileNumber())}</dd>
            </dl>
        </div>
    </section>

    <section>
        <pre class="tle">${satellite.tleLine1()}
${satellite.tleLine2()}</pre>
    </section>

    <section>
        <div class="section-head"><h2>Conjunctions</h2></div>
        @if(conjunctions.isEmpty())
            <p class="muted">The last scan found nothing passing close to this
                object.</p>
        @else
            <div class="table-scroll">
                <table class="linked">
                    <thead>
                    <tr>
                        <th>Closest approach (UTC)</th>
                        <th>Other object</th>
                        <th>Type</th>
                        <th class="num">Miss (km)</th>
                        <th class="num">Speed (m/s)</th>
                        <th class="num">Estimated Pc</th>
                    </tr>
                    </thead>
                    <tbody>
                    @template.fragments.conjunctionRows(conjunctions = conjunctions, hiddenNoradId = satellite.noradCatId())
                    </tbody>
                </table>
            </div>
        @endif
    </section>
</main>

@template.fragments.footer()
<script src="/js/field.js"></script>
</body>
</html>
