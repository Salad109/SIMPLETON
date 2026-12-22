package io.salad109.conjunctiondetector.ui.internal;

import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Display formatting for the templates.
 */
@Component("fmt")
public class DisplayFormat {

    public String minute(OffsetDateTime time) {
        return time.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH));
    }

    public String second(OffsetDateTime time) {
        return time.format(DateTimeFormatter.ofPattern("d MMM HH:mm:ss", Locale.ENGLISH));
    }

    public String probability(double pc) {
        if (pc == 0) return "not computed";
        if (pc < 1e-10) return "< 1e-10";
        return String.format(Locale.ROOT, "%.1e", pc).replace("e-0", "e-");
    }
}
