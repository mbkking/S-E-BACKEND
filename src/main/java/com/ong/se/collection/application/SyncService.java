// Service applicatif M4 : synchronisation offline idempotente.
package com.ong.se.collection.application;

import java.math.BigDecimal; import java.time.Instant; import java.util.*;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.ong.se.audit.AuditService;
import com.ong.se.collection.api.dto.*; import com.ong.se.collection.domain.*; import com.ong.se.collection.infrastructure.*;
import com.ong.se.common.error.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;

@Service
public class SyncService {
 private final SyncReceiptRepository receiptRepository; private final SubmissionRepository submissionRepository; private final SubmissionVersionRepository submissionVersionRepository;
 private final FormRepository formRepository; private final FormVersionRepository formVersionRepository; private final ProjectRefRepository projectRepository; private final UserRepository userRepository;
 private final ScopeGuard scopeGuard; private final AuditService auditService;
 public SyncService(SyncReceiptRepository receiptRepository, SubmissionRepository submissionRepository, SubmissionVersionRepository submissionVersionRepository, FormRepository formRepository, FormVersionRepository formVersionRepository, ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService){
  this.receiptRepository=receiptRepository; this.submissionRepository=submissionRepository; this.submissionVersionRepository=submissionVersionRepository; this.formRepository=formRepository; this.formVersionRepository=formVersionRepository; this.projectRepository=projectRepository; this.userRepository=userRepository; this.scopeGuard=scopeGuard; this.auditService=auditService;
 }

 @Transactional
 public List<SyncBatchResponse> batch(AuthenticatedUser actor, SyncBatchRequest req, String ip, String ua){
  if (req==null || req.items()==null) throw new ValidationException("items","requis");
  List<SyncBatchResponse> out = new ArrayList<>();
  for (SyncBatchRequest.SyncItem item : req.items()) out.add(processItem(actor, req.deviceId(), item, ip, ua));
  return out;
 }

 private SyncBatchResponse processItem(AuthenticatedUser actor, UUID deviceId, SyncBatchRequest.SyncItem item, String ip, String ua){
  Instant now = Instant.now();
  // M4-A1 : perimetre d abord — hors perimetre, ni receipt ni revelation d existence du clientUuid (anti-oracle IDOR).
  try {
   scopeGuard.requireProject(actor.userId(), item.projectId());
  } catch (ApiException e) {
   return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.REJECTED.name(), null, now, List.of(e.getMessage()));
  }
  Optional<SyncReceiptEntity> existingReceipt = receiptRepository.findByClientUuid(item.clientUuid());
  if (existingReceipt.isPresent()) {
   SyncReceiptEntity r = existingReceipt.get();
   UUID pid = r.getProjectId()!=null ? r.getProjectId() : (r.getSubmission()==null?null:r.getSubmission().getProject().getId());
   if (pid!=null && pid.equals(item.projectId())) {
    UUID sid = r.getSubmission()==null?null:r.getSubmission().getId();
    return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.DUPLICATE.name(), sid, r.getCreatedAt(), List.of("clientUuid déjà synchronisé"));
   }
   // M4-A1 : doublon hors du perimetre revendique : CONFLICT sans serverId (le serverId d une soumission etrangere ne doit jamais fuiter).
   return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.CONFLICT.name(), null, now, List.of("clientUuid déjà utilisé."));
  }
  Optional<SubmissionEntity> existingSub = submissionRepository.findByClientUuid(item.clientUuid());
  if (existingSub.isPresent()) {
   if (existingSub.get().getProject().getId().equals(item.projectId())) {
    SyncReceiptEntity r = new SyncReceiptEntity(deviceId, item.clientUuid(), SyncReceiptStatus.DUPLICATE); r.setSubmission(existingSub.get()); r.setProjectId(item.projectId()); r.setMessage("Soumission déjà existante"); receiptRepository.save(r);
    return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.DUPLICATE.name(), existingSub.get().getId(), now, List.of("Soumission déjà existante"));
   }
   return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.CONFLICT.name(), null, now, List.of("clientUuid déjà utilisé."));
  }
  try {
   FormEntity form = formRepository.findById(item.formId()).orElseThrow(() -> new NotFoundException("Formulaire introuvable."));
   if (!form.getProject().getId().equals(item.projectId())) throw new ValidationException("projectId","incohérent avec le formulaire");
   FormVersionEntity fv = formVersionRepository.findById(item.formVersionId()).orElseThrow(() -> new NotFoundException("Version formulaire introuvable."));
   if (!fv.getForm().getId().equals(form.getId())) throw new ValidationException("formVersionId","incohérent avec le formulaire");
   if (form.getStatus() == FormStatus.EXPIRED || (form.getExpiresAt() != null && !form.getExpiresAt().isAfter(now))) throw new ConflictException("Formulaire expire : soumission refusee");
   SubmissionEntity s = new SubmissionEntity(form.getProject(), form, fv, item.clientUuid());
   s.setDeviceId(deviceId); s.setClientCreatedAt(item.clientCreatedAt());
   if (item.latitude()!=null) s.setLatitude(BigDecimal.valueOf(item.latitude()));
   if (item.longitude()!=null) s.setLongitude(BigDecimal.valueOf(item.longitude()));
   s.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
   s.setStatus(SubmissionStatus.SOUMISE); s.setSubmittedAt(now); s.setSubmittedBy(s.getCreatedBy());
   submissionRepository.save(s);
   SubmissionVersionEntity sv = new SubmissionVersionEntity(s, 1, item.payloadJson()==null?"{}":item.payloadJson(), s.getCreatedBy());
   submissionVersionRepository.save(sv);
   SyncReceiptEntity r = new SyncReceiptEntity(deviceId, item.clientUuid(), SyncReceiptStatus.ACCEPTED); r.setSubmission(s); r.setProjectId(item.projectId()); receiptRepository.save(r);
   auditService.record(AuditService.ACTOR_USER, actor.userId(), "SYNC_ITEM_ACCEPTED", AuditService.OUTCOME_SUCCESS, null, "SUBMISSION", s.getId().toString(), null, null, ip, ua);
   return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.ACCEPTED.name(), s.getId(), now, List.of());
  } catch (ApiException e) {
   SyncReceiptStatus st = (e instanceof ConflictException) ? SyncReceiptStatus.CONFLICT : SyncReceiptStatus.REJECTED;
   SyncReceiptEntity r = new SyncReceiptEntity(deviceId, item.clientUuid(), st); r.setProjectId(item.projectId()); r.setMessage(e.getMessage()); receiptRepository.save(r);
   return new SyncBatchResponse(item.clientUuid(), st.name(), null, now, List.of(e.getMessage()));
  } catch (Exception e) {
   SyncReceiptEntity r = new SyncReceiptEntity(deviceId, item.clientUuid(), SyncReceiptStatus.REJECTED); r.setProjectId(item.projectId()); r.setMessage("Erreur de synchronisation"); receiptRepository.save(r);
   return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.REJECTED.name(), null, now, List.of("Erreur de synchronisation"));
  }
 }

 @Transactional(readOnly=true)
 public List<SyncStatusView> status(AuthenticatedUser actor, UUID deviceId){
  if (deviceId==null) throw new ValidationException("deviceId","requis");
  // M4-A2 : perimetre (anti-IDOR, cadrage "Agent proprietaire") — seuls les receipts d un projet accessible a l acteur sont retournes ; un device hors perimetre obtient une liste vide.
  Map<UUID, Boolean> covered = new HashMap<>();
  List<SyncStatusView> out = new ArrayList<>();
  for (SyncReceiptEntity r : receiptRepository.findByDeviceIdOrderByCreatedAtDesc(deviceId)){
   UUID pid = r.getProjectId()!=null ? r.getProjectId() : (r.getSubmission()==null?null:r.getSubmission().getProject().getId());
   if (pid==null) continue;
   Boolean ok = covered.get(pid);
   if (ok==null){ ok = isCovered(actor.userId(), pid); covered.put(pid, ok); }
   if (Boolean.TRUE.equals(ok)) out.add(new SyncStatusView(r.getDeviceId(), r.getClientUuid(), r.getStatus().name(), r.getSubmission()==null?null:r.getSubmission().getId(), r.getCreatedAt(), r.getMessage()));
  }
  return out;
 }
 private boolean isCovered(UUID userId, UUID projectId){ try { scopeGuard.requireProject(userId, projectId); return true; } catch (ApiException e){ return false; } }
}
