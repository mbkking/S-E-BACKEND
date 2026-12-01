// Classe Java AuthorizationEnforcementIntegrationTest du backend S&E.
package com.ong.se.identity;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.JwtTokenService;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthorizationEnforcementIntegrationTest extends PostgresIntegrationTest {

	private static final String PROBE_PERMISSION = "/api/v1/_probe/permission";

	private static final String PROBE_ORGANIZATION = "/api/v1/_probe/organization/";

	private static final String LOGIN_URL = "/api/v1/auth/login";

	private static final String REFRESH_URL = "/api/v1/auth/refresh";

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
	private PasswordEncoder passwordEncoder;

	@Autowired
	private PermissionEvaluator permissionEvaluator;

	@Autowired
	private JwtTokenService jwtTokenService;

	private AuthTestSupport support;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
	}

	@Test
	void requestWithoutTokenIsUnauthenticated() throws Exception {
		mockMvc.perform(get(PROBE_PERMISSION))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
				.andExpect(jsonPath("$.requestId").isNotEmpty());
	}

	@Test
	void userWithoutThePermissionIsDeniedWithA403() throws Exception {

		String token = login(support.newUser());

		mockMvc.perform(get(PROBE_PERMISSION).header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
				.andExpect(jsonPath("$.requestId").isNotEmpty());
	}

	@Test
	void userWithThePermissionIsGranted() throws Exception {
		String token = login(support.newUserWithRole("ADMIN").getEmail());

		mockMvc.perform(get(PROBE_PERMISSION).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.result").value("granted"));
	}

	@Test
	void userWithoutAnyRoleAssignmentHasNoPermissionAtAll() throws Exception {

		String token = login(support.newUser(true, false));

		mockMvc.perform(get(PROBE_PERMISSION).header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
	}

	@Test
	void tokenOfAnUnknownAccountIsRejected() throws Exception {
		String forged = jwtTokenService.issueAccessToken(UUID.randomUUID(), UUID.randomUUID(), 0L);

		mockMvc.perform(get(PROBE_PERMISSION).header("Authorization", "Bearer " + forged))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	void deactivatedAccountIsRejected() throws Exception {
		User user = support.newUserWithRole("ADMIN");
		String token = login(user.getEmail());

		user.setActive(false);
		userRepository.save(user);
		entityManager.flush();
		permissionEvaluator.invalidate(user.getId());

		mockMvc.perform(get(PROBE_PERMISSION).header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	void staleAuthorizationVersionIsRejectedAndRefreshRecovers() throws Exception {
		User user = support.newUserWithRole("ADMIN");
		String body = loginResponse(user.getEmail());
		String staleToken = parse(body).read("$.data.accessToken", String.class);
		String refreshToken = parse(body).read("$.data.refreshToken", String.class);

		user.setAuthzVersion(user.getAuthzVersion() + 1);
		userRepository.save(user);
		entityManager.flush();
		permissionEvaluator.invalidate(user.getId());

		mockMvc.perform(get(PROBE_PERMISSION).header("Authorization", "Bearer " + staleToken))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

		String refreshed = mockMvc.perform(post(REFRESH_URL)
								.contentType(MediaType.APPLICATION_JSON)
								.content("{\"refreshToken\":\"" + refreshToken + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		String newToken = parse(refreshed).read("$.data.accessToken", String.class);

		mockMvc.perform(get(PROBE_PERMISSION).header("Authorization", "Bearer " + newToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.result").value("granted"));
	}

	@Test
	void cacheServesTheSnapshotUntilInvalidated() throws Exception {
		User user = support.newUserWithRole("ADMIN");
		String token = login(user.getEmail());

		mockMvc.perform(get(PROBE_PERMISSION).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		user.setAuthzVersion(user.getAuthzVersion() + 1);
		userRepository.save(user);
		entityManager.flush();

		mockMvc.perform(get(PROBE_PERMISSION).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		permissionEvaluator.invalidate(user.getId());
		mockMvc.perform(get(PROBE_PERMISSION).header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void outOfPerimeterOrganizationIsA404IdenticalToAnUnknownOne() throws Exception {
		String email = support.newUser();
		String token = login(email);
		UUID ownOrganizationId = organizationIdOf(email);
		Organization otherOrganization = organizationRepository
				.save(new Organization("ORG-AUTRE", "Organisation hors périmètre"));

		mockMvc.perform(get(PROBE_ORGANIZATION + ownOrganizationId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.result").value("in-scope"));

		String outOfPerimeter = mockMvc.perform(get(PROBE_ORGANIZATION + otherOrganization.getId())
								.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andReturn().getResponse().getContentAsString();

		String unknown = mockMvc.perform(get(PROBE_ORGANIZATION + UUID.randomUUID())
								.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andReturn().getResponse().getContentAsString();

		assertEquals(parse(unknown).read("$.detail", String.class),
				parse(outOfPerimeter).read("$.detail", String.class));
		assertEquals(parse(unknown).read("$.title", String.class),
				parse(outOfPerimeter).read("$.title", String.class));
		assertNotEquals(parse(unknown).read("$.requestId", String.class),
				parse(outOfPerimeter).read("$.requestId", String.class));
	}

	@Test
	void userWithoutAssignmentIsOutOfEveryPerimeter() throws Exception {
		String email = support.newUser(true, false);
		String token = login(email);
		UUID organizationId = organizationIdOf(email);

		mockMvc.perform(get(PROBE_ORGANIZATION + organizationId).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	private String login(String email) throws Exception {
		return parse(loginResponse(email)).read("$.data.accessToken", String.class);
	}

	private String loginResponse(String email) throws Exception {
		String body = mockMvc.perform(post(LOGIN_URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		entityManager.flush();
		return body;
	}

	private UUID organizationIdOf(String email) {
		return jdbcTemplate.queryForObject("select organization_id from users where email = ?", UUID.class, email);
	}

	@TestConfiguration
	static class ProbeConfiguration {

		@Bean
		AuthorizationProbeController authorizationProbeController(ScopeGuard scopeGuard,
				ApiResponseFactory responses) {
			return new AuthorizationProbeController(scopeGuard, responses);
		}
	}
}
