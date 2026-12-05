// Test d'integration M8 : beneficiaires, menages et interventions MVP.
package com.ong.se.beneficiary;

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
class BeneficiaryIntegrationTest extends PostgresIntegrationTest {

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
        var admin = support.newUserWithRoles("ADMIN", "SE");
        token = login(admin.getEmail());
    }

    @Test
    void beneficiaryHouseholdInterventionFlow() throws Exception {
        String projectId = createProject("PRJ-M8");
        String ben = mockMvc.perform(post("/api/v1/beneficiaries").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"Benef Test\",\"gender\":\"F\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.fullName").value("Benef Test"))
                .andReturn().getResponse().getContentAsString();
        String beneficiaryId = JsonPath.parse(ben).read("$.data.id", String.class);

        mockMvc.perform(get("/api/v1/beneficiaries/" + beneficiaryId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(beneficiaryId));

        String hh = mockMvc.perform(post("/api/v1/households").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"householdCode\":\"HH-1\",\"headName\":\"Chef\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String householdId = JsonPath.parse(hh).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/households/" + householdId + "/members").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"beneficiaryId\":\"" + beneficiaryId + "\",\"relationship\":\"MEMBER\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/beneficiaries/" + beneficiaryId + "/projects").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"projectId\":\"" + projectId + "\",\"directIndirect\":\"DIRECT\"}"))
                .andExpect(status().isNoContent());

        String itv = mockMvc.perform(post("/api/v1/interventions").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"projectId\":\"" + projectId + "\",\"beneficiaryId\":\"" + beneficiaryId + "\",\"householdId\":\"" + householdId + "\",\"type\":\"FORMATION\",\"directIndirect\":\"DIRECT\",\"occurredAt\":\"2026-06-01\",\"quantity\":1,\"unit\":\"personne\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        String interventionId = JsonPath.parse(itv).read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/interventions/" + interventionId + "/validate").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("VALIDATED"));

        mockMvc.perform(get("/api/v1/beneficiaries/statistics/unique?projectId=" + projectId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.uniqueBeneficiaries").value(1));
    }


    @Test
    void beneficiaryReadRequiresPermission() throws Exception {
        String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
        mockMvc.perform(get("/api/v1/beneficiaries").header("Authorization", "Bearer " + noPermToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void beneficiaryStatsOutOfScopeReturnsNotFound() throws Exception {
        String projectId = createProject("PRJ-M8-SCOPE");
        String otherToken = login(support.newUserInOrganization(support.newOrganization(), "ADMIN").getEmail());
        mockMvc.perform(get("/api/v1/beneficiaries/statistics/unique?projectId=" + projectId).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void householdSplitTransferAndLineage() throws Exception {
        String b1 = JsonPath.parse(mockMvc.perform(post("/api/v1/beneficiaries").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"B1\",\"gender\":\"F\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).read("$.data.id", String.class);
        String b2 = JsonPath.parse(mockMvc.perform(post("/api/v1/beneficiaries").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"B2\",\"gender\":\"M\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).read("$.data.id", String.class);
        String hh = JsonPath.parse(mockMvc.perform(post("/api/v1/households").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"householdCode\":\"HH-S\",\"headName\":\"Chef\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).read("$.data.id", String.class);
        String m1 = JsonPath.parse(mockMvc.perform(post("/api/v1/households/" + hh + "/members").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"beneficiaryId\":\"" + b1 + "\",\"relationship\":\"HEAD\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).read("$.data.id", String.class);
        String m2 = JsonPath.parse(mockMvc.perform(post("/api/v1/households/" + hh + "/members").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"beneficiaryId\":\"" + b2 + "\",\"relationship\":\"MEMBER\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).read("$.data.id", String.class);

        String split = mockMvc.perform(post("/api/v1/households/" + hh + "/split").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"memberIds\":[\"" + m2 + "\"],\"newHouseholdCode\":\"HH-T\",\"newHeadName\":\"Chef2\",\"reason\":\"scission\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.targetHousehold.householdCode").value("HH-T"))
                .andReturn().getResponse().getContentAsString();
        String targetId = JsonPath.parse(split).read("$.data.targetHousehold.id", String.class);

        mockMvc.perform(get("/api/v1/households/" + hh + "/lineage").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].eventType").value("SPLIT"));

        mockMvc.perform(post("/api/v1/households/" + targetId + "/transfer-member").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"memberId\":\"" + JsonPath.parse(split).read("$.data.movedMembers[0].id", String.class) + "\",\"targetHouseholdId\":\"" + hh + "\",\"reason\":\"retour\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.householdId").value(hh));
    }

    private String createProject(String code) throws Exception {
        String body = "{\"code\":\"" + code + "\",\"name\":\"Projet M8\",\"budget\":100,\"currency\":\"XOF\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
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
    void householdSplitRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/households/00000000-0000-0000-0000-000000000000/split")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void householdTransferRejectsUnknownTarget() throws Exception {
        mockMvc.perform(post("/api/v1/households/00000000-0000-0000-0000-000000000000/transfer-member").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"memberId\":\"00000000-0000-0000-0000-000000000001\",\"targetHouseholdId\":\"00000000-0000-0000-0000-000000000002\"}"))
                .andExpect(status().isNotFound());
    }

}