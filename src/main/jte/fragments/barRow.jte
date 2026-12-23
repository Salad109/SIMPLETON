@import io.salad109.conjunctiondetector.ui.internal.View

<%-- One row of a .bars grid: label, bar scaled to count / total, count and percentage. --%>
@param String label
@param long count
@param long total
<span>${label}</span>
<div>
    <i style="--share:${count * 1.0 / total}"></i>
    <b>${View.count(count)}</b>
    <span class="muted">${View.decimal(count * 100.0 / total, 1)}%</span>
</div>
