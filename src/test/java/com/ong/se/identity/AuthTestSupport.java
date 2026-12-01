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

/**
 * Fixtures d'authentification pour les tests d'intégration : crée une
 * organisation, un compte et, si demandé, une affectation de rôle. Les emails
 * sont uniques par appel afin d'éviter toute interference entre tests.
 */
public final class AuthTestSupport {

	public static final String PASSWORD = "MotDePasse-Securise-123";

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

	/** Crée un compte actif avec un mot de passe connu et renvoie son email. */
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
			Role role = roleRepository.findByCode("AGENT").orElseThrow();
			assignmentRepository.save(new UserRoleAssignment(user, role, organization,
					null, null, null, null, null, null));
		}
		return email;
	}

	/**
	 * E5 — crée un compte actif avec le rôle système demandé (sans affectation
	 * de périmètre supplémentaire) et renvoie l'utilisateur géré.
	 */
	public User newUserWithRole(String roleCode) {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		String email = "user-" + suffix + "@example.test";
		Organization organization = organizationRepository.save(
				new Organization("ORG-" + suffix, "Organisation " + suffix));
		User user = userRepository.save(new User(organization, email, "Prénom", "Nom",
				passwordEncoder.encode(PASSWORD)));
		user.setActive(true);
		user.setMustChangePassword(false);
		userRepository.save(user);
		Role role = roleRepository.findByCode(roleCode).orElseThrow();
		assignmentRepository.save(new UserRoleAssignment(user, role, organization,
				null, null, null, null, null, null));
		return user;
	}

	/** E6 — crée une organisation unique pour les tests d'administration. */
	public Organization newOrganization() {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		return organizationRepository.save(new Organization("ORG-" + suffix, "Organisation " + suffix));
	}

	/**
	 * E6 — crée un compte actif dans l'organisation donnée ; {@code roleCode}
	 * {@code null} crée un compte sans aucune affectation (refus par défaut).
	 */
	public User newUserInOrganization(Organization organization, String roleCode) {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		String email = "user-" + suffix + "@example.test";
		User user = userRepository.save(new User(organization, email, "Prénom", "Nom",
				passwordEncoder.encode(PASSWORD)));
		user.setActive(true);
		user.setMustChangePassword(false);
		userRepository.save(user);
		if (roleCode != null) {
			Role role = roleRepository.findByCode(roleCode).orElseThrow();
			assignmentRepository.save(new UserRoleAssignment(user, role, organization,
					null, null, null, null, null, null));
		}
		return user;
	}

	static String uniqueEmail() {
		return "user-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
	}
}
