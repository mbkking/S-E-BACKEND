// Controleur REST M7 : evaluations, equipe, constats, recommandations et exports.
package com.ong.se.evaluation.api;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.api.PageRequestFactory;
import com.ong.se.common.api.PageResponse;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.common.web.SortWhitelist;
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
import com.ong.se.evaluation.api.dto.EvaluationWorkflowRequest;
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
import com.ong.se.evaluation.application.EvaluationExportService;
import com.ong.se.evaluation.application.EvaluationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Evaluations")
public class EvaluationController {
    private static final SortWhitelist EVALUATION_SORT = SortWhitelist.of("createdAt", "plannedStart", "plannedEnd",
            "status", "type");
    private final EvaluationService service;
    private final EvaluationExportService exportService;
    private final ApiResponseFactory responseFactory;
    private final PageRequestFactory pageRequestFactory;

    public EvaluationController(EvaluationService service, EvaluationExportService exportService,
            ApiResponseFactory responseFactory, PageRequestFactory pageRequestFactory) {
        this.service = service;
        this.exportService = exportService;
        this.responseFactory = responseFactory;
        this.pageRequestFactory = pageRequestFactory;
    }

    // ------------------------------------------------------------------
    // Evaluations
    // ------------------------------------------------------------------

    @GetMapping("/evaluations")
    @PreAuthorize("hasAuthority('evaluation:read')")
    @Operation(summary = "Lister evaluations")
    public ResponseEntity<ApiResponse<PageResponse<EvaluationView>>> list(
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
                EVALUATION_SORT);
        Page<EvaluationView> result = service.list(principal, projectId, type, status, from, to, pageable);
        String sortString = pageable.getSort().isSorted()
                ? pageable.getSort().toList().get(0).getProperty() + ","
                        + pageable.getSort().toList().get(0).getDirection().name().toLowerCase()
                : null;
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString)));
    }

    @PostMapping("/evaluations")
    @PreAuthorize("hasAuthority('evaluation:create')")
    @Operation(summary = "Creer evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> create(@Valid @RequestBody CreateEvaluationRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        EvaluationView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluations/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/evaluations/{evaluationId}")
    @PreAuthorize("hasAuthority('evaluation:read')")
    @Operation(summary = "Obtenir evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> get(@PathVariable UUID evaluationId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.get(principal, evaluationId)));
    }

    @PatchMapping("/evaluations/{evaluationId}")
    @PreAuthorize("hasAuthority('evaluation:update')")
    @Operation(summary = "Modifier evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> update(@PathVariable UUID evaluationId,
            @RequestBody UpdateEvaluationRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.update(principal, evaluationId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/evaluations/{evaluationId}/start")
    @PreAuthorize("hasAuthority('evaluation:start')")
    @Operation(summary = "Demarrer la realisation d une evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> start(@PathVariable UUID evaluationId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.start(principal, evaluationId, ClientInfo.ip(http),
                ClientInfo.userAgent(http))));
    }

    @PostMapping("/evaluations/{evaluationId}/submit")
    @PreAuthorize("hasAuthority('evaluation:submit')")
    @Operation(summary = "Soumettre evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> submit(@PathVariable UUID evaluationId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.submit(principal, evaluationId, ClientInfo.ip(http),
                ClientInfo.userAgent(http))));
    }

    @PostMapping("/evaluations/{evaluationId}/reject")
    @PreAuthorize("hasAuthority('evaluation:reject')")
    @Operation(summary = "Retourner une evaluation soumise pour correction")
    public ResponseEntity<ApiResponse<EvaluationView>> reject(@PathVariable UUID evaluationId,
            @RequestBody(required = false) EvaluationWorkflowRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        String reason = request == null ? null : request.reason();
        return ResponseEntity.ok(responseFactory.ok(service.reject(principal, evaluationId, reason,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/evaluations/{evaluationId}/approve")
    @PreAuthorize("hasAuthority('evaluation:approve')")
    @Operation(summary = "Approuver evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> approve(@PathVariable UUID evaluationId,
            @RequestBody(required = false) EvaluationWorkflowRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        String comment = request == null ? null : request.comment();
        return ResponseEntity.ok(responseFactory.ok(service.approve(principal, evaluationId, comment,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/evaluations/{evaluationId}/publish")
    @PreAuthorize("hasAuthority('evaluation:publish')")
    @Operation(summary = "Publier evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> publish(@PathVariable UUID evaluationId,
            @RequestBody(required = false) EvaluationWorkflowRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        String comment = request == null ? null : request.comment();
        return ResponseEntity.ok(responseFactory.ok(service.publish(principal, evaluationId, comment,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/evaluations/{evaluationId}/history")
    @PreAuthorize("hasAuthority('evaluation:history:read')")
    @Operation(summary = "Historique du workflow d evaluation")
    public ResponseEntity<ApiResponse<List<EvaluationHistoryView>>> history(@PathVariable UUID evaluationId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.history(principal, evaluationId)));
    }

    @GetMapping("/evaluations/{evaluationId}/report")
    @PreAuthorize("hasAuthority('evaluation:read')")
    @Operation(summary = "Rapport complet d evaluation")
    public ResponseEntity<ApiResponse<EvaluationReportView>> report(@PathVariable UUID evaluationId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.report(principal, evaluationId)));
    }

    @GetMapping("/evaluations/{evaluationId}/report-versions")
    @PreAuthorize("hasAuthority('evaluation_report:read')")
    @Operation(summary = "Versions publiees du rapport d evaluation")
    public ResponseEntity<ApiResponse<List<EvaluationReportVersionView>>> reportVersions(
            @PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.reportVersions(principal, evaluationId)));
    }

    @GetMapping("/evaluations/{evaluationId}/export")
    @PreAuthorize("hasAuthority('evaluation:export')")
    @Operation(summary = "Exporter evaluation (json, csv, pdf, docx)")
    public ResponseEntity<byte[]> export(@PathVariable UUID evaluationId,
            @RequestParam(required = false, defaultValue = "json") String format,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        EvaluationExportService.ExportResult result = exportService.export(principal, evaluationId, format);
        return ResponseEntity.ok().contentType(result.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + result.filename() + "\"")
                .body(result.content());
    }

    // ------------------------------------------------------------------
    // Equipe / evaluateurs
    // ------------------------------------------------------------------

    @GetMapping("/evaluations/{evaluationId}/evaluators")
    @PreAuthorize("hasAuthority('evaluation:read')")
    @Operation(summary = "Lister evaluateurs d une evaluation")
    public ResponseEntity<ApiResponse<List<EvaluationEvaluatorView>>> listEvaluators(
            @PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listEvaluators(principal, evaluationId)));
    }

    @PostMapping("/evaluations/{evaluationId}/evaluators")
    @PreAuthorize("hasAuthority('evaluation:assign')")
    @Operation(summary = "Affecter un evaluateur")
    public ResponseEntity<ApiResponse<EvaluationEvaluatorView>> addEvaluator(@PathVariable UUID evaluationId,
            @Valid @RequestBody EvaluationEvaluatorRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        EvaluationEvaluatorView created = service.addEvaluator(principal, evaluationId, request, ClientInfo.ip(http),
                ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluations/" + evaluationId + "/evaluators/"
                + created.id())).body(responseFactory.ok(created));
    }

    @PatchMapping("/evaluations/{evaluationId}/evaluators/{evaluatorId}")
    @PreAuthorize("hasAuthority('evaluation:assign')")
    @Operation(summary = "Modifier le role d un evaluateur")
    public ResponseEntity<ApiResponse<EvaluationEvaluatorView>> updateEvaluator(@PathVariable UUID evaluationId,
            @PathVariable UUID evaluatorId, @Valid @RequestBody EvaluationEvaluatorRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateEvaluator(principal, evaluationId, evaluatorId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @DeleteMapping("/evaluations/{evaluationId}/evaluators/{evaluatorId}")
    @PreAuthorize("hasAuthority('evaluation:assign')")
    @Operation(summary = "Retirer un evaluateur")
    public ResponseEntity<Void> removeEvaluator(@PathVariable UUID evaluationId, @PathVariable UUID evaluatorId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.removeEvaluator(principal, evaluationId, evaluatorId, ClientInfo.ip(http),
                ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Criteres
    // ------------------------------------------------------------------

    @PostMapping("/evaluations/{evaluationId}/criteria")
    @PreAuthorize("hasAuthority('evaluation_criterion:create')")
    @Operation(summary = "Ajouter critere OCDE-CAD")
    public ResponseEntity<ApiResponse<CriterionView>> addCriterion(@PathVariable UUID evaluationId,
            @Valid @RequestBody CriterionRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        CriterionView created = service.addCriterion(principal, evaluationId, request, ClientInfo.ip(http),
                ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluation-criteria/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/evaluations/{evaluationId}/criteria")
    @PreAuthorize("hasAuthority('evaluation_criterion:read')")
    @Operation(summary = "Lister criteres evaluation")
    public ResponseEntity<ApiResponse<List<CriterionView>>> listCriteria(@PathVariable UUID evaluationId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listCriteria(principal, evaluationId)));
    }

    @PatchMapping("/evaluation-criteria/{criterionId}")
    @PreAuthorize("hasAuthority('evaluation_criterion:update')")
    @Operation(summary = "Modifier critere evaluation")
    public ResponseEntity<ApiResponse<CriterionView>> updateCriterion(@PathVariable UUID criterionId,
            @RequestBody CriterionRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateCriterion(principal, criterionId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    // ------------------------------------------------------------------
    // Questions et reponses
    // ------------------------------------------------------------------

    @PostMapping("/evaluations/{evaluationId}/questions")
    @PreAuthorize("hasAuthority('evaluation_question:create')")
    @Operation(summary = "Ajouter question evaluation")
    public ResponseEntity<ApiResponse<QuestionView>> addQuestion(@PathVariable UUID evaluationId,
            @Valid @RequestBody QuestionRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        QuestionView created = service.addQuestion(principal, evaluationId, request, ClientInfo.ip(http),
                ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluations/" + evaluationId + "/questions/"
                + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/evaluations/{evaluationId}/questions")
    @PreAuthorize("hasAuthority('evaluation_question:read')")
    @Operation(summary = "Lister questions evaluation")
    public ResponseEntity<ApiResponse<List<QuestionView>>> listQuestions(@PathVariable UUID evaluationId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listQuestions(principal, evaluationId)));
    }

    @PatchMapping("/evaluation-questions/{questionId}")
    @PreAuthorize("hasAuthority('evaluation_question:update')")
    @Operation(summary = "Modifier question evaluation")
    public ResponseEntity<ApiResponse<QuestionView>> updateQuestion(@PathVariable UUID questionId,
            @RequestBody QuestionRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateQuestion(principal, questionId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @DeleteMapping("/evaluation-questions/{questionId}")
    @PreAuthorize("hasAuthority('evaluation_question:delete')")
    @Operation(summary = "Supprimer question evaluation")
    public ResponseEntity<Void> deleteQuestion(@PathVariable UUID questionId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.deleteQuestion(principal, questionId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/evaluation-questions/{questionId}/response")
    @PreAuthorize("hasAuthority('evaluation_question:respond')")
    @Operation(summary = "Repondre a une question evaluation")
    public ResponseEntity<ApiResponse<QuestionView>> respond(@PathVariable UUID questionId,
            @RequestBody QuestionResponseRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.respond(principal, questionId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    // ------------------------------------------------------------------
    // Methodes
    // ------------------------------------------------------------------

    @PostMapping("/evaluations/{evaluationId}/methods")
    @PreAuthorize("hasAuthority('evaluation_method:create')")
    @Operation(summary = "Ajouter methode evaluation")
    public ResponseEntity<ApiResponse<MethodView>> addMethod(@PathVariable UUID evaluationId,
            @Valid @RequestBody MethodRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        MethodView created = service.addMethod(principal, evaluationId, request, ClientInfo.ip(http),
                ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluations/" + evaluationId + "/methods/"
                + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/evaluations/{evaluationId}/methods")
    @PreAuthorize("hasAuthority('evaluation_method:read')")
    @Operation(summary = "Lister methodes evaluation")
    public ResponseEntity<ApiResponse<List<MethodView>>> listMethods(@PathVariable UUID evaluationId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listMethods(principal, evaluationId)));
    }

    @PatchMapping("/evaluation-methods/{methodId}")
    @PreAuthorize("hasAuthority('evaluation_method:update')")
    @Operation(summary = "Modifier methode evaluation")
    public ResponseEntity<ApiResponse<MethodView>> updateMethod(@PathVariable UUID methodId,
            @RequestBody MethodRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateMethod(principal, methodId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @DeleteMapping("/evaluation-methods/{methodId}")
    @PreAuthorize("hasAuthority('evaluation_method:delete')")
    @Operation(summary = "Supprimer methode evaluation")
    public ResponseEntity<Void> deleteMethod(@PathVariable UUID methodId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.deleteMethod(principal, methodId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Constats et preuves
    // ------------------------------------------------------------------

    @PostMapping("/evaluations/{evaluationId}/findings")
    @PreAuthorize("hasAuthority('evaluation_finding:create')")
    @Operation(summary = "Ajouter constat evaluation")
    public ResponseEntity<ApiResponse<FindingView>> addFinding(@PathVariable UUID evaluationId,
            @Valid @RequestBody FindingRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        FindingView created = service.addFinding(principal, evaluationId, request, ClientInfo.ip(http),
                ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluation-findings/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/evaluations/{evaluationId}/findings")
    @PreAuthorize("hasAuthority('evaluation_finding:read')")
    @Operation(summary = "Lister constats evaluation")
    public ResponseEntity<ApiResponse<List<FindingView>>> listFindings(@PathVariable UUID evaluationId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listFindings(principal, evaluationId)));
    }

    @PatchMapping("/evaluation-findings/{findingId}")
    @PreAuthorize("hasAuthority('evaluation_finding:update')")
    @Operation(summary = "Modifier constat evaluation")
    public ResponseEntity<ApiResponse<FindingView>> updateFinding(@PathVariable UUID findingId,
            @RequestBody FindingRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateFinding(principal, findingId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @DeleteMapping("/evaluation-findings/{findingId}")
    @PreAuthorize("hasAuthority('evaluation_finding:delete')")
    @Operation(summary = "Supprimer constat evaluation")
    public ResponseEntity<Void> deleteFinding(@PathVariable UUID findingId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.deleteFinding(principal, findingId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/findings/{findingId}/evidence")
    @PreAuthorize("hasAuthority('evaluation_evidence:create')")
    @Operation(summary = "Lier preuve a constat")
    public ResponseEntity<ApiResponse<EvidenceView>> addEvidence(@PathVariable UUID findingId,
            @Valid @RequestBody EvidenceRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        EvidenceView created = service.addEvidence(principal, findingId, request, ClientInfo.ip(http),
                ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluation-evidence/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/findings/{findingId}/evidence")
    @PreAuthorize("hasAuthority('evaluation_evidence:read')")
    @Operation(summary = "Lister preuves constat")
    public ResponseEntity<ApiResponse<List<EvidenceView>>> listEvidence(@PathVariable UUID findingId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listEvidence(principal, findingId)));
    }

    @DeleteMapping("/evaluation-evidence/{evidenceId}")
    @PreAuthorize("hasAuthority('evaluation_evidence:delete')")
    @Operation(summary = "Supprimer preuve constat")
    public ResponseEntity<Void> deleteEvidence(@PathVariable UUID evidenceId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.deleteEvidence(principal, evidenceId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Recommandations
    // ------------------------------------------------------------------

    @PostMapping("/evaluations/{evaluationId}/recommendations")
    @PreAuthorize("hasAuthority('recommendation:create')")
    @Operation(summary = "Creer recommandation")
    public ResponseEntity<ApiResponse<RecommendationView>> createRecommendation(@PathVariable UUID evaluationId,
            @Valid @RequestBody CreateRecommendationRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        RecommendationView created = service.createRecommendation(principal, evaluationId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/recommendations/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/evaluations/{evaluationId}/recommendations")
    @PreAuthorize("hasAuthority('recommendation:read')")
    @Operation(summary = "Lister recommandations d une evaluation")
    public ResponseEntity<ApiResponse<List<RecommendationView>>> listRecommendations(
            @PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listRecommendations(principal, evaluationId)));
    }

    @GetMapping("/recommendations")
    @PreAuthorize("hasAuthority('recommendation:read')")
    @Operation(summary = "Lister recommandations transversales")
    public ResponseEntity<ApiResponse<List<RecommendationView>>> listRecommendationsTransversal(
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID ownerId,
            @RequestParam(required = false, defaultValue = "false") boolean overdue,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listRecommendationsTransversal(principal, projectId,
                status, ownerId, overdue)));
    }

    @GetMapping("/recommendations/summary")
    @PreAuthorize("hasAuthority('recommendation:read')")
    @Operation(summary = "Suivi agrege des recommandations")
    public ResponseEntity<ApiResponse<RecommendationSummaryView>> recommendationSummary(
            @RequestParam(required = false) UUID projectId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.recommendationSummary(principal, projectId)));
    }

    @GetMapping("/recommendations/{recommendationId}")
    @PreAuthorize("hasAuthority('recommendation:read')")
    @Operation(summary = "Obtenir recommandation")
    public ResponseEntity<ApiResponse<RecommendationView>> getRecommendation(
            @PathVariable UUID recommendationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.getRecommendation(principal, recommendationId)));
    }

    @PatchMapping("/recommendations/{recommendationId}")
    @PreAuthorize("hasAuthority('recommendation:update')")
    @Operation(summary = "Modifier recommandation")
    public ResponseEntity<ApiResponse<RecommendationView>> updateRecommendation(
            @PathVariable UUID recommendationId, @RequestBody UpdateRecommendationRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateRecommendation(principal, recommendationId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/recommendations/{recommendationId}/assign")
    @PreAuthorize("hasAuthority('recommendation:assign')")
    @Operation(summary = "Affecter recommandation")
    public ResponseEntity<ApiResponse<RecommendationView>> assignRecommendation(
            @PathVariable UUID recommendationId, @Valid @RequestBody AssignRecommendationRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.assignRecommendation(principal, recommendationId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/recommendations/{recommendationId}/progress")
    @PreAuthorize("hasAuthority('recommendation:progress')")
    @Operation(summary = "Mettre a jour l avancement d une recommandation")
    public ResponseEntity<ApiResponse<RecommendationUpdateView>> progressRecommendation(
            @PathVariable UUID recommendationId, @RequestBody RecommendationProgressRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.progressRecommendation(principal, recommendationId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/recommendations/{recommendationId}/implement")
    @PreAuthorize("hasAuthority('recommendation:implement')")
    @Operation(summary = "Marquer une recommandation comme mise en oeuvre")
    public ResponseEntity<ApiResponse<RecommendationView>> implementRecommendation(
            @PathVariable UUID recommendationId,
            @RequestBody(required = false) RecommendationImplementRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.implementRecommendation(principal, recommendationId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/recommendations/{recommendationId}/verify")
    @PreAuthorize("hasAuthority('recommendation:verify')")
    @Operation(summary = "Verifier la mise en oeuvre d une recommandation")
    public ResponseEntity<ApiResponse<RecommendationView>> verifyRecommendation(
            @PathVariable UUID recommendationId,
            @RequestBody(required = false) RecommendationVerifyRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.verifyRecommendation(principal, recommendationId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/recommendations/{recommendationId}/close")
    @PreAuthorize("hasAuthority('recommendation:close')")
    @Operation(summary = "Cloturer une recommandation verifiee")
    public ResponseEntity<ApiResponse<RecommendationView>> closeRecommendation(
            @PathVariable UUID recommendationId,
            @RequestBody(required = false) RecommendationCloseRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.closeRecommendation(principal, recommendationId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/recommendations/{recommendationId}/cancel")
    @PreAuthorize("hasAuthority('recommendation:cancel')")
    @Operation(summary = "Annuler une recommandation avec motif")
    public ResponseEntity<ApiResponse<RecommendationView>> cancelRecommendation(
            @PathVariable UUID recommendationId,
            @RequestBody(required = false) RecommendationCancelRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.cancelRecommendation(principal, recommendationId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/recommendations/{recommendationId}/updates")
    @PreAuthorize("hasAuthority('recommendation:read')")
    @Operation(summary = "Historique de suivi d une recommandation")
    public ResponseEntity<ApiResponse<List<RecommendationUpdateView>>> recommendationUpdates(
            @PathVariable UUID recommendationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.recommendationUpdates(principal, recommendationId)));
    }
}
