// Controleur REST M1 : activites et affectations.
package com.ong.se.project.api;
import java.net.URI; import java.util.List; import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.project.api.dto.*; import com.ong.se.project.application.ProjectService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/activities") @Validated @Tag(name="Projets - Activités")
public class ActivityController {
 private final ProjectService projectService; private final ApiResponseFactory responseFactory;
 public ActivityController(ProjectService projectService, ApiResponseFactory responseFactory){ this.projectService=projectService; this.responseFactory=responseFactory; }
 @PostMapping @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Créer activité")
 public ResponseEntity<ApiResponse<ActivityView>> create(@Valid @RequestBody CreateActivityRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  ActivityView created = projectService.createActivity(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/activities/"+created.id())).body(responseFactory.ok(created));
 }
 @GetMapping("/{activityId}") @PreAuthorize("hasAuthority('project:read')") @Operation(summary="Détail activité")
 public ResponseEntity<ApiResponse<ActivityView>> get(@PathVariable UUID activityId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(projectService.getActivity(principal, activityId)));
 }
 @PatchMapping("/{activityId}") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Modifier activité")
 public ResponseEntity<ApiResponse<ActivityView>> update(@PathVariable UUID activityId, @Valid @RequestBody UpdateActivityRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(projectService.updateActivity(principal, activityId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }
 @PostMapping("/{activityId}/assignments") @PreAuthorize("hasAuthority('project:manage_team')") @Operation(summary="Affecter activité")
 public ResponseEntity<ApiResponse<ActivityAssignmentView>> assign(@PathVariable UUID activityId, @Valid @RequestBody AssignActivityRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  ActivityAssignmentView created = projectService.assignActivity(principal, activityId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/activities/"+activityId+"/assignments/"+created.id())).body(responseFactory.ok(created));
 }
 @GetMapping("/{activityId}/assignments") @PreAuthorize("hasAuthority('project:read')") @Operation(summary="Lister affectations activité")
 public ResponseEntity<ApiResponse<List<ActivityAssignmentView>>> listAssignments(@PathVariable UUID activityId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(projectService.listActivityAssignments(principal, activityId)));
 }
 @DeleteMapping("/{activityId}/assignments/{assignmentId}") @PreAuthorize("hasAuthority('project:manage_team')") @Operation(summary="Clore affectation activité")
 public ResponseEntity<ApiResponse<Void>> removeAssignment(@PathVariable UUID activityId, @PathVariable UUID assignmentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  projectService.removeActivityAssignment(principal, activityId, assignmentId, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.ok(responseFactory.ok(null));
 }
}
