package com.ong.se.identity.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.api.dto.AcceptInvitationRequest;
import com.ong.se.identity.api.dto.OrganizationInvitationRequest;
import com.ong.se.identity.api.dto.OrganizationInvitationView;
import com.ong.se.identity.application.OrganizationInvitationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/org-invitations")
@Tag(name = "Invitations organisation")
public class OrganizationInvitationController {

	private final OrganizationInvitationService service;
	private final ApiResponseFactory responseFactory;

	public OrganizationInvitationController(OrganizationInvitationService service, ApiResponseFactory responseFactory) {
		this.service = service;
		this.responseFactory = responseFactory;
	}

	@PostMapping
	@PreAuthorize("hasAuthority('user:provision')")
	@Operation(summary = "Cr?er une invitation d'organisation", description = "Cr?e une invitation pour un email dans l'organisation courante. Droit: user:provision.")
	public ResponseEntity<ApiResponse<OrganizationInvitationView>> create(@AuthenticationPrincipal AuthenticatedUser principal,
			@Valid @RequestBody OrganizationInvitationRequest request) {
		return ResponseEntity.ok(responseFactory.ok(service.create(principal, request)));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('user:provision')")
	@Operation(summary = "Lister les invitations d'organisation", description = "Liste les invitations de l'organisation courante. Droit: user:provision.")
	public ResponseEntity<ApiResponse<List<OrganizationInvitationView>>> list(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.list(principal)));
	}

	@PostMapping("/{invitationId}/revoke")
	@PreAuthorize("hasAuthority('user:provision')")
	@Operation(summary = "R?voquer une invitation d'organisation", description = "R?voque une invitation en attente. Droit: user:provision.")
	public ResponseEntity<ApiResponse<OrganizationInvitationView>> revoke(@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable UUID invitationId) {
		return ResponseEntity.ok(responseFactory.ok(service.revoke(principal, invitationId)));
	}

	@PostMapping("/accept")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Accepter une invitation d'organisation", description = "Accepte une invitation avec le token re?u (email du compte doit correspondre).")
	public ResponseEntity<ApiResponse<OrganizationInvitationView>> accept(@AuthenticationPrincipal AuthenticatedUser principal,
			@Valid @RequestBody AcceptInvitationRequest request) {
		return ResponseEntity.ok(responseFactory.ok(service.accept(principal, request)));
	}
}
