// Classe Java AuthOpenApiDocumentationIntegrationTest du backend S&E.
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

				.andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.responses.401").exists())
				.andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.responses.429").exists())

				.andExpect(jsonPath("$.paths['/api/v1/auth/forgot-password'].post.responses.503").exists())

				.andExpect(jsonPath("$.paths['/api/v1/auth/reset-password'].post.responses.401").exists())
				.andExpect(jsonPath("$.paths['/api/v1/auth/reset-password'].post.responses.400").exists())

				.andExpect(jsonPath("$.paths['/api/v1/auth/change-password'].post.responses.401").exists());
	}

	@Test
	void publicEndpointsDeclareNoSecurityRequirement() throws Exception {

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

	@Test
	void paginationParametersAreDocumented() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/v1/projects'].get.parameters[?(@.name == 'page')].description")
						.isNotEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/projects'].get.parameters[?(@.name == 'size')].description")
						.isNotEmpty())
				.andExpect(jsonPath("$.paths['/api/v1/projects'].get.parameters[?(@.name == 'sort')].description")
						.isNotEmpty());
	}
}
