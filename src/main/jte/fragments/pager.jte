@import io.salad109.conjunctiondetector.ui.internal.View
@import org.springframework.data.domain.Page

@param Page<?> page
<%-- top or bottom, for unique IDs. htmx only keeps keyboard focus on elements with an ID. --%>
@param String place
@if(page.getTotalPages() > 0)
    <form class="pager" method="get">
        @if(page.hasPrevious())
            <a rel="prev" id="prev-${place}" href="${View.link("page", page.getNumber())}">Previous</a>
        @endif
        <label>Page
            <input inputmode="numeric" min="1" name="page" type="number" id="page-${place}"
                   max="${page.getTotalPages()}" value="${page.getNumber() + 1}">
            of <span>${View.count(page.getTotalPages())}</span></label>
        @for(var param : View.params().entrySet())
            @if(!param.getKey().equals("page"))
                @for(String value : param.getValue())
                    <input name="${param.getKey()}" value="${value}" type="hidden">
                @endfor
            @endif
        @endfor
        @if(page.hasNext())
            <a rel="next" id="next-${place}" href="${View.link("page", page.getNumber() + 2)}">Next</a>
        @endif
    </form>
@endif
