// Test d'integration M5 : avancements, execution, ecarts, actions correctives et missions terrain.
package com.ong.se.execution;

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
import com.ong.se.project.domain.Donor;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ExecutionIntegrationTest extends PostgresIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleAssignmentRepository assignmentRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private DonorRepository donorRepository;
    @Autowired private RegionRepository regionRepository;

    private String token;
    private String validatorToken;
    private AuthTestSupport support;
    private Organization org;

    @BeforeEach
    void setUp() throws Exception {
        support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
        var admin = support.newOperationalUser();
        org = admin.getOrganization();
        token = login(admin.getEmail());
        validatorToken = login(support.newUserInOrganization(org, "SUP").getEmail());
        donorRepository.save(new Donor(org, "D-" + UUID.randomUUID().toString().substring(0, 6), "Donor"));
        regionRepository.save(new Region("R-" + UUID.randomUUID().toString().substring(0, 4), "Region"));
    }

    @Test
    void progressAndCorrectiveActionFlow() throws Exception {
        String projectId = createProject("PRJ-M5");
        String componentId = createComponent(projectId, "C1");
        String subId = createSubcomponent(componentId, "SC1");
        String activityId = createActivity(projectId, subId, "Act M5");

        String created = mockMvc.perform(post("/api/v1/activities/" + activityId + "/progress")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantityCompleted\":4,\"unit\":\"sessions\",\"reportedAt\":\"2026-12-01\",\"comment\":\"Avancement initial\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        String progressId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(patch("/api/v1/progress/" + progressId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"Avancement corrige\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.comment").value("Avancement corrige"));

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"));

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                .header("Authorization", "Bearer " + validatorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"Valide\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VALIDATED"))
                .andExpect(jsonPath("$.data.decisionComment").value("Valide"));

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/execution")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectId").value(projectId))
                .andExpect(jsonPath("$.data.activities.length()").value(1))
                .andExpect(jsonPath("$.data.activities[0].completedQuantity").value(4.0))
                .andExpect(jsonPath("$.data.activities[0].executionRate").value(40.0))
                .andExpect(jsonPath("$.data.projectExecutionRate").value(40.0));

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/execution/variance")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalActivities").value(1))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].quantityGap").value(6.0))
                .andExpect(jsonPath("$.data.items[0].notAchieved").value(false));

        String caBody = "{\"projectId\":\"" + projectId + "\",\"activityId\":\"" + activityId
                + "\",\"reason\":\"Retard\",\"cause\":\"Equipe insuffisante\",\"actionDescription\":\"Renforcer equipe\","
                + "\"dueDate\":\"2026-12-20\",\"priority\":\"HIGH\",\"evidenceDocumentIds\":[]}";
        String caCreated = mockMvc.perform(post("/api/v1/corrective-actions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(caBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.cause").value("Equipe insuffisante"))
                .andReturn().getResponse().getContentAsString();
        String caId = JsonPath.parse(caCreated).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/corrective-actions/" + caId + "/update-progress")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"progressComment\":\"En cours\",\"progressPercent\":50,\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.progressPercent").value(50));

        mockMvc.perform(post("/api/v1/corrective-actions/" + caId + "/verify")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"verificationComment\":\"Efficace\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verifiedAt").isNotEmpty());

        mockMvc.perform(post("/api/v1/corrective-actions/" + caId + "/close")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"Termine\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.progressPercent").value(100));

        mockMvc.perform(get("/api/v1/corrective-actions/" + caId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.action.id").value(caId))
                .andExpect(jsonPath("$.data.updates.length()").value(4))
                .andExpect(jsonPath("$.data.updates[0].updateType").value("CREATED"));
    }

    @Test
    void progressWorkflowEnforcesTransitions() throws Exception {
        String projectId = createProject("PRJ-M5-WF");
        String activityId = createActivity(projectId, createSubcomponent(createComponent(projectId, "C1"), "SC1"), "WF");
        String created = mockMvc.perform(post("/api/v1/activities/" + activityId + "/progress")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantityCompleted\":2,\"reportedAt\":\"2026-12-01\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String progressId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/reject")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/reject")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"Preuves manquantes\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"))
                .andExpect(jsonPath("$.data.decisionComment").value("Preuves manquantes"));

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                .header("Authorization", "Bearer " + validatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VALIDATED"));
    }

    @Test
    void declarantCannotValidateOwnProgress() throws Exception {
        String projectId = createProject("PRJ-M5-SELF");
        String activityId = createActivity(projectId, createSubcomponent(createComponent(projectId, "C1"), "SC1"), "Self");
        String progressId = createProgress(activityId, "4");

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                .header("Authorization", "Bearer " + validatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VALIDATED"));
    }

    @Test
    void executionAutoCompletesWhenValidatedQuantityReached() throws Exception {
        String projectId = createProject("PRJ-M5-RATE");
        String activityId = createActivity(projectId, createSubcomponent(createComponent(projectId, "C1"), "SC1"), "Rate");
        String p1 = createProgress(activityId, "4");
        submitAndValidate(p1);

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/execution").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activities[0].status").value("EN_COURS"))
                .andExpect(jsonPath("$.data.activities[0].executionRate").value(40.0))
                .andExpect(jsonPath("$.data.activities[0].completionConsistent").value(true));

        String p2 = createProgress(activityId, "6");
        submitAndValidate(p2);

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/execution").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activities[0].status").value("ACHEVEE"))
                .andExpect(jsonPath("$.data.activities[0].executionRate").value(100.0))
                .andExpect(jsonPath("$.data.activities[0].completedQuantity").value(10.0))
                .andExpect(jsonPath("$.data.completedActivities").value(1));
    }

    @Test
    void activityCompletionRequiresValidatedQuantity() throws Exception {
        String projectId = createProject("PRJ-M5-COMPLETE");
        String activityId = createActivity(projectId, createSubcomponent(createComponent(projectId, "C1"), "SC1"), "Complete");

        mockMvc.perform(post("/api/v1/activities/" + activityId + "/complete")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict());

        String progressId = createProgress(activityId, "10");
        submitAndValidate(progressId);

        mockMvc.perform(post("/api/v1/activities/" + activityId + "/complete")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACHEVEE"));
    }

    @Test
    void overdueAndBlockedActivitiesAreExposed() throws Exception {
        String projectId = createProject("PRJ-M5-VAR");
        String componentId = createComponent(projectId, "C1");
        String subId = createSubcomponent(componentId, "SC1");
        String activityId = createActivity(projectId, subId, "Late", "\"endDate\":\"2026-11-30\",\"blocked\":true,\"blockedReason\":\"Bailleur absent\"");

        mockMvc.perform(get("/api/v1/activities/overdue").param("projectId", projectId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].activityId").value(activityId))
                .andExpect(jsonPath("$.data[0].overdue").value(true))
                .andExpect(jsonPath("$.data[0].blocked").value(true));

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/execution/variance")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lateActivities").value(1))
                .andExpect(jsonPath("$.data.blockedActivities").value(1))
                .andExpect(jsonPath("$.data.notAchievedActivities").value(1))
                .andExpect(jsonPath("$.data.items[0].blockedReason").value("Bailleur absent"))
                .andExpect(jsonPath("$.data.items[0].notAchieved").value(true));
    }

    @Test
    void correctiveActionVerifyThenCancel() throws Exception {
        String projectId = createProject("PRJ-M5-CA-CANCEL");
        String caId = createCorrectiveAction(projectId, null);

        mockMvc.perform(post("/api/v1/corrective-actions/" + caId + "/verify")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"verificationComment\":\"OK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.verifiedAt").isNotEmpty());

        mockMvc.perform(post("/api/v1/corrective-actions/" + caId + "/cancel")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/corrective-actions/" + caId + "/cancel")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"Sans objet\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        mockMvc.perform(post("/api/v1/corrective-actions/" + caId + "/close")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"x\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void correctiveActionListFiltersByActivity() throws Exception {
        String projectId = createProject("PRJ-M5-CA-FILTER");
        String componentId = createComponent(projectId, "C1");
        String subId = createSubcomponent(componentId, "SC1");
        String activityA = createActivity(projectId, subId, "A");
        String activityB = createActivity(projectId, subId, "B");
        createCorrectiveAction(projectId, activityA);
        createCorrectiveAction(projectId, activityB);

        mockMvc.perform(get("/api/v1/corrective-actions").param("projectId", projectId).param("activityId", activityA)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].activityId").value(activityA));
    }

    @Test
    void fieldMissionLifecycleAndValidation() throws Exception {
        String projectId = createProject("PRJ-M5-MISSION");
        String created = mockMvc.perform(post("/api/v1/field-missions")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"projectId\":\"" + projectId + "\",\"title\":\"Mission 1\",\"objective\":\"Verifier\","
                        + "\"program\":\"Programme A\",\"location\":\"Zone A\",\"plannedStart\":\"2026-12-01T08:00:00Z\","
                        + "\"plannedEnd\":\"2026-12-03T18:00:00Z\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PLANNED"))
                .andExpect(jsonPath("$.data.program").value("Programme A"))
                .andReturn().getResponse().getContentAsString();
        String missionId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/field-missions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(missionId));

        mockMvc.perform(post("/api/v1/field-missions/" + missionId + "/validate")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/field-missions/" + missionId + "/status")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.actualStart").isNotEmpty());

        mockMvc.perform(post("/api/v1/field-missions/" + missionId + "/status")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DONE\",\"report\":\"Compte rendu\",\"findings\":\"Constat A\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.report").value("Compte rendu"))
                .andExpect(jsonPath("$.data.findings").value("Constat A"));

        mockMvc.perform(post("/api/v1/field-missions/" + missionId + "/validate")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"comment\":\"Mission validee\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VALIDATED"))
                .andExpect(jsonPath("$.data.validationComment").value("Mission validee"));
    }

    @Test
    void agentCannotValidateProgressNorFieldMission() throws Exception {
        String projectId = createProject("PRJ-M5-RBAC");
        String activityId = createActivity(projectId, createSubcomponent(createComponent(projectId, "C1"), "SC1"), "Act RBAC");
        var agent = support.newUserInOrganization(org, "AGENT");
        String agentToken = login(agent.getEmail());

        String created = mockMvc.perform(post("/api/v1/activities/" + activityId + "/progress")
                .header("Authorization", "Bearer " + agentToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantityCompleted\":2,\"unit\":\"sessions\",\"reportedAt\":\"2026-12-01\",\"comment\":\"Agent\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String progressId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/submit")
                .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isForbidden());

        String missionId = createMission(projectId, "Mission agent");
        mockMvc.perform(post("/api/v1/field-missions/" + missionId + "/validate")
                .header("Authorization", "Bearer " + agentToken).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void otherOrganizationCannotAccessProjectExecution() throws Exception {
        String projectId = createProject("PRJ-M5-SCOPE");
        var outsider = support.newOperationalUser();
        String outsiderToken = login(outsider.getEmail());

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/execution")
                .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void createProgressRejectsMissingQuantity() throws Exception {
        String projectId = createProject("PRJ-M5-VAL");
        String activityId = createActivity(projectId, createSubcomponent(createComponent(projectId, "C1"), "SC1"), "Act VAL");

        mockMvc.perform(post("/api/v1/activities/" + activityId + "/progress")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reportedAt\":\"2026-12-01\",\"comment\":\"missing\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void agentCannotCloseCorrectiveAction() throws Exception {
        String projectId = createProject("PRJ-M5-CA-RBAC");
        String caId = createCorrectiveAction(projectId, null);

        var agent = support.newUserInOrganization(org, "AGENT");
        String agentToken = login(agent.getEmail());
        mockMvc.perform(post("/api/v1/corrective-actions/" + caId + "/close")
                .header("Authorization", "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"x\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void otherOrganizationCannotReadCorrectiveAction() throws Exception {
        String projectId = createProject("PRJ-M5-CA-SCOPE");
        String caId = createCorrectiveAction(projectId, null);

        var outsider = support.newOperationalUser();
        String outsiderToken = login(outsider.getEmail());
        mockMvc.perform(get("/api/v1/corrective-actions/" + caId)
                .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void correctiveProgressCreatesNewVersion() throws Exception {
        String projectId = createProject("PRJ-M5-CORR");
        String activityId = createActivity(projectId, createSubcomponent(createComponent(projectId, "C1"), "SC1"), "Act CORR");
        String progressId = createProgress(activityId, "2");
        submitAndValidate(progressId);

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/corrective")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantityCompleted\":3,\"unit\":\"sessions\",\"reportedAt\":\"2026-12-02\",\"comment\":\"correctif\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.correctiveOfProgressId").value(progressId))
                .andExpect(jsonPath("$.data.versionNumber").value(2));
    }

    @Test
    void validatedCorrectiveReplacesOriginalInTotals() throws Exception {
        String projectId = createProject("PRJ-M5-CORR-TOT");
        String activityId = createActivity(projectId, createSubcomponent(createComponent(projectId, "C1"), "SC1"), "Act CORR TOT");
        String progressId = createProgress(activityId, "4");
        submitAndValidate(progressId);

        String corrective = mockMvc.perform(post("/api/v1/progress/" + progressId + "/corrective")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantityCompleted\":3,\"unit\":\"sessions\",\"reportedAt\":\"2026-12-02\",\"comment\":\"correctif\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String correctiveId = JsonPath.parse(corrective).read("$.data.id", String.class);
        submitAndValidate(correctiveId);

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/execution")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activities[0].completedQuantity").value(3.0))
                .andExpect(jsonPath("$.data.activities[0].executionRate").value(30.0));
    }

    @Test
    void activityViewExposesValidatedRemainingAndCompletionRate() throws Exception {
        String projectId = createProject("PRJ-M5-ACTVIEW");
        String activityId = createActivity(projectId, createSubcomponent(createComponent(projectId, "C1"), "SC1"), "View");
        String progressId = createProgress(activityId, "4");
        submitAndValidate(progressId);

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/activities")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].validatedQuantity").value(4.0))
                .andExpect(jsonPath("$.data.content[0].remainingQuantity").value(6.0))
                .andExpect(jsonPath("$.data.content[0].completionRate").value(40.0));
    }

    @Test
    void executionReadRequiresPermission() throws Exception {
        String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
        mockMvc.perform(get("/api/v1/activities/overdue").header("Authorization", "Bearer " + noPermToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void fieldMissionRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/projects/00000000-0000-0000-0000-000000000000/field-missions"))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    @Test
    void coordinatorCanReportAndValidateProgressWithinScope() throws Exception {
        String projectId = createProject("PRJ-M5-COORD");
        String activityId = createActivity(projectId, createSubcomponent(createComponent(projectId, "C1"), "SC1"), "Coord");
        String reporterToken = login(support.newUserInOrganization(org, "COORD").getEmail());
        String validatorCoordToken = login(support.newUserInOrganization(org, "COORD").getEmail());

        String created = mockMvc.perform(post("/api/v1/activities/" + activityId + "/progress")
                        .header("Authorization", "Bearer " + reporterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityCompleted\":3,\"reportedAt\":\"2026-12-01\",\"comment\":\"Saisie coordination\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        String progressId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/submit")
                        .header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"));

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                        .header("Authorization", "Bearer " + validatorCoordToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"Valide coordination\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VALIDATED"));
    }

    private String createProject(String code) throws Exception {
        String body = "{\"code\":\"" + code + "\",\"name\":\"Projet M5\",\"budget\":100,\"currency\":\"XOF\","
                + "\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
        String created = mockMvc.perform(post("/api/v1/projects").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.parse(created).read("$.data.id", String.class);
    }

    private String createComponent(String projectId, String code) throws Exception {
        String resp = mockMvc.perform(post("/api/v1/projects/" + projectId + "/components")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + code + "\",\"name\":\"Composante\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(resp).read("$.data.id", String.class);
    }

    private String createSubcomponent(String componentId, String code) throws Exception {
        String resp = mockMvc.perform(post("/api/v1/components/" + componentId + "/subcomponents")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + code + "\",\"name\":\"Sous composante\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(resp).read("$.data.id", String.class);
    }

    private String createActivity(String projectId, String subId, String name) throws Exception {
        return createActivity(projectId, subId, name, "");
    }

    private String createActivity(String projectId, String subId, String name, String extraJson) throws Exception {
        String body = "{\"projectId\":\"" + projectId + "\",\"subcomponentId\":\"" + subId + "\",\"name\":\"" + name
                + "\",\"quantity\":10,\"unit\":\"sessions\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\""
                + (extraJson == null || extraJson.isBlank() ? "" : "," + extraJson) + "}";
        String resp = mockMvc.perform(post("/api/v1/activities")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(resp).read("$.data.id", String.class);
    }

    private String createProgress(String activityId, String quantity) throws Exception {
        String created = mockMvc.perform(post("/api/v1/activities/" + activityId + "/progress")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantityCompleted\":" + quantity + ",\"unit\":\"sessions\",\"reportedAt\":\"2026-12-01\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(created).read("$.data.id", String.class);
    }

    private void submitAndValidate(String progressId) throws Exception {
        mockMvc.perform(post("/api/v1/progress/" + progressId + "/submit")
                .header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                .header("Authorization", "Bearer " + validatorToken)).andExpect(status().isOk());
    }

    private String createCorrectiveAction(String projectId, String activityId) throws Exception {
        String body = "{\"projectId\":\"" + projectId + "\""
                + (activityId == null ? "" : ",\"activityId\":\"" + activityId + "\"")
                + ",\"reason\":\"Retard\",\"actionDescription\":\"Action\",\"priority\":\"HIGH\"}";
        String caCreated = mockMvc.perform(post("/api/v1/corrective-actions")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(caCreated).read("$.data.id", String.class);
    }

    private String createMission(String projectId, String title) throws Exception {
        String created = mockMvc.perform(post("/api/v1/field-missions")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"projectId\":\"" + projectId + "\",\"title\":\"" + title + "\"}"))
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
