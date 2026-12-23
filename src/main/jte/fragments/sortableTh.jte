@import io.salad109.conjunctiondetector.ui.internal.View
@import org.springframework.data.domain.Sort

@param Sort.Order sort
@param String field
@param String label
@param boolean num = true
<%-- The direction the first click sorts in --%>
@param String first = "asc"
!{boolean active = field.equals(sort.getProperty());}
<th aria-sort="${!active ? null : sort.isAscending() ? "ascending" : "descending"}" class="${num ? "num" : null}">
    <a id="sort-${field}" href="${View.link("sort", field + "," + (!active ? first : sort.isAscending() ? "desc" : "asc"))}">${label}</a></th>
