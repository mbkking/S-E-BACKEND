// Service applicatif M9 : risques, evaluations, mesures, suivi, residuel, historique.
package com.ong.se.risk.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.execution.domain.CorrectiveAction;
import com.ong.se.execution.infrastructure.CorrectiveActionRepository;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import tools.jackson.databind.ObjectMapper;
import com.ong.se.risk.api.dto.AssessmentRequest;
import com.ong.se.risk.api.dto.AssessmentView;
import com.ong.se.risk.api.dto.CloseRiskRequest;
import com.ong.se.risk.api.dto.CreateRiskRequest;
import com.ong.se.risk.api.dto.HeatmapView;
import com.ong.se.risk.api.dto.LinkCorrectiveActionRequest;
import com.ong.se.risk.api.dto.MitigationProgressRequest;
import com.ong.se.risk.api.dto.MitigationRequest;
import com.ong.se.risk.api.dto.MitigationView;
import com.ong.se.risk.api.dto.ReopenRiskRequest;
import com.ong.se.risk.api.dto.RiskHistoryView;
import com.ong.se.risk.api.dto.RiskView;
import com.ong.se.risk.api.dto.UpdateRiskRequest;
import com.ong.se.risk.domain.MitigationStatus;
import com.ong.se.risk.domain.Risk;
import com.ong.se.risk.domain.RiskAssessment;
import com.ong.se.risk.domain.RiskAssessmentType;
import com.ong.se.risk.domain.RiskHistory;
import com.ong.se.risk.domain.RiskHistorySubjectType;
import com.ong.se.risk.domain.RiskMitigation;
import com.ong.se.risk.domain.RiskMitigationUpdate;
import com.ong.se.risk.domain.RiskStatus;
import com.ong.se.risk.infrastructure.RiskAssessmentRepository;
import com.ong.se.risk.infrastructure.RiskHistoryRepository;
import com.ong.se.risk.infrastructure.RiskMitigationRepository;
import com.ong.se.risk.infrastructure.RiskMitigationUpdateRepository;
import com.ong.se.risk.infrastructure.RiskRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class RiskService {

    private com.ong.se.project.application.ProjectPeriod period;

    /** Cohérence des dates avec la période du projet. */
    @org.springframework.beans.factory.annotation.Autowired
    void setPeriod(com.ong.se.project.application.ProjectPeriod period) {
        this.period = period;
    }
    private static final String NOT_FOUND = "Ressource introuvable.";
    private static final int SCALE_MAX = 5;
    private static final int CRITICALITY_LOW_MAX = 4;
    private static final int CRITICALITY_MEDIUM_MAX = 9;
    private static final int CRITICALITY_HIGH_MAX = 15;

    private final RiskRepository riskRepository;
    private final RiskAssessmentRepository assessmentRepository;
    private final RiskMitigationRepository mitigationRepository;
    private final RiskMitigationUpdateRepository mitigationUpdateRepository;
    private final RiskHistoryRepository historyRepository;
    private final CorrectiveActionRepository correctiveActionRepository;
    private final ProjectRefRepository projectRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;
    private final PermissionEvaluator permissionEvaluator;
    private final ObjectMapper objectMapper;

    private final com.ong.se.document.application.EvidenceGuard evidenceGuard;

    public RiskService(RiskRepository riskRepository, RiskAssessmentRepository assessmentRepository, RiskMitigationRepository mitigationRepository, RiskMitigationUpdateRepository mitigationUpdateRepository, RiskHistoryRepository historyRepository, CorrectiveActionRepository correctiveActionRepository, ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService, PermissionEvaluator permissionEvaluator, ObjectMapper objectMapper,
            com.ong.se.document.application.EvidenceGuard evidenceGuard) {
        this.evidenceGuard = evidenceGuard;
        this.riskRepository = riskRepository;
        this.assessmentRepository = assessmentRepository;
        this.mitigationRepository = mitigationRepository;
        this.mitigationUpdateRepository = mitigationUpdateRepository;
        this.historyRepository = historyRepository;
        this.correctiveActionRepository = correctiveActionRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.scopeGuard = scopeGuard;
        this.auditService = auditService;
        this.permissionEvaluator = permissionEvaluator;
        this.objectMapper = objectMapper;
    }

    // ------------------------------------------------------------------
    // Liste des risques (perimetre organisation / projet / partage).
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public Page<RiskView> list(AuthenticatedUser actor, UUID projectId, String category, String status, UUID ownerId, String severity, Pageable pageable) {
        User user = currentUser(actor);
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
        }
        Specification<Risk> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (projectId != null) {
                ps.add(cb.equal(root.get("project").get("id"), projectId));
            } else {
                ps.add(cb.equal(root.get("project").get("organization").get("id"), user.getOrganization().getId()));
            }
            Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
            if (restriction.isPresent() && !restriction.get().isEmpty()) {
                ps.add(root.get("project").get("id").in(restriction.get()));
            }
            if (category != null && !category.isBlank()) ps.add(cb.equal(root.get("category"), category));
            if (status != null && !status.isBlank()) ps.add(cb.equal(root.get("status"), parseStatus(status)));
            if (ownerId != null) ps.add(cb.equal(root.get("owner").get("id"), ownerId));
            if (severity != null && !severity.isBlank()) applySeverity(ps, cb, root.get("criticality"), severity);
            return ps.isEmpty() ? cb.conjunction() : cb.and(ps.toArray(new Predicate[0]));
        };
        return riskRepository.findAll(spec, pageable).map(this::toView);
    }

    // ------------------------------------------------------------------
    // Cycle de vie : creation.
    // ------------------------------------------------------------------
    @Transactional
    public RiskView create(AuthenticatedUser actor, CreateRiskRequest req, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), req.projectId());
        ProjectRef project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        validateScore(req.probability(), req.impact());
        Risk r = new Risk(project, req.title().trim(), req.probability(), req.impact());
        r.setCode(req.code());
        r.setCategory(trimToNull(req.category()));
        r.setOrigin(trimToNull(req.origin()));
        r.setZoneId(req.zoneId());
        r.setDescription(req.description());
        r.setIdentifiedAt(req.identifiedAt() == null ? Instant.now() : req.identifiedAt());
        if (req.ownerId() != null) r.setOwner(requireOrganizationMember(req.ownerId(), r));
        if (req.status() != null && !req.status().isBlank()) r.setStatus(parseStatus(req.status()));
        r.setActivityId(req.activityId());
        r.setResultId(req.resultId());
        r.setCorrectiveActionId(req.correctiveActionId());
        if (req.residualRiskId() != null) r.setResidualRisk(riskRepository.findById(req.residualRiskId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        riskRepository.save(r);
        recordRiskHistory(r, RiskHistorySubjectType.RISK, r.getId(), "RISK_CREATED", Map.of("code", String.valueOf(r.getCode()), "title", r.getTitle()));
        audit(actor, "RISK_CREATED", "Risk", r.getId().toString(), ip, ua);
        return toView(r);
    }

    @Transactional(readOnly = true)
    public RiskView get(AuthenticatedUser actor, UUID riskId) { return toView(requireRisk(actor, riskId)); }

    @Transactional
    public RiskView update(AuthenticatedUser actor, UUID riskId, UpdateRiskRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        if (req.title() != null && !req.title().isBlank()) r.setTitle(req.title().trim());
        if (req.category() != null) r.setCategory(trimToNull(req.category()));
        if (req.description() != null) r.setDescription(req.description());
        if (req.origin() != null) r.setOrigin(trimToNull(req.origin()));
        if (req.zoneId() != null) r.setZoneId(req.zoneId());
        if (req.identifiedAt() != null) r.setIdentifiedAt(req.identifiedAt());
        if (req.ownerId() != null) r.setOwner(requireOrganizationMember(req.ownerId(), r));
        if (req.status() != null && !req.status().isBlank()) {
            RiskStatus target = parseStatus(req.status());
            validateTransition(r.getStatus(), target, "update");
            r.setStatus(target);
        }
        if (req.justification() != null) r.setJustification(req.justification());
        if (req.activityId() != null) r.setActivityId(req.activityId());
        if (req.resultId() != null) r.setResultId(req.resultId());
        if (req.correctiveActionId() != null) {
            CorrectiveAction correctiveAction = correctiveActionRepository.findById(req.correctiveActionId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
            if (!correctiveAction.getProject().getId().equals(r.getProject().getId())) {
                throw new ValidationException("correctiveActionId", "action corrective hors perimetre projet");
            }
            r.setCorrectiveActionId(correctiveAction.getId());
        }
        if (req.residualRiskId() != null) r.setResidualRisk(riskRepository.findById(req.residualRiskId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        if (req.residualProbability() != null) r.setResidualProbability(req.residualProbability());
        if (req.residualImpact() != null) r.setResidualImpact(req.residualImpact());
        if (req.residualCriticality() != null) r.setResidualCriticality(req.residualCriticality());
        riskRepository.save(r);
        recordRiskHistory(r, RiskHistorySubjectType.RISK, r.getId(), "RISK_UPDATED", Map.of());
        audit(actor, "RISK_UPDATED", "Risk", r.getId().toString(), ip, ua);
        return toView(r);
    }

    // ------------------------------------------------------------------
    // Cycle de vie : transitions de statut (close / reopen / evo).
    // ------------------------------------------------------------------
    @Transactional
    public RiskView transitionStatus(AuthenticatedUser actor, UUID riskId, RiskStatus target, String justification, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        RiskStatus current = r.getStatus();
        if (target == RiskStatus.CLOSED) {
            if (current == RiskStatus.CLOSED) throw new ApiException(ErrorCode.CONFLICT, "Le risque est deja cloture.");
        } else if (target == RiskStatus.OPEN) {
            if (current != RiskStatus.CLOSED) throw new ApiException(ErrorCode.CONFLICT, "Seul un risque clote peut etre rouvert.");
        } else if (target == RiskStatus.UNDER_MONITORING) {
            if (current != RiskStatus.OPEN) throw new ApiException(ErrorCode.CONFLICT, "Le risque doit etre OUVERT pour etre remis sous surveillance.");
        } else if (target == RiskStatus.MITIGATED) {
            if (current != RiskStatus.UNDER_MONITORING) throw new ApiException(ErrorCode.CONFLICT, "Une mesure doit etre verifiee avant de marquer le risque MITIGUE.");
        }
        RiskStatus previous = r.getStatus();
        r.setStatus(target);
        if (target == RiskStatus.CLOSED) {
            r.setClosedAt(Instant.now());
            r.setReviewedAt(Instant.now());
            if (justification != null) r.setJustification(justification);
        }
        if (target == RiskStatus.OPEN) {
            r.setClosedAt(null);
            r.setReviewedAt(Instant.now());
            if (justification != null) r.setJustification(justification);
        }
        riskRepository.save(r);
        if (previous != target) {
            recordRiskHistory(r, RiskHistorySubjectType.RISK, r.getId(), "RISK_STATUS_CHANGED", Map.of("from", previous.name(), "to", target.name()));
            audit(actor, "RISK_STATUS_CHANGED", "Risk", r.getId().toString(), ip, ua);
        }
        return toView(r);
    }

    @Transactional
    public RiskView close(AuthenticatedUser actor, UUID riskId, CloseRiskRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        RiskView view = transitionStatus(actor, riskId, RiskStatus.CLOSED, req.justification(), ip, ua);
        audit(actor, "RISK_CLOSED", "Risk", r.getId().toString(), ip, ua);
        recordRiskHistory(r, RiskHistorySubjectType.RISK, r.getId(), "RISK_CLOSED", Map.of("justification", String.valueOf(req.justification())));
        return view;
    }

    @Transactional
    public RiskView reopen(AuthenticatedUser actor, UUID riskId, ReopenRiskRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        RiskView view = transitionStatus(actor, riskId, RiskStatus.OPEN, req.motive(), ip, ua);
        audit(actor, "RISK_REOPENED", "Risk", r.getId().toString(), ip, ua);
        recordRiskHistory(r, RiskHistorySubjectType.RISK, r.getId(), "RISK_REOPENED", Map.of("motive", String.valueOf(req.motive())));
        return view;
    }

    // ------------------------------------------------------------------
    // Evaluations, risque residuel.
    // ------------------------------------------------------------------
    @Transactional
    public AssessmentView addAssessment(AuthenticatedUser actor, UUID riskId, AssessmentRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        validateScore(req.probability(), req.impact());
        RiskAssessmentType type = parseAssessmentType(req.type());
        int criticality = req.probability() * req.impact();
        User assessor = userRepository.findById(actor.userId()).orElse(null);
        RiskAssessment a = new RiskAssessment(r, req.probability(), req.impact(), criticality);
        a.setType(type);
        a.setComment(req.comment());
        a.setAssessedBy(assessor);
        a.setAssessedAt(Instant.now());
        a.setNextReviewAt(req.nextReviewAt());        if (type == RiskAssessmentType.RESIDUAL) {
            r.setResidualProbability(req.probability());
            r.setResidualImpact(req.impact());
            r.setResidualCriticality(criticality);
            riskRepository.save(r);
            assessmentRepository.save(a);
            audit(actor, "RISK_RESIDUAL_ASSESSED", "RiskAssessment", a.getId().toString(), ip, ua);
            recordAssessmentHistory(r, a, "RISK_RESIDUAL_ASSESSED", Map.of("residualProbability", req.probability(), "residualImpact", req.impact()));
            return toAssessmentView(a);
        }
        a.setPreviousCriticality(type == RiskAssessmentType.REASSESSMENT ? r.getCriticality() : null);
        RiskStatus previousRiskStatusForAssessment = r.getStatus();
        if (req.status() != null && !req.status().isBlank()) {
            RiskStatus target = parseStatus(req.status());
            validateTransition(r.getStatus(), target, "assessment");
            if (previousRiskStatusForAssessment != target) {
                recordRiskHistory(r, RiskHistorySubjectType.RISK, r.getId(), "RISK_STATUS_CHANGED", Map.of("from", previousRiskStatusForAssessment.name(), "to", target.name()));
            }
            r.setStatus(target);
        }
        r.setProbability(req.probability());
        r.setImpact(req.impact());
        r.setCriticality(criticality);
        riskRepository.save(r);
        assessmentRepository.save(a);
        audit(actor, "RISK_ASSESSED", "RiskAssessment", a.getId().toString(), ip, ua);
        recordAssessmentHistory(r, a, "RISK_ASSESSED", Map.of("probability", req.probability(), "impact", req.impact()));
        return toAssessmentView(a);
    }

    @Transactional(readOnly = true)
    public AssessmentView getResidual(AuthenticatedUser actor, UUID riskId) {
        Risk r = requireRisk(actor, riskId);
        List<RiskAssessment> residual = assessmentRepository.findByRiskIdAndTypeOrderByAssessedAtDesc(riskId, RiskAssessmentType.RESIDUAL);
        return residual.stream().findFirst().map(this::toAssessmentView).orElseGet(() -> new AssessmentView(null, riskId, r.getProbability(), r.getImpact(), r.getCriticality(), r.getStatus() == null ? null : r.getStatus().name(), null, r.getOwner() == null ? null : r.getOwner().getId(), null, "RESIDUAL", null, null));
    }

    @Transactional
    public AssessmentView addResidual(AuthenticatedUser actor, UUID riskId, AssessmentRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        validateScore(req.probability(), req.impact());
        if (!permissionEvaluator.hasPermission(actor.userId(), "risk:assess_residual")) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "Droit requis : risk:assess_residual");
        }
        AssessmentRequest residualRequest = new AssessmentRequest(req.probability(), req.impact(), req.status(), req.comment(), RiskAssessmentType.RESIDUAL.name(), req.nextReviewAt());
        return addAssessment(actor, riskId, residualRequest, ip, ua);
    }

    @Transactional(readOnly = true)
    public List<AssessmentView> listAssessments(AuthenticatedUser actor, UUID riskId) {
        Risk r = requireRisk(actor, riskId);
        return assessmentRepository.findByRiskIdOrderByAssessedAtDesc(riskId).stream().map(this::toAssessmentView).toList();
    }

    /**
     * B33 : un responsable (risque ou mesure) appartient a l'organisation du projet.
     * Un utilisateur d'une autre organisation est traite comme introuvable.
     */
    private com.ong.se.identity.domain.User requireOrganizationMember(UUID userId, Risk risk) {
        com.ong.se.identity.domain.User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        UUID organizationId = risk.getProject() == null || risk.getProject().getOrganization() == null
                ? null : risk.getProject().getOrganization().getId();
        if (user.getOrganization() == null || organizationId == null
                || !organizationId.equals(user.getOrganization().getId())) {
            throw new NotFoundException(NOT_FOUND);
        }
        return user;
    }

    // ------------------------------------------------------------------
    // Mesures d'attenuation, progression, verification.
    // ------------------------------------------------------------------
    /** Échéance d'une mesure : dans la période du projet du risque. */
    private void requireDueDate(Risk risk, java.time.LocalDate dueDate) {
        if (risk.getProject() != null) {
            period.requireDate(risk.getProject().getId(), dueDate, "dueDate", "L'échéance de la mesure");
        }
    }

    @Transactional
    public MitigationView addMitigation(AuthenticatedUser actor, UUID riskId, MitigationRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        RiskMitigation m = new RiskMitigation(r, req.description().trim());
        if (req.ownerId() != null) m.setOwner(requireOrganizationMember(req.ownerId(), r));
        requireDueDate(r, req.dueDate());
        m.setDueDate(req.dueDate());
        if (req.status() != null && !req.status().isBlank()) m.setStatus(parseMitigationStatus(req.status()));
        m.setBudgetAmount(req.budget());
        m.setProgress(req.progress() == null ? 0 : Math.max(0, Math.min(100, req.progress())));
        m.setOutcome(req.outcome());
        mitigationRepository.save(m);
        audit(actor, "RISK_MITIGATION_CREATED", "RiskMitigation", m.getId().toString(), ip, ua);
        recordRiskHistory(r, RiskHistorySubjectType.MITIGATION, m.getId(), "RISK_MITIGATION_CREATED", Map.of("description", m.getDescription()));
        return toMitigationView(m);
    }

    @Transactional(readOnly = true)
    public List<MitigationView> listMitigations(AuthenticatedUser actor, UUID riskId) {
        Risk r = requireRisk(actor, riskId);
        return mitigationRepository.findByRiskId(riskId).stream().map(this::toMitigationView).toList();
    }

    @Transactional
    public MitigationView updateMitigation(AuthenticatedUser actor, UUID mitigationId, MitigationRequest req, String ip, String ua) {
        RiskMitigation m = mitigationRepository.findById(mitigationId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Risk r = requireRisk(actor, m.getRisk().getId());
        if (req.description() != null && !req.description().isBlank()) m.setDescription(req.description().trim());
        if (req.ownerId() != null) m.setOwner(requireOrganizationMember(req.ownerId(), r));
        if (req.dueDate() != null) {
            requireDueDate(r, req.dueDate());
            m.setDueDate(req.dueDate());
        }
        if (req.status() != null && !req.status().isBlank()) m.setStatus(parseMitigationStatus(req.status()));
        m.setBudgetAmount(req.budget());
        m.setOutcome(req.outcome());
        mitigationRepository.save(m);
        audit(actor, "RISK_MITIGATION_UPDATED", "RiskMitigation", m.getId().toString(), ip, ua);
        recordRiskHistory(r, RiskHistorySubjectType.MITIGATION, m.getId(), "RISK_MITIGATION_UPDATED", Map.of());
        return toMitigationView(m);
    }

    @Transactional
    public MitigationView progressMitigation(AuthenticatedUser actor, UUID mitigationId, MitigationProgressRequest req, String ip, String ua) {
        RiskMitigation m = mitigationRepository.findById(mitigationId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Risk r = requireRisk(actor, m.getRisk().getId());
        MitigationStatus nextStatus = req.status() == null || req.status().isBlank() ? m.getStatus() : parseMitigationStatus(req.status());
        MitigationStatus currentStatus = m.getStatus();
        MitigationStatus validated = validateMitigationTransition(currentStatus, nextStatus);
        int progress = req.progress() == null ? m.getProgress() : Math.max(0, Math.min(100, req.progress()));
        m.setProgress(progress);
        m.setStatus(validated);
        RiskMitigationUpdate u = new RiskMitigationUpdate(m);
        u.setProgressComment(req.progressComment());
        evidenceGuard.requireUsable(req.evidenceDocumentId(), r.getProject());
        u.setEvidenceDocumentId(req.evidenceDocumentId());
        u.setProgress(progress);
        u.setStatus(validated);
        u.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        mitigationUpdateRepository.save(u);
        mitigationRepository.save(m);
        audit(actor, "RISK_MITIGATION_PROGRESS", "RiskMitigation", m.getId().toString(), ip, ua);
        recordRiskHistory(r, RiskHistorySubjectType.MITIGATION_UPDATE, u.getId(), "RISK_MITIGATION_PROGRESS", Map.of("progress", progress));
        return toMitigationView(m);
    }

    /** B39 : historique des avancements d'une mesure, du plus ancien au plus recent. */
    @Transactional(readOnly = true)
    public List<com.ong.se.risk.api.dto.MitigationUpdateView> listMitigationUpdates(AuthenticatedUser actor, UUID mitigationId) {
        RiskMitigation m = mitigationRepository.findById(mitigationId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireRisk(actor, m.getRisk().getId());
        return mitigationUpdateRepository.findByMitigationIdOrderByCreatedAtAsc(mitigationId).stream()
                .map(u -> new com.ong.se.risk.api.dto.MitigationUpdateView(u.getId(), m.getId(), u.getProgress(),
                        u.getStatus() == null ? null : u.getStatus().name(), u.getProgressComment(),
                        u.getEvidenceDocumentId(), u.getCreatedBy() == null ? null : u.getCreatedBy().getId(),
                        u.getCreatedAt()))
                .toList();
    }

    @Transactional
    public MitigationView verifyMitigation(AuthenticatedUser actor, UUID mitigationId, String ip, String ua) {
        if (!permissionEvaluator.hasPermission(actor.userId(), "risk:verify_mitigation")) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "Droit requis : risk:verify_mitigation");
        }
        RiskMitigation m = mitigationRepository.findById(mitigationId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Risk r = requireRisk(actor, m.getRisk().getId());
        // B34 : on verifie une mesure engagee, et jamais la sienne.
        if (m.getStatus() != MitigationStatus.IN_PROGRESS && m.getStatus() != MitigationStatus.DONE) {
            throw new ApiException(ErrorCode.CONFLICT, "Seule une mesure en cours ou réalisée peut être vérifiée.");
        }
        if (m.getVerifiedAt() != null) {
            throw new ApiException(ErrorCode.CONFLICT, "Cette mesure est déjà vérifiée.");
        }
        if (m.getOwner() != null && m.getOwner().getId().equals(actor.userId())) {
            throw new ApiException(ErrorCode.CONFLICT, "Le responsable d'une mesure ne peut pas la vérifier.");
        }
        m.setStatus(MitigationStatus.DONE);
        m.setVerifiedAt(Instant.now());
        m.setVerifiedBy(userRepository.findById(actor.userId()).orElse(null));
        mitigationRepository.save(m);
        RiskStatus previousRiskStatus = r.getStatus();
        if (r.getStatus() == RiskStatus.UNDER_MONITORING) {
            r.setStatus(RiskStatus.MITIGATED);
        }
        riskRepository.save(r);
        audit(actor, "RISK_MITIGATION_VERIFIED", "RiskMitigation", m.getId().toString(), ip, ua);
        recordRiskHistory(r, RiskHistorySubjectType.MITIGATION, m.getId(), "RISK_MITIGATION_VERIFIED", Map.of("mitigationId", m.getId().toString()));
        if (previousRiskStatus != r.getStatus()) {
            recordRiskHistory(r, RiskHistorySubjectType.RISK, r.getId(), "RISK_STATUS_CHANGED", Map.of("from", previousRiskStatus.name(), "to", r.getStatus().name()));
        }
        return toMitigationView(m);
    }

    // ------------------------------------------------------------------
    // Liens intermodules : action corrective du meme projet.
    // ------------------------------------------------------------------
    @Transactional
    public RiskView linkCorrectiveAction(AuthenticatedUser actor, UUID riskId, LinkCorrectiveActionRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        CorrectiveAction correctiveAction = correctiveActionRepository.findById(req.correctiveActionId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!correctiveAction.getProject().getId().equals(r.getProject().getId())) {
            throw new ValidationException("correctiveActionId", "action corrective hors perimetre projet");
        }
        r.setCorrectiveActionId(correctiveAction.getId());
        riskRepository.save(r);
        audit(actor, "RISK_CORRECTIVE_LINKED", "Risk", r.getId().toString(), ip, ua);
        recordRiskHistory(r, RiskHistorySubjectType.RISK, r.getId(), "RISK_CORRECTIVE_LINKED", Map.of("correctiveActionId", req.correctiveActionId().toString()));
        return toView(r);
    }

    // ------------------------------------------------------------------
    // Historique.
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<RiskHistoryView> listHistory(AuthenticatedUser actor, UUID riskId) {
        Risk r = requireRisk(actor, riskId);
        User user = currentUser(actor);
        return historyRepository.findByOrganizationIdAndSubjectTypeAndSubjectIdOrderByOccurredAtDesc(user.getOrganization().getId(), RiskHistorySubjectType.RISK, riskId).stream()
                .map(h -> new RiskHistoryView(h.getId(), h.getSubjectType().name(), h.getSubjectId(), h.getAction(), h.getDetails(), h.getActorId(), h.getOccurredAt()))
                .toList();
    }

    // ------------------------------------------------------------------
    // Heatmap.
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public HeatmapView heatmap(AuthenticatedUser actor, UUID projectId) {
        User user = currentUser(actor);
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
        }
        Specification<Risk> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (projectId != null) {
                ps.add(cb.equal(root.get("project").get("id"), projectId));
            } else {
                ps.add(cb.equal(root.get("project").get("organization").get("id"), user.getOrganization().getId()));
            }
            Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
            if (restriction.isPresent() && !restriction.get().isEmpty()) {
                ps.add(root.get("project").get("id").in(restriction.get()));
            }
            return ps.isEmpty() ? cb.conjunction() : cb.and(ps.toArray(new Predicate[0]));
        };
        List<Risk> risks = riskRepository.findAll(spec);
        List<HeatmapView.Cell> cells = new ArrayList<>();
        for (int p = 1; p <= SCALE_MAX; p++) {
            for (int i = 1; i <= SCALE_MAX; i++) {
                int pp = p;
                int ii = i;
                long count = risks.stream().filter(r -> r.getProbability() == pp && r.getImpact() == ii).count();
                cells.add(new HeatmapView.Cell(p, i, count, severityFor(p * i)));
            }
        }
        return new HeatmapView(projectId, cells);
    }

    // ------------------------------------------------------------------
    // Helpers metier.
    // ------------------------------------------------------------------
    private Risk requireRisk(AuthenticatedUser actor, UUID riskId) {
        Risk r = riskRepository.findById(riskId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        User user = currentUser(actor);
        Organization organization = r.getProject() == null ? null : r.getProject().getOrganization();
        if (organization == null || !organization.getId().equals(user.getOrganization().getId())) {
            throw new NotFoundException(NOT_FOUND);
        }
        Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
        if (restriction.isPresent() && !restriction.get().isEmpty() && !restriction.get().contains(r.getProject().getId())) {
            throw new NotFoundException(NOT_FOUND);
        }
        return r;
    }

    private User currentUser(AuthenticatedUser actor) {
        return userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private void requirePermission(AuthenticatedUser actor, String permission) {
        if (!permissionEvaluator.hasPermission(actor.userId(), permission)) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "Droit requis : " + permission);
        }
    }

    private void audit(AuthenticatedUser actor, String action, String entityType, String entityId, String ip, String ua) {
        auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null, entityType, entityId, ip, ua);
    }

    private void recordRiskHistory(Risk risk, String action, Map<String, Object> details) {
        recordHistory(risk, RiskHistorySubjectType.RISK, risk.getId(), action, details);
    }

    private void recordRiskHistory(Risk risk, RiskHistorySubjectType subjectType, UUID subjectId, String action, Map<String, Object> details) {
        recordHistory(risk, subjectType, subjectId, action, details);
    }

    private void recordAssessmentHistory(Risk risk, RiskAssessment assessment, String action, Map<String, Object> details) {
        recordHistory(risk, RiskHistorySubjectType.ASSESSMENT, assessment.getId(), action, details);
    }

    private void recordHistory(Risk risk, RiskHistorySubjectType subjectType, UUID subjectId, String action, Map<String, Object> details) {
        try {
            String detailsJson = objectMapper.writeValueAsString(details == null ? Map.of() : details);
            historyRepository.save(new RiskHistory(risk.getOrganization(), subjectType, subjectId, action, detailsJson, null));
        } catch (Exception ignored) {
            // Historique best-effort : une serialisation KO ne doit pas bloquer le flux.
        }
    }

    private RiskView toView(Risk r) {
        return new RiskView(r.getId(), r.getProject().getId(), r.getCode(), r.getTitle(), r.getCategory(), r.getDescription(), r.getOrigin(), r.getZoneId(), r.getProbability(), r.getImpact(), r.getCriticality(), severityFor(r.getCriticality()), r.getOwner() == null ? null : r.getOwner().getId(), r.getStatus().name(), r.getActivityId(), r.getResultId(), r.getCorrectiveActionId(), r.getResidualRisk() == null ? null : r.getResidualRisk().getId(), r.getJustification(), r.getIdentifiedAt(), r.getReviewedAt(), r.getClosedAt(), r.getResidualProbability(), r.getResidualImpact(), r.getResidualCriticality(), r.getVersion() == 0 ? null : r.getVersion(), r.getCreatedAt());
    }

    private AssessmentView toAssessmentView(RiskAssessment a) {
        return new AssessmentView(a.getId(), a.getRisk().getId(), a.getProbability(), a.getImpact(), a.getCriticality(), a.getStatus() == null ? null : a.getStatus().name(), a.getComment(), a.getAssessedBy() == null ? null : a.getAssessedBy().getId(), a.getAssessedAt(), a.getType() == null ? "INITIAL" : a.getType().name(), a.getPreviousCriticality(), a.getNextReviewAt());
    }

    private MitigationView toMitigationView(RiskMitigation m) {
        return new MitigationView(m.getId(), m.getRisk().getId(), m.getDescription(), m.getOwner() == null ? null : m.getOwner().getId(), m.getDueDate(), m.getStatus().name(), m.getCreatedAt(), m.getBudgetAmount(), m.getProgress(), m.getOutcome(), m.getVerifiedAt(), m.getVerifiedBy() == null ? null : m.getVerifiedBy().getId());
    }

    private void validateScore(int p, int i) {
        if (p < 1 || p > SCALE_MAX || i < 1 || i > SCALE_MAX) throw new ValidationException("probability/impact", "doit etre entre 1 et 5");
    }

    private static RiskStatus parseStatus(String v) {
        try { return RiskStatus.valueOf(v.trim().toUpperCase()); } catch (Exception e) { throw new ValidationException("status", "invalide"); }
    }

    private static MitigationStatus parseMitigationStatus(String v) {
        try { return MitigationStatus.valueOf(v.trim().toUpperCase()); } catch (Exception e) { throw new ValidationException("status", "invalide"); }
    }

    private static RiskAssessmentType parseAssessmentType(String v) {
        if (v == null || v.isBlank()) return RiskAssessmentType.INITIAL;
        try { return RiskAssessmentType.valueOf(v.trim().toUpperCase()); } catch (Exception e) { throw new ValidationException("type", "invalide"); }
    }

    private static MitigationStatus validateMitigationTransition(MitigationStatus current, MitigationStatus target) {
        if (current == target) return current;
        if (current == MitigationStatus.CANCELLED || current == MitigationStatus.DONE) {
            throw new ApiException(ErrorCode.CONFLICT, "La mesure est terminale.");
        }
        if (target == MitigationStatus.CANCELLED) return target;
        if (target == MitigationStatus.DONE) {
            if (current != MitigationStatus.IN_PROGRESS) throw new ApiException(ErrorCode.CONFLICT, "Une mesure doit etre en cours avant d etre realisee.");
            return target;
        }
        if (target == MitigationStatus.IN_PROGRESS) {
            if (current != MitigationStatus.PLANNED) throw new ApiException(ErrorCode.CONFLICT, "Une mesure planifiee doit passer par en cours.");
            return target;
        }
        throw new ApiException(ErrorCode.CONFLICT, "Transition de mesure invalidee.");
    }

    private static void validateTransition(RiskStatus current, RiskStatus target, String context) {
        if (current == target) return;
        if (context != null && "assessment".equals(context) && target == RiskStatus.UNDER_MONITORING && current != RiskStatus.OPEN) {
            throw new ApiException(ErrorCode.CONFLICT, "Le risque doit etre OUVERT pour etre remis sous surveillance.");
        }
        switch (target) {
            case OPEN -> throw new ApiException(ErrorCode.CONFLICT, "Seul un risque clote peut etre rouvert.");
            case UNDER_MONITORING -> {
                if (current != RiskStatus.OPEN) throw new ApiException(ErrorCode.CONFLICT, "Le risque doit etre OUVERT pour etre remis sous surveillance.");
            }
            case MITIGATED -> {
                if (current != RiskStatus.UNDER_MONITORING) throw new ApiException(ErrorCode.CONFLICT, "Une mesure doit etre verifiee avant de marquer le risque MITIGUE.");
            }
            case CLOSED -> {
                // Clôture possible depuis OPEN / UNDER_MONITORING / MITIGATED.
            }
        }
    }

    private static String severityFor(int criticality) {
        if (criticality <= CRITICALITY_LOW_MAX) return "LOW";
        if (criticality <= CRITICALITY_MEDIUM_MAX) return "MEDIUM";
        if (criticality <= CRITICALITY_HIGH_MAX) return "HIGH";
        return "CRITICAL";
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    private static void applySeverity(List<Predicate> ps, jakarta.persistence.criteria.CriteriaBuilder cb, jakarta.persistence.criteria.Path<Integer> path, String severity) {
        String s = severity.trim().toUpperCase();
        switch (s) {
            case "LOW" -> ps.add(cb.le(path, CRITICALITY_LOW_MAX));
            case "MEDIUM" -> { ps.add(cb.ge(path, CRITICALITY_LOW_MAX + 1)); ps.add(cb.le(path, CRITICALITY_MEDIUM_MAX)); }
            case "HIGH" -> { ps.add(cb.ge(path, CRITICALITY_MEDIUM_MAX + 1)); ps.add(cb.le(path, CRITICALITY_HIGH_MAX)); }
            case "CRITICAL" -> ps.add(cb.ge(path, CRITICALITY_HIGH_MAX + 1));
            default -> throw new ValidationException("severity", "invalide");
        }
    }
}
