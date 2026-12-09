// Test d'integration M1/A2.2 : partenaires et liens projet-partenaire (RBAC et perimetre).
package com.ong.se.project;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class PartnerIntegrationTest extends PostgresIntegrationTest {

    private static final String PROJECT_PARTNERS = "/api/v1/projects/%s/partners";

    @Autowired private MockMvc mockMvc;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleAssignmentRepository assignmentRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private AuthTestSupport support;
    private String adminToken;
    private String projectId;
    private com.ong.se.organization.domain.Organization adminOrganization;

    @BeforeEach
    void setUp() throws Exception {
        support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
        var admin = support.newOperationalUser();
        adminToken = login(admin.getEmail());
        adminOrganization = admin.getOrganization();
        projectId = createProject();
    }

    @Test
    void partnerAndProjectLinkLifecycle() throws Exception {
        String created = mockMvc.perform(post("/api/v1/partners").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Fonds Solidaire\",\"contactEmail\":\"contact@fonds.test\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Fonds Solidaire"))
                .andExpect(jsonPath("$.data.active").value(true))
                .andReturn().getResponse().getContentAsString();
        String partnerId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(get("/api/v1/partners").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(partnerId));

        mockMvc.perform(get("/api/v1/partners/" + partnerId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contactEmail").value("contact@fonds.test"));

        mockMvc.perform(patch("/api/v1/partners/" + partnerId).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"contactEmail\":\"nouveau@fonds.test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contactEmail").value("nouveau@fonds.test"));

        mockMvc.perform(post(PROJECT_PARTNERS.formatted(projectId)).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"partnerId\":\"" + partnerId + "\",\"role\":\"BAILLEUR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.partnerId").value(partnerId))
                .andExpect(jsonPath("$.data.role").value("BAILLEUR"));

        mockMvc.perform(get(PROJECT_PARTNERS.formatted(projectId)).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(put(PROJECT_PARTNERS.formatted(projectId)).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"partners\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void projectPartnerWriteRejectsUserWithoutPermission() throws Exception {
        // Meme organisation que le projet : isole le refus de droit (403) du perimetre (404).
        String agentToken = login(support.newUserInOrganization(adminOrganization, "AGENT").getEmail());
        String partnerId = createPartner();
        String url = PROJECT_PARTNERS.formatted(projectId);

        // AGENT dispose de project:read mais pas de project:update.
        mockMvc.perform(get(url).header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk());

        mockMvc.perform(post(url).header("Authorization", "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"partnerId\":\"" + partnerId + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(post("/api/v1/partners").header("Authorization", "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Partenaire refuse\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/partners"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void projectPartnersOnForeignProjectReturnNotFound() throws Exception {
        // Regression M1-A1 : sans perimetre, un admin d'une autre organisation obtenait 200/204.
        String foreignAdmin = login(support.newOperationalUserInOrganization(support.newOrganization()).getEmail());
        String partnerId = createPartner();
        String url = PROJECT_PARTNERS.formatted(projectId);

        mockMvc.perform(get(url).header("Authorization", "Bearer " + foreignAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(post(url).header("Authorization", "Bearer " + foreignAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"partnerId\":\"" + partnerId + "\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(put(url).header("Authorization", "Bearer " + foreignAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"partners\":[{\"partnerId\":\"" + partnerId + "\"}]}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete(url + "/" + partnerId).header("Authorization", "Bearer " + foreignAdmin))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownProjectOrPartnerReturnNotFound() throws Exception {
        mockMvc.perform(get(PROJECT_PARTNERS.formatted(UUID.randomUUID()))
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/partners/" + UUID.randomUUID())
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(post(PROJECT_PARTNERS.formatted(projectId)).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"partnerId\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void partnerCodeIsUniqueWithinOrganizationOnly() throws Exception {
        String code = "PART-" + UUID.randomUUID().toString().substring(0, 6);
        String created = mockMvc.perform(post("/api/v1/partners").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + code + "\",\"name\":\"Partenaire codé\",\"type\":\"IMPLEMENTATION\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value(code))
                .andExpect(jsonPath("$.data.type").value("IMPLEMENTATION"))
                .andReturn().getResponse().getContentAsString();
        String partnerId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(get("/api/v1/partners").header("Authorization", "Bearer " + adminToken)
                .param("type", "IMPLEMENTATION").param("q", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.id == '" + partnerId + "')]").value(hasSize(1)));

        mockMvc.perform(post("/api/v1/partners").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + code.toLowerCase() + "\",\"name\":\"Doublon\"}"))
                .andExpect(status().isConflict());

        // Le meme code reste disponible dans une autre organisation.
        String foreignAdmin = login(support.newOperationalUserInOrganization(support.newOrganization()).getEmail());
        mockMvc.perform(post("/api/v1/partners").header("Authorization", "Bearer " + foreignAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + code + "\",\"name\":\"Partenaire autre organisation\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void partnerArchiveIsBlockedWhileLinkedToOpenProject() throws Exception {
        String code = "PART-" + UUID.randomUUID().toString().substring(0, 6);
        String created = mockMvc.perform(post("/api/v1/partners").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + code + "\",\"name\":\"Partenaire lié\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String partnerId = JsonPath.parse(created).read("$.data.id", String.class);

        String url = PROJECT_PARTNERS.formatted(projectId);
        mockMvc.perform(post(url).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"partnerId\":\"" + partnerId + "\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/partners/" + partnerId + "/archive").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Inactif\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(delete(url + "/" + partnerId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/partners/" + partnerId + "/archive").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Inactif\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false))
                .andExpect(jsonPath("$.data.archiveReason").value("Inactif"));

        mockMvc.perform(post("/api/v1/partners/" + partnerId + "/restore").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));
    }

    @Test
    void partnerIsScopedToCallerOrganization() throws Exception {
        String code = "PART-" + UUID.randomUUID().toString().substring(0, 6);
        String created = mockMvc.perform(post("/api/v1/partners").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + code + "\",\"name\":\"Partenaire privé\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String partnerId = JsonPath.parse(created).read("$.data.id", String.class);

        String foreignAdmin = login(support.newOperationalUserInOrganization(support.newOrganization()).getEmail());

        mockMvc.perform(get("/api/v1/partners/" + partnerId).header("Authorization", "Bearer " + foreignAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(get("/api/v1/partners").header("Authorization", "Bearer " + foreignAdmin).param("q", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));

        mockMvc.perform(patch("/api/v1/partners/" + partnerId).header("Authorization", "Bearer " + foreignAdmin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Intrusion\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void partnerTypeAliasesAndTypeOptionsAreExposed() throws Exception {
        mockMvc.perform(get("/api/v1/partners/types").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == 'IMPLEMENTATION')]").isNotEmpty());

        mockMvc.perform(post("/api/v1/partners").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"ONG Partenaire\",\"type\":\"ONG\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("IMPLEMENTATION"));

        mockMvc.perform(post("/api/v1/partners").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"NGO Partenaire\",\"type\":\"NGO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("IMPLEMENTATION"));
    }

    private String createPartner() throws Exception {
        String created = mockMvc.perform(post("/api/v1/partners").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Partenaire test\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(created).read("$.data.id", String.class);
    }

    private String createProject() throws Exception {
        String body = "{\"code\":\"PRJ-PARTNER\",\"name\":\"Projet partenaires\",\"budget\":100,\"currency\":\"XOF\","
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
