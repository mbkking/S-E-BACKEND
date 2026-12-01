package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

/**
 * E6 — catalogue des permissions (U-08, B-07) : 23 permissions seedées par V12,
 * regroupées par ressource et triées par code. Lecture seule.
 */
@AutoConfigureMockMvc
@Transactional
class PermissionCatalogIntegrationTest extends PostgresIntegrationTest {

	private static final String PERMISSIONS_URL = "/api/v1/permissions";

	private static final String LOGIN_URL = "/api/v1/auth/login";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private OrganizationRepository organizationRepository;

	@Autowired
	private UserRepository userRepository;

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
	void catalogGroupsTheSeededPermissionsByResource() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());

		String body = mockMvc.perform(get(PERMISSIONS_URL).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").isArray())
				.andExpect(jsonPath("$.data.length()").value(10))
				.andExpect(jsonPath("$.data[0].resource").value("audit"))
				.andExpect(jsonPath("$.data[0].permissions.length()").value(1))
				.andExpect(jsonPath("$.data[0].permissions[0].code").value("audit:read"))
				.andExpect(jsonPath("$.data[1].resource").value("mfa"))
				.andExpect(jsonPath("$.data[1].permissions.length()").value(1))
				.andExpect(jsonPath("$.data[1].permissions[0].code").value("mfa:manage_own"))
				.andExpect(jsonPath("$.data[9].resource").value("user"))
				.andExpect(jsonPath("$.data[9].permissions.length()").value(8))
				.andReturn().getResponse().getContentAsString();

		// Toutes les permissions du socle sont exposées, sans droit métier inventé.
		assertTrue(parse(body).read("$.data[9].permissions[*].code", List.class).contains("user:read"));
		assertTrue(parse(body).read("$.data[9].permissions[*].code", List.class).contains("user:create"));
		assertTrue(parse(body).read("$.data[9].permissions[*].code", List.class).contains("user:assign_role"));
		assertTrue(parse(body).read("$.data[9].permissions[*].code", List.class).contains("user:revoke_role"));
		assertEquals(8, parse(body).read("$.data[9].permissions.length()", Integer.class),
				"le groupe user doit porter les 8 droits user:* (B-07)");
	}

	@Test
	void catalogRequiresThePermissionReadAuthority() throws Exception {
		// Sans jeton : 401.
		mockMvc.perform(get(PERMISSIONS_URL))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

		// Avec un compte non administrateur : 403.
		String agentToken = login(support.newUserWithRole("AGENT").getEmail());
		mockMvc.perform(get(PERMISSIONS_URL).header("Authorization", "Bearer " + agentToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
	}

	// ---------------------------------------------------------------------
	// Helpers
	// ---------------------------------------------------------------------

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return parse(body).read("$.data.accessToken", String.class);
	}
}
