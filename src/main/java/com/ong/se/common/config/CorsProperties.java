package com.ong.se.common.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration CORS restrictive. Les origines autorisées sont fournies par
 * l'environnement ; aucune origine sauvage n'est acceptée par défaut.
 */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(
		List<String> allowedOrigins,
		List<String> allowedMethods,
		List<String> allowedHeaders,
		List<String> exposedHeaders,
		boolean allowCredentials,
		long maxAge) {
}
