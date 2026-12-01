package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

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

import jakarta.persistence.EntityManager;

/**
 * E4 — {@code POST /api/v1/auth/logout} (A-03) : révocation de la session
 * courante et de ses refresh tokens, idempotence, refus sans jeton.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthLogoutIntegrationTest extends PostgresIntegrationTest {

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final String LOGOUT_URL = "/api/v1/auth/logout";

	private static final String REFRESH_URL = "/api/v1/auth/refresh";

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

	@Test
	void logoutRevokesTheCurrentSessionAndItsRefreshTokens() throws Exception {
		String email = support.newUser();
		String body = login(email);
		String accessToken = parse(body).read("$.data.accessToken", String.class);
		String refreshToken = parse(body).read("$.data.refreshToken", String.class);

		mockMvc.perform(post(LOGOUT_URL).header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(jsonPath("$.data").doesNotExist())
				.andExpect(jsonPath("$.meta.requestId").isNotEmpty());

		flush();
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		Integer revokedSessions = jdbcTemplate.queryForObject(
				"select count(*) from auth_sessions where user_id = ? and revoked_at is not null", Integer.class,
				userId);
		assertEquals(1, revokedSessions);
		Integer revokedTokens = jdbcTemplate.queryForObject(
				"select count(*) from refresh_tokens where user_id = ? and revoked_at is not null", Integer.class,
				userId);
		assertEquals(1, revokedTokens);

		// Le refresh token révoqué ne donne plus rien.
		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + refreshToken + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));

		List<AuditEvent> events = auditEventRepository.findByAction(AuthService.ACTION_LOGOUT);
		assertEquals(1, events.size());
		assertEquals("SUCCESS", events.get(0).getOutcome());
		assertNull(events.get(0).getReason());
		assertEquals("AUTH_SESSION", events.get(0).getEntityType());
		assertNotNull(events.get(0).getEntityId());
	}

	@Test
	void logoutIsIdempotent() throws Exception {
		String email = support.newUser();
		String accessToken = parse(login(email)).read("$.data.accessToken", String.class);

		mockMvc.perform(post(LOGOUT_URL).header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk());
		mockMvc.perform(post(LOGOUT_URL).header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.meta.requestId").isNotEmpty());

		flush();
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		Integer revokedSessions = jdbcTemplate.queryForObject(
				"select count(*) from auth_sessions where user_id = ? and revoked_at is not null", Integer.class,
				userId);
		assertEquals(1, revokedSessions);

		List<AuditEvent> events = auditEventRepository.findByAction(AuthService.ACTION_LOGOUT);
		assertEquals(2, events.size());
		assertEquals("ALREADY_REVOKED", events.get(1).getReason());
	}

	@Test
	void logoutWithoutTokenIsUnauthenticated() throws Exception {
		mockMvc.perform(post(LOGOUT_URL))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
				.andExpect(jsonPath("$.requestId").isNotEmpty());
	}

	@Test
	void logoutWithForgedTokenIsRejected() throws Exception {
		mockMvc.perform(post(LOGOUT_URL).header("Authorization", "Bearer pas-un-jwt"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		flush();
		return body;
	}

	/** Force le flush Hibernate avant toute assertion JDBC brute. */
	private void flush() {
		entityManager.flush();
	}
}
