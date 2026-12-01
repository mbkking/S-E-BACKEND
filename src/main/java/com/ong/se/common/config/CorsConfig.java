// Classe Java CorsConfig du backend S&E.
package com.ong.se.common.config;

import java.util.List;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableConfigurationProperties(CorsProperties.class)
public class CorsConfig {

	@Bean
	public CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(defaultIfNull(properties.allowedOrigins(), List.of()));
		configuration.setAllowedMethods(defaultIfNull(properties.allowedMethods(), List.of("GET", "POST")));
		configuration.setAllowedHeaders(defaultIfNull(properties.allowedHeaders(), List.of()));
		configuration.setExposedHeaders(defaultIfNull(properties.exposedHeaders(), List.of()));
		configuration.setAllowCredentials(properties.allowCredentials());
		configuration.setMaxAge(properties.maxAge());

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}

	private List<String> defaultIfNull(List<String> values, List<String> fallback) {
		return values != null ? values : fallback;
	}
}
