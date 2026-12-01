package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.domain.AuditEvent;
import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.identity.application.PasswordService;
import com.ong.se.identity.application.TokenHasher;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.mail.PasswordResetMailer;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

import jakarta.persistence.EntityManager;

/**
 * E4 — {@code POST /auth/forgot-password} et {@code POST /auth/reset-password}
 * (A-04, A-05, N-01, N-02, N-03) : réponse neutre, jeton haché et livré hors
 * bande, usage unique, expiration, révocation des sessions, rate limiting.
 *
 * <p>Un faux transport email est enregistré en {@code @Primary} : il ne
 * conserve le jeton qu'en mémoire vivante, jamais dans un journal.</p>
 */
@SpringBootTest(properties = {
		"app.mail.enabled=true",
		"app.mail.host=smtp.test.local",
		"app.mail.reset-base-url=https://app.test/reinitialisation" })
@AutoConfigureMockMvc
@Transactional
class PasswordResetIntegrationTest extends PostgresIntegrationTest {

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final String FORGOT_URL = "/api/v1/auth/forgot-password";

	private static final String RESET_URL = "/api/v1/auth/reset-password";

	private static final String NEW_PASSWORD = "MotDePasseRecupere-789";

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

	@Autowired
	private TokenHasher tokenHasher;

	@Autowired
	private RecordingMailer mailer;

	private AuthTestSupport support;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
		mailer.reset();
	}

	@Test
	void forgotPasswordIsNeutralAndDeliversTheTokenOutOfBand() throws Exception {
		// Compte inconnu : même corps que pour un compte réel.
		String unknown = AuthTestSupport.uniqueEmail();
		mockMvc.perform(post(FORGOT_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + unknown + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").doesNotExist())
				.andExpect(jsonPath("$.meta.requestId").isNotEmpty());

		String email = support.newUser();
		mockMvc.perform(post(FORGOT_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").doesNotExist());

		flush();
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		Integer tokens = jdbcTemplate.queryForObject(
				"select count(*) from password_reset_tokens where user_id = ?", Integer.class, userId);
		assertEquals(1, tokens);

		String storedHash = jdbcTemplate.queryForObject(
				"select token_hash from password_reset_tokens where user_id = ?", String.class, userId);
		String rawToken = mailer.lastTokenFor(email);
		assertNotNull(rawToken);
		// Seule l'empreinte est persistée, jamais le jeton en clair.
		assertEquals(tokenHasher.sha256Hex(rawToken), storedHash);
		assertNull(mailer.lastTokenFor(unknown));

		List<AuditEvent> events = auditEventRepository.findByAction(PasswordService.ACTION_RESET_REQUESTED);
		assertEquals(2, events.size());
		assertTrue(events.stream().anyMatch(event -> "UNKNOWN_USER".equals(event.getReason())),
				"la demande sur compte inconnu doit être tracée sans acteur");
		assertTrue(events.stream().anyMatch(event -> "SUCCESS".equals(event.getOutcome())
				&& event.getReason() == null && userId.equals(event.getActorId())),
				"la demande sur compte connu doit être tracée avec son acteur");
		events.forEach(event -> assertNull(event.getAfterData()));
	}

	@Test
	void resetWithAValidTokenChangesThePasswordAndRevokesEverySession() throws Exception {
		String email = support.newUser();
		login(email);
		String rawToken = forgot(email);

		mockMvc.perform(post(RESET_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").doesNotExist());

		flush();
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		User user = userRepository.findById(userId).orElseThrow();
		assertFalse(user.isMustChangePassword());
		assertNotNull(user.getPasswordChangedAt());
		assertEquals(0, user.getFailedLoginAttempts());

		Integer revokedSessions = jdbcTemplate.queryForObject(
				"select count(*) from auth_sessions where user_id = ? and revoked_at is not null", Integer.class,
				userId);
		assertEquals(1, revokedSessions);
		Integer revokedTokens = jdbcTemplate.queryForObject(
				"select count(*) from refresh_tokens where user_id = ? and revoked_at is not null", Integer.class,
				userId);
		assertEquals(1, revokedTokens);

		// L'ancien mot de passe est refusé, le nouveau fonctionne.
		mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + NEW_PASSWORD + "\"}"))
				.andExpect(status().isOk());
		flush();

		List<AuditEvent> events = auditEventRepository.findByAction(PasswordService.ACTION_RESET_SUCCESS);
		assertEquals(1, events.size());
		assertEquals("SUCCESS", events.get(0).getOutcome());
		assertEquals("USER", events.get(0).getActorType());
	}

	@Test
	void aResetTokenCanOnlyBeUsedOnce() throws Exception {
		String email = support.newUser();
		String rawToken = forgot(email);

		mockMvc.perform(post(RESET_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}"))
				.andExpect(status().isOk());

		mockMvc.perform(post(RESET_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"AutreMotDePasse-999\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"))
				.andExpect(jsonPath("$.detail").value("Jeton de réinitialisation invalide ou expiré."));

		flush();
		List<AuditEvent> failures = auditEventRepository.findByAction(PasswordService.ACTION_RESET_FAILED);
		assertEquals(1, failures.size());
		assertEquals("TOKEN_USED", failures.get(0).getReason());
	}

	@Test
	void anExpiredResetTokenIsRejected() throws Exception {
		String email = support.newUser();
		String rawToken = forgot(email);
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);

		// V8 impose expires_at > created_at : on décale aussi la création.
		jdbcTemplate.update("update password_reset_tokens set created_at = ?, expires_at = ? where user_id = ?",
				java.sql.Timestamp.from(Instant.now().minusSeconds(3600)),
				java.sql.Timestamp.from(Instant.now().minusSeconds(60)), userId);
		entityManager.clear();

		mockMvc.perform(post(RESET_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));

		flush();
		List<AuditEvent> failures = auditEventRepository.findByAction(PasswordService.ACTION_RESET_FAILED);
		assertEquals(1, failures.size());
		assertEquals("TOKEN_EXPIRED", failures.get(0).getReason());
	}

	@Test
	void aWeakPasswordIsRejectedWithoutConsumingTheToken() throws Exception {
		String email = support.newUser();
		String rawToken = forgot(email);

		mockMvc.perform(post(RESET_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"court\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("newPassword"))
				.andExpect(jsonPath("$.fieldErrors[0].code").value("PASSWORD_TOO_SHORT"));

		// Le jeton reste utilisable : la politique est vérifiée avant l'engagement.
		mockMvc.perform(post(RESET_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void forgotPasswordIsRateLimitedPerIdentifier() throws Exception {
		String email = support.newUser();

		for (int i = 0; i < 5; i++) {
			mockMvc.perform(post(FORGOT_URL).contentType(MediaType.APPLICATION_JSON)
							.content("{\"email\":\"" + email + "\"}"))
					.andExpect(status().isOk());
		}

		mockMvc.perform(post(FORGOT_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\"}"))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
	}

	private String forgot(String email) throws Exception {
		mockMvc.perform(post(FORGOT_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\"}"))
				.andExpect(status().isOk());
		flush();
		String rawToken = mailer.lastTokenFor(email);
		assertNotNull(rawToken);
		return rawToken;
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON)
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

	/**
	 * Faux transport email : conserve le jeton en mémoire vivante uniquement,
	 * jamais dans un journal ni sur le disque.
	 */
	static class RecordingMailer implements PasswordResetMailer {

		private final Map<String, String> tokensByEmail = new ConcurrentHashMap<>();

		private final AtomicInteger sent = new AtomicInteger();

		@Override
		public boolean isSendable() {
			return true;
		}

		@Override
		public void sendResetLink(String toEmail, String rawToken) {
			tokensByEmail.put(toEmail, rawToken);
			sent.incrementAndGet();
		}

		String lastTokenFor(String email) {
			return tokensByEmail.get(email);
		}

		void reset() {
			tokensByEmail.clear();
			sent.set(0);
		}
	}

	@TestConfiguration
	static class MailConfiguration {

		@Bean
		@Primary
		RecordingMailer recordingMailer() {
			return new RecordingMailer();
		}
	}
}
