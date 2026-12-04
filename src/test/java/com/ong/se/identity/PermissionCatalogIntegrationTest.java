// Classe Java PermissionCatalogIntegrationTest du backend S&E.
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
				.andReturn().getResponse().getContentAsString();

		List<String> resources = parse(body).read("$.data[*].resource", List.class);
		assertTrue(resources.size() >= 10);
		assertTrue(resources.contains("audit"));
		assertTrue(resources.contains("mfa"));
		assertTrue(resources.contains("user"));

		List<String> codes = parse(body).read("$.data[*].permissions[*].code", List.class);
		assertTrue(codes.contains("audit:read"));
		assertTrue(codes.contains("mfa:manage_own"));
		assertTrue(codes.contains("user:read"));
		assertTrue(codes.contains("user:create"));
		assertTrue(codes.contains("user:assign_role"));
		assertTrue(codes.contains("user:revoke_role"));
	}

	@Test
	void catalogRequiresThePermissionReadAuthority() throws Exception {

		mockMvc.perform(get(PERMISSIONS_URL))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

		String agentToken = login(support.newUserWithRole("AGENT").getEmail());
		mockMvc.perform(get(PERMISSIONS_URL).header("Authorization", "Bearer " + agentToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return parse(body).read("$.data.accessToken", String.class);
	}
}
