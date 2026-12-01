package com.ong.se.identity.application;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.api.dto.MeResponse;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;

/**
 * Profil de l'utilisateur connecté (A-07). Lecture seule : aucun jeton, aucune
 * empreinte ni secret n'est exposé, et le contenu est limité à l'identité, aux
 * affectations et aux permissions.
 *
 * <p>E5 : le filtrage par ressource s'effectue à l'accès aux endpoints, via
 * {@code @PreAuthorize} sur les permissions effectives ({@link
 * com.ong.se.common.security.PermissionEvaluator}) et {@link
 * com.ong.se.common.security.ScopeGuard} pour le périmètre. Le profil expose
 * donc l'<em>union</em> des permissions des rôles affectés : c'est au client
 * d'afficher en fonction, jamais le serveur qui autorise (N-06).</p>
 */
@Service
public class CurrentUserService {

	private final UserRepository userRepository;
	private final UserRoleAssignmentRepository assignmentRepository;

	public CurrentUserService(UserRepository userRepository, UserRoleAssignmentRepository assignmentRepository) {
		this.userRepository = userRepository;
		this.assignmentRepository = assignmentRepository;
	}

	@Transactional(readOnly = true)
	public MeResponse me(AuthenticatedUser principal) {
		UUID userId = principal == null ? null : principal.userId();
		User user = userId == null ? null : userRepository.findById(userId).orElse(null);
		if (user == null) {
			// Jeton valide mais compte introuvable : refus neutre.
			throw new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise.");
		}

		List<MeResponse.RoleView> roles = new ArrayList<>();
		TreeSet<String> permissions = new TreeSet<>();
		for (UserRoleAssignment assignment : assignmentRepository.findByUserId(userId)) {
			roles.add(new MeResponse.RoleView(
					assignment.getRole().getCode(),
					assignment.getRole().getName(),
					idOf(assignment.getOrganization()),
					idOf(assignment.getProject()),
					idOf(assignment.getRegion()),
					idOf(assignment.getDepartment()),
					idOf(assignment.getCommune()),
					idOf(assignment.getVillage()),
					assignment.getAssignedAt()));
			assignment.getRole().getPermissions().forEach(permission -> permissions.add(permission.getCode()));
		}

		return new MeResponse(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(), user.getPhone(),
				user.isActive(), user.isMustChangePassword(), user.getLastLoginAt(), user.getPasswordChangedAt(),
				List.copyOf(roles), List.copyOf(permissions));
	}

	private static UUID idOf(Organization organization) {
		return organization == null ? null : organization.getId();
	}

	private static UUID idOf(ProjectRef project) {
		return project == null ? null : project.getId();
	}

	private static UUID idOf(Region region) {
		return region == null ? null : region.getId();
	}

	private static UUID idOf(Department department) {
		return department == null ? null : department.getId();
	}

	private static UUID idOf(Commune commune) {
		return commune == null ? null : commune.getId();
	}

	private static UUID idOf(Village village) {
		return village == null ? null : village.getId();
	}
}
