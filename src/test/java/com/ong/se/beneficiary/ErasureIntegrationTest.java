// Test d'integration A1.7 : demandes d effacement/anonymisation (RBAC et flux complet).
package com.ong.se.beneficiary;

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
class ErasureIntegrationTest extends PostgresIntegrationTest {

    private static final String ERASURE = "/api/v1/privacy/erasure-requests";

    @Autowired private MockMvc mockMvc;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleAssignmentRepository assignmentRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private AuthTestSupport support;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
        adminToken = login(support.newUserWithRoles("ADMIN", "SE").getEmail());
    }

    @Test
    void erasureFlowRequiresUserManagePermission() throws Exception {
        String beneficiaryId = createBeneficiary("Benef A effacer");

        String created = mockMvc.perform(post(ERASURE).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"subjectType\":\"BENEFICIARY\",\"subjectId\":\"" + beneficiaryId + "\",\"reason\":\"RGPD\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        String requestId = JsonPath.parse(created).read("$.data.id", String.class);

        mockMvc.perform(get(ERASURE).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(requestId));

        mockMvc.perform(post(ERASURE + "/" + requestId + "/execute").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        mockMvc.perform(post(ERASURE + "/" + requestId + "/approve").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(post(ERASURE + "/" + requestId + "/execute").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EXECUTED"));

        mockMvc.perform(get("/api/v1/beneficiaries/" + beneficiaryId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value(org.hamcrest.Matchers.startsWith("ANONYMIZED-")));
    }

    @Test
    void erasureEndpointsRejectUserWithoutPermission() throws Exception {
        String dirToken = login(support.newUserWithRole("DIR").getEmail());

        mockMvc.perform(get(ERASURE).header("Authorization", "Bearer " + dirToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(post(ERASURE).header("Authorization", "Bearer " + dirToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"subjectType\":\"BENEFICIARY\",\"subjectId\":\"" + UUID.randomUUID() + "\",\"reason\":\"x\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(ERASURE))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void erasureUnknownRequestReturnsNotFound() throws Exception {
        mockMvc.perform(post(ERASURE + "/" + UUID.randomUUID() + "/approve")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private String createBeneficiary(String fullName) throws Exception {
        String created = mockMvc.perform(post("/api/v1/beneficiaries").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"" + fullName + "\",\"gender\":\"F\"}"))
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
