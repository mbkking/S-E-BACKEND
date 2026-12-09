// Test d'integration M1 : axes strategiques et budgets de structure (B23, B24).
package com.ong.se.project;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.ong.se.identity.AuthTestSupport;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.domain.Donor;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.support.PostgresIntegrationTest;

@AutoConfigureMockMvc
class ProjectStructureBudgetIntegrationTest extends PostgresIntegrationTest {

	private static final String PROJECTS = "/api/v1/projects";

	@Autowired private MockMvc mockMvc;
	@Autowired private OrganizationRepository organizationRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRoleAssignmentRepository assignmentRepository;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private DonorRepository donorRepository;

	private AuthTestSupport support;
	private String token;
	private Organization org;
	private Donor donor;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
		User admin = support.newOperationalUser();
		org = admin.getOrganization();
		token = login(admin.getEmail());
		donor = donorRepository.save(new Donor(org, "D-" + UUID.randomUUID().toString().substring(0, 6), "Donor"));
	}

	@Test
	void axesComponentAndSubcomponentBudgetsAreExposedInStructure() throws Exception {
		String projectId = createProject("PRJ-B23", 1000);

		String axisResponse = mockMvc.perform(post(PROJECTS + "/" + projectId + "/axes")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"AX1\",\"name\":\"Axe sante\",\"sortOrder\":1}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.code").value("AX1"))
				.andReturn().getResponse().getContentAsString();
		String axisId = JsonPath.parse(axisResponse).read("$.data.id", String.class);

		String componentResponse = mockMvc.perform(post(PROJECTS + "/" + projectId + "/components")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"C1\",\"name\":\"Composante 1\",\"axisId\":\"" + axisId
								+ "\",\"budget\":600}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.axisId").value(axisId))
				.andExpect(jsonPath("$.data.budget").value(600))
				.andReturn().getResponse().getContentAsString();
		String componentId = JsonPath.parse(componentResponse).read("$.data.id", String.class);

		mockMvc.perform(post("/api/v1/components/" + componentId + "/subcomponents")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"SC1\",\"name\":\"Sous-composante 1\",\"budget\":250}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.budget").value(250));

		mockMvc.perform(get(PROJECTS + "/" + projectId + "/structure")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(3))
				.andExpect(jsonPath("$.data[0].level").value("AXIS"))
				.andExpect(jsonPath("$.data[0].budget").value(0))
				.andExpect(jsonPath("$.data[1].level").value("COMPONENT"))
				.andExpect(jsonPath("$.data[1].parentId").value(axisId))
				.andExpect(jsonPath("$.data[1].budget").value(600))
				.andExpect(jsonPath("$.data[2].level").value("SUBCOMPONENT"))
				.andExpect(jsonPath("$.data[2].parentId").value(componentId))
				.andExpect(jsonPath("$.data[2].budget").value(250));

		mockMvc.perform(get(PROJECTS + "/" + projectId).param("expand", "structure")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.structure[0].level").value("AXIS"));
	}

	@Test
	void componentBudgetBeyondProjectBudgetIsRejectedWith422() throws Exception {
		String projectId = createProject("PRJ-B24-COMP", 1000);

		mockMvc.perform(post(PROJECTS + "/" + projectId + "/components")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"C1\",\"name\":\"Composante\",\"budget\":700}"))
				.andExpect(status().isCreated());

		mockMvc.perform(post(PROJECTS + "/" + projectId + "/components")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"C2\",\"name\":\"Trop\",\"budget\":400}"))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.code").value("BUDGET_OVERFLOW"));
	}

	@Test
	void subcomponentBudgetBeyondComponentBudgetIsRejectedWith422() throws Exception {
		String projectId = createProject("PRJ-B24-SUB", 1000);
		String componentId = createComponent(projectId, "C1", 500);

		mockMvc.perform(post("/api/v1/components/" + componentId + "/subcomponents")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"SC1\",\"name\":\"Sous-composante\",\"budget\":300}"))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/v1/components/" + componentId + "/subcomponents")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"SC2\",\"name\":\"Trop\",\"budget\":250}"))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.code").value("BUDGET_OVERFLOW"));
	}

	@Test
	void reducingProjectBudgetBelowAllocatedStructureIsRejected() throws Exception {
		String projectId = createProject("PRJ-B24-PROJ", 1000);
		createComponent(projectId, "C1", 800);
		String detail = mockMvc.perform(get(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		int version = parse(detail).read("$.data.version", Integer.class);

		mockMvc.perform(patch(PROJECTS + "/" + projectId)
						.header("Authorization", "Bearer " + token).header("If-Match", String.valueOf(version))
						.contentType(MediaType.APPLICATION_JSON).content("{\"budget\":500}"))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.code").value("BUDGET_OVERFLOW"));
	}

	@Test
	void negativeBudgetIsRejected() throws Exception {
		String projectId = createProject("PRJ-B24-NEG", 1000);

		mockMvc.perform(post(PROJECTS + "/" + projectId + "/components")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"C1\",\"name\":\"Composante\",\"budget\":-1}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void axisWithComponentsCannotBeDeletedAndAxisOfAnotherProjectIsNotFound() throws Exception {
		String projectId = createProject("PRJ-B23-DEL", 1000);
		String otherProjectId = createProject("PRJ-B23-OTH", 1000);
		String axisId = createAxis(projectId, "AX1", "Axe");
		createComponent(projectId, "C1", 100, axisId);

		mockMvc.perform(delete("/api/v1/axes/" + axisId).header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict());

		mockMvc.perform(post(PROJECTS + "/" + otherProjectId + "/components")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"C9\",\"name\":\"Composante\",\"axisId\":\"" + axisId + "\"}"))
				.andExpect(status().isNotFound());
	}

	private String createAxis(String projectId, String code, String name) throws Exception {
		String response = mockMvc.perform(post(PROJECTS + "/" + projectId + "/axes")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"" + code + "\",\"name\":\"" + name + "\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(response).read("$.data.id", String.class);
	}

	private String createComponent(String projectId, String code, int budget) throws Exception {
		return createComponent(projectId, code, budget, null);
	}

	private String createComponent(String projectId, String code, int budget, String axisId) throws Exception {
		String axis = axisId == null ? "" : ",\"axisId\":\"" + axisId + "\"";
		String response = mockMvc.perform(post(PROJECTS + "/" + projectId + "/components")
						.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"" + code + "\",\"name\":\"Composante " + code + "\",\"budget\":" + budget
								+ axis + "}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(response).read("$.data.id", String.class);
	}

	private String createProject(String code, int budget) throws Exception {
		String body = "{\"code\":\"" + code + "\",\"name\":\"Projet\",\"donorId\":\"" + donor.getId()
				+ "\",\"budget\":" + budget + ",\"currency\":\"XOF\",\"startDate\":\"2027-01-01\","
				+ "\"endDate\":\"2027-12-31\",\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
		String created = mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(created).read("$.data.id", String.class);
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}
}
