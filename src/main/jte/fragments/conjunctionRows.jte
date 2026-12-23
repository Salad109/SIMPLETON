@import io.salad109.conjunctiondetector.conjunction.ConjunctionInfo
@import io.salad109.conjunctiondetector.ui.internal.View

@param Iterable<ConjunctionInfo> conjunctions
<%-- The satellite whose page this is on --%>
@param int hiddenNoradId = 0
@for(ConjunctionInfo c : conjunctions)
    <tr data-id="${c.id()}">
        <td><a class="row-link" href="/conjunctions/${c.id()}">${View.second(c.tca())}</a></td>
        @if(c.object1NoradId() != hiddenNoradId)
            <td>
                <a href="/satellites/${c.object1NoradId()}">${c.object1Name()}</a>
                <span class="norad">${c.object1NoradId()}</span>
            </td>
            <td class="type">${c.object1Type()}</td>
        @endif
        @if(c.object2NoradId() != hiddenNoradId)
            <td>
                <a href="/satellites/${c.object2NoradId()}">${c.object2Name()}</a>
                <span class="norad">${c.object2NoradId()}</span>
            </td>
            <td class="type">${c.object2Type()}</td>
        @endif
        <td class="num">${View.decimal(c.missDistanceKm(), 3)}</td>
        <td class="num">${View.decimal(c.relativeVelocityMS(), 0)}</td>
        <td class="num muted">${View.probability(c.collisionProbability())}</td>
    </tr>
@endfor
