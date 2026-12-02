// Test d'integration M1-E3 : structure projet (zones, equipe, composantes, activites, calendrier, objectifs, summary).
package com.ong.se.project;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import com.ong.se.project.domain.Donor;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectStructureIntegrationTest extends PostgresIntegrationTest {

	private static final String PROJECTS = "/api/v1/projects";

	@Autowired private MockMvc mockMvc;
	@Autowired private OrganizationRepository organizationRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRoleAssignmentRepository assignmentRepository;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private DonorRepository donorRepository;
	@Autowired private RegionRepository regionRepository;

	private AuthTestSupport support;
	private String token;
	private Organization org;
	private Donor donor;
	private Region region;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
		var admin = support.newUserWithRole("ADMIN");
		org = admin.getOrganization();
		token = login(admin.getEmail());
		donor = donorRepository.save(new Donor(org, "D-" + UUID.randomUUID().toString().substring(0, 6), "Donor"));
		region = regionRepository.save(new Region("R-" + UUID.randomUUID().toString().substring(0, 4), "Region Test"));
	}

	@Test
	void zonesTeamComponentsActivitiesCalendarObjectivesSummary() throws Exception {
		String projectId = createProject("PRJ-E3");

		mockMvc.perform(put(PROJECTS + "/" + projectId + "/zones").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"zones\":[{\"regionId\":\"" + region.getId() + "\"}]}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data[0].regionId").value(region.getId().toString()));
		mockMvc.perform(get(PROJECTS + "/" + projectId + "/zones").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

		var member = support.newUserInOrganization(org, "AGENT");
		String teamBody = "{\"userId\":\"" + member.getId() + "\",\"roleLabel\":\"Agent\"}";
		String teamResp = mockMvc.perform(post(PROJECTS + "/" + projectId + "/team").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(teamBody))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.userId").value(member.getId().toString()))
				.andReturn().getResponse().getContentAsString();
		String assignmentId = JsonPath.parse(teamResp).read("$.data.id", String.class);
		mockMvc.perform(get(PROJECTS + "/" + projectId + "/team").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));
		mockMvc.perform(delete(PROJECTS + "/" + projectId + "/team/" + assignmentId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		String compResp = mockMvc.perform(post(PROJECTS + "/" + projectId + "/components").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"C1\",\"name\":\"Composante 1\"}"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.name").value("Composante 1"))
				.andReturn().getResponse().getContentAsString();
		String componentId = JsonPath.parse(compResp).read("$.data.id", String.class);
		mockMvc.perform(get(PROJECTS + "/" + projectId + "/components").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

		String subResp = mockMvc.perform(post("/api/v1/components/" + componentId + "/subcomponents").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"SC1\",\"name\":\"Sous composante 1\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String subId = JsonPath.parse(subResp).read("$.data.id", String.class);
		mockMvc.perform(get("/api/v1/components/" + componentId + "/subcomponents").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

		String actBody = "{\"projectId\":\"" + projectId + "\",\"subcomponentId\":\"" + subId + "\",\"name\":\"Activité 1\"}";
		String actResp = mockMvc.perform(post("/api/v1/activities").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(actBody))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String activityId = JsonPath.parse(actResp).read("$.data.id", String.class);
		mockMvc.perform(get(PROJECTS + "/" + projectId + "/activities").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.content.length()").value(1));
		mockMvc.perform(get("/api/v1/activities/" + activityId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.name").value("Activité 1"));

		mockMvc.perform(put(PROJECTS + "/" + projectId + "/calendar").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"items\":[{\"label\":\"Jalon 1\",\"milestone\":true}]}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data[0].label").value("Jalon 1"));
		mockMvc.perform(get(PROJECTS + "/" + projectId + "/calendar").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

		mockMvc.perform(post(PROJECTS + "/" + projectId + "/objectives").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"SPECIFIC\",\"text\":\"Obj spécifique\"}"))
				.andExpect(status().isCreated());
		mockMvc.perform(get(PROJECTS + "/" + projectId + "/objectives").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

		mockMvc.perform(get(PROJECTS + "/" + projectId + "/summary").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.components").value(1))
				.andExpect(jsonPath("$.data.activities").value(1));
	}

	private String createProject(String code) throws Exception {
		String body = "{\"code\":\"" + code + "\",\"name\":\"Projet\",\"donorId\":\"" + donor.getId() + "\",\"budget\":100,\"currency\":\"XOF\",\"startDate\":\"2027-01-01\",\"endDate\":\"2027-12-31\",\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
		String created = mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.parse(created).read("$.data.id", String.class);
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}
}
