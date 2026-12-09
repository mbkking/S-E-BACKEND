// Controleur REST de l'organisation courante du deploiement.
package com.ong.se.organization.api;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.application.CurrentUserService;
import com.ong.se.organization.api.dto.OrganizationView;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/organization")
@Tag(name = "Organisation", description = "Organisation courante du deploiement.")
public class OrganizationController {

	private final CurrentUserService currentUserService;
	private final ApiResponseFactory responseFactory;

	public OrganizationController(CurrentUserService currentUserService, ApiResponseFactory responseFactory) {
		this.currentUserService = currentUserService;
		this.responseFactory = responseFactory;
	}

	@GetMapping({"", "/current"})
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Obtenir l'organisation courante",
			description = "Retourne l'organisation de l'utilisateur authentifie (identifiant, code, nom).")
	public ResponseEntity<ApiResponse<OrganizationView>> current(
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(currentUserService.currentOrganization(principal)));
	}
}
