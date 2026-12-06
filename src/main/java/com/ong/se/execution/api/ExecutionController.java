// Controleur REST M5 : execution, avancements, timeline et variance.
package com.ong.se.execution.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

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
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.execution.api.dto.ActivityTimelineView;
import com.ong.se.execution.api.dto.CreateProgressRequest;
import com.ong.se.execution.api.dto.ExecutionSummaryView;
import com.ong.se.execution.api.dto.ProgressDecisionRequest;
import com.ong.se.execution.api.dto.ProgressView;
import com.ong.se.execution.api.dto.UpdateProgressRequest;
import com.ong.se.execution.api.dto.VarianceView;
import com.ong.se.execution.application.ExecutionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Execution")
public class ExecutionController {
    private static final String OK = "200";
    private static final String CREATED = "201";

    private final ExecutionService service;
    private final ApiResponseFactory responseFactory;

    public ExecutionController(ExecutionService service, ApiResponseFactory responseFactory) {
        this.service = service;
        this.responseFactory = responseFactory;
    }

    @GetMapping("/projects/{projectId}/execution")
    @PreAuthorize("hasAuthority('execution:read')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = OK, description = "OK"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Synthese execution projet")
    public ResponseEntity<ApiResponse<ExecutionSummaryView>> execution(@PathVariable UUID projectId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.projectExecution(principal, projectId)));
    }

    @GetMapping("/activities/{activityId}/progress")
    @PreAuthorize("hasAuthority('progress:read')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = OK, description = "OK"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Historique avancement activite")
    public ResponseEntity<ApiResponse<List<ProgressView>>> progressHistory(@PathVariable UUID activityId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listProgress(principal, activityId)));
    }

    @PostMapping("/activities/{activityId}/progress")
    @PreAuthorize("hasAuthority('progress:create')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = CREATED, description = "Créé"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Creer avancement activite")
    public ResponseEntity<ApiResponse<ProgressView>> createProgress(@PathVariable UUID activityId,
            @Valid @RequestBody CreateProgressRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        ProgressView created = service.createProgress(principal, activityId, request, ClientInfo.ip(http),
                ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/progress/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @PatchMapping("/progress/{progressId}")
    @PreAuthorize("hasAuthority('progress:update')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = OK, description = "OK"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Modifier avancement")
    public ResponseEntity<ApiResponse<ProgressView>> updateProgress(@PathVariable UUID progressId,
            @RequestBody UpdateProgressRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateProgress(principal, progressId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/progress/{progressId}/submit")
    @PreAuthorize("hasAuthority('progress:create')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = OK, description = "OK"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Soumettre avancement pour validation")
    public ResponseEntity<ApiResponse<ProgressView>> submitProgress(@PathVariable UUID progressId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.submitProgress(principal, progressId, ClientInfo.ip(http),
                ClientInfo.userAgent(http))));
    }

    @PostMapping("/progress/{progressId}/validate")
    @PreAuthorize("hasAuthority('progress:validate')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = OK, description = "OK"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Valider avancement")
    public ResponseEntity<ApiResponse<ProgressView>> validateProgress(@PathVariable UUID progressId,
            @RequestBody(required = false) ProgressDecisionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.validateProgress(principal, progressId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/progress/{progressId}/reject")
    @PreAuthorize("hasAuthority('progress:validate')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = OK, description = "OK"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Rejeter avancement (motif obligatoire)")
    public ResponseEntity<ApiResponse<ProgressView>> rejectProgress(@PathVariable UUID progressId,
            @RequestBody(required = false) ProgressDecisionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.rejectProgress(principal, progressId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/progress/{progressId}/corrective")
    @PreAuthorize("hasAuthority('progress:create')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = CREATED, description = "Créé"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Créer version corrective d'avancement")
    public ResponseEntity<ApiResponse<ProgressView>> createCorrectiveProgress(@PathVariable UUID progressId,
            @Valid @RequestBody CreateProgressRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        ProgressView created = service.createCorrectiveProgress(principal, progressId, request, ClientInfo.ip(http),
                ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/progress/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/activities/{activityId}/timeline")
    @PreAuthorize("hasAuthority('progress:read')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = OK, description = "OK"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Timeline activite (jalons, dates, avancements)")
    public ResponseEntity<ApiResponse<ActivityTimelineView>> timeline(@PathVariable UUID activityId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.timeline(principal, activityId)));
    }

    @GetMapping("/activities/overdue")
    @PreAuthorize("hasAuthority('execution:read')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = OK, description = "OK"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Activites en retard")
    public ResponseEntity<ApiResponse<List<ExecutionSummaryView.ActivityExecutionView>>> overdue(
            @RequestParam(required = false) UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.overdue(principal, projectId)));
    }

    @GetMapping("/projects/{projectId}/execution/variance")
    @PreAuthorize("hasAuthority('execution:read')")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = OK, description = "OK"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Ecarts planning realisation")
    public ResponseEntity<ApiResponse<VarianceView>> variance(@PathVariable UUID projectId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.variance(principal, projectId)));
    }
}
