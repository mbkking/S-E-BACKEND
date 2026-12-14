// Service applicatif M6 : tableaux de bord, analyses et exports.
package com.ong.se.dashboard.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.dashboard.application.DashboardQueryRepository.ActivityTotals;
import com.ong.se.dashboard.application.DashboardQueryRepository.BeneficiaryTotals;
import com.ong.se.dashboard.application.DashboardQueryRepository.CorrectiveActionTotals;
import com.ong.se.dashboard.application.DashboardQueryRepository.EvaluationTotals;
import com.ong.se.dashboard.application.DashboardQueryRepository.RiskTotals;
import com.ong.se.dashboard.api.dto.CreateExportRequest;
import com.ong.se.dashboard.api.dto.DashboardBreakdownView;
import com.ong.se.dashboard.api.dto.DashboardFilter;
import com.ong.se.dashboard.api.dto.DashboardFiltersView;
import com.ong.se.dashboard.api.dto.DashboardPeriodView;
import com.ong.se.dashboard.api.dto.DashboardProfileView;
import com.ong.se.dashboard.api.dto.DashboardScopeView;
import com.ong.se.dashboard.api.dto.DashboardSectionView;
import com.ong.se.dashboard.api.dto.DashboardSeriesView;
import com.ong.se.dashboard.api.dto.ExportJobView;
import com.ong.se.dashboard.api.dto.MetricView;
import com.ong.se.dashboard.domain.DashboardExportJob;
import com.ong.se.dashboard.domain.ExportJobStatus;
import com.ong.se.dashboard.infrastructure.DashboardExportJobRepository;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.indicator.domain.Indicator;
import com.ong.se.indicator.domain.IndicatorDirection;
import com.ong.se.indicator.domain.IndicatorRealisation;
import com.ong.se.indicator.domain.IndicatorRealisationStatus;
import com.ong.se.indicator.domain.IndicatorTarget;
import com.ong.se.indicator.infrastructure.IndicatorRealisationRepository;
import com.ong.se.indicator.infrastructure.IndicatorRepository;
import com.ong.se.indicator.infrastructure.IndicatorTargetRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.project.domain.Donor;
import com.ong.se.project.domain.ProjectComponent;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectStatus;
import com.ong.se.project.domain.ProjectZone;
import com.ong.se.project.infrastructure.ProjectComponentRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectShareRepository;
import com.ong.se.project.infrastructure.ProjectZoneRepository;
import com.ong.se.project.infrastructure.BudgetLineRepository;
import com.ong.se.project.infrastructure.FinanceCommitmentRepository;
import com.ong.se.project.infrastructure.FinanceExpenseRepository;
import com.ong.se.project.domain.BudgetLine;
import com.ong.se.project.domain.FinanceCommitment;
import com.ong.se.project.domain.FinanceExpense;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;

import tools.jackson.databind.ObjectMapper;

@Service
public class DashboardService {

	private com.ong.se.indicator.application.IndicatorSourceCalculator sourceCalculator;

	/** Indicateurs automatiques : même calcul que la fiche de l'indicateur. */
	@org.springframework.beans.factory.annotation.Autowired
	void setSourceCalculator(com.ong.se.indicator.application.IndicatorSourceCalculator sourceCalculator) {
		this.sourceCalculator = sourceCalculator;
	}

	private static final String AVAILABLE = "AVAILABLE";
	private static final String NOT_AVAILABLE = "NOT_AVAILABLE";
	private static final String NOT_FOUND = "Ressource introuvable.";
	private static final String FINANCING_NOT_AVAILABLE = "Aucune source de financement obtenu n'est disponible.";

	private final DashboardExportJobRepository exportJobRepository;
	private final DashboardQueryRepository queryRepository;
	private final ProjectRefRepository projectRepository;
	private final ProjectComponentRepository componentRepository;
	private final ProjectZoneRepository projectZoneRepository;
	private final ProjectShareRepository projectShareRepository;
	private final BudgetLineRepository budgetLineRepository;
	private final FinanceCommitmentRepository financeCommitmentRepository;
	private final FinanceExpenseRepository financeExpenseRepository;
	private final IndicatorRepository indicatorRepository;
	private final IndicatorTargetRepository targetRepository;
	private final IndicatorRealisationRepository realisationRepository;
	private final UserRoleAssignmentRepository assignmentRepository;
	private final UserRepository userRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;
	private final ObjectMapper objectMapper;

	public DashboardService(DashboardExportJobRepository exportJobRepository,
			DashboardQueryRepository queryRepository, ProjectRefRepository projectRepository,
			ProjectComponentRepository componentRepository, ProjectZoneRepository projectZoneRepository,
			ProjectShareRepository projectShareRepository, IndicatorRepository indicatorRepository,
			IndicatorTargetRepository targetRepository, IndicatorRealisationRepository realisationRepository,
			UserRoleAssignmentRepository assignmentRepository, UserRepository userRepository, ScopeGuard scopeGuard,
			AuditService auditService, ObjectMapper objectMapper,
			BudgetLineRepository budgetLineRepository,
			FinanceCommitmentRepository financeCommitmentRepository,
			FinanceExpenseRepository financeExpenseRepository) {
		this.exportJobRepository = exportJobRepository;
		this.queryRepository = queryRepository;
		this.projectRepository = projectRepository;
		this.componentRepository = componentRepository;
		this.projectZoneRepository = projectZoneRepository;
		this.projectShareRepository = projectShareRepository;
		this.indicatorRepository = indicatorRepository;
		this.targetRepository = targetRepository;
		this.realisationRepository = realisationRepository;
		this.assignmentRepository = assignmentRepository;
		this.userRepository = userRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
		this.objectMapper = objectMapper;
		this.budgetLineRepository = budgetLineRepository;
		this.financeCommitmentRepository = financeCommitmentRepository;
		this.financeExpenseRepository = financeExpenseRepository;
	}

	// -------------------------------------------------------------------------
	// Vues transverses
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public DashboardSectionView overview(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		List<UUID> ids = scope.projectIds();
		Set<String> permissions = scope.permissions();

		List<MetricView> metrics = new ArrayList<>();
		metrics.add(metric("PROJECT_COUNT", scope.period(), "count", bd(scope.projects().size()), null, null,
				"projects", AVAILABLE));
		metrics.add(metric("ACTIVE_PROJECT_COUNT", scope.period(), "count",
				bd(scope.projects().stream().filter(DashboardService::isActiveProject).count()), null, null,
				"projects", AVAILABLE));
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("projectStatuses", statusDetails(queryRepository.projectStatusCounts(ids)));

		if (has(permissions, "dashboard:activity:read")) {
			ActivityTotals activities = queryRepository.activityTotals(ids, scope.from(), scope.to());
			CorrectiveActionTotals corrective = queryRepository.correctiveActionTotals(ids);
			metrics.add(metric("ACTIVITIES_TOTAL", scope.period(), "count", bd(activities.total()), null, null,
					"project_activities", AVAILABLE));
			metrics.add(metric("ACTIVITIES_COMPLETED", scope.period(), "count", bd(activities.completed()), null, null,
					"project_activities", AVAILABLE));
			metrics.add(metric("ACTIVITIES_DELAYED", scope.period(), "count", bd(activities.delayed()), null, null,
					"project_activities", AVAILABLE));
			metrics.add(metric("CORRECTIVE_ACTIONS_OPEN", scope.period(), "count",
					bd(corrective.open() + corrective.inProgress()), null, null, "corrective_actions", AVAILABLE));
			details.put("activities", activityDetails(activities));
			details.put("correctiveActions", correctiveDetails(corrective));
		}
		if (has(permissions, "dashboard:indicator:read")) {
			List<IndicatorSnapshot> indicators = indicatorSnapshots(ids, filter);
			metrics.addAll(indicatorAggregateMetrics(indicators, scope.period()));
			details.put("indicators", indicatorDetails(indicators));
		}
		if (has(permissions, "dashboard:beneficiary:read")) {
			BeneficiaryTotals beneficiaries = queryRepository.beneficiaryTotals(ids, scope.from(), scope.to());
			metrics.add(metric("BENEFICIARIES_UNIQUE", scope.period(), "count", bd(beneficiaries.unique()), null, null,
					"beneficiary_projects/interventions", AVAILABLE));
			details.put("beneficiaries", beneficiaryDetails(beneficiaries));
		}
		if (has(permissions, "dashboard:risk:read")) {
			RiskTotals risks = queryRepository.riskTotals(ids);
			metrics.add(metric("RISKS_OPEN", scope.period(), "count", bd(risks.open()), null, null, "risks",
					AVAILABLE));
			metrics.add(metric("RISKS_CRITICAL", scope.period(), "count", bd(risks.critical()), null, null, "risks",
					AVAILABLE));
			details.put("risks", riskDetails(risks, queryRepository.riskHeatmap(ids)));
		}
		if (has(permissions, "dashboard:evaluation:read")) {
			EvaluationTotals evaluations = queryRepository.evaluationTotals(ids);
			metrics.add(metric("EVALUATIONS_TOTAL", scope.period(), "count", bd(evaluations.total()), null, null,
					"evaluations", AVAILABLE));
			metrics.add(metric("RECOMMENDATIONS_OPEN", scope.period(), "count",
					bd(evaluations.openRecommendations() + evaluations.inProgressRecommendations()), null, null,
					"recommendations", AVAILABLE));
			details.put("evaluations", evaluationDetails(evaluations, queryRepository.recommendationStatusCounts(ids)));
		}
		if (has(permissions, "dashboard:budget:read")) {
			BudgetSummary budget = budgetSummary(ids);
			metrics.add(metric("BUDGET_PLANNED", scope.period(), "currency", budget.planned(), null, null,
					"projects.budget_amount", AVAILABLE));
			if (budget.hasLines()) {
				metrics.add(metric("BUDGET_SPENT", scope.period(), "currency", budget.actual(), null, null,
						"fin_journal_lines", AVAILABLE));
				metrics.add(metric("BUDGET_COMMITTED", scope.period(), "currency", budget.committed(), null, null,
						"fin_expenses", AVAILABLE));
				BigDecimal allocated = budget.currencies().values().stream()
						.map(values -> values.getOrDefault("linePlanned", BigDecimal.ZERO))
						.reduce(BigDecimal.ZERO, BigDecimal::add);
				metrics.add(metric("BUDGET_ALLOCATED", scope.period(), "currency", allocated, null, null,
						"budget_lines.planned_amount", AVAILABLE));
			} else {
				metrics.add(metric("BUDGET_SPENT", scope.period(), "currency", null, null, null, "budget_lines",
						NOT_AVAILABLE));
			}
			details.put("budget", budgetDetails(budget));
		}
		return section("overview", scope, metrics, details);
	}

	@Transactional(readOnly = true)
	public DashboardSectionView portfolio(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		List<UUID> ids = scope.projectIds();
		Set<String> permissions = scope.permissions();

		List<MetricView> metrics = new ArrayList<>();
		metrics.add(metric("PROJECT_COUNT", scope.period(), "count", bd(scope.projects().size()), null, null,
				"projects", AVAILABLE));
		metrics.add(metric("ACTIVE_PROJECT_COUNT", scope.period(), "count",
				bd(scope.projects().stream().filter(DashboardService::isActiveProject).count()), null, null,
				"projects", AVAILABLE));
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("projects", scope.projects().stream().map(this::projectSummary).toList());
		details.put("projectStatuses", statusDetails(queryRepository.projectStatusCounts(ids)));
		if (has(permissions, "dashboard:activity:read")) {
			ActivityTotals activities = queryRepository.activityTotals(ids, scope.from(), scope.to());
			metrics.addAll(activityMetrics(activities, scope.period()));
			details.put("activities", activityDetails(activities));
		}
		if (has(permissions, "dashboard:indicator:read")) {
			List<IndicatorSnapshot> indicators = indicatorSnapshots(ids, filter);
			metrics.addAll(indicatorAggregateMetrics(indicators, scope.period()));
			details.put("indicators", indicatorDetails(indicators));
		}
		if (has(permissions, "dashboard:budget:read")) {
			BudgetSummary budget = budgetSummary(ids);
			metrics.add(metric("BUDGET_PLANNED", scope.period(), "currency", budget.planned(), null, null,
					"projects.budget_amount", AVAILABLE));
			details.put("budget", budgetDetails(budget));
		}
		return section("portfolio", scope, metrics, details);
	}

	@Transactional(readOnly = true)
	public DashboardSectionView projectDashboard(AuthenticatedUser actor, UUID projectId, DashboardFilter filter) {
		DashboardFilter scoped = withProject(filter, projectId);
		ResolvedScope scope = resolve(actor, scoped);
		List<UUID> ids = scope.projectIds();
		Set<String> permissions = scope.permissions();

		List<MetricView> metrics = new ArrayList<>();
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("projectId", projectId);
		details.put("project", scope.projects().isEmpty() ? null : projectSummary(scope.projects().get(0)));
		details.put("projectStatuses", statusDetails(queryRepository.projectStatusCounts(ids)));
		if (has(permissions, "dashboard:activity:read")) {
			ActivityTotals activities = queryRepository.activityTotals(ids, scope.from(), scope.to());
			metrics.addAll(activityMetrics(activities, scope.period()));
			details.put("activities", activityDetails(activities));
		}
		if (has(permissions, "dashboard:indicator:read")) {
			List<IndicatorSnapshot> indicators = indicatorSnapshots(ids, scoped);
			metrics.addAll(indicatorAggregateMetrics(indicators, scope.period()));
			details.put("indicators", indicatorDetails(indicators));
		}
		if (has(permissions, "dashboard:beneficiary:read")) {
			BeneficiaryTotals beneficiaries = queryRepository.beneficiaryTotals(ids, scope.from(), scope.to());
			metrics.add(metric("BENEFICIARIES_UNIQUE", scope.period(), "count", bd(beneficiaries.unique()), null,
					null, "beneficiary_projects/interventions", AVAILABLE));
			details.put("beneficiaries", beneficiaryDetails(beneficiaries));
		}
		if (has(permissions, "dashboard:risk:read")) {
			RiskTotals risks = queryRepository.riskTotals(ids);
			metrics.add(metric("RISKS_OPEN", scope.period(), "count", bd(risks.open()), null, null, "risks",
					AVAILABLE));
			details.put("risks", riskDetails(risks, queryRepository.riskHeatmap(ids)));
		}
		if (has(permissions, "dashboard:budget:read")) {
			BudgetSummary budget = budgetSummary(ids);
			metrics.add(metric("BUDGET_PLANNED", scope.period(), "currency", budget.planned(), null, null,
					"projects.budget_amount", AVAILABLE));
			details.put("budget", budgetDetails(budget));
		}
		return section("project", scope, metrics, details);
	}

	// -------------------------------------------------------------------------
	// Sections métier
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public DashboardSectionView indicators(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		List<IndicatorSnapshot> indicators = indicatorSnapshots(scope.projectIds(), filter);
		List<MetricView> metrics = new ArrayList<>();
		for (IndicatorSnapshot snapshot : indicators) {
			metrics.add(metric("INDICATOR_ACHIEVEMENT", scope.period(), snapshot.unit(), snapshot.rate(),
					snapshot.realised(), snapshot.target(), "Realisations validees / Cibles", AVAILABLE));
		}
		metrics.addAll(indicatorAggregateMetrics(indicators, scope.period()));
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("indicators", indicatorDetails(indicators));
		details.put("projectCount", scope.projects().size());
		return section("indicators", scope, metrics, details);
	}

	@Transactional(readOnly = true)
	public DashboardSectionView activities(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		List<UUID> ids = scope.projectIds();
		ActivityTotals activities = queryRepository.activityTotals(ids, scope.from(), scope.to());
		CorrectiveActionTotals corrective = queryRepository.correctiveActionTotals(ids);
		List<MetricView> metrics = new ArrayList<>(activityMetrics(activities, scope.period()));
		metrics.add(metric("ACTIVITIES_BLOCKED", scope.period(), "count", bd(activities.blocked()), null, null,
				"project_activities.blocked", AVAILABLE));
		metrics.add(metric("ACTIVITIES_OVERDUE", scope.period(), "count", bd(activities.overdue()), null, null,
				"project_activities.end_date", AVAILABLE));
		metrics.add(metric("ACTIVITIES_EXECUTION_RATE", scope.period(), "%", activities.executionRate(), null, null,
				"activity_progress valides", AVAILABLE));
		metrics.add(metric("CORRECTIVE_ACTIONS_OPEN", scope.period(), "count",
				bd(corrective.open() + corrective.inProgress()), null, null, "corrective_actions", AVAILABLE));
		metrics.add(metric("CORRECTIVE_ACTIONS_OVERDUE", scope.period(), "count", bd(corrective.overdue()), null,
				null, "corrective_actions.due_date", AVAILABLE));

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("activities", activityDetails(activities));
		details.put("statuses", statusDetails(queryRepository.activityStatusCounts(ids), true));
		details.put("correctiveActions", correctiveDetails(corrective));
		return section("activities", scope, metrics, details);
	}

	@Transactional(readOnly = true)
	public DashboardSectionView beneficiaries(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		BeneficiaryTotals totals = queryRepository.beneficiaryTotals(scope.projectIds(), scope.from(), scope.to());
		List<MetricView> metrics = List.of(
				metric("BENEFICIARIES_UNIQUE", scope.period(), "count", bd(totals.unique()), null, null,
						"beneficiary_projects/interventions", AVAILABLE),
				metric("BENEFICIARIES_DIRECT", scope.period(), "count", bd(totals.direct()), null, null,
						"beneficiary_projects.direct_indirect", AVAILABLE),
				metric("BENEFICIARIES_INDIRECT", scope.period(), "count", bd(totals.indirect()), null, null,
						"beneficiary_projects.direct_indirect", AVAILABLE),
				metric("HOUSEHOLDS_UNIQUE", scope.period(), "count", bd(totals.households()), null, null,
						"interventions.household_id", AVAILABLE),
				metric("INTERVENTIONS_TOTAL", scope.period(), "count", bd(totals.interventions()), null, null,
						"interventions", AVAILABLE),
				metric("INTERVENTIONS_VALIDATED", scope.period(), "count", bd(totals.validatedInterventions()), null,
						null, "interventions.status", AVAILABLE));
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("byGender", totals.byGender());
		details.put("byAge", totals.byAge());
		details.put("projectCount", scope.projects().size());
		return section("beneficiaries", scope, metrics, details);
	}

	@Transactional(readOnly = true)
	public DashboardSectionView risks(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		RiskTotals totals = queryRepository.riskTotals(scope.projectIds());
		List<MetricView> metrics = List.of(
				metric("RISKS_TOTAL", scope.period(), "count", bd(totals.total()), null, null, "risks", AVAILABLE),
				metric("RISKS_OPEN", scope.period(), "count", bd(totals.open()), null, null, "risks.status", AVAILABLE),
				metric("RISKS_MONITORING", scope.period(), "count", bd(totals.monitoring()), null, null,
						"risks.status", AVAILABLE),
				metric("RISKS_MITIGATED", scope.period(), "count", bd(totals.mitigated()), null, null,
						"risks.status", AVAILABLE),
				metric("RISKS_CRITICAL", scope.period(), "count", bd(totals.critical()), null, null,
						"risks.criticality", AVAILABLE),
				metric("RISKS_HIGH", scope.period(), "count", bd(totals.high()), null, null, "risks.criticality",
						AVAILABLE),
				metric("RISKS_MEDIUM", scope.period(), "count", bd(totals.medium()), null, null, "risks.criticality",
						AVAILABLE),
				metric("RISKS_LOW", scope.period(), "count", bd(totals.low()), null, null, "risks.criticality",
						AVAILABLE),
				metric("MITIGATIONS_OPEN", scope.period(), "count", bd(totals.openMitigations()), null, null,
						"risk_mitigations.status", AVAILABLE),
				metric("MITIGATIONS_OVERDUE", scope.period(), "count", bd(totals.overdueMitigations()), null, null,
						"risk_mitigations.due_date", AVAILABLE));
		Map<String, Object> details = new LinkedHashMap<>();
		List<DashboardQueryRepository.RiskCell> heatmap = queryRepository.riskHeatmap(scope.projectIds());
		details.put("criticality", riskDetails(totals, heatmap));
		details.put("heatmap", heatmap.stream()
				.map(cell -> Map.of("probability", cell.probability(), "impact", cell.impact(), "count", cell.count()))
				.toList());
		return section("risks", scope, metrics, details);
	}

	@Transactional(readOnly = true)
	public DashboardSectionView geography(AuthenticatedUser actor, DashboardFilter filter) {
		return geography(actor, filter, "geography");
	}

	@Transactional(readOnly = true)
	public DashboardSectionView zones(AuthenticatedUser actor, DashboardFilter filter) {
		return geography(actor, filter, "zones");
	}

	private DashboardSectionView geography(AuthenticatedUser actor, DashboardFilter filter, String sectionName) {
		ResolvedScope scope = resolve(actor, filter);
		String level = filter == null ? null : filter.zoneLevel();
		List<DashboardQueryRepository.ZoneRow> rows = queryRepository.zoneBreakdown(scope.projectIds(), level,
				filter == null ? null : filter.regionIds());
		long activities = rows.stream().mapToLong(DashboardQueryRepository.ZoneRow::activityCount).sum();
		long beneficiaries = rows.stream().mapToLong(DashboardQueryRepository.ZoneRow::beneficiaryCount).sum();
		long interventions = rows.stream().mapToLong(DashboardQueryRepository.ZoneRow::interventionCount).sum();
		List<MetricView> metrics = List.of(
				metric("GEOGRAPHIC_ZONES", scope.period(), "zone", bd(rows.size()), null, null, "project_zones",
						AVAILABLE),
				metric("GEOGRAPHIC_PROJECTS", scope.period(), "count", bd(scope.projects().size()), null, null,
						"projects", AVAILABLE),
				metric("GEOGRAPHIC_ACTIVITIES", scope.period(), "count", bd(activities), null, null,
						"project_activities", AVAILABLE),
				metric("GEOGRAPHIC_BENEFICIARIES", scope.period(), "count", bd(beneficiaries), null, null,
						"beneficiary_projects", AVAILABLE),
				metric("GEOGRAPHIC_INTERVENTIONS", scope.period(), "count", bd(interventions), null, null,
						"interventions", AVAILABLE));
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("level", level == null || level.isBlank() ? "REGION" : level.toUpperCase(Locale.ROOT));
		details.put("zones", rows.stream().map(this::zoneDetails).toList());
		return section(sectionName, scope, metrics, details);
	}

	@Transactional(readOnly = true)
	public DashboardSectionView periods(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		String granularity = granularity(filter);
		List<DashboardQueryRepository.SeriesRow> activityRows = queryRepository.activityCompletedSeries(
				scope.projectIds(), scope.from(), scope.to(), granularity);
		List<DashboardQueryRepository.SeriesRow> interventionRows = queryRepository.interventionSeries(
				scope.projectIds(), scope.from(), scope.to(), granularity);
		Map<String, Map<String, Object>> periods = new LinkedHashMap<>();
		for (DashboardQueryRepository.SeriesRow row : activityRows) {
			periods.computeIfAbsent(row.period(), key -> periodDetails(row));
		}
		for (DashboardQueryRepository.SeriesRow row : interventionRows) {
			periods.computeIfAbsent(row.period(), key -> periodDetails(row));
		}
		List<MetricView> metrics = List.of(
				metric("PERIOD_COUNT", scope.period(), "count", bd(periods.size()), null, null, "activites/interventions",
						AVAILABLE),
				metric("PERIOD_GRANULARITY", scope.period(), "granularity", null, null, null, granularity, AVAILABLE));
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("granularity", granularity);
		details.put("periods", periods.values().stream().toList());
		return section("periods", scope, metrics, details);
	}

	@Transactional(readOnly = true)
	public DashboardSeriesView series(AuthenticatedUser actor, DashboardFilter filter) {
		return series(actor, filter, null);
	}

	@Transactional(readOnly = true)
	public DashboardSeriesView series(AuthenticatedUser actor, DashboardFilter filter, String metric) {
		ResolvedScope scope = resolve(actor, filter);
		String granularity = granularity(filter);
		List<DashboardSeriesView.DashboardSeries> series = new ArrayList<>();
		String requested = metric == null ? null : metric.trim().toUpperCase(Locale.ROOT);
		if (requested == null || "BUDGET".equals(requested)) {
			series.addAll(budgetSeries(scope, granularity));
		}
		if (requested == null || !"BUDGET".equals(requested)) {
			series.add(series("ACTIVITIES_COMPLETED", "count", "project_activities", AVAILABLE,
					queryRepository.activityCompletedSeries(scope.projectIds(), scope.from(), scope.to(), granularity)));
			series.add(series("ACTIVITY_QUANTITY", "quantity", "activity_progress", AVAILABLE,
					queryRepository.activityQuantitySeries(scope.projectIds(), scope.from(), scope.to(), granularity)));
			series.add(series("INTERVENTIONS_VALIDATED", "count", "interventions", AVAILABLE,
					queryRepository.interventionSeries(scope.projectIds(), scope.from(), scope.to(), granularity)));
			series.add(series("BENEFICIARIES_VALIDATED", "count", "interventions", AVAILABLE,
					queryRepository.beneficiarySeries(scope.projectIds(), scope.from(), scope.to(), granularity)));
		}
		if (requested != null && series.isEmpty()) {
			series.add(series(requested, "unknown", "unknown", NOT_AVAILABLE, List.of()));
		}
		return new DashboardSeriesView("series", scope.profile(), AVAILABLE, scope.scope(), scope.periodView(), series,
				Instant.now());
	}

	/**
	 * Series budgetaires cumulees par mois (prevu, engage, depense valide), une serie par devise
	 * (B54) : deux devises ne sont jamais additionnees. L'unite de chaque serie est le code de
	 * devise (XOF, EUR...). Sans projet, les trois series vides gardent l'unite "currency".
	 */
	private List<DashboardSeriesView.DashboardSeries> budgetSeries(ResolvedScope scope, String granularity) {
		List<UUID> ids = scope.projectIds();
		if (ids.isEmpty()) {
			return List.of(
					seriesPoints("BUDGET_PLANNED", "currency", "budget_lines", AVAILABLE, List.of()),
					seriesPoints("BUDGET_COMMITTED", "currency", "finance_commitments", AVAILABLE, List.of()),
					seriesPoints("BUDGET_SPENT", "currency", "finance_expenses", AVAILABLE, List.of()));
		}

		java.util.Map<String, java.math.BigDecimal> plannedByCurrency = new java.util.TreeMap<>();
		List<FinanceCommitment> commitments = new ArrayList<>();
		List<FinanceExpense> expenses = new ArrayList<>();
		for (UUID projectId : ids) {
			for (BudgetLine line : budgetLineRepository.findByProjectIdOrderByCodeAsc(projectId)) {
				if (line.getPlannedAmount() != null) {
					plannedByCurrency.merge(currencyOf(line.getCurrency()), line.getPlannedAmount(), java.math.BigDecimal::add);
				}
			}
			commitments.addAll(financeCommitmentRepository.findByProjectIdOrderByDateDesc(projectId));
			expenses.addAll(financeExpenseRepository.findByProjectIdOrderByDateDesc(projectId));
		}

		java.util.Set<String> currencies = new java.util.TreeSet<>(plannedByCurrency.keySet());
		commitments.forEach(c -> currencies.add(currencyOf(c.getLine() == null ? null : c.getLine().getCurrency())));
		expenses.forEach(e -> currencies.add(expenseCurrency(e)));

		LocalDate start = scope.from() != null ? scope.from() : LocalDate.now().withDayOfMonth(1).minusMonths(11);
		LocalDate end = scope.to() != null ? scope.to() : LocalDate.now();

		List<DashboardSeriesView.DashboardSeries> result = new ArrayList<>();
		for (String currency : currencies) {
			java.math.BigDecimal plannedTotal = plannedByCurrency.getOrDefault(currency, java.math.BigDecimal.ZERO);
			List<FinanceCommitment> currencyCommitments = commitments.stream()
					.filter(c -> currency.equals(currencyOf(c.getLine() == null ? null : c.getLine().getCurrency())))
					.filter(c -> !"CANCELLED".equalsIgnoreCase(c.getStatus()))
					.toList();
			List<FinanceExpense> currencyExpenses = expenses.stream()
					.filter(e -> currency.equals(expenseCurrency(e)))
					.filter(e -> "VALIDATED".equalsIgnoreCase(e.getStatus()))
					.toList();

			List<DashboardSeriesView.SeriesPoint> planned = new ArrayList<>();
			List<DashboardSeriesView.SeriesPoint> committed = new ArrayList<>();
			List<DashboardSeriesView.SeriesPoint> spent = new ArrayList<>();
			java.math.BigDecimal committedCum = java.math.BigDecimal.ZERO;
			java.math.BigDecimal spentCum = java.math.BigDecimal.ZERO;

			for (LocalDate cursor = start.withDayOfMonth(1); !cursor.isAfter(end.withDayOfMonth(1)); cursor = cursor.plusMonths(1)) {
				LocalDate periodStart = cursor;
				LocalDate periodEnd = cursor.withDayOfMonth(cursor.lengthOfMonth());
				String label = cursor.getYear() + "-" + String.format("%02d", cursor.getMonthValue());

				for (FinanceCommitment c : currencyCommitments) {
					if (within(c.getDate(), periodStart, periodEnd) && c.getAmount() != null) committedCum = committedCum.add(c.getAmount());
				}
				for (FinanceExpense e : currencyExpenses) {
					if (within(e.getDate(), periodStart, periodEnd) && e.getAmount() != null) spentCum = spentCum.add(e.getAmount());
				}

				planned.add(new DashboardSeriesView.SeriesPoint(label, periodStart, periodEnd, plannedTotal, null, null));
				committed.add(new DashboardSeriesView.SeriesPoint(label, periodStart, periodEnd, committedCum, null, null));
				spent.add(new DashboardSeriesView.SeriesPoint(label, periodStart, periodEnd, spentCum, null, null));
			}

			result.add(seriesPoints("BUDGET_PLANNED", currency, "budget_lines", AVAILABLE, planned));
			result.add(seriesPoints("BUDGET_COMMITTED", currency, "finance_commitments", AVAILABLE, committed));
			result.add(seriesPoints("BUDGET_SPENT", currency, "finance_expenses", AVAILABLE, spent));
		}
		return result;
	}

	private static String currencyOf(String currency) {
		return currency == null || currency.isBlank() ? "XOF" : currency.trim().toUpperCase(java.util.Locale.ROOT);
	}

	private static String expenseCurrency(FinanceExpense expense) {
		if (expense.getCurrency() != null && !expense.getCurrency().isBlank()) return currencyOf(expense.getCurrency());
		return currencyOf(expense.getLine() == null ? null : expense.getLine().getCurrency());
	}

	private static boolean within(LocalDate date, LocalDate from, LocalDate to) {
		return date != null && !date.isBefore(from) && !date.isAfter(to);
	}

	@Transactional(readOnly = true)
	public DashboardBreakdownView breakdown(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		String dimension = dimension(filter);
		List<UUID> ids = scope.projectIds();
		List<DashboardBreakdownView.BreakdownItem> items = new ArrayList<>();
		switch (dimension) {
			case "ZONE" -> {
				for (DashboardQueryRepository.ZoneRow row : queryRepository.zoneBreakdown(ids,
						filter == null ? null : filter.zoneLevel(), filter == null ? null : filter.regionIds())) {
					items.add(new DashboardBreakdownView.BreakdownItem(row.code(), row.name(), "currency", row.budget(),
							null, null, zoneDetails(row)));
				}
			}
			case "PROJECT_STATUS" -> {
				for (DashboardQueryRepository.ProjectStatusCount row : queryRepository.projectStatusCounts(ids)) {
					items.add(new DashboardBreakdownView.BreakdownItem(row.status(), row.status(), "count",
							bd(row.count()), null, null, Map.of("status", row.status())));
				}
			}
			case "ACTIVITY_STATUS" -> {
				for (DashboardQueryRepository.ActivityStatusCount row : queryRepository.activityStatusCounts(ids)) {
					items.add(new DashboardBreakdownView.BreakdownItem(row.status(), row.status(), "count",
							bd(row.count()), null, null, Map.of("status", row.status())));
				}
			}
			case "RISK_CRITICALITY" -> {
				RiskTotals risks = queryRepository.riskTotals(ids);
				items.add(riskItem("CRITICAL", risks.critical()));
				items.add(riskItem("HIGH", risks.high()));
				items.add(riskItem("MEDIUM", risks.medium()));
				items.add(riskItem("LOW", risks.low()));
			}
			case "BENEFICIARY_GENDER" -> {
				BeneficiaryTotals totals = queryRepository.beneficiaryTotals(ids, scope.from(), scope.to());
				totals.byGender().forEach((key, value) -> items.add(new DashboardBreakdownView.BreakdownItem(key, key,
						"count", bd(value), null, null, Map.of("gender", key))));
			}
			case "BENEFICIARY_AGE" -> {
				BeneficiaryTotals totals = queryRepository.beneficiaryTotals(ids, scope.from(), scope.to());
				totals.byAge().forEach((key, value) -> items.add(new DashboardBreakdownView.BreakdownItem(key, key,
						"count", bd(value), null, null, Map.of("ageGroup", key))));
			}
			case "INDICATOR_LEVEL" -> {
				Map<String, Long> levels = indicatorRepository.findByProjectIdIn(ids).stream()
						.collect(Collectors.groupingBy(i -> i.getLevel() == null ? "NON_RENSEIGNE" : i.getLevel(),
								LinkedHashMap::new, Collectors.counting()));
				levels.forEach((key, value) -> items.add(new DashboardBreakdownView.BreakdownItem(key, key, "count",
						bd(value), null, null, Map.of("level", key))));
			}
			default -> {
				for (ProjectRef project : scope.projects()) {
					items.add(new DashboardBreakdownView.BreakdownItem(project.getCode(), project.getName(), "currency",
							project.getBudgetAmount(), null, null, projectSummary(project)));
				}
			}
		}
		return new DashboardBreakdownView("breakdown", scope.profile(), AVAILABLE, scope.scope(), scope.periodView(),
				dimension, items, Instant.now());
	}

	@Transactional(readOnly = true)
	public DashboardFiltersView filters(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		List<UUID> ids = scope.projectIds();
		Map<UUID, DashboardFiltersView.FilterOption> organizations = new LinkedHashMap<>();
		Map<UUID, DashboardFiltersView.FilterOption> donors = new LinkedHashMap<>();
		for (ProjectRef project : scope.projects()) {
			Organization organization = project.getOrganization();
			if (organization != null) {
				organizations.putIfAbsent(organization.getId(), new DashboardFiltersView.FilterOption(
						organization.getId(), organization.getCode(), organization.getName(), Map.of()));
			}
			Donor donor = project.getDonor();
			if (donor != null) {
				donors.putIfAbsent(donor.getId(), new DashboardFiltersView.FilterOption(donor.getId(),
						donor.getCode(), donor.getName(), Map.of()));
			}
		}
		List<DashboardFiltersView.FilterOption> components = componentRepository
				.findByProjectIdInOrderBySortOrderAscCreatedAtAsc(ids).stream()
				.map(component -> new DashboardFiltersView.FilterOption(component.getId(), component.getCode(),
						component.getName(), Map.of("projectId", component.getProject().getId())))
				.toList();
		Map<UUID, DashboardFiltersView.FilterOption> regions = new LinkedHashMap<>();
		Map<UUID, DashboardFiltersView.FilterOption> departments = new LinkedHashMap<>();
		Map<UUID, DashboardFiltersView.FilterOption> communes = new LinkedHashMap<>();
		Map<UUID, DashboardFiltersView.FilterOption> villages = new LinkedHashMap<>();
		for (ProjectZone zone : projectZoneRepository.findByProjectIdIn(ids)) {
			addRegion(regions, zone.getRegion());
			addDepartment(departments, zone.getDepartment());
			addCommune(communes, zone.getCommune());
			addVillage(villages, zone.getVillage());
			if (zone.getVillage() != null) {
				Village village = zone.getVillage();
				addCommune(communes, village.getCommune());
				if (village.getCommune() != null) {
					addDepartment(departments, village.getCommune().getDepartment());
					if (village.getCommune().getDepartment() != null) {
						addRegion(regions, village.getCommune().getDepartment().getRegion());
					}
				}
			}
			if (zone.getCommune() != null) {
				addDepartment(departments, zone.getCommune().getDepartment());
				if (zone.getCommune().getDepartment() != null) {
					addRegion(regions, zone.getCommune().getDepartment().getRegion());
				}
			}
			if (zone.getDepartment() != null) {
				addRegion(regions, zone.getDepartment().getRegion());
			}
		}
		List<String> indicatorLevels = indicatorRepository.findByProjectIdIn(ids).stream()
				.map(Indicator::getLevel).filter(Objects::nonNull).distinct().sorted().toList();
		return new DashboardFiltersView(scope.profile(), scope.roles(), List.copyOf(organizations.values()),
				scope.projects().stream().map(project -> new DashboardFiltersView.FilterOption(project.getId(),
						project.getCode(), project.getName(), projectSummary(project))).toList(),
				components, List.copyOf(donors.values()), List.copyOf(regions.values()),
				List.copyOf(departments.values()), List.copyOf(communes.values()), List.copyOf(villages.values()),
				List.of(ProjectStatus.values()).stream().map(Enum::name).toList(), indicatorLevels,
				List.of("DAY", "WEEK", "MONTH", "QUARTER", "YEAR"), profiles(), scope.scope(), Instant.now());
	}

	@Transactional(readOnly = true)
	public DashboardProfileView me(AuthenticatedUser actor) {
		List<String> roles = rolesOf(actor);
		List<String> permissions = permissionsOf(actor);
		DashboardFilter filter = new DashboardFilter(null, null, null, null, null, null, null, null, null, null, null,
				null, null, null);
		ResolvedScope scope = resolve(actor, filter);
		return new DashboardProfileView(profileOf(roles), roles, sections(permissions), permissions, scope.scope(),
				Instant.now());
	}

	// -------------------------------------------------------------------------
	// Budget et tendances
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public DashboardSectionView budget(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		BudgetSummary budget = budgetSummary(scope.projectIds());
		List<MetricView> metrics = new ArrayList<>();
		metrics.add(metric("BUDGET_PLANNED", scope.period(), "currency", budget.planned(), null, null,
				"projects.budget_amount", AVAILABLE));
		if (budget.hasLines()) {
			metrics.add(metric("BUDGET_COMMITTED", scope.period(), "currency", budget.committed(), null, null,
					"budget_lines.committed_amount", AVAILABLE));
			metrics.add(metric("BUDGET_SPENT", scope.period(), "currency", budget.actual(), null, null,
					"budget_lines.actual_amount", AVAILABLE));
			metrics.add(metric("BUDGET_AVAILABLE", scope.period(), "currency", budget.available(), null, null,
					"projects.budget_amount - budget_lines.committed_amount", AVAILABLE));
			metrics.add(metric("BUDGET_UTILIZATION_RATE", scope.period(), "%", budget.utilizationRate(), null, null,
					"budget_lines.actual_amount / projects.budget_amount", AVAILABLE));
		} else {
			metrics.add(metric("BUDGET_COMMITTED", scope.period(), "currency", null, null, null, "budget_lines",
					NOT_AVAILABLE));
			metrics.add(metric("BUDGET_SPENT", scope.period(), "currency", null, null, null, "budget_lines",
					NOT_AVAILABLE));
			metrics.add(metric("BUDGET_AVAILABLE", scope.period(), "currency", null, null, null, "budget_lines",
					NOT_AVAILABLE));
			metrics.add(metric("BUDGET_UTILIZATION_RATE", scope.period(), "%", null, null, null, "budget_lines",
					NOT_AVAILABLE));
		}
		metrics.add(metric("FINANCING_OBTAINED", scope.period(), "currency", null, null, null, "financements",
				NOT_AVAILABLE));

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("budget", budgetDetails(budget));
		details.put("financingObtained", Map.of("sourceStatus", NOT_AVAILABLE, "reason", FINANCING_NOT_AVAILABLE));
		details.put("currencyCount", budget.currencies().size());
		return section("budget", scope, metrics, details);
	}

	@Transactional(readOnly = true)
	public DashboardSectionView trends(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		ActivityTotals activities = queryRepository.activityTotals(scope.projectIds(), scope.from(), scope.to());
		List<MetricView> metrics = new ArrayList<>(activityMetrics(activities, scope.period()));
		metrics.addAll(indicatorAggregateMetrics(indicatorSnapshots(scope.projectIds(), filter), scope.period()));
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("groupBy", filter == null ? null : filter.groupBy());
		details.put("granularity", granularity(filter));
		DashboardSeriesView series = series(actor, filter);
		details.put("series", series.series());
		return section("trends", scope, metrics, details);
	}

	@Transactional(readOnly = true)
	public DashboardSectionView evaluations(AuthenticatedUser actor, DashboardFilter filter) {
		ResolvedScope scope = resolve(actor, filter);
		List<UUID> ids = scope.projectIds();
		EvaluationTotals totals = queryRepository.evaluationTotals(ids);
		List<MetricView> metrics = List.of(
				metric("EVALUATIONS_TOTAL", scope.period(), "count", bd(totals.total()), null, null, "evaluations",
						AVAILABLE),
				metric("EVALUATIONS_PLANNED", scope.period(), "count", bd(totals.planned()), null, null,
						"evaluations.status", AVAILABLE),
				metric("EVALUATIONS_SUBMITTED", scope.period(), "count", bd(totals.submitted()), null, null,
						"evaluations.status", AVAILABLE),
				metric("EVALUATIONS_APPROVED", scope.period(), "count", bd(totals.approved()), null, null,
						"evaluations.status", AVAILABLE),
				metric("EVALUATIONS_PUBLISHED", scope.period(), "count", bd(totals.published()), null, null,
						"evaluations.status", AVAILABLE),
				metric("RECOMMENDATIONS_TOTAL", scope.period(), "count", bd(totals.recommendations()), null, null,
						"recommendations", AVAILABLE),
				metric("RECOMMENDATIONS_OPEN", scope.period(), "count",
						bd(totals.openRecommendations() + totals.inProgressRecommendations()), null, null,
						"recommendations.status", AVAILABLE),
				metric("RECOMMENDATIONS_IMPLEMENTED", scope.period(), "count",
						bd(totals.implementedRecommendations() + totals.verifiedRecommendations()), null, null,
						"recommendations.status", AVAILABLE));
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("evaluations", evaluationDetails(totals, queryRepository.recommendationStatusCounts(ids)));
		return section("evaluations", scope, metrics, details);
	}

	// -------------------------------------------------------------------------
	// Exports
	// -------------------------------------------------------------------------

	@Transactional
	public ExportJobView createExport(AuthenticatedUser actor, CreateExportRequest request, String ip, String ua) {
		String format = request.format() == null ? "CSV" : request.format().trim().toUpperCase(Locale.ROOT);
		if (!Set.of("CSV", "JSON").contains(format)) {
			throw new ValidationException("format", "CSV ou JSON requis en MVP");
		}
		String sectionName = request.section() == null || request.section().isBlank() ? "portfolio"
				: request.section().trim().toLowerCase(Locale.ROOT);
		requireSectionPermission(actor, sectionName);
		DashboardExportJob job = new DashboardExportJob(userRepository.findById(actor.userId()).orElse(null), null,
				format);
		job.setFiltersJson(toJson(request.filters()));
		try {
			byte[] content;
			String contentType;
			String fileName;
			DashboardSectionView section = buildSection(actor, sectionName, request.filters());
			if ("JSON".equals(format)) {
				content = objectMapper.writeValueAsBytes(section);
				contentType = "application/json";
				fileName = "dashboard-" + sectionName + "-" + job.getId() + ".json";
			} else {
				content = toCsv(section).getBytes(java.nio.charset.StandardCharsets.UTF_8);
				contentType = "text/csv";
				fileName = "dashboard-" + sectionName + "-" + job.getId() + ".csv";
			}
			job.setFileContent(content);
			job.setContentType(contentType);
			job.setFileName(fileName);
			job.setStatus(ExportJobStatus.READY);
			job.setCompletedAt(Instant.now());
		} catch (ValidationException | NotFoundException | AccessDeniedException e) {
			throw e;
		} catch (Exception e) {
			job.setStatus(ExportJobStatus.FAILED);
			job.setErrorMessage("Export impossible");
			job.setCompletedAt(Instant.now());
		}
		exportJobRepository.save(job);
		auditService.record(AuditService.ACTOR_USER, actor.userId(), "DASHBOARD_EXPORT_CREATED",
				AuditService.OUTCOME_SUCCESS, null, "DASHBOARD_EXPORT_JOB", job.getId().toString(), null, null, ip, ua);
		return toExportView(job);
	}

	@Transactional(readOnly = true)
	public ExportJobView getExport(AuthenticatedUser actor, UUID jobId) {
		return toExportView(requireOwnedJob(actor, jobId));
	}

	@Transactional(readOnly = true)
	public DashboardExportJob getExportFile(AuthenticatedUser actor, UUID jobId) {
		DashboardExportJob job = requireOwnedJob(actor, jobId);
		if (job.getStatus() != ExportJobStatus.READY || job.getFileContent() == null) {
			throw new NotFoundException("Export non disponible.");
		}
		return job;
	}

	private DashboardExportJob requireOwnedJob(AuthenticatedUser actor, UUID jobId) {
		DashboardExportJob job = exportJobRepository.findById(jobId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (job.getRequestedBy() == null || !job.getRequestedBy().getId().equals(actor.userId())) {
			throw new NotFoundException(NOT_FOUND);
		}
		return job;
	}

	private static final Map<String, String> SECTION_PERMISSIONS = Map.ofEntries(
			Map.entry("overview", "dashboard:overview:read"),
			Map.entry("portfolio", "dashboard:portfolio:read"),
			Map.entry("project", "dashboard:project:read"),
			Map.entry("indicators", "dashboard:indicator:read"),
			Map.entry("activities", "dashboard:activity:read"),
			Map.entry("beneficiaries", "dashboard:beneficiary:read"),
			Map.entry("risks", "dashboard:risk:read"),
			Map.entry("geography", "dashboard:geography:read"),
			Map.entry("zones", "dashboard:geography:read"),
			Map.entry("periods", "dashboard:overview:read"),
			Map.entry("budget", "dashboard:budget:read"),
			Map.entry("trends", "dashboard:trend:read"),
			Map.entry("evaluations", "dashboard:evaluation:read"));

	private void requireSectionPermission(AuthenticatedUser actor, String section) {
		String permission = SECTION_PERMISSIONS.get(section);
		if (permission == null) {
			throw new ValidationException("section", "section d'export inconnue : " + section);
		}
		if (!permissionsOf(actor).contains(permission)) {
			throw new AccessDeniedException("Permission requise : " + permission);
		}
	}

	private DashboardSectionView buildSection(AuthenticatedUser actor, String section, DashboardFilter filter) {
		return switch (section) {
			case "overview" -> overview(actor, filter);
			case "portfolio" -> portfolio(actor, filter);
			case "project" -> {
				if (filter == null || filter.projectIds() == null || filter.projectIds().size() != 1) {
					throw new ValidationException("projectIds", "un projet unique est requis pour l'export projet");
				}
				yield projectDashboard(actor, filter.projectIds().get(0), filter);
			}
			case "indicators" -> indicators(actor, filter);
			case "activities" -> activities(actor, filter);
			case "beneficiaries" -> beneficiaries(actor, filter);
			case "risks" -> risks(actor, filter);
			case "geography" -> geography(actor, filter);
			case "zones" -> zones(actor, filter);
			case "periods" -> periods(actor, filter);
			case "budget" -> budget(actor, filter);
			case "trends" -> trends(actor, filter);
			case "evaluations" -> evaluations(actor, filter);
			default -> throw new ValidationException("section", "section d'export inconnue : " + section);
		};
	}

	// -------------------------------------------------------------------------
	// Périmètre et profils
	// -------------------------------------------------------------------------

	private ResolvedScope resolve(AuthenticatedUser actor, DashboardFilter filter) {
		UUID userId = actor.userId();
		List<UUID> accessible = accessibleProjectIds(userId);
		List<UUID> selected;
		List<UUID> requested = filter == null ? null : filter.projectIds();
		if (requested != null && !requested.isEmpty()) {
			selected = new ArrayList<>();
			for (UUID projectId : requested) {
				if (!accessible.contains(projectId)) {
					throw new NotFoundException(NOT_FOUND);
				}
				selected.add(projectId);
			}
		} else {
			selected = new ArrayList<>(accessible);
		}
		if (filter != null && filter.organizationId() != null) {
			scopeGuard.requireOrganization(userId, filter.organizationId());
		}
		if (filter != null && filter.componentIds() != null && !filter.componentIds().isEmpty()) {
			selected.retainAll(componentRepository.findProjectIdsByComponentIdIn(filter.componentIds()));
		}
		if (filter != null && filter.regionIds() != null && !filter.regionIds().isEmpty()) {
			selected.retainAll(queryRepository.projectIdsForRegions(filter.regionIds()));
		}
		List<ProjectRef> projects = selected.isEmpty() ? List.of() : projectRepository.findAllById(selected);
		List<ProjectRef> filtered = projects.stream()
				.filter(project -> filter == null || filter.organizationId() == null
						|| filter.organizationId().equals(organizationId(project)))
				.filter(project -> filter == null || filter.donorId() == null
						|| (project.getDonor() != null && filter.donorId().equals(project.getDonor().getId())))
				.filter(project -> filter == null || filter.statuses() == null || filter.statuses().isEmpty()
						|| filter.statuses().contains(project.getStatus().name()))
				.toList();
		List<UUID> projectIds = filtered.stream().map(ProjectRef::getId).toList();
		List<String> roles = rolesOf(actor);
		String profile = profileOf(roles);
		Set<String> permissions = new LinkedHashSet<>(permissionsOf(actor));
		DashboardScopeView scopeView = new DashboardScopeView(
				filter == null ? null : filter.organizationId(), projectIds,
				filter == null ? null : filter.regionIds(), filter == null ? null : filter.componentIds(),
				filter == null ? null : filter.donorId(), filter == null ? null : filter.statuses(),
				filter == null ? null : filter.indicatorLevels(), filter == null ? null : filter.groupBy());
		return new ResolvedScope(filtered, projectIds, roles, permissions, profile, scopeView,
				filter == null ? null : filter.from(), filter == null ? null : filter.to(), granularity(filter),
				period(filter));
	}

	private List<UUID> accessibleProjectIds(UUID userId) {
		if (userId == null) {
			return List.of();
		}
		Set<UUID> ids = new LinkedHashSet<>();
		for (UserRoleAssignment assignment : assignmentRepository.findByUserId(userId)) {
			if (assignment.getProject() != null) {
				ids.add(assignment.getProject().getId());
			} else if (assignment.getVillage() != null) {
				ids.addAll(queryRepository.projectIdsForZone(null, null, null, assignment.getVillage().getId()));
			} else if (assignment.getCommune() != null) {
				ids.addAll(queryRepository.projectIdsForZone(null, null, assignment.getCommune().getId(), null));
			} else if (assignment.getDepartment() != null) {
				ids.addAll(queryRepository.projectIdsForZone(null, assignment.getDepartment().getId(), null, null));
			} else if (assignment.getRegion() != null) {
				ids.addAll(queryRepository.projectIdsForZone(assignment.getRegion().getId(), null, null, null));
			} else if (assignment.getOrganization() != null) {
				ids.addAll(projectRepository.findByOrganizationIdAndDeletedAtIsNull(assignment.getOrganization().getId()).stream()
						.map(ProjectRef::getId).toList());
			}
		}
		ids.addAll(projectShareRepository.findActiveProjectIdsByUserId(userId, Instant.now()));
		return List.copyOf(ids);
	}

	private List<String> rolesOf(AuthenticatedUser actor) {
		return actor == null || actor.userId() == null ? List.of()
				: assignmentRepository.findRoleCodesByUserId(actor.userId());
	}

	private List<String> permissionsOf(AuthenticatedUser actor) {
		return actor == null || actor.userId() == null ? List.of()
				: assignmentRepository.findPermissionCodesByUserId(actor.userId());
	}

	private static boolean has(Set<String> permissions, String permission) {
		return permissions != null && permissions.contains(permission);
	}

	private static String profileOf(List<String> roles) {
		if (roles.contains("DIR")) {
			return "DIRECTION";
		}
		if (roles.contains("COORD")) {
			return "COORDINATION";
		}
		if (roles.contains("CP")) {
			return "CHEF_PROJET";
		}
		if (roles.contains("SE")) {
			return "SUIVI_EVALUATION";
		}
		if (roles.contains("FIN")) {
			return "FINANCE";
		}
		if (roles.contains("SUP")) {
			return "SUPERVISION";
		}
		if (roles.contains("AGENT")) {
			return "AGENT";
		}
		if (roles.contains("ADMIN")) {
			return "ADMINISTRATION";
		}
		if (roles.contains("BAIL")) {
			return "BAIL";
		}
		return "LECTEUR";
	}

	private static List<String> sections(List<String> permissions) {
		List<String> sections = new ArrayList<>();
		addSection(sections, permissions, "dashboard:overview:read", "overview");
		addSection(sections, permissions, "dashboard:portfolio:read", "portfolio");
		addSection(sections, permissions, "dashboard:project:read", "project");
		addSection(sections, permissions, "dashboard:indicator:read", "indicators");
		addSection(sections, permissions, "dashboard:activity:read", "activities");
		addSection(sections, permissions, "dashboard:beneficiary:read", "beneficiaries");
		addSection(sections, permissions, "dashboard:risk:read", "risks");
		addSection(sections, permissions, "dashboard:geography:read", "geography");
		addSection(sections, permissions, "dashboard:budget:read", "budget");
		addSection(sections, permissions, "dashboard:trend:read", "trends");
		addSection(sections, permissions, "dashboard:evaluation:read", "evaluations");
		addSection(sections, permissions, "dashboard:filter:read", "filters");
		addSection(sections, permissions, "dashboard:profile:read", "profile");
		addSection(sections, permissions, "dashboard:export:create", "exports");
		return sections;
	}

	private static void addSection(List<String> sections, List<String> permissions, String permission, String section) {
		if (permissions.contains(permission)) {
			sections.add(section);
		}
	}

	private static List<String> profiles() {
		return List.of("DIRECTION", "COORDINATION", "CHEF_PROJET", "SUIVI_EVALUATION", "FINANCE", "SUPERVISION",
				"AGENT", "ADMINISTRATION", "BAIL", "LECTEUR");
	}

	// -------------------------------------------------------------------------
	// Indicateurs M3 : cibles, réalisations et taux recalculés
	// -------------------------------------------------------------------------

	private List<IndicatorSnapshot> indicatorSnapshots(List<UUID> projectIds, DashboardFilter filter) {
		if (projectIds == null || projectIds.isEmpty()) {
			return List.of();
		}
		List<Indicator> indicators = indicatorRepository.findByProjectIdIn(projectIds);
		if (filter != null && filter.indicatorIds() != null && !filter.indicatorIds().isEmpty()) {
			indicators = indicators.stream().filter(i -> filter.indicatorIds().contains(i.getId())).toList();
		}
		if (filter != null && filter.indicatorLevels() != null && !filter.indicatorLevels().isEmpty()) {
			Set<String> levels = filter.indicatorLevels().stream().filter(Objects::nonNull)
					.map(value -> value.toUpperCase(Locale.ROOT)).collect(Collectors.toSet());
			indicators = indicators.stream()
					.filter(i -> i.getLevel() != null && levels.contains(i.getLevel().toUpperCase(Locale.ROOT)))
					.toList();
		}
		if (indicators.isEmpty()) {
			return List.of();
		}
		List<UUID> indicatorIds = indicators.stream().map(Indicator::getId).toList();
		Map<UUID, List<IndicatorTarget>> targets = targetRepository
				.findByIndicatorIdInOrderByPeriodStartAsc(indicatorIds).stream()
				.collect(Collectors.groupingBy(target -> target.getIndicator().getId(), LinkedHashMap::new,
						Collectors.toList()));
		Map<UUID, List<IndicatorRealisation>> realisations = realisationRepository
				.findByIndicatorIdInAndStatus(indicatorIds, IndicatorRealisationStatus.VALIDATED).stream()
				.collect(Collectors.groupingBy(realisation -> realisation.getIndicator().getId(), LinkedHashMap::new,
						Collectors.toList()));
		LocalDate from = filter == null ? null : filter.from();
		LocalDate to = filter == null ? null : filter.to();
		List<IndicatorSnapshot> snapshots = new ArrayList<>();
		for (Indicator indicator : indicators) {
			IndicatorTarget target = selectTarget(targets.getOrDefault(indicator.getId(), List.of()), from, to);
			BigDecimal realised = aggregate(realisations.getOrDefault(indicator.getId(), List.of()),
					indicator.getCalculationMethod(), from, to);
			com.ong.se.indicator.application.IndicatorSourceCalculator.Computed computed = indicator.isAutomatic()
					? sourceCalculator.compute(indicator, from, to)
					: null;
			if (computed != null) {
				realised = computed.value();
			}
			BigDecimal targetValue = target == null ? null : target.getTargetValue();
			BigDecimal rate = achievementRate(indicator.getDirection(), realised, targetValue);
			long validatedCount = computed != null ? computed.records()
					: realisations.getOrDefault(indicator.getId(), List.of()).stream()
							.filter(realisation -> matchesPeriod(realisation, from, to))
							.count();
			snapshots.add(new IndicatorSnapshot(indicator, target, realised, targetValue, rate, validatedCount));
		}
		return snapshots;
	}

	private static IndicatorTarget selectTarget(List<IndicatorTarget> targets, LocalDate from, LocalDate to) {
		List<IndicatorTarget> active = targets.stream().filter(IndicatorTarget::isActive).toList();
		if (active.isEmpty()) {
			return null;
		}
		if (from == null && to == null) {
			return active.stream()
					.max(Comparator.comparing(IndicatorTarget::getPeriodEnd,
							Comparator.nullsFirst(Comparator.naturalOrder())))
					.orElse(null);
		}
		for (IndicatorTarget target : active) {
			if (Objects.equals(target.getPeriodStart(), from) && Objects.equals(target.getPeriodEnd(), to)) {
				return target;
			}
		}
		return active.stream().filter(target -> matchesPeriod(target, from, to)).findFirst().orElse(null);
	}

	private static BigDecimal aggregate(List<IndicatorRealisation> realisations, String calculationMethod,
			LocalDate from, LocalDate to) {
		List<IndicatorRealisation> values = realisations.stream()
				.filter(realisation -> matchesPeriod(realisation, from, to)).toList();
		if (values.isEmpty()) {
			return BigDecimal.ZERO;
		}
		String method = calculationMethod == null ? "" : calculationMethod.trim().toUpperCase(Locale.ROOT);
		return switch (method) {
			case "AVERAGE_VALIDATED" -> values.stream().map(IndicatorRealisation::getValue)
					.reduce(BigDecimal.ZERO, BigDecimal::add)
					.divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
			case "LAST_VALIDATED" -> values.stream()
					.max(Comparator.comparing(IndicatorRealisation::getPeriodEnd,
							Comparator.nullsFirst(Comparator.naturalOrder()))
							.thenComparing(IndicatorRealisation::getCreatedAt,
									Comparator.nullsFirst(Comparator.naturalOrder())))
					.map(IndicatorRealisation::getValue).orElse(BigDecimal.ZERO);
			case "COUNT_VALIDATED" -> BigDecimal.valueOf(values.size());
			case "MIN_VALIDATED" -> values.stream().map(IndicatorRealisation::getValue).min(Comparator.naturalOrder())
					.orElse(BigDecimal.ZERO);
			case "MAX_VALIDATED" -> values.stream().map(IndicatorRealisation::getValue).max(Comparator.naturalOrder())
					.orElse(BigDecimal.ZERO);
			default -> values.stream().map(IndicatorRealisation::getValue).reduce(BigDecimal.ZERO, BigDecimal::add);
		};
	}

	private static boolean matchesPeriod(IndicatorTarget target, LocalDate from, LocalDate to) {
		if (from == null && to == null) {
			return true;
		}
		return (from == null || !target.getPeriodEnd().isBefore(from))
				&& (to == null || !target.getPeriodStart().isAfter(to));
	}

	private static boolean matchesPeriod(IndicatorRealisation realisation, LocalDate from, LocalDate to) {
		if (from == null && to == null) {
			return true;
		}
		if (realisation.getPeriodStart() == null || realisation.getPeriodEnd() == null) {
			return false;
		}
		return (from == null || !realisation.getPeriodEnd().isBefore(from))
				&& (to == null || !realisation.getPeriodStart().isAfter(to));
	}

	private static BigDecimal achievementRate(IndicatorDirection direction, BigDecimal realised, BigDecimal target) {
		if (target == null || target.compareTo(BigDecimal.ZERO) == 0) {
			return null;
		}
		if (direction == IndicatorDirection.DECREASE) {
			if (realised == null || realised.compareTo(BigDecimal.ZERO) <= 0) {
				return BigDecimal.valueOf(100).setScale(2, RoundingMode.HALF_UP);
			}
			return target.multiply(BigDecimal.valueOf(100)).divide(realised, 2, RoundingMode.HALF_UP);
		}
		BigDecimal safeRealised = realised == null ? BigDecimal.ZERO : realised;
		return safeRealised.multiply(BigDecimal.valueOf(100)).divide(target, 2, RoundingMode.HALF_UP);
	}

	private List<MetricView> indicatorAggregateMetrics(List<IndicatorSnapshot> snapshots, String period) {
		if (snapshots.isEmpty()) {
			return List.of(metric("INDICATOR_ACHIEVEMENT_AGGREGATE", period, "%", null, null, null,
					"indicator_realisations / indicator_targets", NOT_AVAILABLE));
		}
		Map<String, List<IndicatorSnapshot>> groups = snapshots.stream()
				.collect(Collectors.groupingBy(snapshot -> snapshot.unit() + "|" + snapshot.direction().name() + "|"
						+ snapshot.calculationMethod(), LinkedHashMap::new, Collectors.toList()));
		List<MetricView> metrics = new ArrayList<>();
		for (List<IndicatorSnapshot> group : groups.values()) {
			BigDecimal realised = group.stream().map(IndicatorSnapshot::realised).filter(Objects::nonNull)
					.reduce(BigDecimal.ZERO, BigDecimal::add);
			BigDecimal target = group.stream().map(IndicatorSnapshot::target).filter(Objects::nonNull)
					.reduce(BigDecimal.ZERO, BigDecimal::add);
			BigDecimal rate = achievementRate(group.get(0).direction(), realised, target);
			metrics.add(metric("INDICATOR_ACHIEVEMENT_AGGREGATE", period, group.get(0).unit(), rate, realised, target,
					"indicator_realisations / indicator_targets", AVAILABLE));
		}
		return metrics;
	}

	private List<MetricView> activityMetrics(ActivityTotals totals, String period) {
		return List.of(
				metric("ACTIVITIES_TOTAL", period, "count", bd(totals.total()), null, null, "project_activities",
						AVAILABLE),
				metric("ACTIVITIES_PLANNED", period, "count", bd(totals.planned()), null, null,
						"project_activities.status", AVAILABLE),
				metric("ACTIVITIES_IN_PROGRESS", period, "count", bd(totals.inProgress()), null, null,
						"project_activities.status", AVAILABLE),
				metric("ACTIVITIES_DELAYED", period, "count", bd(totals.delayed()), null, null,
						"project_activities.status", AVAILABLE),
				metric("ACTIVITIES_COMPLETED", period, "count", bd(totals.completed()), null, null,
						"project_activities.status", AVAILABLE));
	}

	// -------------------------------------------------------------------------
	// Budget
	// -------------------------------------------------------------------------

	private BudgetSummary budgetSummary(List<UUID> projectIds) {
		List<DashboardQueryRepository.ProjectBudgetRow> projectBudgets = queryRepository.projectBudgets(projectIds);
		List<DashboardQueryRepository.BudgetLineRow> lines = queryRepository.budgetLines(projectIds);
		BigDecimal planned = projectBudgets.stream().map(DashboardQueryRepository.ProjectBudgetRow::planned)
				.filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal committed = lines.stream().map(DashboardQueryRepository.BudgetLineRow::committed)
				.filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal actual = lines.stream().map(DashboardQueryRepository.BudgetLineRow::actual)
				.filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
		long lineCount = lines.stream().mapToLong(DashboardQueryRepository.BudgetLineRow::lineCount).sum();
		BigDecimal available = planned.subtract(committed);
		BigDecimal utilizationRate = planned.compareTo(BigDecimal.ZERO) > 0
				? actual.multiply(BigDecimal.valueOf(100)).divide(planned, 2, RoundingMode.HALF_UP)
				: null;
		Map<String, Map<String, BigDecimal>> currencies = new LinkedHashMap<>();
		for (DashboardQueryRepository.ProjectBudgetRow row : projectBudgets) {
			currencies.computeIfAbsent(row.currency(), key -> new LinkedHashMap<>()).merge("planned",
					row.planned(), BigDecimal::add);
		}
		for (DashboardQueryRepository.BudgetLineRow row : lines) {
			Map<String, BigDecimal> values = currencies.computeIfAbsent(row.currency(),
					key -> new LinkedHashMap<>());
			values.putIfAbsent("planned", BigDecimal.ZERO);
			values.merge("linePlanned", row.planned(), BigDecimal::add);
			values.merge("committed", row.committed(), BigDecimal::add);
			values.merge("actual", row.actual(), BigDecimal::add);
		}
		return new BudgetSummary(planned, committed, actual, available, utilizationRate, lineCount, currencies);
	}

	private Map<String, Object> budgetDetails(BudgetSummary budget) {
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("planned", budget.planned());
		details.put("committed", budget.hasLines() ? budget.committed() : null);
		details.put("spent", budget.hasLines() ? budget.actual() : null);
		details.put("available", budget.hasLines() ? budget.available() : null);
		details.put("utilizationRate", budget.hasLines() ? budget.utilizationRate() : null);
		details.put("lineCount", budget.lineCount());
		details.put("sourceStatus", budget.hasLines() ? AVAILABLE : NOT_AVAILABLE);
		details.put("currencies", budget.currencies());
		return details;
	}

	// -------------------------------------------------------------------------
	// Helpers de présentation
	// -------------------------------------------------------------------------

	private DashboardSectionView section(String name, ResolvedScope scope, List<MetricView> metrics,
			Map<String, Object> details) {
		return new DashboardSectionView(name, scope.profile(), AVAILABLE, scope.scope(), scope.periodView(), metrics,
				details, Instant.now());
	}

	private static MetricView metric(String metric, String period, String unit, BigDecimal value,
			BigDecimal numerator, BigDecimal denominator, String source, String sourceStatus) {
		return new MetricView(metric, period, unit, value, numerator, denominator, source, Instant.now(), "VALIDATED",
				sourceStatus);
	}

	private static String period(DashboardFilter filter) {
		if (filter == null || (filter.from() == null && filter.to() == null)) {
			return "ALL";
		}
		return String.valueOf(filter.from()) + "/" + String.valueOf(filter.to());
	}

	private static String granularity(DashboardFilter filter) {
		return filter == null || filter.granularity() == null || filter.granularity().isBlank() ? "MONTH"
				: filter.granularity().trim().toUpperCase(Locale.ROOT);
	}

	private static String dimension(DashboardFilter filter) {
		return filter == null || filter.groupBy() == null || filter.groupBy().isBlank() ? "PROJECT"
				: filter.groupBy().trim().toUpperCase(Locale.ROOT);
	}

	private static DashboardFilter withProject(DashboardFilter filter, UUID projectId) {
		if (filter == null) {
			return new DashboardFilter(List.of(projectId), null, null, null, null, null, null, null, null, null, null,
					null, null, null);
		}
		return new DashboardFilter(List.of(projectId), filter.from(), filter.to(), filter.regionIds(),
				filter.componentIds(), filter.groupBy(), filter.organizationId(), filter.donorId(), filter.statuses(),
				filter.indicatorLevels(), filter.zoneLevel(), filter.granularity(), filter.indicatorIds(),
				filter.profile());
	}

	private static UUID organizationId(ProjectRef project) {
		return project.getOrganization() == null ? null : project.getOrganization().getId();
	}

	private static boolean isActiveProject(ProjectRef project) {
		return project.getStatus() != ProjectStatus.CLOTURE;
	}

	private Map<String, Object> projectSummary(ProjectRef project) {
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("id", project.getId());
		details.put("code", project.getCode());
		details.put("name", project.getName());
		details.put("status", project.getStatus() == null ? null : project.getStatus().name());
		details.put("organizationId", organizationId(project));
		details.put("donorId", project.getDonor() == null ? null : project.getDonor().getId());
		details.put("budgetAmount", project.getBudgetAmount());
		details.put("currency", project.getCurrency());
		details.put("startDate", project.getStartDate());
		details.put("endDate", project.getEndDate());
		return details;
	}

	private Map<String, Object> zoneDetails(DashboardQueryRepository.ZoneRow row) {
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("id", row.id());
		details.put("level", row.level());
		details.put("code", row.code());
		details.put("name", row.name());
		details.put("projectCount", row.projectCount());
		details.put("activityCount", row.activityCount());
		details.put("completedActivities", row.completedActivities());
		details.put("delayedActivities", row.delayedActivities());
		details.put("beneficiaryCount", row.beneficiaryCount());
		details.put("interventionCount", row.interventionCount());
		details.put("budget", row.budget());
		return details;
	}

	private Map<String, Object> periodDetails(DashboardQueryRepository.SeriesRow row) {
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("period", row.period());
		details.put("periodStart", row.periodStart());
		details.put("periodEnd", row.periodEnd());
		return details;
	}

	private static Map<String, Object> activityDetails(ActivityTotals totals) {
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("total", totals.total());
		details.put("planned", totals.planned());
		details.put("inProgress", totals.inProgress());
		details.put("delayed", totals.delayed());
		details.put("completed", totals.completed());
		details.put("blocked", totals.blocked());
		details.put("overdue", totals.overdue());
		details.put("plannedQuantity", totals.plannedQuantity());
		details.put("completedQuantity", totals.completedQuantity());
		details.put("executionRate", totals.executionRate());
		return details;
	}

	private static Map<String, Object> beneficiaryDetails(BeneficiaryTotals totals) {
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("unique", totals.unique());
		details.put("direct", totals.direct());
		details.put("indirect", totals.indirect());
		details.put("households", totals.households());
		details.put("interventions", totals.interventions());
		details.put("validatedInterventions", totals.validatedInterventions());
		details.put("byGender", totals.byGender());
		details.put("byAge", totals.byAge());
		return details;
	}

	private static Map<String, Object> riskDetails(RiskTotals totals, List<DashboardQueryRepository.RiskCell> cells) {
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("total", totals.total());
		details.put("open", totals.open());
		details.put("monitoring", totals.monitoring());
		details.put("mitigated", totals.mitigated());
		details.put("closed", totals.closed());
		details.put("critical", totals.critical());
		details.put("high", totals.high());
		details.put("medium", totals.medium());
		details.put("low", totals.low());
		details.put("mitigations", totals.mitigations());
		details.put("openMitigations", totals.openMitigations());
		details.put("overdueMitigations", totals.overdueMitigations());
		details.put("heatmap", cells);
		return details;
	}

	private static Map<String, Object> correctiveDetails(CorrectiveActionTotals totals) {
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("total", totals.total());
		details.put("open", totals.open());
		details.put("inProgress", totals.inProgress());
		details.put("done", totals.done());
		details.put("cancelled", totals.cancelled());
		details.put("overdue", totals.overdue());
		details.put("criticalOpen", totals.criticalOpen());
		return details;
	}

	private static Map<String, Object> evaluationDetails(EvaluationTotals totals,
			List<DashboardQueryRepository.RecommendationStatusCount> recommendations) {
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("total", totals.total());
		details.put("planned", totals.planned());
		details.put("draft", totals.draft());
		details.put("submitted", totals.submitted());
		details.put("approved", totals.approved());
		details.put("published", totals.published());
		details.put("recommendations", totals.recommendations());
		details.put("openRecommendations", totals.openRecommendations());
		details.put("inProgressRecommendations", totals.inProgressRecommendations());
		details.put("implementedRecommendations", totals.implementedRecommendations());
		details.put("verifiedRecommendations", totals.verifiedRecommendations());
		details.put("cancelledRecommendations", totals.cancelledRecommendations());
		details.put("recommendationStatuses", recommendations);
		return details;
	}

	private static List<Map<String, Object>> statusDetails(List<DashboardQueryRepository.ProjectStatusCount> rows) {
		return rows.stream().map(row -> {
			Map<String, Object> details = new LinkedHashMap<>();
			details.put("status", row.status());
			details.put("count", row.count());
			return details;
		}).toList();
	}

	private static List<Map<String, Object>> statusDetails(List<DashboardQueryRepository.ActivityStatusCount> rows,
			boolean activity) {
		return rows.stream().map(row -> {
			Map<String, Object> details = new LinkedHashMap<>();
			details.put("status", row.status());
			details.put("count", row.count());
			return details;
		}).toList();
	}

	private static List<Map<String, Object>> indicatorDetails(List<IndicatorSnapshot> snapshots) {
		return snapshots.stream().map(snapshot -> {
			Map<String, Object> details = new LinkedHashMap<>();
			details.put("id", snapshot.indicator().getId());
			details.put("projectId", snapshot.indicator().getProject().getId());
			details.put("code", snapshot.indicator().getCode());
			details.put("title", snapshot.indicator().getTitle());
			details.put("level", snapshot.indicator().getLevel());
			details.put("unit", snapshot.unit());
			details.put("direction", snapshot.direction().name());
			details.put("calculationMethod", snapshot.calculationMethod());
			details.put("target", snapshot.target());
			details.put("realised", snapshot.realised());
			details.put("achievementRate", snapshot.rate());
			details.put("validatedCount", snapshot.validatedCount());
			details.put("targetPeriodStart", snapshot.targetPeriod() == null ? null : snapshot.targetPeriod().getPeriodStart());
			details.put("targetPeriodEnd", snapshot.targetPeriod() == null ? null : snapshot.targetPeriod().getPeriodEnd());
			return details;
		}).toList();
	}

	private static DashboardBreakdownView.BreakdownItem riskItem(String key, long count) {
		return new DashboardBreakdownView.BreakdownItem(key, key, "count", BigDecimal.valueOf(count), null, null,
				Map.of("criticality", key));
	}

	private static DashboardSeriesView.DashboardSeries series(String metric, String unit, String source,
			String sourceStatus, List<DashboardQueryRepository.SeriesRow> rows) {
		List<DashboardSeriesView.SeriesPoint> points = rows.stream()
				.map(row -> new DashboardSeriesView.SeriesPoint(row.period(), row.periodStart(), row.periodEnd(),
						row.value(), row.value(), null))
				.toList();
		return new DashboardSeriesView.DashboardSeries(metric, unit, source, sourceStatus, points);
	}

	private static DashboardSeriesView.DashboardSeries seriesPoints(String metric, String unit, String source,
			String sourceStatus, List<DashboardSeriesView.SeriesPoint> points) {
		return new DashboardSeriesView.DashboardSeries(metric, unit, source, sourceStatus, points);
	}

	private static void addRegion(Map<UUID, DashboardFiltersView.FilterOption> options, Region region) {
		if (region != null) {
			options.putIfAbsent(region.getId(), new DashboardFiltersView.FilterOption(region.getId(), region.getCode(),
					region.getName(), Map.of("level", "REGION")));
		}
	}

	private static void addDepartment(Map<UUID, DashboardFiltersView.FilterOption> options, Department department) {
		if (department != null) {
			options.putIfAbsent(department.getId(), new DashboardFiltersView.FilterOption(department.getId(),
					department.getCode(), department.getName(), Map.of("level", "DEPARTMENT",
							"regionId", department.getRegion() == null ? null : department.getRegion().getId())));
		}
	}

	private static void addCommune(Map<UUID, DashboardFiltersView.FilterOption> options, Commune commune) {
		if (commune != null) {
			options.putIfAbsent(commune.getId(), new DashboardFiltersView.FilterOption(commune.getId(),
					commune.getCode(), commune.getName(), Map.of("level", "COMMUNE",
							"departmentId", commune.getDepartment() == null ? null : commune.getDepartment().getId())));
		}
	}

	private static void addVillage(Map<UUID, DashboardFiltersView.FilterOption> options, Village village) {
		if (village != null) {
			options.putIfAbsent(village.getId(), new DashboardFiltersView.FilterOption(village.getId(),
					village.getCode(), village.getName(), Map.of("level", "VILLAGE",
							"communeId", village.getCommune() == null ? null : village.getCommune().getId())));
		}
	}

	private static BigDecimal bd(long value) {
		return BigDecimal.valueOf(value);
	}

	private ExportJobView toExportView(DashboardExportJob job) {
		String url = job.getStatus() == ExportJobStatus.READY
				? "/api/v1/dashboards/exports/" + job.getId() + "/download"
				: null;
		return new ExportJobView(job.getId(), job.getStatus().name(), job.getFormat(), job.getFileName(), url,
				job.getErrorMessage(), job.getCreatedAt(), job.getCompletedAt());
	}

	private String toJson(Object value) {
		try {
			return value == null ? null : objectMapper.writeValueAsString(value);
		} catch (Exception e) {
			return null;
		}
	}

	private String toCsv(DashboardSectionView section) {
		StringBuilder sb = new StringBuilder();
		sb.append("metric,period,unit,value,numerator,denominator,source,updatedAt,validationStatus,sourceStatus\n");
		for (MetricView metric : section.metrics()) {
			sb.append(esc(metric.metric())).append(',').append(esc(metric.period())).append(',')
					.append(esc(metric.unit())).append(',').append(metric.value()).append(',')
					.append(metric.numerator()).append(',').append(metric.denominator()).append(',')
					.append(esc(metric.source())).append(',').append(metric.updatedAt()).append(',')
					.append(esc(metric.validationStatus())).append(',').append(esc(metric.sourceStatus())).append('\n');
		}
		return sb.toString();
	}

	private static String esc(String value) {
		if (value == null) {
			return "";
		}
		String escaped = value.replace("\"", "\"\"");
		return escaped.contains(",") || escaped.contains("\"") ? "\"" + escaped + "\"" : escaped;
	}

	// -------------------------------------------------------------------------
	// Types internes
	// -------------------------------------------------------------------------

	private record ResolvedScope(List<ProjectRef> projects, List<UUID> projectIds, List<String> roles,
			Set<String> permissions, String profile, DashboardScopeView scope, LocalDate from, LocalDate to,
			String granularity, String period) {
		DashboardPeriodView periodView() {
			return new DashboardPeriodView(from, to, granularity, period);
		}
	}

	/** {@code validatedCount} : mesures validées retenues ; 0 signifie « pas encore mesuré ». */
	private record IndicatorSnapshot(Indicator indicator, IndicatorTarget targetPeriod, BigDecimal realised,
			BigDecimal target, BigDecimal rate, long validatedCount) {
		String unit() {
			return indicator.getUnit();
		}

		IndicatorDirection direction() {
			return indicator.getDirection();
		}

		String calculationMethod() {
			return indicator.getCalculationMethod();
		}
	}

	private record BudgetSummary(BigDecimal planned, BigDecimal committed, BigDecimal actual, BigDecimal available,
			BigDecimal utilizationRate, long lineCount, Map<String, Map<String, BigDecimal>> currencies) {
		boolean hasLines() {
			return lineCount > 0;
		}
	}
}
