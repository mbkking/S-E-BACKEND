// Controleur REST M1 : axes strategiques d'un projet (B23).
package com.ong.se.project.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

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
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.project.api.dto.AxisView;
import com.ong.se.project.api.dto.CreateAxisRequest;
import com.ong.se.project.api.dto.UpdateAxisRequest;
import com.ong.se.project.application.ProjectService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Axes strategiques facultatifs au-dessus des composantes (B23). Le budget
 * reste porte par les composantes et sous-composantes (B24).
 */
@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Projets - Axes")
public class AxisController {

	private final ProjectService projectService;
	private final ApiResponseFactory responseFactory;

	public AxisController(ProjectService projectService, ApiResponseFactory responseFactory) {
		this.projectService = projectService;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/projects/{projectId}/axes")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les axes", description = "Liste les axes strategiques du projet. Droit requis : `project:read`.")
	public ResponseEntity<ApiResponse<List<AxisView>>> list(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(projectService.listAxes(principal, projectId)));
	}

	@PostMapping("/projects/{projectId}/axes")
	@PreAuthorize("hasAuthority('project:manage_structure')")
	@Operation(summary = "Créer un axe", description = "Cree un axe strategique. Droit requis : `project:manage_structure`.")
	public ResponseEntity<ApiResponse<AxisView>> create(@PathVariable UUID projectId,
			@Valid @RequestBody CreateAxisRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		AxisView created = projectService.createAxis(principal, projectId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/axes/" + created.id()))
				.body(responseFactory.ok(created));
	}

	@PatchMapping("/axes/{axisId}")
	@PreAuthorize("hasAuthority('project:manage_structure')")
	@Operation(summary = "Modifier un axe", description = "Modifie un axe strategique. Droit requis : `project:manage_structure`.")
	public ResponseEntity<ApiResponse<AxisView>> update(@PathVariable UUID axisId,
			@Valid @RequestBody UpdateAxisRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(projectService.updateAxis(principal, axisId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@DeleteMapping("/axes/{axisId}")
	@PreAuthorize("hasAuthority('project:manage_structure')")
	@Operation(summary = "Supprimer un axe", description = "Supprime un axe sans composante rattachee (409 sinon). "
			+ "Droit requis : `project:manage_structure`.")
	public ResponseEntity<Void> delete(@PathVariable UUID axisId, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		projectService.deleteAxis(principal, axisId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.noContent().build();
	}
}
