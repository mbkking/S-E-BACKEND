// Controleur REST d'administration des utilisateurs : creation, consultation, modification, cycle de vie et roles.
package com.ong.se.identity.api;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.identity.api.dto.AssignRoleRequest;
import com.ong.se.identity.api.dto.AssignmentView;
import com.ong.se.identity.api.dto.CreateUserRequest;
import com.ong.se.identity.api.dto.CreatedUserResponse;
import com.ong.se.identity.api.dto.UpdateUserRequest;
import com.ong.se.identity.api.dto.UserDetail;
import com.ong.se.identity.api.dto.UserDirectoryEntry;
import com.ong.se.identity.api.dto.UserListItem;
import com.ong.se.identity.application.RoleAssignmentService;
import com.ong.se.identity.application.UserAdministrationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/users")
@Validated
@Tag(name = "Administration des utilisateurs", description = "Liste, création, fiche, modification, cycle de vie "
		+ "et affectations de rôle des comptes (U-01 à U-05). Toute ressource hors périmètre est un 404 "
		+ "identique à une ressource inexistante (B-12).")
public class UserAdministrationController {

	private static final SortWhitelist SORT_WHITELIST = UserAdministrationService.SORT_WHITELIST;

	private final UserAdministrationService userAdministrationService;

	private final RoleAssignmentService roleAssignmentService;

	private final PageRequestFactory pageRequestFactory;

	private final ApiResponseFactory responseFactory;

	public UserAdministrationController(UserAdministrationService userAdministrationService,
			RoleAssignmentService roleAssignmentService, PageRequestFactory pageRequestFactory,
			ApiResponseFactory responseFactory) {
		this.userAdministrationService = userAdministrationService;
		this.roleAssignmentService = roleAssignmentService;
		this.pageRequestFactory = pageRequestFactory;
		this.responseFactory = responseFactory;
	}

	@GetMapping
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:read')")
	@Operation(summary = "Lister les utilisateurs", description = "Page des comptes, filtrée côté serveur au "
			+ "périmètre de l'appelant. Recherche libre (email, prénom, nom), filtre d'état et filtre par rôle. "
			+ "Droit requis : `user:read`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Page des comptes du périmètre (page débutant à 0)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Paramètre invalide (VALIDATION_ERROR : page, size, sort ou status)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit user:read absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<PageResponse<UserListItem>>> list(
			@Parameter(description = "Recherche insensible à la casse sur email, prénom ou nom")
			@RequestParam(value = "q", required = false) String q,
			@Parameter(description = "État du compte : active ou inactive") @RequestParam(value = "status", required = false) String status,
			@Parameter(description = "Filtre sur les comptes portant ce rôle") @RequestParam(value = "roleId", required = false) UUID roleId,
			@Parameter(description = "Numéro de page, à partir de 0") @RequestParam(value = "page", required = false) Integer page,
			@Parameter(description = "Taille de page, de 1 à 100") @RequestParam(value = "size", required = false) Integer size,
			@Parameter(description = "Tri au format champ[,asc|desc] : email, firstName, lastName ou createdAt")
			@RequestParam(value = "sort", required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
				SORT_WHITELIST);
		Page<UserListItem> result = userAdministrationService.list(principal, q, status, roleId, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@GetMapping("/directory")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('project:manage_team') or hasAuthority('user:read')")
	@Operation(summary = "Annuaire des membres de l'organisation", description = "Annuaire minimal (identifiant, "
			+ "prenom, nom, email, compte actif) limite a l'organisation de l'appelant, destine aux selecteurs "
			+ "d'equipe projet. Aucune donnee d'administration des comptes n'est exposee. "
			+ "Droit requis : `project:manage_team` ou `user:read`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Page des membres de l'organisation (page debutant a 0)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Parametre invalide (VALIDATION_ERROR : page, size ou sort)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droits project:manage_team et user:read absents (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<PageResponse<UserDirectoryEntry>>> directory(
			@Parameter(description = "Recherche insensible a la casse sur email, prenom ou nom")
			@RequestParam(value = "q", required = false) String q,
			@Parameter(description = "Numero de page, a partir de 0") @RequestParam(value = "page", required = false) Integer page,
			@Parameter(description = "Taille de page, de 1 a 100") @RequestParam(value = "size", required = false) Integer size,
			@Parameter(description = "Tri au format champ[,asc|desc] : email, firstName, lastName ou createdAt")
			@RequestParam(value = "sort", required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
				SORT_WHITELIST);
		Page<UserDirectoryEntry> result = userAdministrationService.directory(principal, q, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@PostMapping
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:create')")
	@Operation(summary = "Créer un compte utilisateur", description = "Ouvre un compte actif avec un mot de passe "
			+ "temporaire généré côté serveur (renvoyé une seule fois, jamais journalisé) et le changement de mot "
			+ "de passe imposé à la première connexion (B-04). Aucun mot de passe dans la requête. "
			+ "Droit requis : `user:create`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
					description = "Compte créé : identifiant, email et mot de passe temporaire"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Champs invalides (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit user:create absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Organisation hors périmètre ou inconnue (NOT_FOUND)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "Un compte existe déjà avec cet email (CONFLICT)") })
	public ResponseEntity<ApiResponse<CreatedUserResponse>> create(
			@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Profil du compte à créer, sans "
					+ "mot de passe", required = true,
					content = @Content(schema = @Schema(implementation = CreateUserRequest.class),
							examples = @ExampleObject(name = "exemple", value = "{\"email\":\"prenom.nom@example.org\",\"firstName\":\"Prénom\","
									+ "\"lastName\":\"Nom\",\"phone\":\"+33612345678\"}")))
			@Valid @RequestBody CreateUserRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		CreatedUserResponse created = userAdministrationService.create(principal, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/users/" + created.id()))
				.body(responseFactory.ok(created));
	}

	@GetMapping("/{userId}")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:read')")
	@Operation(summary = "Obtenir la fiche d'un utilisateur", description = "Profil, état du compte, affectations "
			+ "de rôle avec leur périmètre et union des permissions effectives (N-06). Hors périmètre : 404 "
			+ "identique à un identifiant inconnu (B-12). Droit requis : `user:read`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Fiche de l'utilisateur"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit user:read absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Utilisateur inconnu ou hors périmètre (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<UserDetail>> detail(
			@Parameter(description = "Identifiant du compte") @PathVariable UUID userId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(userAdministrationService.detail(principal, userId)));
	}

	@PatchMapping("/{userId}")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:update')")
	@Operation(summary = "Modifier le profil d'un utilisateur", description = "Champs autorisés : prénom, nom, "
			+ "téléphone et email — un champ absent reste inchangé, au moins un champ est exigé. Le statut "
			+ "n'est pas modifiable par PATCH (B-08) et tout champ inconnu est refusé (400). En-tête "
			+ "`If-Match` optionnel portant la version de la ressource : version obsolète → 409. "
			+ "Droit requis : `user:update`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Profil mis à jour, fiche renvoyée"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Champ vide, inconnu ou statut tenté (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit user:update absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Utilisateur inconnu ou hors périmètre (NOT_FOUND)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "Email déjà utilisé ou version obsolète (CONFLICT)") })
	public ResponseEntity<ApiResponse<UserDetail>> update(
			@Parameter(description = "Identifiant du compte") @PathVariable UUID userId,
			@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Champs de profil à modifier",
					required = true,
					content = @Content(schema = @Schema(implementation = UpdateUserRequest.class),
							examples = @ExampleObject(name = "exemple", value = "{\"firstName\":\"Prénom modifié\",\"phone\":\"+33698765432\"}")))
			@Valid @RequestBody UpdateUserRequest request,
			@Parameter(description = "Version de la ressource pour la modification concurrente (optimistic locking)")
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(userAdministrationService.update(principal, userId, request,
				ifMatch, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{userId}/activate")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:activate')")
	@Operation(summary = "Activer un compte", description = "Réactive un compte désactivé. Opération idempotente : "
			+ "un compte déjà actif renvoie aussi 200 et reste journalisé. Un changement effectif incrémente "
			+ "`authz_version` (N-06). Droit requis : `user:activate`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Compte actif, fiche renvoyée"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit user:activate absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Utilisateur inconnu ou hors périmètre (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<UserDetail>> activate(
			@Parameter(description = "Identifiant du compte") @PathVariable UUID userId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(userAdministrationService.activate(principal, userId,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{userId}/deactivate")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:deactivate')")
	@Operation(summary = "Désactiver un compte", description = "Désactive le compte et révoque toutes ses sessions "
			+ "et tous ses refresh tokens (U-03). Refuse (409) si le compte était le dernier porteur actif du "
			+ "droit d'administration des rôles (B-10). Opération idempotente. "
			+ "Droit requis : `user:deactivate`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Compte désactivé, sessions révoquées, fiche renvoyée"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit user:deactivate absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Utilisateur inconnu ou hors périmètre (NOT_FOUND)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "Dernier administrateur des rôles (CONFLICT, LAST_ROLE_ADMINISTRATOR)") })
	public ResponseEntity<ApiResponse<UserDetail>> deactivate(
			@Parameter(description = "Identifiant du compte") @PathVariable UUID userId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(userAdministrationService.deactivate(principal, userId,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{userId}/unlock")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:unlock')")
	@Operation(summary = "Déverrouiller un compte", description = "Efface le verrou temporaire et le compteur "
			+ "d'échecs de connexion après contrôle. Opération idempotente : un compte non verrouillé renvoie "
			+ "aussi 200. Droit requis : `user:unlock`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Compte déverrouillé, fiche renvoyée"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit user:unlock absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Utilisateur inconnu ou hors périmètre (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<UserDetail>> unlock(
			@Parameter(description = "Identifiant du compte") @PathVariable UUID userId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(userAdministrationService.unlock(principal, userId,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{userId}/roles")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:assign_role')")
	@Operation(summary = "Affecter un rôle à un utilisateur", description = "Crée une affectation contextualisée : "
			+ "organisation (par défaut celle du compte), périmètre projet éventuel et au plus un niveau "
			+ "géographique (B-02/B-03). Le périmètre demandé doit être couvert par le périmètre de l'appelant "
			+ "sinon 404 (B-12) ; doublon → 409 ; projet d'une autre organisation → 400. Les droits de la cible "
			+ "sont réévalués immédiatement (N-06). Droit requis : `user:assign_role`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
					description = "Affectation créée, Location vers la fiche utilisateur"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Périmètre invalide : plusieurs niveaux de zone ou projet étranger "
							+ "(VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit user:assign_role absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Utilisateur, rôle ou périmètre inconnu ou hors périmètre (NOT_FOUND)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "Affectation déjà présente (CONFLICT)") })
	public ResponseEntity<ApiResponse<AssignmentView>> assignRole(
			@Parameter(description = "Identifiant du compte") @PathVariable UUID userId,
			@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Rôle et périmètre à affecter",
					required = true,
					content = @Content(schema = @Schema(implementation = AssignRoleRequest.class),
							examples = @ExampleObject(name = "exemple", value = "{\"roleId\":\"00000000-0000-0000-0000-000000000000\","
									+ "\"organizationId\":\"00000000-0000-0000-0000-000000000000\"}")))
			@Valid @RequestBody AssignRoleRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		AssignmentView assignment = roleAssignmentService.assign(principal, userId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/users/" + userId)).body(responseFactory.ok(assignment));
	}

	@DeleteMapping("/{userId}/roles/{assignmentId}")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:revoke_role')")
	@Operation(summary = "Retirer une affectation de rôle", description = "Supprime l'affectation contextualisée "
			+ "après contrôle de périmètre (404 hors périmètre ou inconnue, B-12). Refuse (409) si elle retirait "
			+ "le dernier droit d'administration des rôles à un compte actif (B-10). Les droits de la cible sont "
			+ "réévalués immédiatement (N-06) et l'opération est journalisée. "
			+ "Droit requis : `user:revoke_role`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Affectation retirée (métadonnées uniquement, sans charge utile)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit user:revoke_role absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Affectation inconnue, appartenant à un autre compte, ou hors périmètre "
							+ "(NOT_FOUND)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
					description = "Dernier administrateur des rôles (CONFLICT, LAST_ROLE_ADMINISTRATOR)") })
	public ResponseEntity<ApiResponse<Void>> revokeRole(
			@Parameter(description = "Identifiant du compte") @PathVariable UUID userId,
			@Parameter(description = "Identifiant de l'affectation") @PathVariable UUID assignmentId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		roleAssignmentService.revoke(principal, userId, assignmentId, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	private static String sortString(Pageable pageable) {
		return pageable.getSort().stream()
				.map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase(Locale.ROOT))
				.collect(Collectors.joining(","));
	}
}
