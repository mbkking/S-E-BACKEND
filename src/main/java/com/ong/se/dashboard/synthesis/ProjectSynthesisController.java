// Synthese d'execution d'un projet par axe, composante, sous-composante et activite.
package com.ong.se.dashboard.synthesis;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.PageResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Dashboards")
public class ProjectSynthesisController {

	private final ProjectSynthesisService service;
	private final ComponentDossierService dossiers;
	private final ApiResponseFactory responses;

	public ProjectSynthesisController(ProjectSynthesisService service, ComponentDossierService dossiers,
			ApiResponseFactory responses) {
		this.service = service;
		this.dossiers = dossiers;
		this.responses = responses;
	}

	@GetMapping("/{projectId}/synthesis")
	@PreAuthorize("hasAnyAuthority('dashboard:project:read','project:read')")
	@Operation(summary = "Synthèse d'exécution du projet",
			description = "Budget, dépensé et avancement physique par axe, composante, sous-composante et activité ; dépenses cumulées.")
	public ResponseEntity<ApiResponse<ProjectSynthesisService.Synthesis>> synthesis(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.synthesis(user, projectId)));
	}

	@GetMapping("/{projectId}/components/{componentId}/dossier")
	@PreAuthorize("hasAnyAuthority('dashboard:project:read','project:read')")
	@Operation(summary = "Dossier complet d'une composante",
			description = "Activités, bénéficiaires (agrégés), dépenses, indicateurs, risques, jalons, actions "
					+ "correctives et équipe. Un bloc vaut null si l'utilisateur n'a pas le droit de son module.")
	public ResponseEntity<ApiResponse<ComponentDossierService.Dossier>> dossier(@PathVariable UUID projectId,
			@PathVariable UUID componentId, @AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(dossiers.dossier(user, projectId, componentId)));
	}

	@GetMapping("/{projectId}/components/{componentId}/beneficiaries")
	@PreAuthorize("hasAuthority('beneficiary:read')")
	@Operation(summary = "Bénéficiaires servis par une composante",
			description = "Paginé, filtrable par activité. Nom, âge et sexe masqués sans beneficiary:read_nominative.")
	public ResponseEntity<ApiResponse<PageResponse<ComponentDossierService.BeneficiaryLine>>> beneficiaries(
			@PathVariable UUID projectId, @PathVariable UUID componentId,
			@RequestParam(required = false) UUID activityId,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(dossiers.beneficiaryList(user, projectId, componentId, activityId, q,
				page, size)));
	}
}
