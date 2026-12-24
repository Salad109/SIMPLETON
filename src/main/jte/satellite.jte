@import io.salad109.conjunctiondetector.conjunction.ConjunctionInfo
@import io.salad109.conjunctiondetector.satellite.SatelliteBriefInfo
@import io.salad109.conjunctiondetector.satellite.SatelliteDetails
@import io.salad109.conjunctiondetector.ui.internal.View
@import org.springframework.data.domain.Page
@import java.util.List

@param SatelliteDetails satellite
@param List<ConjunctionInfo> conjunctions
@param Page<SatelliteBriefInfo> sameLaunch
<!DOCTYPE html>
<html lang="en">
@template.fragments.head(title = satellite.objectName())
<body>

<header class="top object">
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
        <h2>Orbit</h2>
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
            <dt>Epoch</dt>
            <dd>${View.second(satellite.epoch())} UTC</dd>
        </dl>
        <pre class="tle">${satellite.tleLine1()}
${satellite.tleLine2()}</pre>
        @if(sameLaunch.getTotalElements() > 1)
            <h2>Filed under the same launch (${View.count(sameLaunch.getTotalElements() - 1)})</h2>
            <ul class="launched">
                @for(SatelliteBriefInfo other : sameLaunch.stream().filter(s -> s.noradCatId() != satellite.noradCatId()).limit(6).toList())
                    <li><a href="/satellites/${other.noradCatId()}">${other.objectName()}</a>
                        <span class="norad">${other.noradCatId()}</span></li>
                @endfor
            </ul>
            @if(sameLaunch.getTotalElements() > 7)
                <a href="/catalog?q=${satellite.objectId().substring(0, 8)}">and ${View.count(sameLaunch.getTotalElements() - 7)} more</a>
            @endif
        @endif
    </div>
    <div class="field" data-field="orbits">
        @if(satellite.apogeeKm() != null && satellite.inclination() != null)
            <div class="mark here" data-x="${satellite.apogeeKm()}" data-y="${satellite.inclination()}"></div>
        @endif
    </div>
    @template.fragments.viewer()
</header>

<main>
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
<script>
    const orbits = {objects: [{tle1: "${satellite.tleLine1()}", tle2: "${satellite.tleLine2()}"}]};
</script>
<script src="/js/field.js"></script>
</body>
</html>
