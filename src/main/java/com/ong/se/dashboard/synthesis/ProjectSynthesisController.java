// Synthese d'execution d'un projet par axe, composante, sous-composante et activite.
package com.ong.se.dashboard.synthesis;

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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Dashboards")
public class ProjectSynthesisController {

	private final ProjectSynthesisService service;
	private final ApiResponseFactory responses;

	public ProjectSynthesisController(ProjectSynthesisService service, ApiResponseFactory responses) {
		this.service = service;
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
}
