// Tests d'integration M7 : evaluations, workflow, recommandations, droits et exports.
package com.ong.se.evaluation;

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

@org.springframework.boot.test.context.SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@Transactional
class EvaluationIntegrationTest extends PostgresIntegrationTest {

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
    void fullWorkflowKeepsTraceabilityAndProducesRealExports() throws Exception {
        String projectId = createProject("PRJ-M7-FULL");
        String evaluationId = createEvaluation(projectId, "Evaluation finale", true);

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/start")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DRAFT"));
        // Transition interdite : un second demarrage n'est pas permis.
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/start")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/criteria")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"criterion\":\"PERTINENCE\",\"analysis\":\"Pertinent\",\"rating\":\"BON\","
                        + "\"ratingValue\":4,\"weight\":2,\"verificationSource\":\"Documents projet\","
                        + "\"justification\":\"Sources concordantes\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.weight").value(2))
                .andExpect(jsonPath("$.data.ratingValue").value(4.0));

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/methods")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"method\":\"Revue documentaire\",\"sampling\":\"Echantillon raisonne\","
                        + "\"description\":\"Analyse des pieces\",\"verificationSource\":\"Rapports\"}"))
                .andExpect(status().isCreated());

        String questionId = addQuestion(evaluationId, "{\"questionText\":\"Objectifs atteints ?\","
                + "\"criterion\":\"PERTINENCE\",\"responseType\":\"YES_NO\",\"required\":true,\"weight\":1.5}");

        // Les questions obligatoires doivent etre renseignees avant soumission.
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/evaluation-questions/" + questionId + "/response")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"responseText\":\"OUI\",\"responseJustification\":\"Verifie sur le terrain\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.answered").value(true));

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUBMITTED"));
        // Une evaluation soumise n'accepte plus de reponses.
        mockMvc.perform(post("/api/v1/evaluation-questions/" + questionId + "/response")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"responseText\":\"NON\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/approve")
                .header("Authorization", "Bearer " + validatorToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"comment\":\"Rapport conforme\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.validationComment").value("Rapport conforme"));

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/publish")
                .header("Authorization", "Bearer " + validatorToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"comment\":\"Diffusion validee\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.publishedAt").isNotEmpty());

        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/history")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(5))
                .andExpect(jsonPath("$.data[0].action").value("CREATED"))
                .andExpect(jsonPath("$.data[4].action").value("PUBLISHED"));

        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/report")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.weightedScore").value(4.0))
                .andExpect(jsonPath("$.data.criteria.length()").value(1))
                .andExpect(jsonPath("$.data.questions[0].answered").value(true))
                .andExpect(jsonPath("$.data.methods.length()").value(1))
                .andExpect(jsonPath("$.data.history.length()").value(5));

        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/report-versions")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].versionNumber").value(1));

        MvcResult json = mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/export?format=json")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn();
        assertThat(json.getResponse().getContentAsString()).contains("\"recommendations\"", "Evaluation finale");

        MvcResult csv = mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/export?format=csv")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        assertThat(csv.getResponse().getContentType()).contains("text/csv");
        assertThat(csv.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("Rapport d'evaluation", "Criteres", "Historique");

        MvcResult pdf = mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/export?format=pdf")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        byte[] pdfBytes = pdf.getResponse().getContentAsByteArray();
        assertThat(pdfBytes.length).isGreaterThan(500);
        assertThat(new String(pdfBytes, 0, 8, StandardCharsets.US_ASCII)).isEqualTo("%PDF-1.4");

        MvcResult docx = mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/export?format=docx")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        byte[] docxBytes = docx.getResponse().getContentAsByteArray();
        assertThat(docxBytes.length).isGreaterThan(1000);
        assertThat(docxBytes[0]).isEqualTo((byte) 'P');
        assertThat(docxBytes[1]).isEqualTo((byte) 'K');

        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/export?format=xlsx")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void submissionValidationsRejectAndResubmitLoop() throws Exception {
        String projectId = createProject("PRJ-M7-VALID");
        String evaluationId = createEvaluation(projectId, "Evaluation a valider", false);

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/criteria")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"criterion\":\"EFFICACITE\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/methods")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"method\":\"Entretiens\"}"))
                .andExpect(status().isCreated());
        String questionId = addQuestion(evaluationId, "{\"questionText\":\"Resultats obtenus ?\","
                + "\"responseType\":\"TEXT\",\"required\":true}");

        // Periode planifiee obligatoire.
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/v1/evaluations/" + evaluationId)
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"plannedStart\":\"2026-02-01\",\"plannedEnd\":\"2026-04-01\"}"))
                .andExpect(status().isOk());

        // Reponse obligatoire manquante.
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/evaluation-questions/" + questionId + "/response")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"responseText\":\"Resultats partiels\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Rejet : motif obligatoire et retour en brouillon.
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/reject")
                .header("Authorization", "Bearer " + validatorToken).contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/reject")
                .header("Authorization", "Bearer " + validatorToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Completer les preuves\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.rejectionReason").value("Completer les preuves"));

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/submit")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUBMITTED"));

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/approve")
                .header("Authorization", "Bearer " + validatorToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("APPROVED"));
        // Une evaluation approuvee n'est plus modifiable (retour arriere interdit).
        mockMvc.perform(patch("/api/v1/evaluations/" + evaluationId)
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Trop tard\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void evaluatorsAreAssignedAndLeadStaysSynchronized() throws Exception {
        String projectId = createProject("PRJ-M7-EQUIPE");
        String evaluationId = createEvaluation(projectId, "Evaluation equipe", true);

        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/evaluators")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].role").value("LEAD"))
                .andExpect(jsonPath("$.data[0].userId").value(owner.getId().toString()));

        User expert = support.newUserInOrganization(owner.getOrganization(), "SE");
        String evaluatorId = JsonPath.parse(mockMvc.perform(post("/api/v1/evaluations/" + evaluationId
                + "/evaluators").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"" + expert.getId() + "\",\"role\":\"EXPERT\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value("EXPERT"))
                .andReturn().getResponse().getContentAsString()).read("$.data.id", String.class);

        mockMvc.perform(patch("/api/v1/evaluations/" + evaluationId + "/evaluators/" + evaluatorId)
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"" + expert.getId() + "\",\"role\":\"LEAD\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("LEAD"));

        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.leadEvaluatorId").value(expert.getId().toString()));

        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/evaluators")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].role").value("LEAD"))
                .andExpect(jsonPath("$.data[1].role").value("MEMBER"))
                .andExpect(jsonPath("$.data[1].userId").value(owner.getId().toString()));

        mockMvc.perform(delete("/api/v1/evaluations/" + evaluationId + "/evaluators/" + evaluatorId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.leadEvaluatorId").value(nullValue()));
    }

    @Test
    void recommendationFollowUpRunsFromFindingToClosure() throws Exception {
        String projectId = createProject("PRJ-M7-RECO");
        String evaluationId = createEvaluation(projectId, "Evaluation recommandations", true);

        String findingId = addFinding(evaluationId, "{\"criterion\":\"EFFICACITE\","
                + "\"findingText\":\"Retards de mise en oeuvre\",\"description\":\"Retards recurrents\","
                + "\"analysis\":\"Cause logistique\",\"source\":\"Revue trimestrielle\",\"importance\":\"HIGH\"}");
        mockMvc.perform(post("/api/v1/findings/" + findingId + "/evidence")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reference\":\"PV-2026-01\",\"source\":\"Comite de suivi\",\"title\":\"PV\","
                        + "\"note\":\"Constat partage\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.documentId").value(nullValue()));

        String recommendationId = JsonPath.parse(mockMvc.perform(post("/api/v1/evaluations/"
                + evaluationId + "/recommendations").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"criterion\":\"EFFICACITE\",\"title\":\"Renforcer la logistique\","
                        + "\"description\":\"Plan d'action logistique\",\"proposedAction\":\"Recruter un logisticien\","
                        + "\"priority\":\"HIGH\",\"ownerId\":\"" + owner.getId() + "\",\"dueDate\":\"2026-01-15\","
                        + "\"findingId\":\"" + findingId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.findingId").value(findingId))
                .andExpect(jsonPath("$.data.overdue").value(true))
                .andReturn().getResponse().getContentAsString()).read("$.data.id", String.class);

        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId + "/findings")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].recommendationId").value(recommendationId));

        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/assign")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"ownerId\":\"" + owner.getId() + "\",\"dueDate\":\"2027-01-15\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.dueDate").value("2027-01-15"))
                .andExpect(jsonPath("$.data.overdue").value(false));

        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/progress")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"progressComment\":\"Commande passee\",\"progressPercent\":40,"
                        + "\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.progressPercent").value(40));

        // La cloture exige une verification prealable.
        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/close")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/implement")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"comment\":\"Logisticien recrute\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("IMPLEMENTED"))
                .andExpect(jsonPath("$.data.progressPercent").value(100));

        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/verify")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"verificationComment\":\"Mise en oeuvre conforme\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("VERIFIED"))
                .andExpect(jsonPath("$.data.verificationComment").value("Mise en oeuvre conforme"));

        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/close")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"comment\":\"Recommandation soldee\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.closureComment").value("Recommandation soldee"));

        mockMvc.perform(get("/api/v1/recommendations/" + recommendationId + "/updates")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(6))
                .andExpect(jsonPath("$.data[0].updateType").value("CREATED"))
                .andExpect(jsonPath("$.data[5].updateType").value("CLOSED"));

        mockMvc.perform(get("/api/v1/recommendations/summary?projectId=" + projectId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.closed").value(1))
                .andExpect(jsonPath("$.data.overdue").value(0));

        // Une recommandation cloturee est terminale.
        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/cancel")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Trop tard\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void recommendationValidationsAndTransitionsAreStrict() throws Exception {
        String projectId = createProject("PRJ-M7-RECO-VALID");
        String evaluationId = createEvaluation(projectId, "Evaluation controles", true);

        String recommendationId = JsonPath.parse(mockMvc.perform(post("/api/v1/evaluations/"
                + evaluationId + "/recommendations").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Reco controlee\",\"priority\":\"MEDIUM\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .read("$.data.id", String.class);

        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/progress")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"progressPercent\":120}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/progress")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"progressPercent\":50,\"status\":\"IMPLEMENTED\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/progress")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"progressPercent\":90,\"status\":\"VERIFIED\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/verify")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/cancel")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/cancel")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Devenu sans objet\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.cancelledReason").value("Devenu sans objet"));
        mockMvc.perform(post("/api/v1/recommendations/" + recommendationId + "/implement")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    @Test
    void criteriaQuestionsAndResponseTypesAreValidated() throws Exception {
        String projectId = createProject("PRJ-M7-QUESTIONS");
        String evaluationId = createEvaluation(projectId, "Evaluation questions", true);

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/criteria")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"criterion\":\"IMPACT\",\"ratingValue\":6}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/criteria")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"criterion\":\"IMPACT\",\"weight\":-1}"))
                .andExpect(status().isBadRequest());

        // Options obligatoires pour les listes deroulantes.
        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/questions")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"questionText\":\"Choix ?\",\"responseType\":\"SELECT\"}"))
                .andExpect(status().isBadRequest());

        String scaleId = addQuestion(evaluationId, "{\"questionText\":\"Satisfaction ?\","
                + "\"responseType\":\"SCALE\"}");
        mockMvc.perform(post("/api/v1/evaluation-questions/" + scaleId + "/response")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"responseValue\":150}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/evaluation-questions/" + scaleId + "/response")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"responseValue\":80}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.responseValue").value(80));

        String selectId = addQuestion(evaluationId, "{\"questionText\":\"Source ?\","
                + "\"responseType\":\"MULTI_SELECT\",\"options\":[\"A\",\"B\",\"C\"]}");
        mockMvc.perform(post("/api/v1/evaluation-questions/" + selectId + "/response")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"responseOptions\":[\"A\",\"Z\"]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/evaluation-questions/" + selectId + "/response")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"responseOptions\":[\"A\",\"C\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.responseOptions[0]").value("A"))
                .andExpect(jsonPath("$.data.responseOptions[1]").value("C"));

        String dateId = addQuestion(evaluationId, "{\"questionText\":\"Date de visite ?\","
                + "\"responseType\":\"DATE\"}");
        mockMvc.perform(post("/api/v1/evaluation-questions/" + dateId + "/response")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"responseText\":\"15/01/2026\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/evaluation-questions/" + dateId + "/response")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"responseText\":\"2026-01-15\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void permissionsAndProjectScopeAreEnforced() throws Exception {
        String projectId = createProject("PRJ-M7-SCOPE");
        String evaluationId = createEvaluation(projectId, "Evaluation perimetree", true);

        String noRoleToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
        mockMvc.perform(get("/api/v1/evaluations").header("Authorization", "Bearer " + noRoleToken))
                .andExpect(status().isForbidden());

        User supervisor = support.newUserInOrganization(owner.getOrganization(), "SUP");
        String supervisorToken = login(supervisor.getEmail());
        // SUP lit dans son perimetre mais ne cree pas.
        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId)
                .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/evaluations").header("Authorization", "Bearer " + supervisorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"projectId\":\"" + projectId + "\",\"type\":\"FINALE\",\"title\":\"Interdit\"}"))
                .andExpect(status().isForbidden());

        User foreigner = support.newOperationalUser();
        String foreignToken = login(foreigner.getEmail());
        mockMvc.perform(get("/api/v1/evaluations/" + evaluationId)
                .header("Authorization", "Bearer " + foreignToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/evaluations?projectId=" + projectId)
                .header("Authorization", "Bearer " + foreignToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/evaluations")
                .header("Authorization", "Bearer " + foreignToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty());
    }

    @Test
    void evaluationCannotReferenceAnotherEvaluationFinding() throws Exception {
        String projectId = createProject("PRJ-M7-CROSS");
        String evaluationId = createEvaluation(projectId, "Evaluation A", true);
        String otherEvaluationId = createEvaluation(projectId, "Evaluation B", true);
        String foreignFindingId = addFinding(otherEvaluationId, "{\"findingText\":\"Constat B\"}");

        mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/recommendations")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Reco croisee\",\"findingId\":\"" + foreignFindingId + "\"}"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String createEvaluation(String projectId, String title, boolean withLeadAndPeriod) throws Exception {
        String body = "{\"projectId\":\"" + projectId + "\",\"type\":\"FINALE\",\"title\":\"" + title + "\","
                + "\"objective\":\"Mesurer les resultats\",\"methodology\":\"Mixte\","
                + "\"scope\":\"Projet complet\""
                + (withLeadAndPeriod ? ",\"plannedStart\":\"2026-01-01\",\"plannedEnd\":\"2026-03-01\","
                        + "\"leadEvaluatorId\":\"" + owner.getId() + "\"" : "")
                + "}";
        String created = mockMvc.perform(post("/api/v1/evaluations").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PLANNED"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.parse(created).read("$.data.id", String.class);
    }

    private String addQuestion(String evaluationId, String body) throws Exception {
        return JsonPath.parse(mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/questions")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .read("$.data.id", String.class);
    }

    private String addFinding(String evaluationId, String body) throws Exception {
        return JsonPath.parse(mockMvc.perform(post("/api/v1/evaluations/" + evaluationId + "/findings")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .read("$.data.id", String.class);
    }

    private String createProject(String code) throws Exception {
        String body = "{\"code\":\"" + code + "\",\"name\":\"Projet M7\",\"budget\":100,\"currency\":\"XOF\","
                + "\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\","
                + "\"objectives\":[{\"type\":\"GENERAL\",\"text\":\"Obj\"}]}";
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
}
