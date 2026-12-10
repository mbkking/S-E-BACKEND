// Test d'integration M2 : cadre logique, theorie du changement, resultats,
// hypotheses, workflow, versionnement, historique et restrictions par projet.
package com.ong.se.logframe;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.hamcrest.Matchers;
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
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.domain.Donor;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectComponent;
import com.ong.se.project.domain.ProjectObjective;
import com.ong.se.project.domain.ProjectObjectiveType;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectSubcomponent;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectComponentRepository;
import com.ong.se.project.infrastructure.ProjectObjectiveRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectSubcomponentRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LogframeIntegrationTest extends PostgresIntegrationTest {

	@Autowired private MockMvc mockMvc;
	@Autowired private OrganizationRepository organizationRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRoleAssignmentRepository assignmentRepository;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private DonorRepository donorRepository;
	@Autowired private ProjectRefRepository projectRepository;
	@Autowired private ProjectComponentRepository componentRepository;
	@Autowired private ProjectSubcomponentRepository subcomponentRepository;
	@Autowired private ProjectActivityRepository activityRepository;
	@Autowired private ProjectObjectiveRepository objectiveRepository;

	private String token;
	private String validatorToken;
	private AuthTestSupport support;
	private User admin;
	private ProjectRef project;
	private ProjectRef otherProject;
	private ProjectActivity activity;
	private ProjectObjective objective;
	private ProjectActivity otherActivity;
	private ProjectObjective otherObjective;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
		admin = support.newOperationalUser();
		Organization org = admin.getOrganization();
		token = login(admin.getEmail());
		User validator = support.newUserWithRolesInOrganization(org, "SE");
		validatorToken = login(validator.getEmail());
		donorRepository.save(new Donor(org, "D-" + UUID.randomUUID().toString().substring(0, 6), "Donor"));
		project = projectRepository.save(new ProjectRef(org, "P-" + UUID.randomUUID().toString().substring(0, 6), "Projet M2"));
		otherProject = projectRepository.save(new ProjectRef(org, "P2-" + UUID.randomUUID().toString().substring(0, 6), "Autre projet M2"));
		ProjectComponent component = componentRepository.save(new ProjectComponent(project, "C1"));
		ProjectSubcomponent subcomponent = subcomponentRepository.save(new ProjectSubcomponent(component, "SC1"));
		activity = activityRepository.save(new ProjectActivity(project, subcomponent, "Activité M2"));
		objective = objectiveRepository.save(new ProjectObjective(project, ProjectObjectiveType.SPECIFIC, "Objectif M2"));
		ProjectComponent otherComponent = componentRepository.save(new ProjectComponent(otherProject, "C1"));
		ProjectSubcomponent otherSubcomponent = subcomponentRepository.save(new ProjectSubcomponent(otherComponent, "SC1"));
		otherActivity = activityRepository.save(new ProjectActivity(otherProject, otherSubcomponent, "Activité autre projet"));
		otherObjective = objectiveRepository.save(new ProjectObjective(otherProject, ProjectObjectiveType.SPECIFIC, "Objectif autre projet"));
	}

	@Test
	void coordinationValidatesSubmittedLogframeWithoutWriteAccess() throws Exception {
		String lfId = createLogframe("{\"title\":\"CL validation COORD\"}");
		addReadyChain(lfId);

		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("SUBMITTED"));

		String coordToken = login(support
				.newUserWithRolesInOrganization(admin.getOrganization(), "COORD").getEmail());

		mockMvc.perform(patch("/api/v1/logframes/" + lfId).header("Authorization", "Bearer " + coordToken)
						.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Modification interdite\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/validate")
						.header("Authorization", "Bearer " + coordToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("VALIDATED"));
	}

	@Test
	void fullLifecycleVersioningHistoryAndTheoryOfChange() throws Exception {
		String theory = "{\"title\":\"CL 1\",\"description\":\"Description\",\"problemStatement\":\"Problème initial\","
				+ "\"causes\":\"Causes identifiées\",\"expectedChanges\":\"Changements attendus\","
				+ "\"resultChain\":\"Chaîne narrative\",\"externalConditions\":\"Conditions externes\"}";
		String lfId = createLogframe(theory);
		ReadyLogframe ready = addReadyChain(lfId);

		// Detail résultat : responsable, période, statut, objectifs et hypothèses.
		mockMvc.perform(get("/api/v1/results/" + ready.productId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.logframeId").value(lfId))
				.andExpect(jsonPath("$.data.projectId").value(project.getId().toString()))
				.andExpect(jsonPath("$.data.parentResultId").value(ready.effectId()))
				.andExpect(jsonPath("$.data.managerId").value(admin.getId().toString()))
				.andExpect(jsonPath("$.data.startDate").value("2026-01-01"))
				.andExpect(jsonPath("$.data.endDate").value("2027-12-31"))
				.andExpect(jsonPath("$.data.status").value("EN_COURS"))
				.andExpect(jsonPath("$.data.objectiveIds[0]").value(objective.getId().toString()))
				.andExpect(jsonPath("$.data.assumptions.length()").value(1));

		// Formation du cadre : soumission, séparation des tâches, validation, publication.
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("SUBMITTED"))
				.andExpect(jsonPath("$.data.submittedBy").value(admin.getId().toString()));

		mockMvc.perform(patch("/api/v1/logframes/" + lfId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"modifié\"}"))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict());

		// Le soumissionnaire ne peut pas valider son propre cadre.
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/validate").header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/validate").header("Authorization", "Bearer " + validatorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("VALIDATED"))
				.andExpect(jsonPath("$.data.validatedBy").isNotEmpty());

		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/publish").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("PUBLISHED"))
				.andExpect(jsonPath("$.data.publishedAt").isNotEmpty());

		// Version publiée figée : aucune modification ni ajout de résultat.
		mockMvc.perform(patch("/api/v1/logframes/" + lfId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"x\"}"))
				.andExpect(status().isConflict());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/results").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"level\":\"PRODUIT\",\"title\":\"Interdit\"}"))
				.andExpect(status().isConflict());
		mockMvc.perform(delete("/api/v1/results/" + ready.productId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict());

		// Historique et théorie du changement.
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/history").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[*].action", Matchers.hasItems("LOGFRAME_CREATED",
						"LOGFRAME_SUBMITTED", "LOGFRAME_VALIDATED", "LOGFRAME_PUBLISHED")));

		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/theory-of-change")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.problemStatement").value("Problème initial"))
				.andExpect(jsonPath("$.data.causes").value("Causes identifiées"))
				.andExpect(jsonPath("$.data.expectedChanges").value("Changements attendus"))
				.andExpect(jsonPath("$.data.resultChain").value("Chaîne narrative"))
				.andExpect(jsonPath("$.data.externalConditions").value("Conditions externes"))
				.andExpect(jsonPath("$.data.results.length()").value(3))
				.andExpect(jsonPath("$.data.changes.length()").value(3))
				.andExpect(jsonPath("$.data.assumptions.length()").value(2))
				.andExpect(jsonPath("$.data.interventions[0].activityId").value(activity.getId().toString()));

		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/diagram").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results.length()").value(3))
				.andExpect(jsonPath("$.data.results[2].objectiveIds[0]").value(objective.getId().toString()));

		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/versions").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(1));

		// Nouvelle version brouillon par copie de la version publiée.
		String newVersion = mockMvc.perform(post("/api/v1/logframes/" + lfId + "/versions")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.versionNumber").value(2))
				.andExpect(jsonPath("$.data.status").value("DRAFT"))
				.andExpect(jsonPath("$.data.sourceLogframeId").value(lfId))
				.andExpect(jsonPath("$.data.problemStatement").value("Problème initial"))
				.andExpect(jsonPath("$.data.results.length()").value(3))
				.andReturn().getResponse().getContentAsString();
		String newVersionId = JsonPath.parse(newVersion).read("$.data.id", String.class);
		mockMvc.perform(get("/api/v1/logframes/" + newVersionId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results[2].assumptions.length()").value(1))
				.andExpect(jsonPath("$.data.results[2].activityIds[0]").value(activity.getId().toString()));
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/versions").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(2));
	}

	@Test
	void incompleteChainDuplicatesAndMissingIndicatorsAreRejected() throws Exception {
		String lfId = createLogframe("{}");

		String impact = addResult(lfId, "{\"level\":\"IMPACT\",\"code\":\"IMP1\",\"title\":\"Impact\"}");
		String impactId = resultIdByCode(impact, "IMP1");

		// Un seul impact et codes uniques.
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/results").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"level\":\"IMPACT\",\"code\":\"IMP2\",\"title\":\"Second impact\"}"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/results").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"level\":\"IMPACT\",\"code\":\"imp1\",\"title\":\"Doublon\"}"))
				.andExpect(status().isBadRequest());

		// Un effet doit être relié à un impact.
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/results").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"level\":\"EFFET\",\"code\":\"EFF0\",\"title\":\"Effet orphelin\"}"))
				.andExpect(status().isBadRequest());

		String effect = addResult(lfId, "{\"level\":\"EFFET\",\"code\":\"EFF1\",\"title\":\"Effet\","
				+ "\"parentResultId\":\"" + impactId + "\",\"verificationSources\":\"Enquête\"}");
		String effectId = resultIdByCode(effect, "EFF1");

		// Un produit ne peut pas être directement relié à un impact.
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/results").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"level\":\"PRODUIT\",\"code\":\"PRDX\",\"title\":\"Produit invalide\","
						+ "\"parentResultId\":\"" + impactId + "\"}"))
				.andExpect(status().isBadRequest());

		String product = addResult(lfId, "{\"level\":\"PRODUIT\",\"code\":\"PRD1\",\"title\":\"Produit\","
				+ "\"parentResultId\":\"" + effectId + "\"}");
		String productId = resultIdByCode(product, "PRD1");

		// Doublon de code insensible à la casse.
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/results").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"level\":\"PRODUIT\",\"code\":\"prd1\",\"title\":\"Doublon produit\","
						+ "\"parentResultId\":\"" + effectId + "\"}"))
				.andExpect(status().isBadRequest());

		// Produit sans indicateur : soumission refusée.
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("indicatorIds"));

		mockMvc.perform(post("/api/v1/results/" + productId + "/indicators").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"indicatorIds\":[\"" + UUID.randomUUID() + "\"]}"))
				.andExpect(status().isOk());

		// Sources de vérification obligatoires pour un produit.
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("verificationSources"));

		mockMvc.perform(patch("/api/v1/results/" + productId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"verificationSources\":\"PV de réception\"}"))
				.andExpect(status().isOk());

		// Hypothèse ou condition externe obligatoire.
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("assumptions"));

		mockMvc.perform(post("/api/v1/results/" + effectId + "/assumptions")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"description\":\"Hypothèse\",\"assumptionType\":\"HYPOTHESIS\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.assumptionType").value("HYPOTHESIS"));

		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("SUBMITTED"));
	}

	@Test
	void invalidDatesDuplicateAssumptionAndParentUpdateAreControlled() throws Exception {
		String lfId = createLogframe("{}");
		String impact = addResult(lfId, "{\"level\":\"IMPACT\",\"code\":\"IMP1\",\"title\":\"Impact\"}");
		String impactId = resultIdByCode(impact, "IMP1");
		String effect = addResult(lfId, "{\"level\":\"EFFET\",\"code\":\"EFF1\",\"title\":\"Effet\","
				+ "\"parentResultId\":\"" + impactId + "\"}");
		String effectId = resultIdByCode(effect, "EFF1");

		// Dates incohérentes.
		mockMvc.perform(patch("/api/v1/results/" + effectId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"startDate\":\"2027-01-01\",\"endDate\":\"2026-01-01\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("endDate"));

		// Hypothèse en doublon.
		mockMvc.perform(post("/api/v1/results/" + effectId + "/assumptions")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"description\":\"Hypothèse A\"}"))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/results/" + effectId + "/assumptions")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"description\":\" hypothèse a \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("description"));

		// Un effet ne peut pas devenir impact tant qu'il porte un produit, et un
		// résultat ne peut pas être son propre parent.
		String product = addResult(lfId, "{\"level\":\"PRODUIT\",\"code\":\"PRD1\",\"title\":\"Produit\","
				+ "\"parentResultId\":\"" + effectId + "\"}");
		String productId = resultIdByCode(product, "PRD1");
		mockMvc.perform(patch("/api/v1/results/" + effectId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"level\":\"IMPACT\"}"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(patch("/api/v1/results/" + productId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"parentResultId\":\"" + productId + "\"}"))
				.andExpect(status().isBadRequest());

		// Un résultat parent ne peut pas être supprimé avant ses enfants.
		mockMvc.perform(delete("/api/v1/results/" + effectId).header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict());
	}

	@Test
	void crossProjectAndCrossOrganizationReferencesAreRejected() throws Exception {
		String lfId = createLogframe("{}");
		String impact = addResult(lfId, "{\"level\":\"IMPACT\",\"code\":\"IMP1\",\"title\":\"Impact\"}");
		String impactId = resultIdByCode(impact, "IMP1");

		// Activité et objectif d'un autre projet.
		mockMvc.perform(post("/api/v1/results/" + impactId + "/activities").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"activityIds\":[\"" + otherActivity.getId() + "\"]}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("activityIds"));
		mockMvc.perform(post("/api/v1/results/" + impactId + "/objectives").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"objectiveIds\":[\"" + otherObjective.getId() + "\"]}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("objectiveIds"));

		// Responsable hors organisation.
		User foreignUser = support.newUserWithRolesInOrganization(support.newOrganization(), "SE");
		mockMvc.perform(patch("/api/v1/results/" + impactId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"managerId\":\"" + foreignUser.getId() + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("managerId"));

		// Parent issu d'un autre cadre logique (autre projet).
		String otherLfId = createLogframeForProject(otherProject.getId(), "{}");
		String otherImpact = addResult(otherLfId, "{\"level\":\"IMPACT\",\"code\":\"IMP1\",\"title\":\"Impact autre\"}");
		String otherImpactId = resultIdByCode(otherImpact, "IMP1");
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/results").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"level\":\"EFFET\",\"code\":\"EFF1\",\"title\":\"Effet\",\"parentResultId\":\"" + otherImpactId + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("parentResultId"));
	}

	@Test
	void unlinkEndpointsRemoveAssociations() throws Exception {
		String lfId = createLogframe("{}");
		String impact = addResult(lfId, "{\"level\":\"IMPACT\",\"code\":\"IMP1\",\"title\":\"Impact\"}");
		String impactId = resultIdByCode(impact, "IMP1");
		UUID indicatorId = UUID.randomUUID();
		UUID riskId = UUID.randomUUID();

		mockMvc.perform(post("/api/v1/results/" + impactId + "/activities").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"activityIds\":[\"" + activity.getId() + "\"]}")).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/results/" + impactId + "/indicators").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"indicatorIds\":[\"" + indicatorId + "\"]}")).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/results/" + impactId + "/risks").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"riskIds\":[\"" + riskId + "\"]}")).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/results/" + impactId + "/objectives").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"objectiveIds\":[\"" + objective.getId() + "\"]}")).andExpect(status().isOk());
		String assumptionId = JsonPath.parse(mockMvc.perform(post("/api/v1/results/" + impactId + "/assumptions")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"description\":\"Hypothèse à supprimer\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
				.read("$.data.id", String.class);

		// Une hypothèse ne peut pas être supprimée via l'URL d'un autre résultat.
		String otherEffect = addResult(lfId, "{\"level\":\"EFFET\",\"code\":\"EFFX\",\"title\":\"Effet porteur\","
				+ "\"parentResultId\":\"" + impactId + "\"}");
		String otherEffectId = resultIdByCode(otherEffect, "EFFX");
		mockMvc.perform(delete("/api/v1/results/" + otherEffectId + "/assumptions/" + assumptionId)
				.header("Authorization", "Bearer " + token)).andExpect(status().isNotFound());

		mockMvc.perform(get("/api/v1/results/" + impactId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.activityIds.length()").value(1))
				.andExpect(jsonPath("$.data.indicatorIds.length()").value(1))
				.andExpect(jsonPath("$.data.riskIds.length()").value(1))
				.andExpect(jsonPath("$.data.objectiveIds.length()").value(1))
				.andExpect(jsonPath("$.data.assumptions.length()").value(1));

		mockMvc.perform(delete("/api/v1/results/" + impactId + "/activities/" + activity.getId())
				.header("Authorization", "Bearer " + token)).andExpect(status().isOk());
		mockMvc.perform(delete("/api/v1/results/" + impactId + "/indicators/" + indicatorId)
				.header("Authorization", "Bearer " + token)).andExpect(status().isOk());
		mockMvc.perform(delete("/api/v1/results/" + impactId + "/risks/" + riskId)
				.header("Authorization", "Bearer " + token)).andExpect(status().isOk());
		mockMvc.perform(delete("/api/v1/results/" + impactId + "/objectives/" + objective.getId())
				.header("Authorization", "Bearer " + token)).andExpect(status().isOk());
		mockMvc.perform(delete("/api/v1/results/" + impactId + "/assumptions/" + assumptionId)
				.header("Authorization", "Bearer " + token)).andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/results/" + impactId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.activityIds.length()").value(0))
				.andExpect(jsonPath("$.data.indicatorIds.length()").value(0))
				.andExpect(jsonPath("$.data.riskIds.length()").value(0))
				.andExpect(jsonPath("$.data.objectiveIds.length()").value(0))
				.andExpect(jsonPath("$.data.assumptions.length()").value(0));

		// Désassociation inexistante : 404.
		mockMvc.perform(delete("/api/v1/results/" + impactId + "/activities/" + activity.getId())
				.header("Authorization", "Bearer " + token)).andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/v1/assumptions/" + assumptionId).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void detailDiagramAndTheoryOfChangeWorkWithLinkedCollections() throws Exception {
		String lfId = createLogframe("{}");
		ReadyLogframe ready = addReadyChain(lfId);
		String impactId = ready.impactId();
		UUID indicatorId = UUID.randomUUID();
		UUID riskId = UUID.randomUUID();

		mockMvc.perform(post("/api/v1/results/" + impactId + "/activities").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"activityIds\":[\"" + activity.getId() + "\"]}")).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/results/" + impactId + "/indicators").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"indicatorIds\":[\"" + indicatorId + "\"]}")).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/results/" + impactId + "/risks").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"riskIds\":[\"" + riskId + "\"]}")).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/results/" + impactId + "/objectives").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"objectiveIds\":[\"" + objective.getId() + "\"]}")).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/results/" + impactId + "/assumptions")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"description\":\"Hypothese de test\"}"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/v1/results/" + impactId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.indicatorIds[0]").value(indicatorId.toString()))
				.andExpect(jsonPath("$.data.riskIds[0]").value(riskId.toString()))
				.andExpect(jsonPath("$.data.activityIds[0]").value(activity.getId().toString()))
				.andExpect(jsonPath("$.data.objectiveIds[0]").value(objective.getId().toString()));
		mockMvc.perform(patch("/api/v1/results/" + impactId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\":\"Impact mis a jour\"}"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/results/" + impactId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.title").value("Impact mis a jour"));
		mockMvc.perform(get("/api/v1/logframes/" + lfId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results.length()").value(3));
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/diagram").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results.length()").value(3));
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/theory-of-change").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results.length()").value(3));
	}

	@Test
	void returnAndRejectWorkflowKeepTraceability() throws Exception {
		String lfId = createLogframe("{}");
		addReadyChain(lfId);
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/return").header("Authorization", "Bearer " + validatorToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Compléter les sources\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("DRAFT"));
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/history").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].action").value("LOGFRAME_RETURNED"))
				.andExpect(jsonPath("$.data[0].comment").value("Compléter les sources"));

		// Retour sans motif refusé.
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/reject").header("Authorization", "Bearer " + validatorToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"\"}"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/reject").header("Authorization", "Bearer " + validatorToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Rejet motivé\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("DRAFT"));
	}

	@Test
	void exportPdfStubAndEmptySubmitValidation() throws Exception {
		String lfId = createLogframe("{}");
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/export").param("format", "pdf")
				.header("Authorization", "Bearer " + token)).andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("results"));
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/export").param("format", "json")
				.header("Authorization", "Bearer " + token)).andExpect(status().isOk());
	}

	@Test
	void logframeReadRequiresPermission() throws Exception {
		String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
		mockMvc.perform(get("/api/v1/logframes/" + UUID.randomUUID()).header("Authorization", "Bearer " + noPermToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void logframeEndpointsRejectUserWithoutPermission() throws Exception {
		// Même organisation que le projet, aucun rôle : isole le refus de droit (403)
		// du périmètre (404).
		String noRoleToken = login(support.newUserInOrganization(project.getOrganization(), null).getEmail());
		String lfId = createLogframe("{}");
		String listUrl = "/api/v1/projects/" + project.getId() + "/logframes";

		mockMvc.perform(get(listUrl).header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
		mockMvc.perform(post(listUrl).header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/validate").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/return").header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}")).andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/publish").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/versions").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/history").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/theory-of-change")
				.header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/export").param("format", "json")
				.header("Authorization", "Bearer " + noRoleToken)).andExpect(status().isForbidden());

		mockMvc.perform(get(listUrl))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	void logframeOnForeignProjectReturnsNotFound() throws Exception {
		// Périmètre projet (B-12) : un admin d'une autre organisation doit obtenir
		// 404 identique à un inconnu.
		String foreignAdmin = login(support.newOperationalUserInOrganization(support.newOrganization()).getEmail());
		String lfId = createLogframe("{}");
		String impact = addResult(lfId, "{\"level\":\"IMPACT\",\"code\":\"IMP1\",\"title\":\"Impact\"}");
		String impactId = resultIdByCode(impact, "IMP1");
		String listUrl = "/api/v1/projects/" + project.getId() + "/logframes";

		mockMvc.perform(get(listUrl).header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
		mockMvc.perform(post(listUrl).header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Hors périmètre\"}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/logframes/" + lfId).header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/results/" + impactId).header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/results").header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"level\":\"IMPACT\",\"code\":\"X\",\"title\":\"X\"}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/submit").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/logframes/" + lfId + "/versions").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/history").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/theory-of-change")
				.header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/logframes/" + lfId + "/export").param("format", "json")
				.header("Authorization", "Bearer " + foreignAdmin)).andExpect(status().isNotFound());
	}

	// -------------------------------------------------------------------------
	// Helpers
	// -------------------------------------------------------------------------

	private record ReadyLogframe(String id, String impactId, String effectId, String productId) {
	}

	private ReadyLogframe addReadyChain(String lfId) throws Exception {
		String impact = addResult(lfId, "{\"level\":\"IMPACT\",\"code\":\"IMP1\",\"title\":\"Impact\","
				+ "\"managerId\":\"" + admin.getId() + "\",\"startDate\":\"2026-01-01\","
				+ "\"endDate\":\"2027-12-31\",\"status\":\"EN_COURS\","
				+ "\"verificationSources\":\"Rapports de suivi\"}");
		String impactId = resultIdByCode(impact, "IMP1");
		String effect = addResult(lfId, "{\"level\":\"EFFET\",\"code\":\"EFF1\",\"title\":\"Effet\","
				+ "\"parentResultId\":\"" + impactId + "\",\"objectiveIds\":[\"" + objective.getId() + "\"],"
				+ "\"verificationSources\":\"Enquête\"}");
		String effectId = resultIdByCode(effect, "EFF1");
		String product = addResult(lfId, "{\"level\":\"PRODUIT\",\"code\":\"PRD1\",\"title\":\"Produit\","
				+ "\"parentResultId\":\"" + effectId + "\",\"indicatorIds\":[\"" + UUID.randomUUID() + "\"],"
				+ "\"activityIds\":[\"" + activity.getId() + "\"],\"objectiveIds\":[\"" + objective.getId() + "\"],"
				+ "\"riskIds\":[\"" + UUID.randomUUID() + "\"],\"status\":\"EN_COURS\","
				+ "\"startDate\":\"2026-01-01\",\"endDate\":\"2027-12-31\","
				+ "\"managerId\":\"" + admin.getId() + "\",\"verificationSources\":\"PV de réception\"}");
		String productId = resultIdByCode(product, "PRD1");

		mockMvc.perform(post("/api/v1/results/" + effectId + "/assumptions")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"description\":\"Hypothèse de l'effet\",\"assumptionType\":\"HYPOTHESIS\"}"))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/results/" + productId + "/assumptions")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"description\":\"Condition externe du produit\",\"assumptionType\":\"EXTERNAL_CONDITION\"}"))
				.andExpect(status().isOk());
		return new ReadyLogframe(lfId, impactId, effectId, productId);
	}

	private String createLogframe(String body) throws Exception {
		String create = mockMvc.perform(post("/api/v1/projects/" + project.getId() + "/logframes")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("DRAFT"))
				.andReturn().getResponse().getContentAsString();
		return JsonPath.parse(create).read("$.data.id", String.class);
	}

	private String createLogframeForProject(UUID projectId, String body) throws Exception {
		String create = mockMvc.perform(post("/api/v1/projects/" + projectId + "/logframes")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(create).read("$.data.id", String.class);
	}

	private String addResult(String lfId, String body) throws Exception {
		return mockMvc.perform(post("/api/v1/logframes/" + lfId + "/results")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
	}

	private static String resultIdByCode(String body, String code) {
		List<String> ids = JsonPath.parse(body).read("$.data.results[?(@.code == '" + code + "')].id");
		return ids.get(0);
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}
}
