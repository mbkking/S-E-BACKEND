package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.domain.AuditEvent;
import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.PermissionRepository;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.identity.application.LastRoleAdministratorGuard;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

import jakarta.persistence.EntityManager;

/**
 * E6 — invariant B-10 : impossible de retirer le dernier droit
 * {@code role:update_permissions} (administration des rôles) via les trois
 * opérations concernées (désactivation, retrait d'affectation, remplacement
 * des permissions).
 */
@AutoConfigureMockMvc
@Transactional
class LastRoleAdministratorInvariantTest extends PostgresIntegrationTest {

	private static final String USERS_URL = "/api/v1/users";

	private static final String ROLES_URL = "/api/v1/roles";

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final String NOT_FOUND_DETAIL = "Ressource introuvable.";

	private static final MediaType JSON = MediaType.APPLICATION_JSON;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private OrganizationRepository organizationRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRoleAssignmentRepository assignmentRepository;

	@Autowired
	private PermissionRepository permissionRepository;

	@Autowired
	private AuditEventRepository auditEventRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private AuthTestSupport support;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
		removeBootstrapAdmin();
	}

	/**
	 * Le bootstrap admin ({@code ApplicationRunner}, hors transaction de test)
	 * peut avoir persisté dans la base partagee : il detient le droit
	 * {@code role:update_permissions} et fausserait les invariants B-10.
	 */
	private void removeBootstrapAdmin() {
		String email = "bootstrap@example.test";
		jdbcTemplate.execute(
				"DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM users WHERE email = '" + email + "')");
		jdbcTemplate.execute("DELETE FROM auth_sessions WHERE user_id IN (SELECT id FROM users WHERE email = '" + email
				+ "')");
		jdbcTemplate.execute("DELETE FROM password_reset_tokens WHERE user_id IN (SELECT id FROM users WHERE email = '"
				+ email + "')");
		jdbcTemplate.execute("DELETE FROM login_attempts WHERE user_id IN (SELECT id FROM users WHERE email = '"
				+ email + "')");
		jdbcTemplate.execute("DELETE FROM user_role_assignments WHERE user_id IN (SELECT id FROM users WHERE email = '"
				+ email + "')");
		jdbcTemplate.execute("DELETE FROM users WHERE email = '" + email + "'");
	}

	@Test
	void deactivateOfTheLastRoleAdministratorIsRefusedAndAudited() throws Exception {
		Organization own = support.newOrganization();
		User lastAdmin = support.newUserInOrganization(own, "ADMIN");
		String token = login(lastAdmin.getEmail());

		ResultActions result = mockMvc.perform(post(USERS_URL + "/" + lastAdmin.getId() + "/deactivate")
				.header("Authorization", "Bearer " + token));
		result.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"))
				.andExpect(jsonPath("$.detail").value("Opération refusée : elle retirerait le dernier droit "
						+ "d'administration des rôles."));

		// Refus : aucune modification d'état, l'utilisateur reste actif.
		flush();
		assertTrue(userRepository.findById(lastAdmin.getId()).orElseThrow().isActive());

		// Échec isolé : l'événement survit au rollback de la transaction appelante.
		flush();
		List<AuditEvent> failures = auditEventRepository.findByAction("USER_DEACTIVATED").stream()
				.filter(event -> lastAdmin.getId().toString().equals(event.getEntityId()))
				.toList();
		assertEquals(1, failures.size(), "l'échec B-10 doit être journalisé une seule fois");
		assertEquals("FAILURE", failures.get(0).getOutcome());
		assertEquals("LAST_ROLE_ADMINISTRATOR", failures.get(0).getReason());
	}

	@Test
	void deactivateIsAllowedWhenAnotherRoleAdministratorRemains() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User otherAdmin = support.newUserInOrganization(own, "ADMIN");
		String token = login(admin.getEmail());

		mockMvc.perform(post(USERS_URL + "/" + otherAdmin.getId() + "/deactivate")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.active").value(false));
	}

	@Test
	void replacePermissionsRemovingTheLastAdminRightIsRefused() throws Exception {
		Organization own = support.newOrganization();
		Role managerRole = roleRepository.save(new Role("LASTADMIN", "Dernier administrateur", null, false));
		managerRole.addPermission(permission("role:update_permissions"));
		managerRole.addPermission(permission("user:read"));
		roleRepository.save(managerRole);

		User actor = support.newUserInOrganization(own, null);
		assignmentRepository.save(new UserRoleAssignment(actor, managerRole, own, null, null, null, null, null, null));
		String token = login(actor.getEmail());

		mockMvc.perform(put(ROLES_URL + "/" + managerRole.getId() + "/permissions")
				.header("Authorization", "Bearer " + token)
				.contentType(JSON)
				.content("{\"permissionCodes\":[\"user:read\"]}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));

		// Remplacement atomique : le refus ne modifie rien.
		flush();
		Role reloaded = roleRepository.findById(managerRole.getId()).orElseThrow();
		assertEquals(2, reloaded.getPermissions().size());
	}

	@Test
	void replacePermissionsIsAllowedWhenAnotherHolderKeepsTheAdminRight() throws Exception {
		Organization own = support.newOrganization();
		Role managerRole = roleRepository.save(new Role("LASTADMIN2", "Dernier administrateur", null, false));
		managerRole.addPermission(permission("role:update_permissions"));
		managerRole.addPermission(permission("user:read"));
		roleRepository.save(managerRole);
		Role backupRole = roleRepository.save(new Role("LASTADMIN3", "Autre administrateur", null, false));
		backupRole.addPermission(permission("role:update_permissions"));
		backupRole.addPermission(permission("user:read"));
		roleRepository.save(backupRole);

		User actor = support.newUserInOrganization(own, null);
		User other = support.newUserInOrganization(own, null);
		assignmentRepository.save(new UserRoleAssignment(actor, managerRole, own, null, null, null, null, null, null));
		assignmentRepository.save(new UserRoleAssignment(other, backupRole, own, null, null, null, null, null, null));
		String token = login(actor.getEmail());

		mockMvc.perform(put(ROLES_URL + "/" + managerRole.getId() + "/permissions")
				.header("Authorization", "Bearer " + token)
				.contentType(JSON)
				.content("{\"permissionCodes\":[\"user:read\"]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.permissions.length()").value(1));
	}

	@Test
	void revokeAssignmentOfTheLastAdminIsRefused() throws Exception {
		Organization own = support.newOrganization();
		User lastAdmin = support.newUserInOrganization(own, "ADMIN");
		String token = login(lastAdmin.getEmail());

		UUID assignmentId = assignmentRepository.findByUserId(lastAdmin.getId()).get(0).getId();
		mockMvc.perform(delete(USERS_URL + "/" + lastAdmin.getId() + "/roles/" + assignmentId)
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));

		// Le retrait est annulé : l'affectation persiste.
		assertTrue(assignmentRepository.findById(assignmentId).isPresent());
	}

	@Test
	void revokeIsAllowedWhenAnotherHolderKeepsTheAdminRight() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User otherAdmin = support.newUserInOrganization(own, "ADMIN");
		String token = login(admin.getEmail());

		UUID otherAssignmentId = assignmentRepository.findByUserId(otherAdmin.getId()).get(0).getId();
		mockMvc.perform(delete(USERS_URL + "/" + otherAdmin.getId() + "/roles/" + otherAssignmentId)
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		assertFalse(assignmentRepository.findById(otherAssignmentId).isPresent());
	}

	// ---------------------------------------------------------------------
	// Helpers
	// ---------------------------------------------------------------------

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL).contentType(JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		flush();
		return parse(body).read("$.data.accessToken", String.class);
	}

	private com.ong.se.identity.domain.Permission permission(String code) {
		return permissionRepository.findByCode(code).orElseThrow();
	}

	/** Force le flush Hibernate avant toute assertion JDBC brute. */
	private void flush() {
		entityManager.flush();
	}
}
