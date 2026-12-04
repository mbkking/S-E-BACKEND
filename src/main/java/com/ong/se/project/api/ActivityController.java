// Controleur REST M1 : activites et affectations.
package com.ong.se.project.api;
import java.net.URI; import java.util.List; import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.project.api.dto.*; import com.ong.se.project.application.ProjectService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/activities") @Validated @Tag(name="Projets - Activites")
public class ActivityController {
 private final ProjectService projectService; private final ApiResponseFactory responseFactory;
 public ActivityController(ProjectService projectService, ApiResponseFactory responseFactory){ this.projectService=projectService; this.responseFactory=responseFactory; }
 @PostMapping @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Creer activite")
 public ResponseEntity<ApiResponse<ActivityView>> create(@Valid @RequestBody CreateActivityRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  ActivityView created = projectService.createActivity(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/activities/"+created.id())).body(responseFactory.ok(created));
 }
 @GetMapping("/{activityId}") @PreAuthorize("hasAuthority('project:read')") @Operation(summary="Detail activite")
 public ResponseEntity<ApiResponse<ActivityView>> get(@PathVariable UUID activityId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(projectService.getActivity(principal, activityId)));
 }
 @PatchMapping("/{activityId}") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Modifier activite")
 public ResponseEntity<ApiResponse<ActivityView>> update(@PathVariable UUID activityId, @Valid @RequestBody UpdateActivityRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(projectService.updateActivity(principal, activityId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }
 @PostMapping("/{activityId}/assignments") @PreAuthorize("hasAuthority('project:manage_team')") @Operation(summary="Affecter activite")
 public ResponseEntity<ApiResponse<ActivityAssignmentView>> assign(@PathVariable UUID activityId, @Valid @RequestBody AssignActivityRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  ActivityAssignmentView created = projectService.assignActivity(principal, activityId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/activities/"+activityId+"/assignments/"+created.id())).body(responseFactory.ok(created));
 }
 @GetMapping("/{activityId}/assignments") @PreAuthorize("hasAuthority('project:read')") @Operation(summary="Lister affectations activite")
 public ResponseEntity<ApiResponse<List<ActivityAssignmentView>>> listAssignments(@PathVariable UUID activityId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(projectService.listActivityAssignments(principal, activityId)));
 }
 @DeleteMapping("/{activityId}/assignments/{assignmentId}") @PreAuthorize("hasAuthority('project:manage_team')") @Operation(summary="Clore affectation activite")
 public ResponseEntity<ApiResponse<Void>> removeAssignment(@PathVariable UUID activityId, @PathVariable UUID assignmentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  projectService.removeActivityAssignment(principal, activityId, assignmentId, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.ok(responseFactory.ok(null));
 }
 @PostMapping("/{activityId}/complete") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Terminer activite")
 public ResponseEntity<ApiResponse<ActivityView>> complete(@PathVariable UUID activityId, @RequestBody(required=false) ActivityLifecycleRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(projectService.completeActivity(principal, activityId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }
 @PostMapping("/{activityId}/cancel") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Annuler activite")
 public ResponseEntity<ApiResponse<ActivityView>> cancel(@PathVariable UUID activityId, @RequestBody(required=false) ActivityLifecycleRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(projectService.cancelActivity(principal, activityId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }
 @GetMapping("/{activityId}/milestones") @PreAuthorize("hasAuthority('project:read')") @Operation(summary="Lister jalons activite")
 public ResponseEntity<ApiResponse<List<MilestoneView>>> listMilestones(@PathVariable UUID activityId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(projectService.listMilestones(principal, activityId)));
 }
 @PostMapping("/{activityId}/milestones") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Creer jalon activite")
 public ResponseEntity<ApiResponse<MilestoneView>> createMilestone(@PathVariable UUID activityId, @Valid @RequestBody MilestoneRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  MilestoneView created = projectService.createMilestone(principal, activityId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/activities/"+activityId+"/milestones/"+created.id())).body(responseFactory.ok(created));
 }
 @PatchMapping("/{activityId}/milestones/{milestoneId}") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Modifier jalon activite")
 public ResponseEntity<ApiResponse<MilestoneView>> updateMilestone(@PathVariable UUID activityId, @PathVariable UUID milestoneId, @RequestBody MilestoneRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(projectService.updateMilestone(principal, activityId, milestoneId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }
 @PostMapping("/{activityId}/milestones/{milestoneId}/complete") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Terminer jalon activite")
 public ResponseEntity<ApiResponse<MilestoneView>> completeMilestone(@PathVariable UUID activityId, @PathVariable UUID milestoneId, @RequestBody(required=false) CompleteMilestoneRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(projectService.completeMilestone(principal, activityId, milestoneId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }
 @DeleteMapping("/{activityId}/milestones/{milestoneId}") @PreAuthorize("hasAuthority('project:manage_structure')") @Operation(summary="Supprimer jalon activite")
 public ResponseEntity<ApiResponse<Void>> deleteMilestone(@PathVariable UUID activityId, @PathVariable UUID milestoneId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  projectService.deleteMilestone(principal, activityId, milestoneId, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.ok(responseFactory.ok(null));
 }
}
