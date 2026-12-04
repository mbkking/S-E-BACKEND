// Test d'integration M7 : evaluations et recommandations MVP.
package com.ong.se.evaluation;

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
class EvaluationIntegrationTest extends PostgresIntegrationTest {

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
        var admin = support.newUserWithRole("ADMIN");
        token = login(admin.getEmail());
    }

    @Test
    void evaluationWorkflowAndRecommendations() throws Exception {
        String projectId = createProject("PRJ-M7");
        String evalBody = "{\"projectId\":\"" + projectId + "\",\"type\":\"FINALE\",\"title\":\"Evaluation finale\",\"plannedStart\":\"2026-01-01\",\"plannedEnd\":\"2026-03-01\"}";
        String created = mockMvc.perform(post("/api/v1/evaluations").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(evalBody))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("PLANNED"))
                .andReturn().getResponse().getContentAsString();
        String evaluationId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/criteria").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"criterion\":\"PERTINENCE\",\"analysis\":\"ok\",\"rating\":\"BON\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.criterion").value("PERTINENCE"));

        String finding = mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/findings").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"criterion\":\"PERTINENCE\",\"findingText\":\"Constat\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String findingId = JsonPath.parse(finding).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/findings/" + findingId + "/evidence").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"documentId\":\"" + UUID.randomUUID() + "\",\"note\":\"preuve\"}"))
                .andExpect(status().isCreated());

        String rec = mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/recommendations").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"criterion\":\"PERTINENCE\",\"title\":\"Reco\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn().getResponse().getContentAsString();
        String recId = JsonPath.parse(rec).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/recommendations/" + recId + "/progress").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"progressComment\":\"en cours\",\"progressPercent\":50,\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/v1/recommendations/" + recId + "/verify").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("VERIFIED"));

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/submit").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUBMITTED"));
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/approve").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("APPROVED"));
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/publish").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/export?format=json").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private String createProject(String code) throws Exception {
        String body = "{\"code\":\"" + code + "\",\"name\":\"Projet M7\",\"budget\":100,\"currency\":\"XOF\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
        String created = mockMvc.perform(post("/api/v1/projects").header("Authorization", "Bearer " + token)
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

    @Test
    void evaluationElementsCrudAndTransversalRecommendations() throws Exception {
        String projectId = createProject("PRJ-M7-CRUD");
        String ev = mockMvc.perform(post("/api/v1/evaluations").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"projectId\":\"" + projectId + "\",\"type\":\"FINALE\",\"title\":\"Eval CRUD\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String evaluationId = JsonPath.parse(ev).read("$.data.id", String.class);

        String q = mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/questions").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"questionText\":\"Q1?\",\"criterion\":\"PERTINENCE\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String qid = JsonPath.parse(q).read("$.data.id", String.class);
        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/questions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].id").value(qid));
        mockMvc.perform(patch("/api/v1/evaluation-questions/" + qid).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"questionText\":\"Q1 modif\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.questionText").value("Q1 modif"));
        mockMvc.perform(delete("/api/v1/evaluation-questions/" + qid).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/recommendations").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Reco T\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/v1/recommendations?projectId=" + projectId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].title").value("Reco T"));
    }

    @Test
    void evaluationListRequiresPermission() throws Exception {
        String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
        mockMvc.perform(get("/api/v1/evaluations").header("Authorization", "Bearer " + noPermToken))
                .andExpect(status().isForbidden());
    }
}
