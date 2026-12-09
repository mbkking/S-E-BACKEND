// Test d'integration M1 : bailleurs (CRUD, unicite, archivage, perimetre).
package com.ong.se.project;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

import com.jayway.jsonpath.JsonPath;
import com.ong.se.identity.AuthTestSupport;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DonorIntegrationTest extends PostgresIntegrationTest {

	private static final String DONORS = "/api/v1/donors";

	@Autowired private MockMvc mockMvc;
	@Autowired private OrganizationRepository organizationRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRoleAssignmentRepository assignmentRepository;
	@Autowired private PasswordEncoder passwordEncoder;

	private AuthTestSupport support;
	private String token;
	private Organization org;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
		var admin = support.newOperationalUser();
		org = admin.getOrganization();
		token = login(admin.getEmail());
	}

	@Test
	void donorCrudUniquenessAndArchiveLifecycle() throws Exception {
		String code = "DON-" + UUID.randomUUID().toString().substring(0, 6);
		String created = mockMvc.perform(post(DONORS).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + code + "\",\"name\":\"Bailleur A\",\"type\":\"MULTILATERAL\","
						+ "\"country\":\"France\",\"contactEmail\":\"contact@bailleur.test\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.code").value(code))
				.andExpect(jsonPath("$.data.type").value("MULTILATERAL"))
				.andExpect(jsonPath("$.data.active").value(true))
				.andReturn().getResponse().getContentAsString();
		String id = JsonPath.parse(created).read("$.data.id", String.class);

		mockMvc.perform(get(DONORS).header("Authorization", "Bearer " + token).param("q", code))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].id").value(id));

		mockMvc.perform(get(DONORS + "/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.name").value("Bailleur A"));

		mockMvc.perform(patch(DONORS + "/" + id).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Bailleur A modifié\",\"type\":\"FOUNDATION\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.name").value("Bailleur A modifié"))
				.andExpect(jsonPath("$.data.type").value("FOUNDATION"));

		mockMvc.perform(post(DONORS).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + code.toLowerCase() + "\",\"name\":\"Doublon\"}"))
				.andExpect(status().isConflict());

		mockMvc.perform(post(DONORS + "/" + id + "/archive").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Inactif\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.active").value(false))
				.andExpect(jsonPath("$.data.archiveReason").value("Inactif"));

		mockMvc.perform(get(DONORS).header("Authorization", "Bearer " + token)
				.param("active", "false").param("q", code))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].id").value(id));

		mockMvc.perform(post(DONORS + "/" + id + "/restore").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.active").value(true));
	}

	@Test
	void archiveIsBlockedWhileProjectsAreOpen() throws Exception {
		String code = "DON-" + UUID.randomUUID().toString().substring(0, 6);
		String created = mockMvc.perform(post(DONORS).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + code + "\",\"name\":\"Bailleur lié\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String donorId = JsonPath.parse(created).read("$.data.id", String.class);

		mockMvc.perform(post("/api/v1/projects").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"PRJ-DONOR\",\"name\":\"Projet lié\",\"donorId\":\"" + donorId + "\"}"))
				.andExpect(status().isCreated());

		mockMvc.perform(post(DONORS + "/" + donorId + "/archive").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Test\"}"))
				.andExpect(status().isConflict());
	}

	@Test
	void donorIsScopedToCallerOrganization() throws Exception {
		String created = mockMvc.perform(post(DONORS).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"DON-SCOPE\",\"name\":\"Bailleur privé\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String donorId = JsonPath.parse(created).read("$.data.id", String.class);

		String foreignToken = login(support.newOperationalUserInOrganization(support.newOrganization()).getEmail());

		mockMvc.perform(get(DONORS + "/" + donorId).header("Authorization", "Bearer " + foreignToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void donorTypeOptionsAreExposed() throws Exception {
		mockMvc.perform(get(DONORS + "/types").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[?(@.code == 'MULTILATERAL')]").isNotEmpty())
				.andExpect(jsonPath("$.data[?(@.code == 'NGO')]").isNotEmpty());
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}
}
