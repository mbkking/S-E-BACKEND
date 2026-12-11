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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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
import com.ong.se.document.api.dto.DocumentView;
import com.ong.se.document.application.DocumentService;
import com.ong.se.project.api.dto.ActivityView;
import com.ong.se.project.api.dto.AssignProjectTeamRequest;
import com.ong.se.project.api.dto.CalendarItemView;
import com.ong.se.project.api.dto.CloseProjectRequest;
import com.ong.se.project.api.dto.ComponentView;
import com.ong.se.project.api.dto.CreateComponentRequest;
import com.ong.se.project.api.dto.CreateObjectiveRequest;
import com.ong.se.project.api.dto.CreateProjectRequest;
import com.ong.se.project.api.dto.ObjectiveView;
import com.ong.se.project.api.dto.ProjectDetail;
import com.ong.se.project.api.dto.ProjectHistoryView;
import com.ong.se.project.api.dto.ProjectListItem;
import com.ong.se.project.api.dto.ProjectStructureNodeView;
import com.ong.se.project.api.dto.ProjectSummaryView;
import com.ong.se.project.api.dto.ProjectSummaryDetailView;
import com.ong.se.project.api.dto.ProjectTeamView;
import com.ong.se.project.api.dto.ProjectZoneView;
import com.ong.se.project.api.dto.ProjectProgressMethodRequest;
import com.ong.se.project.api.dto.ReplaceCalendarRequest;
import com.ong.se.project.api.dto.ReplaceProjectZonesRequest;
import com.ong.se.project.api.dto.SuspendProjectRequest;
import com.ong.se.project.api.dto.UpdateProjectRequest;
import com.ong.se.project.application.ProjectService;
import com.ong.se.project.application.ProjectSummaryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
	private final ProjectSummaryService summaryService;
	private final DocumentService documentService;
	private final PageRequestFactory pageRequestFactory;
	private final ApiResponseFactory responseFactory;

	public ProjectController(ProjectService projectService, ProjectSummaryService summaryService,
			DocumentService documentService, PageRequestFactory pageRequestFactory, ApiResponseFactory responseFactory) {
		this.projectService = projectService;
		this.summaryService = summaryService;
		this.documentService = documentService;
		this.pageRequestFactory = pageRequestFactory;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/metadata")
	@PreAuthorize("hasAuthority('project:read_metadata')")
	@Operation(summary = "Lister les metadonnees minimales de projet",
			description = "Identifiant, code, intitulé, statut et indicateur actif/inactif uniquement. "
					+ "Aucune donnée métier (budget, activités, indicateurs, bénéficiaires, documents). "
					+ "Portée : organisation de l'appelant. Droit: project:read_metadata (exception B-09).")
	public ResponseEntity<ApiResponse<List<com.ong.se.project.api.dto.ProjectMetadataView>>> metadata(
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.listMetadata(principal)));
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
			@RequestParam(required = false) UUID departmentId,
			@RequestParam(required = false) UUID communeId,
			@RequestParam(required = false) UUID villageId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@Parameter(description = "Numéro de page (0-based).") @RequestParam(required = false) Integer page,
			@Parameter(description = "Taille de page (défaut 20, max 100).") @RequestParam(required = false) Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), ProjectService.SORT_WHITELIST);
		Page<ProjectListItem> result = projectService.list(principal, q, status, donorId, managerId, regionId,
				departmentId, communeId, villageId, from, to, pageable);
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
	@Operation(summary = "Obtenir un projet", description = "Détail projet + objectifs. Le paramètre expand "
			+ "(zones,partners,structure,team,budgetLines) ajoute les collections demandées ; les champs non demandés "
			+ "valent null. Hors périmètre/inconnu: 404. Droit: project:read.")
	public ResponseEntity<ApiResponse<ProjectDetail>> get(@PathVariable UUID projectId,
			@RequestParam(required = false) String expand,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.get(principal, projectId, expand)));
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

	@DeleteMapping("/{projectId}")
	@PreAuthorize("hasAuthority('project:delete')")
	@Operation(summary = "Supprimer logiquement un projet",
			description = "Suppression logique reservee a un projet en preparation jamais soumis. "
					+ "Retourne 409 si le projet a deja ete soumis ou s'il est un programme rattache. "
					+ "Droit requis : `project:delete`.")
	public ResponseEntity<Void> delete(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		projectService.delete(principal, projectId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/{projectId}/history")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Historique projet", description = "Versions/événements projet. Droit: project:read.")
	public ResponseEntity<ApiResponse<PageResponse<ProjectHistoryView>>> history(@PathVariable UUID projectId,
			@Parameter(description = "Numéro de page (0-based).") @RequestParam(required = false) Integer page, @Parameter(description = "Taille de page (défaut 20, max 100).") @RequestParam(required = false) Integer size,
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

	@PostMapping("/{projectId}/start")
	@PreAuthorize("hasAuthority('project:start')")
	@Operation(summary = "Démarrer un projet", description = "APPROUVE -> EN_COURS. Droit: project:start.")
	public ResponseEntity<ApiResponse<ProjectDetail>> start(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.start(principal, projectId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{projectId}/return")
	@PreAuthorize("hasAuthority('project:return')")
	@Operation(summary = "Retourner un projet pour correction", description = "SOUMIS -> EN_PREPARATION, motif obligatoire. Droit: project:return.")
	public ResponseEntity<ApiResponse<ProjectDetail>> returnForCorrection(@PathVariable UUID projectId,
			@Valid @RequestBody SuspendProjectRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.returnForCorrection(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{projectId}/reject")
	@PreAuthorize("hasAuthority('project:reject')")
	@Operation(summary = "Rejeter un projet", description = "SOUMIS -> EN_PREPARATION, motif obligatoire. Droit: project:reject.")
	public ResponseEntity<ApiResponse<ProjectDetail>> reject(@PathVariable UUID projectId,
			@Valid @RequestBody SuspendProjectRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.reject(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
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

	@GetMapping("/{projectId}/zones")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les zones projet", description = "Droit: project:read.")
	public ResponseEntity<ApiResponse<List<ProjectZoneView>>> listZones(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.listZones(principal, projectId)));
	}

	@PutMapping("/{projectId}/zones")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Remplacer les zones projet", description = "Droit: project:update.")
	public ResponseEntity<ApiResponse<List<ProjectZoneView>>> replaceZones(@PathVariable UUID projectId,
			@Valid @RequestBody ReplaceProjectZonesRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.replaceZones(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/{projectId}/team")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister l'équipe projet", description = "Droit: project:read.")
	public ResponseEntity<ApiResponse<List<ProjectTeamView>>> listTeam(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.listTeam(principal, projectId)));
	}

	@PostMapping("/{projectId}/team")
	@PreAuthorize("hasAuthority('project:manage_team')")
	@Operation(summary = "Affecter un membre à l'équipe projet", description = "Droit: project:manage_team.")
	public ResponseEntity<ApiResponse<ProjectTeamView>> assignTeam(@PathVariable UUID projectId,
			@Valid @RequestBody AssignProjectTeamRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		ProjectTeamView created = projectService.assignTeam(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/projects/" + projectId + "/team/" + created.id())).body(responseFactory.ok(created));
	}

	@DeleteMapping("/{projectId}/team/{assignmentId}")
	@PreAuthorize("hasAuthority('project:manage_team')")
	@Operation(summary = "Retirer/historiser une affectation équipe", description = "Droit: project:manage_team.")
	public ResponseEntity<ApiResponse<Void>> removeTeam(@PathVariable UUID projectId, @PathVariable UUID assignmentId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		projectService.removeTeam(principal, projectId, assignmentId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}


	@GetMapping("/{projectId}/structure")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lire la structure budgétaire", description = "Retourne la structure plate du projet (axes, composantes, sous-composantes) "
			+ "avec le budget prévu de chaque nœud. Les niveaux sont AXIS, COMPONENT et SUBCOMPONENT ; "
			+ "le budget des axes est nul. Droit requis : `project:read`.")
	public ResponseEntity<ApiResponse<List<ProjectStructureNodeView>>> structure(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.structure(principal, projectId)));
	}

	@GetMapping("/{projectId}/components")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les composantes")
	public ResponseEntity<ApiResponse<List<ComponentView>>> listComponents(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.listComponents(principal, projectId)));
	}

	@PostMapping("/{projectId}/components")
	@PreAuthorize("hasAuthority('project:manage_structure')")
	@Operation(summary = "Créer une composante")
	public ResponseEntity<ApiResponse<ComponentView>> createComponent(@PathVariable UUID projectId, @Valid @RequestBody CreateComponentRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		ComponentView created = projectService.createComponent(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/components/" + created.id())).body(responseFactory.ok(created));
	}

	@GetMapping("/{projectId}/activities")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les activités du projet")
	public ResponseEntity<ApiResponse<PageResponse<ActivityView>>> listActivities(@PathVariable UUID projectId,
			@Parameter(description = "Numéro de page (0-based).") @RequestParam(required = false) Integer page, @Parameter(description = "Taille de page (défaut 20, max 100).") @RequestParam(required = false) Integer size, @RequestParam(required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
				com.ong.se.common.web.SortWhitelist.of("name", "startDate", "endDate", "status").withDefault("name", org.springframework.data.domain.Sort.Direction.ASC));
		Page<ActivityView> result = projectService.listActivities(principal, projectId, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@GetMapping("/{projectId}/calendar")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Consulter le calendrier projet")
	public ResponseEntity<ApiResponse<List<CalendarItemView>>> getCalendar(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.getCalendar(principal, projectId)));
	}

	@PutMapping("/{projectId}/calendar")
	@PreAuthorize("hasAuthority('project:manage_structure')")
	@Operation(summary = "Remplacer le calendrier projet")
	public ResponseEntity<ApiResponse<List<CalendarItemView>>> replaceCalendar(@PathVariable UUID projectId, @Valid @RequestBody ReplaceCalendarRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.replaceCalendar(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/{projectId}/objectives")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les objectifs projet")
	public ResponseEntity<ApiResponse<List<ObjectiveView>>> listObjectives(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.listObjectives(principal, projectId)));
	}

	@PostMapping("/{projectId}/objectives")
	@PreAuthorize("hasAuthority('project:manage_structure')")
	@Operation(summary = "Créer un objectif projet")
	public ResponseEntity<ApiResponse<ObjectiveView>> createObjective(@PathVariable UUID projectId, @Valid @RequestBody CreateObjectiveRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		ObjectiveView created = projectService.createObjective(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/objectives/" + created.id())).body(responseFactory.ok(created));
	}

	@GetMapping("/{projectId}/summary")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Résumé projet")
	public ResponseEntity<ApiResponse<ProjectSummaryView>> summary(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.summary(principal, projectId)));
	}

	@GetMapping("/{projectId}/documents")
	@PreAuthorize("hasAuthority('document:read')")
	@Operation(summary = "Lister les documents du projet", description = "Droit: document:read.")
	public ResponseEntity<ApiResponse<PageResponse<DocumentView>>> documents(@PathVariable UUID projectId,
			@Parameter(description = "Numéro de page (0-based).") @RequestParam(required = false) Integer page, @Parameter(description = "Taille de page (défaut 20, max 100).") @RequestParam(required = false) Integer size,
			@RequestParam(required = false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
				com.ong.se.common.web.SortWhitelist.of("createdAt", "title")
						.withDefault("createdAt", org.springframework.data.domain.Sort.Direction.DESC));
		Page<DocumentView> result = documentService.list(principal, projectId, null, null, null, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}


	@PatchMapping("/{projectId}/progress-method")
	@PreAuthorize("hasAuthority('project:manage_structure')")
	@Operation(summary = "Definir la methode de calcul d avancement")
	public ResponseEntity<ApiResponse<ProjectDetail>> updateProgressMethod(@PathVariable UUID projectId, @Valid @RequestBody ProjectProgressMethodRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.updateProjectProgressMethod(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}
}
