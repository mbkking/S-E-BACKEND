// Test d'integration M6 : tableaux de bord, analyses et exports.
package com.ong.se.dashboard;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.ong.se.identity.AuthTestSupport;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.domain.Donor;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectStatus;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.support.PostgresIntegrationTest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardIntegrationTest extends PostgresIntegrationTest {

	@Autowired private MockMvc mockMvc;
	@Autowired private OrganizationRepository organizationRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRoleAssignmentRepository assignmentRepository;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private DonorRepository donorRepository;
	@Autowired private ProjectRefRepository projectRepository;
	@Autowired private JdbcTemplate jdbc;

	private AuthTestSupport support;
	private UUID projectA;
	private UUID projectB;
	private UUID projectC;
	private UUID organizationOne;
	private UUID organizationTwo;
	private UUID regionId;
	private UUID departmentId;
	private UUID communeId;
	private UUID villageId;
	private UUID zoneRegion;
	private UUID zoneVillage;
	private UUID componentA;
	private UUID subcomponentA;
	private UUID activityCompleted;
	private UUID activityInProgress;
	private UUID activityDelayed;
	private UUID activityPlanned;
	private UUID indicatorA;
	private String tokenUserOne;
	private String tokenUserTwo;

	@BeforeEach
	void setUp() throws Exception {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
		Organization orgOne = support.newOrganization();
		Organization orgTwo = support.newOrganization();
		organizationRepository.flush();
		organizationOne = orgOne.getId();
		organizationTwo = orgTwo.getId();

		User userOne = support.newOperationalUserInOrganization(orgOne);
		User userTwo = support.newOperationalUserInOrganization(orgTwo);
		userRepository.flush();
		assignmentRepository.flush();
		tokenUserOne = login(userOne.getEmail());
		tokenUserTwo = login(userTwo.getEmail());

		Donor donorOne = donorRepository.saveAndFlush(new Donor(orgOne, "D-M6-1", "Bailleur 1"));
		Donor donorTwo = donorRepository.saveAndFlush(new Donor(orgOne, "D-M6-2", "Bailleur 2"));

		ProjectRef a = project(orgOne, "PRJ-M6-A", "Projet A", ProjectStatus.EN_COURS,
				new BigDecimal("1000.00"), "XOF", donorOne);
		ProjectRef b = project(orgOne, "PRJ-M6-B", "Projet B", ProjectStatus.APPROUVE,
				new BigDecimal("500.00"), "XOF", donorTwo);
		ProjectRef c = project(orgTwo, "PRJ-M6-C", "Projet C", ProjectStatus.EN_COURS,
				new BigDecimal("300.00"), "EUR", null);
		projectA = a.getId();
		projectB = b.getId();
		projectC = c.getId();

		insertGeography();
		insertZones();
		insertActivities();
		insertIndicators();
		insertBeneficiaries();
		insertRisks();
		insertCorrectiveActions();
		insertEvaluations();
		insertBudgetLines();
	}

	// ------------------------------------------------------------------
	// Vue globale, budget et donnees reelles
	// ------------------------------------------------------------------

	@Test
	void overviewReturnsRealAggregatesFromBusinessModules() throws Exception {
		mockMvc.perform(get("/api/v1/dashboards/overview").header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.section").value("overview"))
				.andExpect(jsonPath("$.data.profile").value("DIRECTION"))
				.andExpect(jsonPath("$.data.sourceStatus").value("AVAILABLE"))
				.andExpect(jsonPath("$.data.scope.projectIds.length()").value(2))
				.andExpect(jsonPath("$.data.period.from").value(nullValue()))
				.andExpect(jsonPath("$.data.details.projectStatuses[?(@.status=='EN_COURS')].count", contains(1)))
				.andExpect(jsonPath("$.data.details.activities.total").value(4))
				.andExpect(jsonPath("$.data.details.activities.completed").value(1))
				.andExpect(jsonPath("$.data.details.activities.inProgress").value(1))
				.andExpect(jsonPath("$.data.details.activities.delayed").value(1))
				.andExpect(jsonPath("$.data.details.activities.blocked").value(1))
				.andExpect(jsonPath("$.data.details.activities.overdue").value(1))
				.andExpect(jsonPath("$.data.details.activities.plannedQuantity").value(300.0))
				.andExpect(jsonPath("$.data.details.activities.completedQuantity").value(150.0))
				.andExpect(jsonPath("$.data.details.beneficiaries.unique").value(3))
				.andExpect(jsonPath("$.data.details.beneficiaries.direct").value(2))
				.andExpect(jsonPath("$.data.details.beneficiaries.indirect").value(1))
				.andExpect(jsonPath("$.data.details.beneficiaries.households").value(2))
				.andExpect(jsonPath("$.data.details.beneficiaries.interventions").value(4))
				.andExpect(jsonPath("$.data.details.beneficiaries.validatedInterventions").value(3))
				.andExpect(jsonPath("$.data.details.beneficiaries.byGender.FEMALE").value(1))
				.andExpect(jsonPath("$.data.details.risks.total").value(4))
				.andExpect(jsonPath("$.data.details.risks.open").value(1))
				.andExpect(jsonPath("$.data.details.risks.critical").value(1))
				.andExpect(jsonPath("$.data.details.risks.high").value(1))
				.andExpect(jsonPath("$.data.details.risks.medium").value(1))
				.andExpect(jsonPath("$.data.details.risks.low").value(1))
				.andExpect(jsonPath("$.data.details.risks.openMitigations").value(2))
				.andExpect(jsonPath("$.data.details.risks.overdueMitigations").value(1))
				.andExpect(jsonPath("$.data.details.correctiveActions.total").value(4))
				.andExpect(jsonPath("$.data.details.correctiveActions.open").value(2))
				.andExpect(jsonPath("$.data.details.correctiveActions.inProgress").value(1))
				.andExpect(jsonPath("$.data.details.correctiveActions.overdue").value(1))
				.andExpect(jsonPath("$.data.details.correctiveActions.criticalOpen").value(1))
				.andExpect(jsonPath("$.data.details.evaluations.total").value(2))
				.andExpect(jsonPath("$.data.details.evaluations.recommendations").value(5))
				.andExpect(jsonPath("$.data.details.evaluations.openRecommendations").value(1))
				.andExpect(jsonPath("$.data.details.evaluations.inProgressRecommendations").value(1))
				.andExpect(jsonPath("$.data.details.budget.planned").value(1500.0))
				.andExpect(jsonPath("$.data.details.budget.committed").value(500.0))
				.andExpect(jsonPath("$.data.details.budget.spent").value(350.0))
				.andExpect(jsonPath("$.data.details.budget.available").value(1000.0))
				.andExpect(jsonPath("$.data.details.budget.utilizationRate").value(23.33))
				.andExpect(jsonPath("$.data.details.budget.lineCount").value(2))
				.andExpect(jsonPath("$.data.details.budget.sourceStatus").value("AVAILABLE"))
				.andExpect(jsonPath("$.data.details.indicators.length()").value(1))
				.andExpect(jsonPath("$.data.details.indicators[0].realised").value(100.0))
				.andExpect(jsonPath("$.data.details.indicators[0].achievementRate").value(50.0));
	}

	@Test
	void budgetDistinguishesPlannedCommittedAndSpent() throws Exception {
		mockMvc.perform(get("/api/v1/dashboards/budget")
				.param("projectIds", projectA.toString())
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.section").value("budget"))
				.andExpect(jsonPath("$.data.details.budget.planned").value(1000.0))
				.andExpect(jsonPath("$.data.details.budget.committed").value(500.0))
				.andExpect(jsonPath("$.data.details.budget.spent").value(350.0))
				.andExpect(jsonPath("$.data.details.budget.available").value(500.0))
				.andExpect(jsonPath("$.data.details.budget.utilizationRate").value(35.0))
				.andExpect(jsonPath("$.data.metrics[?(@.metric=='FINANCING_OBTAINED')].sourceStatus", contains("NOT_AVAILABLE")));

		mockMvc.perform(get("/api/v1/dashboards/budget")
				.param("projectIds", projectB.toString())
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.details.budget.planned").value(500.0))
				.andExpect(jsonPath("$.data.details.budget.lineCount").value(0))
				.andExpect(jsonPath("$.data.details.budget.sourceStatus").value("NOT_AVAILABLE"))
				.andExpect(jsonPath("$.data.details.budget.committed").doesNotExist())
				.andExpect(jsonPath("$.data.metrics[?(@.metric=='BUDGET_SPENT')].sourceStatus", contains("NOT_AVAILABLE")));
	}

	// ------------------------------------------------------------------
	// Indicateurs M3
	// ------------------------------------------------------------------

	@Test
	void indicatorAchievementIsRecalculatedFromValidatedValues() throws Exception {
		mockMvc.perform(get("/api/v1/dashboards/indicators")
				.param("projectIds", projectA.toString())
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.section").value("indicators"))
				.andExpect(jsonPath("$.data.details.indicators.length()").value(1))
				.andExpect(jsonPath("$.data.details.indicators[0].target").value(200.0))
				.andExpect(jsonPath("$.data.details.indicators[0].realised").value(100.0))
				.andExpect(jsonPath("$.data.details.indicators[0].achievementRate").value(50.0))
				.andExpect(jsonPath("$.data.metrics[?(@.metric=='INDICATOR_ACHIEVEMENT')].numerator", contains(100.0)))
				.andExpect(jsonPath("$.data.metrics[?(@.metric=='INDICATOR_ACHIEVEMENT')].denominator", contains(200.0)));

		mockMvc.perform(get("/api/v1/dashboards/breakdown")
				.param("projectIds", projectA.toString())
				.param("groupBy", "INDICATOR_LEVEL")
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.dimension").value("INDICATOR_LEVEL"))
				.andExpect(jsonPath("$.data.items[?(@.key=='OUTCOME')].value", contains(1)));
	}

	// ------------------------------------------------------------------
	// Zones et geographie
	// ------------------------------------------------------------------

	@Test
	void zonesRollUpActivitiesBeneficiariesAndInterventions() throws Exception {
		mockMvc.perform(get("/api/v1/dashboards/zones")
				.param("projectIds", projectA.toString())
				.param("zoneLevel", "REGION")
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.section").value("zones"))
				.andExpect(jsonPath("$.data.details.level").value("REGION"))
				.andExpect(jsonPath("$.data.details.zones.length()").value(1))
				.andExpect(jsonPath("$.data.details.zones[0].name").value("Region M6"))
				.andExpect(jsonPath("$.data.details.zones[0].projectCount").value(1))
				.andExpect(jsonPath("$.data.details.zones[0].activityCount").value(2))
				.andExpect(jsonPath("$.data.details.zones[0].completedActivities").value(1))
				.andExpect(jsonPath("$.data.details.zones[0].delayedActivities").value(1))
				.andExpect(jsonPath("$.data.details.zones[0].beneficiaryCount").value(3))
				.andExpect(jsonPath("$.data.details.zones[0].interventionCount").value(1))
				.andExpect(jsonPath("$.data.details.zones[0].budget").value(1000.0));

		mockMvc.perform(get("/api/v1/dashboards/zones")
				.param("projectIds", projectA.toString())
				.param("zoneLevel", "VILLAGE")
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.details.level").value("VILLAGE"))
				.andExpect(jsonPath("$.data.details.zones[0].name").value("Village M6"))
				.andExpect(jsonPath("$.data.details.zones[0].activityCount").value(2))
				.andExpect(jsonPath("$.data.details.zones[0].beneficiaryCount").value(3))
				.andExpect(jsonPath("$.data.details.zones[0].interventionCount").value(2));

		mockMvc.perform(get("/api/v1/dashboards/geography")
				.param("projectIds", projectA.toString())
				.param("regionIds", regionId.toString())
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.section").value("geography"))
				.andExpect(jsonPath("$.data.details.zones[0].name").value("Region M6"));
	}

	// ------------------------------------------------------------------
	// Series et periodes
	// ------------------------------------------------------------------

	@Test
	void budgetSeriesReturnsCumulativePlannedCommittedAndSpent() throws Exception {
		UUID lineId = jdbc.queryForObject("select id from budget_lines where project_id = ? and code = 'BL-1'", UUID.class, projectA);
		UUID commitmentId = UUID.randomUUID();
		jdbc.update("""
				insert into finance_commitments(id, project_id, line_id, reference, supplier, description, amount, date, status)
				values (?,?,?,?,?,?,?,?,?)
				""", commitmentId, projectA, lineId, "ENG-M6-1", "Fournisseur", "Engagement M6", new BigDecimal("200"), LocalDate.of(2026, 2, 10), "open");
		jdbc.update("""
				insert into finance_expenses(id, project_id, line_id, commitment_id, reference, date, payee, description, amount, currency, status)
				values (?,?,?,?,?,?,?,?,?,?,?)
				""", UUID.randomUUID(), projectA, lineId, commitmentId, "DEP-M6-1", LocalDate.of(2026, 3, 5), "Payee", "Depense validee", new BigDecimal("150"), "XOF", "validated");
		jdbc.update("""
				insert into finance_expenses(id, project_id, line_id, reference, date, payee, description, amount, currency, status)
				values (?,?,?,?,?,?,?,?,?,?)
				""", UUID.randomUUID(), projectA, lineId, "DEP-M6-2", LocalDate.of(2026, 3, 20), "Payee", "Depense rejetee", new BigDecimal("999"), "XOF", "rejected");

		mockMvc.perform(get("/api/v1/dashboards/series")
				.param("projectIds", projectA.toString())
				.param("from", "2026-01-01")
				.param("to", "2026-03-31")
				.param("granularity", "MONTH")
				.param("metric", "BUDGET")
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.section").value("series"))
				.andExpect(jsonPath("$.data.series.length()").value(3))
				.andExpect(jsonPath("$.data.series[?(@.metric=='BUDGET_PLANNED')].points[0].period", contains("2026-01")))
				.andExpect(jsonPath("$.data.series[?(@.metric=='BUDGET_PLANNED')].points[0].value", contains(1000.0)))
				.andExpect(jsonPath("$.data.series[?(@.metric=='BUDGET_PLANNED')].points[2].value", contains(1000.0)))
				.andExpect(jsonPath("$.data.series[?(@.metric=='BUDGET_COMMITTED')].points[0].value", contains(0)))
				.andExpect(jsonPath("$.data.series[?(@.metric=='BUDGET_COMMITTED')].points[1].value", contains(200.0)))
				.andExpect(jsonPath("$.data.series[?(@.metric=='BUDGET_COMMITTED')].points[2].value", contains(200.0)))
				.andExpect(jsonPath("$.data.series[?(@.metric=='BUDGET_SPENT')].points[1].value", contains(0)))
				.andExpect(jsonPath("$.data.series[?(@.metric=='BUDGET_SPENT')].points[2].value", contains(150.0)));
	}

	@Test
	void seriesAndPeriodsAreComputedWithGranularity() throws Exception {
		mockMvc.perform(get("/api/v1/dashboards/series")
				.param("projectIds", projectA.toString())
				.param("from", "2026-01-01")
				.param("to", "2026-12-31")
				.param("granularity", "MONTH")
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.section").value("series"))
				.andExpect(jsonPath("$.data.series[?(@.metric=='ACTIVITIES_COMPLETED')].points[0].period", contains("2026-02")))
				.andExpect(jsonPath("$.data.series[?(@.metric=='ACTIVITIES_COMPLETED')].points[0].value", contains(1)))
				.andExpect(jsonPath("$.data.series[?(@.metric=='ACTIVITY_QUANTITY')].points[2].value", contains(20.0)))
				.andExpect(jsonPath("$.data.series[?(@.metric=='INTERVENTIONS_VALIDATED')].points[0].value", contains(2)))
				.andExpect(jsonPath("$.data.series[?(@.metric=='BENEFICIARIES_VALIDATED')].points[1].value", contains(1)));

		mockMvc.perform(get("/api/v1/dashboards/periods")
				.param("projectIds", projectA.toString())
				.param("from", "2026-01-01")
				.param("to", "2026-12-31")
				.param("granularity", "MONTH")
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.section").value("periods"))
				.andExpect(jsonPath("$.data.details.granularity").value("MONTH"))
				.andExpect(jsonPath("$.data.details.periods.length()").value(2));

		mockMvc.perform(get("/api/v1/dashboards/breakdown")
				.param("projectIds", projectA.toString())
				.param("groupBy", "PROJECT_STATUS")
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[?(@.key=='EN_COURS')].value", contains(1)));
	}

	// ------------------------------------------------------------------
	// Profils et filtres
	// ------------------------------------------------------------------

	@Test
	void profileAndFiltersRespectScope() throws Exception {
		mockMvc.perform(get("/api/v1/dashboards/me").header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.profile").value("DIRECTION"))
				.andExpect(jsonPath("$.data.sections", hasItem("overview")))
				.andExpect(jsonPath("$.data.sections", hasItem("filters")))
				.andExpect(jsonPath("$.data.permissions", hasItem("dashboard:overview:read")));

		mockMvc.perform(get("/api/v1/dashboards/filters").header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.projects.length()").value(2))
				.andExpect(jsonPath("$.data.donors.length()").value(2))
				.andExpect(jsonPath("$.data.regions.length()").value(1))
				.andExpect(jsonPath("$.data.villages.length()").value(1))
				.andExpect(jsonPath("$.data.projectStatuses", hasItem("EN_COURS")))
				.andExpect(jsonPath("$.data.granularities", hasItem("MONTH")));

		mockMvc.perform(get("/api/v1/dashboards/overview").header("Authorization", "Bearer " + tokenUserTwo))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.scope.projectIds.length()").value(1))
				.andExpect(jsonPath("$.data.details.budget.planned").value(300.0))
				.andExpect(jsonPath("$.data.details.activities.total").value(0));
	}

	// ------------------------------------------------------------------
	// Perimetres et acces inter-utilisateurs
	// ------------------------------------------------------------------

	@Test
	void projectScopedUserOnlySeesAssignedProject() throws Exception {
		Organization orgOne = organizationRepository.findById(organizationOne).orElseThrow();
		User scoped = support.newUserInOrganization(orgOne, null);
		Role chefProjet = roleRepository.findByCode("CP").orElseThrow();
		UserRoleAssignment assignment = new UserRoleAssignment(scoped, chefProjet, orgOne,
				projectRepository.findById(projectA).orElseThrow(), null, null, null, null, null);
		assignmentRepository.saveAndFlush(assignment);
		String scopedToken = login(scoped.getEmail());

		mockMvc.perform(get("/api/v1/dashboards/overview").header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.profile").value("CHEF_PROJET"))
				.andExpect(jsonPath("$.data.scope.projectIds.length()").value(1))
				.andExpect(jsonPath("$.data.scope.projectIds[0]").value(projectA.toString()))
				.andExpect(jsonPath("$.data.details.activities.total").value(4));

		mockMvc.perform(get("/api/v1/dashboards/projects/" + projectB)
				.header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/v1/dashboards/projects/" + projectA)
				.header("Authorization", "Bearer " + scopedToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.section").value("project"));

		mockMvc.perform(get("/api/v1/dashboards/projects/" + projectA)
				.header("Authorization", "Bearer " + tokenUserTwo))
				.andExpect(status().isNotFound());
	}

	@Test
	void dashboardRequiresPermissionAndAdminStaysTechnical() throws Exception {
		String noPermToken = login(support.newUserInOrganization(support.newOrganization(), null).getEmail());
		mockMvc.perform(get("/api/v1/dashboards/overview").header("Authorization", "Bearer " + noPermToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/dashboards/portfolio").header("Authorization", "Bearer " + noPermToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/dashboards/filters").header("Authorization", "Bearer " + noPermToken))
				.andExpect(status().isForbidden());

		String adminToken = login(support.newUserWithRole("ADMIN").getEmail());
		mockMvc.perform(get("/api/v1/dashboards/overview").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/dashboards/portfolio").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isForbidden());
	}

	// ------------------------------------------------------------------
	// Exports
	// ------------------------------------------------------------------

	@Test
	void exportReusesSectionAndStaysOwnedByRequester() throws Exception {
		String exportBody = "{\"format\":\"CSV\",\"section\":\"indicators\",\"filters\":{\"projectIds\":[\""
				+ projectA + "\"]}}";
		String created = mockMvc.perform(post("/api/v1/dashboards/export")
				.header("Authorization", "Bearer " + tokenUserOne)
				.contentType(MediaType.APPLICATION_JSON).content(exportBody))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.data.status").value("READY"))
				.andReturn().getResponse().getContentAsString();
		String jobId = JsonPath.parse(created).read("$.data.id", String.class);

		mockMvc.perform(get("/api/v1/dashboards/exports/" + jobId + "/download")
				.header("Authorization", "Bearer " + tokenUserOne))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/csv"))
				.andExpect(content().string(containsString("INDICATOR_ACHIEVEMENT")));

		mockMvc.perform(get("/api/v1/dashboards/exports/" + jobId)
				.header("Authorization", "Bearer " + tokenUserTwo))
				.andExpect(status().isNotFound());

		Organization orgOne = organizationRepository.findById(organizationOne).orElseThrow();
		User chefProjet = support.newUserInOrganization(orgOne, null);
		Role cpRole = roleRepository.findByCode("CP").orElseThrow();
		assignmentRepository.saveAndFlush(new UserRoleAssignment(chefProjet, cpRole, orgOne,
				projectRepository.findById(projectA).orElseThrow(), null, null, null, null, null));
		String cpToken = login(chefProjet.getEmail());
		String forbiddenBody = "{\"format\":\"CSV\",\"section\":\"beneficiaries\",\"filters\":{\"projectIds\":[\""
				+ projectA + "\"]}}";
		mockMvc.perform(post("/api/v1/dashboards/export")
				.header("Authorization", "Bearer " + cpToken)
				.contentType(MediaType.APPLICATION_JSON).content(forbiddenBody))
				.andExpect(status().isForbidden());
	}

	// ------------------------------------------------------------------
	// Jeu de donnees controle
	// ------------------------------------------------------------------

	private ProjectRef project(Organization organization, String code, String name, ProjectStatus status,
			BigDecimal budget, String currency, Donor donor) {
		ProjectRef project = new ProjectRef(organization, code, name);
		project.setStatus(status);
		project.setBudgetAmount(budget);
		project.setCurrency(currency);
		project.setDonor(donor);
		project.setStartDate(LocalDate.of(2026, 1, 1));
		project.setEndDate(LocalDate.of(2026, 12, 31));
		return projectRepository.saveAndFlush(project);
	}

	private void insertGeography() {
		regionId = UUID.randomUUID();
		departmentId = UUID.randomUUID();
		communeId = UUID.randomUUID();
		villageId = UUID.randomUUID();
		jdbc.update("insert into regions(id, code, name) values (?,?,?)", regionId, "R-M6", "Region M6");
		jdbc.update("insert into departments(id, region_id, code, name) values (?,?,?,?)", departmentId, regionId,
				"D-M6", "Departement M6");
		jdbc.update("insert into communes(id, department_id, code, name) values (?,?,?,?)", communeId, departmentId,
				"C-M6", "Commune M6");
		jdbc.update("insert into villages(id, commune_id, code, name) values (?,?,?,?)", villageId, communeId,
				"V-M6", "Village M6");
	}

	private void insertZones() {
		zoneRegion = UUID.randomUUID();
		zoneVillage = UUID.randomUUID();
		jdbc.update("insert into project_zones(id, project_id, region_id) values (?,?,?)", zoneRegion, projectA,
				regionId);
		jdbc.update("insert into project_zones(id, project_id, village_id) values (?,?,?)", zoneVillage, projectA,
				villageId);
	}

	private void insertActivities() {
		componentA = UUID.randomUUID();
		subcomponentA = UUID.randomUUID();
		jdbc.update("insert into project_components(id, project_id, code, name, sort_order) values (?,?,?,?,?)",
				componentA, projectA, "COMP-A", "Composante A", 0);
		jdbc.update("insert into project_subcomponents(id, component_id, code, name, sort_order) values (?,?,?,?,?)",
				subcomponentA, componentA, "SUB-A", "Sous-composante A", 0);

		activityCompleted = UUID.randomUUID();
		activityInProgress = UUID.randomUUID();
		activityDelayed = UUID.randomUUID();
		activityPlanned = UUID.randomUUID();
		insertActivity(activityCompleted, "ACT-1", "Activite achevee", "ACHEVEE", "2026-01-01", "2026-03-01",
				new BigDecimal("100"), zoneRegion, false, "2026-02-10");
		insertActivity(activityInProgress, "ACT-2", "Activite en cours", "EN_COURS", "2026-01-15",
				LocalDate.now().plusMonths(6).toString(), new BigDecimal("100"), zoneVillage, false, null);
		insertActivity(activityDelayed, "ACT-3", "Activite en retard", "EN_RETARD", "2026-01-01", "2026-05-01",
				new BigDecimal("50"), zoneRegion, false, null);
		insertActivity(activityPlanned, "ACT-4", "Activite planifiee", "PLANIFIEE",
				LocalDate.now().minusMonths(1).toString(), LocalDate.now().plusMonths(8).toString(),
				new BigDecimal("50"), zoneVillage, true, null);

		insertProgress(activityCompleted, new BigDecimal("80"), "2026-02-10", "VALIDATED");
		insertProgress(activityInProgress, new BigDecimal("50"), "2026-03-15", "VALIDATED");
		insertProgress(activityInProgress, new BigDecimal("10"), "2026-03-20", "DRAFT");
		insertProgress(activityDelayed, new BigDecimal("20"), "2026-04-15", "VALIDATED");
	}

	private void insertActivity(UUID id, String code, String name, String status, String start, String end,
			BigDecimal quantity, UUID zoneId, boolean blocked, String actualEnd) {
		jdbc.update("""
				insert into project_activities(id, project_id, subcomponent_id, code, name, status, start_date,
				    end_date, quantity, unit, zone_id, weight, blocked, actual_end_date)
				values (?,?,?,?,?,?,?,?,?,?,?,?,?,?)
				""", id, projectA, subcomponentA, code, name, status, LocalDate.parse(start), LocalDate.parse(end),
				quantity, "unite", zoneId, BigDecimal.ONE, blocked,
				actualEnd == null ? null : LocalDate.parse(actualEnd));
	}

	private void insertProgress(UUID activityId, BigDecimal quantity, String reportedAt, String status) {
		jdbc.update("""
				insert into activity_progress(id, project_id, activity_id, quantity_completed, unit, reported_at,
				    status, version_number)
				values (?,?,?,?,?,?,?,?)
				""", UUID.randomUUID(), projectA, activityId, quantity, "unite", LocalDate.parse(reportedAt), status, 1);
	}

	private void insertIndicators() {
		indicatorA = UUID.randomUUID();
		jdbc.update("""
				insert into indicators(id, project_id, code, title, level, unit, direction, calculation_method,
				    source, active, status)
				values (?,?,?,?,?,?,?,?,?,?,?)
				""", indicatorA, projectA, "IND-A", "Indicateur A", "OUTCOME", "%", "INCREASE",
				"SUM_VALIDATED", "Enquete", true, "ACTIVE");
		jdbc.update("""
				insert into indicator_targets(id, indicator_id, period_type, period_start, period_end, target_value,
				    active)
				values (?,?,?,?,?,?,?)
				""", UUID.randomUUID(), indicatorA, "ANNUAL", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
				new BigDecimal("200"), true);
		insertRealisation(new BigDecimal("60"), "2026-01-01", "2026-03-31", "VALIDATED");
		insertRealisation(new BigDecimal("40"), "2026-04-01", "2026-06-30", "VALIDATED");
		insertRealisation(new BigDecimal("999"), "2026-07-01", "2026-09-30", "DRAFT");
	}

	private void insertRealisation(BigDecimal value, String from, String to, String status) {
		jdbc.update("""
				insert into indicator_realisations(id, indicator_id, period_start, period_end, value, status, manual)
				values (?,?,?,?,?,?,?)
				""", UUID.randomUUID(), indicatorA, LocalDate.parse(from), LocalDate.parse(to), value, status, true);
	}

	private void insertBeneficiaries() {
		UUID beneficiaryOne = UUID.randomUUID();
		UUID beneficiaryTwo = UUID.randomUUID();
		UUID beneficiaryThree = UUID.randomUUID();
		UUID householdOne = UUID.randomUUID();
		UUID householdTwo = UUID.randomUUID();
		insertBeneficiary(beneficiaryOne, "Beneficiaire 1", "1990-05-01", "FEMALE");
		insertBeneficiary(beneficiaryTwo, "Beneficiaire 2", "2015-03-01", "MALE");
		insertBeneficiary(beneficiaryThree, "Beneficiaire 3", "2020-07-01", "MALE");
		jdbc.update("insert into households(id, organization_id, household_code, head_name, village_id) values (?,?,?,?,?)",
				householdOne, organizationOne, "HH-1", "Menage 1", villageId);
		jdbc.update("insert into households(id, organization_id, household_code, head_name, village_id) values (?,?,?,?,?)",
				householdTwo, organizationOne, "HH-2", "Menage 2", villageId);
		insertBeneficiaryProject(beneficiaryOne, "DIRECT", "2026-01-10");
		insertBeneficiaryProject(beneficiaryTwo, "DIRECT", "2026-01-20");
		insertBeneficiaryProject(beneficiaryThree, "INDIRECT", "2026-02-01");

		insertIntervention(beneficiaryOne, householdOne, activityInProgress, "2026-02-01", "VALIDATED");
		insertIntervention(beneficiaryTwo, householdTwo, activityInProgress, "2026-02-15", "VALIDATED");
		insertIntervention(beneficiaryOne, householdOne, activityCompleted, "2026-03-01", "VALIDATED");
		insertIntervention(beneficiaryThree, null, activityCompleted, "2026-03-05", "DRAFT");
	}

	private void insertBeneficiary(UUID id, String name, String birthDate, String gender) {
		jdbc.update("""
				insert into beneficiaries(id, organization_id, full_name, birth_date, gender, village_id)
				values (?,?,?,?,?,?)
				""", id, organizationOne, name, LocalDate.parse(birthDate), gender, villageId);
	}

	private void insertBeneficiaryProject(UUID beneficiaryId, String directIndirect, String registeredAt) {
		jdbc.update("""
				insert into beneficiary_projects(id, beneficiary_id, project_id, direct_indirect, registered_at)
				values (?,?,?,?,?)
				""", UUID.randomUUID(), beneficiaryId, projectA, directIndirect,
				LocalDateTime.parse(registeredAt + "T00:00:00"));
	}

	private void insertIntervention(UUID beneficiaryId, UUID householdId, UUID activityId, String occurredAt,
			String status) {
		jdbc.update("""
				insert into interventions(id, project_id, beneficiary_id, household_id, activity_id, type,
				    direct_indirect, occurred_at, quantity, unit, status)
				values (?,?,?,?,?,?,?,?,?,?,?)
				""", UUID.randomUUID(), projectA, beneficiaryId, householdId, activityId, "DISTRIBUTION",
				"DIRECT", LocalDate.parse(occurredAt), BigDecimal.ONE, "kit", status);
	}

	private void insertRisks() {
		UUID riskOne = insertRisk("RSK-1", "Risque critique", 4, 5, 20, "OPEN");
		insertRisk("RSK-2", "Risque eleve", 3, 4, 12, "UNDER_MONITORING");
		insertRisk("RSK-3", "Risque moyen", 2, 4, 7, "MITIGATED");
		insertRisk("RSK-4", "Risque faible", 1, 3, 3, "CLOSED");
		insertMitigation(riskOne, "PLANNED", "2026-01-01");
		insertMitigation(riskOne, "IN_PROGRESS", "2026-12-31");
		insertMitigation(riskOne, "DONE", "2026-06-30");
	}

	private UUID insertRisk(String code, String title, int probability, int impact, int criticality, String status) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into risks(id, project_id, code, title, category, probability, impact, criticality, status)
				values (?,?,?,?,?,?,?,?,?)
				""", id, projectA, code, title, "OPERATIONNEL", probability, impact, criticality, status);
		return id;
	}

	private void insertMitigation(UUID riskId, String status, String dueDate) {
		jdbc.update("""
				insert into risk_mitigations(id, risk_id, description, due_date, status)
				values (?,?,?,?,?)
				""", UUID.randomUUID(), riskId, "Mesure d'attenuation", LocalDate.parse(dueDate), status);
	}

	private void insertCorrectiveActions() {
		insertCorrectiveAction("OPEN", "MEDIUM", LocalDate.now().plusMonths(2).toString());
		insertCorrectiveAction("IN_PROGRESS", "CRITICAL", LocalDate.now().plusMonths(1).toString());
		insertCorrectiveAction("DONE", "LOW", "2026-05-01");
		insertCorrectiveAction("OPEN", "HIGH", "2026-01-01");
	}

	private void insertCorrectiveAction(String status, String priority, String dueDate) {
		jdbc.update("""
				insert into corrective_actions(id, project_id, activity_id, reason, action_description, due_date,
				    priority, status)
				values (?,?,?,?,?,?,?,?)
				""", UUID.randomUUID(), projectA, activityDelayed, "Ecart constate", "Action corrective",
				LocalDate.parse(dueDate), priority, status);
	}

	private void insertEvaluations() {
		UUID evaluationOne = insertEvaluation("PUBLISHED");
		insertEvaluation("PLANNED");
		insertRecommendation(evaluationOne, "OPEN");
		insertRecommendation(evaluationOne, "IN_PROGRESS");
		insertRecommendation(evaluationOne, "IMPLEMENTED");
		insertRecommendation(evaluationOne, "VERIFIED");
		insertRecommendation(evaluationOne, "CANCELLED");
	}

	private UUID insertEvaluation(String status) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into evaluations(id, project_id, type, title, status, planned_start, planned_end,
				    version_number)
				values (?,?,?,?,?,?,?,?)
				""", id, projectA, "MI_PARCOURS", "Evaluation M6", status, LocalDate.of(2026, 1, 1),
				LocalDate.of(2026, 6, 30), 1);
		return id;
	}

	private void insertRecommendation(UUID evaluationId, String status) {
		jdbc.update("""
				insert into recommendations(id, evaluation_id, title, priority, status)
				values (?,?,?,?,?)
				""", UUID.randomUUID(), evaluationId, "Recommandation " + status, "MEDIUM", status);
	}

	private void insertBudgetLines() {
		insertBudgetLine("BL-1", "Ligne 1", new BigDecimal("600"), new BigDecimal("400"), new BigDecimal("300"));
		insertBudgetLine("BL-2", "Ligne 2", new BigDecimal("400"), new BigDecimal("100"), new BigDecimal("50"));
	}

	private void insertBudgetLine(String code, String label, BigDecimal planned, BigDecimal committed,
			BigDecimal actual) {
		jdbc.update("""
				insert into budget_lines(id, project_id, code, label, planned_amount, committed_amount,
				    actual_amount, currency, period_label)
				values (?,?,?,?,?,?,?,?,?)
				""", UUID.randomUUID(), projectA, code, label, planned, committed, actual, "XOF", "2026");
	}

	private String login(String email) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + AuthTestSupport.PASSWORD + "\"}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.parse(body).read("$.data.accessToken", String.class);
	}
}
