package com.nina.sse.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Konfiguracija SSE konekcije
 * - CORS konfiguracija
 * - LastEventId header koji omoguvaca pracenje poslednje primljene poruke na klijent strani.
 * - U svrhe demoa dozvoljen je svaki origin, u praksi treba ograniciti na zeljene domene kojima ce biti dozvoljena konekcija
 *
 */
@Configuration
public class SseConfig {

    /**
     * konfiguracija sse endpoint-a
     * Header Last-Event-Id je izlozen radi reconnect mehanizma
     * @return
     */
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/sse/**")
                        .allowedOrigins("*")
                        .allowedMethods("GET")
                        .allowedHeaders("*")
                        .exposedHeaders("Last-Event-ID");

                registry.addMapping("/api/trigger-sse-event/**")
                        .allowedOrigins("*")
                        .allowedMethods("GET", "POST")
                        .allowedHeaders("*");
            }
        };
    }
}
