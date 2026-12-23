@param int status
@param String reason = null
<!DOCTYPE html>
<html lang="en">
@template.fragments.head(title = String.valueOf(status))
<body>

<header class="top">
    @template.fragments.nav()
    <h1>${reason != null ? reason : status == 404 ? "Page not found" : "Something went wrong"}</h1>
    @if(reason != null && reason.startsWith("Conjunction"))
        <p class="lede">Every scan replaces the whole conjunction list, so links to single
            conjunctions stop working after a few hours. <a href="/conjunctions">See the current list</a></p>
    @endif
</header>

<main></main>

@template.fragments.footer()
</body>
</html>
