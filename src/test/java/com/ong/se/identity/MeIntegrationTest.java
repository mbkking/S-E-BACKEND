package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
 * E4 — {@code GET /api/v1/auth/me} (A-07) : profil, rôles avec périmètre et
 * permissions issues des rôles, sans aucun secret ni donnée de jeton.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MeIntegrationTest extends PostgresIntegrationTest {

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final String ME_URL = "/api/v1/auth/me";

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
	void meReturnsProfileRolesPerimeterAndPermissions() throws Exception {
		String email = support.newUser();
		String accessToken = accessTokenOf(email);

		String body = mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(jsonPath("$.data.email").value(email))
				.andExpect(jsonPath("$.data.active").value(true))
				.andExpect(jsonPath("$.data.mustChangePassword").value(false))
				.andExpect(jsonPath("$.data.roles.length()").value(1))
				.andExpect(jsonPath("$.data.roles[0].code").value("AGENT"))
				.andExpect(jsonPath("$.data.roles[0].name").isNotEmpty())
				.andExpect(jsonPath("$.data.roles[0].organizationId").isNotEmpty())
				.andExpect(jsonPath("$.data.roles[0].projectId").doesNotExist())
				.andExpect(jsonPath("$.data.permissions.length()").value(6))
				.andExpect(jsonPath("$.meta.requestId").isNotEmpty())
				.andReturn().getResponse().getContentAsString();

		List<String> permissions = parse(body).read("$.data.permissions", List.class);
		assertTrue(permissions.contains("reference:read"), "permission du rôle AGENT attendue");
	}

	@Test
	void meNeverExposesSecrets() throws Exception {
		String email = support.newUser();

		mockMvc.perform(get(ME_URL).header("Authorization", "Bearer " + accessTokenOf(email)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.passwordHash").doesNotExist())
				.andExpect(jsonPath("$.data.password").doesNotExist())
				.andExpect(jsonPath("$.data.currentPassword").doesNotExist())
				.andExpect(jsonPath("$.data.refreshToken").doesNotExist())
				.andExpect(jsonPath("$.data.accessToken").doesNotExist())
				.andExpect(jsonPath("$.data.tokenHash").doesNotExist());
	}

	@Test
	void meWithoutTokenIsUnauthenticated() throws Exception {
		mockMvc.perform(get(ME_URL))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	private String accessTokenOf(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return parse(body).read("$.data.accessToken", String.class);
	}
}
