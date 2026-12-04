// Controleur REST M7 : evaluations et recommandations.
package com.ong.se.evaluation.api;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
    private static final SortWhitelist EVALUATION_SORT = SortWhitelist.of("createdAt", "plannedStart", "plannedEnd", "status", "type");
    private final EvaluationService service;
    private final ApiResponseFactory responseFactory;
    private final PageRequestFactory pageRequestFactory;

    public EvaluationController(EvaluationService service, ApiResponseFactory responseFactory, PageRequestFactory pageRequestFactory) {
        this.service = service;
        this.responseFactory = responseFactory;
        this.pageRequestFactory = pageRequestFactory;
    }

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
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), EVALUATION_SORT);
        Page<EvaluationView> result = service.list(principal, projectId, type, status, from, to, pageable);
        String sortString = pageable.getSort().isSorted() ? pageable.getSort().toList().get(0).getProperty() + "," + pageable.getSort().toList().get(0).getDirection().name().toLowerCase() : null;
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString)));
    }

    @PostMapping("/evaluations")
    @PreAuthorize("hasAuthority('evaluation:create')")
    @Operation(summary = "Creer evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> create(@Valid @RequestBody CreateEvaluationRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        EvaluationView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluations/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/evaluations/{evaluationId}")
    @PreAuthorize("hasAuthority('evaluation:read')")
    @Operation(summary = "Obtenir evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> get(@PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.get(principal, evaluationId)));
    }

    @PatchMapping("/evaluations/{evaluationId}")
    @PreAuthorize("hasAuthority('evaluation:update')")
    @Operation(summary = "Modifier evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> update(@PathVariable UUID evaluationId, @RequestBody UpdateEvaluationRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.update(principal, evaluationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/evaluations/{evaluationId}/criteria")
    @PreAuthorize("hasAuthority('evaluation_criterion:create')")
    @Operation(summary = "Ajouter critere OCDE-CAD")
    public ResponseEntity<ApiResponse<CriterionView>> addCriterion(@PathVariable UUID evaluationId, @Valid @RequestBody CriterionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        CriterionView created = service.addCriterion(principal, evaluationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluation-criteria/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/evaluations/{evaluationId}/criteria")
    @PreAuthorize("hasAuthority('evaluation_criterion:read')")
    @Operation(summary = "Lister criteres evaluation")
    public ResponseEntity<ApiResponse<List<CriterionView>>> listCriteria(@PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listCriteria(principal, evaluationId)));
    }

    @PatchMapping("/evaluation-criteria/{criterionId}")
    @PreAuthorize("hasAuthority('evaluation_criterion:update')")
    @Operation(summary = "Modifier critere evaluation")
    public ResponseEntity<ApiResponse<CriterionView>> updateCriterion(@PathVariable UUID criterionId, @RequestBody CriterionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateCriterion(principal, criterionId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/evaluations/{evaluationId}/questions")
    @PreAuthorize("hasAuthority('evaluation_question:create')")
    @Operation(summary = "Ajouter question evaluation")
    public ResponseEntity<ApiResponse<QuestionView>> addQuestion(@PathVariable UUID evaluationId, @Valid @RequestBody QuestionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        QuestionView created = service.addQuestion(principal, evaluationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluations/" + evaluationId + "/questions/" + created.id())).body(responseFactory.ok(created));
    }

    @PostMapping("/evaluations/{evaluationId}/methods")
    @PreAuthorize("hasAuthority('evaluation_method:create')")
    @Operation(summary = "Ajouter methode evaluation")
    public ResponseEntity<ApiResponse<MethodView>> addMethod(@PathVariable UUID evaluationId, @Valid @RequestBody MethodRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        MethodView created = service.addMethod(principal, evaluationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evaluations/" + evaluationId + "/methods/" + created.id())).body(responseFactory.ok(created));
    }

    @PostMapping("/evaluations/{evaluationId}/findings")
    @PreAuthorize("hasAuthority('evaluation_finding:create')")
    @Operation(summary = "Ajouter constat evaluation")
    public ResponseEntity<ApiResponse<FindingView>> addFinding(@PathVariable UUID evaluationId, @Valid @RequestBody FindingRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        FindingView created = service.addFinding(principal, evaluationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/findings/" + created.id())).body(responseFactory.ok(created));
    }

    @PostMapping("/findings/{findingId}/evidence")
    @PreAuthorize("hasAuthority('evaluation_evidence:create')")
    @Operation(summary = "Lier preuve a constat")
    public ResponseEntity<ApiResponse<EvidenceView>> addEvidence(@PathVariable UUID findingId, @Valid @RequestBody EvidenceRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        EvidenceView created = service.addEvidence(principal, findingId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/evidence/" + created.id())).body(responseFactory.ok(created));
    }

    @PostMapping("/evaluations/{evaluationId}/recommendations")
    @PreAuthorize("hasAuthority('recommendation:create')")
    @Operation(summary = "Creer recommandation")
    public ResponseEntity<ApiResponse<RecommendationView>> createRecommendation(@PathVariable UUID evaluationId, @Valid @RequestBody CreateRecommendationRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        RecommendationView created = service.createRecommendation(principal, evaluationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/recommendations/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/evaluations/{evaluationId}/recommendations")
    @PreAuthorize("hasAuthority('recommendation:read')")
    @Operation(summary = "Lister recommandations")
    public ResponseEntity<ApiResponse<List<RecommendationView>>> listRecommendations(@PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listRecommendations(principal, evaluationId)));
    }

    @GetMapping("/recommendations/{recommendationId}")
    @PreAuthorize("hasAuthority('recommendation:read')")
    @Operation(summary = "Obtenir recommandation")
    public ResponseEntity<ApiResponse<RecommendationView>> getRecommendation(@PathVariable UUID recommendationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.getRecommendation(principal, recommendationId)));
    }

    @PatchMapping("/recommendations/{recommendationId}")
    @PreAuthorize("hasAuthority('recommendation:update')")
    @Operation(summary = "Modifier recommandation")
    public ResponseEntity<ApiResponse<RecommendationView>> updateRecommendation(@PathVariable UUID recommendationId, @RequestBody UpdateRecommendationRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateRecommendation(principal, recommendationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/recommendations/{recommendationId}/assign")
    @PreAuthorize("hasAuthority('recommendation:assign')")
    @Operation(summary = "Affecter recommandation")
    public ResponseEntity<ApiResponse<RecommendationView>> assignRecommendation(@PathVariable UUID recommendationId, @Valid @RequestBody AssignRecommendationRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.assignRecommendation(principal, recommendationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/recommendations/{recommendationId}/progress")
    @PreAuthorize("hasAuthority('recommendation:progress')")
    @Operation(summary = "Progres recommandation")
    public ResponseEntity<ApiResponse<RecommendationUpdateView>> progressRecommendation(@PathVariable UUID recommendationId, @RequestBody RecommendationProgressRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.progressRecommendation(principal, recommendationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/recommendations/{recommendationId}/verify")
    @PreAuthorize("hasAuthority('recommendation:verify')")
    @Operation(summary = "Verifier recommandation")
    public ResponseEntity<ApiResponse<RecommendationView>> verifyRecommendation(@PathVariable UUID recommendationId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.verifyRecommendation(principal, recommendationId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/evaluations/{evaluationId}/submit")
    @PreAuthorize("hasAuthority('evaluation:submit')")
    @Operation(summary = "Soumettre evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> submit(@PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.submit(principal, evaluationId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/evaluations/{evaluationId}/approve")
    @PreAuthorize("hasAuthority('evaluation:approve')")
    @Operation(summary = "Approuver evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> approve(@PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.approve(principal, evaluationId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/evaluations/{evaluationId}/publish")
    @PreAuthorize("hasAuthority('evaluation:publish')")
    @Operation(summary = "Publier evaluation")
    public ResponseEntity<ApiResponse<EvaluationView>> publish(@PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.publish(principal, evaluationId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/evaluations/{evaluationId}/export")
    @PreAuthorize("hasAuthority('evaluation:export')")
    @Operation(summary = "Exporter evaluation (MVP json/csv)")
    public ResponseEntity<byte[]> export(@PathVariable UUID evaluationId, @RequestParam(required = false, defaultValue = "json") String format, @AuthenticationPrincipal AuthenticatedUser principal) {
        byte[] body = service.export(principal, evaluationId, format);
        String fmt = format == null ? "json" : format.toLowerCase();
        MediaType mediaType = "csv".equals(fmt) ? MediaType.parseMediaType("text/csv") : MediaType.APPLICATION_JSON;
        String filename = "evaluation-" + evaluationId + "." + ("csv".equals(fmt) ? "csv" : "json");
        return ResponseEntity.ok().contentType(mediaType).header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"").body(body);
    }

    @GetMapping("/evaluations/{evaluationId}/questions")
    @PreAuthorize("hasAuthority('evaluation:read')")
    @Operation(summary = "Lister questions evaluation")
    public ResponseEntity<ApiResponse<List<QuestionView>>> listQuestions(@PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listQuestions(principal, evaluationId)));
    }

    @PatchMapping("/evaluation-questions/{questionId}")
    @PreAuthorize("hasAuthority('evaluation:update')")
    @Operation(summary = "Modifier question evaluation")
    public ResponseEntity<ApiResponse<QuestionView>> updateQuestion(@PathVariable UUID questionId, @RequestBody QuestionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateQuestion(principal, questionId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @DeleteMapping("/evaluation-questions/{questionId}")
    @PreAuthorize("hasAuthority('evaluation:update')")
    @Operation(summary = "Supprimer question evaluation")
    public ResponseEntity<Void> deleteQuestion(@PathVariable UUID questionId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.deleteQuestion(principal, questionId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/evaluations/{evaluationId}/methods")
    @PreAuthorize("hasAuthority('evaluation:read')")
    @Operation(summary = "Lister methodes evaluation")
    public ResponseEntity<ApiResponse<List<MethodView>>> listMethods(@PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listMethods(principal, evaluationId)));
    }

    @PatchMapping("/evaluation-methods/{methodId}")
    @PreAuthorize("hasAuthority('evaluation:update')")
    @Operation(summary = "Modifier methode evaluation")
    public ResponseEntity<ApiResponse<MethodView>> updateMethod(@PathVariable UUID methodId, @RequestBody MethodRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateMethod(principal, methodId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @DeleteMapping("/evaluation-methods/{methodId}")
    @PreAuthorize("hasAuthority('evaluation:update')")
    @Operation(summary = "Supprimer methode evaluation")
    public ResponseEntity<Void> deleteMethod(@PathVariable UUID methodId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.deleteMethod(principal, methodId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/evaluations/{evaluationId}/findings")
    @PreAuthorize("hasAuthority('evaluation:read')")
    @Operation(summary = "Lister constats evaluation")
    public ResponseEntity<ApiResponse<List<FindingView>>> listFindings(@PathVariable UUID evaluationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listFindings(principal, evaluationId)));
    }

    @PatchMapping("/evaluation-findings/{findingId}")
    @PreAuthorize("hasAuthority('evaluation:update')")
    @Operation(summary = "Modifier constat evaluation")
    public ResponseEntity<ApiResponse<FindingView>> updateFinding(@PathVariable UUID findingId, @RequestBody FindingRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateFinding(principal, findingId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @DeleteMapping("/evaluation-findings/{findingId}")
    @PreAuthorize("hasAuthority('evaluation:update')")
    @Operation(summary = "Supprimer constat evaluation")
    public ResponseEntity<Void> deleteFinding(@PathVariable UUID findingId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.deleteFinding(principal, findingId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/findings/{findingId}/evidence")
    @PreAuthorize("hasAuthority('evaluation:read')")
    @Operation(summary = "Lister preuves constat")
    public ResponseEntity<ApiResponse<List<EvidenceView>>> listEvidence(@PathVariable UUID findingId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listEvidence(principal, findingId)));
    }

    @DeleteMapping("/evaluation-evidence/{evidenceId}")
    @PreAuthorize("hasAuthority('evaluation:update')")
    @Operation(summary = "Supprimer preuve constat")
    public ResponseEntity<Void> deleteEvidence(@PathVariable UUID evidenceId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.deleteEvidence(principal, evidenceId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/recommendations")
    @PreAuthorize("hasAuthority('recommendation:read')")
    @Operation(summary = "Lister recommandations transversales")
    public ResponseEntity<ApiResponse<List<RecommendationView>>> listRecommendationsTransversal(@RequestParam(required = false) UUID projectId, @RequestParam(required = false) String status, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listRecommendationsTransversal(principal, projectId, status)));
    }
}
