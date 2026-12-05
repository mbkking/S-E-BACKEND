// Controleur REST partenaires.
package com.ong.se.project.api;
import java.util.List; import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.ApiResponse; import com.ong.se.common.api.ApiResponseFactory; import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.project.api.dto.*; import com.ong.se.project.application.PartnerService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1") @Tag(name="Partenaires")
public class PartnerController {
 private final PartnerService service; private final ApiResponseFactory responseFactory;
 public PartnerController(PartnerService service, ApiResponseFactory responseFactory){ this.service=service; this.responseFactory=responseFactory; }
 @GetMapping("/partners") @PreAuthorize("hasAuthority('project:read')") @Operation(summary="Lister partenaires")
 public ResponseEntity<ApiResponse<List<PartnerView>>> list(){ return ResponseEntity.ok(responseFactory.ok(service.list())); }
 @PostMapping("/partners") @PreAuthorize("hasAuthority('project:update')") @Operation(summary="Creer partenaire")
 public ResponseEntity<ApiResponse<PartnerView>> create(@Valid @RequestBody PartnerRequest request){ return ResponseEntity.ok(responseFactory.ok(service.create(request))); }
 @GetMapping("/partners/{id}") @PreAuthorize("hasAuthority('project:read')") @Operation(summary="Detail partenaire")
 public ResponseEntity<ApiResponse<PartnerView>> get(@PathVariable UUID id){ return ResponseEntity.ok(responseFactory.ok(service.get(id))); }
 @PatchMapping("/partners/{id}") @PreAuthorize("hasAuthority('project:update')") @Operation(summary="Modifier partenaire")
 public ResponseEntity<ApiResponse<PartnerView>> update(@PathVariable UUID id, @RequestBody PartnerRequest request){ return ResponseEntity.ok(responseFactory.ok(service.update(id, request))); }
 @GetMapping("/projects/{projectId}/partners") @PreAuthorize("hasAuthority('project:read')") @Operation(summary="Lister partenaires du projet")
 public ResponseEntity<ApiResponse<List<ProjectPartnerView>>> listProjectPartners(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.listProjectPartners(principal, projectId))); }
 @PutMapping("/projects/{projectId}/partners") @PreAuthorize("hasAuthority('project:update')") @Operation(summary="Remplacer partenaires du projet")
 public ResponseEntity<ApiResponse<List<ProjectPartnerView>>> replaceProjectPartners(@PathVariable UUID projectId, @RequestBody ReplaceProjectPartnersRequest request, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.replaceProjectPartners(principal, projectId, request))); }
 @PostMapping("/projects/{projectId}/partners") @PreAuthorize("hasAuthority('project:update')") @Operation(summary="Ajouter partenaire au projet")
 public ResponseEntity<ApiResponse<ProjectPartnerView>> addProjectPartner(@PathVariable UUID projectId, @Valid @RequestBody ProjectPartnerRequest request, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.addProjectPartner(principal, projectId, request))); }
 @DeleteMapping("/projects/{projectId}/partners/{partnerId}") @PreAuthorize("hasAuthority('project:update')") @Operation(summary="Clore association partenaire projet")
 public ResponseEntity<Void> removeProjectPartner(@PathVariable UUID projectId, @PathVariable UUID partnerId, @AuthenticationPrincipal AuthenticatedUser principal){ service.removeProjectPartner(principal, projectId, partnerId); return ResponseEntity.noContent().build(); }
}
