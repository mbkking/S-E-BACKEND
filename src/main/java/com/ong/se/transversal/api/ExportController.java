// Controleur REST M11 : statut exports.
package com.ong.se.transversal.api;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.transversal.api.dto.ExportStatusView;
import com.ong.se.transversal.application.TransversalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/exports")
@Tag(name = "Exports")
public class ExportController {
    private final TransversalService service; private final ApiResponseFactory responseFactory;
    public ExportController(TransversalService service, ApiResponseFactory responseFactory) { this.service = service; this.responseFactory = responseFactory; }

    @GetMapping("/{jobId}")
    @PreAuthorize("hasAuthority('export:read')")
    @Operation(summary = "Statut export", description = "Retourne le statut export et lien de telechargement. Droit: export:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Statut export"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<ExportStatusView>> get(@PathVariable UUID jobId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.getExportStatus(principal, jobId))); }
}
