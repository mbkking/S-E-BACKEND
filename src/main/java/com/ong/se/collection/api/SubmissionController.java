// Controleur REST M4 : soumissions.
package com.ong.se.collection.api;

import java.net.URI; import java.util.*; import java.util.stream.Collectors;
import org.springframework.data.domain.*; import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.collection.api.dto.*; import com.ong.se.collection.application.AttachmentService; import com.ong.se.collection.application.SubmissionService;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;

@RestController @RequestMapping("/api/v1/submissions") @Validated @Tag(name="Soumissions")
public class SubmissionController {
 private final SubmissionService service; private final AttachmentService attachmentService; private final PageRequestFactory pageRequestFactory; private final ApiResponseFactory responseFactory;
 public SubmissionController(SubmissionService service, AttachmentService attachmentService, PageRequestFactory pageRequestFactory, ApiResponseFactory responseFactory){ this.service=service; this.attachmentService=attachmentService; this.pageRequestFactory=pageRequestFactory; this.responseFactory=responseFactory; }

 @GetMapping @PreAuthorize("hasAnyAuthority('submission:read','submission:read_own')") @Operation(summary="Lister soumissions")
 public ResponseEntity<ApiResponse<PageResponse<SubmissionListItem>>> list(@RequestParam(required=false) UUID projectId, @RequestParam(required=false) UUID formId, @RequestParam(required=false) String status, @RequestParam(required=false) Boolean assignedToMe, @RequestParam(required=false) String from, @RequestParam(required=false) String to, @RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal){
  Pageable pageable = pageRequestFactory.create(page,size,sort==null?List.of():List.of(sort), SubmissionService.SORT_WHITELIST);
  java.time.Instant fromAt = (from==null||from.isBlank())?null:java.time.Instant.parse(from);
  java.time.Instant toAt = (to==null||to.isBlank())?null:java.time.Instant.parse(to);
  return ResponseEntity.ok(responseFactory.ok(PageResponse.of(service.list(principal, projectId, formId, status, assignedToMe, fromAt, toAt, pageable), sortString(pageable))));
 }

 @GetMapping("/summary") @PreAuthorize("hasAuthority('submission:read')") @Operation(summary="Synth?se soumissions")
 public ResponseEntity<ApiResponse<java.util.Map<String,Object>>> summary(@RequestParam(required=false) UUID projectId, @RequestParam(required=false) UUID formId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(service.summary(principal, projectId, formId)));
 }

 @PostMapping @PreAuthorize("hasAuthority('submission:create')") @Operation(summary="Créer soumission")
 public ResponseEntity<ApiResponse<SubmissionView>> create(@Valid @RequestBody CreateSubmissionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  SubmissionView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/submissions/" + created.id())).body(responseFactory.ok(created));
 }

 @GetMapping("/{submissionId}") @PreAuthorize("hasAnyAuthority('submission:read','submission:read_own')") @Operation(summary="Détail soumission")
 public ResponseEntity<ApiResponse<SubmissionView>> get(@PathVariable UUID submissionId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.get(principal, submissionId))); }

 @GetMapping("/{submissionId}/attachments") @PreAuthorize("hasAnyAuthority('submission:read','submission:read_own')") @Operation(summary="Pièces jointes d'une soumission")
 public ResponseEntity<ApiResponse<List<AttachmentView>>> attachments(@PathVariable UUID submissionId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(attachmentService.listForSubmission(principal, submissionId)));
 }

 @PatchMapping("/{submissionId}/draft") @PreAuthorize("hasAuthority('submission:create')") @Operation(summary="Modifier brouillon soumission")
 public ResponseEntity<ApiResponse<SubmissionView>> patchDraft(@PathVariable UUID submissionId, @Valid @RequestBody UpdateDraftRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.patchDraft(principal, submissionId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @PostMapping("/{submissionId}/submit") @PreAuthorize("hasAuthority('submission:submit')") @Operation(summary="Soumettre soumission")
 public ResponseEntity<ApiResponse<SubmissionView>> submit(@PathVariable UUID submissionId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.submit(principal, submissionId, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @PostMapping("/{submissionId}/validate-supervisor") @PreAuthorize("hasAuthority('submission:validate_supervisor')") @Operation(summary="Validation superviseur")
 public ResponseEntity<ApiResponse<SubmissionView>> validateSupervisor(@PathVariable UUID submissionId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.validateSupervisor(principal, submissionId, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @PostMapping("/{submissionId}/validate") @PreAuthorize("hasAuthority('submission:validate')") @Operation(summary="Validation finale")
 public ResponseEntity<ApiResponse<SubmissionView>> validateFinal(@PathVariable UUID submissionId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.validateFinal(principal, submissionId, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @PostMapping("/{submissionId}/reject") @PreAuthorize("hasAuthority('submission:reject')") @Operation(summary="Rejeter soumission")
 public ResponseEntity<ApiResponse<SubmissionView>> reject(@PathVariable UUID submissionId, @Valid @RequestBody(required=false) DecisionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.reject(principal, submissionId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @PostMapping("/{submissionId}/request-correction") @PreAuthorize("hasAuthority('submission:reject')") @Operation(summary="Demander correction")
 public ResponseEntity<ApiResponse<SubmissionView>> requestCorrection(@PathVariable UUID submissionId, @Valid @RequestBody(required=false) DecisionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.requestCorrection(principal, submissionId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @PostMapping("/{submissionId}/corrections") @PreAuthorize("hasAuthority('submission:correct')") @Operation(summary="Créer correction")
 public ResponseEntity<ApiResponse<SubmissionView>> correct(@PathVariable UUID submissionId, @Valid @RequestBody(required=false) UpdateDraftRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.correct(principal, submissionId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @GetMapping("/{submissionId}/history") @PreAuthorize("hasAnyAuthority('submission:read','submission:read_own')") @Operation(summary="Historique soumission")
 public ResponseEntity<ApiResponse<List<SubmissionHistoryItem>>> history(@PathVariable UUID submissionId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.history(principal, submissionId))); }

 private static String sortString(Pageable pageable){ return pageable.getSort().stream().map(o->o.getProperty()+","+o.getDirection().name().toLowerCase(Locale.ROOT)).collect(Collectors.joining(",")); }
}
