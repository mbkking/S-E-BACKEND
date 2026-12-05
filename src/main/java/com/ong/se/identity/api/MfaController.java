// Controleur REST MFA TOTP (A2.7 MVP).
package com.ong.se.identity.api;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.ApiResponse; import com.ong.se.common.api.ApiResponseFactory; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.identity.application.MfaService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
@RestController
@RequestMapping("/api/v1/auth/mfa")
@Tag(name = "MFA")
public class MfaController {
    private final MfaService service; private final ApiResponseFactory responseFactory;
    public MfaController(MfaService service, ApiResponseFactory responseFactory) { this.service = service; this.responseFactory = responseFactory; }
    public record CodeRequest(String code) {}
    @PostMapping("/enroll")
    @PreAuthorize("hasAuthority('mfa:manage_own')")
    @Operation(summary = "Demarrer enrôlement MFA", description = "Genere un secret TOTP pour l utilisateur courant.")
    public ResponseEntity<ApiResponse<MfaService.MfaEnrollView>> enroll(@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.enroll(principal, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
    @PostMapping("/verify")
    @PreAuthorize("hasAuthority('mfa:manage_own')")
    @Operation(summary = "Activer MFA", description = "Verifie un code TOTP et active le MFA.")
    public ResponseEntity<ApiResponse<MfaService.MfaStatusView>> verify(@RequestBody CodeRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.verifyEnroll(principal, request == null ? null : request.code(), ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
    @PostMapping("/disable")
    @PreAuthorize("hasAuthority('mfa:manage_own')")
    @Operation(summary = "Desactiver MFA", description = "Desactive le MFA apres verification du code.")
    public ResponseEntity<ApiResponse<Void>> disable(@RequestBody CodeRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.disable(principal, request == null ? null : request.code(), ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.ok(responseFactory.ok(null));
    }
    @GetMapping("/status")
    @PreAuthorize("hasAuthority('mfa:manage_own')")
    @Operation(summary = "Statut MFA", description = "Retourne le statut MFA de l utilisateur courant.")
    public ResponseEntity<ApiResponse<MfaService.MfaStatusView>> status(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.status(principal)));
    }
}
