// Service applicatif M9 : risques, evaluations, mitigations et heatmap.
package com.ong.se.risk.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.transversal.domain.OrganizationSetting;
import com.ong.se.transversal.infrastructure.OrganizationSettingRepository;
import tools.jackson.core.type.TypeReference;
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
import com.ong.se.risk.api.dto.RiskView;
import com.ong.se.risk.api.dto.UpdateRiskRequest;
import com.ong.se.risk.domain.MitigationStatus;
import com.ong.se.risk.domain.Risk;
import com.ong.se.risk.domain.RiskAssessment;
import com.ong.se.risk.domain.RiskMitigation;
import com.ong.se.risk.domain.RiskMitigationUpdate;
import com.ong.se.risk.domain.RiskStatus;
import com.ong.se.risk.infrastructure.RiskAssessmentRepository;
import com.ong.se.risk.infrastructure.RiskMitigationRepository;
import com.ong.se.risk.infrastructure.RiskMitigationUpdateRepository;
import com.ong.se.risk.infrastructure.RiskRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class RiskService {
    private static final String NOT_FOUND = "Ressource introuvable.";
    private final RiskRepository riskRepository;
    private final RiskAssessmentRepository assessmentRepository;
    private final RiskMitigationRepository mitigationRepository;
    private final RiskMitigationUpdateRepository mitigationUpdateRepository;
    private final ProjectRefRepository projectRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;
    private final OrganizationSettingRepository settingRepository;
    private final ObjectMapper objectMapper;

    public RiskService(RiskRepository riskRepository, RiskAssessmentRepository assessmentRepository, RiskMitigationRepository mitigationRepository, RiskMitigationUpdateRepository mitigationUpdateRepository, ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService, OrganizationSettingRepository settingRepository, ObjectMapper objectMapper) {
        this.riskRepository = riskRepository;
        this.assessmentRepository = assessmentRepository;
        this.mitigationRepository = mitigationRepository;
        this.mitigationUpdateRepository = mitigationUpdateRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.scopeGuard = scopeGuard;
        this.auditService = auditService;
        this.settingRepository = settingRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<RiskView> list(AuthenticatedUser actor, UUID projectId, String category, String status, UUID ownerId, String severity, Pageable pageable) {
        if (projectId != null) scopeGuard.requireProject(actor.userId(), projectId);
        Specification<Risk> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (projectId != null) ps.add(cb.equal(root.get("project").get("id"), projectId));
            if (category != null && !category.isBlank()) ps.add(cb.equal(root.get("category"), category));
            if (status != null && !status.isBlank()) ps.add(cb.equal(root.get("status"), parseStatus(status)));
            if (ownerId != null) ps.add(cb.equal(root.get("owner").get("id"), ownerId));
            if (severity != null && !severity.isBlank()) applySeverity(ps, cb, root.get("criticality"), severity);
            return ps.isEmpty() ? cb.conjunction() : cb.and(ps.toArray(new Predicate[0]));
        };
        return riskRepository.findAll(spec, pageable).map(this::toView);
    }

    @Transactional
    public RiskView create(AuthenticatedUser actor, CreateRiskRequest req, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), req.projectId());
        var project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        validateScore(req.probability(), req.impact());
        Risk r = new Risk(project, req.title().trim(), req.probability(), req.impact());
        r.setCode(req.code()); r.setCategory(req.category()); r.setDescription(req.description());
        if (req.ownerId() != null) r.setOwner(userRepository.findById(req.ownerId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        if (req.status() != null && !req.status().isBlank()) r.setStatus(parseStatus(req.status()));
        r.setActivityId(req.activityId()); r.setResultId(req.resultId()); r.setCorrectiveActionId(req.correctiveActionId());
        if (req.residualRiskId() != null) r.setResidualRisk(riskRepository.findById(req.residualRiskId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        riskRepository.save(r);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RISK_CREATED", AuditService.OUTCOME_SUCCESS, null, "Risk", r.getId().toString(), ip, ua);
        return toView(r);
    }

    @Transactional(readOnly = true)
    public RiskView get(AuthenticatedUser actor, UUID riskId) { return toView(requireRisk(actor, riskId)); }

    @Transactional
    public RiskView update(AuthenticatedUser actor, UUID riskId, UpdateRiskRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        if (req.title() != null && !req.title().isBlank()) r.setTitle(req.title().trim());
        if (req.category() != null) r.setCategory(req.category());
        if (req.description() != null) r.setDescription(req.description());
        if (req.ownerId() != null) r.setOwner(userRepository.findById(req.ownerId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        if (req.status() != null && !req.status().isBlank()) r.setStatus(parseStatus(req.status()));
        if (req.justification() != null) r.setJustification(req.justification());
        if (req.activityId() != null) r.setActivityId(req.activityId());
        if (req.resultId() != null) r.setResultId(req.resultId());
        if (req.correctiveActionId() != null) r.setCorrectiveActionId(req.correctiveActionId());
        if (req.residualRiskId() != null) r.setResidualRisk(riskRepository.findById(req.residualRiskId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        riskRepository.save(r);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RISK_UPDATED", AuditService.OUTCOME_SUCCESS, null, "Risk", r.getId().toString(), ip, ua);
        return toView(r);
    }

    @Transactional
    public AssessmentView addAssessment(AuthenticatedUser actor, UUID riskId, AssessmentRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        validateScore(req.probability(), req.impact());
        int criticality = req.probability() * req.impact();
        r.setProbability(req.probability()); r.setImpact(req.impact()); r.setCriticality(criticality);
        if (req.status() != null && !req.status().isBlank()) r.setStatus(parseStatus(req.status()));
        riskRepository.save(r);
        RiskAssessment a = new RiskAssessment(r, req.probability(), req.impact(), criticality);
        a.setStatus(r.getStatus()); a.setComment(req.comment());
        a.setAssessedBy(userRepository.findById(actor.userId()).orElse(null));
        assessmentRepository.save(a);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RISK_ASSESSED", AuditService.OUTCOME_SUCCESS, null, "Risk", r.getId().toString(), ip, ua);
        return toAssessmentView(a);
    }

    @Transactional(readOnly = true)
    public List<AssessmentView> listAssessments(AuthenticatedUser actor, UUID riskId) {
        requireRisk(actor, riskId);
        return assessmentRepository.findByRiskIdOrderByAssessedAtDesc(riskId).stream().map(this::toAssessmentView).toList();
    }

    @Transactional
    public MitigationView addMitigation(AuthenticatedUser actor, UUID riskId, MitigationRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        RiskMitigation m = new RiskMitigation(r, req.description().trim());
        if (req.ownerId() != null) m.setOwner(userRepository.findById(req.ownerId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        m.setDueDate(req.dueDate());
        if (req.status() != null && !req.status().isBlank()) m.setStatus(parseMitigationStatus(req.status()));
        mitigationRepository.save(m);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RISK_MITIGATION_CREATED", AuditService.OUTCOME_SUCCESS, null, "RiskMitigation", m.getId().toString(), ip, ua);
        return toMitigationView(m);
    }

    @Transactional(readOnly = true)
    public List<MitigationView> listMitigations(AuthenticatedUser actor, UUID riskId) {
        requireRisk(actor, riskId);
        return mitigationRepository.findByRiskId(riskId).stream().map(this::toMitigationView).toList();
    }

    @Transactional
    public MitigationView updateMitigation(AuthenticatedUser actor, UUID mitigationId, MitigationRequest req, String ip, String ua) {
        RiskMitigation m = mitigationRepository.findById(mitigationId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireRisk(actor, m.getRisk().getId());
        if (req.description() != null && !req.description().isBlank()) m.setDescription(req.description().trim());
        if (req.ownerId() != null) m.setOwner(userRepository.findById(req.ownerId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        if (req.dueDate() != null) m.setDueDate(req.dueDate());
        if (req.status() != null && !req.status().isBlank()) m.setStatus(parseMitigationStatus(req.status()));
        mitigationRepository.save(m);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RISK_MITIGATION_UPDATED", AuditService.OUTCOME_SUCCESS, null, "RiskMitigation", m.getId().toString(), ip, ua);
        return toMitigationView(m);
    }

    @Transactional
    public MitigationView progressMitigation(AuthenticatedUser actor, UUID mitigationId, MitigationProgressRequest req, String ip, String ua) {
        RiskMitigation m = mitigationRepository.findById(mitigationId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireRisk(actor, m.getRisk().getId());
        RiskMitigationUpdate u = new RiskMitigationUpdate(m);
        u.setProgressComment(req.progressComment());
        u.setEvidenceDocumentId(req.evidenceDocumentId());
        if (req.status() != null && !req.status().isBlank()) { MitigationStatus st = parseMitigationStatus(req.status()); u.setStatus(st); m.setStatus(st); }
        u.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        mitigationUpdateRepository.save(u);
        mitigationRepository.save(m);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RISK_MITIGATION_PROGRESS", AuditService.OUTCOME_SUCCESS, null, "RiskMitigation", m.getId().toString(), ip, ua);
        return toMitigationView(m);
    }

    @Transactional
    public RiskView linkCorrectiveAction(AuthenticatedUser actor, UUID riskId, LinkCorrectiveActionRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        r.setCorrectiveActionId(req.correctiveActionId());
        riskRepository.save(r);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RISK_CORRECTIVE_LINKED", AuditService.OUTCOME_SUCCESS, null, "Risk", r.getId().toString(), ip, ua);
        return toView(r);
    }

    @Transactional
    public RiskView close(AuthenticatedUser actor, UUID riskId, CloseRiskRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        r.setStatus(RiskStatus.CLOSED);
        r.setJustification(req.justification());
        riskRepository.save(r);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RISK_CLOSED", AuditService.OUTCOME_SUCCESS, req.justification(), "Risk", r.getId().toString(), ip, ua);
        return toView(r);
    }

    @Transactional
    public RiskView reopen(AuthenticatedUser actor, UUID riskId, ReopenRiskRequest req, String ip, String ua) {
        Risk r = requireRisk(actor, riskId);
        r.setStatus(RiskStatus.OPEN);
        r.setJustification(req.motive());
        riskRepository.save(r);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RISK_REOPENED", AuditService.OUTCOME_SUCCESS, req.motive(), "Risk", r.getId().toString(), ip, ua);
        return toView(r);
    }

    @Transactional(readOnly = true)
    public HeatmapView heatmap(AuthenticatedUser actor, UUID projectId) {
        if (projectId != null) scopeGuard.requireProject(actor.userId(), projectId);
        List<Risk> risks = projectId == null ? riskRepository.findAll() : riskRepository.findAll((root, q, cb) -> cb.equal(root.get("project").get("id"), projectId));
        List<HeatmapView.Cell> cells = new ArrayList<>();
        for (int p = 1; p <= 5; p++) {
            for (int i = 1; i <= 5; i++) {
                int pp = p; int ii = i;
                long count = risks.stream().filter(r -> r.getProbability() == pp && r.getImpact() == ii).count();
                cells.add(new HeatmapView.Cell(p, i, count, severityFor(p * i)));
            }
        }
        return new HeatmapView(projectId, cells);
    }

    private Risk requireRisk(AuthenticatedUser actor, UUID riskId) {
        Risk r = riskRepository.findById(riskId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), r.getProject().getId());
        return r;
    }
    private RiskView toView(Risk r) {
        return new RiskView(r.getId(), r.getProject().getId(), r.getCode(), r.getTitle(), r.getCategory(), r.getDescription(), r.getProbability(), r.getImpact(), r.getCriticality(), severityFor(r.getCriticality()), r.getOwner() == null ? null : r.getOwner().getId(), r.getStatus().name(), r.getActivityId(), r.getResultId(), r.getCorrectiveActionId(), r.getResidualRisk() == null ? null : r.getResidualRisk().getId(), r.getJustification(), r.getCreatedAt());
    }
    private AssessmentView toAssessmentView(RiskAssessment a) {
        return new AssessmentView(a.getId(), a.getRisk().getId(), a.getProbability(), a.getImpact(), a.getCriticality(), a.getStatus() == null ? null : a.getStatus().name(), a.getComment(), a.getAssessedBy() == null ? null : a.getAssessedBy().getId(), a.getAssessedAt());
    }
    private MitigationView toMitigationView(RiskMitigation m) {
        return new MitigationView(m.getId(), m.getRisk().getId(), m.getDescription(), m.getOwner() == null ? null : m.getOwner().getId(), m.getDueDate(), m.getStatus().name(), m.getCreatedAt());
    }
    private static void validateScore(int p, int i) { if (p < 1 || p > 5 || i < 1 || i > 5) throw new ValidationException("probability/impact", "doit etre entre 1 et 5"); }
    private static RiskStatus parseStatus(String v) { try { return RiskStatus.valueOf(v.trim().toUpperCase()); } catch (Exception e) { throw new ValidationException("status", "invalide"); } }
    private static MitigationStatus parseMitigationStatus(String v) { try { return MitigationStatus.valueOf(v.trim().toUpperCase()); } catch (Exception e) { throw new ValidationException("status", "invalide"); } }
    private String severityFor(int criticality) {
        try {
            OrganizationSetting s = settingRepository.findBySettingKey("risk-matrix").orElse(null);
            if (s != null && s.getSettingValue() != null && !s.getSettingValue().isBlank()) {
                Map<String, Object> value = objectMapper.readValue(s.getSettingValue(), new TypeReference<Map<String, Object>>() {});
                Object thresholdsObj = value.get("thresholds");
                if (thresholdsObj instanceof Map<?, ?> thresholds) {
                    int low = thresholdMax(thresholds, "LOW", 4);
                    int medium = thresholdMax(thresholds, "MEDIUM", 9);
                    int high = thresholdMax(thresholds, "HIGH", 15);
                    if (criticality <= low) return "LOW";
                    if (criticality <= medium) return "MEDIUM";
                    if (criticality <= high) return "HIGH";
                    return "CRITICAL";
                }
            }
        } catch (Exception ignored) {
        }
        if (criticality <= 4) return "LOW";
        if (criticality <= 9) return "MEDIUM";
        if (criticality <= 15) return "HIGH";
        return "CRITICAL";
    }

    private static int thresholdMax(Map<?, ?> thresholds, String key, int def) {
        Object v = thresholds.get(key);
        if (v instanceof Map<?, ?> m) {
            Object max = m.get("max");
            if (max instanceof Number n) return n.intValue();
        }
        return def;
    }
    private static void applySeverity(List<Predicate> ps, jakarta.persistence.criteria.CriteriaBuilder cb, jakarta.persistence.criteria.Path<Integer> path, String severity) {
        String s = severity.trim().toUpperCase();
        switch (s) {
            case "LOW" -> ps.add(cb.le(path, 4));
            case "MEDIUM" -> { ps.add(cb.ge(path, 5)); ps.add(cb.le(path, 9)); }
            case "HIGH" -> { ps.add(cb.ge(path, 10)); ps.add(cb.le(path, 15)); }
            case "CRITICAL" -> ps.add(cb.ge(path, 16));
            default -> throw new ValidationException("severity", "invalide");
        }
    }
}
