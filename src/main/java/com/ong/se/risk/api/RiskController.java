// Controleur REST M9 : risques et mesures d'attenuation.
package com.ong.se.risk.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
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
import com.ong.se.risk.application.RiskService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Risks")
public class RiskController {
    private static final SortWhitelist SORT = SortWhitelist.of("createdAt", "criticality", "status", "title");
    private final RiskService service;
    private final ApiResponseFactory responseFactory;
    private final PageRequestFactory pageRequestFactory;

    public RiskController(RiskService service, ApiResponseFactory responseFactory, PageRequestFactory pageRequestFactory) {
        this.service = service; this.responseFactory = responseFactory; this.pageRequestFactory = pageRequestFactory;
    }
    private String sortString(Pageable pageable) { return pageable.getSort().isSorted() ? pageable.getSort().toList().get(0).getProperty() + "," + pageable.getSort().toList().get(0).getDirection().name().toLowerCase() : null; }

    @GetMapping("/risks")
    @PreAuthorize("hasAuthority('risk:read')")
    @Operation(summary = "Lister risques")
    public ResponseEntity<ApiResponse<PageResponse<RiskView>>> list(@RequestParam(required=false) UUID projectId, @RequestParam(required=false) String category, @RequestParam(required=false) String status, @RequestParam(required=false) UUID ownerId, @RequestParam(required=false) String severity, @RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT);
        Page<RiskView> result = service.list(principal, projectId, category, status, ownerId, severity, pageable);
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
    }

    @PostMapping("/risks")
    @PreAuthorize("hasAuthority('risk:create')")
    @Operation(summary = "Creer risque")
    public ResponseEntity<ApiResponse<RiskView>> create(@Valid @RequestBody CreateRiskRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        RiskView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/risks/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/risks/{riskId}")
    @PreAuthorize("hasAuthority('risk:read')")
    @Operation(summary = "Obtenir risque")
    public ResponseEntity<ApiResponse<RiskView>> get(@PathVariable UUID riskId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.get(principal, riskId))); }

    @PatchMapping("/risks/{riskId}")
    @PreAuthorize("hasAuthority('risk:update')")
    @Operation(summary = "Modifier risque")
    public ResponseEntity<ApiResponse<RiskView>> update(@PathVariable UUID riskId, @RequestBody UpdateRiskRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.update(principal, riskId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/risks/{riskId}/history")
    @PreAuthorize("hasAuthority('risk:history:read')")
    @Operation(summary = "Historique risque")
    public ResponseEntity<ApiResponse<List<RiskHistoryView>>> history(@PathVariable UUID riskId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.listHistory(principal, riskId))); }

    @PostMapping("/risks/{riskId}/assessments")
    @PreAuthorize("hasAuthority('risk:assess')")
    @Operation(summary = "Ajouter evaluation risque")
    public ResponseEntity<ApiResponse<AssessmentView>> addAssessment(@PathVariable UUID riskId, @Valid @RequestBody AssessmentRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        AssessmentView created = service.addAssessment(principal, riskId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/risks/" + riskId + "/assessments/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/risks/{riskId}/assessments")
    @PreAuthorize("hasAuthority('risk:read')")
    @Operation(summary = "Lister evaluations risque")
    public ResponseEntity<ApiResponse<List<AssessmentView>>> listAssessments(@PathVariable UUID riskId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.listAssessments(principal, riskId))); }

    @PostMapping("/risks/{riskId}/residual")
    @PreAuthorize("hasAuthority('risk:assess_residual')")
    @Operation(summary = "Evaluer le risque residuel")
    public ResponseEntity<ApiResponse<AssessmentView>> addResidual(@PathVariable UUID riskId, @Valid @RequestBody AssessmentRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        AssessmentView created = service.addResidual(principal, riskId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/risks/" + riskId + "/assessments/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/risks/{riskId}/residual")
    @PreAuthorize("hasAuthority('risk:read')")
    @Operation(summary = "Obtenir le risque residuel")
    public ResponseEntity<ApiResponse<AssessmentView>> getResidual(@PathVariable UUID riskId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.getResidual(principal, riskId))); }

    @PostMapping("/risks/{riskId}/mitigations")
    @PreAuthorize("hasAuthority('risk:mitigate')")
    @Operation(summary = "Creer mitigation")
    public ResponseEntity<ApiResponse<MitigationView>> addMitigation(@PathVariable UUID riskId, @Valid @RequestBody MitigationRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        MitigationView created = service.addMitigation(principal, riskId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/mitigations/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/risks/{riskId}/mitigations")
    @PreAuthorize("hasAuthority('risk:read')")
    @Operation(summary = "Lister mitigations")
    public ResponseEntity<ApiResponse<List<MitigationView>>> listMitigations(@PathVariable UUID riskId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.listMitigations(principal, riskId))); }

    @PatchMapping("/mitigations/{mitigationId}")
    @PreAuthorize("hasAuthority('risk:mitigate')")
    @Operation(summary = "Modifier mitigation")
    public ResponseEntity<ApiResponse<MitigationView>> updateMitigation(@PathVariable UUID mitigationId, @RequestBody MitigationRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateMitigation(principal, mitigationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/mitigations/{mitigationId}/progress")
    @PreAuthorize("hasAuthority('risk:mitigate')")
    @Operation(summary = "Progres mitigation")
    public ResponseEntity<ApiResponse<MitigationView>> progressMitigation(@PathVariable UUID mitigationId, @RequestBody MitigationProgressRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.progressMitigation(principal, mitigationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/mitigations/{mitigationId}/updates")
    @PreAuthorize("hasAuthority('risk:read')")
    @Operation(summary = "Historique des avancements d'une mitigation", description = "Mises a jour d'avancement "
            + "(taux, etat, commentaire, preuve, auteur), de la plus ancienne a la plus recente. B39. Droit: risk:read.")
    public ResponseEntity<ApiResponse<List<com.ong.se.risk.api.dto.MitigationUpdateView>>> listMitigationUpdates(@PathVariable UUID mitigationId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listMitigationUpdates(principal, mitigationId)));
    }

    @PostMapping("/mitigations/{mitigationId}/verify")
    @PreAuthorize("hasAuthority('risk:verify_mitigation')")
    @Operation(summary = "Verifier mitigation")
    public ResponseEntity<ApiResponse<MitigationView>> verifyMitigation(@PathVariable UUID mitigationId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.verifyMitigation(principal, mitigationId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/risks/{riskId}/link-corrective-action")
    @PreAuthorize("hasAuthority('risk:update')")
    @Operation(summary = "Lier action corrective")
    public ResponseEntity<ApiResponse<RiskView>> linkCorrectiveAction(@PathVariable UUID riskId, @Valid @RequestBody LinkCorrectiveActionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.linkCorrectiveAction(principal, riskId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/risks/{riskId}/close")
    @PreAuthorize("hasAuthority('risk:close')")
    @Operation(summary = "Clore risque")
    public ResponseEntity<ApiResponse<RiskView>> close(@PathVariable UUID riskId, @Valid @RequestBody CloseRiskRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.close(principal, riskId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/risks/{riskId}/reopen")
    @PreAuthorize("hasAuthority('risk:close')")
    @Operation(summary = "Rouvrir risque")
    public ResponseEntity<ApiResponse<RiskView>> reopen(@PathVariable UUID riskId, @Valid @RequestBody ReopenRiskRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.reopen(principal, riskId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/risks/heatmap")
    @PreAuthorize("hasAuthority('risk:heatmap')")
    @Operation(summary = "Heatmap risques")
    public ResponseEntity<ApiResponse<HeatmapView>> heatmap(@RequestParam(required=false) UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.heatmap(principal, projectId))); }
}
