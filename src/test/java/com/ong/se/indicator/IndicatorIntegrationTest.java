// Test d'integration M3 : indicateurs, cibles, desagregations, realisations, performance.
package com.ong.se.indicator;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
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
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class IndicatorIntegrationTest extends PostgresIntegrationTest {

	@Autowired private MockMvc mockMvc;
	@Autowired private OrganizationRepository organizationRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRoleAssignmentRepository assignmentRepository;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private ProjectRefRepository projectRepository;

	private String token;
	private AuthTestSupport support;
	private ProjectRef project;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
		var admin = support.newUserWithRole("ADMIN");
		Organization org = admin.getOrganization();
		token = login(admin.getEmail());
		project = projectRepository.save(new ProjectRef(org, "P-" + UUID.randomUUID().toString().substring(0, 6), "Projet M3"));
	}

	@Test
	void indicatorLifecycle() throws Exception {
		String create = mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"IND-1\",\"title\":\"Indicateur 1\",\"unit\":\"%\",\"direction\":\"INCREASE\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.code").value("IND-1"))
				.andReturn().getResponse().getContentAsString();
		String indId = JsonPath.parse(create).read("$.data.id", String.class);

		mockMvc.perform(get("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("Indicateur 1"));

		mockMvc.perform(get("/api/v1/indicators").header("Authorization", "Bearer " + token).param("projectId", project.getId().toString()))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].id").value(indId));

		mockMvc.perform(patch("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Indicateur 1 mod\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("Indicateur 1 mod"));

		String target = mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"targetValue\":100.0}"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.targetValue").value(100.0))
				.andReturn().getResponse().getContentAsString();
		String targetId = JsonPath.parse(target).read("$.data.id", String.class);

		mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-06-01\",\"periodEnd\":\"2027-12-31\",\"targetValue\":50.0}"))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

		mockMvc.perform(post("/api/v1/indicators/" + indId + "/disaggregations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"dimension\":\"sexe\",\"valuesJson\":\"[\\\"H\\\",\\\"F\\\"]\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.dimension").value("sexe"));

		String real = mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"value\":80.0,\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"source\":\"manuel\"}"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("SUBMITTED"))
				.andReturn().getResponse().getContentAsString();
		String realId = JsonPath.parse(real).read("$.data.id", String.class);

		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("VALIDATED"));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance").header("Authorization", "Bearer " + token)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.validatedRealisation").value(80.0))
				.andExpect(jsonPath("$.data.target").value(100.0))
				.andExpect(jsonPath("$.data.achievementRate").value(80.0));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/history").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/export").header("Authorization", "Bearer " + token).param("format", "json"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(indId));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/export").header("Authorization", "Bearer " + token).param("format", "pdf"))
				.andExpect(status().isBadRequest());
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}

	@Test
	void indicatorListRequiresPermission() throws Exception {
		String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
		mockMvc.perform(get("/api/v1/indicators").header("Authorization", "Bearer " + noPermToken))
				.andExpect(status().isForbidden());
	}
}
