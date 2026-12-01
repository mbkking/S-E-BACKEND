package com.ong.se.identity.api;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.identity.api.dto.PermissionGroup;
import com.ong.se.identity.application.PermissionCatalogService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Catalogue des permissions (Catalogue p. 6, U-08) : lecture seule, regroupé
 * par ressource. Le catalogue est seedé par migration (B-07) et ne se
 * configure que par les rôles.
 */
@RestController
@RequestMapping("/api/v1/permissions")
@Validated
@Tag(name = "Catalogue des permissions", description = "Permissions du socle, en lecture seule, groupées par "
		+ "ressource (U-08, B-07).")
public class PermissionController {

	private final PermissionCatalogService permissionCatalogService;

	private final ApiResponseFactory responseFactory;

	public PermissionController(PermissionCatalogService permissionCatalogService,
			ApiResponseFactory responseFactory) {
		this.permissionCatalogService = permissionCatalogService;
		this.responseFactory = responseFactory;
	}

	/**
	 * Catalogue complet (U-08) : chaque permission porte son code
	 * {@code ressource:action}, sa ressource, son action et sa description.
	 */
	@GetMapping
	@PreAuthorize("hasAuthority('permission:read')")
	@Operation(summary = "Consulter le catalogue des permissions", description = "Toutes les permissions du socle "
			+ "groupées par ressource et triées par code. Référentiel en lecture seule : les permissions ne se "
			+ "créent ni ne se modifient pas par API — uniquement par migration et par les rôles. "
			+ "Droit requis : `permission:read`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Catalogue groupé par ressource"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit permission:read absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<List<PermissionGroup>>> list() {
		return ResponseEntity.ok(responseFactory.ok(permissionCatalogService.grouped()));
	}
}
