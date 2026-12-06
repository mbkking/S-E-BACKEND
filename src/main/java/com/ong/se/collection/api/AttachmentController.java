// Controleur REST M4 : pieces jointes (transfert reel par fragments ou multipart).
package com.ong.se.collection.api;

import java.io.InputStream;
import java.net.URI;
import java.util.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.ong.se.collection.api.dto.AttachmentCompleteRequest;
import com.ong.se.collection.api.dto.AttachmentInitRequest;
import com.ong.se.collection.api.dto.AttachmentView;
import com.ong.se.collection.application.AttachmentService;
import com.ong.se.common.api.*;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController @RequestMapping("/api/v1/attachments") @Validated @Tag(name="Pièces jointes")
public class AttachmentController {
 private final AttachmentService service; private final ApiResponseFactory responseFactory;
 public AttachmentController(AttachmentService service, ApiResponseFactory responseFactory){ this.service=service; this.responseFactory=responseFactory; }

 @PostMapping("/upload-init") @PreAuthorize("hasAuthority('attachment:upload')") @Operation(summary="Initialiser téléversement pièce jointe")
 public ResponseEntity<ApiResponse<Map<String,Object>>> init(@Valid @RequestBody AttachmentInitRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  Map<String,Object> out = service.init(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/attachments/" + out.get("attachmentId"))).body(responseFactory.ok(out));
 }

 /** Upload multipart simple : recu, stocke et finalise en une requete (pour les petits justificatifs). */
 @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
 @PreAuthorize("hasAuthority('attachment:upload')")
 @Operation(summary="Téléverser une pièce jointe (multipart)")
 public ResponseEntity<ApiResponse<AttachmentView>> upload(@RequestPart("file") MultipartFile file,
   @RequestParam(required=false) UUID submissionId, @RequestParam(required=false) UUID clientUuid,
   @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) throws Exception {
  if (file == null || file.isEmpty()) throw new ValidationException("file", "fichier requis");
  AttachmentInitRequest init = new AttachmentInitRequest(file.getOriginalFilename(), file.getContentType(), file.getSize(), null, submissionId, clientUuid);
  Map<String,Object> initialized = service.init(principal, init, ClientInfo.ip(http), ClientInfo.userAgent(http));
  UUID attachmentId = UUID.fromString(String.valueOf(initialized.get("attachmentId")));
  service.uploadChunk(principal, attachmentId, 0, file.getBytes(), ClientInfo.ip(http), ClientInfo.userAgent(http));
  AttachmentView view = service.complete(principal, attachmentId, null, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.created(URI.create("/api/v1/attachments/" + attachmentId)).body(responseFactory.ok(view));
 }

 @PutMapping("/{attachmentId}/chunks/{chunkNo}") @PreAuthorize("hasAuthority('attachment:upload')") @Operation(summary="Envoyer un fragment réel")
 public ResponseEntity<ApiResponse<Map<String,Object>>> chunk(@PathVariable UUID attachmentId, @PathVariable int chunkNo,
   @RequestBody(required=false) byte[] content, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(service.uploadChunk(principal, attachmentId, chunkNo, content, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }

 @PostMapping("/{attachmentId}/complete") @PreAuthorize("hasAuthority('attachment:upload')") @Operation(summary="Finaliser téléversement pièce jointe")
 public ResponseEntity<ApiResponse<AttachmentView>> complete(@PathVariable UUID attachmentId,
   @Valid @RequestBody(required=false) AttachmentCompleteRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  return ResponseEntity.ok(responseFactory.ok(service.complete(principal, attachmentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
 }

 @GetMapping("/{attachmentId}") @PreAuthorize("hasAuthority('attachment:read')") @Operation(summary="Métadonnées pièce jointe")
 public ResponseEntity<ApiResponse<AttachmentView>> get(@PathVariable UUID attachmentId, @AuthenticationPrincipal AuthenticatedUser principal){
  return ResponseEntity.ok(responseFactory.ok(service.get(principal, attachmentId)));
 }

 @GetMapping("/{attachmentId}/download") @PreAuthorize("hasAuthority('attachment:read')") @Operation(summary="Télécharger une pièce jointe")
 public ResponseEntity<byte[]> download(@PathVariable UUID attachmentId, @AuthenticationPrincipal AuthenticatedUser principal) throws Exception {
  AttachmentService.LoadedAttachment loaded = service.download(principal, attachmentId);
  try (InputStream in = loaded.content()) {
   byte[] bytes = in.readAllBytes();
   String filename = loaded.filename()==null ? "piece-jointe" : loaded.filename().replace("\"", "");
   return ResponseEntity.ok()
     .contentType(MediaType.parseMediaType(loaded.contentType()==null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : loaded.contentType()))
     .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
     .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(bytes.length))
     .body(bytes);
  }
 }

 @DeleteMapping("/{attachmentId}") @PreAuthorize("hasAuthority('attachment:upload')") @Operation(summary="Supprimer une pièce jointe")
 public ResponseEntity<Void> delete(@PathVariable UUID attachmentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http){
  service.delete(principal, attachmentId, ClientInfo.ip(http), ClientInfo.userAgent(http));
  return ResponseEntity.noContent().build();
 }
}
