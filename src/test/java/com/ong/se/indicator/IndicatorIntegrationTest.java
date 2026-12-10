// Test d'integration M3 : indicateurs, cibles, desagregations, realisations, workflow, calculs et statistiques.
package com.ong.se.indicator;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class IndicatorIntegrationTest extends PostgresIntegrationTest {

	@Autowired private MockMvc mockMvc;
	@Autowired private OrganizationRepository organizationRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRoleAssignmentRepository assignmentRepository;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private ProjectRefRepository projectRepository;

	private String token;
	private String validatorToken;
	private User declarant;
	private User validator;
	private AuthTestSupport support;
	private ProjectRef project;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
		declarant = support.newOperationalUser();
		Organization org = declarant.getOrganization();
		validator = support.newOperationalUserInOrganization(org);
		token = login(declarant.getEmail());
		validatorToken = login(validator.getEmail());
		project = projectRepository.save(new ProjectRef(org, "P-" + UUID.randomUUID().toString().substring(0, 6),
				"Projet M3"));
	}

	// -------------------------------------------------------------------------
	// Cycle de vie complet
	// -------------------------------------------------------------------------

	@Test
	void indicatorLifecycle() throws Exception {
		String create = mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"IND-1\","
						+ "\"title\":\"Indicateur 1\",\"definition\":\"Part des beneficiaires\","
						+ "\"type\":\"PERCENTAGE\",\"level\":\"OUTPUT\",\"unit\":\"%\",\"baseline\":10.0,"
						+ "\"baselineDate\":\"2026-12-31\",\"frequency\":\"ANNUAL\",\"direction\":\"INCREASE\","
						+ "\"calculationMethod\":\"SUM_VALIDATED\",\"source\":\"Enquete\","
						+ "\"meansOfVerification\":\"Rapport annuel\",\"managerId\":\"" + declarant.getId() + "\","
						+ "\"status\":\"ACTIVE\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.code").value("IND-1"))
				.andExpect(jsonPath("$.data.type").value("PERCENTAGE"))
				.andExpect(jsonPath("$.data.meansOfVerification").value("Rapport annuel"))
				.andExpect(jsonPath("$.data.managerId").value(declarant.getId().toString()))
				.andExpect(jsonPath("$.data.status").value("ACTIVE"))
				.andExpect(jsonPath("$.data.calculationVersion").value(1))
				.andReturn().getResponse().getContentAsString();
		String indId = JsonPath.parse(create).read("$.data.id", String.class);

		mockMvc.perform(get("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.baselineDate").value("2026-12-31"))
				.andExpect(jsonPath("$.data.definition").value("Part des beneficiaires"));

		mockMvc.perform(get("/api/v1/indicators").header("Authorization", "Bearer " + token)
				.param("projectId", project.getId().toString()).param("type", "PERCENTAGE").param("status", "ACTIVE")
				.param("managerId", declarant.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].id").value(indId));

		// Modification du titre puis changement de methode : la version de calcul avance.
		mockMvc.perform(patch("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\":\"Indicateur 1 mod\",\"calculationMethod\":\"AVERAGE_VALIDATED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.title").value("Indicateur 1 mod"))
				.andExpect(jsonPath("$.data.calculationVersion").value(2));

		// Cible 2027.
		String target = mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\","
						+ "\"periodEnd\":\"2027-12-31\",\"targetValue\":100.0}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.targetValue").value(100.0))
				.andReturn().getResponse().getContentAsString();
		String targetId = JsonPath.parse(target).read("$.data.id", String.class);

		// Chevauchement meme granularite refuse.
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-06-01\","
						+ "\"periodEnd\":\"2027-12-31\",\"targetValue\":50.0}"))
				.andExpect(status().isConflict());

		// Cible 2028 : la cible 2027 n'est pas ecrasee.
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2028-01-01\","
						+ "\"periodEnd\":\"2028-12-31\",\"targetValue\":150.0}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.targetValue").value(150.0));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(2))
				.andExpect(jsonPath("$.data[0].targetValue").value(100.0))
				.andExpect(jsonPath("$.data[1].targetValue").value(150.0));

		// Desagregation.
		String disaggregation = mockMvc.perform(post("/api/v1/indicators/" + indId + "/disaggregations")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dimension\":\"sexe\",\"valuesJson\":\"[\\\"H\\\",\\\"F\\\"]\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.dimension").value("sexe"))
				.andReturn().getResponse().getContentAsString();
		String disaggregationId = JsonPath.parse(disaggregation).read("$.data.id", String.class);

		mockMvc.perform(patch("/api/v1/indicators/" + indId + "/disaggregations/" + disaggregationId)
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"valuesJson\":\"[\\\"Homme\\\",\\\"Femme\\\"]\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.valuesJson").value("[\"Homme\",\"Femme\"]"));

		// Realisation soumise par le declarant.
		String real = mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"value\":80.0,\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\","
						+ "\"source\":\"manuel\",\"justification\":\"Rapport terrain\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("SUBMITTED"))
				.andExpect(jsonPath("$.data.justification").value("Rapport terrain"))
				.andExpect(jsonPath("$.data.submittedBy").value(declarant.getId().toString()))
				.andReturn().getResponse().getContentAsString();
		String realId = JsonPath.parse(real).read("$.data.id", String.class);

		// Correction avant validation : la realisation repasse en SUBMITTED.
		mockMvc.perform(patch("/api/v1/realisations/" + realId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"value\":85.0}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.value").value(85.0))
				.andExpect(jsonPath("$.data.status").value("SUBMITTED"));

		// Separation des taches : le declarant ne peut pas valider sa propre realisation.
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail", containsString("Séparation des tâches")));

		// Validation par un second utilisateur habilite.
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate")
				.header("Authorization", "Bearer " + validatorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("VALIDATED"))
				.andExpect(jsonPath("$.data.validatedBy").value(validator.getId().toString()));

		// Donnee validee immuable.
		mockMvc.perform(patch("/api/v1/realisations/" + realId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"value\":99.0}"))
				.andExpect(status().isConflict());

		// Performance directionnelle INCREASE : 85 / 100 * 100 = 85.
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance").header("Authorization", "Bearer " + token)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.validatedRealisation").value(85.0))
				.andExpect(jsonPath("$.data.target").value(100.0))
				.andExpect(jsonPath("$.data.achievementRate").value(85.0))
				.andExpect(jsonPath("$.data.gap").value(-15.0))
				.andExpect(jsonPath("$.data.status").value("CALCULATED"))
				.andExpect(jsonPath("$.data.favourable").value(false));

		// Statistiques : global + par periode.
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/statistics").header("Authorization", "Bearer " + token)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.overall.achievementRate").value(85.0))
				.andExpect(jsonPath("$.data.byPeriod.length()").value(2));

		// Aucun resultat de cadre logique lie.
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/results").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(0));

		// Historique complet.
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/history").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(9))
				.andExpect(jsonPath("$.data[*].action", hasItem("INDICATOR_CREATED")))
				.andExpect(jsonPath("$.data[*].action", hasItem("INDICATOR_UPDATED")))
				.andExpect(jsonPath("$.data[*].action", hasItem("INDICATOR_TARGET_CREATED")))
				.andExpect(jsonPath("$.data[*].action", hasItem("INDICATOR_DISAGGREGATION_ADDED")))
				.andExpect(jsonPath("$.data[*].action", hasItem("INDICATOR_DISAGGREGATION_UPDATED")))
				.andExpect(jsonPath("$.data[*].action", hasItem("INDICATOR_REALISATION_CORRECTED")))
				.andExpect(jsonPath("$.data[*].action", hasItem("INDICATOR_REALISATION_VALIDATED")));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/export").header("Authorization", "Bearer " + token)
				.param("format", "json"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(indId));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/export").header("Authorization", "Bearer " + token)
				.param("format", "pdf"))
				.andExpect(status().isBadRequest());

		// Desactivation de la cible.
		mockMvc.perform(delete("/api/v1/targets/" + targetId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data[0].active").value(false));
	}

	// -------------------------------------------------------------------------
	// Calculs directionnels et cas limites
	// -------------------------------------------------------------------------

	@Test
	void decreaseIndicatorUsesInverseAchievementRateAndProgression() throws Exception {
		String indId = createIndicator("IND-DEC", "kg", "DECREASE", "100.0");
		createTarget(indId, "2027-01-01", "2027-12-31", "20.0", null, null);
		String realId = createRealisation(indId, "25.0", "2027-01-01", "2027-12-31", null, null);
		validate(realId);

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance").header("Authorization", "Bearer " + token)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.direction").value("DECREASE"))
				.andExpect(jsonPath("$.data.achievementRate").value(80.0))
				.andExpect(jsonPath("$.data.gap").value(5.0))
				.andExpect(jsonPath("$.data.progression").value(93.75))
				.andExpect(jsonPath("$.data.favourable").value(false));
	}

	@Test
	void zeroOrMissingTargetReturnsNotApplicableWithoutDivisionByZero() throws Exception {
		String indId = createIndicator("IND-ZERO", "%", "INCREASE", null);
		createTarget(indId, "2027-01-01", "2027-12-31", "0.0", null, null);
		String realId = createRealisation(indId, "10.0", "2027-01-01", "2027-12-31", null, null);
		validate(realId);

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance").header("Authorization", "Bearer " + token)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.target").value(0.0))
				.andExpect(jsonPath("$.data.achievementRate").value(nullValue()))
				.andExpect(jsonPath("$.data.status").value("N/A"));
	}

	@Test
	void performanceWithoutTargetOrRealisationIsNotApplicable() throws Exception {
		String indId = createIndicator("IND-EMPTY", "%", "INCREASE", null);
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.validatedRealisation").value(0))
				.andExpect(jsonPath("$.data.target").value(nullValue()))
				.andExpect(jsonPath("$.data.achievementRate").value(nullValue()))
				.andExpect(jsonPath("$.data.status").value("N/A"));
	}

	@Test
	void nullAndInvalidValuesAreRejected() throws Exception {
		// Unite obligatoire.
		mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"IND-NULL\",\"title\":\"Sans unite\"}"))
				.andExpect(status().isBadRequest());

		String indId = createIndicator("IND-VAL", "%", "INCREASE", null);

		// Valeur de cible nulle.
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\"}"))
				.andExpect(status().isBadRequest());

		// Valeur de realisation nulle.
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\"}"))
				.andExpect(status().isBadRequest());

		// Periode absente.
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"value\":1.0}"))
				.andExpect(status().isBadRequest());

		// Periode inversee.
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"value\":1.0,\"periodStart\":\"2027-12-31\",\"periodEnd\":\"2027-01-01\"}"))
				.andExpect(status().isBadRequest());

		// Methode de calcul inconnue.
		mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"IND-BAD\",\"title\":\"Bad\","
						+ "\"unit\":\"%\",\"calculationMethod\":\"DIVIDE_BY_ZERO\"}"))
				.andExpect(status().isBadRequest());

		// Statut inconnu.
		mockMvc.perform(patch("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DELETED\"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void multipleTargetsArePreservedPerPeriodAndDisaggregation() throws Exception {
		String indId = createIndicator("IND-MULTI", "%", "INCREASE", null);
		String disaggregationId = createDisaggregation(indId, "region");

		createTarget(indId, "2027-01-01", "2027-12-31", "100.0", null, null);
		createTarget(indId, "2028-01-01", "2028-12-31", "200.0", null, null);
		// Meme periode mais desagregation differente : autorise.
		createTarget(indId, "2027-01-01", "2027-12-31", "60.0", disaggregationId, "Nord");
		createTarget(indId, "2027-01-01", "2027-12-31", "40.0", disaggregationId, "Sud");

		// Meme periode, meme desagregation : refuse.
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\","
						+ "\"targetValue\":10.0,\"disaggregationId\":\"" + disaggregationId + "\","
						+ "\"disaggregationValue\":\"Nord\"}"))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(4));
	}

	@Test
	void realisationsOverlapIsRejectedExceptAcrossDisaggregation() throws Exception {
		String indId = createIndicator("IND-OVL", "%", "INCREASE", null);
		String disaggregationId = createDisaggregation(indId, "sexe");
		createRealisation(indId, "10.0", "2027-01-01", "2027-12-31", null, null);

		mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"value\":5.0,\"periodStart\":\"2027-06-01\",\"periodEnd\":\"2027-12-31\"}"))
				.andExpect(status().isConflict());

		// Desagregation differente : autorise.
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"value\":5.0,\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\","
						+ "\"disaggregationId\":\"" + disaggregationId + "\",\"disaggregationValue\":\"F\"}"))
				.andExpect(status().isCreated());
	}

	// -------------------------------------------------------------------------
	// Workflow : rejet, correction et separation des taches
	// -------------------------------------------------------------------------

	@Test
	void rejectionRequiresReasonAndAllowsCorrection() throws Exception {
		String indId = createIndicator("IND-REJ", "%", "INCREASE", null);
		String realId = createRealisation(indId, "10.0", "2027-01-01", "2027-12-31", null, null);

		mockMvc.perform(post("/api/v1/realisations/" + realId + "/reject")
				.header("Authorization", "Bearer " + validatorToken)
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/v1/realisations/" + realId + "/reject")
				.header("Authorization", "Bearer " + validatorToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Source non verifiee\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("REJECTED"))
				.andExpect(jsonPath("$.data.rejectionReason").value("Source non verifiee"));

		// Correction apres rejet : retour en SUBMITTED.
		mockMvc.perform(patch("/api/v1/realisations/" + realId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"value\":12.0,\"justification\":\"Source corrigee\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("SUBMITTED"))
				.andExpect(jsonPath("$.data.value").value(12.0))
				.andExpect(jsonPath("$.data.rejectionReason").value(nullValue()));

		// Rejet par le declarant refuse (separation des taches).
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/reject")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Auto-rejet\"}"))
				.andExpect(status().isConflict());
	}

	@Test
	void validateRequiresSubmittedStatus() throws Exception {
		String indId = createIndicator("IND-WF", "%", "INCREASE", null);
		String realId = createRealisation(indId, "10.0", "2027-01-01", "2027-12-31", null, null);
		validate(realId);

		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate")
				.header("Authorization", "Bearer " + validatorToken))
				.andExpect(status().isConflict());
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/reject")
				.header("Authorization", "Bearer " + validatorToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"tardif\"}"))
				.andExpect(status().isConflict());
	}

	// -------------------------------------------------------------------------
	// Desagregations, statistiques et agregations
	// -------------------------------------------------------------------------

	@Test
	void disaggregationStatisticsAndDeletionGuard() throws Exception {
		String indId = createIndicator("IND-STAT", "%", "INCREASE", null);
		String disaggregationId = createDisaggregation(indId, "sexe");
		createTarget(indId, "2027-01-01", "2027-12-31", "100.0", null, null);
		createTarget(indId, "2027-01-01", "2027-12-31", "60.0", disaggregationId, "H");
		createTarget(indId, "2027-01-01", "2027-12-31", "40.0", disaggregationId, "F");

		String realH = createRealisation(indId, "50.0", "2027-01-01", "2027-12-31", disaggregationId, "H");
		String realF = createRealisation(indId, "30.0", "2027-01-01", "2027-12-31", disaggregationId, "F");
		validate(realH);
		validate(realF);

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/statistics").header("Authorization", "Bearer " + token)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31"))
				.andExpect(status().isOk())
				// B21 : les realisations ventilees ne comptent pas dans le total global
				// (seule une mesure globale validee entre dans le total).
				.andExpect(jsonPath("$.data.overall.validatedRealisation").value(0.0))
				.andExpect(jsonPath("$.data.overall.achievementRate").value(0.0))
				.andExpect(jsonPath("$.data.byDisaggregation.length()").value(2))
				.andExpect(jsonPath("$.data.byDisaggregation[*].achievementRate",
						containsInAnyOrder(83.33, 75.0)));

		// Desagregation utilisee : suppression refusee.
		mockMvc.perform(delete("/api/v1/indicators/" + indId + "/disaggregations/" + disaggregationId)
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict());
	}

	@Test
	void overallStatisticsDoNotDoubleCountDisaggregatedRows() throws Exception {
		// B21 : des qu'une realisation globale existe, les lignes ventilees ne sont
		// pas additionnees au total (sinon double comptage). Le detail par
		// desagregation reste expose separement pour le frontend.
		String indId = createIndicator("IND-B21", "%", "INCREASE", null);
		String disaggregationId = createDisaggregation(indId, "sexe");
		createTarget(indId, "2027-01-01", "2027-12-31", "100.0", null, null);
		createTarget(indId, "2027-01-01", "2027-12-31", "40.0", disaggregationId, "F");
		createTarget(indId, "2027-01-01", "2027-12-31", "60.0", disaggregationId, "H");

		validate(createRealisation(indId, "50.0", "2027-01-01", "2027-12-31", null, null));
		validate(createRealisation(indId, "30.0", "2027-01-01", "2027-12-31", disaggregationId, "F"));
		validate(createRealisation(indId, "20.0", "2027-01-01", "2027-12-31", disaggregationId, "H"));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/statistics").header("Authorization", "Bearer " + token)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31"))
				.andExpect(status().isOk())
				// Total global = 50, et non 50 + 30 + 20 = 100.
				.andExpect(jsonPath("$.data.overall.validatedRealisation").value(50.0))
				.andExpect(jsonPath("$.data.overall.achievementRate").value(50.0))
				// Les mesures ventilees restent consultables individuellement. Les
				// valeurs de ventilation sont normalisees (trim + minuscules) dans
				// byDisaggregation, d'ou 'f' et 'h'.
				.andExpect(jsonPath("$.data.byDisaggregation[?(@.value == 'f')].validatedRealisation")
						.value(hasItem(30.0)))
				.andExpect(jsonPath("$.data.byDisaggregation[?(@.value == 'h')].validatedRealisation")
						.value(hasItem(20.0)));

		// Filtre explicite sur une ventilation : la valeur ventilee est bien servie.
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance").header("Authorization", "Bearer " + token)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31")
				.param("disaggregationId", disaggregationId).param("disaggregationValue", "F"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.validatedRealisation").value(30.0))
				.andExpect(jsonPath("$.data.achievementRate").value(75.0));
	}

	@Test
	void aggregateStatisticsRequireHomogeneousIndicators() throws Exception {
		String first = createIndicator("IND-AGG1", "%", "INCREASE", null);
		String second = createIndicator("IND-AGG2", "%", "INCREASE", null);
		createTarget(first, "2027-01-01", "2027-12-31", "100.0", null, null);
		createTarget(second, "2027-01-01", "2027-12-31", "100.0", null, null);
		validate(createRealisation(first, "80.0", "2027-01-01", "2027-12-31", null, null));
		validate(createRealisation(second, "40.0", "2027-01-01", "2027-12-31", null, null));

		mockMvc.perform(get("/api/v1/indicators/statistics").header("Authorization", "Bearer " + token)
				.param("indicatorIds", first, second)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.indicatorCount").value(2))
				.andExpect(jsonPath("$.data.validatedRealisation").value(120.0))
				.andExpect(jsonPath("$.data.target").value(200.0))
				.andExpect(jsonPath("$.data.achievementRate").value(60.0));

		// Unites incompatibles.
		String otherUnit = createIndicator("IND-KG", "kg", "INCREASE", null);
		mockMvc.perform(get("/api/v1/indicators/statistics").header("Authorization", "Bearer " + token)
				.param("indicatorIds", first, otherUnit))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].message", containsString("unités incompatibles")));

		// Projets differents.
		ProjectRef otherProject = projectRepository.save(new ProjectRef(project.getOrganization(),
				"P-" + UUID.randomUUID().toString().substring(0, 6), "Autre projet M3"));
		String otherProjectIndicator = createIndicator("IND-OTHER", "%", "INCREASE", null, otherProject);
		mockMvc.perform(get("/api/v1/indicators/statistics").header("Authorization", "Bearer " + token)
				.param("indicatorIds", first, otherProjectIndicator))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].message", containsString("même projet")));
	}

	// -------------------------------------------------------------------------
	// Securite et perimetre
	// -------------------------------------------------------------------------

	@Test
	void indicatorListRequiresPermission() throws Exception {
		String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
		mockMvc.perform(get("/api/v1/indicators").header("Authorization", "Bearer " + noPermToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void indicatorEndpointsRejectUserWithoutPermission() throws Exception {
		String noRoleToken = login(support.newUserInOrganization(project.getOrganization(), null).getEmail());
		String indId = createIndicator("IND-403", "%", "INCREASE", null);
		String targetId = createTarget(indId, "2027-01-01", "2027-12-31", "100.0", null, null);
		String realId = createRealisation(indId, "10.0", "2027-01-01", "2027-12-31", null, null);

		mockMvc.perform(get("/api/v1/indicators").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
		mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"IND-X\",\"title\":\"X\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(patch("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"X\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"targetValue\":1.0}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(patch("/api/v1/targets/" + targetId).header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"targetValue\":1.0}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/v1/targets/" + targetId).header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/disaggregations")
				.header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/disaggregations")
				.header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"dimension\":\"sexe\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/realisations")
				.header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations")
				.header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"value\":1.0}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/realisations/" + realId).header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(patch("/api/v1/realisations/" + realId).header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"value\":2.0}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate")
				.header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/reject")
				.header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/recalculate")
				.header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance")
				.header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/statistics")
				.header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/history")
				.header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/results")
				.header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/export").param("format", "json")
				.header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/v1/indicators"))
				.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	void indicatorOnForeignOrganizationReturnsNotFound() throws Exception {
		String foreignAdmin = login(support.newOperationalUserInOrganization(support.newOrganization()).getEmail());
		String indId = createIndicator("IND-404", "%", "INCREASE", null);
		String targetId = createTarget(indId, "2027-01-01", "2027-12-31", "100.0", null, null);
		String realId = createRealisation(indId, "10.0", "2027-01-01", "2027-12-31", null, null);

		mockMvc.perform(get("/api/v1/indicators").param("projectId", project.getId().toString())
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
		mockMvc.perform(get("/api/v1/indicators").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty());
		mockMvc.perform(get("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(patch("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"X\"}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"IND-F\",\"title\":\"X\"}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"targetValue\":1.0}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(patch("/api/v1/targets/" + targetId).header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"targetValue\":1.0}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/v1/targets/" + targetId).header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/disaggregations")
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/disaggregations")
				.header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"dimension\":\"sexe\"}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/realisations")
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations")
				.header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"value\":1.0}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/recalculate")
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance")
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/statistics")
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/history")
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/results")
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/export").param("format", "json")
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/realisations/" + realId).header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate")
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/reject")
				.header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void projectScopedAssignmentIsolatesIndicatorPerimeter() throws Exception {
		ProjectRef otherProject = projectRepository.save(new ProjectRef(project.getOrganization(),
				"P-" + UUID.randomUUID().toString().substring(0, 6), "Autre projet M3"));
		var scopedUser = support.newUserInOrganization(project.getOrganization(), null);
		assignmentRepository.save(new UserRoleAssignment(scopedUser, roleRepository.findByCode("SE").orElseThrow(),
				project.getOrganization(), otherProject, null, null, null, null, null));
		String scopedToken = login(scopedUser.getEmail());

		String outsideId = createIndicator("IND-SCP", "%", "INCREASE", null);
		String insideId = createIndicator("IND-SCP-IN", "%", "INCREASE", null, otherProject);

		mockMvc.perform(get("/api/v1/indicators").header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content.length()").value(1))
				.andExpect(jsonPath("$.data.content[0].id").value(insideId));

		mockMvc.perform(get("/api/v1/indicators").param("projectId", project.getId().toString())
				.header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
		mockMvc.perform(get("/api/v1/indicators/" + outsideId).header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + scopedToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"IND-H\",\"title\":\"Hors perimetre\"}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + outsideId + "/realisations")
				.header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/v1/indicators/" + insideId).header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.code").value("IND-SCP-IN"));
	}

	// -------------------------------------------------------------------------
	// Helpers
	// -------------------------------------------------------------------------

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}

	private String createIndicator(String code, String unit, String direction, String baseline) throws Exception {
		return createIndicator(code, unit, direction, baseline, project);
	}

	private String createIndicator(String code, String unit, String direction, String baseline, ProjectRef target)
			throws Exception {
		StringBuilder content = new StringBuilder("{\"projectId\":\"" + target.getId() + "\",\"code\":\"" + code
				+ "\",\"title\":\"Indicateur " + code + "\",\"unit\":\"" + unit + "\",\"direction\":\"" + direction
				+ "\"");
		if (baseline != null) {
			content.append(",\"baseline\":").append(baseline);
		}
		content.append("}");
		String body = mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(content.toString()))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.id", String.class);
	}

	private String createTarget(String indId, String start, String end, String value, String disaggregationId,
			String disaggregationValue) throws Exception {
		StringBuilder content = new StringBuilder("{\"periodType\":\"YEAR\",\"periodStart\":\"" + start
				+ "\",\"periodEnd\":\"" + end + "\",\"targetValue\":" + value);
		if (disaggregationId != null) {
			content.append(",\"disaggregationId\":\"").append(disaggregationId).append("\"");
		}
		if (disaggregationValue != null) {
			content.append(",\"disaggregationValue\":\"").append(disaggregationValue).append("\"");
		}
		content.append("}");
		String body = mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(content.toString()))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.id", String.class);
	}

	private String createDisaggregation(String indId, String dimension) throws Exception {
		String body = mockMvc.perform(post("/api/v1/indicators/" + indId + "/disaggregations")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"dimension\":\"" + dimension + "\",\"valuesJson\":\"[\\\"A\\\",\\\"B\\\"]\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.id", String.class);
	}

	private String createRealisation(String indId, String value, String start, String end, String disaggregationId,
			String disaggregationValue) throws Exception {
		StringBuilder content = new StringBuilder("{\"value\":" + value + ",\"periodStart\":\"" + start
				+ "\",\"periodEnd\":\"" + end + "\",\"source\":\"manuel\"");
		if (disaggregationId != null) {
			content.append(",\"disaggregationId\":\"").append(disaggregationId).append("\"");
		}
		if (disaggregationValue != null) {
			content.append(",\"disaggregationValue\":\"").append(disaggregationValue).append("\"");
		}
		content.append("}");
		String body = mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(content.toString()))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.id", String.class);
	}

	private void validate(String realId) throws Exception {
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate")
				.header("Authorization", "Bearer " + validatorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("VALIDATED"));
	}
}
