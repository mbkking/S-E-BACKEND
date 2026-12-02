// Controleur REST M1 Projets et programmes : CRUD projet, workflow statut et historique.
package com.ong.se.project.api;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.api.PageRequestFactory;
import com.ong.se.common.api.PageResponse;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.project.api.dto.CloseProjectRequest;
import com.ong.se.project.api.dto.CreateProjectRequest;
import com.ong.se.project.api.dto.ProjectDetail;
import com.ong.se.project.api.dto.ProjectHistoryView;
import com.ong.se.project.api.dto.ProjectListItem;
import com.ong.se.project.api.dto.SuspendProjectRequest;
import com.ong.se.project.api.dto.UpdateProjectRequest;
import com.ong.se.project.application.ProjectService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/projects")
@Validated
@Tag(name = "Projets", description = "Gestion du portefeuille projets M1 : CRUD, workflow statut, historique.")
public class ProjectController {

	private final ProjectService projectService;
	private final PageRequestFactory pageRequestFactory;
	private final ApiResponseFactory responseFactory;

	public ProjectController(ProjectService projectService, PageRequestFactory pageRequestFactory, ApiResponseFactory responseFactory) {
		this.projectService = projectService;
		this.pageRequestFactory = pageRequestFactory;
		this.responseFactory = responseFactory;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les projets", description = "Recherche et filtres projets dans le périmètre de l'appelant. Droit: project:read.")
	public ResponseEntity<ApiResponse<PageResponse<ProjectListItem>>> list(
			@RequestParam(required = false) String q,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) UUID donorId,
			@RequestParam(required = false) UUID managerId,
			@RequestParam(required = false) UUID regionId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), ProjectService.SORT_WHITELIST);
		Page<ProjectListItem> result = projectService.list(principal, q, status, donorId, managerId, regionId, from, to, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('project:create')")
	@Operation(summary = "Créer un projet", description = "Crée un projet en statut EN_PREPARATION. Droit: project:create.")
	public ResponseEntity<ApiResponse<ProjectDetail>> create(@Valid @RequestBody CreateProjectRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		ProjectDetail created = projectService.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/projects/" + created.id())).body(responseFactory.ok(created));
	}

	@GetMapping("/{projectId}")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Obtenir un projet", description = "Détail projet + objectifs. Hors périmètre/inconnu: 404. Droit: project:read.")
	public ResponseEntity<ApiResponse<ProjectDetail>> get(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.get(principal, projectId)));
	}

	@PatchMapping("/{projectId}")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Modifier un projet", description = "Modifie les champs autorisés si statut compatible. If-Match optionnel. Droit: project:update.")
	public ResponseEntity<ApiResponse<ProjectDetail>> update(@PathVariable UUID projectId,
			@RequestBody UpdateProjectRequest request,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.update(principal, projectId, request, ifMatch, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/{projectId}/history")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Historique projet", description = "Versions/événements projet. Droit: project:read.")
	public ResponseEntity<ApiResponse<PageResponse<ProjectHistoryView>>> history(@PathVariable UUID projectId,
			@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
			@RequestParam(required = false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
				com.ong.se.common.web.SortWhitelist.of("occurredAt", "action").withDefault("occurredAt", org.springframework.data.domain.Sort.Direction.DESC));
		Page<ProjectHistoryView> result = projectService.history(principal, projectId, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@PostMapping("/{projectId}/submit")
	@PreAuthorize("hasAuthority('project:submit')")
	@Operation(summary = "Soumettre un projet", description = "EN_PREPARATION -> SOUMIS. Droit: project:submit.")
	public ResponseEntity<ApiResponse<ProjectDetail>> submit(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.submit(principal, projectId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{projectId}/approve")
	@PreAuthorize("hasAuthority('project:approve')")
	@Operation(summary = "Approuver un projet", description = "SOUMIS -> APPROUVE. Droit: project:approve.")
	public ResponseEntity<ApiResponse<ProjectDetail>> approve(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.approve(principal, projectId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{projectId}/suspend")
	@PreAuthorize("hasAuthority('project:suspend')")
	@Operation(summary = "Suspendre un projet", description = "APPROUVE/EN_COURS -> SUSPENDU, motif obligatoire. Droit: project:suspend.")
	public ResponseEntity<ApiResponse<ProjectDetail>> suspend(@PathVariable UUID projectId,
			@Valid @RequestBody SuspendProjectRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.suspend(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{projectId}/resume")
	@PreAuthorize("hasAuthority('project:suspend')")
	@Operation(summary = "Reprendre un projet", description = "SUSPENDU -> EN_COURS. Droit: project:suspend.")
	public ResponseEntity<ApiResponse<ProjectDetail>> resume(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.resume(principal, projectId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{projectId}/close")
	@PreAuthorize("hasAuthority('project:close')")
	@Operation(summary = "Clôturer un projet", description = "Clôture après contrôles minimaux. Droit: project:close.")
	public ResponseEntity<ApiResponse<ProjectDetail>> close(@PathVariable UUID projectId,
			@RequestBody(required = false) CloseProjectRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.close(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	private static String sortString(Pageable pageable) {
		return pageable.getSort().stream()
				.map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase(Locale.ROOT))
				.collect(Collectors.joining(","));
	}
}
