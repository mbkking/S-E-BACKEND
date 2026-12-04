// Service applicatif M7 : evaluations, criteres OCDE-CAD, constats et recommandations.
package com.ong.se.evaluation.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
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
import com.ong.se.evaluation.api.dto.AssignRecommendationRequest;
import com.ong.se.evaluation.api.dto.CreateEvaluationRequest;
import com.ong.se.evaluation.api.dto.CreateRecommendationRequest;
import com.ong.se.evaluation.api.dto.CriterionRequest;
import com.ong.se.evaluation.api.dto.CriterionView;
import com.ong.se.evaluation.api.dto.EvaluationView;
import com.ong.se.evaluation.api.dto.EvidenceRequest;
import com.ong.se.evaluation.api.dto.EvidenceView;
import com.ong.se.evaluation.api.dto.FindingRequest;
import com.ong.se.evaluation.api.dto.FindingView;
import com.ong.se.evaluation.api.dto.MethodRequest;
import com.ong.se.evaluation.api.dto.MethodView;
import com.ong.se.evaluation.api.dto.QuestionRequest;
import com.ong.se.evaluation.api.dto.QuestionView;
import com.ong.se.evaluation.api.dto.RecommendationProgressRequest;
import com.ong.se.evaluation.api.dto.RecommendationUpdateView;
import com.ong.se.evaluation.api.dto.RecommendationView;
import com.ong.se.evaluation.api.dto.UpdateEvaluationRequest;
import com.ong.se.evaluation.api.dto.UpdateRecommendationRequest;
import com.ong.se.evaluation.domain.Evaluation;
import com.ong.se.evaluation.domain.EvaluationCriterion;
import com.ong.se.evaluation.domain.EvaluationFinding;
import com.ong.se.evaluation.domain.EvaluationFindingEvidence;
import com.ong.se.evaluation.domain.EvaluationMethod;
import com.ong.se.evaluation.domain.EvaluationQuestion;
import com.ong.se.evaluation.domain.EvaluationStatus;
import com.ong.se.evaluation.domain.EvaluationType;
import com.ong.se.evaluation.domain.OecdCriterion;
import com.ong.se.evaluation.domain.Recommendation;
import com.ong.se.evaluation.domain.RecommendationPriority;
import com.ong.se.evaluation.domain.RecommendationStatus;
import com.ong.se.evaluation.domain.RecommendationUpdate;
import com.ong.se.evaluation.infrastructure.EvaluationCriterionRepository;
import com.ong.se.evaluation.infrastructure.EvaluationFindingEvidenceRepository;
import com.ong.se.evaluation.infrastructure.EvaluationFindingRepository;
import com.ong.se.evaluation.infrastructure.EvaluationMethodRepository;
import com.ong.se.evaluation.infrastructure.EvaluationQuestionRepository;
import com.ong.se.evaluation.infrastructure.EvaluationRepository;
import com.ong.se.evaluation.infrastructure.RecommendationRepository;
import com.ong.se.evaluation.infrastructure.RecommendationUpdateRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class EvaluationService {
    private static final String NOT_FOUND = "Ressource introuvable.";
    private final EvaluationRepository evaluationRepository;
    private final EvaluationCriterionRepository criterionRepository;
    private final EvaluationQuestionRepository questionRepository;
    private final EvaluationMethodRepository methodRepository;
    private final EvaluationFindingRepository findingRepository;
    private final EvaluationFindingEvidenceRepository evidenceRepository;
    private final RecommendationRepository recommendationRepository;
    private final RecommendationUpdateRepository recommendationUpdateRepository;
    private final ProjectRefRepository projectRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;

    public EvaluationService(EvaluationRepository evaluationRepository, EvaluationCriterionRepository criterionRepository,
            EvaluationQuestionRepository questionRepository, EvaluationMethodRepository methodRepository,
            EvaluationFindingRepository findingRepository, EvaluationFindingEvidenceRepository evidenceRepository,
            RecommendationRepository recommendationRepository, RecommendationUpdateRepository recommendationUpdateRepository,
            ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService) {
        this.evaluationRepository = evaluationRepository;
        this.criterionRepository = criterionRepository;
        this.questionRepository = questionRepository;
        this.methodRepository = methodRepository;
        this.findingRepository = findingRepository;
        this.evidenceRepository = evidenceRepository;
        this.recommendationRepository = recommendationRepository;
        this.recommendationUpdateRepository = recommendationUpdateRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.scopeGuard = scopeGuard;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<EvaluationView> list(AuthenticatedUser actor, UUID projectId, String type, String status, LocalDate from, LocalDate to, Pageable pageable) {
        if (projectId != null) scopeGuard.requireProject(actor.userId(), projectId);
        Specification<Evaluation> spec = (root, query, cb) -> {
            java.util.List<Predicate> ps = new java.util.ArrayList<>();
            if (projectId != null) ps.add(cb.equal(root.get("project").get("id"), projectId));
            if (type != null && !type.isBlank()) ps.add(cb.equal(root.get("type"), parseType(type)));
            if (status != null && !status.isBlank()) ps.add(cb.equal(root.get("status"), parseStatus(status)));
            if (from != null) ps.add(cb.greaterThanOrEqualTo(root.get("plannedStart"), from));
            if (to != null) ps.add(cb.lessThanOrEqualTo(root.get("plannedEnd"), to));
            return ps.isEmpty() ? cb.conjunction() : cb.and(ps.toArray(new Predicate[0]));
        };
        return evaluationRepository.findAll(spec, pageable).map(this::toView);
    }

    @Transactional
    public EvaluationView create(AuthenticatedUser actor, CreateEvaluationRequest req, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), req.projectId());
        var project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Evaluation e = new Evaluation(project, parseType(req.type()), req.title().trim());
        e.setPlannedStart(req.plannedStart());
        e.setPlannedEnd(req.plannedEnd());
        e.setScope(req.scope());
        if (req.leadEvaluatorId() != null) e.setLeadEvaluator(userRepository.findById(req.leadEvaluatorId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        e.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        evaluationRepository.save(e);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_CREATED", AuditService.OUTCOME_SUCCESS, null, "Evaluation", e.getId().toString(), ip, ua);
        return toView(e);
    }

    @Transactional(readOnly = true)
    public EvaluationView get(AuthenticatedUser actor, UUID evaluationId) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        return toView(e);
    }

    @Transactional
    public EvaluationView update(AuthenticatedUser actor, UUID evaluationId, UpdateEvaluationRequest req, String ip, String ua) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        if (e.getStatus() == EvaluationStatus.APPROVED || e.getStatus() == EvaluationStatus.PUBLISHED)
            throw new ApiException(ErrorCode.CONFLICT, "Evaluation non modifiable apres approbation");
        if (req.type() != null) e.setType(parseType(req.type()));
        if (req.title() != null && !req.title().isBlank()) e.setTitle(req.title().trim());
        if (req.plannedStart() != null) e.setPlannedStart(req.plannedStart());
        if (req.plannedEnd() != null) e.setPlannedEnd(req.plannedEnd());
        if (req.scope() != null) e.setScope(req.scope());
        if (req.leadEvaluatorId() != null) e.setLeadEvaluator(userRepository.findById(req.leadEvaluatorId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        evaluationRepository.save(e);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_UPDATED", AuditService.OUTCOME_SUCCESS, null, "Evaluation", e.getId().toString(), ip, ua);
        return toView(e);
    }

    @Transactional
    public CriterionView addCriterion(AuthenticatedUser actor, UUID evaluationId, CriterionRequest req, String ip, String ua) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        OecdCriterion criterion = parseCriterion(req.criterion());
        criterionRepository.findByEvaluationId(e.getId()).stream().filter(c -> c.getCriterion() == criterion).findFirst().ifPresent(c -> { throw new ApiException(ErrorCode.CONFLICT, "Critere deja present"); });
        EvaluationCriterion c = new EvaluationCriterion(e, criterion);
        c.setAnalysis(req.analysis());
        c.setRating(req.rating());
        criterionRepository.save(c);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_CRITERION_CREATED", AuditService.OUTCOME_SUCCESS, null, "EvaluationCriterion", c.getId().toString(), ip, ua);
        return toCriterionView(c);
    }

    @Transactional(readOnly = true)
    public List<CriterionView> listCriteria(AuthenticatedUser actor, UUID evaluationId) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        return criterionRepository.findByEvaluationId(e.getId()).stream().map(this::toCriterionView).toList();
    }

    @Transactional
    public CriterionView updateCriterion(AuthenticatedUser actor, UUID criterionId, CriterionRequest req, String ip, String ua) {
        EvaluationCriterion c = criterionRepository.findById(criterionId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, c.getEvaluation().getId());
        if (req.analysis() != null) c.setAnalysis(req.analysis());
        if (req.rating() != null) c.setRating(req.rating());
        criterionRepository.save(c);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_CRITERION_UPDATED", AuditService.OUTCOME_SUCCESS, null, "EvaluationCriterion", c.getId().toString(), ip, ua);
        return toCriterionView(c);
    }

    @Transactional
    public QuestionView addQuestion(AuthenticatedUser actor, UUID evaluationId, QuestionRequest req, String ip, String ua) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        EvaluationQuestion q = new EvaluationQuestion(e, req.questionText().trim());
        if (req.criterion() != null && !req.criterion().isBlank()) q.setCriterion(parseCriterion(req.criterion()));
        questionRepository.save(q);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_QUESTION_CREATED", AuditService.OUTCOME_SUCCESS, null, "EvaluationQuestion", q.getId().toString(), ip, ua);
        return new QuestionView(q.getId(), e.getId(), q.getQuestionText(), q.getCriterion() == null ? null : q.getCriterion().name());
    }

    @Transactional
    public MethodView addMethod(AuthenticatedUser actor, UUID evaluationId, MethodRequest req, String ip, String ua) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        EvaluationMethod m = new EvaluationMethod(e, req.method().trim());
        m.setSampling(req.sampling());
        methodRepository.save(m);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_METHOD_CREATED", AuditService.OUTCOME_SUCCESS, null, "EvaluationMethod", m.getId().toString(), ip, ua);
        return new MethodView(m.getId(), e.getId(), m.getMethod(), m.getSampling());
    }

    @Transactional
    public FindingView addFinding(AuthenticatedUser actor, UUID evaluationId, FindingRequest req, String ip, String ua) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        EvaluationFinding f = new EvaluationFinding(e, req.findingText().trim());
        if (req.criterion() != null && !req.criterion().isBlank()) f.setCriterion(parseCriterion(req.criterion()));
        if (req.questionId() != null) {
            EvaluationQuestion q = questionRepository.findById(req.questionId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
            if (!q.getEvaluation().getId().equals(e.getId())) throw new ApiException(ErrorCode.BAD_REQUEST, "Question hors evaluation");
            f.setQuestion(q);
        }
        findingRepository.save(f);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_FINDING_CREATED", AuditService.OUTCOME_SUCCESS, null, "EvaluationFinding", f.getId().toString(), ip, ua);
        return toFindingView(f);
    }

    @Transactional
    public EvidenceView addEvidence(AuthenticatedUser actor, UUID findingId, EvidenceRequest req, String ip, String ua) {
        EvaluationFinding f = findingRepository.findById(findingId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, f.getEvaluation().getId());
        EvaluationFindingEvidence ev = new EvaluationFindingEvidence(f, req.documentId());
        ev.setNote(req.note());
        evidenceRepository.save(ev);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_EVIDENCE_CREATED", AuditService.OUTCOME_SUCCESS, null, "EvaluationFindingEvidence", ev.getId().toString(), ip, ua);
        return new EvidenceView(ev.getId(), f.getId(), ev.getDocumentId(), ev.getNote());
    }

    @Transactional(readOnly = true)
    public List<QuestionView> listQuestions(AuthenticatedUser actor, UUID evaluationId) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        return questionRepository.findByEvaluationId(e.getId()).stream().map(q -> new QuestionView(q.getId(), e.getId(), q.getQuestionText(), q.getCriterion() == null ? null : q.getCriterion().name())).toList();
    }

    @Transactional
    public QuestionView updateQuestion(AuthenticatedUser actor, UUID questionId, QuestionRequest req, String ip, String ua) {
        EvaluationQuestion q = questionRepository.findById(questionId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, q.getEvaluation().getId());
        if (req.questionText() != null && !req.questionText().isBlank()) q.setQuestionText(req.questionText().trim());
        if (req.criterion() != null && !req.criterion().isBlank()) q.setCriterion(parseCriterion(req.criterion()));
        questionRepository.save(q);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_QUESTION_UPDATED", AuditService.OUTCOME_SUCCESS, null, "EvaluationQuestion", q.getId().toString(), ip, ua);
        return new QuestionView(q.getId(), q.getEvaluation().getId(), q.getQuestionText(), q.getCriterion() == null ? null : q.getCriterion().name());
    }

    @Transactional
    public void deleteQuestion(AuthenticatedUser actor, UUID questionId, String ip, String ua) {
        EvaluationQuestion q = questionRepository.findById(questionId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, q.getEvaluation().getId());
        questionRepository.delete(q);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_QUESTION_DELETED", AuditService.OUTCOME_SUCCESS, null, "EvaluationQuestion", questionId.toString(), ip, ua);
    }

    @Transactional(readOnly = true)
    public List<MethodView> listMethods(AuthenticatedUser actor, UUID evaluationId) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        return methodRepository.findByEvaluationId(e.getId()).stream().map(m -> new MethodView(m.getId(), e.getId(), m.getMethod(), m.getSampling())).toList();
    }

    @Transactional
    public MethodView updateMethod(AuthenticatedUser actor, UUID methodId, MethodRequest req, String ip, String ua) {
        EvaluationMethod m = methodRepository.findById(methodId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, m.getEvaluation().getId());
        if (req.method() != null && !req.method().isBlank()) m.setMethod(req.method().trim());
        if (req.sampling() != null) m.setSampling(req.sampling());
        methodRepository.save(m);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_METHOD_UPDATED", AuditService.OUTCOME_SUCCESS, null, "EvaluationMethod", m.getId().toString(), ip, ua);
        return new MethodView(m.getId(), m.getEvaluation().getId(), m.getMethod(), m.getSampling());
    }

    @Transactional
    public void deleteMethod(AuthenticatedUser actor, UUID methodId, String ip, String ua) {
        EvaluationMethod m = methodRepository.findById(methodId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, m.getEvaluation().getId());
        methodRepository.delete(m);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_METHOD_DELETED", AuditService.OUTCOME_SUCCESS, null, "EvaluationMethod", methodId.toString(), ip, ua);
    }

    @Transactional(readOnly = true)
    public List<FindingView> listFindings(AuthenticatedUser actor, UUID evaluationId) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        return findingRepository.findByEvaluationId(e.getId()).stream().map(this::toFindingView).toList();
    }

    @Transactional
    public FindingView updateFinding(AuthenticatedUser actor, UUID findingId, FindingRequest req, String ip, String ua) {
        EvaluationFinding f = findingRepository.findById(findingId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, f.getEvaluation().getId());
        if (req.findingText() != null && !req.findingText().isBlank()) f.setFindingText(req.findingText().trim());
        if (req.criterion() != null && !req.criterion().isBlank()) f.setCriterion(parseCriterion(req.criterion()));
        if (req.questionId() != null) {
            EvaluationQuestion q = questionRepository.findById(req.questionId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
            if (!q.getEvaluation().getId().equals(f.getEvaluation().getId())) throw new ApiException(ErrorCode.BAD_REQUEST, "Question hors evaluation");
            f.setQuestion(q);
        }
        findingRepository.save(f);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_FINDING_UPDATED", AuditService.OUTCOME_SUCCESS, null, "EvaluationFinding", f.getId().toString(), ip, ua);
        return toFindingView(f);
    }

    @Transactional
    public void deleteFinding(AuthenticatedUser actor, UUID findingId, String ip, String ua) {
        EvaluationFinding f = findingRepository.findById(findingId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, f.getEvaluation().getId());
        findingRepository.delete(f);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_FINDING_DELETED", AuditService.OUTCOME_SUCCESS, null, "EvaluationFinding", findingId.toString(), ip, ua);
    }

    @Transactional(readOnly = true)
    public List<EvidenceView> listEvidence(AuthenticatedUser actor, UUID findingId) {
        EvaluationFinding f = findingRepository.findById(findingId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, f.getEvaluation().getId());
        return evidenceRepository.findByFindingId(f.getId()).stream().map(ev -> new EvidenceView(ev.getId(), f.getId(), ev.getDocumentId(), ev.getNote())).toList();
    }

    @Transactional
    public void deleteEvidence(AuthenticatedUser actor, UUID evidenceId, String ip, String ua) {
        EvaluationFindingEvidence ev = evidenceRepository.findById(evidenceId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, ev.getFinding().getEvaluation().getId());
        evidenceRepository.delete(ev);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_EVIDENCE_DELETED", AuditService.OUTCOME_SUCCESS, null, "EvaluationFindingEvidence", evidenceId.toString(), ip, ua);
    }

    @Transactional(readOnly = true)
    public List<RecommendationView> listRecommendationsTransversal(AuthenticatedUser actor, UUID projectId, String status) {
        List<Recommendation> items;
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
            items = recommendationRepository.findByEvaluation_Project_Id(projectId);
        } else {
            // limit to actor-scoped projects via evaluations is not directly available; return empty unless projectId provided
            items = List.of();
        }
        if (status != null && !status.isBlank()) {
            RecommendationStatus st = parseRecommendationStatus(status);
            items = items.stream().filter(r -> r.getStatus() == st).toList();
        }
        return items.stream().map(this::toRecommendationView).toList();
    }

    @Transactional
    public RecommendationView createRecommendation(AuthenticatedUser actor, UUID evaluationId, CreateRecommendationRequest req, String ip, String ua) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        Recommendation r = new Recommendation(e, req.title().trim());
        if (req.criterion() != null && !req.criterion().isBlank()) r.setCriterion(parseCriterion(req.criterion()));
        r.setDescription(req.description());
        if (req.priority() != null && !req.priority().isBlank()) r.setPriority(parsePriority(req.priority()));
        if (req.ownerId() != null) r.setOwner(userRepository.findById(req.ownerId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        r.setDueDate(req.dueDate());
        recommendationRepository.save(r);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RECOMMENDATION_CREATED", AuditService.OUTCOME_SUCCESS, null, "Recommendation", r.getId().toString(), ip, ua);
        return toRecommendationView(r);
    }

    @Transactional(readOnly = true)
    public List<RecommendationView> listRecommendations(AuthenticatedUser actor, UUID evaluationId) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        return recommendationRepository.findByEvaluationId(e.getId()).stream().map(this::toRecommendationView).toList();
    }

    @Transactional(readOnly = true)
    public RecommendationView getRecommendation(AuthenticatedUser actor, UUID recommendationId) {
        Recommendation r = requireRecommendation(actor, recommendationId);
        return toRecommendationView(r);
    }

    @Transactional
    public RecommendationView updateRecommendation(AuthenticatedUser actor, UUID recommendationId, UpdateRecommendationRequest req, String ip, String ua) {
        Recommendation r = requireRecommendation(actor, recommendationId);
        if (r.getStatus() == RecommendationStatus.VERIFIED || r.getStatus() == RecommendationStatus.CANCELLED)
            throw new ApiException(ErrorCode.CONFLICT, "Recommandation cloturee");
        if (req.title() != null && !req.title().isBlank()) r.setTitle(req.title().trim());
        if (req.description() != null) r.setDescription(req.description());
        if (req.priority() != null && !req.priority().isBlank()) r.setPriority(parsePriority(req.priority()));
        if (req.ownerId() != null) r.setOwner(userRepository.findById(req.ownerId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        if (req.dueDate() != null) r.setDueDate(req.dueDate());
        recommendationRepository.save(r);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RECOMMENDATION_UPDATED", AuditService.OUTCOME_SUCCESS, null, "Recommendation", r.getId().toString(), ip, ua);
        return toRecommendationView(r);
    }

    @Transactional
    public RecommendationView assignRecommendation(AuthenticatedUser actor, UUID recommendationId, AssignRecommendationRequest req, String ip, String ua) {
        Recommendation r = requireRecommendation(actor, recommendationId);
        r.setOwner(userRepository.findById(req.ownerId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        r.setDueDate(req.dueDate());
        recommendationRepository.save(r);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RECOMMENDATION_ASSIGNED", AuditService.OUTCOME_SUCCESS, null, "Recommendation", r.getId().toString(), ip, ua);
        return toRecommendationView(r);
    }

    @Transactional
    public RecommendationUpdateView progressRecommendation(AuthenticatedUser actor, UUID recommendationId, RecommendationProgressRequest req, String ip, String ua) {
        Recommendation r = requireRecommendation(actor, recommendationId);
        if (r.getStatus() == RecommendationStatus.VERIFIED || r.getStatus() == RecommendationStatus.CANCELLED)
            throw new ApiException(ErrorCode.CONFLICT, "Recommandation cloturee");
        RecommendationUpdate u = new RecommendationUpdate(r);
        u.setProgressComment(req.progressComment());
        u.setProgressPercent(req.progressPercent());
        if (req.status() != null && !req.status().isBlank()) {
            RecommendationStatus st = parseRecommendationStatus(req.status());
            u.setStatus(st);
            r.setStatus(st);
        }
        u.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        recommendationUpdateRepository.save(u);
        recommendationRepository.save(r);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RECOMMENDATION_PROGRESS", AuditService.OUTCOME_SUCCESS, null, "Recommendation", r.getId().toString(), ip, ua);
        return new RecommendationUpdateView(u.getId(), u.getProgressComment(), u.getProgressPercent(), u.getStatus() == null ? null : u.getStatus().name(), u.getCreatedBy() == null ? null : u.getCreatedBy().getId(), u.getCreatedAt());
    }

    @Transactional
    public RecommendationView verifyRecommendation(AuthenticatedUser actor, UUID recommendationId, String ip, String ua) {
        Recommendation r = requireRecommendation(actor, recommendationId);
        r.setStatus(RecommendationStatus.VERIFIED);
        r.setVerifiedAt(Instant.now());
        r.setVerifiedBy(userRepository.findById(actor.userId()).orElse(null));
        recommendationRepository.save(r);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RECOMMENDATION_VERIFIED", AuditService.OUTCOME_SUCCESS, null, "Recommendation", r.getId().toString(), ip, ua);
        return toRecommendationView(r);
    }

    @Transactional
    public EvaluationView submit(AuthenticatedUser actor, UUID evaluationId, String ip, String ua) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        if (e.getStatus() != EvaluationStatus.PLANNED && e.getStatus() != EvaluationStatus.DRAFT)
            throw new ApiException(ErrorCode.CONFLICT, "Statut evaluation incompatible");
        e.setStatus(EvaluationStatus.SUBMITTED);
        e.setSubmittedAt(Instant.now());
        evaluationRepository.save(e);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_SUBMITTED", AuditService.OUTCOME_SUCCESS, null, "Evaluation", e.getId().toString(), ip, ua);
        return toView(e);
    }

    @Transactional
    public EvaluationView approve(AuthenticatedUser actor, UUID evaluationId, String ip, String ua) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        if (e.getStatus() != EvaluationStatus.SUBMITTED)
            throw new ApiException(ErrorCode.CONFLICT, "Statut evaluation incompatible");
        e.setStatus(EvaluationStatus.APPROVED);
        e.setApprovedAt(Instant.now());
        evaluationRepository.save(e);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_APPROVED", AuditService.OUTCOME_SUCCESS, null, "Evaluation", e.getId().toString(), ip, ua);
        return toView(e);
    }

    @Transactional
    public EvaluationView publish(AuthenticatedUser actor, UUID evaluationId, String ip, String ua) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        if (e.getStatus() != EvaluationStatus.APPROVED)
            throw new ApiException(ErrorCode.CONFLICT, "Statut evaluation incompatible");
        e.setStatus(EvaluationStatus.PUBLISHED);
        e.setPublishedAt(Instant.now());
        evaluationRepository.save(e);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "EVALUATION_PUBLISHED", AuditService.OUTCOME_SUCCESS, null, "Evaluation", e.getId().toString(), ip, ua);
        return toView(e);
    }

    @Transactional(readOnly = true)
    public byte[] export(AuthenticatedUser actor, UUID evaluationId, String format) {
        Evaluation e = requireEvaluation(actor, evaluationId);
        String fmt = format == null ? "json" : format.toLowerCase();
        if ("json".equals(fmt)) {
            String json = "{\"id\":\"" + e.getId() + "\",\"projectId\":\"" + e.getProject().getId() + "\",\"type\":\"" + e.getType() + "\",\"status\":\"" + e.getStatus() + "\",\"title\":\"" + escape(e.getTitle()) + "\",\"versionNumber\":" + e.getVersionNumber() + "}";
            return json.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
        if ("csv".equals(fmt)) {
            String csv = "id,projectId,type,status,title,versionNumber\n" + e.getId() + "," + e.getProject().getId() + "," + e.getType() + "," + e.getStatus() + ",\"" + escape(e.getTitle()) + "\"," + e.getVersionNumber() + "\n";
            return csv.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
        throw new ApiException(ErrorCode.BAD_REQUEST, "Format export non supporte en MVP (json/csv)");
    }

    private Evaluation requireEvaluation(AuthenticatedUser actor, UUID evaluationId) {
        Evaluation e = evaluationRepository.findById(evaluationId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), e.getProject().getId());
        return e;
    }

    private Recommendation requireRecommendation(AuthenticatedUser actor, UUID recommendationId) {
        Recommendation r = recommendationRepository.findById(recommendationId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), r.getEvaluation().getProject().getId());
        return r;
    }

    private EvaluationView toView(Evaluation e) {
        return new EvaluationView(e.getId(), e.getProject().getId(), e.getType().name(), e.getTitle(), e.getStatus().name(), e.getPlannedStart(), e.getPlannedEnd(), e.getLeadEvaluator() == null ? null : e.getLeadEvaluator().getId(), e.getScope(), e.getSubmittedAt(), e.getApprovedAt(), e.getPublishedAt(), e.getVersionNumber(), e.getCreatedAt());
    }

    private CriterionView toCriterionView(EvaluationCriterion c) {
        return new CriterionView(c.getId(), c.getEvaluation().getId(), c.getCriterion().name(), c.getAnalysis(), c.getRating());
    }

    private FindingView toFindingView(EvaluationFinding f) {
        return new FindingView(f.getId(), f.getEvaluation().getId(), f.getCriterion() == null ? null : f.getCriterion().name(), f.getQuestion() == null ? null : f.getQuestion().getId(), f.getFindingText());
    }

    private RecommendationView toRecommendationView(Recommendation r) {
        return new RecommendationView(r.getId(), r.getEvaluation().getId(), r.getCriterion() == null ? null : r.getCriterion().name(), r.getTitle(), r.getDescription(), r.getPriority().name(), r.getOwner() == null ? null : r.getOwner().getId(), r.getDueDate(), r.getStatus().name(), r.getVerifiedAt(), r.getVerifiedBy() == null ? null : r.getVerifiedBy().getId(), r.getCreatedAt());
    }

    private static EvaluationType parseType(String value) {
        try { return EvaluationType.valueOf(value.trim().toUpperCase()); } catch (Exception ex) { throw new ValidationException("type", "invalide"); }
    }
    private static EvaluationStatus parseStatus(String value) {
        try { return EvaluationStatus.valueOf(value.trim().toUpperCase()); } catch (Exception ex) { throw new ValidationException("status", "invalide"); }
    }
    private static OecdCriterion parseCriterion(String value) {
        if (value == null || value.isBlank()) throw new ValidationException("criterion", "requis");
        try { return OecdCriterion.valueOf(value.trim().toUpperCase()); } catch (Exception ex) { throw new ValidationException("criterion", "invalide"); }
    }
    private static RecommendationPriority parsePriority(String value) {
        try { return RecommendationPriority.valueOf(value.trim().toUpperCase()); } catch (Exception ex) { throw new ValidationException("priority", "invalide"); }
    }
    private static RecommendationStatus parseRecommendationStatus(String value) {
        try { return RecommendationStatus.valueOf(value.trim().toUpperCase()); } catch (Exception ex) { throw new ValidationException("status", "invalide"); }
    }
    private static String escape(String v) { return v == null ? "" : v.replace("\\", "\\\\").replace("\"", "\\\""); }
}
