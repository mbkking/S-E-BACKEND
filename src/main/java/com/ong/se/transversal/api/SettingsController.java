// Controleur REST M11 : parametres.
package com.ong.se.transversal.api;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.transversal.api.dto.RiskMatrixView;
import com.ong.se.transversal.api.dto.SettingView;
import com.ong.se.transversal.api.dto.SettingsPatchRequest;
import com.ong.se.transversal.application.TransversalService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/v1/settings")
@Tag(name = "Settings")
public class SettingsController {
    private final TransversalService service;
    private final ApiResponseFactory responseFactory;
    public SettingsController(TransversalService service, ApiResponseFactory responseFactory) { this.service = service; this.responseFactory = responseFactory; }

    @GetMapping
    @PreAuthorize("hasAuthority('setting:read')")
    public ResponseEntity<ApiResponse<List<SettingView>>> getSettings() { return ResponseEntity.ok(responseFactory.ok(service.getSettings())); }

    @PatchMapping
    @PreAuthorize("hasAuthority('setting:update')")
    public ResponseEntity<ApiResponse<List<SettingView>>> patchSettings(@RequestBody SettingsPatchRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.patchSettings(principal, request == null ? java.util.Map.of() : request.settings(), ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/risk-matrix")
    @PreAuthorize("hasAuthority('setting:read')")
    public ResponseEntity<ApiResponse<RiskMatrixView>> getRiskMatrix() { return ResponseEntity.ok(responseFactory.ok(service.getRiskMatrix())); }

    @PutMapping("/risk-matrix")
    @PreAuthorize("hasAuthority('setting:update')")
    public ResponseEntity<ApiResponse<RiskMatrixView>> putRiskMatrix(@RequestBody RiskMatrixView request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.putRiskMatrix(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
}
