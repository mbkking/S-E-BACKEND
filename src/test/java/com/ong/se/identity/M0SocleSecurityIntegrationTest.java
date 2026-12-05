// Tests d integration M0 : socle de securite (sessions, revocation, matrice de roles, B-09).
package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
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

import com.ong.se.common.security.JwtTokenService;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class M0SocleSecurityIntegrationTest extends PostgresIntegrationTest {

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final String ME_URL = "/api/v1/auth/me";

	private static final String SESSIONS_URL = "/api/v1/auth/sessions";

	private static final List<String> ROLES = List.of("ADMIN", "DIR", "COORD", "CP", "SE", "SUP", "AGENT", "FIN",
			"BAIL");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private JwtTokenService jwtTokenService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private OrganizationRepository organizationRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRoleAssignmentRepository assignmentRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private AuthTestSupport support;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
	}

	// --- M0-F1 : revocation immediate des access tokens -------------------------

	@Test
	void logoutMakesTheAccessTokenUnusableImmediately() throws Exception {
		String token = login(support.newUser());

		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + token)).andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	void revokeAllOwnSessionsMakesTheCallingTokenUnusable() throws Exception {
		String token = login(support.newUser());

		mockMvc.perform(post("/api/v1/auth/sessions/revoke-all").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.revokedSessions").value(1));

		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void expiredSessionIsRejectedEvenWithAValidJwt() throws Exception {
		var user = support.newUserWithRole("AGENT");
		String token = login(user.getEmail());

		var twoHoursAgo = java.sql.Timestamp.from(Instant.now().minusSeconds(7200));
		var oneHourAgo = java.sql.Timestamp.from(Instant.now().minusSeconds(3600));
		jdbcTemplate.update(
				"update auth_sessions set created_at = ?, last_seen_at = ?, expires_at = ? where user_id = ? and revoked_at is null",
				twoHoursAgo, oneHourAgo, oneHourAgo, user.getId());

		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void tokenCarryingTheSessionOfAnotherUserIsRejected() throws Exception {
		var userA = support.newUserWithRole("AGENT");
		var userB = support.newUserWithRole("AGENT");
		login(userB.getEmail());
		UUID sessionOfB = jdbcTemplate.queryForObject(
				"select id from auth_sessions where user_id = ? order by created_at desc limit 1", UUID.class,
				userB.getId());

		String forged = jwtTokenService.issueAccessToken(userA.getId(), sessionOfB, userA.getAuthzVersion());

		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + forged))
				.andExpect(status().isUnauthorized());
	}

	// --- M0-F2 : endpoints de gestion des sessions (A-12) ----------------------

	@Test
	void listOwnSessionsExposesActiveSessionsAndMarksTheCurrentOne() throws Exception {
		String email = support.newUser();
		String token = login(email);
		login(email);

		String body = mockMvc.perform(get(SESSIONS_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		List<String> ids = parse(body).read("$.data[*].id");
		List<Boolean> current = parse(body).read("$.data[*].current");
		assertEquals(2, ids.size());
		assertEquals(1, current.stream().filter(Boolean::booleanValue).count());
		assertFalse(body.contains("refreshToken"), "aucun jeton de rafraichissement ne doit etre expose");
		assertFalse(body.contains("tokenHash"), "aucun hash de jeton ne doit etre expose");
	}

	@Test
	void revokeOthersKeepsOnlyTheCallingSession() throws Exception {
		String email = support.newUser();
		String firstToken = login(email);
		String secondToken = login(email);

		mockMvc.perform(post("/api/v1/auth/sessions/revoke-others").header("Authorization", "Bearer " + firstToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.revokedSessions").value(1));

		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + secondToken))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + firstToken))
				.andExpect(status().isOk());
	}

	@Test
	void revokingOneOwnedSessionIsIdempotentAndTargeted() throws Exception {
		var user = support.newUserWithRole("AGENT");
		String firstToken = login(user.getEmail());
		String secondToken = login(user.getEmail());

		String body = mockMvc.perform(get(SESSIONS_URL).header("Authorization", "Bearer " + firstToken))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		@SuppressWarnings("unchecked")
		List<java.util.Map<String, Object>> sessions = parse(body).read("$.data", List.class);
		String currentSessionId = sessions.stream()
				.filter(session -> Boolean.TRUE.equals(session.get("current")))
				.map(session -> (String) session.get("id"))
				.findFirst()
				.orElseThrow();
		String otherSessionId = sessions.stream()
				.map(session -> (String) session.get("id"))
				.filter(id -> !id.equals(currentSessionId))
				.findFirst()
				.orElseThrow();

		mockMvc.perform(delete(SESSIONS_URL + "/" + otherSessionId)
						.header("Authorization", "Bearer " + firstToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.revoked").value(true));

		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + secondToken))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + firstToken))
				.andExpect(status().isOk());
	}

	@Test
	void revokingAForeignSessionIsANotFound() throws Exception {
		var owner = support.newUserWithRole("AGENT");
		var other = support.newUserWithRole("AGENT");
		String ownerToken = login(owner.getEmail());
		String otherToken = login(other.getEmail());
		UUID otherSession = singleSessionOf(other.getId());

		mockMvc.perform(delete(SESSIONS_URL + "/" + otherSession).header("Authorization", "Bearer " + ownerToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));

		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + otherToken))
				.andExpect(status().isOk());
	}

	// --- M0-F3 : B-09, l'ADMIN technique ne lit pas les donnees sensibles ------

	@Test
	void adminCanWriteButCannotReadNominativeBeneficiaryData() throws Exception {
		String adminToken = login(support.newUserWithRole("ADMIN").getEmail());

		String created = mockMvc.perform(post("/api/v1/beneficiaries")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"fullName\":\"Personne Sensible\",\"gender\":\"F\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String beneficiaryId = parse(created).read("$.data.id", String.class);

		mockMvc.perform(get("/api/v1/beneficiaries/" + beneficiaryId)
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

		mockMvc.perform(get("/api/v1/beneficiaries").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminCanWriteButCannotReadDocumentContent() throws Exception {
		String adminToken = login(support.newUserWithRole("ADMIN").getEmail());

		String created = mockMvc.perform(post("/api/v1/documents")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Document interne\",\"category\":\"PV\",\"confidentiality\":\"PROJECT\",\"fileName\":\"doc.txt\",\"contentType\":\"text/plain\",\"sizeBytes\":10}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String documentId = parse(created).read("$.data.id", String.class);

		mockMvc.perform(get("/api/v1/documents/" + documentId).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

		mockMvc.perform(get("/api/v1/documents").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isForbidden());
	}

	// --- M0-F5 : matrice des neuf roles ----------------------------------------

	@Test
	void theNineRolesAreAuthorizedOnTheirOwnProfileAndSessionsAndDeniedAdministration() throws Exception {
		for (String role : ROLES) {
			String email = support.newUserWithRole(role).getEmail();
			String token = login(email);

			mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + token))
					.andExpect(status().isOk());
			mockMvc.perform(get(SESSIONS_URL).header("Authorization", "Bearer " + token))
					.andExpect(status().isOk());

			if ("ADMIN".equals(role)) {
				mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + token))
						.andExpect(status().isOk());
			}
			else {
				mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + token))
						.andExpect(status().isForbidden())
						.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
			}
		}
	}

	@Test
	void disabledAccountLosesAccessImmediately() throws Exception {
		var organization = support.newOrganization();
		var target = support.newUserInOrganization(organization, "AGENT");
		String targetToken = login(target.getEmail());
		String adminToken = login(support.newUserInOrganization(organization, "ADMIN").getEmail());

		mockMvc.perform(post("/api/v1/users/" + target.getId() + "/deactivate")
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk());

		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + targetToken))
				.andExpect(status().isUnauthorized());
	}

	private UUID singleSessionOf(UUID userId) {
		return jdbcTemplate.queryForObject(
				"select id from auth_sessions where user_id = ? and revoked_at is null", UUID.class, userId);
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		entityManager.flush();
		return parse(body).read("$.data.accessToken", String.class);
	}
}
