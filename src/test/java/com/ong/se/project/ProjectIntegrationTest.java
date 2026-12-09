// Test d'integration M1 Projets et programmes : CRUD projet, workflow et controles.
package com.ong.se.project;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.domain.Donor;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectIntegrationTest extends PostgresIntegrationTest {

	private static final String PROJECTS = "/api/v1/projects";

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
	@Autowired
	private DonorRepository donorRepository;
	@Autowired
	private ProjectRefRepository projectRepository;
	@Autowired
	private RegionRepository regionRepository;

	private AuthTestSupport support;
	private String adminToken;
	private Organization org;
	private Donor donor;
	private Region region;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
		var admin = support.newOperationalUser();
		org = admin.getOrganization();
		adminToken = login(admin.getEmail());
		donor = donorRepository.save(new Donor(org, "DON-" + UUID.randomUUID().toString().substring(0, 6), "Bailleur Test"));
		region = regionRepository.save(new Region("REG-" + UUID.randomUUID().toString().substring(0, 6), "Région Test"));
	}

	@Test
	void createGetListUpdateProject() throws Exception {
		String body = """
				{"code":"PRJ-001","name":"Projet 1","description":"Desc","donorId":"%s","budget":1000.00,"currency":"XOF","startDate":"2027-01-01","endDate":"2027-12-31","directHouseholdsTarget":10,"objectives":[{"type":"GENERAL","text":"Objectif"}]}
				""".formatted(donor.getId());
		String created = mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.code").value("PRJ-001"))
				.andExpect(jsonPath("$.data.status").value("EN_PREPARATION"))
				.andReturn().getResponse().getContentAsString();
		String id = JsonPath.parse(created).read("$.data.id", String.class);

		mockMvc.perform(get(PROJECTS + "/" + id).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.name").value("Projet 1"))
				.andExpect(jsonPath("$.data.objectives[0].text").value("Objectif"));

		mockMvc.perform(get(PROJECTS).header("Authorization", "Bearer " + adminToken).param("q", "PRJ-001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].id").value(id));

		mockMvc.perform(patch(PROJECTS + "/" + id).header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Projet 1 modifié\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.name").value("Projet 1 modifié"));
	}

	@Test
	void workflowSubmitApproveSuspendResumeClose() throws Exception {
		String id = createReadyProject("PRJ-WF");

		mockMvc.perform(post(PROJECTS + "/" + id + "/submit").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SOUMIS"));

		mockMvc.perform(post(PROJECTS + "/" + id + "/approve").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("APPROUVE"));

		mockMvc.perform(post(PROJECTS + "/" + id + "/suspend").header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Pause\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUSPENDU"));

		mockMvc.perform(post(PROJECTS + "/" + id + "/resume").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("EN_COURS"));

		mockMvc.perform(post(PROJECTS + "/" + id + "/close").header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Fin\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CLOTURE"));

		mockMvc.perform(get(PROJECTS + "/" + id + "/history").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content.length()").value(6));
	}

	@Test
	void submitRequiresMandatoryFields() throws Exception {
		String body = "{\"code\":\"PRJ-MISS\",\"name\":\"Projet incomplet\"}";
		String created = mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String id = JsonPath.parse(created).read("$.data.id", String.class);

		mockMvc.perform(post(PROJECTS + "/" + id + "/submit").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void unknownProjectReturns404() throws Exception {
		mockMvc.perform(get(PROJECTS + "/" + UUID.randomUUID()).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void generalObjectiveIsSynchronizedWithGeneralObjectiveItem() throws Exception {
		String body = """
				{"code":"PRJ-B2","name":"Projet B2","donorId":"%s","budget":500.00,"currency":"XOF","startDate":"2027-01-01","endDate":"2027-06-30","generalObjective":"Objectif général B2","zones":[{"regionId":"%s"}]}
				""".formatted(donor.getId(), region.getId());
		String created = mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.generalObjective").value("Objectif général B2"))
				.andExpect(jsonPath("$.data.objectives.length()").value(1))
				.andExpect(jsonPath("$.data.objectives[0].type").value("GENERAL"))
				.andExpect(jsonPath("$.data.objectives[0].text").value("Objectif général B2"))
				.andReturn().getResponse().getContentAsString();
		String id = JsonPath.parse(created).read("$.data.id", String.class);

		mockMvc.perform(post(PROJECTS + "/" + id + "/submit").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("SOUMIS"));
	}

	@Test
	void generalObjectiveIsDerivedFromGeneralObjectiveItem() throws Exception {
		String body = """
				{"code":"PRJ-B2B","name":"Projet B2 bis","donorId":"%s","budget":500.00,"currency":"XOF","startDate":"2027-01-01","endDate":"2027-06-30","zones":[{"regionId":"%s"}],"objectives":[{"type":"GENERAL","text":"Objectif dérivé"}]}
				""".formatted(donor.getId(), region.getId());
		String created = mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.generalObjective").value("Objectif dérivé"))
				.andReturn().getResponse().getContentAsString();
		String id = JsonPath.parse(created).read("$.data.id", String.class);

		mockMvc.perform(post(PROJECTS + "/" + id + "/submit").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.objectives[0].type").value("GENERAL"));
	}

	@Test
	void detailExpandAddsRequestedCollectionsOnly() throws Exception {
		String id = createReadyProject("PRJ-B3");

		mockMvc.perform(get(PROJECTS + "/" + id).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.zones").doesNotExist())
				.andExpect(jsonPath("$.data.partners").doesNotExist())
				.andExpect(jsonPath("$.data.structure").doesNotExist())
				.andExpect(jsonPath("$.data.team").doesNotExist())
				.andExpect(jsonPath("$.data.budgetLines").doesNotExist());

		mockMvc.perform(get(PROJECTS + "/" + id).param("expand", "zones,structure")
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.zones.length()").value(1))
				.andExpect(jsonPath("$.data.structure.length()").value(0))
				.andExpect(jsonPath("$.data.partners").doesNotExist())
				.andExpect(jsonPath("$.data.team").doesNotExist())
				.andExpect(jsonPath("$.data.budgetLines").doesNotExist());

		mockMvc.perform(get(PROJECTS + "/" + id).param("expand", "unknown")
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void budgetLinesExpansionIsFilteredByBudgetRead() throws Exception {
		String id = createReadyProject("PRJ-B12");
		mockMvc.perform(post(PROJECTS + "/" + id + "/budget-lines").header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"BL-1\",\"label\":\"Ligne budget\",\"plannedAmount\":100.00}"))
				.andExpect(status().isCreated());

		String coordToken = login(support.newUserInOrganization(org, "COORD").getEmail());
		String agentToken = login(support.newUserInOrganization(org, "AGENT").getEmail());

		mockMvc.perform(get(PROJECTS + "/" + id).param("expand", "budgetLines")
						.header("Authorization", "Bearer " + coordToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.budgetLines.length()").value(1));

		mockMvc.perform(get(PROJECTS + "/" + id).param("expand", "budgetLines")
						.header("Authorization", "Bearer " + agentToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.budgetLines").doesNotExist());
	}

	private String createReadyProject(String code) throws Exception {
		String body = """
				{"code":"%s","name":"Projet prêt","donorId":"%s","budget":500.00,"currency":"XOF","startDate":"2027-01-01","endDate":"2027-06-30","generalObjective":"Objectif général","zones":[{"regionId":"%s"}],"objectives":[{"type":"GENERAL","text":"Obj"}]}
				""".formatted(code, donor.getId(), region.getId());
		String created = mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(created).read("$.data.id", String.class);
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}

	@Test
	void projectListRequiresPermission() throws Exception {
		String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
		mockMvc.perform(get("/api/v1/projects").header("Authorization", "Bearer " + noPermToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void projectListHonorsProjectScopedAssignment() throws Exception {
		// Perimetre projet : une affectation limitee a un projet ne doit pas exposer les autres projets de l organisation (M1-A7, corrige lors de l audit M3).
		ProjectRef assigned = projectRepository.save(new ProjectRef(org,
				"P-" + UUID.randomUUID().toString().substring(0, 6), "Projet d affectation"));
		String outsideId = createReadyProject("PRJ-SCP");
		var scopedUser = support.newUserInOrganization(org, null);
		assignmentRepository.save(new UserRoleAssignment(scopedUser, roleRepository.findByCode("SE").orElseThrow(),
				org, assigned, null, null, null, null, null));
		String scopedToken = login(scopedUser.getEmail());

		mockMvc.perform(get(PROJECTS).header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content.length()").value(1))
				.andExpect(jsonPath("$.data.content[0].id").value(assigned.getId().toString()));

		mockMvc.perform(get(PROJECTS + "/" + outsideId).header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void activityLifecycleAndMilestones() throws Exception {
		String projectId = createReadyProject("PRJ-A23");
		String component = mockMvc.perform(post(PROJECTS + "/" + projectId + "/components").header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Composante 1\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String componentId = JsonPath.parse(component).read("$.data.id", String.class);
		String sub = mockMvc.perform(post("/api/v1/components/" + componentId + "/subcomponents").header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Sous composante 1\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String subId = JsonPath.parse(sub).read("$.data.id", String.class);
		String activity = mockMvc.perform(post("/api/v1/activities").header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + projectId + "\",\"subcomponentId\":\"" + subId + "\",\"name\":\"Activite 1\",\"weight\":2.5}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.weight").value(2.5))
				.andReturn().getResponse().getContentAsString();
		String activityId = JsonPath.parse(activity).read("$.data.id", String.class);

		mockMvc.perform(patch(PROJECTS + "/" + projectId + "/progress-method").header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"progressMethod\":\"MILESTONES\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.progressMethod").value("MILESTONES"));

		String milestone = mockMvc.perform(post("/api/v1/activities/" + activityId + "/milestones").header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Jalon 1\",\"weight\":1.0}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.title").value("Jalon 1"))
				.andReturn().getResponse().getContentAsString();
		String milestoneId = JsonPath.parse(milestone).read("$.data.id", String.class);

		mockMvc.perform(post("/api/v1/activities/" + activityId + "/milestones/" + milestoneId + "/complete").header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"OK\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.completedAt").isNotEmpty());

		mockMvc.perform(get("/api/v1/activities/" + activityId + "/milestones").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].id").value(milestoneId));

		mockMvc.perform(post("/api/v1/activities/" + activityId + "/complete").header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("ACHEVEE"))
				.andExpect(jsonPath("$.data.completedAt").isNotEmpty());

		mockMvc.perform(post("/api/v1/activities/" + activityId + "/cancel").header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Annulation test\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("ANNULEE"))
				.andExpect(jsonPath("$.data.cancelledReason").value("Annulation test"));
	}
    @Test
    void activityLifecycleRejectsInvalidPayload() throws Exception {
        mockMvc.perform(post("/api/v1/activities").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void activityLifecycleRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/activities/00000000-0000-0000-0000-000000000000/milestones"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void startRequiresApprovedProjectAndSetsStartedAt() throws Exception {
        String id = createReadyProject("PRJ-START");

        mockMvc.perform(post(PROJECTS + "/" + id + "/start").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        mockMvc.perform(post(PROJECTS + "/" + id + "/submit").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post(PROJECTS + "/" + id + "/approve").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post(PROJECTS + "/" + id + "/start").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EN_COURS"))
                .andExpect(jsonPath("$.data.startedAt").isNotEmpty());
    }

    @Test
    void returnAndRejectMoveBackToPreparationWithReason() throws Exception {
        String id = createReadyProject("PRJ-RET");

        mockMvc.perform(post(PROJECTS + "/" + id + "/submit").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post(PROJECTS + "/" + id + "/return").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post(PROJECTS + "/" + id + "/return").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Compléter le budget\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EN_PREPARATION"));

        mockMvc.perform(get(PROJECTS + "/" + id + "/history").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.action == 'PROJECT_RETURNED')]").isNotEmpty());

        mockMvc.perform(post(PROJECTS + "/" + id + "/submit").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post(PROJECTS + "/" + id + "/reject").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Hors priorités\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EN_PREPARATION"));

        mockMvc.perform(get(PROJECTS + "/" + id + "/history").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.action == 'PROJECT_REJECTED')]").isNotEmpty());
    }

    @Test
    void submitRequiresAtLeastOneZone() throws Exception {
        String body = """
                {"code":"PRJ-NOZONE","name":"Projet sans zone","donorId":"%s","budget":500.00,"currency":"XOF","startDate":"2027-01-01","endDate":"2027-06-30","generalObjective":"Objectif","objectives":[{"type":"GENERAL","text":"Obj"}]}
                """.formatted(donor.getId());
        String created = mockMvc.perform(post(PROJECTS).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(post(PROJECTS + "/" + id + "/submit").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void projectSheetIsOnlyEditableInPreparation() throws Exception {
        String id = createReadyProject("PRJ-EDIT");

        mockMvc.perform(post(PROJECTS + "/" + id + "/submit").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch(PROJECTS + "/" + id).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nom interdit\"}"))
                .andExpect(status().isConflict());
    }

}
