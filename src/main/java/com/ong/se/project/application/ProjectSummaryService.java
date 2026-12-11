package com.ong.se.project.application;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.project.api.dto.ProjectSummaryDetailView;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.FinanceCommitmentRepository;
import com.ong.se.project.infrastructure.FinanceExpenseRepository;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectComponentRepository;
import com.ong.se.project.infrastructure.ProjectIncidentRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectTeamAssignmentRepository;
import com.ong.se.risk.infrastructure.RiskRepository;

@Service
public class ProjectSummaryService {

	private final ProjectRefRepository projectRepository;
	private final ScopeGuard scopeGuard;
	private final ProjectComponentRepository componentRepository;
	private final ProjectActivityRepository activityRepository;
	private final ProjectTeamAssignmentRepository teamAssignmentRepository;
	private final FinanceCommitmentRepository commitmentRepository;
	private final FinanceExpenseRepository expenseRepository;
	private final RiskRepository riskRepository;
	private final ProjectIncidentRepository incidentRepository;

	public ProjectSummaryService(ProjectRefRepository projectRepository, ScopeGuard scopeGuard,
			ProjectComponentRepository componentRepository, ProjectActivityRepository activityRepository,
			ProjectTeamAssignmentRepository teamAssignmentRepository,
			FinanceCommitmentRepository commitmentRepository, FinanceExpenseRepository expenseRepository,
			RiskRepository riskRepository, ProjectIncidentRepository incidentRepository) {
		this.projectRepository = projectRepository;
		this.scopeGuard = scopeGuard;
		this.componentRepository = componentRepository;
		this.activityRepository = activityRepository;
		this.teamAssignmentRepository = teamAssignmentRepository;
		this.commitmentRepository = commitmentRepository;
		this.expenseRepository = expenseRepository;
		this.riskRepository = riskRepository;
		this.incidentRepository = incidentRepository;
	}

	@Transactional(readOnly = true)
	public ProjectSummaryDetailView summary(AuthenticatedUser actor, UUID projectId) {
		ProjectRef p = requireProject(actor, projectId);

		long components = componentRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId).size();
		List<ProjectActivity> activities = activityRepository.findByProjectId(projectId);
		long activitiesCompleted = activities.stream().filter(a -> "ACHEVEE".equals(a.getStatus())).count();
		long team = teamAssignmentRepository.findByProjectId(projectId).stream().filter(t -> t.isActive()).count();

		BigDecimal committed = commitmentRepository.findByProjectIdOrderByDateDesc(projectId).stream()
				.filter(c -> !"cancelled".equalsIgnoreCase(c.getStatus()))
				.map(c -> c.getAmount() == null ? BigDecimal.ZERO : c.getAmount())
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal spent = expenseRepository.findByProjectIdOrderByDateDesc(projectId).stream()
				.filter(e -> "validated".equalsIgnoreCase(e.getStatus()) || "paid".equalsIgnoreCase(e.getStatus()))
				.map(e -> e.getAmount() == null ? BigDecimal.ZERO : e.getAmount())
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal planned = p.getBudgetAmount() == null ? BigDecimal.ZERO : p.getBudgetAmount();
		BigDecimal remaining = planned.subtract(committed);

		long risksOpen = riskRepository.findByProjectId(projectId).stream()
				.filter(r -> !"CLOSED".equalsIgnoreCase(String.valueOf(r.getStatus())) && !"RESOLVED".equalsIgnoreCase(String.valueOf(r.getStatus())))
				.count();
		long incidentsOpen = incidentRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
				.filter(i -> "OPEN".equals(i.getStatus()) || "IN_PROGRESS".equals(i.getStatus()))
				.count();

		List<Map<String, Object>> recentActions = activities.stream()
				.sorted((a, b) -> {
					if (a.getUpdatedAt() == null && b.getUpdatedAt() == null) return 0;
					if (a.getUpdatedAt() == null) return 1;
					if (b.getUpdatedAt() == null) return -1;
					return b.getUpdatedAt().compareTo(a.getUpdatedAt());
				})
				.limit(5)
				.map(a -> {
					Map<String, Object> m = new LinkedHashMap<>();
					m.put("type", "ACTIVITY");
					m.put("id", a.getId());
					m.put("label", a.getName());
					m.put("status", a.getStatus());
					m.put("updatedAt", a.getUpdatedAt());
					return m;
				})
				.toList();

		return new ProjectSummaryDetailView(p.getId(), p.getCode(), p.getName(),
				p.getStatus() == null ? null : p.getStatus().name(),
				p.getKind() == null ? null : p.getKind().name(),
				p.getProgram() == null ? null : p.getProgram().getId(),
				p.getStartDate(), p.getEndDate(), p.getCurrency(),
				planned, committed, spent, remaining,
				components, activities.size(), activitiesCompleted, team,
				risksOpen, incidentsOpen, recentActions);
	}

	private ProjectRef requireProject(AuthenticatedUser actor, UUID projectId) {
		if (projectId == null) {
			throw new NotFoundException("Projet introuvable");
		}
		scopeGuard.requireProject(actor.userId(), projectId);
		return projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Projet introuvable"));
	}
}
