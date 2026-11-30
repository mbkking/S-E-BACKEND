package com.ong.se.identity.infrastructure.bootstrap;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.domain.AuditEvent;
import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;

/**
 * Cree de facon idempotente l'organisation par defaut et le premier compte
 * administrateur (B-04, ADR-0002). Le mot de passe fourni est temporaire et
 * doit etre change a la premiere connexion. Aucune valeur sensible n'est
 * journalisee ni stockee dans l'audit.
 */
@Service
public class BootstrapAdminService {

	private static final String ADMIN_ROLE_CODE = "ADMIN";

	private static final int MIN_PASSWORD_LENGTH = 12;

	private final OrganizationRepository organizationRepository;

	private final RoleRepository roleRepository;

	private final UserRepository userRepository;

	private final UserRoleAssignmentRepository assignmentRepository;

	private final AuditEventRepository auditEventRepository;

	private final PasswordEncoder passwordEncoder;

	private final BootstrapProperties properties;

	public BootstrapAdminService(OrganizationRepository organizationRepository,
			RoleRepository roleRepository,
			UserRepository userRepository,
			UserRoleAssignmentRepository assignmentRepository,
			AuditEventRepository auditEventRepository,
			PasswordEncoder passwordEncoder,
			BootstrapProperties properties) {
		this.organizationRepository = organizationRepository;
		this.roleRepository = roleRepository;
		this.userRepository = userRepository;
		this.assignmentRepository = assignmentRepository;
		this.auditEventRepository = auditEventRepository;
		this.passwordEncoder = passwordEncoder;
		this.properties = properties;
	}

	/**
	 * @return {@code true} si le compte a ete cree, {@code false} s'il existait deja.
	 */
	@Transactional
	public boolean bootstrap() {
		String organizationCode = normalizeCode(properties.getOrganizationCode());
		String email = normalizeEmail(properties.getAdminEmail());
		String password = properties.getAdminPassword();

		if (organizationCode.isEmpty()) {
			throw new IllegalStateException("Bootstrap: code d'organisation obligatoire.");
		}
		if (email.isEmpty() || !email.contains("@")) {
			throw new IllegalStateException("Bootstrap: email administrateur invalide.");
		}
		if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
			throw new IllegalStateException(
					"Bootstrap: mot de passe temporaire absent ou trop court (minimum " + MIN_PASSWORD_LENGTH + ").");
		}

		Role adminRole = roleRepository.findByCode(ADMIN_ROLE_CODE)
				.orElseThrow(() -> new IllegalStateException("Bootstrap: role ADMIN absent ; appliquer les migrations."));

		if (userRepository.findByEmail(email).isPresent()) {
			return false;
		}

		Organization organization = organizationRepository.findByCode(organizationCode)
				.orElseGet(() -> organizationRepository.save(new Organization(
						organizationCode,
						defaultIfBlank(properties.getOrganizationName(), "Organisation"))));

		User user = new User(organization, email,
				defaultIfBlank(properties.getAdminFirstName(), "Admin"),
				defaultIfBlank(properties.getAdminLastName(), "Socle"),
				passwordEncoder.encode(password));
		user.setMustChangePassword(true);
		user.setActive(true);
		user = userRepository.save(user);

		assignmentRepository.save(new UserRoleAssignment(user, adminRole, organization,
				null, null, null, null, null, null));

		AuditEvent event = new AuditEvent("SYSTEM", "BOOTSTRAP_ADMIN_CREATED", "SUCCESS");
		event.setRequestId("bootstrap");
		event.setEntityType("USER");
		event.setEntityId(user.getId().toString());
		event.setAfterData("{\"roleCode\":\"ADMIN\"}");
		auditEventRepository.save(event);

		return true;
	}

	private static String normalizeEmail(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
	}

	private static String normalizeCode(String value) {
		return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
	}

	private static String defaultIfBlank(String value, String fallback) {
		return value == null || value.isBlank() ? fallback : value.trim();
	}
}
