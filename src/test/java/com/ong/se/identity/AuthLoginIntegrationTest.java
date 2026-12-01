package com.ong.se.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.domain.AuditEvent;
import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.identity.application.AuthService;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

/**
 * E3 — {@code POST /api/v1/auth/login} : émission de jetons, réponses neutres
 * (aucune fuite d'existence de compte), verrouillage temporaire après échecs
 * répétés, rate limiting et audit d'authentification.
 */
@SpringBootTest(properties = "app.auth.max-failed-attempts=3")
@AutoConfigureMockMvc
@Transactional
class AuthLoginIntegrationTest extends PostgresIntegrationTest {

	private static final String LOGIN_URL = "/api/v1/auth/login";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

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

	@Autowired
	private EntityManager entityManager;

	private AuthTestSupport support;

	/**
	 * Force le flush Hibernate. Les requêtes JDBC brutes ({@code jdbcTemplate})
	 * ne déclenchent pas le flush : sans cela, les INSERT de la requête MockMvc
	 * restent invisibles pour les assertions SQL.
	 */
	private void flush() {
		entityManager.flush();
	}

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
	}

	@Test
	void successfulLoginReturnsTokensAndOpensSession() throws Exception {
		String email = support.newUser();

		mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginJson(email, AuthTestSupport.PASSWORD, null)))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(jsonPath("$.data.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
				.andExpect(jsonPath("$.data.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.data.expiresIn").value(900))
				.andExpect(jsonPath("$.data.user.id").isNotEmpty())
				.andExpect(jsonPath("$.data.user.fullName").value("Prénom Nom"))
				.andExpect(jsonPath("$.data.user.roles[0]").value("AGENT"))
				.andExpect(jsonPath("$.meta.requestId").isNotEmpty())
				.andExpect(jsonPath("$.meta.timestamp").isNotEmpty());

		flush();
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		Integer sessions = jdbcTemplate.queryForObject(
				"select count(*) from auth_sessions where user_id = ? and revoked_at is null", Integer.class, userId);
		assertEquals(1, sessions);
		Integer tokens = jdbcTemplate.queryForObject(
				"select count(*) from refresh_tokens where user_id = ?", Integer.class, userId);
		assertEquals(1, tokens);

		User user = userRepository.findById(userId).orElseThrow();
		assertEquals(0, user.getFailedLoginAttempts());
		assertNull(user.getLockedUntil());
		assertNotNull(user.getLastLoginAt());

		List<AuditEvent> events = auditEventRepository.findByAction(AuthService.ACTION_LOGIN_SUCCESS);
		assertEquals(1, events.size());
		assertEquals("SUCCESS", events.get(0).getOutcome());
		assertNotNull(events.get(0).getRequestId());
	}

	@Test
	void wrongPasswordReturnsNeutralErrorAndCountsAttempt() throws Exception {
		String email = support.newUser();

		mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginJson(email, "mauvais-mot-de-passe", null)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.detail").value("Identifiants invalides."))
				.andExpect(jsonPath("$.requestId").isNotEmpty());

		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		User user = userRepository.findById(userId).orElseThrow();
		assertEquals(1, user.getFailedLoginAttempts());
		assertNull(user.getLockedUntil());

		List<AuditEvent> events = auditEventRepository.findByAction(AuthService.ACTION_LOGIN_FAILED);
		assertEquals(1, events.size());
		assertEquals("INVALID_PASSWORD", events.get(0).getReason());
		assertFalse(events.get(0).getAfterData() != null && events.get(0).getAfterData().contains("mauvais"));
	}

	@Test
	void unknownEmailIsIndistinguishableFromWrongPassword() throws Exception {
		String unknown = AuthTestSupport.uniqueEmail();

		mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginJson(unknown, "n'importe-lequel", null)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.detail").value("Identifiants invalides."));

		List<AuditEvent> events = auditEventRepository.findByAction(AuthService.ACTION_LOGIN_FAILED);
		assertEquals(1, events.size());
		assertEquals("UNKNOWN_USER", events.get(0).getReason());
		assertNull(events.get(0).getActorId());
	}

	@Test
	void inactiveAccountIsRejectedWithTheSameNeutralError() throws Exception {
		String email = support.newUser(false, true);

		mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginJson(email, AuthTestSupport.PASSWORD, null)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

		flush();
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		Integer attempts = jdbcTemplate.queryForObject(
				"select count(*) from login_attempts where user_id = ?", Integer.class, userId);
		assertEquals(1, attempts);
	}

	@Test
	void accountIsLockedAfterConfiguredFailures() throws Exception {
		String email = support.newUser();

		for (int i = 0; i < 3; i++) {
			mockMvc.perform(post(LOGIN_URL)
							.contentType(MediaType.APPLICATION_JSON)
							.content(loginJson(email, "mauvais", null)))
					.andExpect(status().isUnauthorized());
		}

		flush();
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		User user = userRepository.findById(userId).orElseThrow();
		assertEquals(3, user.getFailedLoginAttempts());
		assertNotNull(user.getLockedUntil());
		assertTrue(user.getLockedUntil().isAfter(Instant.now()));

		// Même le bon mot de passe est refusé tant que le verrou est actif.
		mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginJson(email, AuthTestSupport.PASSWORD, null)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
	}

	@Test
	void validationRejectsMissingFields() throws Exception {
		mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"\",\"password\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors").isArray());
	}

	@Test
	void rateLimitReturns429AfterTheConfiguredWindow() throws Exception {
		String email = support.newUser();

		// 10 tentatives autorisées par défaut dans la fenêtre de 5 minutes.
		for (int i = 0; i < 10; i++) {
			mockMvc.perform(post(LOGIN_URL)
							.contentType(MediaType.APPLICATION_JSON)
							.content(loginJson(email, "mauvais", null)))
					.andExpect(status().isUnauthorized());
		}

		mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginJson(email, "mauvais", null)))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
	}

	private static String loginJson(String email, String password, String deviceId) {
		String device = deviceId == null ? "null"
				: "{\"deviceId\":\"" + deviceId + "\",\"label\":\"Android terrain\"}";
		return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\",\"deviceInfo\":" + device + "}";
	}
}
