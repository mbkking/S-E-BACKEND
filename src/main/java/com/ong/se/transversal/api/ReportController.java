// Controleur REST M11 : rapports.
package com.ong.se.transversal.api;
import java.net.URI; import java.util.List; import java.util.UUID;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders; import org.springframework.http.MediaType; import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping; import org.springframework.web.bind.annotation.PathVariable; import org.springframework.web.bind.annotation.PostMapping; import org.springframework.web.bind.annotation.RequestBody; import org.springframework.web.bind.annotation.RequestMapping; import org.springframework.web.bind.annotation.RequestParam; import org.springframework.web.bind.annotation.RestController;
import com.ong.se.common.api.ApiResponse; import com.ong.se.common.api.ApiResponseFactory; import com.ong.se.common.api.PageRequestFactory; import com.ong.se.common.api.PageResponse;
import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo; import com.ong.se.common.web.SortWhitelist;
import com.ong.se.transversal.api.dto.GenerateReportRequest; import com.ong.se.transversal.api.dto.ReportJobView;
import com.ong.se.transversal.application.TransversalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports")
public class ReportController {
    private static final SortWhitelist SORT = SortWhitelist.of("createdAt", "status", "reportType");
    private final TransversalService service; private final ApiResponseFactory responseFactory; private final PageRequestFactory pageRequestFactory;
    public ReportController(TransversalService service, ApiResponseFactory responseFactory, PageRequestFactory pageRequestFactory) { this.service = service; this.responseFactory = responseFactory; this.pageRequestFactory = pageRequestFactory; }

    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('report:create')")
    @Operation(summary = "Generer rapport", description = "Lance la generation d un rapport (MVP synchrone borne). Droit: report:create.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Rapport cree"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Projet non trouve")})
    public ResponseEntity<ApiResponse<ReportJobView>> generate(@Valid @RequestBody GenerateReportRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        ReportJobView job = service.generateReport(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/reports/" + job.id())).body(responseFactory.ok(job));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('report:read')")
    @Operation(summary = "Lister rapports", description = "Liste paginee des rapports. Droit: report:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Page rapports"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<PageResponse<ReportJobView>>> list(@RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT);
        Page<ReportJobView> result = service.listReports(principal, pageable);
        String sortString = pageable.getSort().isSorted() ? pageable.getSort().toList().get(0).getProperty() + "," + pageable.getSort().toList().get(0).getDirection().name().toLowerCase() : null;
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString)));
    }

    @GetMapping("/templates")
    @PreAuthorize("hasAuthority('report:read')")
    @Operation(summary = "Lister les gabarits de rapport", description = "Liste les gabarits actifs, optionnellement filtr?s par type. Droit: report:read.")
    public ResponseEntity<ApiResponse<java.util.List<com.ong.se.transversal.api.dto.ReportTemplateView>>> templates(@RequestParam(required=false) String type) {
        return ResponseEntity.ok(responseFactory.ok(service.listReportTemplates(type)));
    }

    @GetMapping("/templates/{code}")
    @PreAuthorize("hasAuthority('report:read')")
    @Operation(summary = "Obtenir un gabarit de rapport", description = "D?tail d'un gabarit. Droit: report:read.")
    public ResponseEntity<ApiResponse<com.ong.se.transversal.api.dto.ReportTemplateView>> template(@PathVariable String code) {
        return ResponseEntity.ok(responseFactory.ok(service.getReportTemplate(code)));
    }

    @PostMapping("/templates")
    @PreAuthorize("hasAuthority('report:publish')")
    @Operation(summary = "Cr?er un gabarit de rapport", description = "Cr?e un gabarit structur?. Droit: report:publish.")
    public ResponseEntity<ApiResponse<com.ong.se.transversal.api.dto.ReportTemplateView>> createTemplate(@Valid @RequestBody com.ong.se.transversal.api.dto.ReportTemplateRequest request) {
        return ResponseEntity.ok(responseFactory.ok(service.createReportTemplate(request)));
    }

    @PostMapping("/templates/{code}")
    @PreAuthorize("hasAuthority('report:publish')")
    @Operation(summary = "Mettre ? jour un gabarit de rapport", description = "Met ? jour un gabarit structur?. Droit: report:publish.")
    public ResponseEntity<ApiResponse<com.ong.se.transversal.api.dto.ReportTemplateView>> updateTemplate(@PathVariable String code, @Valid @RequestBody com.ong.se.transversal.api.dto.ReportTemplateRequest request) {
        return ResponseEntity.ok(responseFactory.ok(service.updateReportTemplate(code, request)));
    }

    @GetMapping("/{reportId}")
    @PreAuthorize("hasAuthority('report:read')")
    @Operation(summary = "Obtenir rapport", description = "Metadonnees du rapport. Hors perimetre: 404. Droit: report:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Rapport"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<ReportJobView>> get(@PathVariable UUID reportId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.getReport(principal, reportId))); }

    @GetMapping("/{reportId}/download")
    @PreAuthorize("hasAuthority('report:read')")
    @Operation(summary = "Telecharger rapport", description = "Telecharge l artefact rapport controle. Droit: report:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Fichier"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<byte[]> download(@PathVariable UUID reportId, @AuthenticationPrincipal AuthenticatedUser principal) {
        TransversalService.LoadedArtifact a = service.downloadReport(principal, reportId);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(a.contentType())).header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + a.fileName().replace("\"", "") + "\"").body(a.bytes());
    }

    @PostMapping("/{reportId}/submit")
    @PreAuthorize("hasAuthority('report:create')")
    @Operation(summary = "Soumettre rapport", description = "Soumet un rapport en revue. Droit: report:create.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Rapport soumis"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Etat non soumis")})
    public ResponseEntity<ApiResponse<ReportJobView>> submit(@PathVariable UUID reportId, @RequestBody(required=false) com.ong.se.transversal.api.dto.ReportReviewRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.submitReport(principal, reportId, request == null ? null : request.comment(), ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/{reportId}/approve")
    @PreAuthorize("hasAuthority('report:publish')")
    @Operation(summary = "Approuver rapport", description = "Approuve un rapport en revue. Droit: report:publish.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Rapport approuve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Etat non approuvable")})
    public ResponseEntity<ApiResponse<ReportJobView>> approve(@PathVariable UUID reportId, @RequestBody(required=false) com.ong.se.transversal.api.dto.ReportReviewRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.approveReport(principal, reportId, request == null ? null : request.comment(), ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/{reportId}/reject")
    @PreAuthorize("hasAuthority('report:publish')")
    @Operation(summary = "Rejeter rapport", description = "Rejette un rapport en revue. Droit: report:publish.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Rapport rejete"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Etat non rejetable")})
    public ResponseEntity<ApiResponse<ReportJobView>> reject(@PathVariable UUID reportId, @RequestBody(required=false) com.ong.se.transversal.api.dto.ReportReviewRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.rejectReport(principal, reportId, request == null ? null : request.comment(), ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/{reportId}/publish")
    @PreAuthorize("hasAuthority('report:publish')")
    @Operation(summary = "Publier rapport", description = "Fige le rapport publie avec date extraction. Droit: report:publish.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Rapport publie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Etat non publiable")})
    public ResponseEntity<ApiResponse<ReportJobView>> publish(@PathVariable UUID reportId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.publishReport(principal, reportId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/{reportId}/cancel")
    @PreAuthorize("hasAuthority('report:create')")
    @Operation(summary = "Annuler rapport", description = "Annule un job rapport si encore possible. Droit: report:create.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Rapport annule"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Rapport deja termine")})
    public ResponseEntity<ApiResponse<ReportJobView>> cancel(@PathVariable UUID reportId, @RequestBody(required=false) com.ong.se.transversal.api.dto.ReportReviewRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.cancelReport(principal, reportId, request == null ? null : request.comment(), ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/{reportId}/shares")
    @PreAuthorize("hasAuthority('report:publish')")
    @Operation(summary = "Partager rapport", description = "Partage explicite d un rapport a un utilisateur/role cible. Droit: report:publish.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Partage cree"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Requete invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<com.ong.se.transversal.application.TransversalService.ReportShareView>> share(@PathVariable UUID reportId, @RequestBody java.util.Map<String, Object> body, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        UUID targetUserId = body.get("targetUserId") == null ? null : UUID.fromString(String.valueOf(body.get("targetUserId")));
        String targetRoleCode = body.get("targetRoleCode") == null ? null : String.valueOf(body.get("targetRoleCode"));
        String permission = body.get("permission") == null ? "READ" : String.valueOf(body.get("permission"));
        java.time.Instant expiresAt = body.get("expiresAt") == null ? null : java.time.Instant.parse(String.valueOf(body.get("expiresAt")));
        String note = body.get("note") == null ? null : String.valueOf(body.get("note"));
        return ResponseEntity.ok(responseFactory.ok(service.shareReport(principal, reportId, targetUserId, targetRoleCode, permission, expiresAt, note, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/{reportId}/shares")
    @PreAuthorize("hasAuthority('report:read')")
    @Operation(summary = "Lister partages rapport", description = "Liste les partages explicites du rapport. Droit: report:read.")
    public ResponseEntity<ApiResponse<java.util.List<com.ong.se.transversal.application.TransversalService.ReportShareView>>> listShares(@PathVariable UUID reportId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listReportShares(principal, reportId)));
    }

    @PostMapping("/{reportId}/shares/{shareId}/revoke")
    @PreAuthorize("hasAuthority('report:publish')")
    @Operation(summary = "Revoquer partage rapport", description = "Revoque un partage explicite. Droit: report:publish.")
    public ResponseEntity<ApiResponse<com.ong.se.transversal.application.TransversalService.ReportShareView>> revokeShare(@PathVariable UUID reportId, @PathVariable UUID shareId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.revokeReportShare(principal, reportId, shareId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/{reportId}/shares/audit")
    @PreAuthorize("hasAuthority('report:read')")
    @Operation(summary = "Historique partage rapport", description = "Historique des actions de partage/revocation. Droit: report:read.")
    public ResponseEntity<ApiResponse<java.util.List<com.ong.se.transversal.application.TransversalService.ReportShareAuditView>>> shareAudit(@PathVariable UUID reportId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listReportShareAudit(principal, reportId)));
    }
}
