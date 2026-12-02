// Controleur REST M2 : resultats cadre logique.
package com.ong.se.logframe.api;
import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.logframe.api.dto.*; import com.ong.se.logframe.application.LogframeService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/results") @Validated @Tag(name="Cadre logique - Résultats")
public class LogframeResultController {
 private final LogframeService service; private final ApiResponseFactory responseFactory;
 public LogframeResultController(LogframeService service, ApiResponseFactory responseFactory){ this.service=service; this.responseFactory=responseFactory; }
 @PatchMapping("/{resultId}") @PreAuthorize("hasAuthority('logframe:update')") @Operation(summary="Modifier résultat")
 public ResponseEntity<ApiResponse<LogframeView>> update(@PathVariable UUID resultId, @Valid @RequestBody UpdateResultRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.updateResult(principal, resultId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }
 @DeleteMapping("/{resultId}") @PreAuthorize("hasAuthority('logframe:update')") @Operation(summary="Supprimer résultat brouillon")
 public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID resultId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ service.deleteResult(principal, resultId, ClientInfo.ip(http), ClientInfo.userAgent(http)); return ResponseEntity.ok(responseFactory.ok(null)); }
 @PostMapping("/{resultId}/activities") @PreAuthorize("hasAuthority('logframe:update')") @Operation(summary="Lier activités au résultat")
 public ResponseEntity<ApiResponse<Void>> linkActivities(@PathVariable UUID resultId, @Valid @RequestBody LinkActivitiesRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ service.linkActivities(principal, resultId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)); return ResponseEntity.ok(responseFactory.ok(null)); }
 @PostMapping("/{resultId}/indicators") @PreAuthorize("hasAuthority('logframe:update')") @Operation(summary="Lier indicateurs au résultat")
 public ResponseEntity<ApiResponse<Void>> linkIndicators(@PathVariable UUID resultId, @Valid @RequestBody LinkIndicatorsRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ service.linkIndicators(principal, resultId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)); return ResponseEntity.ok(responseFactory.ok(null)); }
 @PostMapping("/{resultId}/assumptions") @PreAuthorize("hasAuthority('logframe:update')") @Operation(summary="Ajouter hypothèse")
 public ResponseEntity<ApiResponse<AssumptionView>> addAssumption(@PathVariable UUID resultId, @Valid @RequestBody CreateAssumptionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.addAssumption(principal, resultId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }
 @GetMapping("/{resultId}/assumptions") @PreAuthorize("hasAuthority('logframe:read')") @Operation(summary="Lister hypothèses")
 public ResponseEntity<ApiResponse<java.util.List<AssumptionView>>> listAssumptions(@PathVariable UUID resultId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.listAssumptions(principal, resultId))); }
 @PostMapping("/{resultId}/risks") @PreAuthorize("hasAuthority('logframe:update')") @Operation(summary="Lier risques au résultat")
 public ResponseEntity<ApiResponse<Void>> linkRisks(@PathVariable UUID resultId, @Valid @RequestBody LinkRisksRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ service.linkRisks(principal, resultId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)); return ResponseEntity.ok(responseFactory.ok(null)); }
}
