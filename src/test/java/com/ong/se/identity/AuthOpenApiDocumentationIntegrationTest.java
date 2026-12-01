package com.ong.se.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.support.PostgresIntegrationTest;

/**
 * E4 — OpenAPI (N-09) : les sept endpoints du groupe authentification doivent
 * être documentés avec un résumé, des codes de réponse et la sécurité associée.
 */
@AutoConfigureMockMvc
@Transactional
class AuthOpenApiDocumentationIntegrationTest extends PostgresIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void everyAuthEndpointIsDocumented() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.summary").isNotEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/auth/refresh'].post.summary").isNotEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.summary").isNotEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/auth/me'].get.summary").isNotEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/auth/forgot-password'].post.summary").isNotEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/auth/reset-password'].post.summary").isNotEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/auth/change-password'].post.summary").isNotEmpty());
	}

	@Test
	void documentedErrorCodesMatchTheContract() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				// Login : 401 neutre et 429 documentés.
				.andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.responses.401").exists())
				.andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.responses.429").exists())
				// Récupération : 503 sans canal d'email.
				.andExpect(jsonPath("$.paths['/api/v1/auth/forgot-password'].post.responses.503").exists())
				// Réinitialisation : jeton usage unique.
				.andExpect(jsonPath("$.paths['/api/v1/auth/reset-password'].post.responses.401").exists())
				.andExpect(jsonPath("$.paths['/api/v1/auth/reset-password'].post.responses.400").exists())
				// Changement : ancien mot de passe exigé.
				.andExpect(jsonPath("$.paths['/api/v1/auth/change-password'].post.responses.401").exists());
	}

	@Test
	void publicEndpointsDeclareNoSecurityRequirement() throws Exception {
		// Pas de sécurité globale ; les endpoints publics portent une exigence
		// explicitement vide (« aucun jeton requis ») : Swagger UI ne réclame
		// alors aucun bearer à tort.
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.security").doesNotExist())
				.andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security").isEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/auth/refresh'].post.security").isEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/auth/forgot-password'].post.security").isEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/auth/reset-password'].post.security").isEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/health'].get.security").isEmpty());
	}

	@Test
	void theBearerSchemeIsRegisteredForAuthenticatedEndpoints() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
				.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
				.andExpect(jsonPath("$.paths['/api/v1/auth/me'].get.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.paths['/api/v1/auth/change-password'].post.security[0].bearerAuth").exists());
	}
}
