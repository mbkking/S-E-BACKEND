// Service applicatif M4 : soumissions, workflow, historique.
package com.ong.se.collection.application;

import java.time.Instant; import java.util.*;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.collection.api.dto.*;
import com.ong.se.collection.domain.*;
import com.ong.se.collection.infrastructure.*;
import com.ong.se.common.error.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.security.ScopeGuard;
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.identity.domain.User; import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRepository; import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;

@Service
public class SubmissionService {
 public static final SortWhitelist SORT_WHITELIST = SortWhitelist.of("createdAt","submittedAt","status").withDefault("createdAt", org.springframework.data.domain.Sort.Direction.DESC);
 private static final String NOT_FOUND = "Ressource introuvable.";
 private final SubmissionRepository submissionRepository; private final SubmissionVersionRepository versionRepository; private final SubmissionDecisionRepository decisionRepository;
 private final FormRepository formRepository; private final FormVersionRepository formVersionRepository; private final ProjectRefRepository projectRepository; private final UserRepository userRepository;
 private final UserRoleAssignmentRepository assignmentRepository;
 private final ScopeGuard scopeGuard; private final AuditService auditService;

 public SubmissionService(SubmissionRepository submissionRepository, SubmissionVersionRepository versionRepository, SubmissionDecisionRepository decisionRepository, FormRepository formRepository, FormVersionRepository formVersionRepository, ProjectRefRepository projectRepository, UserRepository userRepository, UserRoleAssignmentRepository assignmentRepository, ScopeGuard scopeGuard, AuditService auditService){
  this.submissionRepository=submissionRepository; this.versionRepository=versionRepository; this.decisionRepository=decisionRepository; this.formRepository=formRepository; this.formVersionRepository=formVersionRepository; this.projectRepository=projectRepository; this.userRepository=userRepository; this.assignmentRepository=assignmentRepository; this.scopeGuard=scopeGuard; this.auditService=auditService;
 }

 @Transactional(readOnly=true)
 public Page<SubmissionListItem> list(AuthenticatedUser actor, UUID projectId, UUID formId, String status, Pageable pageable){
  if (projectId!=null) scopeGuard.requireProject(actor.userId(), projectId);
  if (formId!=null){
   // M4-A1 : un filtre formId hors perimetre doit renvoyer 404 masque (sinon la liste d un formulaire etrangere serait exposee).
   FormEntity form = formRepository.findById(formId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
   scopeGuard.requireProject(actor.userId(), form.getProject().getId());
  }
  // M4-A1 : perimetre organisation/projet des listes (aligne sur ScopeGuard.requireProject, meme regle que M3-A1).
  Set<UUID> orgWide = new LinkedHashSet<>(); Set<UUID> scopedProjects = new LinkedHashSet<>();
  for (UserRoleAssignment a : assignmentRepository.findByUserId(actor.userId())){
   if (a.getProject()!=null) scopedProjects.add(a.getProject().getId());
   else if (a.getOrganization()!=null) orgWide.add(a.getOrganization().getId());
  }
  if (orgWide.isEmpty() && scopedProjects.isEmpty()) return Page.empty(pageable);
  Specification<SubmissionEntity> spec = (root,q,cb)->{
   List<jakarta.persistence.criteria.Predicate> parts = new ArrayList<>();
   if (!orgWide.isEmpty()) parts.add(root.get("project").get("organization").get("id").in(orgWide));
   if (!scopedProjects.isEmpty()) parts.add(root.get("project").get("id").in(scopedProjects));
   return cb.or(parts.toArray(new jakarta.persistence.criteria.Predicate[0]));
  };
  if (projectId!=null) spec = spec.and((root,q,cb)->cb.equal(root.get("project").get("id"), projectId));
  if (formId!=null) spec = spec.and((root,q,cb)->cb.equal(root.get("form").get("id"), formId));
  if (status!=null && !status.isBlank()) spec = spec.and((root,q,cb)->cb.equal(root.get("status"), parseStatus(status)));
  return submissionRepository.findAll(spec, pageable).map(this::toListItem);
 }

 @Transactional
 public SubmissionView create(AuthenticatedUser actor, CreateSubmissionRequest req, String ip, String ua){
  // M4-A1 : perimetre d abord — un doublon appartenant a un autre projet doit rendre un 404 identique a une ressource inconnue (anti-oracle clientUuid), jamais un 409 revelant son existence.
  FormEntity form = formRepository.findById(req.formId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  scopeGuard.requireProject(actor.userId(), form.getProject().getId());
  submissionRepository.findByClientUuid(req.clientUuid()).ifPresent(s->{
   if (!s.getProject().getId().equals(form.getProject().getId())) throw new NotFoundException(NOT_FOUND);
   throw new ConflictException("clientUuid déjà utilisé.");
  });
  FormVersionEntity fv = formVersionRepository.findById(req.formVersionId()).orElseThrow(() -> new NotFoundException("Version de formulaire introuvable."));
  if (!fv.getForm().getId().equals(form.getId())) throw new ValidationException("formVersionId","n'appartient pas au formulaire");
  User user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  SubmissionEntity s = new SubmissionEntity(form.getProject(), form, fv, req.clientUuid());
  s.setDeviceId(req.deviceId()); s.setLatitude(req.latitude()); s.setLongitude(req.longitude()); s.setClientCreatedAt(req.clientCreatedAt()); s.setCreatedBy(user);
  submissionRepository.save(s);
  SubmissionVersionEntity sv = new SubmissionVersionEntity(s, 1, req.payloadJson()==null?"{}":req.payloadJson(), user);
  versionRepository.save(sv);
  audit(actor,"SUBMISSION_CREATED","SUBMISSION",s.getId().toString(),ip,ua);
  return toView(s, sv);
 }

 @Transactional(readOnly=true)
 public SubmissionView get(AuthenticatedUser actor, UUID id){
  SubmissionEntity s = requireSubmission(actor, id);
  SubmissionVersionEntity sv = versionRepository.findTopBySubmissionIdOrderByVersionNumberDesc(id).orElse(null);
  return toView(s, sv);
 }

 @Transactional
 public SubmissionView patchDraft(AuthenticatedUser actor, UUID id, UpdateDraftRequest req, String ip, String ua){
  SubmissionEntity s = requireSubmission(actor, id);
  if (s.getStatus()!=SubmissionStatus.DRAFT && s.getStatus()!=SubmissionStatus.A_CORRIGER) throw new ConflictException("Seuls les brouillons/corrections sont modifiables.");
  requireCreator(actor, s);
  SubmissionVersionEntity latest = latestVersion(id);
  if (req.payloadJson()!=null) {
   SubmissionVersionEntity nv = new SubmissionVersionEntity(s, latest.getVersionNumber()+1, req.payloadJson(), userRepository.findById(actor.userId()).orElse(null));
   versionRepository.save(nv); latest = nv;
  }
  if (req.latitude()!=null) s.setLatitude(req.latitude());
  if (req.longitude()!=null) s.setLongitude(req.longitude());
  if (s.getStatus()==SubmissionStatus.A_CORRIGER) s.setStatus(SubmissionStatus.DRAFT);
  submissionRepository.save(s);
  audit(actor,"SUBMISSION_DRAFT_UPDATED","SUBMISSION",s.getId().toString(),ip,ua);
  return toView(s, latest);
 }

 @Transactional
 public SubmissionView submit(AuthenticatedUser actor, UUID id, String ip, String ua){
  SubmissionEntity s = requireSubmission(actor, id);
  requireCreator(actor, s);
  if (s.getStatus()!=SubmissionStatus.DRAFT && s.getStatus()!=SubmissionStatus.A_CORRIGER) throw new ConflictException("Statut incompatible pour soumission.");
  User user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  s.setStatus(SubmissionStatus.SOUMISE); s.setSubmittedAt(Instant.now()); s.setSubmittedBy(user);
  submissionRepository.save(s);
  decisionRepository.save(new SubmissionDecisionEntity(s, SubmissionDecisionType.SUBMIT, null, user));
  audit(actor,"SUBMISSION_SUBMITTED","SUBMISSION",s.getId().toString(),ip,ua);
  return toView(s, latestVersion(id));
 }

 @Transactional
 public SubmissionView validateSupervisor(AuthenticatedUser actor, UUID id, String ip, String ua){
  SubmissionEntity s = requireSubmission(actor, id);
  if (s.getStatus()!=SubmissionStatus.SOUMISE) throw new ConflictException("Statut incompatible pour validation superviseur.");
  User user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  s.setStatus(SubmissionStatus.VALIDEE_SUPERVISEUR); submissionRepository.save(s);
  decisionRepository.save(new SubmissionDecisionEntity(s, SubmissionDecisionType.VALIDATE_SUPERVISOR, null, user));
  audit(actor,"SUBMISSION_VALIDATED_SUPERVISOR","SUBMISSION",s.getId().toString(),ip,ua);
  return toView(s, latestVersion(id));
 }

 @Transactional
 public SubmissionView validateFinal(AuthenticatedUser actor, UUID id, String ip, String ua){
  SubmissionEntity s = requireSubmission(actor, id);
  if (s.getStatus()!=SubmissionStatus.VALIDEE_SUPERVISEUR) throw new ConflictException("Statut incompatible pour validation finale.");
  if (s.getCreatedBy()!=null && s.getCreatedBy().getId().equals(actor.userId())) throw new ApiException(ErrorCode.ACCESS_DENIED, "Le validateur final doit être différent du créateur.");
  User user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  s.setStatus(SubmissionStatus.VALIDEE); submissionRepository.save(s);
  decisionRepository.save(new SubmissionDecisionEntity(s, SubmissionDecisionType.VALIDATE_FINAL, null, user));
  audit(actor,"SUBMISSION_VALIDATED_FINAL","SUBMISSION",s.getId().toString(),ip,ua);
  return toView(s, latestVersion(id));
 }

 @Transactional
 public SubmissionView reject(AuthenticatedUser actor, UUID id, DecisionRequest req, String ip, String ua){
  SubmissionEntity s = requireSubmission(actor, id);
  if (s.getStatus()!=SubmissionStatus.SOUMISE && s.getStatus()!=SubmissionStatus.VALIDEE_SUPERVISEUR) throw new ConflictException("Statut incompatible pour rejet.");
  String reason = requireReason(req);
  User user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  s.setStatus(SubmissionStatus.REJETEE); submissionRepository.save(s);
  decisionRepository.save(new SubmissionDecisionEntity(s, SubmissionDecisionType.REJECT, reason, user));
  audit(actor,"SUBMISSION_REJECTED","SUBMISSION",s.getId().toString(),ip,ua);
  return toView(s, latestVersion(id));
 }

 @Transactional
 public SubmissionView requestCorrection(AuthenticatedUser actor, UUID id, DecisionRequest req, String ip, String ua){
  SubmissionEntity s = requireSubmission(actor, id);
  if (s.getStatus()!=SubmissionStatus.SOUMISE && s.getStatus()!=SubmissionStatus.VALIDEE_SUPERVISEUR) throw new ConflictException("Statut incompatible pour retour correction.");
  String reason = requireReason(req);
  User user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  s.setStatus(SubmissionStatus.A_CORRIGER); submissionRepository.save(s);
  decisionRepository.save(new SubmissionDecisionEntity(s, SubmissionDecisionType.REQUEST_CORRECTION, reason, user));
  audit(actor,"SUBMISSION_CORRECTION_REQUESTED","SUBMISSION",s.getId().toString(),ip,ua);
  return toView(s, latestVersion(id));
 }

 @Transactional
 public SubmissionView correct(AuthenticatedUser actor, UUID id, UpdateDraftRequest req, String ip, String ua){
  SubmissionEntity s = requireSubmission(actor, id);
  if (s.getStatus()!=SubmissionStatus.A_CORRIGER) throw new ConflictException("La soumission n'est pas en attente de correction.");
  requireCreator(actor, s);
  SubmissionVersionEntity latest = latestVersion(id);
  String payload = req!=null && req.payloadJson()!=null ? req.payloadJson() : latest.getPayloadJson();
  SubmissionVersionEntity nv = new SubmissionVersionEntity(s, latest.getVersionNumber()+1, payload, userRepository.findById(actor.userId()).orElse(null));
  versionRepository.save(nv);
  if (req!=null && req.latitude()!=null) s.setLatitude(req.latitude());
  if (req!=null && req.longitude()!=null) s.setLongitude(req.longitude());
  s.setStatus(SubmissionStatus.DRAFT); submissionRepository.save(s);
  audit(actor,"SUBMISSION_CORRECTED","SUBMISSION",s.getId().toString(),ip,ua);
  return toView(s, nv);
 }

 @Transactional(readOnly=true)
 public List<SubmissionHistoryItem> history(AuthenticatedUser actor, UUID id){
  requireSubmission(actor, id);
  List<SubmissionHistoryItem> items = new ArrayList<>();
  for (SubmissionVersionEntity v : versionRepository.findBySubmissionIdOrderByVersionNumberDesc(id))
   items.add(new SubmissionHistoryItem("VERSION","CREATED",null, v.getCreatedBy()==null?null:v.getCreatedBy().getId(), v.getCreatedAt(), v.getVersionNumber()));
  for (SubmissionDecisionEntity d : decisionRepository.findBySubmissionIdOrderByCreatedAtAsc(id))
   items.add(new SubmissionHistoryItem("DECISION", d.getDecision().name(), d.getReason(), d.getActor()==null?null:d.getActor().getId(), d.getCreatedAt(), null));
  items.sort(Comparator.comparing(SubmissionHistoryItem::at, Comparator.nullsLast(Comparator.naturalOrder())));
  return items;
 }

 private SubmissionEntity requireSubmission(AuthenticatedUser actor, UUID id){
  SubmissionEntity s = submissionRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  scopeGuard.requireProject(actor.userId(), s.getProject().getId());
  return s;
 }
 private void requireCreator(AuthenticatedUser actor, SubmissionEntity s){
  if (s.getCreatedBy()==null || !s.getCreatedBy().getId().equals(actor.userId())) throw new ApiException(ErrorCode.ACCESS_DENIED, "Seul le créateur peut effectuer cette action.");
 }
 private SubmissionVersionEntity latestVersion(UUID id){ return versionRepository.findTopBySubmissionIdOrderByVersionNumberDesc(id).orElseThrow(() -> new NotFoundException(NOT_FOUND)); }
 private String requireReason(DecisionRequest req){ if(req==null||req.reason()==null||req.reason().isBlank()) throw new ValidationException("reason","motif requis"); return req.reason().trim(); }
 private SubmissionStatus parseStatus(String s){ try { return SubmissionStatus.valueOf(s.trim().toUpperCase(Locale.ROOT)); } catch(Exception e){ throw new ValidationException("status","valeur invalide"); } }
 private SubmissionListItem toListItem(SubmissionEntity s){ return new SubmissionListItem(s.getId(), s.getProject().getId(), s.getForm().getId(), s.getFormVersion().getId(), s.getClientUuid(), s.getStatus().name(), s.getCreatedAt(), s.getSubmittedAt()); }
 private SubmissionView toView(SubmissionEntity s, SubmissionVersionEntity sv){ return new SubmissionView(s.getId(), s.getProject().getId(), s.getForm().getId(), s.getFormVersion().getId(), s.getClientUuid(), s.getDeviceId(), s.getStatus().name(), s.getLatitude(), s.getLongitude(), s.getClientCreatedAt(), s.getSubmittedAt(), s.getSubmittedBy()==null?null:s.getSubmittedBy().getId(), s.getCreatedBy()==null?null:s.getCreatedBy().getId(), sv==null?null:sv.getPayloadJson(), sv==null?0:sv.getVersionNumber(), s.getCreatedAt(), s.getUpdatedAt()); }
 private void audit(AuthenticatedUser actor, String action, String entityType, String entityId, String ip, String ua){ auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null, entityType, entityId, null, null, ip, ua); }
}
