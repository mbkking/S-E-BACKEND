// Controleur REST M1 : sous-composantes.
package com.ong.se.project.api;
import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.project.api.dto.*; import com.ong.se.project.application.ProjectService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/subcomponents") @Validated @Tag(name="Projets - Sous-composantes")
public class SubcomponentController {
 private final ProjectService projectService; private final ApiResponseFactory responseFactory;
 public SubcomponentController(ProjectService projectService, ApiResponseFactory responseFactory){ this.projectService=projectService; this.responseFactory=responseFactory; }
 @PatchMapping("/{id}") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Modifier sous-composante")
 public ResponseEntity<ApiResponse<SubcomponentView>> update(@PathVariable("id") UUID subcomponentId, @Valid @RequestBody UpdateSubcomponentRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(projectService.updateSubcomponent(principal, subcomponentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }
 @DeleteMapping("/{id}") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Supprimer sous-composante", description="Refusé (409) si des activités y sont rattachées.")
 public ResponseEntity<Void> delete(@PathVariable("id") UUID subcomponentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  projectService.deleteSubcomponent(principal, subcomponentId, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.noContent().build();
 }
}
