// Controleur REST M11 : preferences notifications.
package com.ong.se.transversal.api;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.transversal.api.dto.NotificationPreferencesView;
import com.ong.se.transversal.application.TransversalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/v1/notifications/preferences")
@Tag(name = "Notifications")
public class NotificationController {
    private final TransversalService service;
    private final ApiResponseFactory responseFactory;
    public NotificationController(TransversalService service, ApiResponseFactory responseFactory) { this.service = service; this.responseFactory = responseFactory; }

    @GetMapping
    @PreAuthorize("hasAuthority('notification:manage')")
    @Operation(summary = "Lire preferences notifications", description = "Retourne les preferences de notification de l utilisateur. Droit: notification:manage.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Preferences"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<NotificationPreferencesView>> get(@AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.getNotificationPreferences(principal))); }

    @PutMapping
    @PreAuthorize("hasAuthority('notification:manage')")
    @Operation(summary = "Modifier preferences notifications", description = "Met a jour les canaux et types autorises. Droit: notification:manage.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Preferences mises a jour"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<NotificationPreferencesView>> put(@RequestBody NotificationPreferencesView request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.putNotificationPreferences(principal, request == null ? java.util.Map.of() : request.preferences(), ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
}
