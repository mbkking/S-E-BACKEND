// Controleur REST M4 : formulaires.
package com.ong.se.collection.api;

import java.net.URI; import java.util.*; import java.util.stream.Collectors;
import org.springframework.data.domain.*; import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.collection.api.dto.*; import com.ong.se.collection.application.FormService;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;

@RestController @RequestMapping("/api/v1/forms") @Validated @Tag(name="Formulaires")
public class FormController {
 private final FormService service; private final PageRequestFactory pageRequestFactory; private final ApiResponseFactory responseFactory;
 public FormController(FormService service, PageRequestFactory pageRequestFactory, ApiResponseFactory responseFactory){ this.service=service; this.pageRequestFactory=pageRequestFactory; this.responseFactory=responseFactory; }

 @GetMapping @PreAuthorize("hasAuthority('form:read')") @Operation(summary="Lister formulaires")
 public ResponseEntity<ApiResponse<PageResponse<FormListItem>>> list(@RequestParam(required=false) UUID projectId, @RequestParam(required=false) String status, @RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal){
  Pageable pageable = pageRequestFactory.create(page,size,sort==null?List.of():List.of(sort), FormService.SORT_WHITELIST);
  Page<FormListItem> result = service.list(principal, projectId, status, pageable);
  return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
 }

 @PostMapping @PreAuthorize("hasAuthority('form:create')") @Operation(summary="Créer formulaire")
 public ResponseEntity<ApiResponse<FormView>> create(@Valid @RequestBody CreateFormRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  FormView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/forms/" + created.id())).body(responseFactory.ok(created));
 }

 @GetMapping("/{formId}") @PreAuthorize("hasAuthority('form:read')") @Operation(summary="Détail formulaire")
 public ResponseEntity<ApiResponse<FormView>> get(@PathVariable UUID formId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.get(principal, formId))); }

 @PatchMapping("/{formId}") @PreAuthorize("hasAuthority('form:update')") @Operation(summary="Modifier formulaire")
 public ResponseEntity<ApiResponse<FormView>> update(@PathVariable UUID formId, @Valid @RequestBody UpdateFormRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.update(principal, formId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @PostMapping("/{formId}/questions") @PreAuthorize("hasAuthority('form:update')") @Operation(summary="Ajouter question")
 public ResponseEntity<ApiResponse<FormView>> addQuestion(@PathVariable UUID formId, @Valid @RequestBody QuestionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.addQuestion(principal, formId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @PatchMapping("/{formId}/questions/{questionId}") @PreAuthorize("hasAuthority('form:update')") @Operation(summary="Modifier question")
 public ResponseEntity<ApiResponse<FormView>> updateQuestion(@PathVariable UUID formId, @PathVariable String questionId, @Valid @RequestBody QuestionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.updateQuestion(principal, formId, questionId, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @DeleteMapping("/{formId}/questions/{questionId}") @PreAuthorize("hasAuthority('form:update')") @Operation(summary="Supprimer question")
 public ResponseEntity<ApiResponse<FormView>> deleteQuestion(@PathVariable UUID formId, @PathVariable String questionId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.deleteQuestion(principal, formId, questionId, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @PostMapping("/{formId}/validate") @PreAuthorize("hasAuthority('form:validate')") @Operation(summary="Valider formulaire")
 public ResponseEntity<ApiResponse<FormView>> validate(@PathVariable UUID formId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.validate(principal, formId, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @PostMapping("/{formId}/publish") @PreAuthorize("hasAuthority('form:publish')") @Operation(summary="Publier formulaire")
 public ResponseEntity<ApiResponse<FormVersionView>> publish(@PathVariable UUID formId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.publish(principal, formId, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }

 @GetMapping("/{formId}/versions") @PreAuthorize("hasAuthority('form:read')") @Operation(summary="Versions formulaire")
 public ResponseEntity<ApiResponse<List<FormVersionView>>> versions(@PathVariable UUID formId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.versions(principal, formId))); }

 @GetMapping("/{formId}/offline-package") @PreAuthorize("hasAuthority('form:read')") @Operation(summary="Package offline formulaire")
 public ResponseEntity<ApiResponse<Map<String,Object>>> offlinePackage(@PathVariable UUID formId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.offlinePackage(principal, formId))); }

 private static String sortString(Pageable pageable){ return pageable.getSort().stream().map(o->o.getProperty()+","+o.getDirection().name().toLowerCase(Locale.ROOT)).collect(Collectors.joining(",")); }
}
