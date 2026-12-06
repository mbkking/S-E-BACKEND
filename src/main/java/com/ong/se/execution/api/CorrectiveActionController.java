// Controleur REST M5 : actions correctives.
package com.ong.se.execution.api;

import java.net.URI;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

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
import com.ong.se.execution.api.dto.AssignCorrectiveActionRequest;
import com.ong.se.execution.api.dto.CloseCorrectiveActionRequest;
import com.ong.se.execution.api.dto.CorrectiveActionProgressRequest;
import com.ong.se.execution.api.dto.CorrectiveActionView;
import com.ong.se.execution.api.dto.CreateCorrectiveActionRequest;
import com.ong.se.execution.api.dto.UpdateCorrectiveActionRequest;
import com.ong.se.execution.application.ExecutionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/corrective-actions")
@Validated
@Tag(name = "Actions correctives")
public class CorrectiveActionController {
    private static final SortWhitelist SORT_WHITELIST = SortWhitelist.of("createdAt", "dueDate", "status", "priority")
            .withDefault("createdAt", org.springframework.data.domain.Sort.Direction.DESC);
    private final ExecutionService service;
    private final PageRequestFactory pageRequestFactory;
    private final ApiResponseFactory responseFactory;

    public CorrectiveActionController(ExecutionService service, PageRequestFactory pageRequestFactory,
            ApiResponseFactory responseFactory) {
        this.service = service;
        this.pageRequestFactory = pageRequestFactory;
        this.responseFactory = responseFactory;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('corrective_action:create')")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Créé"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Creer action corrective")
    public ResponseEntity<ApiResponse<CorrectiveActionView>> create(@Valid @RequestBody CreateCorrectiveActionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        CorrectiveActionView created = service.createCorrectiveAction(principal, request, ClientInfo.ip(http),
                ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/corrective-actions/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('corrective_action:read')")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Lister actions correctives")
    public ResponseEntity<ApiResponse<PageResponse<CorrectiveActionView>>> list(
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID ownerId,
            @RequestParam(required = false) UUID activityId,
            @RequestParam(required = false) UUID riskId,
            @RequestParam(required = false) UUID recommendationId,
            @RequestParam(required = false) LocalDate dueBefore,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
                SORT_WHITELIST);
        Page<CorrectiveActionView> result = service.listCorrectiveActions(principal, projectId, status, ownerId,
                activityId, riskId, recommendationId, dueBefore, pageable);
        String sortString = pageable.getSort().stream()
                .map(o -> o.getProperty() + "," + o.getDirection().name().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(","));
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('corrective_action:read')")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Detail action corrective et historique")
    public ResponseEntity<ApiResponse<Map<String, Object>>> get(@PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("action", service.getCorrectiveAction(principal, id));
        out.put("updates", service.correctiveActionUpdates(principal, id));
        return ResponseEntity.ok(responseFactory.ok(out));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('corrective_action:update')")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Modifier action corrective")
    public ResponseEntity<ApiResponse<CorrectiveActionView>> update(@PathVariable UUID id,
            @RequestBody UpdateCorrectiveActionRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateCorrectiveAction(principal, id, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('corrective_action:assign')")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Affecter action corrective")
    public ResponseEntity<ApiResponse<CorrectiveActionView>> assign(@PathVariable UUID id,
            @Valid @RequestBody AssignCorrectiveActionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.assignCorrectiveAction(principal, id, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/{id}/update-progress")
    @PreAuthorize("hasAuthority('corrective_action:update_progress')")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Mettre a jour avancement action corrective")
    public ResponseEntity<ApiResponse<CorrectiveActionView>> updateProgress(@PathVariable UUID id,
            @RequestBody CorrectiveActionProgressRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateCorrectiveActionProgress(principal, id, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAuthority('corrective_action:verify')")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Verifier l'efficacite d'une action corrective")
    public ResponseEntity<ApiResponse<CorrectiveActionView>> verify(@PathVariable UUID id,
            @RequestBody(required = false) CloseCorrectiveActionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.verifyCorrectiveAction(principal, id, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAuthority('corrective_action:close')")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Cloturer action corrective")
    public ResponseEntity<ApiResponse<CorrectiveActionView>> close(@PathVariable UUID id,
            @RequestBody(required = false) CloseCorrectiveActionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.closeCorrectiveAction(principal, id, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('corrective_action:close')")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requête invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Interdit"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Introuvable"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflit")})
    @Operation(summary = "Annuler action corrective (motif obligatoire)")
    public ResponseEntity<ApiResponse<CorrectiveActionView>> cancel(@PathVariable UUID id,
            @RequestBody(required = false) CloseCorrectiveActionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.cancelCorrectiveAction(principal, id, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
}
