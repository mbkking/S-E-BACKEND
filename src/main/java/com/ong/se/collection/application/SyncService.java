// Service applicatif M4 : synchronisation offline idempotente.
package com.ong.se.collection.application;

import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.*;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.ong.se.audit.AuditService;
import com.ong.se.collection.api.dto.*; import com.ong.se.collection.domain.*; import com.ong.se.collection.infrastructure.*;
import com.ong.se.common.error.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.domain.User; import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;

@Service
public class SyncService {
 private final SyncReceiptRepository receiptRepository; private final SyncDeviceRepository deviceRepository;
 private final SubmissionRepository submissionRepository; private final SubmissionVersionRepository submissionVersionRepository;
 private final FormRepository formRepository; private final FormVersionRepository formVersionRepository; private final ProjectRefRepository projectRepository; private final UserRepository userRepository;
 private final ScopeGuard scopeGuard; private final AuditService auditService; private final SubmissionValidator validator;
 public SyncService(SyncReceiptRepository receiptRepository, SyncDeviceRepository deviceRepository, SubmissionRepository submissionRepository, SubmissionVersionRepository submissionVersionRepository, FormRepository formRepository, FormVersionRepository formVersionRepository, ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService, SubmissionValidator validator){
  this.receiptRepository=receiptRepository; this.deviceRepository=deviceRepository; this.submissionRepository=submissionRepository; this.submissionVersionRepository=submissionVersionRepository; this.formRepository=formRepository; this.formVersionRepository=formVersionRepository; this.projectRepository=projectRepository; this.userRepository=userRepository; this.scopeGuard=scopeGuard; this.auditService=auditService; this.validator=validator;
 }

 @Transactional
 public List<SyncBatchResponse> batch(AuthenticatedUser actor, SyncBatchRequest req, String ip, String ua){
  if (req==null || req.items()==null || req.items().isEmpty()) throw new ValidationException("items","au moins un élément est requis");
  // Un appareil appartient a un seul utilisateur : un device deja revendique par un autre compte est refuse globalement (anti-IDOR).
  if (!claimDevice(actor, req.deviceId())) {
   List<SyncBatchResponse> rejected = new ArrayList<>();
   Instant now = Instant.now();
   for (SyncBatchRequest.SyncItem item : req.items())
    rejected.add(new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.REJECTED.name(), null, now, List.of("Appareil non autorisé.")));
   return rejected;
  }
  List<SyncBatchResponse> out = new ArrayList<>();
  for (SyncBatchRequest.SyncItem item : req.items()) out.add(processItem(actor, req.deviceId(), item, ip, ua));
  return out;
 }

 private boolean claimDevice(AuthenticatedUser actor, UUID deviceId) {
  Optional<SyncDeviceEntity> existing = deviceRepository.findById(deviceId);
  if (existing.isPresent()) {
   if (!existing.get().getOwner().getId().equals(actor.userId())) return false;
   existing.get().touch(); deviceRepository.save(existing.get()); return true;
  }
  User owner = userRepository.findById(actor.userId()).orElse(null);
  if (owner == null) return false;
  deviceRepository.save(new SyncDeviceEntity(deviceId, owner));
  return true;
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
    SyncReceiptEntity r = new SyncReceiptEntity(deviceId, item.clientUuid(), SyncReceiptStatus.DUPLICATE);
    r.setSubmission(existingSub.get()); r.setProjectId(item.projectId()); r.setOwnerId(actor.userId()); r.setMessage("Soumission déjà existante"); receiptRepository.save(r);
    return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.DUPLICATE.name(), existingSub.get().getId(), now, List.of("Soumission déjà existante"));
   }
   return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.CONFLICT.name(), null, now, List.of("clientUuid déjà utilisé."));
  }
  try {
   FormEntity form = formRepository.findById(item.formId()).orElseThrow(() -> new NotFoundException("Formulaire introuvable."));
   if (!form.getProject().getId().equals(item.projectId())) throw new ValidationException("projectId","incohérent avec le formulaire");
   FormVersionEntity fv = formVersionRepository.findById(item.formVersionId()).orElseThrow(() -> new NotFoundException("Version formulaire introuvable."));
   if (!fv.getForm().getId().equals(form.getId())) throw new ValidationException("formVersionId","incohérent avec le formulaire");
   // Une version non publiee / un formulaire archive ou expire ne peut pas alimenter la collecte.
   if (form.getPublishedVersion()==null) throw new ConflictException("Formulaire non publié : synchronisation refusée");
   if (form.getStatus()==FormStatus.ARCHIVED) throw new ConflictException("Formulaire archivé : synchronisation refusée");
   if (form.getStatus()==FormStatus.EXPIRED || (form.getExpiresAt()!=null && !form.getExpiresAt().isAfter(now))) throw new ConflictException("Formulaire expiré : synchronisation refusée");
   String payload = item.payloadJson()==null?"{}":item.payloadJson();
   validator.validate(fv.getSchemaJson(), payload, true);
   SubmissionEntity s = new SubmissionEntity(form.getProject(), form, fv, item.clientUuid());
   s.setDeviceId(deviceId); s.setClientCreatedAt(item.clientCreatedAt());
   if (item.latitude()!=null) s.setLatitude(BigDecimal.valueOf(item.latitude()));
   if (item.longitude()!=null) s.setLongitude(BigDecimal.valueOf(item.longitude()));
   User user = userRepository.findById(actor.userId()).orElse(null);
   s.setCreatedBy(user); s.setAssignedTo(user);
   s.setCollectionDate(item.clientCreatedAt()==null?LocalDate.now():LocalDate.ofInstant(item.clientCreatedAt(), java.time.ZoneOffset.UTC));
   s.setStatus(SubmissionStatus.SOUMISE); s.setSubmittedAt(now); s.setSubmittedBy(user);
   submissionRepository.save(s);
   SubmissionVersionEntity sv = new SubmissionVersionEntity(s, 1, payload, user);
   submissionVersionRepository.save(sv);
   SyncReceiptEntity r = new SyncReceiptEntity(deviceId, item.clientUuid(), SyncReceiptStatus.ACCEPTED);
   r.setSubmission(s); r.setProjectId(item.projectId()); r.setOwnerId(actor.userId()); receiptRepository.save(r);
   auditService.record(AuditService.ACTOR_USER, actor.userId(), "SYNC_ITEM_ACCEPTED", AuditService.OUTCOME_SUCCESS, null, "SUBMISSION", s.getId().toString(), null, null, ip, ua);
   return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.ACCEPTED.name(), s.getId(), now, List.of());
  } catch (ApiException e) {
   // Pas de receipt pour un rejet/conflit : le client peut corriger puis rejouer le meme clientUuid (reprise).
   SyncReceiptStatus st = (e instanceof ConflictException) ? SyncReceiptStatus.CONFLICT : SyncReceiptStatus.REJECTED;
   return new SyncBatchResponse(item.clientUuid(), st.name(), null, now, List.of(e.getMessage()));
  } catch (Exception e) {
   return new SyncBatchResponse(item.clientUuid(), SyncReceiptStatus.REJECTED.name(), null, now, List.of("Erreur de synchronisation"));
  }
 }

 @Transactional(readOnly=true)
 public List<SyncStatusView> status(AuthenticatedUser actor, UUID deviceId){
  if (deviceId==null) throw new ValidationException("deviceId","requis");
  // Cadrage M4 "Agent proprietaire" : l'appareil doit appartenir a l'utilisateur authentifie.
  Optional<SyncDeviceEntity> device = deviceRepository.findById(deviceId);
  if (device.isEmpty() || device.get().getOwner()==null || !device.get().getOwner().getId().equals(actor.userId())) return List.of();
  // Defense en profondeur : ne renvoyer que les receipts des projets accessibles a l'acteur.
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
