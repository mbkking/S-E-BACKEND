// Test d'integration M9 : risques, evaluations, mesures, suivi, residuel, historique.
package com.ong.se.risk;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.ong.se.identity.AuthTestSupport;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RiskIntegrationTest extends PostgresIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleAssignmentRepository assignmentRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    private String token;
    private AuthTestSupport support;

    @BeforeEach
    void setUp() throws Exception {
        support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
        token = login(support.newOperationalUser().getEmail());
    }

    @Test
    void riskCriticalityUsesFixedScaleAndHistoryRecordsLifecycle() throws Exception {
        String projectId = createProject("PRJ-M9");
        String risk = mockMvc.perform(post("/api/v1/risks").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"projectId\":\"" + projectId + "\",\"code\":\"RISK-1\",\"title\":\"Retard\",\"category\":\"LOGISTIQUE\",\"description\":\"Retard fournisseur\",\"origin\":\"EXTERNAL\",\"identifiedAt\":\"2026-06-01T10:00:00Z\",\"probability\":4,\"impact\":5,\"status\":\"OPEN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.criticality").value(20))
                .andExpect(jsonPath("$.data.severity").value("CRITICAL"))
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.identifiedAt").exists())
                .andReturn().getResponse().getContentAsString();
        String riskId = JsonPath.parse(risk).read("$.data.id", String.class);

        String assessment = mockMvc.perform(post("/api/v1/risks/" + riskId + "/assessments").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"probability\":3,\"impact\":4,\"comment\":\"Maj evalueur\",\"type\":\"REASSESSMENT\",\"status\":\"UNDER_MONITORING\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.criticality").value(12))
                .andExpect(jsonPath("$.data.previousCriticality").value(20))
                .andExpect(jsonPath("$.data.type").value("REASSESSMENT"))
                .andReturn().getResponse().getContentAsString();

        String history = mockMvc.perform(get("/api/v1/risks/" + riskId + "/history").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].action").value("RISK_STATUS_CHANGED"))
                .andExpect(jsonPath("$.data[1].action").value("RISK_CREATED"))
                .andReturn().getResponse().getContentAsString();

        org.junit.jupiter.api.Assertions.assertNotNull(JsonPath.parse(assessment).read("$.data.id", String.class));
        org.junit.jupiter.api.Assertions.assertNotNull(JsonPath.parse(history).read("$.data[0].id", String.class));
    }

    @Test
    void riskResidualAssessmentFeedsResidualCriticality() throws Exception {
        String projectId = createProject("PRJ-M9-RESIDUAL");
        String risk = mockMvc.perform(post("/api/v1/risks").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"projectId\":\"" + projectId + "\",\"code\":\"RISK-R\",\"title\":\"Sante\",\"category\":\"SANTE\",\"probability\":2,\"impact\":3,\"status\":\"OPEN\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.criticality").value(6))
                .andExpect(jsonPath("$.data.severity").value("MEDIUM"))
                .andReturn().getResponse().getContentAsString();
        String riskId = JsonPath.parse(risk).read("$.data.id", String.class);

        String residual = mockMvc.perform(post("/api/v1/risks/" + riskId + "/residual").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"probability\":1,\"impact\":2,\"comment\":\"Apres mitigation\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.criticality").value(2))
                .andExpect(jsonPath("$.data.type").value("RESIDUAL"))
                .andReturn().getResponse().getContentAsString();
        String residualId = JsonPath.parse(residual).read("$.data.id", String.class);

        mockMvc.perform(get("/api/v1/risks/" + riskId + "/residual").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(residualId))
                .andExpect(jsonPath("$.data.criticality").value(2));

        mockMvc.perform(get("/api/v1/risks/" + riskId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.residualProbability").value(1))
                .andExpect(jsonPath("$.data.residualImpact").value(2))
                .andExpect(jsonPath("$.data.residualCriticality").value(2));
    }

    @Test
    void riskMitigationProgressVerificationCloseReopenLifecycle() throws Exception {
        String projectId = createProject("PRJ-M9-MITIG");
        String risk = mockMvc.perform(post("/api/v1/risks").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"projectId\":\"" + projectId + "\",\"code\":\"RISK-M\",\"title\":\"Budget\",\"category\":\"BUDGET\",\"probability\":2,\"impact\":2,\"status\":\"OPEN\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.criticality").value(4))
                .andReturn().getResponse().getContentAsString();
        String riskId = JsonPath.parse(risk).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/risks/" + riskId + "/assessments").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"probability\":2,\"impact\":2,\"status\":\"UNDER_MONITORING\"}"))
                .andExpect(status().isCreated());

        String mit = mockMvc.perform(post("/api/v1/risks/" + riskId + "/mitigations").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Fournisseur alternatif\",\"dueDate\":\"2027-04-30\",\"status\":\"PLANNED\",\"budget\":1500.5,\"progress\":0,\"outcome\":\"PENDING\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.progress").value(0))
                .andExpect(jsonPath("$.data.budget").value(1500.5))
                .andExpect(jsonPath("$.data.status").value("PLANNED"))
                .andExpect(jsonPath("$.data.outcome").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        String mitigationId = JsonPath.parse(mit).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/mitigations/" + mitigationId + "/progress").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"progressComment\":\"Preparation\",\"status\":\"IN_PROGRESS\",\"progress\":40}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.progress").value(40));

        mockMvc.perform(post("/api/v1/mitigations/" + mitigationId + "/progress").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"progressComment\":\"Realisee\",\"status\":\"DONE\",\"progress\":100}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.progress").value(100));

        mockMvc.perform(post("/api/v1/mitigations/" + mitigationId + "/verify").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.verifiedAt").exists());

        mockMvc.perform(get("/api/v1/risks/" + riskId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("MITIGATED"));

        mockMvc.perform(post("/api/v1/risks/" + riskId + "/close").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"justification\":\"Traitement accepte\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CLOSED"));

        mockMvc.perform(post("/api/v1/risks/" + riskId + "/reopen").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"motive\":\"Nouveau contexte\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("OPEN"));
    }

    @Test
    void riskStatusTransitionsAreControlled() throws Exception {
        String projectId = createProject("PRJ-M9-TRANS");
        String risk = mockMvc.perform(post("/api/v1/risks").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"projectId\":\"" + projectId + "\",\"code\":\"RISK-T\",\"title\":\"Transition\",\"category\":\"LOGISTIQUE\",\"probability\":2,\"impact\":2,\"status\":\"OPEN\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("OPEN")).andReturn().getResponse().getContentAsString();
        String riskId = JsonPath.parse(risk).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/risks/" + riskId + "/assessments").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"probability\":2,\"impact\":2,\"status\":\"MITIGATED\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/risks/" + riskId + "/close").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"justification\":\"Cloture\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CLOSED"));

        mockMvc.perform(post("/api/v1/risks/" + riskId + "/close").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"justification\":\"Doucle\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void riskHeatmapAggregatesGridPerProject() throws Exception {
        String projectId = createProject("PRJ-M9-HEAT");
        String risk = mockMvc.perform(post("/api/v1/risks").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"projectId\":\"" + projectId + "\",\"code\":\"RISK-H\",\"title\":\"Fournisseur\",\"category\":\"LOGISTIQUE\",\"probability\":2,\"impact\":3,\"status\":\"OPEN\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String riskId = JsonPath.parse(risk).read("$.data.id", String.class);
        org.junit.jupiter.api.Assertions.assertNotNull(riskId);

        MvcResult result = mockMvc.perform(get("/api/v1/risks/heatmap?projectId=" + projectId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> cells = JsonPath.read(result.getResponse().getContentAsString(), "$.data.cells");
        org.junit.jupiter.api.Assertions.assertEquals(25, cells.size());
        Map<String, Object> target = cells.stream()
                .filter(c -> Integer.valueOf(2).equals(((Number) c.get("probability")).intValue())
                        && Integer.valueOf(3).equals(((Number) c.get("impact")).intValue()))
                .findFirst().orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(1L, ((Number) target.get("count")).longValue());
        org.junit.jupiter.api.Assertions.assertEquals("MEDIUM", target.get("severity"));
    }

    @Test
    void riskReadRequiresPermission() throws Exception {
        String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
        mockMvc.perform(get("/api/v1/risks").header("Authorization", "Bearer " + noPermToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void riskOutOfScopeReturnsNotFound() throws Exception {
        String projectId = createProject("PRJ-M9-SCOPE");
        String risk = mockMvc.perform(post("/api/v1/risks").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"projectId\":\"" + projectId + "\",\"code\":\"RISK-S\",\"title\":\"Scope\",\"category\":\"LOGISTIQUE\",\"probability\":2,\"impact\":2,\"status\":\"OPEN\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String riskId = JsonPath.parse(risk).read("$.data.id", String.class);
        String otherToken = login(support.newOperationalUserInOrganization(support.newOrganization()).getEmail());
        mockMvc.perform(get("/api/v1/risks/" + riskId).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    private String createProject(String code) throws Exception {
        String body = "{\"code\":\"" + code + "\",\"name\":\"Projet M9\",\"budget\":100,\"currency\":\"XOF\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
        String created = mockMvc.perform(post("/api/v1/projects").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(created).read("$.data.id", String.class);
    }

    private String login(String email) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(body).read("$.data.accessToken", String.class);
    }
}
