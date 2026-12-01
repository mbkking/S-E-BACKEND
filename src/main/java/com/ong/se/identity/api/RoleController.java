package com.ong.se.identity.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.identity.api.dto.CreateRoleRequest;
import com.ong.se.identity.api.dto.ReplaceRolePermissionsRequest;
import com.ong.se.identity.api.dto.RoleDetail;
import com.ong.se.identity.api.dto.RoleListItem;
import com.ong.se.identity.api.dto.UpdateRoleRequest;
import com.ong.se.identity.application.RoleAdministrationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Administration des rôles (Catalogue p. 6, U-06/U-07) : liste, création de
 * rôles personnalisés, libellés et remplacement atomique des permissions. Les
 * rôles système sont protégés (B-07/N-08) et le retrait du dernier droit
 * d'administration des rôles est refusé (B-10).
 */
@RestController
@RequestMapping("/api/v1/roles")
@Validated
@Tag(name = "Administration des rôles", description = "Rôles système protégés, rôles personnalisés et "
		+ "configuration des permissions (U-06, U-07, B-07, B-10).")
public class RoleController {

	private final RoleAdministrationService roleAdministrationService;

	private final ApiResponseFactory responseFactory;

	public RoleController(RoleAdministrationService roleAdministrationService,
			ApiResponseFactory responseFactory) {
		this.roleAdministrationService = roleAdministrationService;
		this.responseFactory = responseFactory;
	}

	/**
	 * Liste des rôles (U-06) : référentiel global (rôles système B-13 et rôles
	 * personnalisés), non paginé.
	 */
	@GetMapping
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:read')")
	@Operation(summary = "Lister les rôles", description = "Tous les rôles (système et personnalisés) triés par "
			+ "code, avec l'indicateur de protection `system`. Référentiel global, réponse non paginée. "
			+ "Droit requis : `role:read`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Liste des rôles"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:read absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<List<RoleListItem>>> list() {
		return ResponseEntity.ok(responseFactory.ok(roleAdministrationService.list()));
	}

	/** Création d'un rôle personnalisé (U-06) : jamais un rôle système. */
	@PostMapping
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:create')")
	@Operation(summary = "Créer un rôle personnalisé", description = "Rôle non système au code unique normalisé "
			+ "en majuscules (B-13). Les permissions sont posées ensuite par "
			+ "`PUT /roles/{roleId}/permissions`. Code déjà utilisé → 409. Droit requis : `role:create`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
					description = "Rôle créé sans permission, Location vers sa fiche"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Champs invalides (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:create absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "Code de rôle déjà utilisé (CONFLICT)") })
	public ResponseEntity<ApiResponse<RoleDetail>> create(
			@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Code, libellé et description du "
					+ "rôle", required = true,
					content = @Content(schema = @Schema(implementation = CreateRoleRequest.class),
							examples = @ExampleObject(name = "exemple", value = "{\"code\":\"SUPERVISEUR_TERRAIN\",\"name\":\"Superviseur terrain\","
									+ "\"description\":\"Supervision des équipes de terrain\"}")))
			@Valid @RequestBody CreateRoleRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		RoleDetail created = roleAdministrationService.create(principal, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/roles/" + created.id())).body(responseFactory.ok(created));
	}

	/** Détail d'un rôle et de ses permissions (U-06). */
	@GetMapping("/{roleId}")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:read')")
	@Operation(summary = "Obtenir le détail d'un rôle", description = "Code, libellé, indicateurs `system` et "
			+ "liste triée des permissions du rôle. Droit requis : `role:read`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Détail du rôle"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:read absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Rôle inconnu (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<RoleDetail>> detail(
			@Parameter(description = "Identifiant du rôle") @PathVariable UUID roleId) {
		return ResponseEntity.ok(responseFactory.ok(roleAdministrationService.detail(roleId)));
	}

	/** Modification du libellé/description (U-06) : rôles système protégés. */
	@PatchMapping("/{roleId}")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:update')")
	@Operation(summary = "Modifier un rôle", description = "Champs autorisés : libellé et description. Le code est "
			+ "immuable, les rôles système sont protégés (409, B-07/N-08) et tout champ inconnu est refusé "
			+ "(400). En-tête `If-Match` optionnel : version obsolète → 409. Ce changement ne touche pas aux "
			+ "droits effectifs. Droit requis : `role:update`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Rôle mis à jour"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Champ vide, inconnu ou code tenté (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:update absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Rôle inconnu (NOT_FOUND)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "Rôle système protégé ou version obsolète (CONFLICT)") })
	public ResponseEntity<ApiResponse<RoleDetail>> update(
			@Parameter(description = "Identifiant du rôle") @PathVariable UUID roleId,
			@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Libellé et/ou description à "
					+ "modifier", required = true,
					content = @Content(schema = @Schema(implementation = UpdateRoleRequest.class),
							examples = @ExampleObject(name = "exemple", value = "{\"name\":\"Superviseur terrain\",\"description\":\"Périmètre terrain étendu\"}")))
			@Valid @RequestBody UpdateRoleRequest request,
			@Parameter(description = "Version de la ressource pour la modification concurrente (optimistic locking)")
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(roleAdministrationService.update(principal, roleId, request,
				ifMatch, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	/** Remplacement atomique des permissions (U-07). */
	@PutMapping("/{roleId}/permissions")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:update_permissions')")
	@Operation(summary = "Remplacer les permissions d'un rôle", description = "Opération atomique : la liste "
			+ "envoyée devient la liste complète des permissions du rôle (vide autorisée). Codes inconnus → 400 ; "
			+ "rôles système protégés → 409 ; retrait du dernier droit d'administration des rôles → 409 "
			+ "(B-10). Les porteurs voient leurs droits réévalués immédiatement (N-06). "
			+ "Droit requis : `role:update_permissions`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Permissions remplacées, détail du rôle renvoyé"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Code de permission inconnu ou liste invalide (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:update_permissions absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Rôle inconnu (NOT_FOUND)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "Rôle système, version obsolète ou dernier administrateur (CONFLICT)") })
	public ResponseEntity<ApiResponse<RoleDetail>> replacePermissions(
			@Parameter(description = "Identifiant du rôle") @PathVariable UUID roleId,
			@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Liste complète des codes de "
					+ "permission souhaités", required = true,
					content = @Content(schema = @Schema(implementation = ReplaceRolePermissionsRequest.class),
							examples = @ExampleObject(name = "exemple", value = "{\"permissionCodes\":[\"user:read\",\"role:read\"]}")))
			@Valid @RequestBody ReplaceRolePermissionsRequest request,
			@Parameter(description = "Version de la ressource pour la modification concurrente (optimistic locking)")
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(roleAdministrationService.replacePermissions(principal, roleId,
				request, ifMatch, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}
}
