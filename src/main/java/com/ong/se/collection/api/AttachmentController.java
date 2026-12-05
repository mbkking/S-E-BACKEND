// Controleur REST M4 : pieces jointes (MVP).
package com.ong.se.collection.api;
import java.net.URI; import java.util.*; import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import com.ong.se.collection.domain.AttachmentEntity; import com.ong.se.collection.infrastructure.AttachmentRepository;
import com.ong.se.common.api.*; import com.ong.se.common.error.*; import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
@RestController @RequestMapping("/api/v1/attachments") @Validated @Tag(name="Pièces jointes")
public class AttachmentController {
 private final AttachmentRepository attachmentRepository; private final UserRepository userRepository; private final ApiResponseFactory responseFactory;
 public AttachmentController(AttachmentRepository attachmentRepository, UserRepository userRepository, ApiResponseFactory responseFactory){ this.attachmentRepository=attachmentRepository; this.userRepository=userRepository; this.responseFactory=responseFactory; }
 @PostMapping("/upload-init") @PreAuthorize("hasAuthority('attachment:upload')") @Operation(summary="Initialiser téléversement pièce jointe")
 public ResponseEntity<ApiResponse<Map<String,Object>>> init(@RequestBody(required=false) Map<String,Object> body, @AuthenticationPrincipal AuthenticatedUser principal){
  AttachmentEntity a = new AttachmentEntity(null);
  a.setFilename(body==null?null:Objects.toString(body.get("filename"), null));
  a.setContentType(body==null?null:Objects.toString(body.get("contentType"), null));
  a.setCreatedBy(userRepository.findById(principal.userId()).orElse(null));
  attachmentRepository.save(a);
  Map<String,Object> out = new LinkedHashMap<>(); out.put("attachmentId", a.getId()); out.put("status", a.getStatus()); out.put("mode", "SIMPLE_MVP");
  return ResponseEntity.created(URI.create("/api/v1/attachments/"+a.getId())).body(responseFactory.ok(out));
 }
 @PutMapping("/{attachmentId}/chunks/{chunkNo}") @PreAuthorize("hasAuthority('attachment:upload')") @Operation(summary="Envoyer fragment (MVP)")
 public ResponseEntity<ApiResponse<Map<String,Object>>> chunk(@PathVariable UUID attachmentId, @PathVariable int chunkNo, @AuthenticationPrincipal AuthenticatedUser principal){
  AttachmentEntity a = requireOwnedAttachment(attachmentId, principal);
  Map<String,Object> out = new LinkedHashMap<>(); out.put("attachmentId", a.getId()); out.put("chunkNo", chunkNo); out.put("status", "RECEIVED_MVP");
  return ResponseEntity.ok(responseFactory.ok(out));
 }
 @PostMapping("/{attachmentId}/complete") @PreAuthorize("hasAuthority('attachment:upload')") @Operation(summary="Finaliser téléversement pièce jointe")
 public ResponseEntity<ApiResponse<Map<String,Object>>> complete(@PathVariable UUID attachmentId, @RequestBody(required=false) Map<String,Object> body, @AuthenticationPrincipal AuthenticatedUser principal){
  AttachmentEntity a = requireOwnedAttachment(attachmentId, principal);
  if (body!=null){ if(body.get("sha256")!=null) a.setSha256(String.valueOf(body.get("sha256"))); if(body.get("sizeBytes")!=null) try{ a.setSizeBytes(Long.valueOf(String.valueOf(body.get("sizeBytes")))); }catch(Exception ignored){} }
  a.setStatus("UPLOADED"); attachmentRepository.save(a);
  Map<String,Object> out = new LinkedHashMap<>(); out.put("attachmentId", a.getId()); out.put("status", a.getStatus()); out.put("sha256", a.getSha256()); out.put("sizeBytes", a.getSizeBytes());
  return ResponseEntity.ok(responseFactory.ok(out));
 }
 // M4-A1 : televersement mvp sans projet lie — le perimetre est le proprietaire (createdBy pose a upload-init) ; 404 masque pour tout autre utilisateur (anti-IDOR).
 private AttachmentEntity requireOwnedAttachment(UUID attachmentId, AuthenticatedUser principal){
  AttachmentEntity a = attachmentRepository.findById(attachmentId).orElseThrow(() -> new NotFoundException("Pièce jointe introuvable."));
  if (a.getCreatedBy()==null || principal==null || !a.getCreatedBy().getId().equals(principal.userId())) throw new NotFoundException("Pièce jointe introuvable.");
  return a;
 }
}
