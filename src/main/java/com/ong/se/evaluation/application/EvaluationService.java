// Service applicatif M7 : evaluations, equipe, criteres, questions, methodes,
// constats, preuves, recommandations et workflow de validation/publication.
package com.ong.se.evaluation.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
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
import com.ong.se.evaluation.api.dto.AssignRecommendationRequest;
import com.ong.se.evaluation.api.dto.CreateEvaluationRequest;
import com.ong.se.evaluation.api.dto.CreateRecommendationRequest;
import com.ong.se.evaluation.api.dto.CriterionRequest;
import com.ong.se.evaluation.api.dto.CriterionView;
import com.ong.se.evaluation.api.dto.EvaluationEvaluatorRequest;
import com.ong.se.evaluation.api.dto.EvaluationEvaluatorView;
import com.ong.se.evaluation.api.dto.EvaluationHistoryView;
import com.ong.se.evaluation.api.dto.EvaluationReportVersionView;
import com.ong.se.evaluation.api.dto.EvaluationReportView;
import com.ong.se.evaluation.api.dto.EvaluationView;
import com.ong.se.evaluation.api.dto.EvidenceRequest;
import com.ong.se.evaluation.api.dto.EvidenceView;
import com.ong.se.evaluation.api.dto.FindingRequest;
import com.ong.se.evaluation.api.dto.FindingView;
import com.ong.se.evaluation.api.dto.MethodRequest;
import com.ong.se.evaluation.api.dto.MethodView;
import com.ong.se.evaluation.api.dto.QuestionRequest;
import com.ong.se.evaluation.api.dto.QuestionResponseRequest;
import com.ong.se.evaluation.api.dto.QuestionView;
import com.ong.se.evaluation.api.dto.RecommendationCancelRequest;
import com.ong.se.evaluation.api.dto.RecommendationCloseRequest;
import com.ong.se.evaluation.api.dto.RecommendationImplementRequest;
import com.ong.se.evaluation.api.dto.RecommendationProgressRequest;
import com.ong.se.evaluation.api.dto.RecommendationSummaryView;
import com.ong.se.evaluation.api.dto.RecommendationUpdateView;
import com.ong.se.evaluation.api.dto.RecommendationVerifyRequest;
import com.ong.se.evaluation.api.dto.RecommendationView;
import com.ong.se.evaluation.api.dto.UpdateEvaluationRequest;
import com.ong.se.evaluation.api.dto.UpdateRecommendationRequest;
import com.ong.se.evaluation.domain.Evaluation;
import com.ong.se.evaluation.domain.EvaluationCriterion;
import com.ong.se.evaluation.domain.EvaluationEvaluator;
import com.ong.se.evaluation.domain.EvaluationEvaluatorRole;
import com.ong.se.evaluation.domain.EvaluationFinding;
import com.ong.se.evaluation.domain.EvaluationFindingEvidence;
import com.ong.se.evaluation.domain.EvaluationHistory;
import com.ong.se.evaluation.domain.EvaluationMethod;
import com.ong.se.evaluation.domain.EvaluationQuestion;
import com.ong.se.evaluation.domain.EvaluationReportVersion;
import com.ong.se.evaluation.domain.EvaluationResponseType;
import com.ong.se.evaluation.domain.EvaluationStatus;
import com.ong.se.evaluation.domain.EvaluationType;
import com.ong.se.evaluation.domain.FindingImportance;
import com.ong.se.evaluation.domain.OecdCriterion;
import com.ong.se.evaluation.domain.Recommendation;
import com.ong.se.evaluation.domain.RecommendationPriority;
import com.ong.se.evaluation.domain.RecommendationStatus;
import com.ong.se.evaluation.domain.RecommendationUpdate;
import com.ong.se.evaluation.infrastructure.EvaluationCriterionRepository;
import com.ong.se.evaluation.infrastructure.EvaluationEvaluatorRepository;
import com.ong.se.evaluation.infrastructure.EvaluationFindingEvidenceRepository;
import com.ong.se.evaluation.infrastructure.EvaluationFindingRepository;
import com.ong.se.evaluation.infrastructure.EvaluationHistoryRepository;
import com.ong.se.evaluation.infrastructure.EvaluationMethodRepository;
import com.ong.se.evaluation.infrastructure.EvaluationQuestionRepository;
import com.ong.se.evaluation.infrastructure.EvaluationReportVersionRepository;
import com.ong.se.evaluation.infrastructure.EvaluationRepository;
import com.ong.se.evaluation.infrastructure.RecommendationRepository;
import com.ong.se.evaluation.infrastructure.RecommendationUpdateRepository;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectShareRepository;

import jakarta.persistence.criteria.Predicate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class EvaluationService {
    private static final String NOT_FOUND = "Ressource introuvable.";
    private static final Set<EvaluationStatus> EDITABLE_STATUSES = Set.of(EvaluationStatus.PLANNED,
            EvaluationStatus.DRAFT);
    private static final Set<RecommendationStatus> TERMINAL_RECOMMENDATION_STATUSES = Set.of(
            RecommendationStatus.CLOSED, RecommendationStatus.CANCELLED);

    private final EvaluationRepository evaluationRepository;
    private final EvaluationCriterionRepository criterionRepository;
    private final EvaluationQuestionRepository questionRepository;
    private final EvaluationMethodRepository methodRepository;
    private final EvaluationFindingRepository findingRepository;
    private final EvaluationFindingEvidenceRepository evidenceRepository;
    private final EvaluationEvaluatorRepository evaluatorRepository;
    private final EvaluationHistoryRepository historyRepository;
    private final EvaluationReportVersionRepository reportVersionRepository;
    private final RecommendationRepository recommendationRepository;
    private final RecommendationUpdateRepository recommendationUpdateRepository;
    private final ProjectRefRepository projectRepository;
    private final ProjectShareRepository projectShareRepository;
    private final UserRepository userRepository;
    private final UserRoleAssignmentRepository assignmentRepository;
    private final ScopeGuard scopeGuard;
    private final PermissionEvaluator permissionEvaluator;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    private final com.ong.se.document.application.EvidenceGuard evidenceGuard;

    public EvaluationService(EvaluationRepository evaluationRepository,
            EvaluationCriterionRepository criterionRepository,
            EvaluationQuestionRepository questionRepository,
            EvaluationMethodRepository methodRepository,
            EvaluationFindingRepository findingRepository,
            EvaluationFindingEvidenceRepository evidenceRepository,
            EvaluationEvaluatorRepository evaluatorRepository,
            EvaluationHistoryRepository historyRepository,
            EvaluationReportVersionRepository reportVersionRepository,
            RecommendationRepository recommendationRepository,
            RecommendationUpdateRepository recommendationUpdateRepository,
            ProjectRefRepository projectRepository,
            ProjectShareRepository projectShareRepository,
            UserRepository userRepository,
            UserRoleAssignmentRepository assignmentRepository,
            ScopeGuard scopeGuard,
            PermissionEvaluator permissionEvaluator,
            AuditService auditService,
            ObjectMapper objectMapper,
            com.ong.se.document.application.EvidenceGuard evidenceGuard) {
        this.evidenceGuard = evidenceGuard;
        this.evaluationRepository = evaluationRepository;
        this.criterionRepository = criterionRepository;
        this.questionRepository = questionRepository;
        this.methodRepository = methodRepository;
        this.findingRepository = findingRepository;
        this.evidenceRepository = evidenceRepository;
        this.evaluatorRepository = evaluatorRepository;
        this.historyRepository = historyRepository;
        this.reportVersionRepository = reportVersionRepository;
        this.recommendationRepository = recommendationRepository;
        this.recommendationUpdateRepository = recommendationUpdateRepository;
        this.projectRepository = projectRepository;
        this.projectShareRepository = projectShareRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.scopeGuard = scopeGuard;
        this.permissionEvaluator = permissionEvaluator;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    // ------------------------------------------------------------------
    // Evaluations
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<EvaluationView> list(AuthenticatedUser actor, UUID projectId, String type, String status,
            LocalDate from, LocalDate to, Pageable pageable) {
        Set<UUID> accessible = accessibleProjectIds(actor.userId());
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
            accessible = Set.of(projectId);
        }
        if (accessible.isEmpty()) {
            return Page.empty(pageable);
        }
        Set<UUID> scope = accessible;
        Specification<Evaluation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(root.get("project").get("id").in(scope));
            if (type != null && !type.isBlank()) {
                predicates.add(cb.equal(root.get("type"), parseType(type)));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), parseStatus(status)));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("plannedStart"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("plannedEnd"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return evaluationRepository.findAll(spec, pageable).map(this::toView);
    }

    @Transactional
    public EvaluationView create(AuthenticatedUser actor, CreateEvaluationRequest req, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), req.projectId());
        ProjectRef project = projectRepository.findById(req.projectId())
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        validatePeriod(req.plannedStart(), req.plannedEnd(), "planned");
        validatePeriod(req.actualStart(), req.actualEnd(), "actual");
        Evaluation evaluation = new Evaluation(project, parseType(req.type()), requireNonBlank(req.title(), "title"));
        evaluation.setObjective(trimToNull(req.objective()));
        evaluation.setMethodology(trimToNull(req.methodology()));
        evaluation.setPlannedStart(req.plannedStart());
        evaluation.setPlannedEnd(req.plannedEnd());
        evaluation.setActualStart(req.actualStart());
        evaluation.setActualEnd(req.actualEnd());
        evaluation.setScope(trimToNull(req.scope()));
        if (req.leadEvaluatorId() != null) {
            User lead = requireUser(req.leadEvaluatorId());
            evaluation.setLeadEvaluator(lead);
        }
        evaluation.setCreatedBy(currentUser(actor));
        evaluationRepository.save(evaluation);
        if (evaluation.getLeadEvaluator() != null) {
            upsertEvaluator(evaluation, evaluation.getLeadEvaluator(), EvaluationEvaluatorRole.LEAD, actor);
        }
        recordHistory(evaluation, "CREATED", null, evaluation.getStatus(), "Evaluation creee", actor);
        audit(actor, "EVALUATION_CREATED", "Evaluation", evaluation.getId(), ip, ua);
        return toView(evaluation);
    }

    @Transactional(readOnly = true)
    public EvaluationView get(AuthenticatedUser actor, UUID evaluationId) {
        return toView(requireEvaluation(actor, evaluationId));
    }

    @Transactional
    public EvaluationView update(AuthenticatedUser actor, UUID evaluationId, UpdateEvaluationRequest req,
            String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        requireEditable(evaluation);
        if (req.type() != null && !req.type().isBlank()) {
            evaluation.setType(parseType(req.type()));
        }
        if (req.title() != null) {
            evaluation.setTitle(requireNonBlank(req.title(), "title"));
        }
        if (req.objective() != null) {
            evaluation.setObjective(trimToNull(req.objective()));
        }
        if (req.methodology() != null) {
            evaluation.setMethodology(trimToNull(req.methodology()));
        }
        if (req.scope() != null) {
            evaluation.setScope(trimToNull(req.scope()));
        }
        if (req.plannedStart() != null) {
            evaluation.setPlannedStart(req.plannedStart());
        }
        if (req.plannedEnd() != null) {
            evaluation.setPlannedEnd(req.plannedEnd());
        }
        if (req.actualStart() != null) {
            evaluation.setActualStart(req.actualStart());
        }
        if (req.actualEnd() != null) {
            evaluation.setActualEnd(req.actualEnd());
        }
        if (req.reportDocumentId() != null) {
            evaluation.setReportDocumentId(req.reportDocumentId());
        }
        validatePeriod(evaluation.getPlannedStart(), evaluation.getPlannedEnd(), "planned");
        validatePeriod(evaluation.getActualStart(), evaluation.getActualEnd(), "actual");
        if (req.leadEvaluatorId() != null) {
            User lead = requireUser(req.leadEvaluatorId());
            evaluation.setLeadEvaluator(lead);
            upsertEvaluator(evaluation, lead, EvaluationEvaluatorRole.LEAD, actor);
        }
        evaluationRepository.save(evaluation);
        recordHistory(evaluation, "UPDATED", evaluation.getStatus(), evaluation.getStatus(), "Evaluation modifiee",
                actor);
        audit(actor, "EVALUATION_UPDATED", "Evaluation", evaluation.getId(), ip, ua);
        return toView(evaluation);
    }

    @Transactional
    public EvaluationView start(AuthenticatedUser actor, UUID evaluationId, String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        if (evaluation.getStatus() != EvaluationStatus.PLANNED) {
            throw new ApiException(ErrorCode.CONFLICT, "Seule une evaluation planifiee peut demarrer.");
        }
        EvaluationStatus from = evaluation.getStatus();
        evaluation.setStatus(EvaluationStatus.DRAFT);
        evaluation.setStartedAt(Instant.now());
        if (evaluation.getActualStart() == null) {
            evaluation.setActualStart(LocalDate.now());
        }
        evaluationRepository.save(evaluation);
        recordHistory(evaluation, "STARTED", from, EvaluationStatus.DRAFT, "Evaluation demarree", actor);
        audit(actor, "EVALUATION_STARTED", "Evaluation", evaluation.getId(), ip, ua);
        return toView(evaluation);
    }

    @Transactional
    public EvaluationView submit(AuthenticatedUser actor, UUID evaluationId, String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        if (evaluation.getStatus() != EvaluationStatus.PLANNED && evaluation.getStatus() != EvaluationStatus.DRAFT) {
            throw new ApiException(ErrorCode.CONFLICT, "Statut evaluation incompatible avec la soumission.");
        }
        if (evaluation.getPlannedStart() == null || evaluation.getPlannedEnd() == null) {
            throw new ValidationException("plannedStart", "periode planifiee requise avant soumission");
        }
        if (criterionRepository.findByEvaluationId(evaluation.getId()).isEmpty()) {
            throw new ValidationException("criteria", "au moins un critere est requis avant soumission");
        }
        if (methodRepository.findByEvaluationId(evaluation.getId()).isEmpty()) {
            throw new ValidationException("methods", "au moins une methode est requise avant soumission");
        }
        boolean unansweredRequired = questionRepository.findByEvaluationId(evaluation.getId()).stream()
                .anyMatch(question -> question.isRequired() && question.getRespondedAt() == null);
        if (unansweredRequired) {
            throw new ValidationException("questions", "toutes les questions obligatoires doivent etre renseignees");
        }
        EvaluationStatus from = evaluation.getStatus();
        evaluation.setStatus(EvaluationStatus.SUBMITTED);
        evaluation.setSubmittedAt(Instant.now());
        evaluation.setSubmittedBy(currentUser(actor));
        evaluation.setRejectedAt(null);
        evaluation.setRejectedBy(null);
        evaluation.setRejectionReason(null);
        evaluationRepository.save(evaluation);
        recordHistory(evaluation, "SUBMITTED", from, EvaluationStatus.SUBMITTED, "Evaluation soumise", actor);
        audit(actor, "EVALUATION_SUBMITTED", "Evaluation", evaluation.getId(), ip, ua);
        return toView(evaluation);
    }

    @Transactional
    public EvaluationView approve(AuthenticatedUser actor, UUID evaluationId, String comment, String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        if (evaluation.getStatus() != EvaluationStatus.SUBMITTED) {
            throw new ApiException(ErrorCode.CONFLICT, "Seule une evaluation soumise peut etre approuvee.");
        }
        requireNotSubmitter(actor, evaluation);
        Instant now = Instant.now();
        evaluation.setStatus(EvaluationStatus.APPROVED);
        evaluation.setApprovedAt(now);
        evaluation.setApprovedBy(currentUser(actor));
        evaluation.setValidatedAt(now);
        evaluation.setValidationComment(trimToNull(comment));
        evaluationRepository.save(evaluation);
        recordHistory(evaluation, "APPROVED", EvaluationStatus.SUBMITTED, EvaluationStatus.APPROVED,
                trimToNull(comment), actor);
        audit(actor, "EVALUATION_APPROVED", "Evaluation", evaluation.getId(), ip, ua);
        return toView(evaluation);
    }

    /**
     * Separation des taches (B45) : celui qui a soumis l'evaluation ne l'approuve ni ne la publie.
     * Il peut en revanche la retourner (retrait de sa propre soumission).
     */
    private static void requireNotSubmitter(AuthenticatedUser actor, Evaluation evaluation) {
        if (evaluation.getSubmittedBy() != null && evaluation.getSubmittedBy().getId().equals(actor.userId())) {
            throw new ApiException(ErrorCode.CONFLICT,
                    "Celui qui a soumis l'évaluation ne peut pas l'approuver ni la publier.");
        }
    }

    @Transactional
    public EvaluationView reject(AuthenticatedUser actor, UUID evaluationId, String reason, String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        if (evaluation.getStatus() != EvaluationStatus.SUBMITTED) {
            throw new ApiException(ErrorCode.CONFLICT, "Seule une evaluation soumise peut etre retournee.");
        }
        String rejection = requireNonBlank(reason, "reason");
        Instant now = Instant.now();
        evaluation.setStatus(EvaluationStatus.DRAFT);
        evaluation.setRejectedAt(now);
        evaluation.setRejectedBy(currentUser(actor));
        evaluation.setRejectionReason(rejection);
        evaluationRepository.save(evaluation);
        recordHistory(evaluation, "REJECTED", EvaluationStatus.SUBMITTED, EvaluationStatus.DRAFT, rejection, actor);
        audit(actor, "EVALUATION_REJECTED", "Evaluation", evaluation.getId(), ip, ua);
        return toView(evaluation);
    }

    @Transactional
    public EvaluationView publish(AuthenticatedUser actor, UUID evaluationId, String comment, String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        if (evaluation.getStatus() != EvaluationStatus.APPROVED) {
            throw new ApiException(ErrorCode.CONFLICT, "Seule une evaluation approuvee peut etre publiee.");
        }
        requireNotSubmitter(actor, evaluation);
        EvaluationStatus from = evaluation.getStatus();
        evaluation.setStatus(EvaluationStatus.PUBLISHED);
        evaluation.setPublishedAt(Instant.now());
        evaluation.setPublishedBy(currentUser(actor));
        evaluationRepository.save(evaluation);
        EvaluationReportView report = buildReportInternal(evaluation);
        EvaluationReportVersion version = new EvaluationReportVersion(evaluation, evaluation.getVersionNumber(),
                evaluation.getPublishedBy(), evaluation.getPublishedAt(), evaluation.getReportDocumentId(),
                writeJson(report), trimToNull(comment));
        reportVersionRepository.save(version);
        recordHistory(evaluation, "PUBLISHED", from, EvaluationStatus.PUBLISHED, trimToNull(comment), actor);
        audit(actor, "EVALUATION_PUBLISHED", "Evaluation", evaluation.getId(), ip, ua);
        return toView(evaluation);
    }

    @Transactional(readOnly = true)
    public List<EvaluationHistoryView> history(AuthenticatedUser actor, UUID evaluationId) {
        requireEvaluation(actor, evaluationId);
        return historyRepository.findByEvaluationIdOrderByOccurredAtAsc(evaluationId).stream()
                .map(this::toHistoryView).toList();
    }

    @Transactional(readOnly = true)
    public List<EvaluationReportVersionView> reportVersions(AuthenticatedUser actor, UUID evaluationId) {
        requireEvaluation(actor, evaluationId);
        return reportVersionRepository.findByEvaluationIdOrderByVersionNumberDesc(evaluationId).stream()
                .map(this::toReportVersionView).toList();
    }

    @Transactional(readOnly = true)
    public EvaluationReportView report(AuthenticatedUser actor, UUID evaluationId) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        return buildReportInternal(evaluation);
    }

    // ------------------------------------------------------------------
    // Equipe / evaluateurs
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<EvaluationEvaluatorView> listEvaluators(AuthenticatedUser actor, UUID evaluationId) {
        requireEvaluation(actor, evaluationId);
        return evaluatorRepository.findByEvaluationIdOrderByRoleAscAddedAtAsc(evaluationId).stream()
                .map(this::toEvaluatorView).toList();
    }

    @Transactional
    public EvaluationEvaluatorView addEvaluator(AuthenticatedUser actor, UUID evaluationId,
            EvaluationEvaluatorRequest req, String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        requireEditable(evaluation);
        User user = requireUser(req.userId());
        EvaluationEvaluatorRole role = parseEvaluatorRole(req.role(), EvaluationEvaluatorRole.MEMBER);
        EvaluationEvaluator evaluator = upsertEvaluator(evaluation, user, role, actor);
        if (role == EvaluationEvaluatorRole.LEAD) {
            evaluation.setLeadEvaluator(user);
            evaluationRepository.save(evaluation);
        }
        audit(actor, "EVALUATION_EVALUATOR_ASSIGNED", "EvaluationEvaluator", evaluator.getId(), ip, ua);
        return toEvaluatorView(evaluator);
    }

    @Transactional
    public EvaluationEvaluatorView updateEvaluator(AuthenticatedUser actor, UUID evaluationId, UUID evaluatorId,
            EvaluationEvaluatorRequest req, String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        requireEditable(evaluation);
        EvaluationEvaluator evaluator = evaluatorRepository.findById(evaluatorId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!evaluator.getEvaluation().getId().equals(evaluation.getId())) {
            throw new NotFoundException(NOT_FOUND);
        }
        EvaluationEvaluatorRole role = parseEvaluatorRole(req.role(), evaluator.getRole());
        evaluator.setRole(role);
        evaluatorRepository.save(evaluator);
        if (role == EvaluationEvaluatorRole.LEAD) {
            demoteOtherLeads(evaluation.getId(), evaluator.getId());
            evaluation.setLeadEvaluator(evaluator.getUser());
            evaluationRepository.save(evaluation);
        } else if (evaluation.getLeadEvaluator() != null
                && evaluation.getLeadEvaluator().getId().equals(evaluator.getUser().getId())) {
            evaluation.setLeadEvaluator(null);
            evaluationRepository.save(evaluation);
        }
        audit(actor, "EVALUATION_EVALUATOR_UPDATED", "EvaluationEvaluator", evaluator.getId(), ip, ua);
        return toEvaluatorView(evaluator);
    }

    @Transactional
    public void removeEvaluator(AuthenticatedUser actor, UUID evaluationId, UUID evaluatorId, String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        requireEditable(evaluation);
        EvaluationEvaluator evaluator = evaluatorRepository.findById(evaluatorId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!evaluator.getEvaluation().getId().equals(evaluation.getId())) {
            throw new NotFoundException(NOT_FOUND);
        }
        evaluatorRepository.delete(evaluator);
        if (evaluation.getLeadEvaluator() != null
                && evaluation.getLeadEvaluator().getId().equals(evaluator.getUser().getId())) {
            evaluation.setLeadEvaluator(null);
            evaluationRepository.save(evaluation);
        }
        audit(actor, "EVALUATION_EVALUATOR_REMOVED", "EvaluationEvaluator", evaluatorId, ip, ua);
    }

    // ------------------------------------------------------------------
    // Criteres
    // ------------------------------------------------------------------

    @Transactional
    public CriterionView addCriterion(AuthenticatedUser actor, UUID evaluationId, CriterionRequest req,
            String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        requireEditable(evaluation);
        OecdCriterion criterion = parseCriterion(req.criterion());
        criterionRepository.findByEvaluationId(evaluation.getId()).stream()
                .filter(existing -> existing.getCriterion() == criterion)
                .findFirst()
                .ifPresent(existing -> {
                    throw new ApiException(ErrorCode.CONFLICT, "Critere deja present");
                });
        EvaluationCriterion entity = new EvaluationCriterion(evaluation, criterion);
        applyCriterion(entity, req);
        criterionRepository.save(entity);
        audit(actor, "EVALUATION_CRITERION_CREATED", "EvaluationCriterion", entity.getId(), ip, ua);
        return toCriterionView(entity);
    }

    @Transactional(readOnly = true)
    public List<CriterionView> listCriteria(AuthenticatedUser actor, UUID evaluationId) {
        requireEvaluation(actor, evaluationId);
        return criterionRepository.findByEvaluationId(evaluationId).stream().map(this::toCriterionView).toList();
    }

    @Transactional
    public CriterionView updateCriterion(AuthenticatedUser actor, UUID criterionId, CriterionRequest req,
            String ip, String ua) {
        EvaluationCriterion criterion = criterionRepository.findById(criterionId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Evaluation evaluation = requireEvaluation(actor, criterion.getEvaluation().getId());
        requireEditable(evaluation);
        applyCriterion(criterion, req);
        criterionRepository.save(criterion);
        audit(actor, "EVALUATION_CRITERION_UPDATED", "EvaluationCriterion", criterion.getId(), ip, ua);
        return toCriterionView(criterion);
    }

    // ------------------------------------------------------------------
    // Questions
    // ------------------------------------------------------------------

    @Transactional
    public QuestionView addQuestion(AuthenticatedUser actor, UUID evaluationId, QuestionRequest req,
            String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        requireEditable(evaluation);
        EvaluationQuestion question = new EvaluationQuestion(evaluation, requireNonBlank(req.questionText(),
                "questionText"));
        applyQuestion(question, req);
        questionRepository.save(question);
        audit(actor, "EVALUATION_QUESTION_CREATED", "EvaluationQuestion", question.getId(), ip, ua);
        return toQuestionView(question);
    }

    @Transactional(readOnly = true)
    public List<QuestionView> listQuestions(AuthenticatedUser actor, UUID evaluationId) {
        requireEvaluation(actor, evaluationId);
        return questionRepository.findByEvaluationId(evaluationId).stream().map(this::toQuestionView).toList();
    }

    @Transactional
    public QuestionView updateQuestion(AuthenticatedUser actor, UUID questionId, QuestionRequest req,
            String ip, String ua) {
        EvaluationQuestion question = questionRepository.findById(questionId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Evaluation evaluation = requireEvaluation(actor, question.getEvaluation().getId());
        requireEditable(evaluation);
        if (req.questionText() != null) {
            question.setQuestionText(requireNonBlank(req.questionText(), "questionText"));
        }
        applyQuestion(question, req);
        questionRepository.save(question);
        audit(actor, "EVALUATION_QUESTION_UPDATED", "EvaluationQuestion", question.getId(), ip, ua);
        return toQuestionView(question);
    }

    @Transactional
    public void deleteQuestion(AuthenticatedUser actor, UUID questionId, String ip, String ua) {
        EvaluationQuestion question = questionRepository.findById(questionId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEditable(requireEvaluation(actor, question.getEvaluation().getId()));
        questionRepository.delete(question);
        audit(actor, "EVALUATION_QUESTION_DELETED", "EvaluationQuestion", questionId, ip, ua);
    }

    @Transactional
    public QuestionView respond(AuthenticatedUser actor, UUID questionId, QuestionResponseRequest req,
            String ip, String ua) {
        EvaluationQuestion question = questionRepository.findById(questionId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Evaluation evaluation = requireEvaluation(actor, question.getEvaluation().getId());
        if (!EDITABLE_STATUSES.contains(evaluation.getStatus())) {
            throw new ApiException(ErrorCode.CONFLICT, "Les reponses ne sont modifiables que pendant la realisation.");
        }
        applyResponse(question, req);
        question.setRespondedBy(currentUser(actor));
        question.setRespondedAt(Instant.now());
        questionRepository.save(question);
        audit(actor, "EVALUATION_QUESTION_ANSWERED", "EvaluationQuestion", question.getId(), ip, ua);
        return toQuestionView(question);
    }

    // ------------------------------------------------------------------
    // Methodes
    // ------------------------------------------------------------------

    @Transactional
    public MethodView addMethod(AuthenticatedUser actor, UUID evaluationId, MethodRequest req, String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        requireEditable(evaluation);
        EvaluationMethod method = new EvaluationMethod(evaluation, requireNonBlank(req.method(), "method"));
        applyMethod(method, req);
        methodRepository.save(method);
        audit(actor, "EVALUATION_METHOD_CREATED", "EvaluationMethod", method.getId(), ip, ua);
        return toMethodView(method);
    }

    @Transactional(readOnly = true)
    public List<MethodView> listMethods(AuthenticatedUser actor, UUID evaluationId) {
        requireEvaluation(actor, evaluationId);
        return methodRepository.findByEvaluationId(evaluationId).stream().map(this::toMethodView).toList();
    }

    @Transactional
    public MethodView updateMethod(AuthenticatedUser actor, UUID methodId, MethodRequest req, String ip, String ua) {
        EvaluationMethod method = methodRepository.findById(methodId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEditable(requireEvaluation(actor, method.getEvaluation().getId()));
        if (req.method() != null) {
            method.setMethod(requireNonBlank(req.method(), "method"));
        }
        applyMethod(method, req);
        methodRepository.save(method);
        audit(actor, "EVALUATION_METHOD_UPDATED", "EvaluationMethod", method.getId(), ip, ua);
        return toMethodView(method);
    }

    @Transactional
    public void deleteMethod(AuthenticatedUser actor, UUID methodId, String ip, String ua) {
        EvaluationMethod method = methodRepository.findById(methodId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEditable(requireEvaluation(actor, method.getEvaluation().getId()));
        methodRepository.delete(method);
        audit(actor, "EVALUATION_METHOD_DELETED", "EvaluationMethod", methodId, ip, ua);
    }

    // ------------------------------------------------------------------
    // Constats et preuves
    // ------------------------------------------------------------------

    @Transactional
    public FindingView addFinding(AuthenticatedUser actor, UUID evaluationId, FindingRequest req,
            String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        requireEditable(evaluation);
        EvaluationFinding finding = new EvaluationFinding(evaluation,
                requireNonBlank(req.findingText(), "findingText"));
        applyFinding(finding, req, evaluation);
        findingRepository.save(finding);
        audit(actor, "EVALUATION_FINDING_CREATED", "EvaluationFinding", finding.getId(), ip, ua);
        return toFindingView(finding);
    }

    @Transactional(readOnly = true)
    public List<FindingView> listFindings(AuthenticatedUser actor, UUID evaluationId) {
        requireEvaluation(actor, evaluationId);
        return findingRepository.findByEvaluationId(evaluationId).stream().map(this::toFindingView).toList();
    }

    @Transactional
    public FindingView updateFinding(AuthenticatedUser actor, UUID findingId, FindingRequest req,
            String ip, String ua) {
        EvaluationFinding finding = findingRepository.findById(findingId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Evaluation evaluation = requireEvaluation(actor, finding.getEvaluation().getId());
        requireEditable(evaluation);
        if (req.findingText() != null) {
            finding.setFindingText(requireNonBlank(req.findingText(), "findingText"));
        }
        applyFinding(finding, req, evaluation);
        findingRepository.save(finding);
        audit(actor, "EVALUATION_FINDING_UPDATED", "EvaluationFinding", finding.getId(), ip, ua);
        return toFindingView(finding);
    }

    @Transactional
    public void deleteFinding(AuthenticatedUser actor, UUID findingId, String ip, String ua) {
        EvaluationFinding finding = findingRepository.findById(findingId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEditable(requireEvaluation(actor, finding.getEvaluation().getId()));
        findingRepository.delete(finding);
        audit(actor, "EVALUATION_FINDING_DELETED", "EvaluationFinding", findingId, ip, ua);
    }

    @Transactional
    public EvidenceView addEvidence(AuthenticatedUser actor, UUID findingId, EvidenceRequest req,
            String ip, String ua) {
        EvaluationFinding finding = findingRepository.findById(findingId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEditable(requireEvaluation(actor, finding.getEvaluation().getId()));
        if (req.documentId() == null && isBlank(req.reference())) {
            throw new ValidationException("documentId", "documentId ou reference requis");
        }
        EvaluationFindingEvidence evidence = new EvaluationFindingEvidence(finding, req.documentId());
        evidence.setReference(trimToNull(req.reference()));
        evidence.setSource(trimToNull(req.source()));
        evidence.setTitle(trimToNull(req.title()));
        evidence.setNote(trimToNull(req.note()));
        evidenceRepository.save(evidence);
        audit(actor, "EVALUATION_EVIDENCE_CREATED", "EvaluationFindingEvidence", evidence.getId(), ip, ua);
        return toEvidenceView(evidence);
    }

    @Transactional(readOnly = true)
    public List<EvidenceView> listEvidence(AuthenticatedUser actor, UUID findingId) {
        EvaluationFinding finding = findingRepository.findById(findingId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEvaluation(actor, finding.getEvaluation().getId());
        return evidenceRepository.findByFindingId(findingId).stream().map(this::toEvidenceView).toList();
    }

    @Transactional
    public void deleteEvidence(AuthenticatedUser actor, UUID evidenceId, String ip, String ua) {
        EvaluationFindingEvidence evidence = evidenceRepository.findById(evidenceId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireEditable(requireEvaluation(actor, evidence.getFinding().getEvaluation().getId()));
        evidenceRepository.delete(evidence);
        audit(actor, "EVALUATION_EVIDENCE_DELETED", "EvaluationFindingEvidence", evidenceId, ip, ua);
    }

    // ------------------------------------------------------------------
    // Recommandations
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<RecommendationView> listRecommendationsTransversal(AuthenticatedUser actor, UUID projectId,
            String status, UUID ownerId, boolean overdue) {
        Set<UUID> accessible = accessibleProjectIds(actor.userId());
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
            accessible = Set.of(projectId);
        }
        if (accessible.isEmpty()) {
            return List.of();
        }
        Set<UUID> scope = accessible;
        Specification<Recommendation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(root.get("evaluation").get("project").get("id").in(scope));
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), parseRecommendationStatus(status)));
            }
            if (ownerId != null) {
                predicates.add(cb.equal(root.get("owner").get("id"), ownerId));
            }
            if (overdue) {
                predicates.add(cb.lessThan(root.get("dueDate"), LocalDate.now()));
                predicates.add(root.get("status").in(RecommendationStatus.OPEN, RecommendationStatus.IN_PROGRESS,
                        RecommendationStatus.IMPLEMENTED, RecommendationStatus.VERIFIED));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return recommendationRepository.findAll(spec).stream().map(this::toRecommendationView).toList();
    }

    @Transactional(readOnly = true)
    public List<RecommendationView> listRecommendations(AuthenticatedUser actor, UUID evaluationId) {
        requireEvaluation(actor, evaluationId);
        return recommendationRepository.findByEvaluationIdOrderByCreatedAtAsc(evaluationId).stream()
                .map(this::toRecommendationView).toList();
    }

    @Transactional(readOnly = true)
    public RecommendationView getRecommendation(AuthenticatedUser actor, UUID recommendationId) {
        return toRecommendationView(requireRecommendation(actor, recommendationId));
    }

    @Transactional
    public RecommendationView createRecommendation(AuthenticatedUser actor, UUID evaluationId,
            CreateRecommendationRequest req, String ip, String ua) {
        Evaluation evaluation = requireEvaluation(actor, evaluationId);
        requireEditable(evaluation);
        Recommendation recommendation = new Recommendation(evaluation, requireNonBlank(req.title(), "title"));
        recommendation.setDescription(trimToNull(req.description()));
        recommendation.setProposedAction(trimToNull(req.proposedAction()));
        if (req.criterion() != null && !req.criterion().isBlank()) {
            recommendation.setCriterion(parseCriterion(req.criterion()));
        }
        recommendation.setPriority(parsePriority(req.priority(), RecommendationPriority.MEDIUM));
        if (req.ownerId() != null) {
            recommendation.setOwner(requireUser(req.ownerId()));
        }
        recommendation.setDueDate(req.dueDate());
        if (req.findingId() != null) {
            recommendation.setFinding(requireFindingInEvaluation(req.findingId(), evaluation.getId()));
        }
        evidenceGuard.requireUsable(req.evidenceDocumentIds(), evaluation.getProject());
        recommendation.setEvidenceDocumentIds(writeJson(req.evidenceDocumentIds() == null ? List.of()
                : req.evidenceDocumentIds()));
        recommendationRepository.save(recommendation);
        recordRecommendationUpdate(recommendation, "CREATED", "Recommandation creee", 0,
                RecommendationStatus.OPEN, req.evidenceDocumentIds(), actor);
        audit(actor, "RECOMMENDATION_CREATED", "Recommendation", recommendation.getId(), ip, ua);
        return toRecommendationView(recommendation);
    }

    @Transactional
    public RecommendationView updateRecommendation(AuthenticatedUser actor, UUID recommendationId,
            UpdateRecommendationRequest req, String ip, String ua) {
        Recommendation recommendation = requireRecommendation(actor, recommendationId);
        if (TERMINAL_RECOMMENDATION_STATUSES.contains(recommendation.getStatus())) {
            throw new ApiException(ErrorCode.CONFLICT, "Recommandation cloturee ou annulee.");
        }
        if (req.title() != null) {
            recommendation.setTitle(requireNonBlank(req.title(), "title"));
        }
        if (req.description() != null) {
            recommendation.setDescription(trimToNull(req.description()));
        }
        if (req.proposedAction() != null) {
            recommendation.setProposedAction(trimToNull(req.proposedAction()));
        }
        if (req.priority() != null && !req.priority().isBlank()) {
            recommendation.setPriority(parsePriority(req.priority(), recommendation.getPriority()));
        }
        if (req.ownerId() != null) {
            recommendation.setOwner(requireUser(req.ownerId()));
        }
        if (req.dueDate() != null) {
            recommendation.setDueDate(req.dueDate());
        }
        if (req.findingId() != null) {
            recommendation.setFinding(requireFindingInEvaluation(req.findingId(),
                    recommendation.getEvaluation().getId()));
        }
        if (req.evidenceDocumentIds() != null) {
            evidenceGuard.requireUsable(req.evidenceDocumentIds(), recommendation.getEvaluation().getProject());
            recommendation.setEvidenceDocumentIds(writeJson(req.evidenceDocumentIds()));
        }
        recommendationRepository.save(recommendation);
        recordRecommendationUpdate(recommendation, "UPDATED", "Recommandation modifiee",
                recommendation.getProgressPercent(), recommendation.getStatus(), req.evidenceDocumentIds(), actor);
        audit(actor, "RECOMMENDATION_UPDATED", "Recommendation", recommendation.getId(), ip, ua);
        return toRecommendationView(recommendation);
    }

    @Transactional
    public RecommendationView assignRecommendation(AuthenticatedUser actor, UUID recommendationId,
            AssignRecommendationRequest req, String ip, String ua) {
        Recommendation recommendation = requireRecommendation(actor, recommendationId);
        requireOpenRecommendation(recommendation);
        recommendation.setOwner(requireUser(req.ownerId()));
        if (req.dueDate() != null) {
            recommendation.setDueDate(req.dueDate());
        }
        recommendationRepository.save(recommendation);
        recordRecommendationUpdate(recommendation, "ASSIGNED", "Recommandation affectee",
                recommendation.getProgressPercent(), recommendation.getStatus(), null, actor);
        audit(actor, "RECOMMENDATION_ASSIGNED", "Recommendation", recommendation.getId(), ip, ua);
        return toRecommendationView(recommendation);
    }

    @Transactional
    public RecommendationUpdateView progressRecommendation(AuthenticatedUser actor, UUID recommendationId,
            RecommendationProgressRequest req, String ip, String ua) {
        Recommendation recommendation = requireRecommendation(actor, recommendationId);
        requireOpenRecommendation(recommendation);
        requireOwnerOrManager(actor, recommendation);
        int progress = recommendation.getProgressPercent();
        if (req.progressPercent() != null) {
            progress = validateProgress(req.progressPercent());
        }
        RecommendationStatus target = recommendation.getStatus();
        if (req.status() != null && !req.status().isBlank()) {
            target = parseRecommendationStatus(req.status());
            if (target != RecommendationStatus.OPEN && target != RecommendationStatus.IN_PROGRESS
                    && target != RecommendationStatus.IMPLEMENTED) {
                throw new ApiException(ErrorCode.CONFLICT,
                        "Utiliser les endpoints dedies pour la verification, la cloture ou l'annulation.");
            }
            if (target == RecommendationStatus.IMPLEMENTED && progress < 100) {
                throw new ValidationException("progressPercent", "la mise en oeuvre exige un avancement de 100 %");
            }
        }
        recommendation.setProgressPercent(progress);
        recommendation.setStatus(target);
        recommendation.setLastProgressAt(Instant.now());
        if (req.implementationNote() != null) {
            recommendation.setImplementationNote(trimToNull(req.implementationNote()));
        }
        if (req.evidenceDocumentIds() != null) {
            evidenceGuard.requireUsable(req.evidenceDocumentIds(), recommendation.getEvaluation().getProject());
            recommendation.setEvidenceDocumentIds(writeJson(req.evidenceDocumentIds()));
        }
        recommendationRepository.save(recommendation);
        RecommendationUpdate update = recordRecommendationUpdate(recommendation, "PROGRESS",
                trimToNull(req.progressComment()), progress, target, req.evidenceDocumentIds(), actor);
        audit(actor, "RECOMMENDATION_PROGRESS", "Recommendation", recommendation.getId(), ip, ua);
        return toRecommendationUpdateView(update);
    }

    @Transactional
    public RecommendationView implementRecommendation(AuthenticatedUser actor, UUID recommendationId,
            RecommendationImplementRequest req, String ip, String ua) {
        Recommendation recommendation = requireRecommendation(actor, recommendationId);
        requireOpenRecommendation(recommendation);
        requireOwnerOrManager(actor, recommendation);
        if (recommendation.getStatus() == RecommendationStatus.OPEN
                || recommendation.getStatus() == RecommendationStatus.IN_PROGRESS) {
            recommendation.setStatus(RecommendationStatus.IMPLEMENTED);
            recommendation.setProgressPercent(100);
            recommendation.setLastProgressAt(Instant.now());
            if (req != null && req.comment() != null) {
                recommendation.setImplementationNote(trimToNull(req.comment()));
            }
            if (req != null && req.evidenceDocumentIds() != null) {
                evidenceGuard.requireUsable(req.evidenceDocumentIds(), recommendation.getEvaluation().getProject());
                recommendation.setEvidenceDocumentIds(writeJson(req.evidenceDocumentIds()));
            }
            recommendationRepository.save(recommendation);
            recordRecommendationUpdate(recommendation, "IMPLEMENTED",
                    req == null ? null : trimToNull(req.comment()), 100, RecommendationStatus.IMPLEMENTED,
                    req == null ? null : req.evidenceDocumentIds(), actor);
            audit(actor, "RECOMMENDATION_IMPLEMENTED", "Recommendation", recommendation.getId(), ip, ua);
        }
        return toRecommendationView(recommendation);
    }

    @Transactional
    public RecommendationView verifyRecommendation(AuthenticatedUser actor, UUID recommendationId,
            RecommendationVerifyRequest req, String ip, String ua) {
        Recommendation recommendation = requireRecommendation(actor, recommendationId);
        if (recommendation.getStatus() != RecommendationStatus.IMPLEMENTED) {
            throw new ApiException(ErrorCode.CONFLICT,
                    "Seule une recommandation mise en oeuvre peut etre verifiee.");
        }
        recommendation.setStatus(RecommendationStatus.VERIFIED);
        recommendation.setVerifiedAt(Instant.now());
        recommendation.setVerifiedBy(currentUser(actor));
        recommendation.setVerificationComment(req == null ? null : trimToNull(req.verificationComment()));
        if (req != null && req.evidenceDocumentIds() != null) {
            evidenceGuard.requireUsable(req.evidenceDocumentIds(), recommendation.getEvaluation().getProject());
            recommendation.setEvidenceDocumentIds(writeJson(req.evidenceDocumentIds()));
        }
        recommendationRepository.save(recommendation);
        recordRecommendationUpdate(recommendation, "VERIFIED",
                req == null ? null : trimToNull(req.verificationComment()), recommendation.getProgressPercent(),
                RecommendationStatus.VERIFIED, req == null ? null : req.evidenceDocumentIds(), actor);
        audit(actor, "RECOMMENDATION_VERIFIED", "Recommendation", recommendation.getId(), ip, ua);
        return toRecommendationView(recommendation);
    }

    @Transactional
    public RecommendationView closeRecommendation(AuthenticatedUser actor, UUID recommendationId,
            RecommendationCloseRequest req, String ip, String ua) {
        Recommendation recommendation = requireRecommendation(actor, recommendationId);
        if (recommendation.getStatus() != RecommendationStatus.VERIFIED) {
            throw new ApiException(ErrorCode.CONFLICT,
                    "Seule une recommandation verifiee peut etre cloturee.");
        }
        recommendation.setStatus(RecommendationStatus.CLOSED);
        recommendation.setClosedAt(Instant.now());
        recommendation.setClosedBy(currentUser(actor));
        recommendation.setClosureComment(req == null ? null : trimToNull(req.comment()));
        if (req != null && req.evidenceDocumentIds() != null) {
            evidenceGuard.requireUsable(req.evidenceDocumentIds(), recommendation.getEvaluation().getProject());
            recommendation.setEvidenceDocumentIds(writeJson(req.evidenceDocumentIds()));
        }
        recommendationRepository.save(recommendation);
        recordRecommendationUpdate(recommendation, "CLOSED", req == null ? null : trimToNull(req.comment()),
                recommendation.getProgressPercent(), RecommendationStatus.CLOSED,
                req == null ? null : req.evidenceDocumentIds(), actor);
        audit(actor, "RECOMMENDATION_CLOSED", "Recommendation", recommendation.getId(), ip, ua);
        return toRecommendationView(recommendation);
    }

    @Transactional
    public RecommendationView cancelRecommendation(AuthenticatedUser actor, UUID recommendationId,
            RecommendationCancelRequest req, String ip, String ua) {
        Recommendation recommendation = requireRecommendation(actor, recommendationId);
        requireOpenRecommendation(recommendation);
        String reason = requireNonBlank(req == null ? null : req.reason(), "reason");
        recommendation.setStatus(RecommendationStatus.CANCELLED);
        recommendation.setCancelledReason(reason);
        recommendation.setClosedAt(Instant.now());
        recommendation.setClosedBy(currentUser(actor));
        recommendationRepository.save(recommendation);
        recordRecommendationUpdate(recommendation, "CANCELLED", reason, recommendation.getProgressPercent(),
                RecommendationStatus.CANCELLED, null, actor);
        audit(actor, "RECOMMENDATION_CANCELLED", "Recommendation", recommendation.getId(), ip, ua);
        return toRecommendationView(recommendation);
    }

    @Transactional(readOnly = true)
    public List<RecommendationUpdateView> recommendationUpdates(AuthenticatedUser actor, UUID recommendationId) {
        requireRecommendation(actor, recommendationId);
        return recommendationUpdateRepository.findByRecommendationIdOrderByCreatedAtAsc(recommendationId).stream()
                .map(this::toRecommendationUpdateView).toList();
    }

    @Transactional(readOnly = true)
    public RecommendationSummaryView recommendationSummary(AuthenticatedUser actor, UUID projectId) {
        List<RecommendationView> items = listRecommendationsTransversal(actor, projectId, null, null, false);
        long open = items.stream().filter(r -> "OPEN".equals(r.status())).count();
        long inProgress = items.stream().filter(r -> "IN_PROGRESS".equals(r.status())).count();
        long implemented = items.stream().filter(r -> "IMPLEMENTED".equals(r.status())).count();
        long verified = items.stream().filter(r -> "VERIFIED".equals(r.status())).count();
        long closed = items.stream().filter(r -> "CLOSED".equals(r.status())).count();
        long cancelled = items.stream().filter(r -> "CANCELLED".equals(r.status())).count();
        long overdue = items.stream().filter(RecommendationView::overdue).count();
        return new RecommendationSummaryView(projectId, items.size(), open, inProgress, implemented, verified,
                closed, cancelled, overdue, items);
    }

    // ------------------------------------------------------------------
    // Rapport / export
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public EvaluationReportView buildReport(AuthenticatedUser actor, UUID evaluationId) {
        return buildReportInternal(requireEvaluation(actor, evaluationId));
    }

    private EvaluationReportView buildReportInternal(Evaluation evaluation) {
        List<EvaluationCriterion> criteria = criterionRepository.findByEvaluationId(evaluation.getId());
        List<EvaluationQuestion> questions = questionRepository.findByEvaluationId(evaluation.getId());
        List<EvaluationMethod> methods = methodRepository.findByEvaluationId(evaluation.getId());
        List<EvaluationFinding> findings = findingRepository.findByEvaluationId(evaluation.getId());
        List<UUID> findingIds = findings.stream().map(EvaluationFinding::getId).toList();
        List<EvaluationFindingEvidence> evidence = findingIds.isEmpty() ? List.of()
                : evidenceRepository.findByFindingIdIn(findingIds);
        List<Recommendation> recommendations = recommendationRepository
                .findByEvaluationIdOrderByCreatedAtAsc(evaluation.getId());
        return new EvaluationReportView(Instant.now(), toView(evaluation), weightedScore(criteria),
                criteria.stream().map(this::toCriterionView).toList(),
                questions.stream().map(this::toQuestionView).toList(),
                methods.stream().map(this::toMethodView).toList(),
                findings.stream().map(this::toFindingView).toList(),
                evidence.stream().map(this::toEvidenceView).toList(),
                evaluatorRepository.findByEvaluationIdOrderByRoleAscAddedAtAsc(evaluation.getId()).stream()
                        .map(this::toEvaluatorView).toList(),
                recommendations.stream().map(this::toRecommendationView).toList(),
                historyRepository.findByEvaluationIdOrderByOccurredAtAsc(evaluation.getId()).stream()
                        .map(this::toHistoryView).toList(),
                reportVersionRepository.findByEvaluationIdOrderByVersionNumberDesc(evaluation.getId()).stream()
                        .map(this::toReportVersionView).toList());
    }

    private BigDecimal weightedScore(List<EvaluationCriterion> criteria) {
        BigDecimal weighted = BigDecimal.ZERO;
        BigDecimal totalWeight = BigDecimal.ZERO;
        for (EvaluationCriterion criterion : criteria) {
            if (criterion.getRatingValue() != null) {
                BigDecimal weight = criterion.getWeight() == null ? BigDecimal.ONE : criterion.getWeight();
                weighted = weighted.add(criterion.getRatingValue().multiply(weight));
                totalWeight = totalWeight.add(weight);
            }
        }
        if (totalWeight.signum() == 0) {
            return null;
        }
        return weighted.divide(totalWeight, 2, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Evaluation requireEvaluation(AuthenticatedUser actor, UUID evaluationId) {
        Evaluation evaluation = evaluationRepository.findById(evaluationId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), evaluation.getProject().getId());
        return evaluation;
    }

    private Recommendation requireRecommendation(AuthenticatedUser actor, UUID recommendationId) {
        Recommendation recommendation = recommendationRepository.findById(recommendationId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), recommendation.getEvaluation().getProject().getId());
        return recommendation;
    }

    private EvaluationFinding requireFindingInEvaluation(UUID findingId, UUID evaluationId) {
        EvaluationFinding finding = findingRepository.findById(findingId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!finding.getEvaluation().getId().equals(evaluationId)) {
            throw new ValidationException("findingId", "constat hors evaluation");
        }
        return finding;
    }

    private User requireUser(UUID userId) {
        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private User currentUser(AuthenticatedUser actor) {
        return actor == null ? null : userRepository.findById(actor.userId()).orElse(null);
    }

    private void requireEditable(Evaluation evaluation) {
        if (!EDITABLE_STATUSES.contains(evaluation.getStatus())) {
            throw new ApiException(ErrorCode.CONFLICT,
                    "Evaluation non modifiable apres soumission; la retourner en brouillon si necessaire.");
        }
    }

    private void requireOpenRecommendation(Recommendation recommendation) {
        if (TERMINAL_RECOMMENDATION_STATUSES.contains(recommendation.getStatus())) {
            throw new ApiException(ErrorCode.CONFLICT, "Recommandation cloturee ou annulee.");
        }
    }

    private void requireOwnerOrManager(AuthenticatedUser actor, Recommendation recommendation) {
        boolean owner = recommendation.getOwner() != null
                && recommendation.getOwner().getId().equals(actor.userId());
        boolean manager = permissionEvaluator.hasPermission(actor.userId(), "recommendation:update")
                || permissionEvaluator.hasPermission(actor.userId(), "recommendation:assign");
        if (!owner && !manager) {
            throw new AccessDeniedException("Seul le responsable affecte ou un encadrant peut mettre a jour.");
        }
    }

    private EvaluationEvaluator upsertEvaluator(Evaluation evaluation, User user, EvaluationEvaluatorRole role,
            AuthenticatedUser actor) {
        EvaluationEvaluator evaluator = evaluatorRepository
                .findByEvaluationIdAndUserId(evaluation.getId(), user.getId())
                .orElseGet(() -> new EvaluationEvaluator(evaluation, user, role));
        evaluator.setRole(role);
        evaluator.setAddedBy(currentUser(actor));
        evaluatorRepository.save(evaluator);
        if (role == EvaluationEvaluatorRole.LEAD) {
            demoteOtherLeads(evaluation.getId(), evaluator.getId());
        }
        return evaluator;
    }

    private void demoteOtherLeads(UUID evaluationId, UUID keepId) {
        evaluatorRepository.findByEvaluationIdOrderByRoleAscAddedAtAsc(evaluationId).stream()
                .filter(other -> other.getRole() == EvaluationEvaluatorRole.LEAD)
                .filter(other -> !other.getId().equals(keepId))
                .forEach(other -> {
                    other.setRole(EvaluationEvaluatorRole.MEMBER);
                    evaluatorRepository.save(other);
                });
    }

    private Set<UUID> accessibleProjectIds(UUID userId) {
        if (userId == null) {
            return Set.of();
        }
        Set<UUID> projectIds = new HashSet<>();
        Set<UUID> organizationIds = new HashSet<>();
        for (UserRoleAssignment assignment : assignmentRepository.findByUserId(userId)) {
            if (assignment.getProject() != null) {
                projectIds.add(assignment.getProject().getId());
            } else if (assignment.getOrganization() != null) {
                organizationIds.add(assignment.getOrganization().getId());
            }
        }
        for (UUID organizationId : organizationIds) {
            for (ProjectRef project : projectRepository.findByOrganizationIdAndDeletedAtIsNull(organizationId)) {
                projectIds.add(project.getId());
            }
        }
        projectIds.addAll(projectShareRepository.findActiveProjectIdsByUserId(userId, Instant.now()));
        return projectIds;
    }

    private void validatePeriod(LocalDate start, LocalDate end, String prefix) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new ValidationException(prefix + "End", "la fin doit etre posterieure au debut");
        }
    }

    private int validateProgress(Integer progress) {
        if (progress == null || progress < 0 || progress > 100) {
            throw new ValidationException("progressPercent", "doit etre entre 0 et 100");
        }
        return progress;
    }

    private void applyCriterion(EvaluationCriterion criterion, CriterionRequest req) {
        if (req.analysis() != null) {
            criterion.setAnalysis(trimToNull(req.analysis()));
        }
        if (req.rating() != null) {
            criterion.setRating(trimToNull(req.rating()));
        }
        if (req.ratingValue() != null) {
            if (req.ratingValue().compareTo(BigDecimal.ZERO) < 0
                    || req.ratingValue().compareTo(BigDecimal.valueOf(5)) > 0) {
                throw new ValidationException("ratingValue", "doit etre entre 0 et 5");
            }
            criterion.setRatingValue(req.ratingValue());
        }
        if (req.weight() != null) {
            if (req.weight().signum() < 0) {
                throw new ValidationException("weight", "doit etre positif ou nul");
            }
            criterion.setWeight(req.weight());
        }
        if (req.verificationSource() != null) {
            criterion.setVerificationSource(trimToNull(req.verificationSource()));
        }
        if (req.justification() != null) {
            criterion.setJustification(trimToNull(req.justification()));
        }
    }

    private void applyQuestion(EvaluationQuestion question, QuestionRequest req) {
        if (req.criterion() != null) {
            question.setCriterion(isBlank(req.criterion()) ? null : parseCriterion(req.criterion()));
        }
        if (req.responseType() != null && !req.responseType().isBlank()) {
            question.setResponseType(parseResponseType(req.responseType()));
        }
        if (req.options() != null) {
            if ((question.getResponseType() == EvaluationResponseType.SELECT
                    || question.getResponseType() == EvaluationResponseType.MULTI_SELECT)
                    && req.options().isEmpty()) {
                throw new ValidationException("options", "options requises pour ce type de reponse");
            }
            question.setOptions(writeJson(req.options()));
        } else if ((question.getResponseType() == EvaluationResponseType.SELECT
                || question.getResponseType() == EvaluationResponseType.MULTI_SELECT)
                && isBlank(question.getOptions())) {
            throw new ValidationException("options", "options requises pour ce type de reponse");
        }
        if (req.weight() != null) {
            if (req.weight().signum() < 0) {
                throw new ValidationException("weight", "doit etre positif ou nul");
            }
            question.setWeight(req.weight());
        }
        if (req.required() != null) {
            question.setRequired(req.required());
        }
        if (req.verificationSource() != null) {
            question.setVerificationSource(trimToNull(req.verificationSource()));
        }
        if (req.guidance() != null) {
            question.setGuidance(trimToNull(req.guidance()));
        }
    }

    private void applyResponse(EvaluationQuestion question, QuestionResponseRequest req) {
        if (req == null) {
            throw new ValidationException("response", "reponse requise");
        }
        List<String> options = readStringList(question.getOptions());
        switch (question.getResponseType()) {
            case TEXT -> question.setResponseText(trimToNull(req.responseText()));
            case YES_NO -> {
                String value = trimToNull(req.responseText());
                if (value == null) {
                    throw new ValidationException("responseText", "reponse OUI/NON requise");
                }
                String normalized = value.toUpperCase(java.util.Locale.ROOT);
                if (!normalized.equals("OUI") && !normalized.equals("NON")
                        && !normalized.equals("TRUE") && !normalized.equals("FALSE")) {
                    throw new ValidationException("responseText", "reponse OUI/NON attendue");
                }
                question.setResponseText(normalized);
            }
            case SCALE -> {
                if (req.responseValue() == null || req.responseValue().compareTo(BigDecimal.ZERO) < 0
                        || req.responseValue().compareTo(BigDecimal.valueOf(100)) > 0) {
                    throw new ValidationException("responseValue", "valeur d echelle entre 0 et 100 requise");
                }
                question.setResponseValue(req.responseValue());
            }
            case NUMBER -> {
                if (req.responseValue() == null) {
                    throw new ValidationException("responseValue", "valeur numerique requise");
                }
                question.setResponseValue(req.responseValue());
            }
            case DATE -> {
                String value = trimToNull(req.responseText());
                if (value == null) {
                    throw new ValidationException("responseText", "date requise");
                }
                try {
                    LocalDate.parse(value);
                } catch (Exception ex) {
                    throw new ValidationException("responseText", "date ISO attendue (AAAA-MM-JJ)");
                }
                question.setResponseText(value);
            }
            case SELECT -> {
                List<String> selected = req.responseOptions() == null ? List.of() : req.responseOptions();
                if (selected.size() != 1 || !options.contains(selected.get(0))) {
                    throw new ValidationException("responseOptions", "une option valide est requise");
                }
                question.setResponseOptions(writeJson(selected));
            }
            case MULTI_SELECT -> {
                List<String> selected = req.responseOptions() == null ? List.of() : req.responseOptions();
                if (selected.isEmpty() || !options.containsAll(selected)) {
                    throw new ValidationException("responseOptions", "options valides requises");
                }
                question.setResponseOptions(writeJson(selected));
            }
        }
        if (req.responseText() != null) {
            question.setResponseText(trimToNull(req.responseText()));
        }
        if (req.responseJustification() != null) {
            question.setResponseJustification(trimToNull(req.responseJustification()));
        }
    }

    private void applyMethod(EvaluationMethod method, MethodRequest req) {
        if (req.sampling() != null) {
            method.setSampling(trimToNull(req.sampling()));
        }
        if (req.description() != null) {
            method.setDescription(trimToNull(req.description()));
        }
        if (req.verificationSource() != null) {
            method.setVerificationSource(trimToNull(req.verificationSource()));
        }
    }

    private void applyFinding(EvaluationFinding finding, FindingRequest req, Evaluation evaluation) {
        if (req.criterion() != null) {
            finding.setCriterion(isBlank(req.criterion()) ? null : parseCriterion(req.criterion()));
        }
        if (req.questionId() != null) {
            EvaluationQuestion question = questionRepository.findById(req.questionId())
                    .orElseThrow(() -> new NotFoundException(NOT_FOUND));
            if (!question.getEvaluation().getId().equals(evaluation.getId())) {
                throw new ValidationException("questionId", "question hors evaluation");
            }
            finding.setQuestion(question);
        }
        if (req.description() != null) {
            finding.setDescription(trimToNull(req.description()));
        }
        if (req.analysis() != null) {
            finding.setAnalysis(trimToNull(req.analysis()));
        }
        if (req.source() != null) {
            finding.setSource(trimToNull(req.source()));
        }
        if (req.importance() != null) {
            finding.setImportance(isBlank(req.importance()) ? null : parseImportance(req.importance()));
        }
    }

    private RecommendationUpdate recordRecommendationUpdate(Recommendation recommendation, String type,
            String comment, Integer progress, RecommendationStatus status, List<UUID> evidence,
            AuthenticatedUser actor) {
        RecommendationUpdate update = new RecommendationUpdate(recommendation);
        update.setUpdateType(type);
        update.setProgressComment(comment);
        update.setProgressPercent(progress);
        update.setStatus(status);
        evidenceGuard.requireUsable(evidence, recommendation.getEvaluation().getProject());
        update.setEvidenceDocumentIds(evidence == null ? null : writeJson(evidence));
        update.setCreatedBy(currentUser(actor));
        recommendationUpdateRepository.save(update);
        return update;
    }

    private void recordHistory(Evaluation evaluation, String action, EvaluationStatus from,
            EvaluationStatus to, String comment, AuthenticatedUser actor) {
        historyRepository.save(new EvaluationHistory(evaluation, action, from, to, comment, currentUser(actor)));
    }

    private void audit(AuthenticatedUser actor, String action, String entityType, UUID entityId, String ip,
            String ua) {
        auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null,
                entityType, entityId.toString(), ip, ua);
    }

    private EvaluationView toView(Evaluation evaluation) {
        return new EvaluationView(evaluation.getId(), evaluation.getProject().getId(), evaluation.getType().name(),
                evaluation.getTitle(), evaluation.getObjective(), evaluation.getMethodology(),
                evaluation.getStatus().name(), evaluation.getScope(), evaluation.getPlannedStart(),
                evaluation.getPlannedEnd(), evaluation.getActualStart(), evaluation.getActualEnd(),
                idOf(evaluation.getLeadEvaluator()), evaluation.getStartedAt(), evaluation.getSubmittedAt(),
                idOf(evaluation.getSubmittedBy()), evaluation.getApprovedAt(), idOf(evaluation.getApprovedBy()),
                evaluation.getValidatedAt(), evaluation.getValidationComment(), evaluation.getRejectedAt(),
                idOf(evaluation.getRejectedBy()), evaluation.getRejectionReason(), evaluation.getPublishedAt(),
                idOf(evaluation.getPublishedBy()), evaluation.getReportDocumentId(), evaluation.getVersionNumber(),
                evaluation.getCreatedAt(), evaluation.getUpdatedAt());
    }

    private CriterionView toCriterionView(EvaluationCriterion criterion) {
        return new CriterionView(criterion.getId(), criterion.getEvaluation().getId(),
                criterion.getCriterion().name(), criterion.getAnalysis(), criterion.getRating(),
                criterion.getRatingValue(), criterion.getWeight(), criterion.getVerificationSource(),
                criterion.getJustification());
    }

    private QuestionView toQuestionView(EvaluationQuestion question) {
        return new QuestionView(question.getId(), question.getEvaluation().getId(), question.getQuestionText(),
                question.getCriterion() == null ? null : question.getCriterion().name(),
                question.getResponseType().name(), readStringList(question.getOptions()), question.getWeight(),
                question.isRequired(), question.getVerificationSource(), question.getGuidance(),
                question.getResponseText(), question.getResponseValue(),
                readStringList(question.getResponseOptions()), question.getResponseJustification(),
                idOf(question.getRespondedBy()), question.getRespondedAt(), question.getRespondedAt() != null);
    }

    private MethodView toMethodView(EvaluationMethod method) {
        return new MethodView(method.getId(), method.getEvaluation().getId(), method.getMethod(),
                method.getSampling(), method.getDescription(), method.getVerificationSource());
    }

    private FindingView toFindingView(EvaluationFinding finding) {
        UUID recommendationId = recommendationRepository.findByFindingId(finding.getId()).stream()
                .map(Recommendation::getId).findFirst().orElse(null);
        return new FindingView(finding.getId(), finding.getEvaluation().getId(),
                finding.getCriterion() == null ? null : finding.getCriterion().name(),
                idOf(finding.getQuestion()), finding.getFindingText(), finding.getDescription(),
                finding.getAnalysis(), finding.getSource(),
                finding.getImportance() == null ? null : finding.getImportance().name(), recommendationId);
    }

    private EvidenceView toEvidenceView(EvaluationFindingEvidence evidence) {
        return new EvidenceView(evidence.getId(), evidence.getFinding().getId(), evidence.getDocumentId(),
                evidence.getReference(), evidence.getSource(), evidence.getTitle(), evidence.getNote());
    }

    private EvaluationEvaluatorView toEvaluatorView(EvaluationEvaluator evaluator) {
        return new EvaluationEvaluatorView(evaluator.getId(), evaluator.getEvaluation().getId(),
                evaluator.getUser().getId(), evaluator.getRole().name(), idOf(evaluator.getAddedBy()),
                evaluator.getAddedAt());
    }

    private RecommendationView toRecommendationView(Recommendation recommendation) {
        boolean overdue = recommendation.getDueDate() != null
                && recommendation.getDueDate().isBefore(LocalDate.now())
                && recommendation.getStatus() != RecommendationStatus.VERIFIED
                && recommendation.getStatus() != RecommendationStatus.CLOSED
                && recommendation.getStatus() != RecommendationStatus.CANCELLED;
        return new RecommendationView(recommendation.getId(), recommendation.getEvaluation().getId(),
                recommendation.getEvaluation().getProject().getId(),
                recommendation.getCriterion() == null ? null : recommendation.getCriterion().name(),
                idOf(recommendation.getFinding()), recommendation.getTitle(), recommendation.getDescription(),
                recommendation.getProposedAction(), recommendation.getPriority().name(),
                idOf(recommendation.getOwner()), recommendation.getDueDate(), recommendation.getStatus().name(),
                recommendation.getProgressPercent(), readUuidList(recommendation.getEvidenceDocumentIds()),
                recommendation.getImplementationNote(), recommendation.getLastProgressAt(),
                recommendation.getVerifiedAt(), idOf(recommendation.getVerifiedBy()),
                recommendation.getVerificationComment(), recommendation.getClosedAt(),
                idOf(recommendation.getClosedBy()), recommendation.getClosureComment(),
                recommendation.getCancelledReason(), overdue, recommendation.getCreatedAt(),
                recommendation.getUpdatedAt());
    }

    private RecommendationUpdateView toRecommendationUpdateView(RecommendationUpdate update) {
        return new RecommendationUpdateView(update.getId(), update.getUpdateType(), update.getProgressComment(),
                update.getProgressPercent(), update.getStatus() == null ? null : update.getStatus().name(),
                readUuidList(update.getEvidenceDocumentIds()), idOf(update.getCreatedBy()),
                update.getCreatedAt());
    }

    private EvaluationHistoryView toHistoryView(EvaluationHistory history) {
        return new EvaluationHistoryView(history.getId(), history.getAction(),
                history.getFromStatus() == null ? null : history.getFromStatus().name(),
                history.getToStatus() == null ? null : history.getToStatus().name(), history.getComment(),
                idOf(history.getActor()), history.getOccurredAt());
    }

    private EvaluationReportVersionView toReportVersionView(EvaluationReportVersion version) {
        return new EvaluationReportVersionView(version.getId(), version.getEvaluation().getId(),
                version.getVersionNumber(), idOf(version.getPublishedBy()), version.getPublishedAt(),
                version.getDocumentId(), version.getComment());
    }

    private static UUID idOf(User user) {
        return user == null ? null : user.getId();
    }

    private static UUID idOf(EvaluationQuestion question) {
        return question == null ? null : question.getId();
    }

    private static UUID idOf(EvaluationFinding finding) {
        return finding == null ? null : finding.getId();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String requireNonBlank(String value, String field) {
        if (isBlank(value)) {
            throw new ValidationException(field, "requis");
        }
        return value.trim();
    }

    private static EvaluationType parseType(String value) {
        try {
            return EvaluationType.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ValidationException("type", "invalide");
        }
    }

    private static EvaluationStatus parseStatus(String value) {
        try {
            return EvaluationStatus.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ValidationException("status", "invalide");
        }
    }

    private static OecdCriterion parseCriterion(String value) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("criterion", "requis");
        }
        try {
            return OecdCriterion.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ValidationException("criterion", "invalide");
        }
    }

    private static RecommendationPriority parsePriority(String value, RecommendationPriority fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return RecommendationPriority.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ValidationException("priority", "invalide");
        }
    }

    private static RecommendationStatus parseRecommendationStatus(String value) {
        try {
            return RecommendationStatus.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ValidationException("status", "invalide");
        }
    }

    private static EvaluationResponseType parseResponseType(String value) {
        try {
            return EvaluationResponseType.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ValidationException("responseType", "invalide");
        }
    }

    private static FindingImportance parseImportance(String value) {
        try {
            return FindingImportance.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ValidationException("importance", "invalide");
        }
    }

    private static EvaluationEvaluatorRole parseEvaluatorRole(String value, EvaluationEvaluatorRole fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return EvaluationEvaluatorRole.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ValidationException("role", "invalide");
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "Erreur de serialisation JSON.");
        }
    }

    private List<UUID> readUuidList(String json) {
        if (isBlank(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<UUID>>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private List<String> readStringList(String json) {
        if (isBlank(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }
}
