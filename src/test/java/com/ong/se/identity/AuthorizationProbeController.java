// Classe Java AuthorizationProbeController du backend S&E.
package com.ong.se.identity;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;

@RestController
@RequestMapping("/api/v1/_probe")
class AuthorizationProbeController {

	private final ScopeGuard scopeGuard;

	private final ApiResponseFactory responses;

	AuthorizationProbeController(ScopeGuard scopeGuard, ApiResponseFactory responses) {
		this.scopeGuard = scopeGuard;
		this.responses = responses;
	}

	@GetMapping("/permission")
	@PreAuthorize("hasAuthority('audit:read')")
	ResponseEntity<ApiResponse<Map<String, String>>> permission(
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity
				.ok(responses.ok(Map.of("result", "granted", "userId", String.valueOf(principal.userId()))));
	}

	@GetMapping("/organization/{organizationId}")
	ResponseEntity<ApiResponse<Map<String, String>>> organization(@PathVariable UUID organizationId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		scopeGuard.requireOrganization(principal.userId(), organizationId);
		return ResponseEntity.ok(responses.ok(Map.of("result", "in-scope")));
	}
}
