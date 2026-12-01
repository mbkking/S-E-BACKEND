// Controleur REST technique : verifie la disponibilite du service.
package com.ong.se.health;

import java.time.Clock;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Santé", description = "Disponibilité technique du service")
public class HealthController {

	private final ApiResponseFactory responses;
	private final Clock clock;
	private final String applicationName;

	public HealthController(ApiResponseFactory responses, Clock clock,
			@Value("${spring.application.name:S-E-backend}") String applicationName) {
		this.responses = responses;
		this.clock = clock;
		this.applicationName = applicationName;
	}

	@GetMapping("/health")
	@Operation(summary = "Vérifier la disponibilité du service", security = {})
	public ApiResponse<HealthResponse> health() {
		return responses.ok(new HealthResponse("UP", applicationName, clock.instant()));
	}
}
