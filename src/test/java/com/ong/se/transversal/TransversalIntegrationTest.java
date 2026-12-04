// Test d'integration M11 : services transversaux MVP.
package com.ong.se.transversal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class TransversalIntegrationTest extends PostgresIntegrationTest {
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
    void transversalFlow() throws Exception {
        mockMvc.perform(patch("/api/v1/settings").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"settings\":{\"app.name\":\"S&E\"}}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].key").exists());

        mockMvc.perform(put("/api/v1/settings/risk-matrix").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"scaleMax\":5,\"thresholds\":{\"LOW\":{\"max\":4}}}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.scaleMax").value(5));

        mockMvc.perform(put("/api/v1/notifications/preferences").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"preferences\":{\"email\":true}}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.preferences.email").value(true));

        String report = mockMvc.perform(post("/api/v1/reports/generate").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"PORTFOLIO\",\"format\":\"JSON\",\"filters\":{}}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andReturn().getResponse().getContentAsString();
        String reportId = JsonPath.parse(report).read("$.data.id", String.class);

        mockMvc.perform(get("/api/v1/reports/" + reportId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(reportId));

        mockMvc.perform(get("/api/v1/reports/" + reportId + "/download").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/reports/" + reportId + "/publish").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        MockMultipartFile file = new MockMultipartFile("file", "projects.csv", "text/csv", "name,code\nA,PRJ\n".getBytes());
        String imp = mockMvc.perform(multipart("/api/v1/imports/projects").file(file).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andReturn().getResponse().getContentAsString();
        String jobId = JsonPath.parse(imp).read("$.data.id", String.class);

        mockMvc.perform(get("/api/v1/imports/" + jobId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(jobId));

        mockMvc.perform(get("/api/v1/imports/" + jobId + "/errors").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.jobId").value(jobId));

        mockMvc.perform(get("/api/v1/exports/" + reportId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.jobId").value(reportId));
    }


    @Test
    void settingsRequirePermission() throws Exception {
        String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
        mockMvc.perform(get("/api/v1/settings").header("Authorization", "Bearer " + noPermToken))
                .andExpect(status().isForbidden());
    }

    private String login(String email) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(body).read("$.data.accessToken", String.class);
    }
}
