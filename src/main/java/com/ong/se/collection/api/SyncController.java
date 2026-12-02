// Controleur REST M4 : synchronisation offline.
package com.ong.se.collection.api;
import java.util.*; import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.collection.api.dto.*; import com.ong.se.collection.application.SyncService;
import com.ong.se.common.api.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/sync") @Validated @Tag(name="Synchronisation")
public class SyncController {
 private final SyncService service; private final ApiResponseFactory responseFactory;
 public SyncController(SyncService service, ApiResponseFactory responseFactory){ this.service=service; this.responseFactory=responseFactory; }
 @PostMapping("/batch") @PreAuthorize("hasAuthority('sync:batch')") @Operation(summary="Synchroniser lot offline")
 public ResponseEntity<ApiResponse<List<SyncBatchResponse>>> batch(@Valid @RequestBody SyncBatchRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){ return ResponseEntity.ok(responseFactory.ok(service.batch(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http)))); }
 @GetMapping("/status") @PreAuthorize("hasAuthority('sync:status')") @Operation(summary="Statut sync device")
 public ResponseEntity<ApiResponse<List<SyncStatusView>>> status(@RequestParam UUID deviceId, @AuthenticationPrincipal AuthenticatedUser principal){ return ResponseEntity.ok(responseFactory.ok(service.status(principal, deviceId))); }
}
