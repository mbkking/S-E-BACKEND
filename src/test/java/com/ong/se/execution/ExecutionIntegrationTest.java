// Test d'integration M5 : avancements, execution, actions correctives.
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
    private AuthTestSupport support;
    private Organization org;

    @BeforeEach
    void setUp() throws Exception {
        support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
        var admin = support.newUserWithRole("ADMIN");
        org = admin.getOrganization();
        token = login(admin.getEmail());
        donorRepository.save(new Donor(org, "D-" + UUID.randomUUID().toString().substring(0, 6), "Donor"));
        regionRepository.save(new Region("R-" + UUID.randomUUID().toString().substring(0, 4), "Region"));
    }

    @Test
    void progressAndCorrectiveActionFlow() throws Exception {
        String projectId = createProject("PRJ-M5");
        String componentId = createComponent(projectId, "C1");
        String subId = createSubcomponent(componentId, "SC1");
        String activityId = createActivity(projectId, subId, "Act M5");

        String progressBody = "{\"quantityCompleted\":4,\"unit\":\"sessions\",\"reportedAt\":\"2026-12-01\",\"comment\":\"Avancement initial\"}";
        String created = mockMvc.perform(post("/api/v1/activities/" + activityId + "/progress")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(progressBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        String progressId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(patch("/api/v1/progress/" + progressId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"Avancement corrige\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.comment").value("Avancement corrige"));

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VALIDATED"));

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/execution")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectId").value(projectId))
                .andExpect(jsonPath("$.data.activities.length()").value(1));

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/execution/variance")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        String caBody = "{\"projectId\":\"" + projectId + "\",\"activityId\":\"" + activityId + "\",\"reason\":\"Retard\",\"actionDescription\":\"Renforcer equipe\",\"dueDate\":\"2026-12-20\",\"priority\":\"HIGH\"}";
        String caCreated = mockMvc.perform(post("/api/v1/corrective-actions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(caBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn().getResponse().getContentAsString();
        String caId = JsonPath.parse(caCreated).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/corrective-actions/" + caId + "/update-progress")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"progressComment\":\"En cours\",\"progressPercent\":50,\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/v1/corrective-actions/" + caId + "/close")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"Termine\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE"));

        mockMvc.perform(get("/api/v1/corrective-actions/" + caId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.action.id").value(caId))
                .andExpect(jsonPath("$.data.updates.length()").value(1));
    }

    @Test
    void agentCannotValidateProgressButCanCreate() throws Exception {
        String projectId = createProject("PRJ-M5-RBAC");
        String componentId = createComponent(projectId, "C1");
        String subId = createSubcomponent(componentId, "SC1");
        String activityId = createActivity(projectId, subId, "Act RBAC");
        var agent = support.newUserInOrganization(org, "AGENT");
        String agentToken = login(agent.getEmail());

        String created = mockMvc.perform(post("/api/v1/activities/" + activityId + "/progress")
                .header("Authorization", "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantityCompleted\":2,\"unit\":\"sessions\",\"reportedAt\":\"2026-12-01\",\"comment\":\"Agent\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String progressId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void otherOrganizationCannotAccessProjectExecution() throws Exception {
        String projectId = createProject("PRJ-M5-SCOPE");
        var outsider = support.newUserWithRole("ADMIN");
        String outsiderToken = login(outsider.getEmail());

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/execution")
                .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void createProgressRejectsMissingQuantity() throws Exception {
        String projectId = createProject("PRJ-M5-VAL");
        String componentId = createComponent(projectId, "C1");
        String subId = createSubcomponent(componentId, "SC1");
        String activityId = createActivity(projectId, subId, "Act VAL");

        mockMvc.perform(post("/api/v1/activities/" + activityId + "/progress")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reportedAt\":\"2026-12-01\",\"comment\":\"missing\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void agentCannotCloseCorrectiveAction() throws Exception {
        String projectId = createProject("PRJ-M5-CA-RBAC");
        String caBody = "{\"projectId\":\"" + projectId + "\",\"reason\":\"Retard\",\"actionDescription\":\"Action\",\"priority\":\"HIGH\"}";
        String caCreated = mockMvc.perform(post("/api/v1/corrective-actions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(caBody))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String caId = JsonPath.parse(caCreated).read("$.data.id", String.class);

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
        String caBody = "{\"projectId\":\"" + projectId + "\",\"reason\":\"Retard\",\"actionDescription\":\"Action\",\"priority\":\"HIGH\"}";
        String caCreated = mockMvc.perform(post("/api/v1/corrective-actions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(caBody))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String caId = JsonPath.parse(caCreated).read("$.data.id", String.class);

        var outsider = support.newUserWithRole("ADMIN");
        String outsiderToken = login(outsider.getEmail());
        mockMvc.perform(get("/api/v1/corrective-actions/" + caId)
                .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void correctiveProgressCreatesNewVersion() throws Exception {
        String projectId = createProject("PRJ-M5-CORR");
        String componentId = createComponent(projectId, "C1");
        String subId = createSubcomponent(componentId, "SC1");
        String activityId = createActivity(projectId, subId, "Act CORR");

        String created = mockMvc.perform(post("/api/v1/activities/" + activityId + "/progress")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantityCompleted\":2,\"unit\":\"sessions\",\"reportedAt\":\"2026-12-01\",\"comment\":\"initial\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String progressId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/validate")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/progress/" + progressId + "/corrective")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantityCompleted\":3,\"unit\":\"sessions\",\"reportedAt\":\"2026-12-02\",\"comment\":\"correctif\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.correctiveOfProgressId").value(progressId))
                .andExpect(jsonPath("$.data.versionNumber").value(2));
    }

    private String createProject(String code) throws Exception {
        String body = "{\"code\":\"" + code + "\",\"name\":\"Projet M5\",\"budget\":100,\"currency\":\"XOF\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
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

    @Test
    void fieldMissionCrud() throws Exception {
        String projectId = createProject("PRJ-M6-MISSION");
        String created = mockMvc.perform(post("/api/v1/field-missions")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"projectId\":\"" + projectId + "\",\"title\":\"Mission 1\",\"location\":\"Zone A\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PLANNED"))
                .andReturn().getResponse().getContentAsString();
        String missionId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/field-missions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(missionId));

        mockMvc.perform(post("/api/v1/field-missions/" + missionId + "/status")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DONE\",\"report\":\"Rapport\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE"));
    }

    private String createSubcomponent(String componentId, String code) throws Exception {
        String resp = mockMvc.perform(post("/api/v1/components/" + componentId + "/subcomponents")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + code + "\",\"name\":\"Sous composante\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(resp).read("$.data.id", String.class);
    }

    private String createActivity(String projectId, String subId, String name) throws Exception {
        String body = "{\"projectId\":\"" + projectId + "\",\"subcomponentId\":\"" + subId + "\",\"name\":\"" + name + "\",\"quantity\":10,\"unit\":\"sessions\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\"}";
        String resp = mockMvc.perform(post("/api/v1/activities")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(resp).read("$.data.id", String.class);
    }

    private String login(String email) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(body).read("$.data.accessToken", String.class);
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

}
