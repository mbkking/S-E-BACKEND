package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.ong.se.identity.application.PasswordService;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

import jakarta.persistence.EntityManager;

/**
 * E4 — {@code POST /api/v1/auth/change-password} (A-06, N-01, N-03) : ancien
 * mot de passe exigé, politique de mot de passe, révocation de toutes les
 * sessions <em>sauf la courante</em>.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PasswordChangeIntegrationTest extends PostgresIntegrationTest {

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final String CHANGE_URL = "/api/v1/auth/change-password";

	private static final String REFRESH_URL = "/api/v1/auth/refresh";

	private static final String NEW_PASSWORD = "NouveauMotDePasse-456";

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
	void changeRevokesEveryOtherSessionAndKeepsTheCurrentOne() throws Exception {
		String email = support.newUser();
		String first = login(email);
		String second = login(email);

		// Simule un mot de passe temporaire (B-04) : le changement doit le lever.
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		User managed = userRepository.findById(userId).orElseThrow();
		managed.setMustChangePassword(true);
		userRepository.save(managed);
		flush();

		mockMvc.perform(post(CHANGE_URL)
						.header("Authorization", "Bearer " + parse(first).read("$.data.accessToken", String.class))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"" + AuthTestSupport.PASSWORD + "\",\"newPassword\":\""
								+ NEW_PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(jsonPath("$.data").doesNotExist())
				.andExpect(jsonPath("$.meta.requestId").isNotEmpty());

		flush();
		Integer revoked = jdbcTemplate.queryForObject(
				"select count(*) from auth_sessions where user_id = ? and revoked_at is not null", Integer.class,
				userId);
		assertEquals(1, revoked);
		Integer alive = jdbcTemplate.queryForObject(
				"select count(*) from auth_sessions where user_id = ? and revoked_at is null", Integer.class, userId);
		assertEquals(1, alive);

		User user = userRepository.findById(userId).orElseThrow();
		assertFalse(user.isMustChangePassword());
		assertNotNull(user.getPasswordChangedAt());

		// Session courante conservée : son refresh passe encore.
		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + parse(first).read("$.data.refreshToken", String.class)
								+ "\"}"))
				.andExpect(status().isOk());
		// L'autre session est révoquée.
		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + parse(second).read("$.data.refreshToken", String.class)
								+ "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));

		// Ancien mot de passe refusé, nouveau accepté.
		mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
		mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + NEW_PASSWORD + "\"}"))
				.andExpect(status().isOk());

		List<AuditEvent> events = auditEventRepository.findByAction(PasswordService.ACTION_CHANGE_SUCCESS);
		assertEquals(1, events.size());
		assertEquals("SUCCESS", events.get(0).getOutcome());
		assertNull(events.get(0).getAfterData());
	}

	@Test
	void wrongCurrentPasswordIsRejectedAndAudited() throws Exception {
		String email = support.newUser();
		String session = login(email);
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		String hashBefore = userRepository.findById(userId).orElseThrow().getPasswordHash();

		mockMvc.perform(post(CHANGE_URL)
						.header("Authorization", "Bearer " + parse(session).read("$.data.accessToken", String.class))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"mot-de-passe-faux\",\"newPassword\":\"" + NEW_PASSWORD
								+ "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.detail").value("Identifiants invalides."));

		flush();
		User user = userRepository.findById(userId).orElseThrow();
		assertEquals(hashBefore, user.getPasswordHash());
		assertNull(user.getPasswordChangedAt());

		// Rien n'a changé : la session d'origine fonctionne toujours.
		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + parse(session).read("$.data.refreshToken", String.class)
								+ "\"}"))
				.andExpect(status().isOk());

		List<AuditEvent> events = auditEventRepository.findByAction(PasswordService.ACTION_CHANGE_FAILED);
		assertEquals(1, events.size());
		assertEquals("INVALID_PASSWORD", events.get(0).getReason());
	}

	@Test
	void weakNewPasswordReturnsAFieldErrorAndChangesNothing() throws Exception {
		String email = support.newUser();
		String session = login(email);

		mockMvc.perform(post(CHANGE_URL)
						.header("Authorization", "Bearer " + parse(session).read("$.data.accessToken", String.class))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"" + AuthTestSupport.PASSWORD
								+ "\",\"newPassword\":\"court\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("newPassword"))
				.andExpect(jsonPath("$.fieldErrors[0].code").value("PASSWORD_TOO_SHORT"))
				.andExpect(jsonPath("$.fieldErrors[0].message").isNotEmpty());

		flush();
		// Le jeton de la session n'a pas été touché.
		mockMvc.perform(post(REFRESH_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + parse(session).read("$.data.refreshToken", String.class)
								+ "\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void changeWithoutTokenIsUnauthenticated() throws Exception {
		mockMvc.perform(post(CHANGE_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"n importe\",\"newPassword\":\"" + NEW_PASSWORD + "\"}"))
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
