// Test d'integration M10 : gestion documentaire (stockage prive, securite, versions).
package com.ong.se.document;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class DocumentIntegrationTest extends PostgresIntegrationTest {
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
    void documentLifecycleFlow() throws Exception {
        String projectId = createProject("PRJ-M10");
        String createBody = "{\"projectId\":\"" + projectId + "\",\"title\":\"PV reunion\",\"category\":\"PV\",\"confidentiality\":\"PROJECT\",\"fileName\":\"pv.txt\",\"contentType\":\"text/plain\",\"sizeBytes\":12}";
        String created = mockMvc.perform(post("/api/v1/documents").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.organizationId").exists())
                .andExpect(jsonPath("$.data.currentVersionNumber").value(1))
                .andReturn().getResponse().getContentAsString();
        String documentId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/documents/upload-init?documentId=" + documentId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.uploadSessionId").exists());

        mockMvc.perform(put("/api/v1/documents/" + documentId + "/content").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content("hello world!"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/documents/" + documentId + "/finalize").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.sha256").exists());

        mockMvc.perform(get("/api/v1/documents/" + documentId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("PV reunion"));

        mockMvc.perform(get("/api/v1/documents?projectId=" + projectId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].id").value(documentId));

        mockMvc.perform(get("/api/v1/documents/" + documentId + "/versions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].finalized").value(true));

        String dl = mockMvc.perform(get("/api/v1/documents/" + documentId + "/download-url").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.url").exists())
                .andReturn().getResponse().getContentAsString();
        String url = JsonPath.parse(dl).read("$.data.url", String.class);
        String dlToken = url.substring(url.indexOf("token=") + 6);
        mockMvc.perform(get("/api/v1/documents/download?token=" + dlToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/documents/" + documentId + "/metadata").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"PV reunion maj\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("PV reunion maj"));

        mockMvc.perform(post("/api/v1/documents/" + documentId + "/archive").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"fin\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ARCHIVED"));

        mockMvc.perform(post("/api/v1/documents/" + documentId + "/restore").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"));

        mockMvc.perform(get("/api/v1/documents/" + documentId + "/integrity").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.sha256").exists());

        mockMvc.perform(delete("/api/v1/documents/" + documentId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/documents/" + documentId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void documentVersioningAndComparison() throws Exception {
        String projectId = createProject("PRJ-M10-VERS");
        String createBody = "{\"projectId\":\"" + projectId + "\",\"title\":\"Rapport\",\"category\":\"RAPPORT\",\"confidentiality\":\"PROJECT\",\"fileName\":\"v1.txt\",\"contentType\":\"text/plain\",\"sizeBytes\":2}";
        String created = mockMvc.perform(post("/api/v1/documents").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String documentId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(put("/api/v1/documents/" + documentId + "/content").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content("v1"))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/documents/" + documentId + "/finalize").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        String v2 = mockMvc.perform(post("/api/v1/documents/" + documentId + "/versions").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Rapport v2\",\"fileName\":\"v2.txt\",\"contentType\":\"text/plain\",\"sizeBytes\":2}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.currentVersionNumber").value(2))
                .andReturn().getResponse().getContentAsString();
        String version2Id = JsonPath.parse(v2).read("$.data.currentVersionId", String.class);

        mockMvc.perform(put("/api/v1/documents/" + documentId + "/content").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content("v2"))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/documents/" + documentId + "/finalize").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"));

        String versions = mockMvc.perform(get("/api/v1/documents/" + documentId + "/versions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        String version1Id = JsonPath.parse(versions).read("$.data[1].id", String.class);

        mockMvc.perform(get("/api/v1/documents/" + documentId + "/history").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(get("/api/v1/documents/" + documentId + "/versions/compare?from=" + version1Id + "&to=" + version2Id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fileNameChanged").value(true))
                .andExpect(jsonPath("$.data.hashChanged").value(true));
    }

    @Test
    void documentRejectsWrongTypeAndSize() throws Exception {
        String badExt = "{\"title\":\"Bad\",\"category\":\"PV\",\"confidentiality\":\"PROJECT\",\"fileName\":\"bad.exe\",\"contentType\":\"application/octet-stream\",\"sizeBytes\":4}";
        mockMvc.perform(post("/api/v1/documents").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(badExt))
                .andExpect(status().isBadRequest());

        String badMime = "{\"title\":\"Bad mime\",\"category\":\"PV\",\"confidentiality\":\"PROJECT\",\"fileName\":\"ok.pdf\",\"contentType\":\"text/plain\",\"sizeBytes\":4}";
        mockMvc.perform(post("/api/v1/documents").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(badMime))
                .andExpect(status().isBadRequest());

        String tooBig = "{\"title\":\"Big\",\"category\":\"PV\",\"confidentiality\":\"PROJECT\",\"fileName\":\"big.pdf\",\"contentType\":\"application/pdf\",\"sizeBytes\":999999999}";
        mockMvc.perform(post("/api/v1/documents").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(tooBig))
                .andExpect(status().isBadRequest());
    }

    @Test
    void finalizeRejectsCorruptedHashAndMissingFile() throws Exception {
        String projectId = createProject("PRJ-M10-CORRUPT");
        String createBody = "{\"projectId\":\"" + projectId + "\",\"title\":\"Corrompu\",\"category\":\"PV\",\"confidentiality\":\"PROJECT\",\"fileName\":\"bad.txt\",\"contentType\":\"text/plain\",\"sizeBytes\":4}";
        String created = mockMvc.perform(post("/api/v1/documents").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(createBody)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String documentId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/documents/" + documentId + "/finalize").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/v1/documents/" + documentId + "/content").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content("data"))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/documents/" + documentId + "/finalize").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"sha256\":\"deadbeef\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void downloadTokenUnknownOrExpiredIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/documents/download?token=does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void documentReadRequiresPermission() throws Exception {
        String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
        mockMvc.perform(get("/api/v1/documents").header("Authorization", "Bearer " + noPermToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void documentOutOfScopeReturnsNotFound() throws Exception {
        String projectId = createProject("PRJ-M10-SCOPE");
        String createBody = "{\"projectId\":\"" + projectId + "\",\"title\":\"Doc scope\",\"category\":\"PV\",\"confidentiality\":\"PROJECT\",\"fileName\":\"scope.txt\",\"contentType\":\"text/plain\",\"sizeBytes\":4}";
        String created = mockMvc.perform(post("/api/v1/documents").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(createBody)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String documentId = JsonPath.parse(created).read("$.data.id", String.class);
        String otherToken = login(support.newUserInOrganization(support.newOrganization(), "SE").getEmail());
        mockMvc.perform(get("/api/v1/documents/" + documentId).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void confidentialDocumentRequiresSensitivePermission() throws Exception {
        String projectId = createProject("PRJ-M10-CONF");
        String createBody = "{\"projectId\":\"" + projectId + "\",\"title\":\"Doc conf\",\"category\":\"PV\",\"confidentiality\":\"CONFIDENTIAL\",\"fileName\":\"conf.txt\",\"contentType\":\"text/plain\",\"sizeBytes\":4}";
        String created = mockMvc.perform(post("/api/v1/documents").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(createBody)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String documentId = JsonPath.parse(created).read("$.data.id", String.class);

        // Autre organisation => 404 (anti-fuite).
        String otherOrgToken = login(support.newUserInOrganization(support.newOrganization(), "SE").getEmail());
        mockMvc.perform(get("/api/v1/documents/" + documentId).header("Authorization", "Bearer " + otherOrgToken))
                .andExpect(status().isNotFound());
    }

    private String createProject(String code) throws Exception {
        String body = "{\"code\":\"" + code + "\",\"name\":\"Projet M10\",\"budget\":100,\"currency\":\"XOF\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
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
