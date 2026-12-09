// Classe Java CurrentUserService du backend S&E.
package com.ong.se.identity.application;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.api.dto.MeResponse;
import com.ong.se.identity.api.dto.UpdateProfileRequest;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.api.dto.OrganizationView;
import com.ong.se.organization.domain.Organization;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;

@Service
public class CurrentUserService {

	private final UserRepository userRepository;
	private final UserRoleAssignmentRepository assignmentRepository;
	private final AuditService auditService;

	public CurrentUserService(UserRepository userRepository, UserRoleAssignmentRepository assignmentRepository,
			AuditService auditService) {
		this.userRepository = userRepository;
		this.assignmentRepository = assignmentRepository;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public MeResponse me(AuthenticatedUser principal) {
		User user = requireUser(principal);

		List<MeResponse.RoleView> roles = new ArrayList<>();
		TreeSet<String> permissions = new TreeSet<>();
		for (UserRoleAssignment assignment : assignmentRepository.findByUserId(user.getId())) {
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
				toOrganizationView(user.getOrganization()), List.copyOf(roles), List.copyOf(permissions));
	}

	@Transactional(readOnly = true)
	public OrganizationView currentOrganization(AuthenticatedUser principal) {
		return toOrganizationView(requireUser(principal).getOrganization());
	}

	/**
	 * Met a jour les seules coordonnees personnelles de l'utilisateur courant.
	 * Aucun champ d'habilitation, email ou secret n'est modifiable ici.
	 */
	@Transactional
	public MeResponse updateProfile(AuthenticatedUser principal, UpdateProfileRequest request, String ip,
			String userAgent) {
		User user = requireUser(principal);
		if (request == null) {
			throw new ValidationException("body", "au moins un champ à modifier est requis");
		}
		Set<String> changed = new LinkedHashSet<>();
		if (request.firstName() != null) {
			user.setFirstName(requireNotBlank(request.firstName(), "firstName"));
			changed.add("firstName");
		}
		if (request.lastName() != null) {
			user.setLastName(requireNotBlank(request.lastName(), "lastName"));
			changed.add("lastName");
		}
		if (request.phone() != null) {
			user.setPhone(trimToNull(request.phone()));
			changed.add("phone");
		}
		if (changed.isEmpty()) {
			throw new ValidationException("body", "au moins un champ à modifier est requis");
		}
		userRepository.save(user);
		auditService.record(AuditService.ACTOR_USER, user.getId(), "PROFILE_UPDATED", AuditService.OUTCOME_SUCCESS,
				null, "USER", user.getId().toString(), null,
				"{\"fields\":[" + changed.stream().map(f -> "\"" + f + "\"")
						.reduce((a, b) -> a + "," + b).orElse("") + "]}",
				ip, userAgent);
		return me(principal);
	}

	private User requireUser(AuthenticatedUser principal) {
		UUID userId = principal == null ? null : principal.userId();
		User user = userId == null ? null : userRepository.findById(userId).orElse(null);
		if (user == null) {
			throw new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise.");
		}
		return user;
	}

	private static OrganizationView toOrganizationView(Organization organization) {
		return organization == null ? null
				: new OrganizationView(organization.getId(), organization.getCode(), organization.getName());
	}

	private static String requireNotBlank(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new ValidationException(field, "ne peut pas être vide");
		}
		return value.trim();
	}

	private static String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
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
