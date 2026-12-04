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
    public ResponseEntity<ApiResponse<ImportJobView>> importProjects(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) { return ResponseEntity.ok(responseFactory.ok(doImport(principal, "PROJECTS", file, http))); }

    @PostMapping(value = "/beneficiaries", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('import:beneficiary')")
    public ResponseEntity<ApiResponse<ImportJobView>> importBeneficiaries(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) { return ResponseEntity.ok(responseFactory.ok(doImport(principal, "BENEFICIARIES", file, http))); }

    @PostMapping(value = "/indicators", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('import:indicator')")
    public ResponseEntity<ApiResponse<ImportJobView>> importIndicators(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) { return ResponseEntity.ok(responseFactory.ok(doImport(principal, "INDICATORS", file, http))); }

    @GetMapping("/{jobId}")
    @PreAuthorize("hasAuthority('import:read')")
    public ResponseEntity<ApiResponse<ImportJobView>> get(@PathVariable UUID jobId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.getImport(principal, jobId))); }

    @GetMapping("/{jobId}/errors")
    @PreAuthorize("hasAuthority('import:read')")
    public ResponseEntity<ApiResponse<ImportJobErrorsView>> errors(@PathVariable UUID jobId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.getImportErrors(principal, jobId))); }

    private ImportJobView doImport(AuthenticatedUser principal, String type, MultipartFile file, HttpServletRequest http) {
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            return service.createImport(principal, type, file.getOriginalFilename(), content, ClientInfo.ip(http), ClientInfo.userAgent(http));
        } catch (Exception e) { throw new ApiException(ErrorCode.BAD_REQUEST, "Fichier import invalide"); }
    }
}
