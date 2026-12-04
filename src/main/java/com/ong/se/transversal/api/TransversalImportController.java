// Controleur REST M11 : imports.
package com.ong.se.transversal.api;
import java.nio.charset.StandardCharsets; import java.util.UUID;
import org.springframework.http.MediaType; import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping; import org.springframework.web.bind.annotation.PathVariable; import org.springframework.web.bind.annotation.PostMapping; import org.springframework.web.bind.annotation.RequestMapping; import org.springframework.web.bind.annotation.RequestParam; import org.springframework.web.bind.annotation.RestController; import org.springframework.web.multipart.MultipartFile;
import com.ong.se.common.api.ApiResponse; import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.error.ApiException; import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.transversal.api.dto.ImportJobErrorsView; import com.ong.se.transversal.api.dto.ImportJobView;
import com.ong.se.transversal.application.TransversalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/v1/imports")
@Tag(name = "Imports")
public class TransversalImportController {
    private final TransversalService service; private final ApiResponseFactory responseFactory;
    public TransversalImportController(TransversalService service, ApiResponseFactory responseFactory) { this.service = service; this.responseFactory = responseFactory; }

    @PostMapping(value = "/projects", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('import:project')")
    @Operation(summary = "Importer projets", description = "Import CSV/XLSX projets (MVP borne). Droit: import:project.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Job import cree"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Fichier invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<ImportJobView>> importProjects(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) { return ResponseEntity.ok(responseFactory.ok(doImport(principal, "PROJECTS", file, http))); }

    @PostMapping(value = "/beneficiaries", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('import:beneficiary')")
    @Operation(summary = "Importer beneficiaires", description = "Import CSV/XLSX beneficiaires (MVP borne). Droit: import:beneficiary.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Job import cree"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Fichier invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<ImportJobView>> importBeneficiaries(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) { return ResponseEntity.ok(responseFactory.ok(doImport(principal, "BENEFICIARIES", file, http))); }

    @PostMapping(value = "/indicators", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('import:indicator')")
    @Operation(summary = "Importer indicateurs/realisations", description = "Import CSV/XLSX indicateurs/realisations (MVP borne). Droit: import:indicator.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Job import cree"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Fichier invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<ImportJobView>> importIndicators(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) { return ResponseEntity.ok(responseFactory.ok(doImport(principal, "INDICATORS", file, http))); }

    @PostMapping(value = "/regions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('reference:manage')")
    @Operation(summary = "Importer regions CSV")
    public ResponseEntity<ApiResponse<ImportJobView>> importRegions(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) { return ResponseEntity.ok(responseFactory.ok(doImport(principal, "REGIONS", file, http))); }

    @PostMapping(value = "/departments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('reference:manage')")
    @Operation(summary = "Importer departements CSV")
    public ResponseEntity<ApiResponse<ImportJobView>> importDepartments(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) { return ResponseEntity.ok(responseFactory.ok(doImport(principal, "DEPARTMENTS", file, http))); }

    @PostMapping(value = "/communes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('reference:manage')")
    @Operation(summary = "Importer communes CSV")
    public ResponseEntity<ApiResponse<ImportJobView>> importCommunes(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) { return ResponseEntity.ok(responseFactory.ok(doImport(principal, "COMMUNES", file, http))); }

    @PostMapping(value = "/villages", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('reference:manage')")
    @Operation(summary = "Importer villages CSV")
    public ResponseEntity<ApiResponse<ImportJobView>> importVillages(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) { return ResponseEntity.ok(responseFactory.ok(doImport(principal, "VILLAGES", file, http))); }

    @GetMapping("/{jobId}")
    @PreAuthorize("hasAuthority('import:read')")
    @Operation(summary = "Statut import", description = "Retourne le statut et compteurs du job import. Droit: import:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Statut import"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<ImportJobView>> get(@PathVariable UUID jobId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.getImport(principal, jobId))); }

    @GetMapping("/{jobId}/errors")
    @PreAuthorize("hasAuthority('import:read')")
    @Operation(summary = "Erreurs import", description = "Retourne le rapport d erreurs ligne par ligne. Droit: import:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Erreurs import"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<ImportJobErrorsView>> errors(@PathVariable UUID jobId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.getImportErrors(principal, jobId))); }

    private ImportJobView doImport(AuthenticatedUser principal, String type, MultipartFile file, HttpServletRequest http) {
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            return service.createImport(principal, type, file.getOriginalFilename(), content, ClientInfo.ip(http), ClientInfo.userAgent(http));
        } catch (Exception e) { throw new ApiException(ErrorCode.BAD_REQUEST, "Fichier import invalide"); }
    }
}
