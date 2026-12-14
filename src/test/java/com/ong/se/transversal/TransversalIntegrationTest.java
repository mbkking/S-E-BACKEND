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
    private String reviewerToken;
    private AuthTestSupport support;

    @BeforeEach
    void setUp() throws Exception {
        support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
        var user = support.newUserWithRoles("ADMIN", "DIR", "COORD", "CP", "SE", "SUP", "AGENT", "FIN");
        token = login(user.getEmail());
        reviewerToken = login(support.newOperationalUserInOrganization(user.getOrganization()).getEmail());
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

        mockMvc.perform(post("/api/v1/reports/" + reportId + "/submit").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/reports/" + reportId + "/approve").header("Authorization", "Bearer " + reviewerToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"ok\"}"))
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
    void geoImportCsvFlow() throws Exception {
        MockMultipartFile regions = new MockMultipartFile("file", "regions.csv", "text/csv", "code,name\nR1,Region 1\n".getBytes());
        mockMvc.perform(multipart("/api/v1/imports/regions").file(regions).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUCCESS")).andExpect(jsonPath("$.data.acceptedRows").value(1));

        MockMultipartFile deps = new MockMultipartFile("file", "departments.csv", "text/csv", "regionCode,code,name\nR1,D1,Dep 1\n".getBytes());
        mockMvc.perform(multipart("/api/v1/imports/departments").file(deps).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUCCESS")).andExpect(jsonPath("$.data.acceptedRows").value(1));
    }

    @Test
    void settingsAreReadableByAnyAuthenticatedUserButWritesStayProtected() throws Exception {
        String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
        mockMvc.perform(get("/api/v1/settings").header("Authorization", "Bearer " + noPermToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());

        mockMvc.perform(get("/api/v1/settings/schema").header("Authorization", "Bearer " + noPermToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.key == 'ui.displayName')].type").value("string"))
                .andExpect(jsonPath("$.data[?(@.key == 'ui.digest')].defaultValue").value(false));

        mockMvc.perform(patch("/api/v1/settings").header("Authorization", "Bearer " + noPermToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"settings\":{\"ui.displayName\":\"Interdit\"}}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void reportOutOfScopeReturnsNotFound() throws Exception {
        String projectId = createProject("PRJ-M11-SCOPE");
        String report = mockMvc.perform(post("/api/v1/reports/generate").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"PROJECT\",\"projectId\":\"" + projectId + "\",\"format\":\"JSON\",\"filters\":{}}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String reportId = com.jayway.jsonpath.JsonPath.parse(report).read("$.data.id", String.class);
        String otherToken = login(support.newUserWithRolesInOrganization(support.newOrganization(),
                "ADMIN", "DIR", "COORD", "CP", "SE", "SUP", "AGENT", "FIN").getEmail());
        mockMvc.perform(get("/api/v1/reports/" + reportId).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    private String createProject(String code) throws Exception {
        String body = "{\"code\":\"" + code + "\",\"name\":\"Projet M11\",\"budget\":100,\"currency\":\"XOF\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
        String created = mockMvc.perform(post("/api/v1/projects").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.parse(created).read("$.data.id", String.class);
    }

    private String login(String email) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(body).read("$.data.accessToken", String.class);
    }
    @Test
    void geoImportRequiresFile() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/v1/imports/regions")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void geoImportRequiresAuthentication() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "regions.csv", "text/csv", "code,name\nR1,Region\n".getBytes());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/v1/imports/regions").file(file))
                .andExpect(status().isUnauthorized());
    }

}
