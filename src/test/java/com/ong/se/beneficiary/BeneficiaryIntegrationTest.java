// Tests d'integration M8 : beneficiaires, menages, inscriptions, interventions,
// doublons, fusion, comptages uniques, confidentialite et exports.
package com.ong.se.beneficiary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.ong.se.identity.AuthTestSupport;
import com.ong.se.identity.domain.User;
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
    private String validatorToken;
    private AuthTestSupport support;
    private User owner;
    private User validator;

    @BeforeEach
    void setUp() throws Exception {
        support = new AuthTestSupport(organizationRepository, userRepository, roleRepository,
                assignmentRepository, passwordEncoder);
        owner = support.newOperationalUser();
        validator = support.newOperationalUserInOrganization(owner.getOrganization());
        token = login(owner.getEmail());
        validatorToken = login(validator.getEmail());
    }

    @Test
    void fullLifecycleKeepsHistoryAndCountsUniqueBeneficiaries() throws Exception {
        String projectId = createProject("PRJ-M8-LIFE");

        String headId = createBeneficiary("Awa Traore", "1990-05-05", "F", "+22670000001",
                "PIECE-001", "DISABILITY", "Suivi medical");
        String memberId = createBeneficiary("Binta Traore", "2012-03-01", "F", "+22670000002",
                null, null, null);

        String householdId = createHousehold("HH-001", "Menage Traore", headId);
        String memberLinkId = addMember(householdId, memberId, "CHILD");

        mockMvc.perform(get("/api/v1/households/" + householdId + "/members")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].beneficiaryId").value(memberId))
                .andExpect(jsonPath("$.data[0].relationship").value("CHILD"));

        enroll(headId, projectId, "DIRECT", "INDIVIDUAL");
        enroll(memberId, projectId, "INDIRECT", "HOUSEHOLD_MEMBER");
        enroll(headId, projectId, "DIRECT", "INDIVIDUAL");

        String interventionId = createIntervention(projectId, headId, null, "DISTRIBUTION", "DIRECT",
                "2026-02-01", "10");
        workflow(interventionId, "SUBMITTED");
        workflow(interventionId, "VALIDATED");

        String householdInterventionId = createIntervention(projectId, null, householdId, "FORMATION",
                "INDIRECT", "2026-02-02", "1");
        workflow(householdInterventionId, "SUBMITTED");
        workflow(householdInterventionId, "VALIDATED");

        // Une seconde intervention pour le meme individu ne doit pas le compter deux fois.
        String secondInterventionId = createIntervention(projectId, headId, null, "DISTRIBUTION", "DIRECT",
                "2026-02-03", "5");
        workflow(secondInterventionId, "SUBMITTED");
        workflow(secondInterventionId, "VALIDATED");

        mockMvc.perform(get("/api/v1/beneficiaries/statistics/unique?projectId=" + projectId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scope").value("PROJECT"))
                .andExpect(jsonPath("$.data.directBeneficiaries").value(1))
                .andExpect(jsonPath("$.data.indirectBeneficiaries").value(1))
                .andExpect(jsonPath("$.data.uniqueBeneficiaries").value(2))
                .andExpect(jsonPath("$.data.totalIndividuals").value(2))
                .andExpect(jsonPath("$.data.households").value(1))
                .andExpect(jsonPath("$.data.householdMembers").value(1))
                .andExpect(jsonPath("$.data.rules.length()").value(5));

        mockMvc.perform(get("/api/v1/beneficiaries/" + headId + "/timeline")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Awa Traore"))
                .andExpect(jsonPath("$.data.enrollments.length()").value(1))
                .andExpect(jsonPath("$.data.interventions.length()").value(2))
                .andExpect(jsonPath("$.data.householdMemberships.length()").value(0))
                .andExpect(jsonPath("$.data.events[0].action").value("INTERVENTION_CREATED"));

        mockMvc.perform(get("/api/v1/beneficiaries/" + memberId + "/timeline")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.householdMemberships.length()").value(1))
                .andExpect(jsonPath("$.data.householdMemberships[0].relationship").value("CHILD"));

        mockMvc.perform(get("/api/v1/beneficiaries/" + headId + "/history")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].action").value("INTERVENTION_CREATED"));

        mockMvc.perform(get("/api/v1/beneficiaries/" + headId + "/projects")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].directIndirect").value("DIRECT"));

        // Cloture de l inscription puis sortie d un membre.
        mockMvc.perform(delete("/api/v1/beneficiaries/" + memberId + "/projects/"
                + enrollmentId(memberId, projectId))
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/households/" + householdId + "/members/" + memberLinkId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/households/" + householdId + "/timeline")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(0))
                .andExpect(jsonPath("$.data.events[0].action").value("MEMBER_CLOSED"));
    }

    @Test
    void duplicateCheckMergeAndHistoryAreNonDestructive() throws Exception {
        String projectId = createProject("PRJ-M8-DUP");
        String survivorId = createBeneficiary("Fatou Kone", "1988-07-12", "F", "+22675500001",
                "CNIB-777", null, null);
        String sourceId = createBeneficiary("Fatou Kone", "1988-07-12", "F", "+22675500001",
                "CNIB-777", null, null);

        MvcResult check = mockMvc.perform(post("/api/v1/beneficiaries/duplicate-check")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"beneficiaryId\":\"" + survivorId + "\",\"candidate\":{"
                        + "\"fullName\":\"Fatou Kone\",\"birthDate\":\"1988-07-12\",\"gender\":\"F\","
                        + "\"phone\":\"+22675500001\",\"nationalIdRef\":\"CNIB-777\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].beneficiaryId").value(sourceId))
                .andReturn();
        String caseId = JsonPath.parse(check.getResponse().getContentAsString())
                .read("$.data[0].caseId", String.class);
        assertThat(caseId).isNotBlank();

        mockMvc.perform(get("/api/v1/beneficiaries/duplicates?status=OPEN")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(caseId));

        enroll(survivorId, projectId, "DIRECT", "INDIVIDUAL");
        enroll(sourceId, projectId, "DIRECT", "INDIVIDUAL");

        mockMvc.perform(post("/api/v1/beneficiaries/duplicates/" + caseId + "/resolve")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"MERGE\",\"survivorId\":\"" + survivorId + "\","
                        + "\"note\":\"Meme personne verifiee sur le terrain\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"))
                .andExpect(jsonPath("$.data.resolution").value("MERGE"))
                .andExpect(jsonPath("$.data.survivorId").value(survivorId))
                .andExpect(jsonPath("$.data.mergedBeneficiaryId").value(sourceId));

        // La source reste consultable, marquee MERGED et reliee au survivant.
        mockMvc.perform(get("/api/v1/beneficiaries/" + sourceId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("MERGED"))
                .andExpect(jsonPath("$.data.mergedIntoId").value(survivorId));

        mockMvc.perform(get("/api/v1/beneficiaries/" + sourceId + "/history")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.action == 'MERGED')]").exists());

        // Les inscriptions sont reaffectees ou marquees MERGED, jamais supprimees.
        mockMvc.perform(get("/api/v1/beneficiaries/" + sourceId + "/projects")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("MERGED"));
        mockMvc.perform(get("/api/v1/beneficiaries/" + survivorId + "/projects")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].status").value("ACTIVE"));

        // Comptage unique : la source fusionnee n est plus comptee.
        mockMvc.perform(get("/api/v1/beneficiaries/statistics/unique?projectId=" + projectId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.uniqueBeneficiaries").value(1));
    }

    @Test
    void manualSignalAndDirectMergeAreAudited() throws Exception {
        String survivorId = createBeneficiary("Moussa Ouedraogo", "1979-01-01", "M", null, null, null, null);
        String sourceId = createBeneficiary("Moussa Ouedraogo", "1979-01-01", "M", null, null, null, null);

        String caseId = JsonPath.parse(mockMvc.perform(post("/api/v1/beneficiaries/duplicates/signal")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"beneficiaryId\":\"" + survivorId + "\",\"candidateBeneficiaryId\":\""
                        + sourceId + "\",\"note\":\"Signalement agent\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.score").isNumber())
                .andReturn().getResponse().getContentAsString()).read("$.data.id", String.class);

        mockMvc.perform(get("/api/v1/beneficiaries/duplicates/" + caseId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.beneficiaryId").value(survivorId));

        mockMvc.perform(post("/api/v1/beneficiaries/" + sourceId + "/merge")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"survivorId\":\"" + survivorId + "\",\"reason\":\"Fusion manuelle\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(survivorId))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        mockMvc.perform(get("/api/v1/beneficiaries/duplicates/" + caseId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"))
                .andExpect(jsonPath("$.data.resolution").value("MERGE"));

        // Une source deja fusionnee ne peut etre fusionnee de nouveau.
        mockMvc.perform(post("/api/v1/beneficiaries/" + sourceId + "/merge")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"survivorId\":\"" + survivorId + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void interventionWorkflowRejectsInvalidTransitions() throws Exception {
        String projectId = createProject("PRJ-M8-WORKFLOW");
        String beneficiaryId = createBeneficiary("Rasmata Sawadogo", "1995-09-09", "F", null, null, null, null);
        String interventionId = createIntervention(projectId, beneficiaryId, null, "DISTRIBUTION",
                "DIRECT", "2026-03-01", "3");

        mockMvc.perform(post("/api/v1/interventions/" + interventionId + "/validate")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/interventions/" + interventionId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUBMITTED"));
        mockMvc.perform(post("/api/v1/interventions/" + interventionId + "/validate")
                .header("Authorization", "Bearer " + validatorToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("VALIDATED"));
        mockMvc.perform(patch("/api/v1/interventions/" + interventionId)
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\":99}"))
                .andExpect(status().isConflict());

        String rejectedId = createIntervention(projectId, beneficiaryId, null, "DISTRIBUTION",
                "DIRECT", "2026-03-02", "1");
        mockMvc.perform(post("/api/v1/interventions/" + rejectedId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/interventions/" + rejectedId + "/reject")
                .header("Authorization", "Bearer " + validatorToken).contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/interventions/" + rejectedId + "/reject")
                .header("Authorization", "Bearer " + validatorToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Justificatif manquant\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("REJECTED"))
                .andExpect(jsonPath("$.data.rejectionReason").value("Justificatif manquant"));

        // Une intervention rejetee est corrigeable puis resoumettable.
        mockMvc.perform(patch("/api/v1/interventions/" + rejectedId)
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\":2}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.quantity").value(2.0));
        mockMvc.perform(post("/api/v1/interventions/" + rejectedId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUBMITTED"));

        mockMvc.perform(get("/api/v1/interventions/" + rejectedId + "/history")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.action == 'REJECTED')]").exists())
                .andExpect(jsonPath("$.data[?(@.action == 'SUBMITTED')]").exists());
    }

    @Test
    void permissionsScopeAndNomineeMaskingAreEnforced() throws Exception {
        String projectId = createProject("PRJ-M8-GUARD");
        String beneficiaryId = createBeneficiary("Aminata Diallo", "1992-02-02", "F", "+22678800001",
                "CNIB-123", "PREGNANCY", "Suivi prenatal");
        enroll(beneficiaryId, projectId, "DIRECT", "INDIVIDUAL");

        String noRoleToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
        mockMvc.perform(get("/api/v1/beneficiaries").header("Authorization", "Bearer " + noRoleToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/beneficiaries").header("Authorization", "Bearer " + noRoleToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Interdit\"}"))
                .andExpect(status().isForbidden());

        User foreigner = support.newOperationalUser();
        String foreignToken = login(foreigner.getEmail());
        mockMvc.perform(get("/api/v1/beneficiaries/" + beneficiaryId)
                .header("Authorization", "Bearer " + foreignToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/interventions?projectId=" + projectId)
                .header("Authorization", "Bearer " + foreignToken))
                .andExpect(status().isNotFound());

        // DIR lit sans droit nominatif : les champs sensibles sont masques.
        User director = support.newUserInOrganization(owner.getOrganization(), "DIR");
        String directorToken = login(director.getEmail());
        mockMvc.perform(get("/api/v1/beneficiaries/" + beneficiaryId)
                .header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("***"))
                .andExpect(jsonPath("$.data.phone").value(nullValue()))
                .andExpect(jsonPath("$.data.nationalIdRef").value(nullValue()))
                .andExpect(jsonPath("$.data.vulnerabilityCategory").value(nullValue()))
                .andExpect(jsonPath("$.data.nominativeRestricted").value(true))
                .andExpect(jsonPath("$.data.sensitiveRestricted").value(true));

        // Le proprietaire dispose des droits nominatif et sensible.
        mockMvc.perform(get("/api/v1/beneficiaries/" + beneficiaryId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Aminata Diallo"))
                .andExpect(jsonPath("$.data.vulnerabilityCategory").value("PREGNANCY"))
                .andExpect(jsonPath("$.data.nominativeRestricted").value(false));
    }

    @Test
    void exportsAreMaskedAccordingToRights() throws Exception {
        createBeneficiary("Salimata Bance", "1985-04-04", "F", "+22679900001", "CNIB-EXPORT",
                null, null);
        createHousehold("HH-EXP", "Menage Bance", null);

        MvcResult full = mockMvc.perform(get("/api/v1/beneficiaries/export")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(full.getResponse().getContentType()).contains("text/csv");
        assertThat(full.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("Salimata Bance", "CNIB-EXPORT");

        User director = support.newUserInOrganization(owner.getOrganization(), "DIR");
        String directorToken = login(director.getEmail());
        MvcResult masked = mockMvc.perform(get("/api/v1/beneficiaries/export")
                .header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andReturn();
        String maskedCsv = masked.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(maskedCsv).contains("***").doesNotContain("Salimata Bance", "CNIB-EXPORT");

        mockMvc.perform(get("/api/v1/households/export")
                .header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("text/csv")));
    }

    @Test
    void householdSplitAndTransferKeepLineage() throws Exception {
        String firstId = createBeneficiary("Adama Sanou", "1970-06-06", "M", null, null, null, null);
        String secondId = createBeneficiary("Awa Sanou", "1975-07-07", "F", null, null, null, null);
        String householdId = createHousehold("HH-SPLIT", "Menage Sanou", firstId);
        String firstLink = addMember(householdId, firstId, "HEAD");
        String secondLink = addMember(householdId, secondId, "SPOUSE");

        String targetId = JsonPath.parse(mockMvc.perform(post("/api/v1/households/" + householdId + "/split")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberIds\":[\"" + secondLink + "\"],\"newHouseholdCode\":\"HH-SPLIT-2\","
                        + "\"newHeadName\":\"Awa Sanou\",\"reason\":\"Separation des menages\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.movedMembers.length()").value(1))
                .andReturn().getResponse().getContentAsString())
                .read("$.data.targetHousehold.id", String.class);

        mockMvc.perform(get("/api/v1/households/" + householdId + "/lineage")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].eventType").value("SPLIT"))
                .andExpect(jsonPath("$.data[0].targetHouseholdId").value(targetId));

        mockMvc.perform(post("/api/v1/households/" + targetId + "/transfer-member")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\":\"" + firstLink + "\",\"targetHouseholdId\":\"" + targetId + "\","
                        + "\"reason\":\"Impossible car deja dans la cible\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/households/" + targetId + "/members")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].beneficiaryId").value(secondId));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String createBeneficiary(String fullName, String birthDate, String gender, String phone,
            String nationalIdRef, String vulnerabilityCategory, String vulnerabilityNotes) throws Exception {
        StringBuilder body = new StringBuilder("{\"fullName\":\"").append(fullName).append("\"");
        if (birthDate != null) {
            body.append(",\"birthDate\":\"").append(birthDate).append("\"");
        }
        if (gender != null) {
            body.append(",\"gender\":\"").append(gender).append("\"");
        }
        if (phone != null) {
            body.append(",\"phone\":\"").append(phone).append("\"");
        }
        if (nationalIdRef != null) {
            body.append(",\"nationalIdRef\":\"").append(nationalIdRef).append("\"");
        }
        if (vulnerabilityCategory != null) {
            body.append(",\"vulnerabilityCategory\":\"").append(vulnerabilityCategory).append("\"");
        }
        if (vulnerabilityNotes != null) {
            body.append(",\"vulnerabilityNotes\":\"").append(vulnerabilityNotes).append("\"");
        }
        body.append('}');
        return JsonPath.parse(mockMvc.perform(post("/api/v1/beneficiaries")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(body.toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString())
                .read("$.data.id", String.class);
    }

    private String createHousehold(String code, String headName, String headBeneficiaryId) throws Exception {
        String body = "{\"householdCode\":\"" + code + "\",\"headName\":\"" + headName + "\""
                + (headBeneficiaryId == null ? "" : ",\"headBeneficiaryId\":\"" + headBeneficiaryId + "\"")
                + "}";
        return JsonPath.parse(mockMvc.perform(post("/api/v1/households")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString())
                .read("$.data.id", String.class);
    }

    private String addMember(String householdId, String beneficiaryId, String relationship) throws Exception {
        return JsonPath.parse(mockMvc.perform(post("/api/v1/households/" + householdId + "/members")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"beneficiaryId\":\"" + beneficiaryId + "\",\"relationship\":\"" + relationship + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString())
                .read("$.data.id", String.class);
    }

    private void enroll(String beneficiaryId, String projectId, String directIndirect, String type)
            throws Exception {
        mockMvc.perform(post("/api/v1/beneficiaries/" + beneficiaryId + "/projects")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"projectId\":\"" + projectId + "\",\"directIndirect\":\"" + directIndirect
                        + "\",\"beneficiaryType\":\"" + type + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    private String enrollmentId(String beneficiaryId, String projectId) throws Exception {
        return JsonPath.parse(mockMvc.perform(get("/api/v1/beneficiaries/" + beneficiaryId + "/projects")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString())
                .read("$.data[0].id", String.class);
    }

    private String createIntervention(String projectId, String beneficiaryId, String householdId,
            String type, String directIndirect, String occurredAt, String quantity) throws Exception {
        StringBuilder body = new StringBuilder("{\"projectId\":\"").append(projectId).append("\",")
                .append("\"type\":\"").append(type).append("\",")
                .append("\"directIndirect\":\"").append(directIndirect).append("\",")
                .append("\"occurredAt\":\"").append(occurredAt).append("\",")
                .append("\"quantity\":").append(quantity).append(",")
                .append("\"unit\":\"kit\"");
        if (beneficiaryId != null) {
            body.append(",\"beneficiaryId\":\"").append(beneficiaryId).append("\"");
        }
        if (householdId != null) {
            body.append(",\"householdId\":\"").append(householdId).append("\"");
        }
        body.append('}');
        return JsonPath.parse(mockMvc.perform(post("/api/v1/interventions")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(body.toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString())
                .read("$.data.id", String.class);
    }

    private void workflow(String interventionId, String target) throws Exception {
        String action = "SUBMITTED".equals(target) ? "submit" : "validate";
        String auth = "SUBMITTED".equals(target) ? token : validatorToken;
        mockMvc.perform(post("/api/v1/interventions/" + interventionId + "/" + action)
                .header("Authorization", "Bearer " + auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(target));
    }

    private String createProject(String code) throws Exception {
        String body = "{\"code\":\"" + code + "\",\"name\":\"Projet M8\",\"budget\":100,\"currency\":\"XOF\","
                + "\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\","
                + "\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
        return JsonPath.parse(mockMvc.perform(post("/api/v1/projects")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString())
                .read("$.data.id", String.class);
    }

    private String login(String email) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.parse(body).read("$.data.accessToken", String.class);
    }
}
