// Controleur REST M4 : imports collections (stub MVP).
package com.ong.se.collection.api;
import java.util.*; import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.*; import com.ong.se.common.error.*;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag;
@RestController @Validated @Tag(name="Imports")
public class ImportController {
 private final ApiResponseFactory responseFactory;
 public ImportController(ApiResponseFactory responseFactory){ this.responseFactory=responseFactory; }
 @PostMapping("/api/v1/imports/collections") @PreAuthorize("hasAuthority('import:collections')") @Operation(summary="Importer collectes (MVP stub)")
 public ResponseEntity<ApiResponse<Map<String,Object>>> importCollections(){
  throw new ApiException(ErrorCode.BAD_REQUEST, "Import Excel/CSV collections non implémenté dans ce lot MVP.");
 }
 @GetMapping("/api/v1/imports/{jobId}") @PreAuthorize("hasAuthority('import:collections')") @Operation(summary="Statut import")
 public ResponseEntity<ApiResponse<Map<String,Object>>> importStatus(@PathVariable UUID jobId){
  throw new ApiException(ErrorCode.NOT_FOUND, "Job d'import introuvable (import MVP non implémenté).");
 }
}
