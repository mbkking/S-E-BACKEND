// Test d'integration M1/A2.10 : budget light (RBAC et perimetre).
package com.ong.se.project;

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
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BudgetIntegrationTest extends PostgresIntegrationTest {

    private static final String BUDGET_LINES = "/api/v1/projects/%s/budget-lines";

    @Autowired private MockMvc mockMvc;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleAssignmentRepository assignmentRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private AuthTestSupport support;
    private String adminToken;
    private String projectId;

    @BeforeEach
    void setUp() throws Exception {
        support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
        adminToken = login(support.newUserWithRole("ADMIN").getEmail());
        projectId = createProject();
    }

    @Test
    void budgetLineLifecycle() throws Exception {
        String url = BUDGET_LINES.formatted(projectId);

        String created = mockMvc.perform(post(url).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"BUD-1\",\"label\":\"Achats\",\"plannedAmount\":100000,\"currency\":\"xof\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("BUD-1"))
                .andExpect(jsonPath("$.data.plannedAmount").value(100000))
                .andExpect(jsonPath("$.data.currency").value("XOF"))
                .andReturn().getResponse().getContentAsString();
        String lineId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(get(url).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(lineId));

        mockMvc.perform(patch(url + "/" + lineId).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"label\":\"Achats terrain\",\"actualAmount\":25000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("Achats terrain"))
                .andExpect(jsonPath("$.data.actualAmount").value(25000));

        // Code duplique dans le meme projet -> 409 (contrainte uk_budget_line_project_code).
        mockMvc.perform(post(url).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"bud-1\",\"label\":\"Doublon\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void budgetEndpointsRejectUserWithoutPermission() throws Exception {
        // AGENT n'a ni budget:read ni budget:manage (seuls ADMIN et FIN les recoivent, V46).
        String agentToken = login(support.newUserInOrganization(support.newOrganization(), "AGENT").getEmail());
        String url = BUDGET_LINES.formatted(projectId);

        mockMvc.perform(get(url).header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(post(url).header("Authorization", "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"BUD-X\",\"label\":\"Refus\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(url))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void budgetOnForeignProjectReturnsNotFound() throws Exception {
        String foreignAdmin = login(support.newUserInOrganization(support.newOrganization(), "ADMIN").getEmail());
        String url = BUDGET_LINES.formatted(projectId);

        mockMvc.perform(get(url).header("Authorization", "Bearer " + foreignAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(post(url).header("Authorization", "Bearer " + foreignAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"BUD-F\",\"label\":\"Hors perimetre\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownProjectOrLineReturnNotFound() throws Exception {
        mockMvc.perform(get(BUDGET_LINES.formatted(UUID.randomUUID()))
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch(BUDGET_LINES.formatted(projectId) + "/" + UUID.randomUUID())
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"label\":\"Inconnu\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private String createProject() throws Exception {
        String body = "{\"code\":\"PRJ-BUDGET\",\"name\":\"Projet budget\",\"budget\":100,\"currency\":\"XOF\","
                + "\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
        String created = mockMvc.perform(post("/api/v1/projects").header("Authorization", "Bearer " + adminToken)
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
