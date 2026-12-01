package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.identity.application.PasswordService;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

import jakarta.persistence.EntityManager;

/**
 * E4 — {@code POST /auth/forgot-password} sans canal d'email (configuration par
 * défaut des tests) : 503 <strong>avant toute lecture de base</strong>, réponse
 * strictement identique pour un compte connu et un compte inconnu, aucun jeton
 * créé.
 */
@AutoConfigureMockMvc
@Transactional
class ForgotPasswordMailDisabledIntegrationTest extends PostgresIntegrationTest {

	private static final String FORGOT_URL = "/api/v1/auth/forgot-password";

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
	void knownAndUnknownAccountsGetTheExactSameResponse() throws Exception {
		String known = support.newUser();
		String unknown = AuthTestSupport.uniqueEmail();

		String knownBody = request(known);
		String unknownBody = request(unknown);

		assertEquals(parse(unknownBody).read("$.code", String.class),
				parse(knownBody).read("$.code", String.class));
		assertEquals(parse(unknownBody).read("$.detail", String.class),
				parse(knownBody).read("$.detail", String.class));
		assertEquals("SERVICE_UNAVAILABLE", parse(knownBody).read("$.code", String.class));
	}

	@Test
	void noTokenIsCreatedWithoutASendingChannel() throws Exception {
		String email = support.newUser();

		mockMvc.perform(post(FORGOT_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\"}"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"));

		flush();
		UUID userId = jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
		Integer tokens = jdbcTemplate.queryForObject(
				"select count(*) from password_reset_tokens where user_id = ?", Integer.class, userId);
		assertEquals(0, tokens);
		assertEquals(0, auditEventRepository.countByAction(PasswordService.ACTION_RESET_REQUESTED));
	}

	private String request(String email) throws Exception {
		return mockMvc.perform(post(FORGOT_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\"}"))
				.andExpect(status().isServiceUnavailable())
				.andReturn().getResponse().getContentAsString();
	}

	private void flush() {
		entityManager.flush();
	}
}
