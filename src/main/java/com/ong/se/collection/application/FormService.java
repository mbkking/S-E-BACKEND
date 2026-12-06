// Service applicatif M4 : formulaires, versions, questions draft.
package com.ong.se.collection.application;

import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.ong.se.audit.AuditService;
import com.ong.se.collection.api.dto.*;
import com.ong.se.collection.domain.*;
import com.ong.se.collection.infrastructure.*;
import com.ong.se.common.error.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.security.ScopeGuard;
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.domain.ProjectRef; import com.ong.se.project.infrastructure.ProjectRefRepository;

@Service
public class FormService {
 public static final SortWhitelist SORT_WHITELIST = SortWhitelist.of("code","title","createdAt","status").withDefault("createdAt", org.springframework.data.domain.Sort.Direction.DESC);
 private static final String NOT_FOUND = "Ressource introuvable.";
 /** Types de questions acceptes par le moteur M4 (BF-M4-01). */
 public static final Set<String> ALLOWED_TYPES = Set.of("TEXT","NUMBER","DATE","BOOLEAN","CHOICE","MULTI_CHOICE","GPS","PHOTO","FILE");
 private final FormRepository formRepository; private final FormVersionRepository versionRepository;
 private final ProjectRefRepository projectRepository; private final UserRepository userRepository;
 private final UserRoleAssignmentRepository assignmentRepository;
 private final ScopeGuard scopeGuard; private final AuditService auditService; private final ObjectMapper objectMapper;

 public FormService(FormRepository formRepository, FormVersionRepository versionRepository, ProjectRefRepository projectRepository, UserRepository userRepository, UserRoleAssignmentRepository assignmentRepository, ScopeGuard scopeGuard, AuditService auditService, ObjectMapper objectMapper) {
  this.formRepository=formRepository; this.versionRepository=versionRepository; this.projectRepository=projectRepository; this.userRepository=userRepository; this.assignmentRepository=assignmentRepository; this.scopeGuard=scopeGuard; this.auditService=auditService; this.objectMapper=objectMapper;
 }

 @Transactional(readOnly=true)
 public Page<FormListItem> list(AuthenticatedUser actor, UUID projectId, String status, Pageable pageable) {
  if (projectId!=null) scopeGuard.requireProject(actor.userId(), projectId);
  // M4-A1 : perimetre organisation/projet des listes (aligne sur ScopeGuard.requireProject, meme regle que M3-A1) — une affectation limitee a un projet ne doit pas exposer les formulaires des autres projets.
  Set<UUID> orgWide = new LinkedHashSet<>(); Set<UUID> scopedProjects = new LinkedHashSet<>();
  for (UserRoleAssignment a : assignmentRepository.findByUserId(actor.userId())){
   if (a.getProject()!=null) scopedProjects.add(a.getProject().getId());
   else if (a.getOrganization()!=null) orgWide.add(a.getOrganization().getId());
  }
  if (orgWide.isEmpty() && scopedProjects.isEmpty()) return Page.empty(pageable);
  Specification<FormEntity> spec = (root,q,cb) -> {
   List<jakarta.persistence.criteria.Predicate> parts = new ArrayList<>();
   if (!orgWide.isEmpty()) parts.add(root.get("project").get("organization").get("id").in(orgWide));
   if (!scopedProjects.isEmpty()) parts.add(root.get("project").get("id").in(scopedProjects));
   return cb.or(parts.toArray(new jakarta.persistence.criteria.Predicate[0]));
  };
  if (projectId!=null) spec = spec.and((root,q,cb)->cb.equal(root.get("project").get("id"), projectId));
  if (status!=null && !status.isBlank()) spec = spec.and((root,q,cb)->cb.equal(root.get("status"), parseStatus(status)));
  return formRepository.findAll(spec, pageable).map(this::toListItem);
 }

 @Transactional
 public FormView create(AuthenticatedUser actor, CreateFormRequest req, String ip, String ua) {
  scopeGuard.requireProject(actor.userId(), req.projectId());
  ProjectRef project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  formRepository.findByProjectIdAndCode(project.getId(), req.code().trim()).ifPresent(f->{throw new ConflictException("Un formulaire existe déjà avec ce code.");});
  FormEntity f = new FormEntity(project, req.code().trim(), req.title().trim());
  f.setDescription(trimToNull(req.description()));
  f.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
  f.setDraftSchemaJson("{\"questions\":[],\"rules\":[]}");
  formRepository.save(f);
  audit(actor,"FORM_CREATED","FORM",f.getId().toString(),ip,ua);
  return toView(f);
 }

 @Transactional(readOnly=true)
 public FormView get(AuthenticatedUser actor, UUID formId) { return toView(requireForm(actor, formId)); }

 @Transactional
 public FormView update(AuthenticatedUser actor, UUID formId, UpdateFormRequest req, String ip, String ua) {
  FormEntity f = requireForm(actor, formId);
  ensureDraftEditable(f);
  if (req.code()!=null) { String code=req.code().trim(); if(code.isBlank()) throw new ValidationException("code","ne peut pas être vide");
    formRepository.findByProjectIdAndCode(f.getProject().getId(), code).filter(o->!o.getId().equals(f.getId())).ifPresent(o->{throw new ConflictException("Code formulaire déjà utilisé.");}); f.setCode(code); }
  if (req.title()!=null) f.setTitle(requireNonBlank(req.title(),"title"));
  if (req.description()!=null) f.setDescription(trimToNull(req.description()));
  if (req.draftSchemaJson()!=null) {
   Map<String,Object> schema = parseSchema(req.draftSchemaJson());
   validateSchemaStructure(schema);
   f.setDraftSchemaJson(req.draftSchemaJson());
  }
  formRepository.save(f); audit(actor,"FORM_UPDATED","FORM",f.getId().toString(),ip,ua); return toView(f);
 }

 @Transactional
 public FormView addQuestion(AuthenticatedUser actor, UUID formId, QuestionRequest req, String ip, String ua) {
  FormEntity f = requireForm(actor, formId); ensureDraftEditable(f);
  Map<String,Object> schema = parseSchema(f.getDraftSchemaJson());
  List<Map<String,Object>> questions = questions(schema);
  String qid = requireNonBlank(req.questionId(),"questionId");
  for (Map<String,Object> q : questions) if (qid.equals(String.valueOf(q.get("questionId")))) throw new ConflictException("questionId déjà existant dans le brouillon.");
  int defaultOrder = questions.stream().mapToInt(q -> intValue(q.get("order"), 0)).max().orElse(0) + 1;
  Map<String,Object> question = questionMap(req, null, defaultOrder);
  validateQuestion(question, questions);
  questions.add(question);
  f.setDraftSchemaJson(writeSchema(schema)); formRepository.save(f);
  audit(actor,"FORM_QUESTION_ADDED","FORM",f.getId().toString(),ip,ua); return toView(f);
 }

 @Transactional
 public FormView updateQuestion(AuthenticatedUser actor, UUID formId, String questionId, QuestionRequest req, String ip, String ua) {
  FormEntity f = requireForm(actor, formId); ensureDraftEditable(f);
  Map<String,Object> schema = parseSchema(f.getDraftSchemaJson());
  List<Map<String,Object>> questions = questions(schema);
  boolean found=false;
  for (int i=0;i<questions.size();i++) {
   if (questionId.equals(String.valueOf(questions.get(i).get("questionId")))) {
    Map<String,Object> updated = questionMap(req, questions.get(i), intValue(questions.get(i).get("order"), i+1));
    List<Map<String,Object>> others = new ArrayList<>(questions); others.remove(i);
    validateQuestion(updated, others);
    questions.set(i, updated); found=true; break;
   }
  }
  if (!found) throw new NotFoundException(NOT_FOUND);
  f.setDraftSchemaJson(writeSchema(schema)); formRepository.save(f);
  audit(actor,"FORM_QUESTION_UPDATED","FORM",f.getId().toString(),ip,ua); return toView(f);
 }

 @Transactional
 public FormView deleteQuestion(AuthenticatedUser actor, UUID formId, String questionId, String ip, String ua) {
  FormEntity f = requireForm(actor, formId); ensureDraftEditable(f);
  Map<String,Object> schema = parseSchema(f.getDraftSchemaJson());
  List<Map<String,Object>> questions = questions(schema);
  boolean removed = questions.removeIf(q -> questionId.equals(String.valueOf(q.get("questionId"))));
  if (!removed) throw new NotFoundException(NOT_FOUND);
  // Une regle conditionnelle ne peut plus referencer une question supprimee.
  removeDanglingRules(schema, questions);
  f.setDraftSchemaJson(writeSchema(schema)); formRepository.save(f);
  audit(actor,"FORM_QUESTION_REMOVED","FORM",f.getId().toString(),ip,ua); return toView(f);
 }

 @Transactional
 public FormView validate(AuthenticatedUser actor, UUID formId, String ip, String ua) {
  FormEntity f = requireForm(actor, formId); ensureDraftEditable(f);
  Map<String,Object> schema = parseSchema(f.getDraftSchemaJson());
  List<Map<String,Object>> questions = questions(schema);
  if (questions.isEmpty()) throw new ValidationException("questions","au moins une question est requise");
  validateSchemaStructure(schema);
  audit(actor,"FORM_VALIDATED","FORM",f.getId().toString(),ip,ua);
  return toView(f);
 }

 @Transactional
 public FormVersionView publish(AuthenticatedUser actor, UUID formId, String ip, String ua) {
  FormEntity f = requireForm(actor, formId); ensureDraftEditable(f);
  validate(actor, formId, ip, ua);
  int next = versionRepository.findTopByFormIdOrderByVersionNumberDesc(formId).map(v->v.getVersionNumber()+1).orElse(1);
  FormVersionEntity v = new FormVersionEntity(f, next, f.getDraftSchemaJson(), userRepository.findById(actor.userId()).orElse(null));
  versionRepository.save(v);
  f.setPublishedVersion(v); f.setStatus(FormStatus.ACTIVE);
  formRepository.save(f);
  audit(actor,"FORM_PUBLISHED","FORM_VERSION",v.getId().toString(),ip,ua);
  return toVersionView(v);
 }

 @Transactional(readOnly=true)
 public List<FormVersionView> versions(AuthenticatedUser actor, UUID formId) {
  requireForm(actor, formId);
  return versionRepository.findByFormIdOrderByVersionNumberDesc(formId).stream().map(this::toVersionView).toList();
 }

 @Transactional(readOnly=true)
 public Map<String,Object> offlinePackage(AuthenticatedUser actor, UUID formId) {
  FormEntity f = requireForm(actor, formId);
  FormVersionEntity pv = f.getPublishedVersion();
  Map<String,Object> out = new LinkedHashMap<>();
  out.put("form", toView(f));
  out.put("publishedVersion", pv==null?null:toVersionView(pv));
  // Package prechargeable : uniquement une version publiee, jamais le brouillon.
  out.put("schemaJson", pv==null?null:pv.getSchemaJson());
  return out;
 }

 private FormEntity requireForm(AuthenticatedUser actor, UUID formId) {
  FormEntity f = formRepository.findById(formId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  scopeGuard.requireProject(actor.userId(), f.getProject().getId());
  return f;
 }
 private void ensureDraftEditable(FormEntity f) {
  if (f.getStatus()==FormStatus.ARCHIVED || f.getStatus()==FormStatus.EXPIRED) throw new ConflictException("Formulaire non modifiable dans cet état.");
 }
 private FormStatus parseStatus(String s){ try { return FormStatus.valueOf(s.trim().toUpperCase(Locale.ROOT)); } catch(Exception e){ throw new ValidationException("status","valeur invalide"); } }
 @Transactional
 public FormView archive(AuthenticatedUser actor, UUID formId, String reason, String ip, String ua) {
  FormEntity f = requireForm(actor, formId);
  f.setStatus(FormStatus.ARCHIVED); f.setLifecycleReason(reason);
  formRepository.save(f); audit(actor, "FORM_ARCHIVED", "Form", f.getId().toString(), ip, ua); return toView(f);
 }
 @Transactional
 public FormView expire(AuthenticatedUser actor, UUID formId, Instant expiresAt, String reason, String ip, String ua) {
  FormEntity f = requireForm(actor, formId);
  f.setExpiresAt(expiresAt); f.setLifecycleReason(reason);
  if (expiresAt != null && !expiresAt.isAfter(Instant.now())) f.setStatus(FormStatus.EXPIRED);
  formRepository.save(f); audit(actor, "FORM_EXPIRED", "Form", f.getId().toString(), ip, ua); return toView(f);
 }
 @Transactional
 public FormView reactivate(AuthenticatedUser actor, UUID formId, String reason, String ip, String ua) {
  FormEntity f = requireForm(actor, formId);
  f.setStatus(FormStatus.ACTIVE);
  // Une reactivation doit lever l'expiration precedente, sinon la synchronisation resterait refusee.
  f.setExpiresAt(null);
  f.setLifecycleReason(reason);
  formRepository.save(f); audit(actor, "FORM_REACTIVATED", "Form", f.getId().toString(), ip, ua); return toView(f);
 }
 @Transactional(readOnly=true)
 public com.ong.se.collection.api.dto.FormStatusView status(AuthenticatedUser actor, UUID formId) {
  FormEntity f = requireForm(actor, formId);
  Integer vn = f.getPublishedVersion()==null?null:f.getPublishedVersion().getVersionNumber();
  UUID vid = f.getPublishedVersion()==null?null:f.getPublishedVersion().getId();
  return new com.ong.se.collection.api.dto.FormStatusView(f.getId(), f.getStatus().name(), vn, vid, f.getExpiresAt(), f.getLifecycleReason());
 }
 private FormListItem toListItem(FormEntity f){ Integer vn = f.getPublishedVersion()==null?null:f.getPublishedVersion().getVersionNumber(); return new FormListItem(f.getId(), f.getProject().getId(), f.getCode(), f.getTitle(), f.getStatus().name(), vn); }
 private FormView toView(FormEntity f){ Integer vn = f.getPublishedVersion()==null?null:f.getPublishedVersion().getVersionNumber(); UUID vid = f.getPublishedVersion()==null?null:f.getPublishedVersion().getId(); return new FormView(f.getId(), f.getProject().getId(), f.getCode(), f.getTitle(), f.getDescription(), f.getStatus().name(), f.getDraftSchemaJson(), vn, vid, f.getExpiresAt(), f.getLifecycleReason(), f.getCreatedAt(), f.getUpdatedAt()); }
 private FormVersionView toVersionView(FormVersionEntity v){ return new FormVersionView(v.getId(), v.getForm().getId(), v.getVersionNumber(), v.getSchemaJson(), v.getPublishedAt(), v.getPublishedBy()==null?null:v.getPublishedBy().getId()); }
 private void audit(AuthenticatedUser actor, String action, String entityType, String entityId, String ip, String ua){ auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null, entityType, entityId, null, null, ip, ua); }
 private Map<String,Object> parseSchema(String json){ if (json==null || json.isBlank()) return new LinkedHashMap<>(Map.of("questions", new ArrayList<>(), "rules", new ArrayList<>())); try { return objectMapper.readValue(json, new TypeReference<Map<String,Object>>(){}); } catch(Exception e){ throw new ValidationException("draftSchemaJson","JSON invalide"); } }
 private String writeSchema(Map<String,Object> schema){ try { return objectMapper.writeValueAsString(schema); } catch(Exception e){ throw new ApiException(ErrorCode.INTERNAL_ERROR, "Erreur sérialisation schéma."); } }
 @SuppressWarnings("unchecked")
 private List<Map<String,Object>> questions(Map<String,Object> schema){ Object q=schema.get("questions"); if (q instanceof List<?> l){ List<Map<String,Object>> out=new ArrayList<>(); for(Object o:l) if(o instanceof Map<?,?> m) out.add((Map<String,Object>)m); schema.put("questions", out); return out; } List<Map<String,Object>> out=new ArrayList<>(); schema.put("questions", out); return out; }

 /** Valide la structure complete d'un schema (types, options, regles, ordre, sections). */
 private void validateSchemaStructure(Map<String,Object> schema) {
  List<Map<String,Object>> questions = questions(schema);
  Set<String> ids = new LinkedHashSet<>();
  for (Map<String,Object> q : questions) {
   validateQuestion(q, new ArrayList<>(questions));
   String id = String.valueOf(q.get("questionId"));
   if (!ids.add(id)) throw new ValidationException("questions", "questionId dupliqué: " + id);
  }
  Object sections = schema.get("sections");
  if (sections != null && !(sections instanceof List<?>)) throw new ValidationException("sections", "doit être une liste");
 }

 private void validateQuestion(Map<String,Object> q, List<Map<String,Object>> others) {
  if (isBlank(q.get("questionId"))) throw new ValidationException("questionId","requis");
  if (isBlank(q.get("type"))) throw new ValidationException("type","requis");
  if (isBlank(q.get("label"))) throw new ValidationException("label","requis");
  String type = normalizeType(String.valueOf(q.get("type")));
  if (!ALLOWED_TYPES.contains(type)) throw new ValidationException("type","type de question non supporté: " + q.get("type"));
  if ((type.equals("CHOICE") || type.equals("MULTI_CHOICE")) && extractOptions(q.get("optionsJson")).isEmpty())
   throw new ValidationException("optionsJson","au moins une option est requise pour une question à choix");
  if (q.get("order") != null && intValue(q.get("order"), 0) < 0) throw new ValidationException("order","doit être positif ou nul");
  Object rules = q.get("rulesJson");
  if (rules != null && !String.valueOf(rules).isBlank()) {
   Map<String,Object> parsed = parseJsonObject("rulesJson", String.valueOf(rules));
   String target = conditionQuestionId(parsed);
   if (target != null && others.stream().noneMatch(o -> target.equals(String.valueOf(o.get("questionId")))))
    throw new ValidationException("rulesJson","référence une question inconnue: " + target);
  }
 }

 @SuppressWarnings("unchecked")
 private void removeDanglingRules(Map<String,Object> schema, List<Map<String,Object>> questions) {
  Set<String> ids = new HashSet<>();
  for (Map<String,Object> q : questions) ids.add(String.valueOf(q.get("questionId")));
  for (Map<String,Object> q : questions) {
   Object rules = q.get("rulesJson");
   if (rules == null || String.valueOf(rules).isBlank()) continue;
   try {
    Map<String,Object> parsed = parseJsonObject("rulesJson", String.valueOf(rules));
    String target = conditionQuestionId(parsed);
    if (target != null && !ids.contains(target)) q.put("rulesJson", null);
   } catch (ApiException ignored) { q.put("rulesJson", null); }
  }
 }

 private String conditionQuestionId(Map<String,Object> rules) {
  Object cond = rules.get("showIf") != null ? rules.get("showIf") : rules.get("visibleIf");
  if (cond instanceof Map<?,?> m && m.get("questionId") != null) return String.valueOf(m.get("questionId"));
  return null;
 }

 private Map<String,Object> questionMap(QuestionRequest req, Map<String,Object> existing, int defaultOrder) {
  Map<String,Object> m=new LinkedHashMap<>();
  m.put("questionId", req.questionId().trim());
  m.put("type", req.type().trim());
  m.put("label", req.label().trim());
  m.put("required", req.required()!=null ? req.required() : Boolean.TRUE.equals(existing==null?null:existing.get("required")));
  m.put("optionsJson", req.optionsJson()!=null ? trimToNull(req.optionsJson()) : existing==null?null:existing.get("optionsJson"));
  m.put("rulesJson", req.rulesJson()!=null ? trimToNull(req.rulesJson()) : existing==null?null:existing.get("rulesJson"));
  m.put("order", req.order()!=null ? req.order() : (existing!=null && existing.get("order")!=null ? intValue(existing.get("order"), defaultOrder) : defaultOrder));
  m.put("section", req.section()!=null ? trimToNull(req.section()) : existing==null?null:existing.get("section"));
  m.put("helpText", req.helpText()!=null ? trimToNull(req.helpText()) : existing==null?null:existing.get("helpText"));
  m.put("validationJson", req.validationJson()!=null ? trimToNull(req.validationJson()) : existing==null?null:existing.get("validationJson"));
  return m;
 }

 /** Normalise les alias de types utilises par les clients terrain. */
 public static String normalizeType(String raw) {
  if (raw == null) return "";
  String t = raw.trim().toUpperCase(Locale.ROOT)
    .replace('É','E').replace('È','E').replace('Ê','E').replace('À','A').replace('Ç','C');
  return switch (t) {
   case "TEXTE", "TEXT", "STRING", "TEXTE_LONG", "LONG_TEXT" -> "TEXT";
   case "NOMBRE", "NUMBER", "NUMERIC", "DECIMAL", "INTEGER", "ENTIER" -> "NUMBER";
   case "DATE", "DATETIME", "DATE_TIME" -> "DATE";
   case "BOOLEEN", "BOOLEAN", "BOOL" -> "BOOLEAN";
   case "CHOIX_UNIQUE", "SINGLE_CHOICE", "SELECT", "RADIO" -> "CHOICE";
   case "CHOIX_MULTIPLE", "MULTIPLE_CHOICE", "MULTISELECT", "CHECKBOX" -> "MULTI_CHOICE";
   case "GPS", "GEOLOCATION", "LOCATION" -> "GPS";
   case "PHOTO", "IMAGE" -> "PHOTO";
   case "FICHIER", "FILE", "DOCUMENT" -> "FILE";
   default -> t;
  };
 }

 @SuppressWarnings("unchecked")
 public List<Object> extractOptions(Object optionsJson) {
  if (optionsJson == null) return List.of();
  Object parsed = optionsJson;
  if (optionsJson instanceof String s) {
   if (s.isBlank()) return List.of();
   try { parsed = objectMapper.readValue(s, Object.class); }
   catch (Exception e) { return List.of(); }
  }
  if (parsed instanceof Map<?,?> m) parsed = m.get("options");
  if (!(parsed instanceof List<?> l)) return List.of();
  List<Object> values = new ArrayList<>();
  for (Object o : l) {
   if (o instanceof Map<?,?> om) {
    Object v = om.containsKey("value") ? om.get("value") : om.get("code");
    if (v != null) values.add(v);
   } else if (o != null) values.add(o);
  }
  return values;
 }

 private Map<String,Object> parseJsonObject(String field, String json) {
  try {
   Map<String,Object> parsed = objectMapper.readValue(json, new TypeReference<Map<String,Object>>(){});
   return parsed == null ? Map.of() : parsed;
  } catch (Exception e) { throw new ValidationException(field, "JSON invalide"); }
 }
 private static int intValue(Object o, int def) { if (o == null) return def; try { return Integer.parseInt(String.valueOf(o)); } catch (Exception e) { return def; } }
 private static boolean isBlank(Object o){ return o==null || String.valueOf(o).isBlank(); }
 private static String requireNonBlank(String v,String f){ if(v==null||v.isBlank()) throw new ValidationException(f,"ne peut pas être vide"); return v.trim(); }
 private static String trimToNull(String v){ return v==null||v.isBlank()?null:v.trim(); }
}
