// Controleur REST M1 : composantes et sous-composantes.
package com.ong.se.project.api;
import java.net.URI; import java.util.List; import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.project.api.dto.*; import com.ong.se.project.application.ProjectService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/components") @Validated @Tag(name="Projets - Composantes")
public class ComponentController {
 private final ProjectService projectService; private final ApiResponseFactory responseFactory;
 public ComponentController(ProjectService projectService, ApiResponseFactory responseFactory){ this.projectService=projectService; this.responseFactory=responseFactory; }
 @PatchMapping("/{componentId}") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Modifier composante")
 public ResponseEntity<ApiResponse<ComponentView>> update(@PathVariable UUID componentId, @Valid @RequestBody UpdateComponentRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(projectService.updateComponent(principal, componentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }
 @PostMapping("/{componentId}/subcomponents") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Créer sous-composante")
 public ResponseEntity<ApiResponse<SubcomponentView>> createSubcomponent(@PathVariable UUID componentId, @Valid @RequestBody CreateSubcomponentRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  SubcomponentView created = projectService.createSubcomponent(principal, componentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/subcomponents/"+created.id())).body(responseFactory.ok(created));
 }
 @GetMapping("/{componentId}/subcomponents") @PreAuthorize("hasAuthority('project:read')") @Operation(summary="Lister sous-composantes")
 public ResponseEntity<ApiResponse<List<SubcomponentView>>> listSubcomponents(@PathVariable UUID componentId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(projectService.listSubcomponents(principal, componentId)));
 }
 @DeleteMapping("/{componentId}") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Supprimer composante", description="Refusé (409) si des sous-composantes y sont rattachées.")
 public ResponseEntity<Void> delete(@PathVariable UUID componentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  projectService.deleteComponent(principal, componentId, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.noContent().build();
 }
}
