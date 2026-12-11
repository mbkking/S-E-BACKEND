package com.ong.se.project.api;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.project.api.dto.CreateIncidentRequest;
import com.ong.se.project.api.dto.IncidentView;
import com.ong.se.project.api.dto.UpdateIncidentRequest;
import com.ong.se.project.application.ProjectIncidentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/incidents")
@Validated
@Tag(name = "Projets - Incidents")
public class ProjectIncidentController {

	private final ProjectIncidentService service;
	private final ApiResponseFactory responseFactory;

	public ProjectIncidentController(ProjectIncidentService service, ApiResponseFactory responseFactory) {
		this.service = service;
		this.responseFactory = responseFactory;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les incidents d'un projet")
	public ResponseEntity<ApiResponse<List<IncidentView>>> list(@PathVariable UUID projectId,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String severity,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.list(principal, projectId, status, severity, from, to)));
	}

	@GetMapping("/{incidentId}")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Détail d'un incident")
	public ResponseEntity<ApiResponse<IncidentView>> get(@PathVariable UUID projectId,
			@PathVariable UUID incidentId, @AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.get(principal, projectId, incidentId)));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Créer un incident")
	public ResponseEntity<ApiResponse<IncidentView>> create(@PathVariable UUID projectId,
			@Valid @RequestBody CreateIncidentRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.create(principal, projectId, request)));
	}

	@PatchMapping("/{incidentId}")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Modifier un incident")
	public ResponseEntity<ApiResponse<IncidentView>> update(@PathVariable UUID projectId,
			@PathVariable UUID incidentId, @Valid @RequestBody UpdateIncidentRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.update(principal, projectId, incidentId, request)));
	}

	@DeleteMapping("/{incidentId}")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Supprimer un incident")
	public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID projectId, @PathVariable UUID incidentId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		service.delete(principal, projectId, incidentId);
		return ResponseEntity.ok(responseFactory.ok(null));
	}
}
