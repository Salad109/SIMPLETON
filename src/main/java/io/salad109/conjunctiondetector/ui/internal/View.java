package io.salad109.conjunctiondetector.ui.internal;

import org.apache.commons.lang3.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponents;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/**
 * Everything the templates call.
 */
public final class View {

    private View() {
    }

    public static String minute(OffsetDateTime time) {
        return time.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH));
    }

    public static String second(OffsetDateTime time) {
        return time.format(DateTimeFormatter.ofPattern("d MMM HH:mm:ss", Locale.ENGLISH));
    }

    public static String probability(double pc) {
        if (pc == 0) return "not computed";
        if (pc < 1e-10) return "< 1e-10";
        return String.format(Locale.ROOT, "%.1e", pc).replace("e-0", "e-");
    }

    public static String timestamp(LocalDateTime time) {
        return time == null ? "-" : time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT));
    }

    public static String count(long count) {
        return String.format(Locale.ROOT, "%,d", count);
    }

    public static String decimal(Number number, int places) {
        return decimal(number, places, "");
    }

    public static String decimal(Number number, int places, String unit) {
        return number == null ? "-" : String.format(Locale.ROOT, "%,." + places + "f", number) + unit;
    }

    public static String capitalized(String text) {
        return text == null ? "-" : StringUtils.capitalize(text.toLowerCase(Locale.ROOT));
    }

    public static String orDash(Object value) {
        return value == null ? "-" : value.toString();
    }

    /**
     * The current URL with one parameter changed. Goes back to page 1 unless that parameter is the page.
     */
    public static String link(String param, Object value) {
        UriComponents url = ServletUriComponentsBuilder.fromCurrentRequest()
                .replaceQueryParam("page")
                .replaceQueryParam(param, value)
                .build();
        return url.getPath() + "?" + url.getQuery();
    }

    /**
     * The current URL's parameters, for forms to carry along.
     */
    public static Map<String, String[]> params() {
        return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest().getParameterMap();
    }
}
