package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

/**
 * E3 — {@code POST /api/v1/auth/refresh} : rotation atomique du jeton opaque,
 * détection de réutilisation (N-05) et expiration.
 */
@AutoConfigureMockMvc
@Transactional
class AuthRefreshIntegrationTest extends PostgresIntegrationTest {

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final String REFRESH_URL = "/api/v1/auth/refresh";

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

	/** Force le flush Hibernate avant toute assertion JDBC brute. */
	private void flush() {
		entityManager.flush();
	}

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
	}

	@Test
	void refreshRotatesTheOpaqueTokenAtomically() throws Exception {
		String email = support.newUser();
		String refreshToken = login(email);
		String replacement = performRefresh(refreshToken, 200);

		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		List<UUID> tokenIds = jdbcTemplate.queryForList(
				"select id from refresh_tokens where user_id = ? order by created_at", UUID.class, userId);
		assertEquals(2, tokenIds.size());

		Integer used = jdbcTemplate.queryForObject(
				"select count(*) from refresh_tokens where user_id = ? and used_at is not null", Integer.class, userId);
		assertEquals(1, used);

		UUID replacementId = jdbcTemplate.queryForObject(
				"select id from refresh_tokens where user_id = ? and used_at is null", UUID.class, userId);
		UUID replacedBy = jdbcTemplate.queryForObject(
				"select replaced_by_id from refresh_tokens where used_at is not null and user_id = ?",
				UUID.class, userId);
		assertEquals(replacementId, replacedBy);

		// Le nouveau jeton est utilisable ; l'ancien ne l'est plus.
		assertNotNull(replacement);
		performRefresh(refreshToken, 401);

		List<AuditEvent> events = auditEventRepository.findByAction(AuthService.ACTION_REFRESH_ROTATED);
		assertEquals(1, events.size());
	}

	@Test
	void reusingAUsedTokenRevokesTheWholeFamilyAndSession() throws Exception {
		String email = support.newUser();
		String first = login(email);
		String replacement = performRefresh(first, 200);

		// Réutilisation du jeton initial : détectée, famille entière révoquée.
		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + first + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));

		flush();
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		Integer revoked = jdbcTemplate.queryForObject(
				"select count(*) from refresh_tokens where user_id = ? and revoked_at is not null",
				Integer.class, userId);
		Integer total = jdbcTemplate.queryForObject(
				"select count(*) from refresh_tokens where user_id = ?", Integer.class, userId);
		assertEquals(total, revoked);

		Integer revokedSessions = jdbcTemplate.queryForObject(
				"select count(*) from auth_sessions where user_id = ? and revoked_at is not null",
				Integer.class, userId);
		assertEquals(1, revokedSessions);

		List<AuditEvent> events = auditEventRepository.findByAction(AuthService.ACTION_REFRESH_REUSE_DETECTED);
		assertEquals(1, events.size());
		assertEquals("REUSE_DETECTED", events.get(0).getReason());

		// La session étant révoquée, le jeton de remplacement est aussi refusé.
		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + replacement + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void expiredTokenIsRejected() throws Exception {
		String email = support.newUser();
		String token = login(email);
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		// V7 impose expires_at > created_at : on décale aussi la création.
		jdbcTemplate.update(
				"update refresh_tokens set created_at = ?, expires_at = ? where user_id = ?",
				java.sql.Timestamp.from(Instant.now().minusSeconds(3600)),
				java.sql.Timestamp.from(Instant.now().minusSeconds(60)), userId);
		// L'UPDATE brut ne passe pas par Hibernate : on détache les entités cachées.
		entityManager.clear();

		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + token + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void unknownTokenIsRejectedWithoutLeakingDetails() throws Exception {
		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"jeton-inexistant\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"))
				.andExpect(jsonPath("$.detail").value("Jeton de rafraîchissement invalide ou expiré."));
	}

	@Test
	void revokedSessionRejectsFurtherRefresh() throws Exception {
		String email = support.newUser();
		String token = login(email);
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		jdbcTemplate.update("update auth_sessions set revoked_at = ? where user_id = ?",
				java.sql.Timestamp.from(Instant.now()), userId);
		// L'UPDATE brut ne passe pas par Hibernate : on détache les entités cachées.
		entityManager.clear();

		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + token + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void rateLimitReturns429ForRefresh() throws Exception {
		String email = support.newUser();
		String token = login(email);

		// 1re tentative : 200 (jeton consommé puis remplacé).
		performRefresh(token, 200);
		// Les 29 tentatives suivantes réutilisent l'ancien jeton : 401 (compteur 2..30).
		for (int i = 0; i < 29; i++) {
			mockMvc.perform(post(REFRESH_URL)
							.contentType(MediaType.APPLICATION_JSON)
							.content("{\"refreshToken\":\"" + token + "\"}"))
					.andExpect(status().isUnauthorized());
		}

		// 31e appel de la fenêtre : 429.
		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + token + "\"}"))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		String token = refreshTokenOf(body);
		assertNotNull(token);
		assertTrue(token.length() > 40);
		flush();
		return token;
	}

	private String performRefresh(String token, int expectedStatus) throws Exception {
		String body = mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + token + "\"}"))
				.andExpect(status().is(expectedStatus))
				.andReturn().getResponse().getContentAsString();
		flush();
		return expectedStatus == 200 ? refreshTokenOf(body) : null;
	}

	/** Lit un champ de la réponse sans confondre le JSON et le chemin JsonPath. */
	private static String refreshTokenOf(String body) {
		return parse(body).read("$.data.refreshToken", String.class);
	}
}
