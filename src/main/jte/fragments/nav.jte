<%-- activePage: stats, conjunctions, catalog, playground or empty --%>
@param String activePage = ""
<nav class="nav">
    <a class="brand" href="/"
       title="Satellite Intersection Monitoring Pipeline for Locating Every Threatening Orbital Neighbor">SIMPLETON</a>
    <a href="/" aria-current="${activePage.equals("stats") ? "page" : null}">Overview</a>
    <a href="/conjunctions" aria-current="${activePage.equals("conjunctions") ? "page" : null}">Conjunctions</a>
    <a href="/catalog" aria-current="${activePage.equals("catalog") ? "page" : null}">Catalog</a>
    <a href="/playground" aria-current="${activePage.equals("playground") ? "page" : null}">Playground</a>
    <a class="source" href="https://github.com/Salad109/SIMPLETON" target="_blank">GitHub</a>
    <button aria-label="Switch theme" onclick="toggleTheme()"></button>
</nav>
