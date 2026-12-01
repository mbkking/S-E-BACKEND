package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.identity.application.AuthService;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

/**
 * E7 — Consultation du journal d'audit : {@code GET /api/v1/audit} et
 * {@code GET /api/v1/audit/{eventId}} (D-04, ADR-0007 et ADR-0014). RBAC
 * {@code audit:read}, pagination, filtres, 404 et anti-fuite.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuditIntegrationTest extends PostgresIntegrationTest {

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final String AUDIT_URL = "/api/v1/audit";

	private static final String JSON = "application/json";

	@Autowired
	private MockMvc mockMvc;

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

	@Test
	void auditListRequiresAuthentication() throws Exception {
		mockMvc.perform(get(AUDIT_URL))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	void auditListRequiresTheAuditReadPermission() throws Exception {
		User admin = support.newUserInOrganization(support.newOrganization(), "ADMIN");
		String adminToken = login(admin.getEmail());

		mockMvc.perform(get(AUDIT_URL).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk());

		String agentToken = login(support.newUserWithRole("AGENT").getEmail());
		mockMvc.perform(get(AUDIT_URL).header("Authorization", "Bearer " + agentToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
	}

	@Test
	void auditListReturnsFilteredEvents() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		String adminToken = login(admin.getEmail());

		// Échec de connexion : un second événement, pour croiser les filtres.
		User agent = support.newUserWithRole("AGENT");
		mockMvc.perform(post(LOGIN_URL)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + agent.getEmail() + "\",\"password\":\"MotDePasse-Wrong-12345\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

		// Filtre action + outcome sur l'événement de connexion réussi de l'admin.
		String successBody = mockMvc.perform(get(AUDIT_URL)
				.param("action", AuthService.ACTION_LOGIN_SUCCESS)
				.param("outcome", "SUCCESS")
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.page.totalElements").value(1))
				.andExpect(jsonPath("$.data.content.length()").value(1))
				.andExpect(jsonPath("$.data.content[0].action").value(AuthService.ACTION_LOGIN_SUCCESS))
				.andExpect(jsonPath("$.data.content[0].outcome").value("SUCCESS"))
				.andExpect(jsonPath("$.data.content[0].actorId").value(admin.getId().toString()))
				.andReturn().getResponse().getContentAsString();
		parse(successBody).read("$.data.content[0].id", UUID.class);

		// Filtre outcome = FAILURE : l'échec de connexion de l'agent.
		String failureBody = mockMvc.perform(get(AUDIT_URL)
				.param("outcome", "FAILURE")
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.page.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].action").value(AuthService.ACTION_LOGIN_FAILED))
				.andExpect(jsonPath("$.data.content[0].outcome").value("FAILURE"))
				.andExpect(jsonPath("$.data.content[0].actorId").value(agent.getId().toString()))
				.andReturn().getResponse().getContentAsString();
		parse(failureBody).read("$.data.content[0].id", String.class);
	}

	@Test
	void auditListRejectsAnUnknownSortParameter() throws Exception {
		String token = login(support.newUserInOrganization(support.newOrganization(), "ADMIN").getEmail());

		mockMvc.perform(get(AUDIT_URL).param("sort", "hackerField")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("sort"));
	}

	@Test
	void auditDetailReturnsTheRequestedEvent() throws Exception {
		Organization own = support.newOrganization();
		User admin = support.newUserInOrganization(own, "ADMIN");
		String adminToken = login(admin.getEmail());

		String listBody = mockMvc.perform(get(AUDIT_URL)
				.param("action", AuthService.ACTION_LOGIN_SUCCESS)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		UUID eventId = UUID.fromString(parse(listBody).read("$.data.content[0].id", String.class));

		mockMvc.perform(get(AUDIT_URL + "/" + eventId).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value(eventId.toString()))
				.andExpect(jsonPath("$.data.action").value(AuthService.ACTION_LOGIN_SUCCESS))
				.andExpect(jsonPath("$.data.outcome").value("SUCCESS"))
				.andExpect(jsonPath("$.data.actorId").value(admin.getId().toString()))
				.andExpect(jsonPath("$.data.entityType").value("AUTH_SESSION"))
				.andExpect(jsonPath("$.data.beforeData").doesNotExist())
				.andExpect(jsonPath("$.data.afterData").doesNotExist());
	}

	@Test
	void auditDetailUnknownEventIsNotFound() throws Exception {
		String token = login(support.newUserInOrganization(support.newOrganization(), "ADMIN").getEmail());

		mockMvc.perform(get(AUDIT_URL + "/" + UUID.randomUUID()).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void auditDetailRequiresTheAuditReadPermission() throws Exception {
		String agentToken = login(support.newUserWithRole("AGENT").getEmail());

		mockMvc.perform(get(AUDIT_URL + "/" + UUID.randomUUID()).header("Authorization", "Bearer " + agentToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return parse(body).read("$.data.accessToken", String.class);
	}
}
