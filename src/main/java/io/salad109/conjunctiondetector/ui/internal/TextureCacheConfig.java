package io.salad109.conjunctiondetector.ui.internal;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

@Configuration
public class TextureCacheConfig implements WebMvcConfigurer {

    // Browsers use a cached texture or library at once and check for a newer one in the background
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        CacheControl cacheControl = CacheControl.maxAge(Duration.ofMinutes(15)).staleWhileRevalidate(Duration.ofDays(365));
        registry.addResourceHandler("/*.avif")
                .addResourceLocations("classpath:/static/")
                .setCacheControl(cacheControl);
        registry.addResourceHandler("/vendor/**")
                .addResourceLocations("classpath:/static/vendor/")
                .setCacheControl(cacheControl);
    }
}
