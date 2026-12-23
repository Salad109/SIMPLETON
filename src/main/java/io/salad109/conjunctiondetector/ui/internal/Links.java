package io.salad109.conjunctiondetector.ui.internal;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponents;

/**
 * Sort and page links for the templates.
 */
@Component("links")
public class Links {

    /**
     * The current URL with one parameter changed. Goes back to page 1 unless that parameter is the page.
     */
    public String with(String param, Object value) {
        UriComponents url = ServletUriComponentsBuilder.fromCurrentRequest()
                .replaceQueryParam("page")
                .replaceQueryParam(param, value)
                .build();
        return url.getPath() + "?" + url.getQuery();
    }
}
