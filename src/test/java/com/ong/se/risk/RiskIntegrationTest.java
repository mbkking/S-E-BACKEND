// Test d'integration M9 : risques et mesures d'attenuation MVP.
package com.ong.se.risk;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
        token = login(support.newUserWithRole("ADMIN").getEmail());
    }

    @Test
    void riskMitigationAndHeatmapFlow() throws Exception {
        String projectId = createProject("PRJ-M9");
        String risk = mockMvc.perform(post("/api/v1/risks").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"projectId\":\"" + projectId + "\",\"code\":\"RISK-1\",\"title\":\"Retard\",\"category\":\"LOGISTIQUE\",\"probability\":4,\"impact\":5,\"status\":\"OPEN\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.criticality").value(20))
                .andReturn().getResponse().getContentAsString();
        String riskId = JsonPath.parse(risk).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/risks/" + riskId + "/assessments").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"probability\":3,\"impact\":4,\"status\":\"UNDER_MONITORING\",\"comment\":\"maj\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.criticality").value(12));

        String mit = mockMvc.perform(post("/api/v1/risks/" + riskId + "/mitigations").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"Fournisseur alternatif\",\"dueDate\":\"2027-04-30\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String mitigationId = JsonPath.parse(mit).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/mitigations/" + mitigationId + "/progress").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"progressComment\":\"ok\",\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/v1/risks/" + riskId + "/close").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"justification\":\"Traite\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CLOSED"));

        mockMvc.perform(get("/api/v1/risks/heatmap?projectId=" + projectId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.cells").isArray());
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
        String riskId = com.jayway.jsonpath.JsonPath.parse(risk).read("$.data.id", String.class);
        String otherToken = login(support.newUserInOrganization(support.newOrganization(), "ADMIN").getEmail());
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
