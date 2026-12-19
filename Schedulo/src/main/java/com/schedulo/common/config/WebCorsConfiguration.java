package com.schedulo.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * ADDED for deployment: the frontend is hosted separately (e.g. Vercel) from this API,
 * so the browser needs CORS permission for cross-origin calls.
 *
 * Allowed origins come from SCHEDULO_CORS_ALLOWED_ORIGINS (default "*",
 * comma-separated for several origins). The API currently uses no cookies or
 * credentials, so a wildcard is safe; set the exact frontend origin when you have one.
 */
@Configuration
public class WebCorsConfiguration implements WebMvcConfigurer {
    private final String[] allowedOrigins;

    public WebCorsConfiguration(
            @Value("${schedulo.cors.allowed-origins:*}") String allowedOrigins) {
        this.allowedOrigins = allowedOrigins.split(",");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}
