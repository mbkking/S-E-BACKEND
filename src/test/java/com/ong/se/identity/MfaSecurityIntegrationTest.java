// Tests d integration M0 : securisation des endpoints MFA (permission dediee et debit).
package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import jakarta.persistence.EntityManager;

@Transactional
@AutoConfigureMockMvc
class MfaSecurityIntegrationTest extends PostgresIntegrationTest {

	private static final String MFA = "/api/v1/auth/mfa";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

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
	void mfaEndpointsRequireTheDedicatedPermission() throws Exception {
		String token = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());

		mockMvc.perform(get(MFA + "/status").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

		mockMvc.perform(post(MFA + "/enroll").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());

		mockMvc.perform(post(MFA + "/verify").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"000000\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post(MFA + "/disable").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"000000\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void mfaVerificationIsRateLimited() throws Exception {
		String token = login(support.newUserWithRole("AGENT").getEmail());
		mockMvc.perform(post(MFA + "/enroll").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		for (int attempt = 1; attempt <= 5; attempt++) {
			mockMvc.perform(post(MFA + "/verify").header("Authorization", "Bearer " + token)
							.contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"000000\"}"))
					.andExpect(status().isBadRequest());
		}

		mockMvc.perform(post(MFA + "/verify").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"000000\"}"))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		entityManager.flush();
		return parse(body).read("$.data.accessToken", String.class);
	}
}
