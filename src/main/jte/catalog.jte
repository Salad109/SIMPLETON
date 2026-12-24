@import io.salad109.conjunctiondetector.ingestion.SyncResult
@import io.salad109.conjunctiondetector.satellite.SatelliteBriefInfo
@import io.salad109.conjunctiondetector.ui.internal.View
@import org.springframework.data.domain.Page
@import org.springframework.data.domain.Sort
@import java.util.List

@param Page<SatelliteBriefInfo> page
@param long total
@param String q
@param String type
@param String orbit
@param boolean withConjunctions
@param SyncResult sync = null
<%-- First only: the second is the tiebreaker --%>
!{Sort.Order sort = page.getSort().iterator().next();}
<!DOCTYPE html>
<html lang="en">
@template.fragments.head(title = "Catalog")
<body>

<header class="top with-field">
    @template.fragments.nav(activePage = "catalog")
    <div>
        <h1>${View.count(total)} objects tracked</h1>
        <p class="lede">Not everything ever launched: only objects still in orbit whose Space-Track data is under 10 days old
            and good enough to predict where they will be.</p>
        <p class="lede">Each dot is one object: how far out its orbit reaches, and how steeply it is tilted against the
            equator. Click one to see it.</p>
        @if(sync == null)
            <p class="lede">Nothing has been synced from Space-Track yet.</p>
        @elseif(sync.successful())
            <p class="lede">Synced with Space-Track on ${View.minute(sync.startedAt())} UTC: ${View.count(sync.objectsInserted())}
                added, ${View.count(sync.objectsUpdated())} updated, ${View.count(sync.objectsDeleted())} removed.</p>
        @else
            <p class="lede">The Space-Track sync on ${View.minute(sync.startedAt())} UTC failed. This is the catalog from
                before it.</p>
        @endif
    </div>
    <div class="field" data-field="orbits"></div>
</header>

<main hx-history-elt>
    <div hx-boost="true" hx-indicator="#results" hx-select="#results" hx-swap="outerHTML show:none" hx-target="#results"
         id="results">
        <div class="toolbar">
            <form action="/catalog" method="get">
                <input name="sort" value="${sort.getProperty()},${sort.isAscending() ? "asc" : "desc"}" type="hidden">
                <input aria-label="Search by name or NORAD ID" id="search" name="q" placeholder="Name or NORAD ID"
                       value="${q}" type="search">
                @template.fragments.typeSelect(type = type)
                <select aria-label="Orbit" id="orbit" name="orbit" onchange="this.form.requestSubmit()">
                    <option value="">Any orbit</option>
                    @for(String option : List.of("LEO", "MEO", "GEO"))
                        <option selected="${option.equals(orbit)}" value="${option}">${option}</option>
                    @endfor
                </select>
                <label><input id="with-conjunctions" name="withConjunctions" onchange="this.form.requestSubmit()"
                              checked="${withConjunctions}" type="checkbox" value="true">Only with conjunctions</label>
            </form>
            @template.fragments.pager(page = page, place = "top")
        </div>

        <div class="table-scroll">
            <table class="linked">
                <thead>
                <tr>
                    @template.fragments.sortableTh(sort = sort, field = "noradCatId", label = "NORAD ID", num = false)
                    <th>Name</th>
                    <th>Type</th>
                    <th>Country</th>
                    @template.fragments.sortableTh(sort = sort, field = "perigeeKm", label = "Perigee (km)")
                    @template.fragments.sortableTh(sort = sort, field = "apogeeKm", label = "Apogee (km)")
                    @template.fragments.sortableTh(sort = sort, field = "inclination", label = "Inclination")
                    @template.fragments.sortableTh(sort = sort, field = "period", label = "Period (min)")
                    @template.fragments.sortableTh(sort = sort, field = "conjunctionCount", label = "Conjunctions", first = "desc")
                </tr>
                </thead>
                <tbody hx-boost="false">
                @for(SatelliteBriefInfo s : page)
                    <tr>
                        <td><a class="row-link" href="/satellites/${s.noradCatId()}">${s.noradCatId()}</a></td>
                        <td>${s.objectName()}</td>
                        <td class="type">${s.objectType()}</td>
                        <td class="muted">${View.orDash(s.countryCode())}</td>
                        <td class="num">${View.decimal(s.perigee(), 1)}</td>
                        <td class="num">${View.decimal(s.apogee(), 1)}</td>
                        <td class="num">${View.decimal(s.inclination(), 2, "°")}</td>
                        <td class="num">${View.decimal(s.period(), 1)}</td>
                        <td class="num">${s.conjunctions()}</td>
                    </tr>
                @endfor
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
        @elseif(total > 0)
            <p class="toolbar">
                <span>Nothing matches. <a href="/catalog">Clear the filters</a></span>
            </p>
        @endif
    </div>
</main>

@template.fragments.footer()
<script src="/js/field.js"></script>
<script src="/vendor/htmx.min.js"></script>
</body>
</html>
