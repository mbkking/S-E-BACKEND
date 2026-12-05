// Tests d'integration des arbitrages de finalisation du Module 0 (2026-12-05).
package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserMfaRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Module0ArbitrationsIntegrationTest extends PostgresIntegrationTest {

	private static final String LOGIN_URL = "/api/v1/auth/login";
	private static final String BENEFICIARIES = "/api/v1/beneficiaries";
	private static final String PROJECTS = "/api/v1/projects";
	private static final String PROJECT_METADATA = "/api/v1/projects/metadata";
	private static final String AUDIT = "/api/v1/audit";
	private static final String DELEGATIONS = "/api/v1/delegations/mine";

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
	private UserMfaRepository userMfaRepository;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private AuthTestSupport support;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
	}

	@Test
	void adminKeepsOnlyProjectMetadataAndNoBusinessProjectAccess() throws Exception {
		String adminToken = login(support.newUserWithRole("ADMIN").getEmail());

		mockMvc.perform(get(PROJECT_METADATA).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").isArray());

		mockMvc.perform(get(PROJECTS).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

		mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"PRJ-ADM\",\"name\":\"Interdit\",\"donorId\":\"" + UUID.randomUUID()
								+ "\",\"currency\":\"XOF\",\"startDate\":\"2027-01-01\",\"endDate\":\"2027-12-31\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
	}

	@Test
	void bailHasReferenceAccessButNoProjectAccess() throws Exception {
		String bailToken = login(support.newUserWithRole("BAIL").getEmail());

		mockMvc.perform(get(PROJECTS).header("Authorization", "Bearer " + bailToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get(PROJECT_METADATA).header("Authorization", "Bearer " + bailToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void beneficiaryNominativeDataIsMaskedWithoutNominativePermission() throws Exception {
		Organization org = support.newOrganization();
		String operationalToken = login(support.newOperationalUserInOrganization(org).getEmail());

		String created = mockMvc.perform(post(BENEFICIARIES)
						.header("Authorization", "Bearer " + operationalToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"fullName\":\"Personne Reelle\",\"gender\":\"F\",\"phone\":\"+22600000000\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String beneficiaryId = parse(created).read("$.data.id", String.class);

		// L'utilisateur operationnel detient beneficiary:read_nominative.
		mockMvc.perform(get(BENEFICIARIES + "/" + beneficiaryId)
						.header("Authorization", "Bearer " + operationalToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.fullName").value("Personne Reelle"));

		// DIR lit sans read_nominative : le backend masque les champs nominatifs.
		String directorToken = login(support.newUserInOrganization(org, "DIR").getEmail());

		mockMvc.perform(get(BENEFICIARIES + "/" + beneficiaryId).header("Authorization", "Bearer " + directorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.fullName").value("***"));

		mockMvc.perform(get(BENEFICIARIES).header("Authorization", "Bearer " + directorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].fullName").value("***"));
	}

	@Test
	void mustChangePasswordBlocksBusinessEndpointsUntilPasswordIsChanged() throws Exception {
		Organization org = support.newOrganization();
		User user = support.newOperationalUserInOrganization(org);
		user.setMustChangePassword(true);
		userRepository.save(user);

		String token = login(user.getEmail());

		mockMvc.perform(get(BENEFICIARIES).header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

		mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.mustChangePassword").value(true));

		mockMvc.perform(post("/api/v1/auth/change-password").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"" + AuthTestSupport.PASSWORD
								+ "\",\"newPassword\":\"NouveauMotDePasse456\"}"))
				.andExpect(status().isOk());

		mockMvc.perform(get(BENEFICIARIES).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		User refreshed = userRepository.findByEmail(user.getEmail()).orElseThrow();
		assertFalse(refreshed.isMustChangePassword());
		assertNotNull(refreshed.getPasswordChangedAt());
	}

	@Test
	void directorAuditIsScopedToOwnOrganizationWhileAdminSeesAll() throws Exception {
		Organization orgA = support.newOrganization();
		Organization orgB = support.newOrganization();
		User foreignUser = support.newUserInOrganization(orgB, "AGENT");
		String foreignToken = login(foreignUser.getEmail());
		UUID foreignAuditId = latestAuditEventIdForActor(foreignUser.getId());

		String directorToken = login(support.newUserInOrganization(orgA, "DIR").getEmail());
		mockMvc.perform(get(AUDIT).param("actorId", foreignUser.getId().toString())
						.header("Authorization", "Bearer " + directorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content").isEmpty());

		mockMvc.perform(get(AUDIT + "/" + foreignAuditId).header("Authorization", "Bearer " + directorToken))
				.andExpect(status().isNotFound());

		String adminToken = login(support.newUserWithRole("ADMIN").getEmail());
		mockMvc.perform(get(AUDIT).param("actorId", foreignUser.getId().toString())
						.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].actorId").value(foreignUser.getId().toString()));

		mockMvc.perform(get(AUDIT + "/" + foreignAuditId).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk());
	}

	@Test
	void auditEventsCannotBeUpdated() throws Exception {
		login(support.newUserWithRole("AGENT").getEmail());
		UUID eventId = latestAuditEventId();

		assertThrows(DataAccessException.class,
				() -> jdbcTemplate.update("update audit_events set reason = 'tamper' where id = ?", eventId));
	}

	@Test
	void auditEventsCannotBeDeleted() throws Exception {
		login(support.newUserWithRole("AGENT").getEmail());
		UUID eventId = latestAuditEventId();

		assertThrows(DataAccessException.class,
				() -> jdbcTemplate.update("delete from audit_events where id = ?", eventId));
	}

	@Test
	void delegationsAreExplicitlyDisabledInModule0() throws Exception {
		String token = login(support.newOperationalUser().getEmail());

		mockMvc.perform(get(DELEGATIONS).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotImplemented())
				.andExpect(jsonPath("$.code").value("NOT_IMPLEMENTED"));
	}

	@Test
	void totpSecretIsEncryptedAndRecoveryCodeIsSingleUse() throws Exception {
		User user = support.newOperationalUser();
		String token = login(user.getEmail());

		String enroll = mockMvc.perform(post("/api/v1/auth/mfa/enroll").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.recoveryCodes.length()").value(8))
				.andReturn().getResponse().getContentAsString();
		String secret = parse(enroll).read("$.data.secret", String.class);
		String recoveryCode = parse(enroll).read("$.data.recoveryCodes[0]", String.class);

		String storedSecret = userMfaRepository.findByUserId(user.getId()).orElseThrow().getSecret();
		assertTrue(storedSecret.startsWith("enc:v1:"), "la graine TOTP doit etre chiffree en base");

		mockMvc.perform(post("/api/v1/auth/mfa/verify").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"" + totpCode(secret) + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.enabled").value(true));

		mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON)
						.content(loginBody(user.getEmail(), recoveryCode)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.accessToken").isNotEmpty());

		mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON)
						.content(loginBody(user.getEmail(), recoveryCode)))
				.andExpect(status().isUnauthorized());
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON)
						.content(loginBody(email, null)))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return parse(body).read("$.data.accessToken", String.class);
	}

	private static String loginBody(String email, String mfaCode) {
		if (mfaCode == null) {
			return "{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}";
		}
		return "{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\",\"mfaCode\":\""
				+ mfaCode + "\"}";
	}

	private UUID latestAuditEventId() {
		entityManager.flush();
		return jdbcTemplate.queryForObject(
				"select id from audit_events order by occurred_at desc limit 1", UUID.class);
	}

	private UUID latestAuditEventIdForActor(UUID actorId) {
		entityManager.flush();
		return jdbcTemplate.queryForObject(
				"select id from audit_events where actor_id = ? order by occurred_at desc limit 1",
				UUID.class, actorId);
	}

	private static String totpCode(String secret) {
		long step = Instant.now().getEpochSecond() / 30L;
		try {
			byte[] key = base32Decode(secret);
			byte[] data = java.nio.ByteBuffer.allocate(8).putLong(step).array();
			javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA1");
			mac.init(new javax.crypto.spec.SecretKeySpec(key, "HmacSHA1"));
			byte[] hash = mac.doFinal(data);
			int offset = hash[hash.length - 1] & 0x0f;
			int binary = ((hash[offset] & 0x7f) << 24) | ((hash[offset + 1] & 0xff) << 16)
					| ((hash[offset + 2] & 0xff) << 8) | (hash[offset + 3] & 0xff);
			return String.format("%06d", binary % 1_000_000);
		}
		catch (Exception ex) {
			throw new RuntimeException(ex);
		}
	}

	private static byte[] base32Decode(String s) {
		String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
		String in = s.replace("=", "").toUpperCase();
		java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
		int buffer = 0;
		int bitsLeft = 0;
		for (int i = 0; i < in.length(); i++) {
			int val = alphabet.indexOf(in.charAt(i));
			if (val < 0) {
				continue;
			}
			buffer = (buffer << 5) | val;
			bitsLeft += 5;
			if (bitsLeft >= 8) {
				out.write((buffer >> (bitsLeft - 8)) & 0xff);
				bitsLeft -= 8;
			}
		}
		return out.toByteArray();
	}
}
