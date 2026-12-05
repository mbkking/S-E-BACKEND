// Test d'integration A1.2 : partages projet en lecture seule (permissions, RBAC et perimetre).
package com.ong.se.project;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class ProjectShareIntegrationTest extends PostgresIntegrationTest {

    private static final String SHARES = "/api/v1/projects/%s/shares";

    @Autowired private MockMvc mockMvc;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleAssignmentRepository assignmentRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private AuthTestSupport support;
    private String adminToken;
    private String projectId;
    private UUID targetUserId;

    @BeforeEach
    void setUp() throws Exception {
        support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
        var admin = support.newUserWithRole("ADMIN");
        adminToken = login(admin.getEmail());
        var target = support.newUserInOrganization(admin.getOrganization(), "AGENT");
        targetUserId = target.getId();
        projectId = createProject();
    }

    @Test
    void shareLifecycleRequiresProjectManagePermission() throws Exception {
        String url = SHARES.formatted(projectId);

        mockMvc.perform(post(url).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"" + targetUserId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.userId").value(targetUserId.toString()))
                .andExpect(jsonPath("$.data.readOnly").value(true));

        mockMvc.perform(get(url).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].userId").value(targetUserId.toString()));

        String shareId = JsonPath.parse(mockMvc.perform(get(url).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .read("$.data[0].id", String.class);

        mockMvc.perform(post(url).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"" + targetUserId + "\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(delete(url + "/" + shareId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(url).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void shareEndpointsRejectUserWithoutPermission() throws Exception {
        String agentToken = login(support.newUserInOrganization(support.newOrganization(), "AGENT").getEmail());
        String url = SHARES.formatted(projectId);

        mockMvc.perform(get(url).header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(post(url).header("Authorization", "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"" + targetUserId + "\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(url))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void shareOnForeignProjectReturnsNotFound() throws Exception {
        String otherAdmin = login(support.newUserInOrganization(support.newOrganization(), "ADMIN").getEmail());
        mockMvc.perform(get(SHARES.formatted(projectId)).header("Authorization", "Bearer " + otherAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void shareUnknownProjectReturnsNotFound() throws Exception {
        mockMvc.perform(get(SHARES.formatted(UUID.randomUUID())).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    private String createProject() throws Exception {
        String body = "{\"code\":\"PRJ-SHARE\",\"name\":\"Projet partage\",\"budget\":100,\"currency\":\"XOF\","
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
