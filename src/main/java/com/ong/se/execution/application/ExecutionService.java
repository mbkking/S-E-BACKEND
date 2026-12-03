// Service applicatif M5 : suivi execution, avancements, actions correctives.
package com.ong.se.execution.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.execution.api.dto.AssignCorrectiveActionRequest;
import com.ong.se.execution.api.dto.CloseCorrectiveActionRequest;
import com.ong.se.execution.api.dto.CorrectiveActionProgressRequest;
import com.ong.se.execution.api.dto.CorrectiveActionUpdateView;
import com.ong.se.execution.api.dto.CorrectiveActionView;
import com.ong.se.execution.api.dto.CreateCorrectiveActionRequest;
import com.ong.se.execution.api.dto.CreateProgressRequest;
import com.ong.se.execution.api.dto.ExecutionSummaryView;
import com.ong.se.execution.api.dto.ProgressView;
import com.ong.se.execution.api.dto.UpdateCorrectiveActionRequest;
import com.ong.se.execution.api.dto.UpdateProgressRequest;
import com.ong.se.execution.domain.ActivityProgress;
import com.ong.se.execution.domain.CorrectiveAction;
import com.ong.se.execution.domain.CorrectiveActionPriority;
import com.ong.se.execution.domain.CorrectiveActionStatus;
import com.ong.se.execution.domain.CorrectiveActionUpdate;
import com.ong.se.execution.domain.ProgressStatus;
import com.ong.se.execution.infrastructure.ActivityProgressRepository;
import com.ong.se.execution.infrastructure.CorrectiveActionRepository;
import com.ong.se.execution.infrastructure.CorrectiveActionUpdateRepository;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;

import tools.jackson.databind.ObjectMapper;

@Service
public class ExecutionService {
    private static final String NOT_FOUND = "Ressource introuvable.";
    private final ActivityProgressRepository progressRepository;
    private final CorrectiveActionRepository correctiveActionRepository;
    private final CorrectiveActionUpdateRepository correctiveActionUpdateRepository;
    private final ProjectActivityRepository activityRepository;
    private final ProjectRefRepository projectRepository;
    private final UserRepository userRepository;
    private final UserRoleAssignmentRepository assignmentRepository;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public ExecutionService(ActivityProgressRepository progressRepository, CorrectiveActionRepository correctiveActionRepository, CorrectiveActionUpdateRepository correctiveActionUpdateRepository, ProjectActivityRepository activityRepository, ProjectRefRepository projectRepository, UserRepository userRepository, UserRoleAssignmentRepository assignmentRepository, ScopeGuard scopeGuard, AuditService auditService, ObjectMapper objectMapper) {
        this.progressRepository = progressRepository;
        this.correctiveActionRepository = correctiveActionRepository;
        this.correctiveActionUpdateRepository = correctiveActionUpdateRepository;
        this.activityRepository = activityRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.scopeGuard = scopeGuard;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public ExecutionSummaryView projectExecution(AuthenticatedUser actor, UUID projectId) {
        scopeGuard.requireProject(actor.userId(), projectId);
        projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        List<ProjectActivity> activities = activityRepository.findByProjectId(projectId);
        List<ExecutionSummaryView.ActivityExecutionView> views = new ArrayList<>();
        BigDecimal totalRate = BigDecimal.ZERO;
        int rateCount = 0;
        long overdue = 0;
        for (ProjectActivity a : activities) {
            List<ActivityProgress> progresses = progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(a.getId());
            BigDecimal completed = sumCompleted(progresses);
            BigDecimal planned = a.getQuantity();
            BigDecimal rate = computeRate(planned, completed);
            boolean isOverdue = isOverdue(a);
            if (isOverdue) overdue++;
            if (rate != null) { totalRate = totalRate.add(rate); rateCount++; }
            views.add(new ExecutionSummaryView.ActivityExecutionView(a.getId(), a.getName(), a.getStatus(), planned, completed, a.getUnit(), rate, isOverdue));
        }
        BigDecimal avg = rateCount == 0 ? null : totalRate.divide(BigDecimal.valueOf(rateCount), 2, RoundingMode.HALF_UP);
        return new ExecutionSummaryView(projectId, activities.size(), overdue, avg, views);
    }

    @Transactional(readOnly = true)
    public List<ProgressView> listProgress(AuthenticatedUser actor, UUID activityId) {
        ProjectActivity activity = requireActivity(actor, activityId);
        return progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(activity.getId()).stream().map(this::toProgressView).toList();
    }

    @Transactional
    public ProgressView createProgress(AuthenticatedUser actor, UUID activityId, CreateProgressRequest req, String ip, String ua) {
        ProjectActivity activity = requireActivity(actor, activityId);
        if (req.quantityCompleted() == null) throw new ValidationException("quantityCompleted", "requis");
        if (req.reportedAt() == null) throw new ValidationException("reportedAt", "requis");
        ActivityProgress p = new ActivityProgress(activity.getProject(), activity, req.reportedAt());
        p.setQuantityCompleted(req.quantityCompleted());
        p.setUnit(req.unit() != null ? req.unit().trim() : activity.getUnit());
        p.setComment(trimToNull(req.comment()));
        p.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        p.setReportedBy(userRepository.findById(actor.userId()).orElse(null));
        p.setStatus(ProgressStatus.DRAFT);
        progressRepository.save(p);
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
        if (req.quantityCompleted() != null) p.setQuantityCompleted(req.quantityCompleted());
        if (req.unit() != null) p.setUnit(trimToNull(req.unit()));
        if (req.reportedAt() != null) p.setReportedAt(req.reportedAt());
        if (req.comment() != null) p.setComment(trimToNull(req.comment()));
        if (req.evidenceDocumentIds() != null) p.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        progressRepository.save(p);
        audit(actor, "ACTIVITY_PROGRESS_UPDATED", "ACTIVITY_PROGRESS", p.getId().toString(), ip, ua);
        return toProgressView(p);
    }

    @Transactional
    public ProgressView submitProgress(AuthenticatedUser actor, UUID progressId, String ip, String ua) {
        ActivityProgress p = requireProgress(actor, progressId);
        if (p.getStatus() != ProgressStatus.DRAFT && p.getStatus() != ProgressStatus.REJECTED) throw new ConflictException("Statut incompatible pour soumission.");
        p.setStatus(ProgressStatus.SUBMITTED);
        progressRepository.save(p);
        audit(actor, "ACTIVITY_PROGRESS_SUBMITTED", "ACTIVITY_PROGRESS", p.getId().toString(), ip, ua);
        return toProgressView(p);
    }

    @Transactional
    public ProgressView validateProgress(AuthenticatedUser actor, UUID progressId, String ip, String ua) {
        ActivityProgress p = requireProgress(actor, progressId);
        if (p.getStatus() != ProgressStatus.SUBMITTED && p.getStatus() != ProgressStatus.DRAFT) throw new ConflictException("Seul un avancement brouillon ou soumis peut être validé.");
        p.setStatus(ProgressStatus.VALIDATED);
        p.setValidatedBy(userRepository.findById(actor.userId()).orElse(null));
        p.setValidatedAt(Instant.now());
        progressRepository.save(p);
        touchActivityStatus(p.getActivity());
        activityRepository.save(p.getActivity());
        audit(actor, "ACTIVITY_PROGRESS_VALIDATED", "ACTIVITY_PROGRESS", p.getId().toString(), ip, ua);
        return toProgressView(p);
    }

    @Transactional
    public ProgressView createCorrectiveProgress(AuthenticatedUser actor, UUID progressId, CreateProgressRequest req, String ip, String ua) {
        ActivityProgress source = requireProgress(actor, progressId);
        if (source.getStatus() != ProgressStatus.VALIDATED && source.getStatus() != ProgressStatus.REJECTED)
            throw new ConflictException("Une version corrective nécessite un avancement validé ou rejeté.");
        if (req.quantityCompleted() == null) throw new ValidationException("quantityCompleted", "requis");
        if (req.reportedAt() == null) throw new ValidationException("reportedAt", "requis");
        ProjectActivity activity = source.getActivity();
        ActivityProgress p = new ActivityProgress(activity.getProject(), activity, req.reportedAt());
        p.setQuantityCompleted(req.quantityCompleted());
        p.setUnit(req.unit() != null ? req.unit().trim() : activity.getUnit());
        p.setComment(trimToNull(req.comment()));
        p.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        p.setReportedBy(userRepository.findById(actor.userId()).orElse(null));
        p.setStatus(ProgressStatus.DRAFT);
        p.setCorrectiveOf(source);
        p.setVersionNumber(source.getVersionNumber() + 1);
        progressRepository.save(p);
        touchActivityStatus(activity);
        activityRepository.save(activity);
        audit(actor, "ACTIVITY_PROGRESS_CORRECTIVE_CREATED", "ACTIVITY_PROGRESS", p.getId().toString(), ip, ua);
        return toProgressView(p);
    }

    @Transactional(readOnly = true)
    public List<ProgressView> timeline(AuthenticatedUser actor, UUID activityId) {
        requireActivity(actor, activityId);
        return progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(activityId).stream().map(this::toProgressView).toList();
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
            List<ActivityProgress> progresses = progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(a.getId());
            BigDecimal completed = sumCompleted(progresses);
            out.add(new ExecutionSummaryView.ActivityExecutionView(a.getId(), a.getName(), a.getStatus(), a.getQuantity(), completed, a.getUnit(), computeRate(a.getQuantity(), completed), true));
        }
        return out;
    }

    private List<ProjectActivity> activitiesAccessibleTo(UUID userId) {
        if (userId == null) return List.of();
        List<UserRoleAssignment> assignments = assignmentRepository.findByUserId(userId);
        java.util.Set<UUID> projectIds = new java.util.HashSet<>();
        java.util.Set<UUID> orgIds = new java.util.HashSet<>();
        for (UserRoleAssignment a : assignments) {
            if (a.getProject() != null) projectIds.add(a.getProject().getId());
            else if (a.getOrganization() != null) orgIds.add(a.getOrganization().getId());
        }
        for (UUID orgId : orgIds) {
            for (ProjectRef p : projectRepository.findByOrganizationId(orgId)) projectIds.add(p.getId());
        }
        if (projectIds.isEmpty()) return List.of();
        List<ProjectActivity> out = new ArrayList<>();
        for (UUID pid : projectIds) out.addAll(activityRepository.findByProjectId(pid));
        return out;
    }

    @Transactional(readOnly = true)
    public List<ExecutionSummaryView.ActivityExecutionView> variance(AuthenticatedUser actor, UUID projectId) {
        ExecutionSummaryView summary = projectExecution(actor, projectId);
        return summary.activities();
    }

    // Corrective actions
    @Transactional
    public CorrectiveActionView createCorrectiveAction(AuthenticatedUser actor, CreateCorrectiveActionRequest req, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), req.projectId());
        ProjectRef project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        CorrectiveAction ca = new CorrectiveAction(project, req.reason().trim(), req.actionDescription().trim());
        if (req.activityId() != null) ca.setActivity(requireActivityInProject(req.activityId(), project.getId()));
        ca.setRiskId(req.riskId());
        if (req.ownerId() != null) ca.setOwner(userRepository.findById(req.ownerId()).orElseThrow(() -> new NotFoundException("Responsable introuvable.")));
        ca.setDueDate(req.dueDate());
        ca.setPriority(parsePriority(req.priority()));
        ca.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        correctiveActionRepository.save(ca);
        audit(actor, "CORRECTIVE_ACTION_CREATED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional(readOnly = true)
    public Page<CorrectiveActionView> listCorrectiveActions(AuthenticatedUser actor, UUID projectId, String status, UUID ownerId, LocalDate dueBefore, Pageable pageable) {
        if (projectId != null) scopeGuard.requireProject(actor.userId(), projectId);
        Specification<CorrectiveAction> spec = (root, q, cb) -> cb.conjunction();
        if (projectId != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("project").get("id"), projectId));
        if (status != null && !status.isBlank()) spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), parseCaStatus(status)));
        if (ownerId != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("owner").get("id"), ownerId));
        if (dueBefore != null) spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("dueDate"), dueBefore));
        return correctiveActionRepository.findAll(spec, pageable).map(this::toCaView);
    }

    @Transactional(readOnly = true)
    public CorrectiveActionView getCorrectiveAction(AuthenticatedUser actor, UUID id) { return toCaView(requireCa(actor, id)); }

    @Transactional
    public CorrectiveActionView updateCorrectiveAction(AuthenticatedUser actor, UUID id, UpdateCorrectiveActionRequest req, String ip, String ua) {
        CorrectiveAction ca = requireCa(actor, id);
        if (ca.getStatus() == CorrectiveActionStatus.DONE || ca.getStatus() == CorrectiveActionStatus.CANCELLED) throw new ConflictException("Action corrective clôturée.");
        if (req.reason() != null) ca.setReason(requireNonBlank(req.reason(), "reason"));
        if (req.actionDescription() != null) ca.setActionDescription(requireNonBlank(req.actionDescription(), "actionDescription"));
        if (req.ownerId() != null) ca.setOwner(userRepository.findById(req.ownerId()).orElseThrow(() -> new NotFoundException("Responsable introuvable.")));
        if (req.dueDate() != null) ca.setDueDate(req.dueDate());
        if (req.priority() != null) ca.setPriority(parsePriority(req.priority()));
        if (req.status() != null) ca.setStatus(parseCaStatus(req.status()));
        correctiveActionRepository.save(ca);
        audit(actor, "CORRECTIVE_ACTION_UPDATED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional
    public CorrectiveActionView assignCorrectiveAction(AuthenticatedUser actor, UUID id, AssignCorrectiveActionRequest req, String ip, String ua) {
        CorrectiveAction ca = requireCa(actor, id);
        ca.setOwner(userRepository.findById(req.ownerId()).orElseThrow(() -> new NotFoundException("Responsable introuvable.")));
        correctiveActionRepository.save(ca);
        audit(actor, "CORRECTIVE_ACTION_ASSIGNED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional
    public CorrectiveActionView updateCorrectiveActionProgress(AuthenticatedUser actor, UUID id, CorrectiveActionProgressRequest req, String ip, String ua) {
        CorrectiveAction ca = requireCa(actor, id);
        if (ca.getStatus() == CorrectiveActionStatus.DONE || ca.getStatus() == CorrectiveActionStatus.CANCELLED) throw new ConflictException("Action corrective clôturée.");
        CorrectiveActionUpdate up = new CorrectiveActionUpdate(ca);
        up.setProgressComment(trimToNull(req.progressComment()));
        up.setProgressPercent(req.progressPercent());
        if (req.status() != null) { CorrectiveActionStatus st = parseCaStatus(req.status()); up.setStatus(st); ca.setStatus(st); }
        up.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        correctiveActionUpdateRepository.save(up);
        correctiveActionRepository.save(ca);
        audit(actor, "CORRECTIVE_ACTION_PROGRESS_UPDATED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional
    public CorrectiveActionView closeCorrectiveAction(AuthenticatedUser actor, UUID id, CloseCorrectiveActionRequest req, String ip, String ua) {
        CorrectiveAction ca = requireCa(actor, id);
        if (ca.getStatus() == CorrectiveActionStatus.DONE) throw new ConflictException("Action corrective déjà clôturée.");
        ca.setStatus(CorrectiveActionStatus.DONE);
        ca.setClosedAt(Instant.now());
        ca.setCloseComment(req == null ? null : trimToNull(req.comment()));
        ca.setCloseEvidence(req == null ? null : toJson(req.evidenceDocumentIds()));
        correctiveActionRepository.save(ca);
        audit(actor, "CORRECTIVE_ACTION_CLOSED", "CORRECTIVE_ACTION", ca.getId().toString(), ip, ua);
        return toCaView(ca);
    }

    @Transactional(readOnly = true)
    public List<CorrectiveActionUpdateView> correctiveActionUpdates(AuthenticatedUser actor, UUID id) {
        requireCa(actor, id);
        return correctiveActionUpdateRepository.findByCorrectiveActionIdOrderByCreatedAtAsc(id).stream()
                .map(u -> new CorrectiveActionUpdateView(u.getId(), u.getProgressComment(), u.getProgressPercent(), u.getStatus() == null ? null : u.getStatus().name(), u.getCreatedBy() == null ? null : u.getCreatedBy().getId(), u.getCreatedAt()))
                .toList();
    }

    // helpers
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
    private BigDecimal sumCompleted(List<ActivityProgress> progresses) {
        BigDecimal sum = BigDecimal.ZERO;
        for (ActivityProgress p : progresses) if (p.getStatus() == ProgressStatus.VALIDATED && p.getQuantityCompleted() != null) sum = sum.add(p.getQuantityCompleted());
        return sum;
    }
    private BigDecimal computeRate(BigDecimal planned, BigDecimal completed) {
        if (planned == null || planned.compareTo(BigDecimal.ZERO) <= 0) return null;
        return completed.multiply(BigDecimal.valueOf(100)).divide(planned, 2, RoundingMode.HALF_UP);
    }
    private boolean isOverdue(ProjectActivity a) {
        if (a.getEndDate() == null) return false;
        if ("ACHEVEE".equals(a.getStatus()) || "ANNULEE".equals(a.getStatus())) return false;
        return a.getEndDate().isBefore(LocalDate.now());
    }
    private void touchActivityStatus(ProjectActivity a) {
        if ("ACHEVEE".equals(a.getStatus()) || "ANNULEE".equals(a.getStatus())) return;
        if (isOverdue(a)) { a.setStatus("EN_RETARD"); return; }
        BigDecimal completed = sumCompleted(progressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(a.getId()));
        if (completed.compareTo(BigDecimal.ZERO) > 0) a.setStatus("EN_COURS");
        else if ("PLANIFIEE".equals(a.getStatus())) a.setStatus("AFFECTEE");
    }
    private ProgressView toProgressView(ActivityProgress p) {
        return new ProgressView(p.getId(), p.getProject().getId(), p.getActivity().getId(), p.getQuantityCompleted(), p.getUnit(), p.getReportedAt(), p.getComment(), p.getStatus().name(), p.getReportedBy() == null ? null : p.getReportedBy().getId(), p.getValidatedBy() == null ? null : p.getValidatedBy().getId(), p.getValidatedAt(), fromJson(p.getEvidenceDocumentIds()), p.getCorrectiveOf() == null ? null : p.getCorrectiveOf().getId(), p.getVersionNumber(), p.getCreatedAt());
    }
    private CorrectiveActionView toCaView(CorrectiveAction ca) {
        return new CorrectiveActionView(ca.getId(), ca.getProject().getId(), ca.getActivity() == null ? null : ca.getActivity().getId(), ca.getRiskId(), ca.getReason(), ca.getActionDescription(), ca.getOwner() == null ? null : ca.getOwner().getId(), ca.getDueDate(), ca.getPriority().name(), ca.getStatus().name(), ca.getCreatedBy() == null ? null : ca.getCreatedBy().getId(), ca.getClosedAt(), ca.getCloseComment(), fromJson(ca.getCloseEvidence()), ca.getCreatedAt(), ca.getUpdatedAt());
    }
    private void audit(AuthenticatedUser actor, String action, String entityType, String entityId, String ip, String ua) { auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null, entityType, entityId, null, null, ip, ua); }
    private String toJson(List<UUID> ids) { if (ids == null) return null; try { return objectMapper.writeValueAsString(ids); } catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Erreur sérialisation JSON."); } }
    private List<UUID> fromJson(String json) { if (json == null || json.isBlank()) return List.of(); try { return objectMapper.readValue(json, new TypeReference<List<UUID>>(){}); } catch (Exception e) { return List.of(); } }
    private CorrectiveActionPriority parsePriority(String s) { if (s == null || s.isBlank()) return CorrectiveActionPriority.MEDIUM; try { return CorrectiveActionPriority.valueOf(s.trim().toUpperCase(Locale.ROOT)); } catch (Exception e) { throw new ValidationException("priority", "valeur invalide"); } }
    private CorrectiveActionStatus parseCaStatus(String s) { try { return CorrectiveActionStatus.valueOf(s.trim().toUpperCase(Locale.ROOT)); } catch (Exception e) { throw new ValidationException("status", "valeur invalide"); } }
    private static String trimToNull(String v) { return v == null || v.isBlank() ? null : v.trim(); }
    private static String requireNonBlank(String v, String f) { if (v == null || v.isBlank()) throw new ValidationException(f, "ne peut pas être vide"); return v.trim(); }
}
