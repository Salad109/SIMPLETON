@import java.util.List

@param String type
<select aria-label="Object type" id="type" name="type" onchange="this.form.requestSubmit()">
    <option value="">Any type</option>
    @for(String option : List.of("PAYLOAD", "DEBRIS", "ROCKET BODY", "UNKNOWN"))
        <option selected="${option.equals(type)}" value="${option}">${option.toLowerCase()}</option>
    @endfor
</select>
