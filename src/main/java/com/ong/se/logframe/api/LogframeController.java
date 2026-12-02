// Controleur REST M2 : operations sur logframe.
package com.ong.se.logframe.api;
import java.util.List; import java.util.Map; import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.*; import com.ong.se.common.error.ApiException; import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.logframe.api.dto.*; import com.ong.se.logframe.application.LogframeService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/logframes") @Validated @Tag(name="Cadre logique")
public class LogframeController {
 private final LogframeService service; private final ApiResponseFactory responseFactory;
 public LogframeController(LogframeService service, ApiResponseFactory responseFactory){ this.service=service; this.responseFactory=responseFactory; }
 @GetMapping("/{logframeId}") @PreAuthorize("hasAuthority('logframe:read')") @Operation(summary="Détail cadre logique")
 public ResponseEntity<ApiResponse<LogframeView>> get(@PathVariable UUID logframeId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.get(principal, logframeId))); }
 @PatchMapping("/{logframeId}") @PreAuthorize("hasAuthority('logframe:update')") @Operation(summary="Modifier brouillon cadre logique")
 public ResponseEntity<ApiResponse<LogframeView>> update(@PathVariable UUID logframeId, @Valid @RequestBody UpdateLogframeRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.update(principal, logframeId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }
 @PostMapping("/{logframeId}/results") @PreAuthorize("hasAuthority('logframe:update')") @Operation(summary="Ajouter résultat")
 public ResponseEntity<ApiResponse<LogframeView>> addResult(@PathVariable UUID logframeId, @Valid @RequestBody CreateResultRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.addResult(principal, logframeId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }
 @GetMapping("/{logframeId}/diagram") @PreAuthorize("hasAuthority('logframe:read')") @Operation(summary="Données diagramme cadre logique")
 public ResponseEntity<ApiResponse<Map<String,Object>>> diagram(@PathVariable UUID logframeId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.diagram(principal, logframeId))); }
 @PostMapping("/{logframeId}/validate") @PreAuthorize("hasAuthority('logframe:validate')") @Operation(summary="Valider cadre logique")
 public ResponseEntity<ApiResponse<LogframeView>> validate(@PathVariable UUID logframeId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.validate(principal, logframeId, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }
 @PostMapping("/{logframeId}/publish") @PreAuthorize("hasAuthority('logframe:publish')") @Operation(summary="Publier cadre logique")
 public ResponseEntity<ApiResponse<LogframeView>> publish(@PathVariable UUID logframeId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.publish(principal, logframeId, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }
 @GetMapping("/{logframeId}/versions") @PreAuthorize("hasAuthority('logframe:read')") @Operation(summary="Historique versions cadre logique")
 public ResponseEntity<ApiResponse<List<LogframeListItem>>> versions(@PathVariable UUID logframeId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.versions(principal, logframeId))); }
 @GetMapping("/{logframeId}/export") @PreAuthorize("hasAuthority('logframe:read')") @Operation(summary="Exporter cadre logique")
 public ResponseEntity<ApiResponse<Object>> export(@PathVariable UUID logframeId, @RequestParam(defaultValue="pdf") String format, @AuthenticationPrincipal AuthenticatedUser principal){
  if(!"json".equalsIgnoreCase(format)) throw new ApiException(ErrorCode.BAD_REQUEST, "Export pdf/xlsx non implémenté dans ce lot; utiliser format=json.");
  return ResponseEntity.ok(responseFactory.ok(service.get(principal, logframeId)));
 }
}
