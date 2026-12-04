// Controleur REST des delegations d approbation (A2.6 MVP).
package com.ong.se.identity.api;
import java.net.URI; import java.util.List; import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.ApiResponse; import com.ong.se.common.api.ApiResponseFactory; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.identity.api.dto.ApprovalDelegationRequest; import com.ong.se.identity.api.dto.ApprovalDelegationView; import com.ong.se.identity.application.ApprovalDelegationService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController
@RequestMapping("/api/v1/delegations")
@Tag(name = "Delegations")
public class ApprovalDelegationController {
    private final ApprovalDelegationService service; private final ApiResponseFactory responseFactory;
    public ApprovalDelegationController(ApprovalDelegationService service, ApiResponseFactory responseFactory) { this.service = service; this.responseFactory = responseFactory; }
    @GetMapping("/mine")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lister mes delegations", description = "Liste les delegations creees par l utilisateur courant.")
    public ResponseEntity<ApiResponse<List<ApprovalDelegationView>>> mine(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listMine(principal)));
    }
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Creer delegation", description = "Cree une delegation d approbation scopee projet/module.")
    public ResponseEntity<ApiResponse<ApprovalDelegationView>> create(@Valid @RequestBody ApprovalDelegationRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        ApprovalDelegationView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/delegations/" + created.id())).body(responseFactory.ok(created));
    }
    @DeleteMapping("/{delegationId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Revoquer delegation", description = "Revoque une delegation creee par l utilisateur courant.")
    public ResponseEntity<Void> revoke(@PathVariable UUID delegationId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.revoke(principal, delegationId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }
}
