package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.domain.AuditEvent;
import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.identity.application.UserAdministrationService;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

import jakarta.persistence.EntityManager;

/**
 * E6 — administration des comptes (U-01 à U-03, B-04, B-08, B-12) : liste au
 * périmètre, création avec mot de passe temporaire, fiche sans secret,
 * modification de profil restreinte et commandes de cycle de vie avec
 * révocation des sessions.
 */
@AutoConfigureMockMvc
@Transactional
class UserAdministrationIntegrationTest extends PostgresIntegrationTest {

	private static final String USERS_URL = "/api/v1/users";

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final MediaType JSON = MediaType.APPLICATION_JSON;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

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
	private AuditEventRepository auditEventRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private AuthTestSupport support;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
	}

	// ---------------------------------------------------------------------
	// Liste (U-01)
	// ---------------------------------------------------------------------

	@Test
	void listRequiresTheReadPermission() throws Exception {
		String token = login(support.newUserWithRole("AGENT").getEmail());

		mockMvc.perform(get(USERS_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
	}

	@Test
	void listWithoutTokenIsUnauthenticated() throws Exception {
		mockMvc.perform(get(USERS_URL))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	void listIsFilteredToThePerimeterOfTheActor() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User inPerimeter = support.newUserInOrganization(own, "AGENT");
		Organization foreign = support.newOrganization();
		User outOfPerimeter = support.newUserInOrganization(foreign, "AGENT");
		String token = login(admin.getEmail());

		String body = mockMvc.perform(get(USERS_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content").isArray())
				.andReturn().getResponse().getContentAsString();

		assertEquals(2, parse(body).read("$.data.page.totalElements", Integer.class));
		List<?> emails = parse(body).read("$.data.content[*].email", List.class);
		assertTrue(emails.contains(admin.getEmail()));
		assertTrue(emails.contains(inPerimeter.getEmail()));
		assertFalse(emails.contains(outOfPerimeter.getEmail()));
	}

	@Test
	void listFiltersByStatusSearchAndRoleAndValidatesParameters() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User active = support.newUserInOrganization(own, null);
		User inactive = support.newUserInOrganization(own, null);
		inactive.setActive(false);
		userRepository.save(inactive);
		User agent = support.newUserInOrganization(own, "AGENT");
		String token = login(admin.getEmail());

		// État : seuls les comptes inactifs.
		String inactiveBody = mockMvc.perform(get(USERS_URL + "?status=inactive")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		assertEquals(1, parse(inactiveBody).read("$.data.page.totalElements", Integer.class));
		assertEquals(inactive.getEmail(), parse(inactiveBody).read("$.data.content[0].email", String.class));

		// État : seuls les comptes actifs (l'admin et l'agent inclus).
		String activeBody = mockMvc.perform(get(USERS_URL + "?status=active")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		assertEquals(3, parse(activeBody).read("$.data.page.totalElements", Integer.class));

		// Recherche libre : fragment d'email unique.
		String fragment = active.getEmail().substring(5, 13);
		String searchBody = mockMvc.perform(get(USERS_URL + "?q=" + fragment)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		assertEquals(1, parse(searchBody).read("$.data.page.totalElements", Integer.class));
		assertEquals(active.getEmail(), parse(searchBody).read("$.data.content[0].email", String.class));

		// Filtre par rôle : uniquement le compte agent.
		String roleId = roleRepository.findByCode("AGENT").orElseThrow().getId().toString();
		String roleBody = mockMvc.perform(get(USERS_URL + "?roleId=" + roleId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		assertEquals(1, parse(roleBody).read("$.data.page.totalElements", Integer.class));
		assertEquals(agent.getEmail(), parse(roleBody).read("$.data.content[0].email", String.class));

		// Paramètres invalides : 400 avec le champ fautif.
		mockMvc.perform(get(USERS_URL + "?status=bloque").header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("status"));
		mockMvc.perform(get(USERS_URL + "?sort=telephone").header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("sort"));
		mockMvc.perform(get(USERS_URL + "?page=-1").header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("page"));
	}

	@Test
	void listWithoutAnyPerimeterReturnsAnEmptyPage() throws Exception {
		// Un administrateur dont la seule affectation porte sur une
		// organisation vide : page vide, jamais les comptes de sa propre
		// organisation d'appartenance.
		Organization own = support.newOrganization();
		Organization empty = support.newOrganization();
		User actor = support.newUserInOrganization(own, null);
		assignmentRepository.save(new com.ong.se.identity.domain.UserRoleAssignment(actor,
				roleRepository.findByCode("ADMIN").orElseThrow(), empty, null, null, null, null, null, null));
		String token = login(actor.getEmail());

		String body = mockMvc.perform(get(USERS_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		assertEquals(0, parse(body).read("$.data.page.totalElements", Integer.class));
		List<?> emails = parse(body).read("$.data.content[*].email", List.class);
		assertTrue(emails.isEmpty());
	}

	// ---------------------------------------------------------------------
	// Création (U-01, B-04)
	// ---------------------------------------------------------------------

	@Test
	void createReturnsTheTemporaryPasswordOnceAndAuditsWithoutSecret() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		String token = login(admin.getEmail());

		ResultActions result = mockMvc.perform(post(USERS_URL)
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"email\":\"nouveau@example.test\",\"firstName\":\"Nouveau\","
								+ "\"lastName\":\"Compte\",\"phone\":\"+33600000000\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").isNotEmpty())
				.andExpect(jsonPath("$.data.email").value("nouveau@example.test"))
				.andExpect(jsonPath("$.data.mustChangePassword").value(true))
				.andExpect(jsonPath("$.data.temporaryPassword").isNotEmpty());

		String body = result.andReturn().getResponse().getContentAsString();
		String id = parse(body).read("$.data.id", String.class);
		String temporaryPassword = parse(body).read("$.data.temporaryPassword", String.class);
		assertTrue(temporaryPassword.length() >= 12, "N-01 : mot de passe temporaire trop court");
		assertEquals("/api/v1/users/" + id, result.andReturn().getResponse().getHeader("Location"));

		flush();
		User created = userRepository.findById(UUID.fromString(id)).orElseThrow();
		assertTrue(created.isActive());
		assertTrue(created.isMustChangePassword());
		assertTrue(passwordEncoder.matches(temporaryPassword, created.getPasswordHash()));
		assertEquals(own.getId(), created.getOrganization().getId());

		// Aucun secret dans le journal (N-07, D-05).
		AuditEvent event = auditFor(UserAdministrationService.ACTION_USER_CREATED, id);
		assertEquals("SUCCESS", event.getOutcome());
		assertFalse(event.getAfterData().contains(temporaryPassword));
		assertFalse(event.getAfterData().toLowerCase().contains("password"));
	}

	@Test
	void createRejectsDuplicateEmailAndOutOfPerimeterOrganizations() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		String token = login(admin.getEmail());

		mockMvc.perform(post(USERS_URL).header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"email\":\"doublon@example.test\",\"firstName\":\"A\",\"lastName\":\"B\"}"))
				.andExpect(status().isCreated());
		mockMvc.perform(post(USERS_URL).header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"email\":\"doublon@example.test\",\"firstName\":\"A\",\"lastName\":\"B\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));

		Organization foreign = support.newOrganization();
		mockMvc.perform(post(USERS_URL).header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"email\":\"ailleurs@example.test\",\"firstName\":\"A\",\"lastName\":\"B\","
								+ "\"organizationId\":\"" + foreign.getId() + "\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void createValidatesItsFieldsAndRequiresTheCreatePermission() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		String token = login(admin.getEmail());

		mockMvc.perform(post(USERS_URL).header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"email\":\"sans-prenom@example.test\",\"firstName\":\" \",\"lastName\":\"B\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("firstName"));

		mockMvc.perform(post(USERS_URL).header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"email\":\"invalide\",\"firstName\":\"A\",\"lastName\":\"B\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("email"));

		String agentToken = login(support.newUserWithRole("AGENT").getEmail());
		mockMvc.perform(post(USERS_URL).header("Authorization", "Bearer " + agentToken)
						.contentType(JSON)
						.content("{\"email\":\"refuse@example.test\",\"firstName\":\"A\",\"lastName\":\"B\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
	}

	// ---------------------------------------------------------------------
	// Fiche et modification (U-02, B-08)
	// ---------------------------------------------------------------------

	@Test
	void detailExposesTheProfileWithoutAnySecret() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, "AGENT");
		String token = login(admin.getEmail());

		mockMvc.perform(get(USERS_URL + "/" + target.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value(target.getId().toString()))
				.andExpect(jsonPath("$.data.email").value(target.getEmail()))
				.andExpect(jsonPath("$.data.active").value(true))
				.andExpect(jsonPath("$.data.version").isNotEmpty())
				.andExpect(jsonPath("$.data.roles").isArray())
				.andExpect(jsonPath("$.data.roles[0].roleCode").value("AGENT"))
				.andExpect(jsonPath("$.data.permissions").isArray())
				.andExpect(jsonPath("$.data.passwordHash").doesNotExist())
				.andExpect(jsonPath("$.data.temporaryPassword").doesNotExist())
				.andExpect(jsonPath("$.data.password").doesNotExist());
	}

	@Test
	void detailOutsideThePerimeterIsA404IdenticalToAnUnknownId() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		Organization foreign = support.newOrganization();
		User outOfPerimeter = support.newUserInOrganization(foreign, "AGENT");
		String token = login(admin.getEmail());

		String forbidden = mockMvc.perform(get(USERS_URL + "/" + outOfPerimeter.getId())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andReturn().getResponse().getContentAsString();
		String unknown = mockMvc.perform(get(USERS_URL + "/" + UUID.randomUUID())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andReturn().getResponse().getContentAsString();

		assertEquals(parse(unknown).read("$.detail", String.class), parse(forbidden).read("$.detail", String.class));
		assertEquals(parse(unknown).read("$.title", String.class), parse(forbidden).read("$.title", String.class));
	}

	@Test
	void patchUpdatesOnlyTheProvidedProfileFields() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, "AGENT");
		String token = login(admin.getEmail());

		mockMvc.perform(patch(USERS_URL + "/" + target.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"firstName\":\"Modifié\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.firstName").value("Modifié"))
				.andExpect(jsonPath("$.data.lastName").value("Nom"))
				.andExpect(jsonPath("$.data.email").value(target.getEmail()))
				.andExpect(jsonPath("$.data.active").value(true));

		flush();
		User reloaded = userRepository.findById(target.getId()).orElseThrow();
		assertEquals("Modifié", reloaded.getFirstName());
		AuditEvent event = auditFor(UserAdministrationService.ACTION_USER_UPDATED, target.getId().toString());
		assertEquals("{\"fields\":[\"firstName\"]}", event.getAfterData());
	}

	@Test
	void patchRefusesTheStatusUnknownAndEmptyPayloads() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, "AGENT");
		String token = login(admin.getEmail());

		// B-08 : le statut se modifie uniquement par activate/deactivate.
		mockMvc.perform(patch(USERS_URL + "/" + target.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"active\":false}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("active"));

		// Champ inconnu : refus (contrat strict).
		mockMvc.perform(patch(USERS_URL + "/" + target.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"passwordHash\":\"volé\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").isNotEmpty());

		// Aucun champ : refus.
		mockMvc.perform(patch(USERS_URL + "/" + target.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

		flush();
		assertTrue(userRepository.findById(target.getId()).orElseThrow().isActive());
	}

	@Test
	void patchHonoursIfMatchAndRejectsDuplicateEmail() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, "AGENT");
		User other = support.newUserInOrganization(own, null);
		String token = login(admin.getEmail());

		String detail = mockMvc.perform(get(USERS_URL + "/" + target.getId())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		long version = parse(detail).read("$.data.version", Long.class);

		// Version obsolète : 409.
		mockMvc.perform(patch(USERS_URL + "/" + target.getId())
						.header("Authorization", "Bearer " + token)
						.header("If-Match", String.valueOf(version + 1))
						.contentType(JSON)
						.content("{\"firstName\":\"Concurrent\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));

		// Version courante : 200.
		mockMvc.perform(patch(USERS_URL + "/" + target.getId())
						.header("Authorization", "Bearer " + token)
						.header("If-Match", String.valueOf(version))
						.contentType(JSON)
						.content("{\"firstName\":\"Séquence\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.firstName").value("Séquence"));

		// Email déjà pris : 409.
		mockMvc.perform(patch(USERS_URL + "/" + target.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(JSON)
						.content("{\"email\":\"" + other.getEmail() + "\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));
	}

	@Test
	void updateRequiresTheUpdatePermission() throws Exception {
		Organization own = support.newOrganization();
		User target = support.newUserInOrganization(own, "AGENT");
		String agentToken = login(support.newUserInOrganization(own, "AGENT").getEmail());

		mockMvc.perform(patch(USERS_URL + "/" + target.getId())
						.header("Authorization", "Bearer " + agentToken)
						.contentType(JSON)
						.content("{\"firstName\":\"Refusé\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
	}

	// ---------------------------------------------------------------------
	// Cycle de vie (U-03)
	// ---------------------------------------------------------------------

	@Test
	void deactivateRevokesSessionsAndActivateRestoresAccessIdempotently() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, "AGENT");
		String adminToken = login(admin.getEmail());
		login(target.getEmail());
		long authzBefore = target.getAuthzVersion();

		// Désactivation : compte inactif, sessions et refresh tokens révoqués.
		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/deactivate")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.active").value(false));

		flush();
		User deactivated = userRepository.findById(target.getId()).orElseThrow();
		assertFalse(deactivated.isActive());
		assertEquals(authzBefore + 1, deactivated.getAuthzVersion());
		Integer revokedSessions = jdbcTemplate.queryForObject(
				"select count(*) from auth_sessions where user_id = ? and revoked_at is not null", Integer.class,
				target.getId());
		assertEquals(1, revokedSessions);
		Integer revokedTokens = jdbcTemplate.queryForObject(
				"select count(*) from refresh_tokens where user_id = ? and revoked_at is not null", Integer.class,
				target.getId());
		assertEquals(1, revokedTokens);
		AuditEvent deactivation = auditFor(UserAdministrationService.ACTION_USER_DEACTIVATED,
				target.getId().toString());
		assertEquals("SUCCESS", deactivation.getOutcome());

		// Le compte désactivé ne peut plus se connecter.
		mockMvc.perform(post(LOGIN_URL).contentType(JSON)
						.content("{\"email\":\"" + target.getEmail() + "\",\"password\":\"" + AuthTestSupport.PASSWORD
								+ "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

		// Activation idempotente.
		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/activate")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.active").value(true));
		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/activate")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.active").value(true));

		flush();
		assertEquals(2, auditForAll(UserAdministrationService.ACTION_USER_ACTIVATED, target.getId().toString())
				.size());
	}

	@Test
	void unlockClearsTheLockCounterAndIsIdempotent() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		User target = support.newUserInOrganization(own, "AGENT");
		target.setLockedUntil(Instant.now().plus(1, ChronoUnit.HOURS));
		target.setFailedLoginAttempts(7);
		userRepository.save(target);
		String token = login(admin.getEmail());

		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/unlock")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.lockedUntil").value(org.hamcrest.Matchers.nullValue()))
				.andExpect(jsonPath("$.data.failedLoginAttempts").value(0));

		flush();
		User unlocked = userRepository.findById(target.getId()).orElseThrow();
		assertEquals(null, unlocked.getLockedUntil());
		assertEquals(0, unlocked.getFailedLoginAttempts());

		// Idempotent : un second appel reste 200 et reste journalisé.
		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/unlock")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		flush();
		assertEquals(2, auditForAll(UserAdministrationService.ACTION_USER_UNLOCKED, target.getId().toString()).size());
	}

	@Test
	void lifecycleCommandsRequireTheirOwnPermissions() throws Exception {
		Organization own = support.newOrganization();
		User target = support.newUserInOrganization(own, "AGENT");
		String agentToken = login(support.newUserInOrganization(own, "AGENT").getEmail());

		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/activate")
						.header("Authorization", "Bearer " + agentToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/deactivate")
						.header("Authorization", "Bearer " + agentToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post(USERS_URL + "/" + target.getId() + "/unlock")
						.header("Authorization", "Bearer " + agentToken))
				.andExpect(status().isForbidden());
	}

	// ---------------------------------------------------------------------
	// Helpers
	// ---------------------------------------------------------------------

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL)
						.contentType(JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		flush();
		return parse(body).read("$.data.accessToken", String.class);
	}

	private AuditEvent auditFor(String action, String entityId) {
		List<AuditEvent> events = auditForAll(action, entityId);
		assertEquals(1, events.size(), "un seul événement " + action + " attendu pour " + entityId);
		return events.get(0);
	}

	private List<AuditEvent> auditForAll(String action, String entityId) {
		return auditEventRepository.findByAction(action).stream()
				.filter(event -> entityId.equals(event.getEntityId()))
				.toList();
	}

	/** Force le flush Hibernate avant toute assertion JDBC brute. */
	private void flush() {
		entityManager.flush();
	}
}
