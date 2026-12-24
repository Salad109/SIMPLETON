@import io.salad109.conjunctiondetector.conjunction.ConjunctionInfo
@import io.salad109.conjunctiondetector.conjunction.ScanResult
@import io.salad109.conjunctiondetector.ui.internal.View
@import org.springframework.data.domain.Page
@import org.springframework.data.domain.Sort

@param Page<ConjunctionInfo> page
@param String q
@param String type
@param boolean hideStarlink
@param boolean includeFormations
@param int thresholdKm
@param int lookaheadHours
@param ScanResult scan = null
<%-- First only: the second is the tiebreaker --%>
!{Sort.Order sort = page.getSort().iterator().next();}
<!DOCTYPE html>
<html lang="en">
@template.fragments.head(title = "Conjunctions")
<body>

<header class="top with-field">
    @template.fragments.nav(activePage = "conjunctions")
    <div>
        <h1>Conjunctions</h1>
        @if(scan == null)
            <p class="lede">No scan has finished yet.</p>
        @else
            <p class="lede">
                Every pair predicted to pass within ${thresholdKm} km of each other in the ${lookaheadHours} hours from
                ${View.minute(scan.startedAt())} UTC. That scan compared ${View.count(scan.satellitesScanned())} objects
                in ${scan.durationMs() / 1000} seconds.
            </p>
            <p class="lede">Each dot is one pair: how fast they pass each other, and how far apart. Click one to see its
                orbits.</p>
        @endif
    </div>
    @if(scan != null)
        <div class="field" data-field="conjunctions"></div>
    @endif
</header>

<main hx-history-elt>
    <div hx-boost="true" hx-indicator="#results" hx-select="#results" hx-swap="outerHTML show:none" hx-target="#results"
         id="results">
        <div class="toolbar">
            <form action="/conjunctions" method="get">
                <input name="sort" value="${sort.getProperty()},${sort.isAscending() ? "asc" : "desc"}" type="hidden">
                <input aria-label="Search by name or NORAD ID" id="search" name="q" placeholder="Name or NORAD ID"
                       value="${q}" type="search">
                @template.fragments.typeSelect(type = type)
                <label><input id="starlink" name="hideStarlink" onchange="this.form.requestSubmit()"
                              checked="${hideStarlink}" type="checkbox" value="true">Hide Starlink pairs</label>
                <label><input id="formations" name="includeFormations" onchange="this.form.requestSubmit()"
                              checked="${includeFormations}" type="checkbox" value="true">Include pairs under 10 m/s</label>
            </form>
            @template.fragments.pager(page = page, place = "top")
        </div>

        <div class="table-scroll">
            <table class="linked">
                <thead>
                <tr>
                    @template.fragments.sortableTh(sort = sort, field = "tca", label = "Closest approach (UTC)", num = false)
                    <th>Object 1</th>
                    <th>Type</th>
                    <th>Object 2</th>
                    <th>Type</th>
                    @template.fragments.sortableTh(sort = sort, field = "missDistanceKm", label = "Miss (km)")
                    @template.fragments.sortableTh(sort = sort, field = "relativeVelocityMS", label = "Speed (m/s)", first = "desc")
                    @template.fragments.sortableTh(sort = sort, field = "collisionProbability", label = "Estimated Pc", first = "desc")
                </tr>
                </thead>
                <tbody hx-boost="false">
                @template.fragments.conjunctionRows(conjunctions = page)
                </tbody>
            </table>
        </div>

        @if(!page.isEmpty())
            <div class="toolbar">
                @template.fragments.pager(page = page, place = "bottom")
            </div>
        @elseif(page.getTotalPages() > 0)
            <p class="toolbar">
                <span>Nothing on this page. <a href="${View.link("page", 1)}">Go to page 1</a></span>
            </p>
        @elseif(scan != null)
            <p class="toolbar">
                <span>Nothing matches.${includeFormations ? "" : " Pairs under 10 m/s are hidden."} <a href="/conjunctions">Clear the filters</a></span>
            </p>
        @endif
    </div>
</main>

@template.fragments.footer()
<script src="/js/field.js"></script>
<script src="/vendor/htmx.min.js"></script>
</body>
</html>
