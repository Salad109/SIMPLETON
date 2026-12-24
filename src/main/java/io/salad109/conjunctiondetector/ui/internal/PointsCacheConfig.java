package io.salad109.conjunctiondetector.ui.internal;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

@Configuration
public class PointsCacheConfig {

    // Browsers keep the dot plot data and only download it again after it changes
    @Bean
    public FilterRegistrationBean<ShallowEtagHeaderFilter> pointsEtagFilter() {
        ShallowEtagHeaderFilter filter = new ShallowEtagHeaderFilter();
        filter.setWriteWeakETag(true); // Tomcat doesn't gzip responses with a strong one
        FilterRegistrationBean<ShallowEtagHeaderFilter> registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/points/*");
        return registration;
    }
}
