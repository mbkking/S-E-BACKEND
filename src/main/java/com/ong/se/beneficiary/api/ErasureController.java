// Controleur REST des demandes d effacement/anonymisation (A1.7 MVP).
package com.ong.se.beneficiary.api;
import java.net.URI; import java.util.List; import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.ApiResponse; import com.ong.se.common.api.ApiResponseFactory; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.beneficiary.api.dto.ErasureRequestCreate; import com.ong.se.beneficiary.api.dto.ErasureRequestView; import com.ong.se.beneficiary.application.ErasureService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController
@RequestMapping("/api/v1/privacy/erasure-requests")
@Tag(name = "Privacy")
public class ErasureController {
    private final ErasureService service; private final ApiResponseFactory responseFactory;
    public ErasureController(ErasureService service, ApiResponseFactory responseFactory) { this.service = service; this.responseFactory = responseFactory; }
    @GetMapping
    @PreAuthorize("hasAuthority('user:manage')")
    @Operation(summary = "Lister demandes d effacement", description = "Liste les demandes d effacement/anonymisation. Droit: user:manage.")
    public ResponseEntity<ApiResponse<List<ErasureRequestView>>> list() { return ResponseEntity.ok(responseFactory.ok(service.list())); }
    @PostMapping
    @PreAuthorize("hasAuthority('user:manage')")
    @Operation(summary = "Creer demande d effacement", description = "Cree une demande d effacement/anonymisation. Droit: user:manage.")
    public ResponseEntity<ApiResponse<ErasureRequestView>> create(@Valid @RequestBody ErasureRequestCreate request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        ErasureRequestView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/privacy/erasure-requests/" + created.id())).body(responseFactory.ok(created));
    }
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('user:manage')")
    @Operation(summary = "Approuver demande d effacement", description = "Approuve une demande d effacement. Droit: user:manage.")
    public ResponseEntity<ApiResponse<ErasureRequestView>> approve(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.approve(principal, id, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
    @PostMapping("/{id}/execute")
    @PreAuthorize("hasAuthority('user:manage')")
    @Operation(summary = "Executer demande d effacement", description = "Execute l anonymisation du sujet. Droit: user:manage.")
    public ResponseEntity<ApiResponse<ErasureRequestView>> execute(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.execute(principal, id, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
}
