// Controleur REST M3 : realisations indicateurs.
package com.ong.se.indicator.api;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.indicator.api.dto.RealisationView;
import com.ong.se.indicator.api.dto.RejectRealisationRequest;
import com.ong.se.indicator.api.dto.UpdateRealisationRequest;
import com.ong.se.indicator.application.IndicatorService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/realisations")
@Validated
@Tag(name = "Indicateurs - Réalisations")
public class RealisationController {

	private final IndicatorService service;
	private final ApiResponseFactory responseFactory;

	public RealisationController(IndicatorService service, ApiResponseFactory responseFactory) {
		this.service = service;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/pending")
	@PreAuthorize("hasAuthority('indicator:validate_realisation')")
	@Operation(summary = "Mesures à valider par l'utilisateur")
	public ResponseEntity<ApiResponse<java.util.List<com.ong.se.indicator.api.dto.PendingRealisationView>>> pending(
			@org.springframework.web.bind.annotation.RequestParam(required = false) UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.pendingForValidation(principal, projectId)));
	}

	@GetMapping("/{realisationId}")
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Détail réalisation")
	public ResponseEntity<ApiResponse<RealisationView>> get(@PathVariable UUID realisationId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.getRealisation(principal, realisationId)));
	}

	@PatchMapping("/{realisationId}")
	@PreAuthorize("hasAuthority('indicator:create_realisation')")
	@Operation(summary = "Corriger une réalisation non validée")
	public ResponseEntity<ApiResponse<RealisationView>> update(@PathVariable UUID realisationId,
			@Valid @RequestBody UpdateRealisationRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.updateRealisation(principal, realisationId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{realisationId}/validate")
	@PreAuthorize("hasAuthority('indicator:validate_realisation')")
	@Operation(summary = "Valider réalisation")
	public ResponseEntity<ApiResponse<RealisationView>> validate(@PathVariable UUID realisationId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.validateRealisation(principal, realisationId,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{realisationId}/reject")
	@PreAuthorize("hasAuthority('indicator:validate_realisation')")
	@Operation(summary = "Rejeter réalisation")
	public ResponseEntity<ApiResponse<RealisationView>> reject(@PathVariable UUID realisationId,
			@Valid @RequestBody RejectRealisationRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.rejectRealisation(principal, realisationId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}
}
