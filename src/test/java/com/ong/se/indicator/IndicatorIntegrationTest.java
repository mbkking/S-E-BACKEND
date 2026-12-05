// Test d'integration M3 : indicateurs, cibles, desagregations, realisations, performance.
package com.ong.se.indicator;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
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
	private AuthTestSupport support;
	private ProjectRef project;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository, passwordEncoder);
		var admin = support.newUserWithRole("ADMIN");
		Organization org = admin.getOrganization();
		token = login(admin.getEmail());
		project = projectRepository.save(new ProjectRef(org, "P-" + UUID.randomUUID().toString().substring(0, 6), "Projet M3"));
	}

	@Test
	void indicatorLifecycle() throws Exception {
		String create = mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"IND-1\",\"title\":\"Indicateur 1\",\"unit\":\"%\",\"direction\":\"INCREASE\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.code").value("IND-1"))
				.andReturn().getResponse().getContentAsString();
		String indId = JsonPath.parse(create).read("$.data.id", String.class);

		mockMvc.perform(get("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("Indicateur 1"));

		mockMvc.perform(get("/api/v1/indicators").header("Authorization", "Bearer " + token).param("projectId", project.getId().toString()))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].id").value(indId));

		mockMvc.perform(patch("/api/v1/indicators/" + indId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Indicateur 1 mod\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("Indicateur 1 mod"));

		String target = mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"targetValue\":100.0}"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.targetValue").value(100.0))
				.andReturn().getResponse().getContentAsString();
		String targetId = JsonPath.parse(target).read("$.data.id", String.class);

		mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-06-01\",\"periodEnd\":\"2027-12-31\",\"targetValue\":50.0}"))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

		mockMvc.perform(post("/api/v1/indicators/" + indId + "/disaggregations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"dimension\":\"sexe\",\"valuesJson\":\"[\\\"H\\\",\\\"F\\\"]\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.dimension").value("sexe"));

		String real = mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"value\":80.0,\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"source\":\"manuel\"}"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("SUBMITTED"))
				.andReturn().getResponse().getContentAsString();
		String realId = JsonPath.parse(real).read("$.data.id", String.class);

		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("VALIDATED"));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance").header("Authorization", "Bearer " + token)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.validatedRealisation").value(80.0))
				.andExpect(jsonPath("$.data.target").value(100.0))
				.andExpect(jsonPath("$.data.achievementRate").value(80.0));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/history").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/export").header("Authorization", "Bearer " + token).param("format", "json"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(indId));

		mockMvc.perform(get("/api/v1/indicators/" + indId + "/export").header("Authorization", "Bearer " + token).param("format", "pdf"))
				.andExpect(status().isBadRequest());
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}

	@Test
	void indicatorListRequiresPermission() throws Exception {
		String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
		mockMvc.perform(get("/api/v1/indicators").header("Authorization", "Bearer " + noPermToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void uncoveredM3EndpointsNominalCoverage() throws Exception {
		String indId = createIndicator("IND-COV");
		String targetId = createTarget(indId);
		String realId = createRealisation(indId);
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/disaggregations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"dimension\":\"sexe\",\"valuesJson\":\"[\\\"H\\\",\\\"F\\\"]\"}"))
				.andExpect(status().isOk());

		// GET /indicators/{id}/disaggregations (jamais teste en 200).
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/disaggregations").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data[0].dimension").value("sexe"));

		// GET /indicators/{id}/realisations (jamais teste en 200).
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].id").value(realId));

		// GET /realisations/{realisationId} (jamais teste).
		mockMvc.perform(get("/api/v1/realisations/" + realId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("VALIDATED"));

		// POST /indicators/{id}/recalculate (jamais teste).
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/recalculate").header("Authorization", "Bearer " + token)
				.param("periodStart", "2027-01-01").param("periodEnd", "2027-12-31"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("CALCULATED"))
				.andExpect(jsonPath("$.data.achievementRate").value(80.0));

		// PATCH /targets/{targetId} (jamais teste).
		mockMvc.perform(patch("/api/v1/targets/" + targetId).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"targetValue\":120.0}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.targetValue").value(120.0));

		// DELETE /targets/{targetId} : desactivation de la cible (jamais teste).
		mockMvc.perform(delete("/api/v1/targets/" + targetId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data[0].active").value(false));

		// POST /realisations/{realisationId}/reject (jamais teste) : motif obligatoire puis rejet.
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/reject").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/reject").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Source non verifiee\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("REJECTED"))
				.andExpect(jsonPath("$.data.rejectionReason").value("Source non verifiee"));
	}

	@Test
	void indicatorEndpointsRejectUserWithoutPermission() throws Exception {
		// Meme organisation que le projet, aucun role : isole le refus de droit (403) du perimetre (404).
		String noRoleToken = login(support.newUserInOrganization(project.getOrganization(), null).getEmail());
		String indId = createIndicator("IND-403");
		String targetId = createTarget(indId);
		String realId = createRealisation(indId);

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
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/disaggregations").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/disaggregations").header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"dimension\":\"sexe\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"value\":1.0}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/realisations/" + realId).header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/reject").header("Authorization", "Bearer " + noRoleToken)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/recalculate").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/history").header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/export").param("format", "json")
				.header("Authorization", "Bearer " + noRoleToken))
				.andExpect(status().isForbidden());

		// 401 sans jeton.
		mockMvc.perform(get("/api/v1/indicators"))
				.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	void indicatorOnForeignOrganizationReturnsNotFound() throws Exception {
		// Perimetre organisation : un admin d une autre organisation obtient 404 identique a un inconnu.
		String foreignAdmin = login(support.newUserInOrganization(support.newOrganization(), "ADMIN").getEmail());
		String indId = createIndicator("IND-404");
		String targetId = createTarget(indId);
		String realId = createRealisation(indId);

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
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/disaggregations").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/disaggregations").header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"dimension\":\"sexe\"}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"value\":1.0}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/indicators/" + indId + "/recalculate").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/performance").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/history").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + indId + "/export").param("format", "json")
				.header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/realisations/" + realId).header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/validate").header("Authorization", "Bearer " + foreignAdmin))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/realisations/" + realId + "/reject").header("Authorization", "Bearer " + foreignAdmin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void projectScopedAssignmentIsolatesIndicatorPerimeter() throws Exception {
		// Affectation limitee a un autre projet de la meme organisation : le perimetre projet s applique aussi aux listes (M3-A1).
		ProjectRef otherProject = projectRepository.save(new ProjectRef(project.getOrganization(),
				"P-" + UUID.randomUUID().toString().substring(0, 6), "Autre projet M3"));
		var scopedUser = support.newUserInOrganization(project.getOrganization(), null);
		assignmentRepository.save(new UserRoleAssignment(scopedUser, roleRepository.findByCode("SE").orElseThrow(),
				project.getOrganization(), otherProject, null, null, null, null, null));
		String scopedToken = login(scopedUser.getEmail());

		String outsideId = createIndicator("IND-SCP");
		String insideId = createIndicator("IND-SCP-IN", otherProject);

		// La liste sans filtre ne montre que le projet d affectation.
		mockMvc.perform(get("/api/v1/indicators").header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content.length()").value(1))
				.andExpect(jsonPath("$.data.content[0].id").value(insideId));

		// Acces directs au projet hors perimetre : 404 identique a un inconnu.
		mockMvc.perform(get("/api/v1/indicators").param("projectId", project.getId().toString())
				.header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
		mockMvc.perform(get("/api/v1/indicators/" + outsideId).header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + scopedToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + project.getId() + "\",\"code\":\"IND-H\",\"title\":\"Hors perimetre\"}"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/indicators/" + outsideId + "/realisations").header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isNotFound());

		// L acces au projet d affectation reste possible.
		mockMvc.perform(get("/api/v1/indicators/" + insideId).header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.code").value("IND-SCP-IN"));
	}

	private String createIndicator(String code) throws Exception {
		return createIndicator(code, project);
	}

	private String createIndicator(String code, ProjectRef target) throws Exception {
		String body = mockMvc.perform(post("/api/v1/indicators").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"projectId\":\"" + target.getId() + "\",\"code\":\"" + code + "\",\"title\":\"Indicateur " + code
						+ "\",\"unit\":\"%\",\"direction\":\"INCREASE\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.id", String.class);
	}

	private String createTarget(String indId) throws Exception {
		String body = mockMvc.perform(post("/api/v1/indicators/" + indId + "/targets").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"periodType\":\"YEAR\",\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"targetValue\":100.0}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.id", String.class);
	}

	private String createRealisation(String indId) throws Exception {
		String body = mockMvc.perform(post("/api/v1/indicators/" + indId + "/realisations").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"value\":80.0,\"periodStart\":\"2027-01-01\",\"periodEnd\":\"2027-12-31\",\"source\":\"manuel\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.id", String.class);
	}
}
