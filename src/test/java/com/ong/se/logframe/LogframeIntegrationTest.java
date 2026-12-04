// Test d'integration M2 : cadre logique, resultats, hypotheses, validation, publication.
package com.ong.se.logframe;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
import com.ong.se.project.domain.Donor;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectComponent;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectSubcomponent;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectComponentRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectSubcomponentRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LogframeIntegrationTest extends PostgresIntegrationTest {

	@Autowired private MockMvc mockMvc;
	@Autowired private OrganizationRepository organizationRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRoleAssignmentRepository assignmentRepository;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private DonorRepository donorRepository;
	@Autowired private ProjectRefRepository projectRepository;
	@Autowired private ProjectComponentRepository componentRepository;
	@Autowired private ProjectSubcomponentRepository subcomponentRepository;
	@Autowired private ProjectActivityRepository activityRepository;

	private String token;
	private AuthTestSupport support;
	private ProjectRef project;
	private ProjectActivity activity;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
		var admin = support.newUserWithRole("ADMIN");
		Organization org = admin.getOrganization();
		token = login(admin.getEmail());
		Donor donor = donorRepository.save(new Donor(org, "D-" + UUID.randomUUID().toString().substring(0,6), "Donor"));
		project = projectRepository.save(new ProjectRef(org, "P-" + UUID.randomUUID().toString().substring(0,6), "Projet M2"));
		ProjectComponent c = componentRepository.save(new ProjectComponent(project, "C1"));
		ProjectSubcomponent sc = subcomponentRepository.save(new ProjectSubcomponent(c, "SC1"));
		activity = activityRepository.save(new ProjectActivity(project, sc, "A1"));
	}

	@Test
	void logframeLifecycle() throws Exception {
		String create = mockMvc.perform(post("/api/v1/projects/" + project.getId() + "/logframes")
				.header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"CL 1\"}"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("DRAFT"))
				.andExpect(jsonPath("$.data.versionNumber").value(1)).andReturn().getResponse().getContentAsString();
		String lfId = JsonPath.parse(create).read("$.data.id", String.class);

		String addImpact = mockMvc.perform(post("/api/v1/logframes/" + lfId + "/results")
				.header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"level\":\"IMPACT\",\"code\":\"IMP1\",\"title\":\"Impact\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.results[0].level").value("IMPACT"))
				.andReturn().getResponse().getContentAsString();
		String impactId = JsonPath.parse(addImpact).read("$.data.results[0].id", String.class);

		mockMvc.perform(post("/api/v1/results/" + impactId + "/assumptions")
				.header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"description\":\"Hypothèse\",\"likelihood\":\"MEDIUM\",\"impact\":\"HIGH\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.description").value("Hypothèse"));

		mockMvc.perform(post("/api/v1/results/" + impactId + "/activities")
				.header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"activityIds\":[\"" + activity.getId() + "\"]}"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/diagram").header("Authorization","Bearer "+token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.results[0].activityIds[0]").value(activity.getId().toString()));

		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/validate").header("Authorization","Bearer "+token))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/publish").header("Authorization","Bearer "+token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PUBLISHED"));

		mockMvc.perform(patch("/api/v1/logframes/" + lfId).header("Authorization","Bearer "+token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"x\"}"))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/versions").header("Authorization","Bearer "+token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));
	}

	@Test
	void exportPdfStubAndValidation() throws Exception {
		String create = mockMvc.perform(post("/api/v1/projects/" + project.getId() + "/logframes")
				.header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String lfId = JsonPath.parse(create).read("$.data.id", String.class);
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/export").param("format","pdf").header("Authorization","Bearer "+token))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/validate").header("Authorization","Bearer "+token))
				.andExpect(status().isBadRequest());
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\""+email+"\",\"password\":\""+AuthTestSupport.PASSWORD+"\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}

	@Test
	void logframeReadRequiresPermission() throws Exception {
		String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
		mockMvc.perform(get("/api/v1/logframes/" + java.util.UUID.randomUUID()).header("Authorization", "Bearer " + noPermToken))
				.andExpect(status().isForbidden());
	}
}
