@import io.salad109.conjunctiondetector.conjunction.ScanResult
@import io.salad109.conjunctiondetector.ingestion.SyncResult
@import io.salad109.conjunctiondetector.ui.internal.View
@import io.salad109.conjunctiondetector.ui.internal.StatsService.StatsSnapshot
@import java.util.List

@param StatsSnapshot snap
@param int thresholdKm
@param int lookaheadHours
!{var scans = snap.successfulScans();}
!{var syncs = snap.successfulSyncs();}
!{var b = snap.breakdown();}
!{long n = snap.satelliteCount();}
<!DOCTYPE html>
<html lang="en">
@template.fragments.head(title = "Overview")
<body>

<header class="top">
    @template.fragments.nav(activePage = "stats")
    @if(scans.isEmpty())
        <h1>No scan has finished yet</h1>
    @else
        <h1>${View.count(snap.activeConjunctionCount())} close approaches in ${lookaheadHours} hours</h1>
    @endif
    <p class="lede">SIMPLETON predicts which satellites and pieces of debris will pass within ${thresholdKm} km of each
        other, using public orbit data.</p>
    @if(!scans.isEmpty())
        <p class="lede">
            Each dot is a pair of objects, placed by how fast they pass each other and how far apart. The vertical lines are
            mostly Starlink passing Starlink, whose orbits cross at the same few angles. Click a dot to see its orbits.
        </p>
        <div class="field tall" data-field="conjunctions"></div>
    @endif
</header>

<main>
    @if(!scans.isEmpty())
        <section>
            <div class="section-head">
                <h2>Closest passes</h2>
                <span class="muted">Public orbit data is only good to about a kilometer, so take the order loosely</span>
            </div>
            <div class="table-scroll">
                <table class="linked" id="closest">
                    <thead>
                    <tr>
                        <th>Closest approach (UTC)</th>
                        <th>Object 1</th>
                        <th>Type</th>
                        <th>Object 2</th>
                        <th>Type</th>
                        <th class="num">Miss (km)</th>
                        <th class="num">Speed (m/s)</th>
                        <th class="num">Estimated Pc</th>
                    </tr>
                    </thead>
                    <tbody>
                    @template.fragments.conjunctionRows(conjunctions = snap.closest())
                    </tbody>
                </table>
            </div>
            <p style="margin-top:14px"><a href="/conjunctions?sort=missDistanceKm,asc">All conjunctions by distance</a></p>
        </section>
    @endif

    @if(scans.size() > 1)
        <section>
            <div class="section-head">
                <h2>History</h2>
                <span class="muted" id="history-readout">Normally one sync and one scan every six hours. Each scan covers the next ${lookaheadHours} hours, including pairs flying together.</span>
            </div>
            <h3>Conjunctions found</h3>
            <div class="history" data-series="conjunctions"></div>
            <h3>Objects in the catalog</h3>
            <div class="history" data-series="objects"></div>
        </section>
    @endif

    @if(n > 0)
        <section class="cols" style="--col:300px">
            <div>
                <div class="section-head"><h2>Orbits</h2></div>
                <div class="bars">
                    @template.fragments.barRow(label = "Low (LEO)", count = b.leoCount(), total = n)
                    @template.fragments.barRow(label = "Medium (MEO)", count = b.meoCount(), total = n)
                    @template.fragments.barRow(label = "Geostationary (GEO)", count = b.geoCount(), total = n)
                    @template.fragments.barRow(label = "Elliptical, other", count = n - b.leoCount() - b.meoCount() - b.geoCount(), total = n)
                </div>
            </div>
            <div>
                <div class="section-head"><h2>Object types</h2></div>
                <div class="bars">
                    @template.fragments.barRow(label = "Payload", count = b.payloadCount(), total = n)
                    @template.fragments.barRow(label = "Debris", count = b.debrisCount(), total = n)
                    @template.fragments.barRow(label = "Rocket body", count = b.rocketBodyCount(), total = n)
                    @template.fragments.barRow(label = "Unknown", count = b.unknownCount(), total = n)
                </div>
            </div>
            <div>
                <div class="section-head"><h2>Most common names</h2></div>
                <div class="bars">
                    @for(var token : b.topNameTokens())
                        @template.fragments.barRow(label = token.fragment(), count = token.count(), total = n)
                    @endfor
                </div>
            </div>
        </section>
    @endif

    <section class="cols">
        <div>
            <div class="section-head"><h2>Recent scans</h2></div>
            <div class="table-scroll">
                <table>
                    <thead>
                    <tr>
                        <th>Started (UTC)</th>
                        <th class="num">Objects</th>
                        <th class="num">Conjunctions</th>
                        <th class="num">Took</th>
                    </tr>
                    </thead>
                    <tbody>
                    @for(ScanResult s : snap.recentScans())
                        <tr>
                            <td>${View.second(s.startedAt())}</td>
                            @if(s.successful())
                                <td class="num">${View.count(s.satellitesScanned())}</td>
                                <td class="num">${View.count(s.conjunctionsDetected())}</td>
                                <td class="num">${s.durationMs() / 1000} s</td>
                            @else
                                <td class="risk" colspan="3">Failed</td>
                            @endif
                        </tr>
                    @endfor
                    </tbody>
                </table>
            </div>
        </div>
        <div>
            <div class="section-head"><h2>Recent Space-Track syncs</h2></div>
            <div class="table-scroll">
                <table>
                    <thead>
                    <tr>
                        <th>Started (UTC)</th>
                        <th class="num">Added</th>
                        <th class="num">Updated</th>
                        <th class="num">Unchanged</th>
                        <th class="num">Skipped</th>
                        <th class="num">Removed</th>
                    </tr>
                    </thead>
                    <tbody>
                    @for(SyncResult s : snap.recentSyncs())
                        <tr>
                            <td>${View.second(s.startedAt())}</td>
                            @if(s.successful())
                                <td class="num">${View.count(s.objectsInserted())}</td>
                                <td class="num">${View.count(s.objectsUpdated())}</td>
                                <td class="num">${View.count(s.objectsUnchanged())}</td>
                                <td class="num">${View.count(s.objectsSkipped())}</td>
                                <td class="num">${View.count(s.objectsDeleted())}</td>
                            @else
                                <td class="risk" colspan="5">Failed</td>
                            @endif
                        </tr>
                    @endfor
                    </tbody>
                </table>
            </div>
        </div>
    </section>
</main>

@template.fragments.footer()
<script src="/js/field.js"></script>
@if(scans.size() > 1)
    <script>
        const scanHistory = {
            conjunctions: ${scans.stream().map(s -> List.of(s.startedAt().toEpochSecond(), s.conjunctionsDetected())).toList().toString()},
            objects: ${syncs.stream().map(s -> List.of(s.startedAt().toEpochSecond(), s.objectsTotal())).toList().toString()}
        };
    </script>
    <script src="/js/history.js"></script>
@endif
</body>
</html>
