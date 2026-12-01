package com.ong.se.identity.application;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.FieldErrorItem;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.api.dto.CreateRoleRequest;
import com.ong.se.identity.api.dto.ReplaceRolePermissionsRequest;
import com.ong.se.identity.api.dto.RoleDetail;
import com.ong.se.identity.api.dto.RoleListItem;
import com.ong.se.identity.api.dto.UpdateRoleRequest;
import com.ong.se.identity.domain.Permission;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.infrastructure.persistence.PermissionRepository;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;

/**
 * Administration des rôles (E6, U-06/U-07) : création de rôles personnalisés,
 * modification de libellé et remplacement atomique des permissions.
 *
 * <p>Les rôles système ({@code system=true}, B-07/N-08) ne sont ni renommés ni
 * reconfigurés : toute tentative renvoie 409. Le catalogue des permissions est
 * un référentiel en lecture seule. Le remplacement des droits d'administration
 * des rôles est soumis à l'invariant B-10 et chaque remplacement effectif
 * incrémente {@code authz_version} des porteurs (N-06).</p>
 */
@Service
public class RoleAdministrationService {

	public static final String ACTION_ROLE_CREATED = "ROLE_CREATED";

	public static final String ACTION_ROLE_UPDATED = "ROLE_UPDATED";

	public static final String ACTION_ROLE_PERMISSIONS_UPDATED = "ROLE_PERMISSIONS_UPDATED";

	static final String ENTITY_ROLE = "ROLE";

	/** Détail identique pour « hors périmètre » et « inexistant » (B-12). */
	private static final String NOT_FOUND_DETAIL = "Ressource introuvable.";

	private final RoleRepository roleRepository;

	private final PermissionRepository permissionRepository;

	private final UserRoleAssignmentRepository assignmentRepository;

	private final AuditService auditService;

	private final AuthorizationVersionService authorizationVersionService;

	private final LastRoleAdministratorGuard lastRoleAdministratorGuard;

	public RoleAdministrationService(RoleRepository roleRepository, PermissionRepository permissionRepository,
			UserRoleAssignmentRepository assignmentRepository, AuditService auditService,
			AuthorizationVersionService authorizationVersionService,
			LastRoleAdministratorGuard lastRoleAdministratorGuard) {
		this.roleRepository = roleRepository;
		this.permissionRepository = permissionRepository;
		this.assignmentRepository = assignmentRepository;
		this.auditService = auditService;
		this.authorizationVersionService = authorizationVersionService;
		this.lastRoleAdministratorGuard = lastRoleAdministratorGuard;
	}

	/** Liste des rôles (U-06), triée par code. Référentiel global, non paginé. */
	@Transactional(readOnly = true)
	public List<RoleListItem> list() {
		return roleRepository.findAll(Sort.by(Sort.Order.asc("code"))).stream()
				.map(RoleAdministrationService::toListItem)
				.toList();
	}

	/** Détail d'un rôle et de ses permissions (U-06). */
	@Transactional(readOnly = true)
	public RoleDetail detail(UUID roleId) {
		return toDetail(requireRole(roleId));
	}

	/**
	 * Création d'un rôle personnalisé (U-06) : code unique normalisé en
	 * majuscules (B-13), jamais un rôle système. Les permissions sont posées
	 * ensuite par {@code PUT /roles/{roleId}/permissions}.
	 */
	@Transactional
	public RoleDetail create(AuthenticatedUser actor, CreateRoleRequest request, String ip, String userAgent) {
		String code = normalizeRoleCode(request.code());
		if (code.isEmpty()) {
			throw new ValidationException("code", "ne peut pas être vide");
		}
		if (roleRepository.existsByCode(code)) {
			throw new ConflictException("Un rôle existe déjà avec ce code.");
		}
		Role role = new Role(code, request.name().trim(), trimToNull(request.description()), false);
		roleRepository.save(role);

		auditService.record(AuditService.ACTOR_USER, actor.userId(), ACTION_ROLE_CREATED,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_ROLE, role.getId().toString(), null,
				"{\"code\":\"" + code + "\",\"system\":false}", ip, userAgent);
		return toDetail(role);
	}

	/**
	 * Modification du libellé/description (U-06) : le code est immuable, les
	 * rôles système protégés (409), {@code If-Match} optionnel (409 si obsolète).
	 * Ce changement ne touche pas aux droits : pas d'incrémentation
	 * {@code authz_version}.
	 */
	@Transactional
	public RoleDetail update(AuthenticatedUser actor, UUID roleId, UpdateRoleRequest request, String ifMatch,
			String ip, String userAgent) {
		Role role = requireRole(roleId);
		refuseSystemRole(role);
		requireMatchingVersion(role.getVersion(), ifMatch);

		Set<String> provided = request.getProvided();
		if (provided.isEmpty()) {
			throw new ValidationException("body", "au moins un champ à modifier est requis");
		}
		if (provided.contains("name")) {
			if (request.getName() == null || request.getName().isBlank()) {
				throw new ValidationException("name", "ne peut pas être vide");
			}
			role.setName(request.getName().trim());
		}
		if (provided.contains("description")) {
			role.setDescription(trimToNull(request.getDescription()));
		}
		roleRepository.save(role);

		auditService.record(AuditService.ACTOR_USER, actor.userId(), ACTION_ROLE_UPDATED,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_ROLE, role.getId().toString(), null, fieldsJson(provided),
				ip, userAgent);
		return toDetail(role);
	}

	/**
	 * Remplacement atomique des permissions d'un rôle (U-07) : la liste
	 * demandée devient la liste complète (vide autorisée), les codes inconnus
	 * sont refusés en 400, les rôles système en 409. L'invariant du dernier
	 * administrateur des rôles s'applique (B-10) puis les porteurs sont
	 * revalidés (N-06).
	 */
	@Transactional
	public RoleDetail replacePermissions(AuthenticatedUser actor, UUID roleId,
			ReplaceRolePermissionsRequest request, String ifMatch, String ip, String userAgent) {
		Role role = requireRole(roleId);
		refuseSystemRole(role);
		requireMatchingVersion(role.getVersion(), ifMatch);

		List<String> rawCodes = request.permissionCodes() == null ? List.of() : request.permissionCodes();
		if (rawCodes.stream().anyMatch(code -> code == null || code.isBlank())) {
			throw new ValidationException("permissionCodes", "les codes de permission ne peuvent pas être vides");
		}
		Set<String> requested = new LinkedHashSet<>(rawCodes.stream().map(String::trim).toList());

		List<Permission> resolved = requested.stream().map(this::requirePermission).toList();

		String beforeData = permissionCodesJson(role);
		lastRoleAdministratorGuard.ensureRolePermissionChangeKeepsAdministrator(role, requested,
				ACTION_ROLE_PERMISSIONS_UPDATED, ip, userAgent);

		role.getPermissions().clear();
		role.getPermissions().addAll(resolved);
		roleRepository.save(role);

		// N-06 : chaque porteur effectif voit ses droits réévalués immédiatement.
		for (UUID holderId : assignmentRepository.findUserIdsByRoleId(role.getId())) {
			authorizationVersionService.bump(holderId);
		}

		auditService.record(AuditService.ACTOR_USER, actor.userId(), ACTION_ROLE_PERMISSIONS_UPDATED,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_ROLE, role.getId().toString(), beforeData,
				permissionCodesJson(role), ip, userAgent);
		return toDetail(role);
	}

	// ---------------------------------------------------------------------
	// Chargement et garde-fous
	// ---------------------------------------------------------------------

	private Role requireRole(UUID roleId) {
		Role role = roleId == null ? null : roleRepository.findById(roleId).orElse(null);
		if (role == null) {
			throw new NotFoundException(NOT_FOUND_DETAIL);
		}
		return role;
	}

	private Permission requirePermission(String code) {
		return permissionRepository.findByCode(code).orElseThrow(() -> {
			return new ValidationException(List.of(new FieldErrorItem("permissionCodes", "UNKNOWN",
					"permission inconnue : " + code)));
		});
	}

	/** B-07/N-08 : un rôle système n'est jamais modifiable (libellé ni permissions). */
	private static void refuseSystemRole(Role role) {
		if (role.isSystem()) {
			throw new ConflictException("Rôle système protégé : modification non autorisée.");
		}
	}

	private static String normalizeRoleCode(String code) {
		return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
	}

	private static String trimToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	/** Vérification {@code If-Match} optionnelle : version obsolète → 409. */
	private static void requireMatchingVersion(long currentVersion, String ifMatch) {
		if (ifMatch == null || ifMatch.isBlank()) {
			return;
		}
		String presented = ifMatch.trim();
		if (presented.length() >= 2 && presented.startsWith("\"") && presented.endsWith("\"")) {
			presented = presented.substring(1, presented.length() - 1);
		}
		long version;
		try {
			version = Long.parseLong(presented);
		}
		catch (NumberFormatException ex) {
			throw new ValidationException("If-Match", "version invalide : un nombre entier est attendu");
		}
		if (version != currentVersion) {
			throw new ConflictException("Version obsolète : la ressource a été modifiée entre-temps.");
		}
	}

	// ---------------------------------------------------------------------
	// Projection et audit
	// ---------------------------------------------------------------------

	private static RoleListItem toListItem(Role role) {
		return new RoleListItem(role.getId(), role.getCode(), role.getName(), role.getDescription(), role.isSystem());
	}

	private RoleDetail toDetail(Role role) {
		List<String> permissions = role.getPermissions().stream().map(Permission::getCode).sorted().toList();
		return new RoleDetail(role.getId(), role.getCode(), role.getName(), role.getDescription(), role.isSystem(),
				permissions, role.getCreatedAt(), role.getVersion());
	}

	private static String permissionCodesJson(Role role) {
		return "{\"permissionCodes\":[" + role.getPermissions().stream().map(Permission::getCode).sorted()
				.map(code -> "\"" + code + "\"").collect(Collectors.joining(",")) + "]}";
	}

	private static String fieldsJson(Set<String> fields) {
		return "{\"fields\":[" + fields.stream().sorted().map(field -> "\"" + field + "\"")
				.collect(Collectors.joining(",")) + "]}";
	}
}
