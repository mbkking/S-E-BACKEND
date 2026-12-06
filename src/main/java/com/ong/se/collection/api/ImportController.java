// Controleur REST M4 : import CSV/Excel des collectes.
package com.ong.se.collection.api;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.ong.se.collection.api.dto.ImportJobView;
import com.ong.se.collection.application.ImportService;
import com.ong.se.common.api.*;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

@RestController @RequestMapping("/api/v1/imports") @Validated @Tag(name="Imports")
public class ImportController {

 private final ImportService service; private final ApiResponseFactory responseFactory;

 public ImportController(ImportService service, ApiResponseFactory responseFactory){ this.service=service; this.responseFactory=responseFactory; }

 @PostMapping(value="/collections", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 @PreAuthorize("hasAuthority('import:collections')")
 @Operation(summary="Importer des collectes depuis un fichier CSV ou Excel")
 public ResponseEntity<ApiResponse<ImportJobView>> importCollections(
   @RequestPart("file") MultipartFile file,
   @RequestParam UUID formId,
   @RequestParam(required=false) UUID formVersionId,
   @RequestParam(required=false) UUID projectId,
   @AuthenticationPrincipal AuthenticatedUser principal,
   HttpServletRequest http){
  ImportJobView view = service.importCollections(principal, file, formId, formVersionId, projectId,
    ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.ok(responseFactory.ok(view));
 }

 @GetMapping("/collections/{jobId}")
 @PreAuthorize("hasAuthority('import:collections')")
 @Operation(summary="Consulter un import de collectes")
 public ResponseEntity<ApiResponse<ImportJobView>> get(@PathVariable UUID jobId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(service.get(principal, jobId)));
 }
}
