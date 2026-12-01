package com.ong.se.identity.application;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ConflictException;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;

/**
 * Invariant B-10 : il doit toujours rester au moins un <strong>utilisateur
 * actif</strong> détenant le droit {@code role:update_permissions}
 * (administration des rôles). Toute opération qui retirerait ce droit au
 * dernier porteur est refusée en 409 et journalisée en échec.
 *
 * <p>Trois opérations sont concernées : le remplacement des permissions d'un
 * rôle, le retrait d'une affectation et la désactivation d'un compte.</p>
 */
@Service
public class LastRoleAdministratorGuard {

	/** Droit d'administration des rôles (B-10). */
	public static final String ROLE_ADMIN_PERMISSION = "role:update_permissions";

	static final String REASON_LAST_ROLE_ADMIN = "LAST_ROLE_ADMINISTRATOR";

	static final String DETAIL = "Opération refusée : elle retirerait le dernier droit d'administration des rôles.";

	private final UserRoleAssignmentRepository assignmentRepository;

	private final AuditService auditService;

	public LastRoleAdministratorGuard(UserRoleAssignmentRepository assignmentRepository, AuditService auditService) {
		this.assignmentRepository = assignmentRepository;
		this.auditService = auditService;
	}

	/**
	 * Refuse la désactivation d'un compte qui serait le dernier porteur actif
	 * du droit d'administration des rôles.
	 */
	public void ensureDeactivationKeepsRoleAdministrator(User subject, String attemptedAction, String ip,
			String userAgent) {
		if (!subject.isActive() || !holdsRoleAdministratorRight(subject)) {
			return;
		}
		ensureOthersRemain(subject.getId(), attemptedAction, "USER", ip, userAgent);
	}

	/**
	 * Refuse le retrait d'une affectation qui priverait son utilisateur actif
	 * du droit d'administration des rôles, sans qu'un autre porteur ne reste.
	 */
	public void ensureAssignmentRemovalKeepsRoleAdministrator(User subject, UUID removedAssignmentId,
			String attemptedAction, String ip, String userAgent) {
		if (!subject.isActive() || !holdsRoleAdministratorRight(subject)) {
			return;
		}
		boolean keepsRightElsewhere = assignmentRepository.countOtherAssignmentsGranting(subject.getId(),
				ROLE_ADMIN_PERMISSION, removedAssignmentId) > 0;
		if (keepsRightElsewhere) {
			return;
		}
		ensureOthersRemain(subject.getId(), attemptedAction, "USER", ip, userAgent);
	}

	/**
	 * Refuse un remplacement de permissions qui retirerait
	 * {@code role:update_permissions} alors que des utilisateurs actifs en
	 * dépendent encore via ce rôle et qu'aucun autre porteur ne resterait.
	 */
	public void ensureRolePermissionChangeKeepsAdministrator(Role role, java.util.Set<String> requestedCodes,
			String attemptedAction, String ip, String userAgent) {
		boolean roleGrantsItNow = role.getPermissions().stream()
				.anyMatch(permission -> ROLE_ADMIN_PERMISSION.equals(permission.getCode()));
		if (!roleGrantsItNow || requestedCodes.contains(ROLE_ADMIN_PERMISSION)) {
			return;
		}
		long affectedActiveUsers = assignmentRepository.countActiveUsersWithPermissionViaRole(ROLE_ADMIN_PERMISSION,
				role.getId());
		if (affectedActiveUsers == 0) {
			return;
		}
		long remainingOutsideRole = assignmentRepository.countActiveUsersWithPermissionOutsideRole(
				ROLE_ADMIN_PERMISSION, role.getId());
		if (remainingOutsideRole == 0) {
			refuse(role.getId(), attemptedAction, "ROLE", ip, userAgent);
		}
	}

	private boolean holdsRoleAdministratorRight(User subject) {
		return assignmentRepository.findPermissionCodesByUserId(subject.getId()).contains(ROLE_ADMIN_PERMISSION);
	}

	private void ensureOthersRemain(UUID excludedUserId, String attemptedAction, String entityType, String ip,
			String userAgent) {
		long others = assignmentRepository.countActiveUsersWithPermissionExcludingUser(ROLE_ADMIN_PERMISSION,
				excludedUserId);
		if (others == 0) {
			refuse(excludedUserId, attemptedAction, entityType, ip, userAgent);
		}
	}

	private void refuse(UUID entityId, String attemptedAction, String entityType, String ip, String userAgent) {
		// Écriture isolée : le refus lève une exception qui annule la
		// transaction appelante — l'événement doit malgré tout être conservé.
		auditService.recordIsolatedFailure(entityId, attemptedAction, REASON_LAST_ROLE_ADMIN, entityType,
				entityId.toString(), ip, userAgent);
		throw new ConflictException(DETAIL);
	}
}
