// Controleur REST M2 : logframes sous projet.
package com.ong.se.logframe.api;
import java.net.URI; import java.util.List; import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.logframe.api.dto.*; import com.ong.se.logframe.application.LogframeService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/projects/{projectId}/logframes") @Validated @Tag(name="Cadre logique")
public class ProjectLogframeController {
 private final LogframeService service; private final ApiResponseFactory responseFactory;
 public ProjectLogframeController(LogframeService service, ApiResponseFactory responseFactory){ this.service=service; this.responseFactory=responseFactory; }
 @GetMapping @PreAuthorize("hasAuthority('logframe:read')") @Operation(summary="Lister versions cadre logique")
 public ResponseEntity<ApiResponse<List<LogframeListItem>>> list(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(service.listByProject(principal, projectId)));
 }
 @PostMapping @PreAuthorize("hasAuthority('logframe:create')") @Operation(summary="Créer version brouillon cadre logique")
 public ResponseEntity<ApiResponse<LogframeView>> create(@PathVariable UUID projectId, @Valid @RequestBody(required=false) CreateLogframeRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  LogframeView created = service.create(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/logframes/"+created.id())).body(responseFactory.ok(created));
 }
}
