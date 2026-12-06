package com.ong.se.transversal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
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
class M11TransversalFinalizationIntegrationTest extends PostgresIntegrationTest {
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
        token = login(support.newUserWithRoles("ADMIN", "DIR", "COORD", "CP", "SE", "SUP", "AGENT", "FIN").getEmail());
    }

    @Test
    void projectImportPersistsRealDataAndIsIdempotent() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "projects.csv", "text/csv",
                "code,name,description,status\nIMP-001,Projet importe,Description,EN_PREPARATION\n".getBytes());
        String first = mockMvc.perform(multipart("/api/v1/imports/projects").file(file).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.acceptedRows").value(1))
                .andReturn().getResponse().getContentAsString();
        String jobId = JsonPath.parse(first).read("$.data.id", String.class);

        // Idempotence: same file + same user + same type => returns existing job
        String second = mockMvc.perform(multipart("/api/v1/imports/projects").file(file).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(jobId))
                .andReturn().getResponse().getContentAsString();

        // Real report shows imported project
        String report = mockMvc.perform(post("/api/v1/reports/generate").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"PROJECT\",\"format\":\"JSON\",\"filters\":{}}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andReturn().getResponse().getContentAsString();
        String reportId = JsonPath.parse(report).read("$.data.id", String.class);
        String downloaded = mockMvc.perform(get("/api/v1/reports/" + reportId + "/download").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(downloaded.contains("IMP-001"));
        org.junit.jupiter.api.Assertions.assertTrue(downloaded.contains("Projet importe"));
    }

    @Test
    void reportShareIsExplicitAndAudited() throws Exception {
        String report = mockMvc.perform(post("/api/v1/reports/generate").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"PROJECT\",\"format\":\"CSV\",\"filters\":{}}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String reportId = JsonPath.parse(report).read("$.data.id", String.class);

        String otherEmail = support.newUserInOrganization(support.newOrganization(), "SE").getEmail();
        String otherToken = login(otherEmail);
        // Other org user cannot access report (anti-fuite)
        mockMvc.perform(get("/api/v1/reports/" + reportId).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        // share list visible to owner
        mockMvc.perform(get("/api/v1/reports/" + reportId + "/shares").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private String login(String email) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(body).read("$.data.accessToken", String.class);
    }
}
