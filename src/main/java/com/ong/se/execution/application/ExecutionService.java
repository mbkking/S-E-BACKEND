// Service applicatif M5 : suivi execution, avancements, ecarts, actions correctives.
package com.ong.se.execution.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.evaluation.domain.Recommendation;
import com.ong.se.evaluation.infrastructure.RecommendationRepository;
import com.ong.se.execution.api.dto.ActivityTimelineView;
import com.ong.se.execution.api.dto.AssignCorrectiveActionRequest;
import com.ong.se.execution.api.dto.CloseCorrectiveActionRequest;
import com.ong.se.execution.api.dto.CorrectiveActionProgressRequest;
import com.ong.se.execution.api.dto.CorrectiveActionUpdateView;
import com.ong.se.execution.api.dto.CorrectiveActionView;
import com.ong.se.execution.api.dto.CreateCorrectiveActionRequest;
import com.ong.se.execution.api.dto.CreateProgressRequest;
import com.ong.se.execution.api.dto.ExecutionSummaryView;
import com.ong.se.execution.api.dto.ProgressDecisionRequest;
import com.ong.se.execution.api.dto.ProgressView;
import com.ong.se.execution.api.dto.UpdateCorrectiveActionRequest;
import com.ong.se.execution.api.dto.UpdateProgressRequest;
import com.ong.se.execution.api.dto.VarianceView;
import com.ong.se.execution.domain.ActivityProgress;
import com.ong.se.execution.domain.CorrectiveAction;
import com.ong.se.execution.domain.CorrectiveActionPriority;
import com.ong.se.execution.domain.CorrectiveActionStatus;
import com.ong.se.execution.domain.CorrectiveActionUpdate;
import com.ong.se.execution.domain.ProgressStatus;
import com.ong.se.execution.infrastructure.ActivityProgressRepository;
import com.ong.se.execution.infrastructure.CorrectiveActionRepository;
import com.ong.se.execution.infrastructure.CorrectiveActionUpdateRepository;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.project.domain.ActivityMilestone;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectComponent;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectZone;
import com.ong.se.project.infrastructure.ActivityMilestoneRepository;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectZoneRepository;
import com.ong.se.risk.domain.Risk;
import com.ong.se.risk.infrastructure.RiskRepository;

@Service
public class ExecutionService {

    private com.ong.se.project.application.ProjectPeriod period;

    /** Cohérence des dates avec la période du projet. */
    @org.springframework.beans.factory.annotation.Autowired
    void setPeriod(com.ong.se.project.application.ProjectPeriod period) {
        this.period = period;
    }
    private static final String NOT_FOUND = "Ressource introuvable.";
    private static final Set<String> TERMINAL_ACTIVITY_STATUSES = Set.of("ACHEVEE", "ANNULEE");

    private final ActivityProgressRepository progressRepository;
    private final CorrectiveActionRepository correctiveActionRepository;
    private final CorrectiveActionUpdateRepository correctiveActionUpdateRepository;
    private final ProjectActivityRepository activityRepository;
    private final ProjectRefRepository projectRepository;
    private final ProjectZoneRepository zoneRepository;
    private final ActivityMilestoneRepository milestoneRepository;
    private final UserRepository userRepository;
    private final UserRoleAssignmentRepository assignmentRepository;
    private final RiskRepository riskRepository;
    private final RecommendationRepository recommendationRepository;
    private final ScopeGuard scopeGuard;
    private final PermissionEvaluator permissionEvaluator;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    private final com.ong.se.document.application.EvidenceGuard evidenceGuard;

    public ExecutionService(ActivityProgressRepository progressRepository,
            CorrectiveActionRepository correctiveActionRepository,
            CorrectiveActionUpdateRepository correctiveActionUpdateRepository,
            ProjectActivityRepository activityRepository, ProjectRefRepository projectRepository,
            ProjectZoneRepository zoneRepository, ActivityMilestoneRepository milestoneRepository,
            UserRepository userRepository, UserRoleAssignmentRepository assignmentRepository,
            RiskRepository riskRepository, RecommendationRepository recommendationRepository,
            ScopeGuard scopeGuard, PermissionEvaluator permissionEvaluator, AuditService auditService,
            ObjectMapper objectMapper,
            com.ong.se.document.application.EvidenceGuard evidenceGuard) {
        this.evidenceGuard = evidenceGuard;
        this.progressRepository = progressRepository;
        this.correctiveActionRepository = correctiveActionRepository;
        this.correctiveActionUpdateRepository = correctiveActionUpdateRepository;
        this.activityRepository = activityRepository;
        this.projectRepository = projectRepository;
        this.zoneRepository = zoneRepository;
        this.milestoneRepository = milestoneRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.riskRepository = riskRepository;
        this.recommendationRepository = recommendationRepository;
        this.scopeGuard = scopeGuard;
        this.permissionEvaluator = permissionEvaluator;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    // ------------------------------------------------------------------
    // Execution / progression
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public ExecutionSummaryView projectExecution(AuthenticatedUser actor, UUID projectId) {
        scopeGuard.requireProject(actor.userId(), projectId);
        projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        List<ProjectActivity> activities = activityRepository.findByProjectId(projectId);

        List<ExecutionSummaryView.ActivityExecutionView> views = new ArrayList<>();
        Map<UUID, ComponentAccumulator> components = new HashMap<>();
        BigDecimal weightedRateSum = BigDecimal.ZERO;
        BigDecimal weightSum = BigDecimal.ZERO;
        BigDecimal simpleRateSum = BigDecimal.ZERO;
        int rateCount = 0;
        long overdue = 0;
        long blocked = 0;
        long completed = 0;

        for (ProjectActivity activity : activities) {
            ExecutionSummaryView.ActivityExecutionView view = toActivityExecution(activity);
            views.add(view);
            if (view.overdue()) overdue++;
            if (view.blocked()) blocked++;
            if ("ACHEVEE".equals(view.status())) completed++;
            if (view.executionRate() != null) {
                simpleRateSum = simpleRateSum.add(view.executionRate());
                rateCount++;
                BigDecimal weight = activity.getWeight() == null ? BigDecimal.ONE : activity.getWeight();
                weightedRateSum = weightedRateSum.add(view.executionRate().multiply(weight));
                weightSum = weightSum.add(weight);
            }
            ProjectComponent component = activity.getSubcomponent().getComponent();
            ComponentAccumulator acc = components.computeIfAbsent(component.getId(), id -> new ComponentAccumulator(component));
            acc.add(view);
        }

        BigDecimal average = rateCount == 0 ? null
                : simpleRateSum.divide(BigDecimal.valueOf(rateCount), 2, RoundingMode.HALF_UP);
        BigDecimal projectRate = weightSum.compareTo(BigDecimal.ZERO) == 0 ? null
                : weightedRateSum.divide(weightSum, 2, RoundingMode.HALF_UP);
        List<ExecutionSummaryView.ComponentExecutionView> componentViews = components.values().stream()
                .sorted(Comparator.comparing(acc -> acc.component.getName(), Comparator.nullsLast(String::compareToIgnoreCase)))
                .map(ComponentAccumulator::toView).toList();
        return new ExecutionSummaryView(projectId, activities.size(), overdue, blocked, completed, average, projectRate,
                componentViews, views);
    }

    @Transactional(readOnly = true)
    public List<ProgressView> listProgress(AuthenticatedUser actor, UUID activityId) {
        ProjectActivity activity = requireActivity(actor, activityId);
        return progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(activity.getId()).stream()
                .map(this::toProgressView).toList();
    }

    @Transactional
    public ProgressView createProgress(AuthenticatedUser actor, UUID activityId, CreateProgressRequest req, String ip, String ua) {
        ProjectActivity activity = requireActivity(actor, activityId);
        requireNotTerminal(activity);
        if (req.quantityCompleted() == null) throw new ValidationException("quantityCompleted", "requis");
        if (req.quantityCompleted().compareTo(BigDecimal.ZERO) < 0) throw new ValidationException("quantityCompleted", "doit être >= 0");
        if (req.reportedAt() == null) throw new ValidationException("reportedAt", "requis");
        period.requireObserved(activity.getProject().getId(), req.reportedAt(), "reportedAt", "La déclaration d'avancement");
        ActivityProgress p = new ActivityProgress(activity.getProject(), activity, req.reportedAt());
        p.setQuantityCompleted(req.quantityCompleted());
        p.setUnit(resolveUnit(req.unit(), activity));
        p.setComment(trimToNull(req.comment()));
        evidenceGuard.requireUsable(req.evidenceDocumentIds(), activity.getProject());
        p.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        p.setReportedBy(userRepository.findById(actor.userId()).orElse(null));
        p.setStatus(ProgressStatus.DRAFT);
        progressRepository.save(p);
        if (activity.getActualStartDate() == null) activity.setActualStartDate(req.reportedAt());
        touchActivityStatus(activity);
        activityRepository.save(activity);
        audit(actor, "ACTIVITY_PROGRESS_CREATED", "ACTIVITY_PROGRESS", p.getId().toString(), ip, ua);
        return toProgressView(p);
    }

    @Transactional
    public ProgressView updateProgress(AuthenticatedUser actor, UUID progressId, UpdateProgressRequest req, String ip, String ua) {
        ActivityProgress p = requireProgress(actor, progressId);
        if (p.getStatus() == ProgressStatus.VALIDATED) throw new ConflictException("Avancement validé : créer une version corrective.");
        if (p.getStatus() == ProgressStatus.SUBMITTED) throw new ConflictException("Avancement soumis : attendre validation ou retour.");
        if (req.quantityCompleted() != null) {
            if (req.quantityCompleted().compareTo(BigDecimal.ZERO) < 0) throw new ValidationException("quantityCompleted", "doit être >= 0");
            p.setQuantityCompleted(req.quantityCompleted());
        }
        if (req.unit() != null) p.setUnit(resolveUnit(req.unit(), p.getActivity()));
        if (req.reportedAt() != null) {
            period.requireObserved(p.getProject().getId(), req.reportedAt(), "reportedAt", "La déclaration d'avancement");
            p.setReportedAt(req.reportedAt());
        }
        if (req.comment() != null) p.setComment(trimToNull(req.comment()));
        evidenceGuard.requireUsable(req.evidenceDocumentIds(), p.getProject());
        if (req.evidenceDocumentIds() != null) p.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        progressRepository.save(p);
        ProjectActivity activity = p.getActivity();
        if (activity.getActualStartDate() == null) activity.setActualStartDate(p.getReportedAt());
        touchActivityStatus(activity);
        activityRepository.save(activity);
        audit(actor, "ACTIVITY_PROGRESS_UPDATED", "ACTIVITY_PROGRESS", p.getId().toString(), ip, ua);
        return toProgressView(p);
    }

    @Transactional
    public ProgressView submitProgress(AuthenticatedUser actor, UUID progressId, String ip, String ua) {
        ActivityProgress p = requireProgress(actor, progressId);
        if (p.getStatus() != ProgressStatus.DRAFT && p.getStatus() != ProgressStatus.REJECTED)
            throw new ConflictException("Statut incompatible pour soumission.");
        p.setStatus(ProgressStatus.SUBMITTED);
        p.setSubmittedAt(Instant.now());
        p.setDecisionComment(null);
        progressRepository.save(p);
        audit(actor, "ACTIVITY_PROGRESS_SUBMITTED", "ACTIVITY_PROGRESS", p.getId().toString(), ip, ua);
        return toProgressView(p);
    }

    @Transactional
    public ProgressView rejectProgress(AuthenticatedUser actor, UUID progressId, ProgressDecisionRequest req, String ip, String ua) {
        ActivityProgress p = requireProgress(actor, progressId);
        if (p.getStatus() != ProgressStatus.SUBMITTED)
            throw new ConflictException("Seul un avancement soumis peut être rejeté.");
        String comment = req == null ? null : trimToNull(req.comment());
        if (comment == null) throw new ValidationException("comment", "motif de rejet requis");
        p.setStatus(ProgressStatus.REJECTED);
        p.setDecisionComment(comment);
        progressRepository.save(p);
        audit(actor, "ACTIVITY_PROGRESS_REJECTED", "ACTIVITY_PROGRESS", p.getId().toString(), ip, ua);
        return toProgressView(p);
    }

    @Transactional
    public ProgressView validateProgress(AuthenticatedUser actor, UUID progressId, ProgressDecisionRequest req, String ip, String ua) {
        ActivityProgress p = requireProgress(actor, progressId);
        if (p.getStatus() != ProgressStatus.SUBMITTED)
            throw new ConflictException("Seul un avancement soumis peut être validé.");
        if (p.getReportedBy() != null && p.getReportedBy().getId().equals(actor.userId()))
            throw new ConflictException("Le déclarant ne peut pas valider sa propre déclaration.");
        p.setStatus(ProgressStatus.VALIDATED);
        p.setValidatedBy(userRepository.findById(actor.userId()).orElse(null));
        p.setValidatedAt(Instant.now());
        p.setDecisionComment(req == null ? null : trimToNull(req.comment()));
        progressRepository.save(p);
        ProjectActivity activity = p.getActivity();
        touchActivityStatus(activity);
        activityRepository.save(activity);
        audit(actor, "ACTIVITY_PROGRESS_VALIDATED", "ACTIVITY_PROGRESS", p.getId().toString(), ip, ua);
        return toProgressView(p);
    }

    @Transactional
    public ProgressView createCorrectiveProgress(AuthenticatedUser actor, UUID progressId, CreateProgressRequest req, String ip, String ua) {
        ActivityProgress source = requireProgress(actor, progressId);
        if (source.getStatus() != ProgressStatus.VALIDATED && source.getStatus() != ProgressStatus.REJECTED)
            throw new ConflictException("Une version corrective nécessite un avancement validé ou rejeté.");
        if (req.quantityCompleted() == null) throw new ValidationException("quantityCompleted", "requis");
        if (req.quantityCompleted().compareTo(BigDecimal.ZERO) < 0) throw new ValidationException("quantityCompleted", "doit être >= 0");
        if (req.reportedAt() == null) throw new ValidationException("reportedAt", "requis");
        ProjectActivity activity = source.getActivity();
        period.requireObserved(activity.getProject().getId(), req.reportedAt(), "reportedAt", "La déclaration d'avancement");
        ActivityProgress p = new ActivityProgress(activity.getProject(), activity, req.reportedAt());
        p.setQuantityCompleted(req.quantityCompleted());
        p.setUnit(resolveUnit(req.unit(), activity));
        p.setComment(trimToNull(req.comment()));
        evidenceGuard.requireUsable(req.evidenceDocumentIds(), activity.getProject());
        p.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        p.setReportedBy(userRepository.findById(actor.userId()).orElse(null));
        p.setStatus(ProgressStatus.DRAFT);
        p.setCorrectiveOf(source);
        p.setVersionNumber(source.getVersionNumber() + 1);
        progressRepository.save(p);
        if (activity.getActualStartDate() == null) activity.setActualStartDate(req.reportedAt());
        touchActivityStatus(activity);
        activityRepository.save(activity);
        audit(actor, "ACTIVITY_PROGRESS_CORRECTIVE_CREATED", "ACTIVITY_PROGRESS", p.getId().toString(), ip, ua);
        return toProgressView(p);
    }

    @Transactional(readOnly = true)
    public ActivityTimelineView timeline(AuthenticatedUser actor, UUID activityId) {
        ProjectActivity activity = requireActivity(actor, activityId);
        List<ProgressView> progress = progressRepository
                .findByActivityIdOrderByReportedAtDescCreatedAtDesc(activityId).stream().map(this::toProgressView).toList();
        List<ActivityTimelineView.MilestoneItem> milestones = milestoneRepository
                .findByActivityIdAndActiveTrueOrderByPlannedDateAscCreatedAtAsc(activityId).stream()
                .map(this::toMilestoneItem).toList();
        BigDecimal completed = sumValidated(progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(activityId));
        return new ActivityTimelineView(activity.getId(), activity.getName(), activity.getStatus(),
                activity.getStartDate(), activity.getEndDate(), activity.getActualStartDate(), activity.getActualEndDate(),
                daysLate(activity), isOverdue(activity), isBlocked(activity), blockedReason(activity),
                computeRate(activity.getQuantity(), completed), milestones, progress);
    }

    @Transactional(readOnly = true)
    public List<ExecutionSummaryView.ActivityExecutionView> overdue(AuthenticatedUser actor, UUID projectId) {
        List<ProjectActivity> activities;
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
            activities = activityRepository.findByProjectId(projectId);
        } else {
            activities = activitiesAccessibleTo(actor.userId());
        }
        List<ExecutionSummaryView.ActivityExecutionView> out = new ArrayList<>();
        for (ProjectActivity a : activities) {
            if (!isOverdue(a)) continue;
            out.add(toActivityExecution(a));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public VarianceView variance(AuthenticatedUser actor, UUID projectId) {
        ExecutionSummaryView summary = projectExecution(actor, projectId);
        List<VarianceView.VarianceItem> items = new ArrayList<>();
        long late = 0;
        long blocked = 0;
        long notAchieved = 0;
        for (ExecutionSummaryView.ActivityExecutionView view : summary.activities()) {
            ProjectActivity activity = activityRepository.findById(view.activityId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
            List<CorrectiveAction> actions = correctiveActionRepository.findByActivityId(activity.getId());
            List<UUID> actionIds = actions.stream().map(CorrectiveAction::getId).toList();
            List<String> causes = actions.stream()
                    .map(action -> trimToNull(action.getCause()) != null ? action.getCause() : action.getReason())
                    .filter(cause -> cause != null && !cause.isBlank()).distinct().toList();
            boolean itemNotAchieved = isNotAchieved(view);
            if (view.overdue()) late++;
            if (view.blocked()) blocked++;
            if (itemNotAchieved) notAchieved++;
            BigDecimal gap = view.plannedQuantity() == null ? null : view.plannedQuantity().subtract(view.completedQuantity());
            items.add(new VarianceView.VarianceItem(view.activityId(), view.name(), view.status(), view.responsibleId(),
                    view.zoneId(), view.plannedStartDate(), view.plannedEndDate(), view.actualStartDate(),
                    view.actualEndDate(), view.plannedQuantity(), view.completedQuantity(), view.unit(),
                    view.executionRate(), gap, view.daysLate(), view.overdue(), view.blocked(), view.blockedReason(),
                    itemNotAchieved, actionIds, causes));
        }
        return new VarianceView(projectId, summary.totalActivities(), late, blocked, notAchieved,
                summary.projectExecutionRate(), items);
    }

    // ------------------------------------------------------------------
    // Corrective actions
    // ------------------------------------------------------------------

    @Transactional
    public CorrectiveActionView createCorrectiveAction(AuthenticatedUser actor, CreateCorrectiveActionRequest req, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), req.projectId());
        ProjectRef project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        CorrectiveAction ca = new CorrectiveAction(project, requireNonBlank(req.reason(), "reason"),
                requireNonBlank(req.actionDescription(), "actionDescription"));
        ca.setCause(trimToNull(req.cause()));
        if (req.activityId() != null) ca.setActivity(requireActivityInProject(req.activityId(), project.getId()));
        ca.setRiskId(validateRisk(req.riskId(), project));
        ca.setRecommendationId(validateRecommendation(req.recommendationId(), project));
        if (req.ownerId() != null) ca.setOwner(requireUserInProject(req.ownerId(), project));
        period.requireDate(project.getId(), req.dueDate(), "dueDate", "L'échéance de l'action corrective");
        ca.setDueDate(req.dueDate());
        ca.setPriority(parsePriority(req.priority()));
        evidenceGuard.requireUsable(req.evidenceDocumentIds(), project);
        ca.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        ca.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        correctiveActionRepository.save(ca);
        recordUpdate(ca, "CREATED", "Action corrective créée", 0, CorrectiveActionStatus.OPEN,
                req.evidenceDocumentIds(), actor);
        audit(actor, "CORRECTIVE_ACTION_CREATED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional(readOnly = true)
    public Page<CorrectiveActionView> listCorrectiveActions(AuthenticatedUser actor, UUID projectId, String status,
            UUID ownerId, UUID activityId, UUID riskId, UUID recommendationId, LocalDate dueBefore, Pageable pageable) {
        Set<UUID> accessible = accessibleProjectIds(actor.userId());
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
            if (!accessible.contains(projectId)) accessible = Set.of(projectId);
        }
        if (accessible.isEmpty()) return Page.empty(pageable);
        Set<UUID> scope = accessible;
        Specification<CorrectiveAction> spec = (root, q, cb) -> root.get("project").get("id").in(scope);
        if (projectId != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("project").get("id"), projectId));
        if (status != null && !status.isBlank()) {
            CorrectiveActionStatus st = parseCaStatus(status);
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), st));
        }
        if (ownerId != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("owner").get("id"), ownerId));
        if (activityId != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("activity").get("id"), activityId));
        if (riskId != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("riskId"), riskId));
        if (recommendationId != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("recommendationId"), recommendationId));
        if (dueBefore != null) spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("dueDate"), dueBefore));
        return correctiveActionRepository.findAll(spec, pageable).map(this::toCaView);
    }

    @Transactional(readOnly = true)
    public CorrectiveActionView getCorrectiveAction(AuthenticatedUser actor, UUID id) {
        return toCaView(requireCa(actor, id));
    }

    @Transactional
    public CorrectiveActionView updateCorrectiveAction(AuthenticatedUser actor, UUID id, UpdateCorrectiveActionRequest req, String ip, String ua) {
        CorrectiveAction ca = requireCa(actor, id);
        requireNotTerminal(ca);
        if (req.reason() != null) ca.setReason(requireNonBlank(req.reason(), "reason"));
        if (req.cause() != null) ca.setCause(trimToNull(req.cause()));
        if (req.actionDescription() != null) ca.setActionDescription(requireNonBlank(req.actionDescription(), "actionDescription"));
        if (req.ownerId() != null) ca.setOwner(requireUserInProject(req.ownerId(), ca.getProject()));
        if (req.dueDate() != null) {
            period.requireDate(ca.getProject().getId(), req.dueDate(), "dueDate", "L'échéance de l'action corrective");
            ca.setDueDate(req.dueDate());
        }
        if (req.priority() != null) ca.setPriority(parsePriority(req.priority()));
        if (req.riskId() != null) ca.setRiskId(validateRisk(req.riskId(), ca.getProject()));
        if (req.recommendationId() != null) ca.setRecommendationId(validateRecommendation(req.recommendationId(), ca.getProject()));
        evidenceGuard.requireUsable(req.evidenceDocumentIds(), ca.getProject());
        if (req.evidenceDocumentIds() != null) ca.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        if (req.status() != null) applyStatusTransition(ca, parseCaStatus(req.status()));
        correctiveActionRepository.save(ca);
        recordUpdate(ca, "UPDATED", "Action corrective mise à jour", ca.getProgressPercent(), ca.getStatus(),
                req.evidenceDocumentIds(), actor);
        audit(actor, "CORRECTIVE_ACTION_UPDATED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional
    public CorrectiveActionView assignCorrectiveAction(AuthenticatedUser actor, UUID id, AssignCorrectiveActionRequest req, String ip, String ua) {
        CorrectiveAction ca = requireCa(actor, id);
        requireNotTerminal(ca);
        ca.setOwner(requireUserInProject(req.ownerId(), ca.getProject()));
        correctiveActionRepository.save(ca);
        recordUpdate(ca, "ASSIGNED", "Action corrective affectée", ca.getProgressPercent(), ca.getStatus(), null, actor);
        audit(actor, "CORRECTIVE_ACTION_ASSIGNED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional
    public CorrectiveActionView updateCorrectiveActionProgress(AuthenticatedUser actor, UUID id, CorrectiveActionProgressRequest req, String ip, String ua) {
        CorrectiveAction ca = requireCa(actor, id);
        requireNotTerminal(ca);
        requireOwnerOrManager(actor, ca);
        if (req.progressPercent() != null) {
            if (req.progressPercent() < 0 || req.progressPercent() > 100)
                throw new ValidationException("progressPercent", "doit être entre 0 et 100");
            ca.setProgressPercent(req.progressPercent());
        }
        evidenceGuard.requireUsable(req.evidenceDocumentIds(), ca.getProject());
        if (req.evidenceDocumentIds() != null) ca.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        if (req.status() != null) {
            CorrectiveActionStatus target = parseCaStatus(req.status());
            if (target == CorrectiveActionStatus.DONE || target == CorrectiveActionStatus.CANCELLED)
                throw new ConflictException("Utiliser les endpoints de clôture ou d'annulation.");
            applyStatusTransition(ca, target);
        }
        correctiveActionRepository.save(ca);
        recordUpdate(ca, "PROGRESS", trimToNull(req.progressComment()), ca.getProgressPercent(), ca.getStatus(),
                req.evidenceDocumentIds(), actor);
        audit(actor, "CORRECTIVE_ACTION_PROGRESS_UPDATED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional
    public CorrectiveActionView verifyCorrectiveAction(AuthenticatedUser actor, UUID id, CloseCorrectiveActionRequest req, String ip, String ua) {
        CorrectiveAction ca = requireCa(actor, id);
        requireNotTerminal(ca);
        ca.setVerifiedBy(userRepository.findById(actor.userId()).orElse(null));
        ca.setVerifiedAt(Instant.now());
        ca.setVerificationComment(req == null ? null : trimToNull(req.verificationComment()));
        if (ca.getStatus() == CorrectiveActionStatus.OPEN) ca.setStatus(CorrectiveActionStatus.IN_PROGRESS);
        correctiveActionRepository.save(ca);
        recordUpdate(ca, "VERIFIED", ca.getVerificationComment(), ca.getProgressPercent(), ca.getStatus(),
                req == null ? null : req.evidenceDocumentIds(), actor);
        audit(actor, "CORRECTIVE_ACTION_VERIFIED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional
    public CorrectiveActionView closeCorrectiveAction(AuthenticatedUser actor, UUID id, CloseCorrectiveActionRequest req, String ip, String ua) {
        CorrectiveAction ca = requireCa(actor, id);
        requireNotTerminal(ca);
        if (ca.getVerifiedAt() == null) {
            ca.setVerifiedBy(userRepository.findById(actor.userId()).orElse(null));
            ca.setVerifiedAt(Instant.now());
            ca.setVerificationComment(req == null ? null : trimToNull(req.verificationComment()));
        }
        ca.setStatus(CorrectiveActionStatus.DONE);
        ca.setProgressPercent(100);
        ca.setClosedBy(userRepository.findById(actor.userId()).orElse(null));
        ca.setClosedAt(Instant.now());
        ca.setCloseComment(req == null ? null : trimToNull(req.comment()));
        ca.setCloseEvidence(req == null ? null : toJson(req.evidenceDocumentIds()));
        correctiveActionRepository.save(ca);
        recordUpdate(ca, "CLOSED", ca.getCloseComment(), 100, CorrectiveActionStatus.DONE,
                req == null ? null : req.evidenceDocumentIds(), actor);
        audit(actor, "CORRECTIVE_ACTION_CLOSED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional
    public CorrectiveActionView cancelCorrectiveAction(AuthenticatedUser actor, UUID id, CloseCorrectiveActionRequest req, String ip, String ua) {
        CorrectiveAction ca = requireCa(actor, id);
        requireNotTerminal(ca);
        String comment = req == null ? null : trimToNull(req.comment());
        if (comment == null) throw new ValidationException("comment", "motif d'annulation requis");
        ca.setStatus(CorrectiveActionStatus.CANCELLED);
        ca.setClosedBy(userRepository.findById(actor.userId()).orElse(null));
        ca.setClosedAt(Instant.now());
        ca.setCloseComment(comment);
        correctiveActionRepository.save(ca);
        recordUpdate(ca, "CANCELLED", comment, ca.getProgressPercent(), CorrectiveActionStatus.CANCELLED, null, actor);
        audit(actor, "CORRECTIVE_ACTION_CANCELLED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional(readOnly = true)
    public List<CorrectiveActionUpdateView> correctiveActionUpdates(AuthenticatedUser actor, UUID id) {
        requireCa(actor, id);
        return correctiveActionUpdateRepository.findByCorrectiveActionIdOrderByCreatedAtAsc(id).stream()
                .map(u -> new CorrectiveActionUpdateView(u.getId(), u.getUpdateType(), u.getProgressComment(),
                        u.getProgressPercent(), u.getStatus() == null ? null : u.getStatus().name(),
                        fromJson(u.getEvidenceDocumentIds()), u.getCreatedBy() == null ? null : u.getCreatedBy().getId(),
                        u.getCreatedAt()))
                .toList();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private ProjectActivity requireActivity(AuthenticatedUser actor, UUID activityId) {
        ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), a.getProject().getId());
        return a;
    }

    private ProjectActivity requireActivityInProject(UUID activityId, UUID projectId) {
        ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException("Activité introuvable."));
        if (!a.getProject().getId().equals(projectId)) throw new ValidationException("activityId", "n'appartient pas au projet");
        return a;
    }

    private ActivityProgress requireProgress(AuthenticatedUser actor, UUID progressId) {
        ActivityProgress p = progressRepository.findById(progressId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), p.getProject().getId());
        return p;
    }

    private CorrectiveAction requireCa(AuthenticatedUser actor, UUID id) {
        CorrectiveAction ca = correctiveActionRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), ca.getProject().getId());
        return ca;
    }

    private User requireUserInProject(UUID userId, ProjectRef project) {
        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Responsable introuvable."));
        if (user.getOrganization() == null || project.getOrganization() == null
                || !user.getOrganization().getId().equals(project.getOrganization().getId()))
            throw new ValidationException("ownerId", "utilisateur hors organisation du projet");
        return user;
    }

    private UUID validateRisk(UUID riskId, ProjectRef project) {
        if (riskId == null) return null;
        Risk risk = riskRepository.findById(riskId).orElseThrow(() -> new ValidationException("riskId", "risque introuvable"));
        if (!risk.getProject().getId().equals(project.getId())) throw new ValidationException("riskId", "risque hors projet");
        return riskId;
    }

    private UUID validateRecommendation(UUID recommendationId, ProjectRef project) {
        if (recommendationId == null) return null;
        Recommendation recommendation = recommendationRepository.findById(recommendationId)
                .orElseThrow(() -> new ValidationException("recommendationId", "recommandation introuvable"));
        if (recommendation.getEvaluation() == null || recommendation.getEvaluation().getProject() == null
                || !recommendation.getEvaluation().getProject().getId().equals(project.getId()))
            throw new ValidationException("recommendationId", "recommandation hors projet");
        return recommendationId;
    }

    private void requireOwnerOrManager(AuthenticatedUser actor, CorrectiveAction ca) {
        boolean manager = permissionEvaluator.hasPermission(actor.userId(), "corrective_action:update")
                || permissionEvaluator.hasPermission(actor.userId(), "corrective_action:close");
        boolean owner = ca.getOwner() != null && ca.getOwner().getId().equals(actor.userId());
        boolean creator = ca.getCreatedBy() != null && ca.getCreatedBy().getId().equals(actor.userId());
        if (!manager && !owner && !creator)
            throw new ApiException(ErrorCode.ACCESS_DENIED, "Action corrective non affectée à cet utilisateur.");
    }

    private void requireNotTerminal(ProjectActivity activity) {
        if (TERMINAL_ACTIVITY_STATUSES.contains(activity.getStatus()))
            throw new ConflictException("Activité clôturée ou annulée.");
    }

    private void requireNotTerminal(CorrectiveAction ca) {
        if (ca.getStatus() == CorrectiveActionStatus.DONE || ca.getStatus() == CorrectiveActionStatus.CANCELLED)
            throw new ConflictException("Action corrective clôturée.");
    }

    private void applyStatusTransition(CorrectiveAction ca, CorrectiveActionStatus target) {
        CorrectiveActionStatus current = ca.getStatus();
        if (target == current) return;
        if (target == CorrectiveActionStatus.IN_PROGRESS && current == CorrectiveActionStatus.OPEN) {
            ca.setStatus(target);
            return;
        }
        if (target == CorrectiveActionStatus.DONE)
            throw new ConflictException("La clôture doit passer par l'endpoint dédié.");
        if (target == CorrectiveActionStatus.CANCELLED)
            throw new ConflictException("L'annulation doit passer par l'endpoint dédié.");
        throw new ConflictException("Transition de statut interdite : " + current + " -> " + target);
    }

    private void recordUpdate(CorrectiveAction ca, String type, String comment, Integer percent,
            CorrectiveActionStatus status, List<UUID> evidence, AuthenticatedUser actor) {
        CorrectiveActionUpdate update = new CorrectiveActionUpdate(ca);
        update.setUpdateType(type);
        update.setProgressComment(comment);
        update.setProgressPercent(percent);
        update.setStatus(status);
        evidenceGuard.requireUsable(evidence, ca.getProject());
        update.setEvidenceDocumentIds(toJson(evidence));
        update.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        correctiveActionUpdateRepository.save(update);
    }

    private List<ProjectActivity> activitiesAccessibleTo(UUID userId) {
        Set<UUID> projectIds = accessibleProjectIds(userId);
        if (projectIds.isEmpty()) return List.of();
        List<ProjectActivity> out = new ArrayList<>();
        for (UUID pid : projectIds) out.addAll(activityRepository.findByProjectId(pid));
        return out;
    }

    private Set<UUID> accessibleProjectIds(UUID userId) {
        if (userId == null) return Set.of();
        List<UserRoleAssignment> assignments = assignmentRepository.findByUserId(userId);
        Set<UUID> projectIds = new HashSet<>();
        Set<UUID> orgIds = new HashSet<>();
        for (UserRoleAssignment a : assignments) {
            if (a.getProject() != null) projectIds.add(a.getProject().getId());
            else if (a.getOrganization() != null) orgIds.add(a.getOrganization().getId());
        }
        for (UUID orgId : orgIds) {
            for (ProjectRef p : projectRepository.findByOrganizationIdAndDeletedAtIsNull(orgId)) projectIds.add(p.getId());
        }
        return projectIds;
    }

    private ExecutionSummaryView.ActivityExecutionView toActivityExecution(ProjectActivity a) {
        List<ActivityProgress> progresses = progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(a.getId());
        BigDecimal completed = sumValidated(progresses);
        BigDecimal planned = a.getQuantity();
        BigDecimal rate = computeRate(planned, completed);
        boolean overdue = isOverdue(a);
        boolean consistent = !"ACHEVEE".equals(a.getStatus()) || planned == null || completed.compareTo(planned) >= 0;
        ProjectComponent component = a.getSubcomponent().getComponent();
        long openActions = correctiveActionRepository.findByActivityId(a.getId()).stream()
                .filter(ca -> ca.getStatus() == CorrectiveActionStatus.OPEN || ca.getStatus() == CorrectiveActionStatus.IN_PROGRESS)
                .count();
        BigDecimal remaining = planned == null ? null : planned.subtract(completed).max(BigDecimal.ZERO);
        return new ExecutionSummaryView.ActivityExecutionView(a.getId(), a.getProject().getId(), component.getId(),
                a.getSubcomponent().getId(), a.getName(), a.getStatus(),
                a.getResponsible() == null ? null : a.getResponsible().getId(),
                a.getZone() == null ? null : a.getZone().getId(), a.getStartDate(), a.getEndDate(),
                a.getActualStartDate(), a.getActualEndDate(), planned, completed, a.getUnit(), rate, remaining,
                overdue, daysLate(a), isBlocked(a), blockedReason(a), consistent, openActions,
                fromJson(a.getEvidenceDocumentIds()));
    }

    private BigDecimal sumValidated(List<ActivityProgress> progresses) {
        return ProgressTotals.validatedQuantity(progresses);
    }

    private BigDecimal computeRate(BigDecimal planned, BigDecimal completed) {
        if (planned == null || planned.compareTo(BigDecimal.ZERO) <= 0) return null;
        return completed.multiply(BigDecimal.valueOf(100)).divide(planned, 2, RoundingMode.HALF_UP);
    }

    private boolean isOverdue(ProjectActivity a) {
        if (a.getEndDate() == null) return false;
        if (TERMINAL_ACTIVITY_STATUSES.contains(a.getStatus())) return false;
        return a.getEndDate().isBefore(LocalDate.now());
    }

    private long daysLate(ProjectActivity a) {
        if (a.getEndDate() == null) return 0;
        if (a.getActualEndDate() != null) {
            return a.getActualEndDate().isAfter(a.getEndDate())
                    ? ChronoUnit.DAYS.between(a.getEndDate(), a.getActualEndDate()) : 0;
        }
        if (!isOverdue(a)) return 0;
        return ChronoUnit.DAYS.between(a.getEndDate(), LocalDate.now());
    }

    private boolean isBlocked(ProjectActivity a) {
        if (a.isBlocked()) return true;
        if (isOverdue(a)) {
            BigDecimal completed = sumValidated(progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(a.getId()));
            BigDecimal rate = computeRate(a.getQuantity(), completed);
            return rate == null || rate.compareTo(BigDecimal.valueOf(100)) < 0;
        }
        return false;
    }

    private String blockedReason(ProjectActivity a) {
        if (a.getBlockedReason() != null && !a.getBlockedReason().isBlank()) return a.getBlockedReason();
        return isBlocked(a) ? "Retard de réalisation" : null;
    }

    private boolean isNotAchieved(ExecutionSummaryView.ActivityExecutionView view) {
        if (view.plannedQuantity() == null || view.plannedQuantity().compareTo(BigDecimal.ZERO) <= 0) return false;
        boolean behind = view.completedQuantity().compareTo(view.plannedQuantity()) < 0;
        if (!behind) return false;
        return "ACHEVEE".equals(view.status()) || (view.plannedEndDate() != null && view.plannedEndDate().isBefore(LocalDate.now()));
    }

    private void touchActivityStatus(ProjectActivity a) {
        if ("ANNULEE".equals(a.getStatus())) return;
        BigDecimal completed = sumValidated(progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(a.getId()));
        BigDecimal planned = a.getQuantity();
        if (planned != null && planned.compareTo(BigDecimal.ZERO) > 0 && completed.compareTo(planned) >= 0) {
            a.setStatus("ACHEVEE");
            if (a.getCompletedAt() == null) a.setCompletedAt(Instant.now());
            if (a.getActualEndDate() == null) a.setActualEndDate(latestReportedAt(a.getId()));
            return;
        }
        if ("ACHEVEE".equals(a.getStatus())) {
            a.setStatus("EN_COURS");
            a.setCompletedAt(null);
            a.setActualEndDate(null);
        }
        if (isOverdue(a)) { a.setStatus("EN_RETARD"); return; }
        if (completed.compareTo(BigDecimal.ZERO) > 0) a.setStatus("EN_COURS");
        else if ("PLANIFIEE".equals(a.getStatus())) a.setStatus("AFFECTEE");
    }

    private LocalDate latestReportedAt(UUID activityId) {
        List<ActivityProgress> progresses = progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(activityId);
        return ProgressTotals.activeValidated(progresses).stream()
                .map(ActivityProgress::getReportedAt).filter(java.util.Objects::nonNull)
                .max(Comparator.naturalOrder()).orElse(LocalDate.now());
    }

    private ProgressView toProgressView(ActivityProgress p) {
        return new ProgressView(p.getId(), p.getProject().getId(), p.getActivity().getId(), p.getQuantityCompleted(),
                p.getUnit(), p.getReportedAt(), p.getComment(), p.getStatus().name(),
                p.getReportedBy() == null ? null : p.getReportedBy().getId(),
                p.getValidatedBy() == null ? null : p.getValidatedBy().getId(), p.getValidatedAt(),
                fromJson(p.getEvidenceDocumentIds()), p.getCorrectiveOf() == null ? null : p.getCorrectiveOf().getId(),
                p.getVersionNumber(), p.getCreatedAt(), p.getSubmittedAt(), p.getDecisionComment());
    }

    private ActivityTimelineView.MilestoneItem toMilestoneItem(ActivityMilestone m) {
        return new ActivityTimelineView.MilestoneItem(m.getId(), m.getTitle(), m.getPlannedDate(), m.getWeight(),
                m.getDeliverable(), m.getCompletedAt(), m.getCompletedComment(), fromJson(m.getEvidenceDocumentIds()),
                m.isActive());
    }

    private CorrectiveActionView toCaView(CorrectiveAction ca) {
        return new CorrectiveActionView(ca.getId(), ca.getProject().getId(),
                ca.getActivity() == null ? null : ca.getActivity().getId(), ca.getRiskId(), ca.getRecommendationId(),
                ca.getReason(), ca.getCause(), ca.getActionDescription(),
                ca.getOwner() == null ? null : ca.getOwner().getId(), ca.getDueDate(), ca.getPriority().name(),
                ca.getStatus().name(), ca.getProgressPercent(), fromJson(ca.getEvidenceDocumentIds()),
                ca.getCreatedBy() == null ? null : ca.getCreatedBy().getId(),
                ca.getVerifiedBy() == null ? null : ca.getVerifiedBy().getId(), ca.getVerifiedAt(),
                ca.getVerificationComment(), ca.getClosedBy() == null ? null : ca.getClosedBy().getId(),
                ca.getClosedAt(), ca.getCloseComment(), fromJson(ca.getCloseEvidence()), ca.getCreatedAt(), ca.getUpdatedAt());
    }

    private void audit(AuthenticatedUser actor, String action, String entityType, String entityId, String ip, String ua) {
        auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null,
                entityType, entityId, null, null, ip, ua);
    }

    private String toJson(List<UUID> ids) {
        if (ids == null) return null;
        try { return objectMapper.writeValueAsString(ids); }
        catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Erreur sérialisation JSON."); }
    }

    private List<UUID> fromJson(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<List<UUID>>() {}); }
        catch (Exception e) { return List.of(); }
    }

    private CorrectiveActionPriority parsePriority(String s) {
        if (s == null || s.isBlank()) return CorrectiveActionPriority.MEDIUM;
        try { return CorrectiveActionPriority.valueOf(s.trim().toUpperCase(Locale.ROOT)); }
        catch (Exception e) { throw new ValidationException("priority", "valeur invalide"); }
    }

    private CorrectiveActionStatus parseCaStatus(String s) {
        if (s == null || s.isBlank()) throw new ValidationException("status", "requis");
        try { return CorrectiveActionStatus.valueOf(s.trim().toUpperCase(Locale.ROOT)); }
        catch (Exception e) { throw new ValidationException("status", "valeur invalide"); }
    }

    /**
     * L'avancement s'additionne dans l'unité de l'activité : une autre unité (des « kg » pour une
     * activité comptée en « producteurs ») rendrait le cumul et le taux faux.
     */
    private String resolveUnit(String requested, ProjectActivity activity) {
        String unit = trimToNull(requested);
        String expected = trimToNull(activity.getUnit());
        if (unit != null && expected != null && !unit.equalsIgnoreCase(expected)) {
            throw new ValidationException("unit", "L'activité se mesure en « " + expected
                    + " » : déclarez l'avancement dans cette unité, pas en « " + unit + " ».");
        }
        return unit != null ? unit : expected;
    }

    private static String trimToNull(String v) { return v == null || v.isBlank() ? null : v.trim(); }

    private static String requireNonBlank(String v, String f) {
        if (v == null || v.isBlank()) throw new ValidationException(f, "ne peut pas être vide");
        return v.trim();
    }

    private static final class ComponentAccumulator {
        private final ProjectComponent component;
        private long count;
        private BigDecimal planned = BigDecimal.ZERO;
        private BigDecimal completed = BigDecimal.ZERO;
        private BigDecimal weightedRate = BigDecimal.ZERO;
        private BigDecimal weight = BigDecimal.ZERO;

        private ComponentAccumulator(ProjectComponent component) { this.component = component; }

        private void add(ExecutionSummaryView.ActivityExecutionView view) {
            count++;
            if (view.plannedQuantity() != null) planned = planned.add(view.plannedQuantity());
            completed = completed.add(view.completedQuantity());
            if (view.executionRate() != null) {
                weightedRate = weightedRate.add(view.executionRate());
                weight = weight.add(BigDecimal.ONE);
            }
        }

        private ExecutionSummaryView.ComponentExecutionView toView() {
            BigDecimal rate = weight.compareTo(BigDecimal.ZERO) == 0 ? null
                    : weightedRate.divide(weight, 2, RoundingMode.HALF_UP);
            return new ExecutionSummaryView.ComponentExecutionView(component.getId(), component.getCode(),
                    component.getName(), count, planned, completed, rate);
        }
    }
}
