// Controleur REST M1 : objectifs projet.
package com.ong.se.project.api;
import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.project.api.dto.*; import com.ong.se.project.application.ProjectService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/objectives") @Validated @Tag(name="Projets - Objectifs")
public class ObjectiveController {
 private final ProjectService projectService; private final ApiResponseFactory responseFactory;
 public ObjectiveController(ProjectService projectService, ApiResponseFactory responseFactory){ this.projectService=projectService; this.responseFactory=responseFactory; }
 @PatchMapping("/{objectiveId}") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Modifier objectif")
 public ResponseEntity<ApiResponse<ObjectiveView>> update(@PathVariable UUID objectiveId, @Valid @RequestBody UpdateObjectiveRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(projectService.updateObjective(principal, objectiveId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }
}
