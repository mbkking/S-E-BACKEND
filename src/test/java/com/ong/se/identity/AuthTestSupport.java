// Classe Java AuthTestSupport du backend S&E.
package com.ong.se.identity;

import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;

public final class AuthTestSupport {

	public static final String PASSWORD = "MotDePasse-Securise-123";

	/**
	 * Roles operationnels metier (hors administration technique). Leur union
	 * couvre les droits metier autrefois portes par ADMIN, sans confondre les
	 * tests metier avec les tests d'administration technique.
	 */
	public static final String[] OPERATIONAL_ROLES = { "DIR", "COORD", "CP", "SE", "SUP", "AGENT", "FIN" };

	private final OrganizationRepository organizationRepository;
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final UserRoleAssignmentRepository assignmentRepository;
	private final PasswordEncoder passwordEncoder;

	public AuthTestSupport(OrganizationRepository organizationRepository, UserRepository userRepository,
			RoleRepository roleRepository, UserRoleAssignmentRepository assignmentRepository,
			PasswordEncoder passwordEncoder) {
		this.organizationRepository = organizationRepository;
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.assignmentRepository = assignmentRepository;
		this.passwordEncoder = passwordEncoder;
	}

	String newUser() {
		return newUser(true, true);
	}

	String newUser(boolean active, boolean withRole) {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		String email = "user-" + suffix + "@example.test";
		Organization organization = organizationRepository.save(
				new Organization("ORG-" + suffix, "Organisation " + suffix));
		User user = userRepository.save(new User(organization, email, "Prénom", "Nom",
				passwordEncoder.encode(PASSWORD)));
		user.setActive(active);
		user.setMustChangePassword(false);
		userRepository.save(user);
		if (withRole) {
			Role role = resolveRole("AGENT", organization);
			assignmentRepository.save(new UserRoleAssignment(user, role, organization,
					null, null, null, null, null, null));
		}
		return email;
	}

	public User newUserWithRole(String roleCode) {
		return newUserWithRoles(roleCode);
	}

	public User newUserWithRoles(String... roleCodes) {
		return newUserWithRolesInOrganization(newOrganization(), roleCodes);
	}

	/**
	 * Utilisateur operationnel multi-roles : couvre les droits metier sans
	 * disposer des droits d'administration technique reserves a ADMIN.
	 */
	public User newOperationalUser() {
		return newUserWithRoles(OPERATIONAL_ROLES);
	}

	public User newOperationalUserInOrganization(Organization organization) {
		return newUserWithRolesInOrganization(organization, OPERATIONAL_ROLES);
	}

	public User newUserWithRolesInOrganization(Organization organization, String... roleCodes) {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		String email = "user-" + suffix + "@example.test";
		User user = userRepository.save(new User(organization, email, "Prénom", "Nom",
				passwordEncoder.encode(PASSWORD)));
		user.setActive(true);
		user.setMustChangePassword(false);
		userRepository.save(user);
		for (String roleCode : roleCodes) {
			Role role = resolveRole(roleCode, organization);
			assignmentRepository.save(new UserRoleAssignment(user, role, organization,
					null, null, null, null, null, null));
		}
		return user;
	}

	public Organization newOrganization() {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		Organization org = organizationRepository.save(new Organization("ORG-" + suffix, "Organisation " + suffix));
		for (String code : java.util.List.of("ADMIN", "AGENT", "BAIL", "COORD", "CP", "DIR", "FIN", "SE", "SUP")) {
			ensureRoleInOrganization(code, org);
		}
		return org;
	}

	public Role ensureRoleInOrganization(String roleCode, Organization organization) {
		return resolveRole(roleCode, organization);
	}

	public Role resolveRole(String roleCode, Organization organization) {
		return roleRepository.findByCodeAndOrganizationId(roleCode, organization.getId())
				.orElseGet(() -> {
					// clone template role for this org (tests create new orgs after migration)
					Role template = roleRepository.findAllWithPermissions().stream()
							.filter(r -> roleCode.equalsIgnoreCase(r.getCode()))
							.sorted((a, b) -> {
								// prefer global template, then any
								if (a.getOrganization() == null && b.getOrganization() != null) return -1;
								if (a.getOrganization() != null && b.getOrganization() == null) return 1;
								return 0;
							})
							.findFirst()
							.orElseThrow(() -> new java.util.NoSuchElementException("Role template not found: " + roleCode));
					Role copy = new Role(organization, template.getCode(), template.getName(), template.getDescription(), template.isSystem());
					for (com.ong.se.identity.domain.Permission p : new java.util.ArrayList<>(template.getPermissions())) {
						copy.addPermission(p);
					}
					return roleRepository.saveAndFlush(copy);
				});
	}

	public User newUserInOrganization(Organization organization, String roleCode) {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		String email = "user-" + suffix + "@example.test";
		User user = userRepository.save(new User(organization, email, "Prénom", "Nom",
				passwordEncoder.encode(PASSWORD)));
		user.setActive(true);
		user.setMustChangePassword(false);
		userRepository.save(user);
		if (roleCode != null) {
			Role role = resolveRole(roleCode, organization);
			assignmentRepository.save(new UserRoleAssignment(user, role, organization,
					null, null, null, null, null, null));
		}
		return user;
	}

	static String uniqueEmail() {
		return "user-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
	}
}
