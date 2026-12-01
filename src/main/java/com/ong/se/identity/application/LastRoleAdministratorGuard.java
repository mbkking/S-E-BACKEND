// Classe Java LastRoleAdministratorGuard du backend S&E.
package com.ong.se.identity.application;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ConflictException;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;

@Service
public class LastRoleAdministratorGuard {

	public static final String ROLE_ADMIN_PERMISSION = "role:update_permissions";

	static final String REASON_LAST_ROLE_ADMIN = "LAST_ROLE_ADMINISTRATOR";

	static final String DETAIL = "Opération refusée : elle retirerait le dernier droit d'administration des rôles.";

	private final UserRoleAssignmentRepository assignmentRepository;

	private final AuditService auditService;

	public LastRoleAdministratorGuard(UserRoleAssignmentRepository assignmentRepository, AuditService auditService) {
		this.assignmentRepository = assignmentRepository;
		this.auditService = auditService;
	}

	public void ensureDeactivationKeepsRoleAdministrator(User subject, String attemptedAction, String ip,
			String userAgent) {
		if (!subject.isActive() || !holdsRoleAdministratorRight(subject)) {
			return;
		}
		ensureOthersRemain(subject.getId(), attemptedAction, "USER", ip, userAgent);
	}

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

		auditService.recordIsolatedFailure(entityId, attemptedAction, REASON_LAST_ROLE_ADMIN, entityType,
				entityId.toString(), ip, userAgent);
		throw new ConflictException(DETAIL);
	}
}
