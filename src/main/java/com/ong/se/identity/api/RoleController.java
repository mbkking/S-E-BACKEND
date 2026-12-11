// Controleur REST d'administration des roles : consultation, creation, modification et gestion des permissions.
package com.ong.se.identity.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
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

@RestController
@RequestMapping("/api/v1/roles")
@Validated
@Tag(name = "Administration des r├┤les", description = "R├┤les syst├¿me prot├®g├®s, r├┤les personnalis├®s et "
		+ "configuration des permissions (U-06, U-07, B-07, B-10).")
public class RoleController {

	private final RoleAdministrationService roleAdministrationService;

	private final ApiResponseFactory responseFactory;

	public RoleController(RoleAdministrationService roleAdministrationService,
			ApiResponseFactory responseFactory) {
		this.roleAdministrationService = roleAdministrationService;
		this.responseFactory = responseFactory;
	}

	@GetMapping
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:read')")
	@Operation(summary = "Lister les r├┤les", description = "Tous les r├┤les (syst├¿me et personnalis├®s) tri├®s par "
			+ "code, avec l'indicateur de protection `system`. R├®f├®rentiel global, r├®ponse non pagin├®e. "
			+ "Droit requis : `role:read`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Liste des r├┤les"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:read absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<List<RoleListItem>>> list(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(roleAdministrationService.list(principal)));
	}

	@PostMapping
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:create')")
	@Operation(summary = "Cr├®er un r├┤le personnalis├®", description = "R├┤le non syst├¿me au code unique normalis├® "
			+ "en majuscules (B-13). Les permissions sont pos├®es ensuite par "
			+ "`PUT /roles/{roleId}/permissions`. Code d├®j├á utilis├® ÔåÆ 409. Droit requis : `role:create`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
					description = "R├┤le cr├®├® sans permission, Location vers sa fiche"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Champs invalides (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:create absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "Code de r├┤le d├®j├á utilis├® (CONFLICT)") })
	public ResponseEntity<ApiResponse<RoleDetail>> create(
			@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Code, libell├® et description du "
					+ "r├┤le", required = true,
					content = @Content(schema = @Schema(implementation = CreateRoleRequest.class),
							examples = @ExampleObject(name = "exemple", value = "{\"code\":\"SUPERVISEUR_TERRAIN\",\"name\":\"Superviseur terrain\","
									+ "\"description\":\"Supervision des ├®quipes de terrain\"}")))
			@Valid @RequestBody CreateRoleRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		RoleDetail created = roleAdministrationService.create(principal, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/roles/" + created.id())).body(responseFactory.ok(created));
	}

	@GetMapping("/{roleId}")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:read')")
	@Operation(summary = "Obtenir le d├®tail d'un r├┤le", description = "Code, libell├®, indicateurs `system` et "
			+ "liste tri├®e des permissions du r├┤le. Droit requis : `role:read`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "D├®tail du r├┤le"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:read absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "R├┤le inconnu (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<RoleDetail>> detail(
			@Parameter(description = "Identifiant du r?le") @PathVariable("roleId") UUID roleId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(roleAdministrationService.detail(principal, roleId)));
	}

	@PatchMapping("/{roleId}")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:update')")
	@Operation(summary = "Modifier un r├┤le", description = "Champs autoris├®s : libell├® et description. Le code est "
			+ "immuable, les r├┤les syst├¿me sont prot├®g├®s (409, B-07/N-08) et tout champ inconnu est refus├® "
			+ "(400). En-t├¬te `If-Match` optionnel : version obsol├¿te ÔåÆ 409. Ce changement ne touche pas aux "
			+ "droits effectifs. Droit requis : `role:update`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "R├┤le mis ├á jour"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Champ vide, inconnu ou code tent├® (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:update absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "R├┤le inconnu (NOT_FOUND)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "R├┤le syst├¿me prot├®g├® ou version obsol├¿te (CONFLICT)") })
	public ResponseEntity<ApiResponse<RoleDetail>> update(
			@Parameter(description = "Identifiant du r├┤le") @PathVariable UUID roleId,
			@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Libell├® et/ou description ├á "
					+ "modifier", required = true,
					content = @Content(schema = @Schema(implementation = UpdateRoleRequest.class),
							examples = @ExampleObject(name = "exemple", value = "{\"name\":\"Superviseur terrain\",\"description\":\"P├®rim├¿tre terrain ├®tendu\"}")))
			@Valid @RequestBody UpdateRoleRequest request,
			@Parameter(description = "Version de la ressource pour la modification concurrente (optimistic locking)")
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(roleAdministrationService.update(principal, roleId, request,
				ifMatch, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PutMapping("/{roleId}/permissions")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:update_permissions')")
	@Operation(summary = "Remplacer les permissions d'un r├┤le", description = "Op├®ration atomique : la liste "
			+ "envoy├®e devient la liste compl├¿te des permissions du r├┤le (vide autoris├®e). Codes inconnus ÔåÆ 400 ; "
			+ "r├┤les syst├¿me prot├®g├®s ÔåÆ 409 ; retrait du dernier droit d'administration des r├┤les ÔåÆ 409 "
			+ "(B-10). Les porteurs voient leurs droits r├®├®valu├®s imm├®diatement (N-06). "
			+ "Droit requis : `role:update_permissions`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Permissions remplac├®es, d├®tail du r├┤le renvoy├®"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Code de permission inconnu ou liste invalide (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:update_permissions absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "R├┤le inconnu (NOT_FOUND)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "R├┤le syst├¿me, version obsol├¿te ou dernier administrateur (CONFLICT)") })
	public ResponseEntity<ApiResponse<RoleDetail>> replacePermissions(
			@Parameter(description = "Identifiant du r├┤le") @PathVariable UUID roleId,
			@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Liste compl├¿te des codes de "
					+ "permission souhait├®s", required = true,
					content = @Content(schema = @Schema(implementation = ReplaceRolePermissionsRequest.class),
							examples = @ExampleObject(name = "exemple", value = "{\"permissionCodes\":[\"user:read\",\"role:read\"]}")))
			@Valid @RequestBody ReplaceRolePermissionsRequest request,
			@Parameter(description = "Version de la ressource pour la modification concurrente (optimistic locking)")
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(roleAdministrationService.replacePermissions(principal, roleId,
				request, ifMatch, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@DeleteMapping("/{roleId}")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('role:update')")
	@Operation(summary = "Supprimer un r?le", description = "Supprime un r?le personnalis? de l'organisation si aucune affectation n'existe. "
			+ "Refuse (409) si le r?le est encore affect? ou syst?me. Droit requis : `role:update`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "R?le supprim?"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit role:update absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "R?le introuvable (NOT_FOUND)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "R?le encore affect? ou syst?me (CONFLICT)") })
	public ResponseEntity<ApiResponse<Void>> delete(@PathVariable("roleId") UUID roleId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		roleAdministrationService.delete(principal, roleId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}
}
