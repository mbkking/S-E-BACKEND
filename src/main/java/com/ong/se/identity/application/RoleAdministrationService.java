// Classe Java RoleAdministrationService du backend S&E.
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
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.PermissionRepository;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;

@Service
public class RoleAdministrationService {

	public static final String ACTION_ROLE_CREATED = "ROLE_CREATED";
	public static final String ACTION_ROLE_UPDATED = "ROLE_UPDATED";
	public static final String ACTION_ROLE_PERMISSIONS_UPDATED = "ROLE_PERMISSIONS_UPDATED";
	public static final String ACTION_ROLE_DELETED = "ROLE_DELETED";

	static final String ENTITY_ROLE = "ROLE";
	private static final String NOT_FOUND_DETAIL = "Ressource introuvable.";

	private final RoleRepository roleRepository;
	private final PermissionRepository permissionRepository;
	private final UserRoleAssignmentRepository assignmentRepository;
	private final UserRepository userRepository;
	private final AuditService auditService;
	private final AuthorizationVersionService authorizationVersionService;
	private final LastRoleAdministratorGuard lastRoleAdministratorGuard;

	public RoleAdministrationService(RoleRepository roleRepository, PermissionRepository permissionRepository,
			UserRoleAssignmentRepository assignmentRepository, UserRepository userRepository,
			AuditService auditService, AuthorizationVersionService authorizationVersionService,
			LastRoleAdministratorGuard lastRoleAdministratorGuard) {
		this.roleRepository = roleRepository;
		this.permissionRepository = permissionRepository;
		this.assignmentRepository = assignmentRepository;
		this.userRepository = userRepository;
		this.auditService = auditService;
		this.authorizationVersionService = authorizationVersionService;
		this.lastRoleAdministratorGuard = lastRoleAdministratorGuard;
	}

	@Transactional(readOnly = true)
	public List<RoleListItem> list(AuthenticatedUser actor) {
		UUID organizationId = requireActorOrganizationId(actor);
		return roleRepository.findByOrganizationIdOrderByCodeAsc(organizationId).stream()
				.map(RoleAdministrationService::toListItem)
				.toList();
	}

	@Transactional(readOnly = true)
	public RoleDetail detail(AuthenticatedUser actor, UUID roleId) {
		return toDetail(requireRoleInActorOrg(actor, roleId));
	}

	@Transactional
	public RoleDetail create(AuthenticatedUser actor, CreateRoleRequest request, String ip, String userAgent) {
		Organization organization = requireActorOrganization(actor);
		String code = normalizeRoleCode(request.code());
		if (code.isEmpty()) {
			throw new ValidationException("code", "ne peut pas \u00eatre vide");
		}
		if (roleRepository.existsByCodeAndOrganizationId(code, organization.getId())) {
			throw new ConflictException("Un r\u00f4le existe d\u00e9j\u00e0 avec ce code dans cette organisation.");
		}
		Role role = new Role(organization, code, request.name().trim(), trimToNull(request.description()), false);
		roleRepository.save(role);

		auditService.record(AuditService.ACTOR_USER, actor.userId(), ACTION_ROLE_CREATED,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_ROLE, role.getId().toString(), null,
				"{\"code\":\"" + code + "\",\"system\":false}", ip, userAgent);
		return toDetail(role);
	}

	@Transactional
	public RoleDetail update(AuthenticatedUser actor, UUID roleId, UpdateRoleRequest request, String ifMatch,
			String ip, String userAgent) {
		Role role = requireRoleInActorOrg(actor, roleId);
		// roles are per-organization copies: system roles can be renamed/adjusted by the owning org
		requireMatchingVersion(role.getVersion(), ifMatch);

		Set<String> provided = request.getProvided();
		if (provided.isEmpty()) {
			throw new ValidationException("body", "au moins un champ \u00e0 modifier est requis");
		}
		if (provided.contains("name")) {
			if (request.getName() == null || request.getName().isBlank()) {
				throw new ValidationException("name", "ne peut pas \u00eatre vide");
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

	@Transactional
	public RoleDetail replacePermissions(AuthenticatedUser actor, UUID roleId,
			ReplaceRolePermissionsRequest request, String ifMatch, String ip, String userAgent) {
		Role role = requireRoleInActorOrg(actor, roleId);
		if (role.isSystem()) {
			throw new ConflictException("Les permissions d\u2019un r\u00f4le syst\u00e8me ne peuvent pas \u00eatre modifi\u00e9es.");
		}
		requireMatchingVersion(role.getVersion(), ifMatch);

		List<String> rawCodes = request.permissionCodes() == null ? List.of() : request.permissionCodes();
		if (rawCodes.stream().anyMatch(code -> code == null || code.isBlank())) {
			throw new ValidationException("permissionCodes", "les codes de permission ne peuvent pas \u00eatre vides");
		}
		Set<String> requested = new LinkedHashSet<>(rawCodes.stream().map(String::trim).toList());

		List<Permission> resolved = requested.stream().map(this::requirePermission).toList();

		String beforeData = permissionCodesJson(role);
		lastRoleAdministratorGuard.ensureRolePermissionChangeKeepsAdministrator(role, requested,
				ACTION_ROLE_PERMISSIONS_UPDATED, ip, userAgent);

		role.getPermissions().clear();
		role.getPermissions().addAll(resolved);
		roleRepository.save(role);

		for (UUID holderId : assignmentRepository.findUserIdsByRoleId(role.getId())) {
			authorizationVersionService.bump(holderId);
		}

		auditService.record(AuditService.ACTOR_USER, actor.userId(), ACTION_ROLE_PERMISSIONS_UPDATED,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_ROLE, role.getId().toString(), beforeData,
				permissionCodesJson(role), ip, userAgent);
		return toDetail(role);
	}

	@Transactional
	public void delete(AuthenticatedUser actor, UUID roleId, String ip, String userAgent) {
		Role role = requireRoleInActorOrg(actor, roleId);
		if (role.isSystem()) {
			throw new ConflictException("Un r\u00f4le syst\u00e8me ne peut pas \u00eatre supprim\u00e9.");
		}
		// refuse deletion if role is still assigned
		List<UUID> holders = assignmentRepository.findUserIdsByRoleId(role.getId());
		if (!holders.isEmpty()) {
			throw new ConflictException("Impossible de supprimer un r\u00f4le encore affect\u00e9 \u00e0 des utilisateurs. R\u00e9affectez d'abord.");
		}
		// keep last role-administrator guard consistent (deleting a role that carried the permission)
		lastRoleAdministratorGuard.ensureRolePermissionChangeKeepsAdministrator(role, Set.of(), ACTION_ROLE_DELETED, ip,
				userAgent);
		String beforeData = "{\"code\":\"" + role.getCode() + "\",\"name\":\"" + role.getName() + "\"}";
		role.getPermissions().clear();
		roleRepository.delete(role);
		auditService.record(AuditService.ACTOR_USER, actor.userId(), ACTION_ROLE_DELETED,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_ROLE, roleId.toString(), beforeData, null, ip, userAgent);
	}

	private Organization requireActorOrganization(AuthenticatedUser actor) {
		User user = requireActor(actor);
		return user.getOrganization();
	}

	private UUID requireActorOrganizationId(AuthenticatedUser actor) {
		return requireActorOrganization(actor).getId();
	}

	private User requireActor(AuthenticatedUser actor) {
		if (actor == null || actor.userId() == null) {
			throw new com.ong.se.common.error.ApiException(com.ong.se.common.error.ErrorCode.UNAUTHENTICATED,
					"Authentification requise.");
		}
		return userRepository.findById(actor.userId()).orElseThrow(
				() -> new com.ong.se.common.error.ApiException(com.ong.se.common.error.ErrorCode.UNAUTHENTICATED,
						"Authentification requise."));
	}

	private Role requireRoleInActorOrg(AuthenticatedUser actor, UUID roleId) {
		UUID orgId = requireActorOrganizationId(actor);
		Role role = roleId == null ? null : roleRepository.findByIdAndOrganizationId(roleId, orgId).orElse(null);
		if (role == null && roleId != null) {
			Role byId = roleRepository.findById(roleId).orElse(null);
			if (byId != null) {
				// compat: accept legacy/global role (no org) or resolve same code in actor org
				if (byId.getOrganization() == null) {
					role = byId;
				} else if (byId.getCode() != null) {
					role = roleRepository.findByCodeAndOrganizationId(byId.getCode(), orgId).orElse(null);
				}
			}
		}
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

	private static String normalizeRoleCode(String code) {
		return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
	}

	private static String trimToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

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
			throw new ConflictException("Version obsol\u00e8te : la ressource a \u00e9t\u00e9 modifi\u00e9e entre-temps.");
		}
	}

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
