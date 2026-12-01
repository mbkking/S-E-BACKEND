// Classe Java HealthControllerIntegrationTest du backend S&E.
package com.ong.se.health;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.ong.se.support.PostgresIntegrationTest;

@AutoConfigureMockMvc
class HealthControllerIntegrationTest extends PostgresIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void healthIsPublicAndUsesTheCommonEnvelope() throws Exception {
		mockMvc.perform(get("/api/v1/health"))
				.andExpect(status().isOk())
				.andExpect(header().exists("X-Request-Id"))
				.andExpect(header().exists("X-Correlation-Id"))
				.andExpect(jsonPath("$.data.status").value("UP"))
				.andExpect(jsonPath("$.data.application").value("S-E-backend"))
				.andExpect(jsonPath("$.data.serverTime").isNotEmpty())
				.andExpect(jsonPath("$.meta.requestId").isNotEmpty())
				.andExpect(jsonPath("$.meta.timestamp").isNotEmpty());
	}

	@Test
	void protectedEndpointReturns401ProblemWithoutLeakingDetails() throws Exception {
		mockMvc.perform(get("/api/v1/users"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
				.andExpect(jsonPath("$.requestId").isNotEmpty())
				.andExpect(jsonPath("$.detail").value("Authentification requise ou jeton invalide."));
	}

	@Test
	void openApiDocumentIsAvailableAndContainsHealth() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("API S-E-backend"))
				.andExpect(jsonPath("$.paths['/api/v1/health']").exists());
	}

	@Test
	void unknownApiRouteRequiresAuthentication() throws Exception {
		mockMvc.perform(get("/api/v1/inexistant"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}
}
