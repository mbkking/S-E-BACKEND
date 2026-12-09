// Test d'integration M1 : programmes, secteurs, financements multiples et suppression logique (B25, B26, B27).
package com.ong.se.project;

import static com.jayway.jsonpath.JsonPath.parse;
import static org.hamcrest.Matchers.contains;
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
import com.ong.se.project.domain.Sector;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.project.infrastructure.SectorRepository;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.support.PostgresIntegrationTest;

@AutoConfigureMockMvc
class ProjectProgramsSectorsFundingsIntegrationTest extends PostgresIntegrationTest {

	private static final String PROJECTS = "/api/v1/projects";
	private static final String SECTORS = "/api/v1/sectors";

	@Autowired private MockMvc mockMvc;
	@Autowired private OrganizationRepository organizationRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRoleAssignmentRepository assignmentRepository;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private DonorRepository donorRepository;
	@Autowired private SectorRepository sectorRepository;
	@Autowired private RegionRepository regionRepository;

	private AuthTestSupport support;
	private String token;
	private Organization org;
	private Donor donor;
	private Region region;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
		User admin = support.newOperationalUser();
		org = admin.getOrganization();
		token = login(admin.getEmail());
		donor = donorRepository.save(new Donor(org, "D-" + UUID.randomUUID().toString().substring(0, 6), "Bailleur principal"));
		region = regionRepository.save(new Region("R-" + UUID.randomUUID().toString().substring(0, 4), "Region test"));
	}

	@Test
	void sectorReferentialFeedsProjectSectorIds() throws Exception {
		String sectorId = createSector("AGRI", "Agriculture");

		mockMvc.perform(get(SECTORS).param("q", "agri").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content.length()").value(1))
				.andExpect(jsonPath("$.data.content[0].id").value(sectorId))
				.andExpect(jsonPath("$.data.content[0].code").value("AGRI"));

		String projectId = createProject("PRJ-SECT", ",\"sectorIds\":[\"" + sectorId + "\"]");

		mockMvc.perform(get(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.sectorIds.length()").value(1))
				.andExpect(jsonPath("$.data.sectorIds[0]").value(sectorId));

		int version = versionOf(projectId);
		mockMvc.perform(patch(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + token)
						.header("If-Match", String.valueOf(version)).contentType(MediaType.APPLICATION_JSON)
						.content("{\"sectorIds\":[]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.sectorIds.length()").value(0));
	}

	@Test
	void sectorFromAnotherOrganizationIsRejected() throws Exception {
		Organization otherOrg = support.newOrganization();
		Sector foreignSector = sectorRepository.save(new Sector(otherOrg, "FOREIGN", "Secteur externe"));

		mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(baseProjectJson("PRJ-SECT-X", ",\"sectorIds\":[\"" + foreignSector.getId() + "\"]")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void multipleFundingsAreExposedAndReplaceable() throws Exception {
		Donor second = donorRepository.save(new Donor(org, "D2-" + UUID.randomUUID().toString().substring(0, 6), "Bailleur secondaire"));
		String fundings = ",\"fundings\":["
				+ "{\"donorId\":\"" + donor.getId() + "\",\"label\":\"Volet A\",\"amount\":1000,\"currency\":\"xof\","
				+ "\"startDate\":\"2027-01-01\",\"endDate\":\"2027-06-30\"},"
				+ "{\"donorId\":\"" + second.getId() + "\",\"label\":\"Volet B\",\"amount\":500,\"currency\":\"EUR\"}"
				+ "]";
		String projectId = createProject("PRJ-FUND", fundings);

		mockMvc.perform(get(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.fundings.length()").value(2))
				.andExpect(jsonPath("$.data.fundings[?(@.label == 'Volet A')].donorName")
						.value(contains("Bailleur principal")))
				.andExpect(jsonPath("$.data.fundings[?(@.label == 'Volet A')].amount").value(contains(1000.0)))
				.andExpect(jsonPath("$.data.fundings[?(@.label == 'Volet A')].currency").value(contains("XOF")))
				.andExpect(jsonPath("$.data.fundings[?(@.label == 'Volet B')].donorId")
						.value(contains(second.getId().toString())))
				.andExpect(jsonPath("$.data.fundings[?(@.label == 'Volet B')].amount").value(contains(500.0)));

		int version = versionOf(projectId);
		mockMvc.perform(patch(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + token)
						.header("If-Match", String.valueOf(version)).contentType(MediaType.APPLICATION_JSON)
						.content("{\"fundings\":[{\"donorId\":\"" + second.getId() + "\",\"amount\":750,\"currency\":\"EUR\"}]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.fundings.length()").value(1))
				.andExpect(jsonPath("$.data.fundings[0].donorId").value(second.getId().toString()))
				.andExpect(jsonPath("$.data.fundings[0].amount").value(750.0));
	}

	@Test
	void programKindAndParentLinkAreValidated() throws Exception {
		String programId = createProject("PRG-1", ",\"kind\":\"program\"");

		mockMvc.perform(get(PROJECTS + "/" + programId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.kind").value("PROGRAM"))
				.andExpect(jsonPath("$.data.programId").doesNotExist());

		String childId = createProject("PRJ-CHILD", ",\"programId\":\"" + programId + "\"");
		mockMvc.perform(get(PROJECTS + "/" + childId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.kind").value("PROJECT"))
				.andExpect(jsonPath("$.data.programId").value(programId));

		mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(baseProjectJson("PRJ-NOTPROG", ",\"programId\":\"" + childId + "\"")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

		int version = versionOf(programId);
		mockMvc.perform(patch(PROJECTS + "/" + programId).header("Authorization", "Bearer " + token)
						.header("If-Match", String.valueOf(version)).contentType(MediaType.APPLICATION_JSON)
						.content("{\"programId\":\"" + childId + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void projectInPreparationIsSoftDeletedAndHidden() throws Exception {
		String projectId = createProject("PRJ-DEL", "");

		mockMvc.perform(delete(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());

		mockMvc.perform(get(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());

		mockMvc.perform(get(PROJECTS).param("q", "PRJ-DEL").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content.length()").value(0));

		mockMvc.perform(delete(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void submittedProjectCannotBeDeleted() throws Exception {
		String projectId = createProject("PRJ-SUBMITTED", "");

		mockMvc.perform(post(PROJECTS + "/" + projectId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("SOUMIS"));

		mockMvc.perform(delete(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict());
	}

	@Test
	void programWithChildrenCannotBeDeleted() throws Exception {
		String programId = createProject("PRG-DEL", ",\"kind\":\"program\"");
		createProject("PRJ-UNDER", ",\"programId\":\"" + programId + "\"");

		mockMvc.perform(delete(PROJECTS + "/" + programId).header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict());
	}

	@Test
	void deleteRequiresProjectDeletePermission() throws Exception {
		String projectId = createProject("PRJ-RBAC", "");
		User limited = support.newUserInOrganization(org, "SE");
		String limitedToken = login(limited.getEmail());

		mockMvc.perform(delete(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + limitedToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void sectorEndpointsAreScopedToOrganization() throws Exception {
		Organization otherOrg = support.newOrganization();
		Sector foreignSector = sectorRepository.save(new Sector(otherOrg, "OTHER", "Secteur autre"));

		mockMvc.perform(get(SECTORS + "/" + foreignSector.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	private String createSector(String code, String name) throws Exception {
		String response = mockMvc.perform(post(SECTORS).header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"" + code + "\",\"name\":\"" + name + "\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(response).read("$.data.id", String.class);
	}

	private String createProject(String code, String extraFields) throws Exception {
		String response = mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(baseProjectJson(code, extraFields)))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(response).read("$.data.id", String.class);
	}

	private String baseProjectJson(String code, String extraFields) {
		return "{\"code\":\"" + code + "\",\"name\":\"Projet " + code + "\",\"donorId\":\"" + donor.getId()
				+ "\",\"budget\":1000,\"currency\":\"XOF\",\"startDate\":\"2027-01-01\",\"endDate\":\"2027-12-31\","
				+ "\"zones\":[{\"regionId\":\"" + region.getId() + "\"}],"
				+ "\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Objectif general\"}]" + extraFields + "}";
	}

	private int versionOf(String projectId) throws Exception {
		String detail = mockMvc.perform(get(PROJECTS + "/" + projectId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return parse(detail).read("$.data.version", Integer.class);
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}
}
