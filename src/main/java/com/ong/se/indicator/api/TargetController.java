// Controleur REST M3 : cibles indicateurs.
package com.ong.se.indicator.api;
import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.indicator.api.dto.*; import com.ong.se.indicator.application.IndicatorService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/targets") @Validated @Tag(name="Indicateurs - Cibles")
public class TargetController {
 private final IndicatorService service; private final ApiResponseFactory responseFactory;
 public TargetController(IndicatorService service, ApiResponseFactory responseFactory){ this.service=service; this.responseFactory=responseFactory; }
 @PatchMapping("/{targetId}") @PreAuthorize("hasAuthority('indicator:manage_targets')") @Operation(summary="Modifier cible")
 public ResponseEntity<ApiResponse<TargetView>> update(@PathVariable UUID targetId, @Valid @RequestBody CreateTargetRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.updateTarget(principal,targetId,request,ClientInfo.ip(http),ClientInfo.userAgent(http)))); }
 @DeleteMapping("/{targetId}") @PreAuthorize("hasAuthority('indicator:manage_targets')") @Operation(summary="Désactiver cible")
 public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable UUID targetId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ service.deactivateTarget(principal,targetId,ClientInfo.ip(http),ClientInfo.userAgent(http)); return ResponseEntity.ok(responseFactory.ok(null)); }
}
