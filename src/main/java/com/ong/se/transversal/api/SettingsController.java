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
import com.ong.se.transversal.api.dto.SettingSchemaView;
import com.ong.se.transversal.api.dto.SettingView;
import com.ong.se.transversal.api.dto.SettingsPatchRequest;
import com.ong.se.transversal.application.TransversalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lire parametres", description = "Retourne les parametres non secrets autorises a tout utilisateur authentifie (nom et preferences d'affichage de l'organisation). La modification reste reservee a setting:update.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Parametres"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie")})
    public ResponseEntity<ApiResponse<List<SettingView>>> getSettings() { return ResponseEntity.ok(responseFactory.ok(service.getSettings())); }

    @GetMapping("/schema")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Schema des parametres", description = "Liste les cles de parametres reconnues avec leur type, leur valeur par defaut et leur usage (B16). Accessible a tout utilisateur authentifie.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Schema des cles reconnues"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie")})
    public ResponseEntity<ApiResponse<List<SettingSchemaView>>> getSettingsSchema() { return ResponseEntity.ok(responseFactory.ok(service.getSettingsSchema())); }

    @PatchMapping
    @PreAuthorize("hasAuthority('setting:update')")
    @Operation(summary = "Modifier parametres", description = "Met a jour les parametres configurables. Droit: setting:update.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Parametres mis a jour"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<List<SettingView>>> patchSettings(@RequestBody SettingsPatchRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.patchSettings(principal, request == null ? java.util.Map.of() : request.settings(), ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/risk-matrix")
    @PreAuthorize("hasAuthority('setting:read')")
    @Operation(summary = "Lire matrice risque", description = "Retourne echelle et seuils de criticite. Droit: setting:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Matrice risque"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<RiskMatrixView>> getRiskMatrix() { return ResponseEntity.ok(responseFactory.ok(service.getRiskMatrix())); }

    @PutMapping("/risk-matrix")
    @PreAuthorize("hasAuthority('setting:update')")
    @Operation(summary = "Configurer matrice risque", description = "Met a jour echelle et seuils de criticite. Droit: setting:update.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Matrice mise a jour"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<RiskMatrixView>> putRiskMatrix(@RequestBody RiskMatrixView request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.putRiskMatrix(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
}
