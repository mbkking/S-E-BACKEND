// Service applicatif A1.5 : missions agent terrain (MVP).
package com.ong.se.execution.application;
import java.util.List; import java.util.UUID;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.ong.se.audit.AuditService;
import com.ong.se.common.error.NotFoundException; import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.security.ScopeGuard;
import com.ong.se.execution.api.dto.FieldMissionRequest; import com.ong.se.execution.api.dto.FieldMissionStatusRequest; import com.ong.se.execution.api.dto.FieldMissionView;
import com.ong.se.execution.domain.FieldMission; import com.ong.se.execution.infrastructure.FieldMissionRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;

@Service
public class FieldMissionService {
 private static final String NOT_FOUND = "Ressource introuvable.";
 private final FieldMissionRepository repository; private final ProjectRefRepository projectRepository; private final UserRepository userRepository; private final ScopeGuard scopeGuard; private final AuditService auditService;
 public FieldMissionService(FieldMissionRepository repository, ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService) { this.repository = repository; this.projectRepository = projectRepository; this.userRepository = userRepository; this.scopeGuard = scopeGuard; this.auditService = auditService; }

 @Transactional
 public FieldMissionView create(AuthenticatedUser actor, FieldMissionRequest req, String ip, String ua) {
  scopeGuard.requireProject(actor.userId(), req.projectId());
  var project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  FieldMission m = new FieldMission(project, req.title().trim());
  apply(m, req);
  m.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
  repository.save(m);
  auditService.record(AuditService.ACTOR_USER, actor.userId(), "FIELD_MISSION_CREATED", AuditService.OUTCOME_SUCCESS, null, "FieldMission", m.getId().toString(), ip, ua);
  return toView(m);
 }

 @Transactional(readOnly = true)
 public List<FieldMissionView> listByProject(AuthenticatedUser actor, UUID projectId) {
  scopeGuard.requireProject(actor.userId(), projectId);
  projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  return repository.findByProjectIdOrderByPlannedStartDesc(projectId).stream().map(this::toView).toList();
 }

 @Transactional(readOnly = true)
 public FieldMissionView get(AuthenticatedUser actor, UUID id) {
  FieldMission m = repository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  scopeGuard.requireProject(actor.userId(), m.getProject().getId());
  return toView(m);
 }

 @Transactional
 public FieldMissionView update(AuthenticatedUser actor, UUID id, FieldMissionRequest req, String ip, String ua) {
  FieldMission m = repository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  scopeGuard.requireProject(actor.userId(), m.getProject().getId());
  if (req.title() != null && !req.title().isBlank()) m.setTitle(req.title().trim());
  apply(m, req);
  repository.save(m);
  auditService.record(AuditService.ACTOR_USER, actor.userId(), "FIELD_MISSION_UPDATED", AuditService.OUTCOME_SUCCESS, null, "FieldMission", m.getId().toString(), ip, ua);
  return toView(m);
 }

 @Transactional
 public FieldMissionView updateStatus(AuthenticatedUser actor, UUID id, FieldMissionStatusRequest req, String ip, String ua) {
  FieldMission m = repository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  scopeGuard.requireProject(actor.userId(), m.getProject().getId());
  if (req.status() != null && !req.status().isBlank()) m.setStatus(normalizeStatus(req.status()));
  if (req.report() != null) m.setReport(req.report());
  repository.save(m);
  auditService.record(AuditService.ACTOR_USER, actor.userId(), "FIELD_MISSION_STATUS_UPDATED", AuditService.OUTCOME_SUCCESS, null, "FieldMission", m.getId().toString(), ip, ua);
  return toView(m);
 }

 private void apply(FieldMission m, FieldMissionRequest req) {
  if (req.agentUserId() != null) m.setAgent(userRepository.findById(req.agentUserId()).orElseThrow(() -> new ValidationException("agentUserId", "utilisateur introuvable")));
  if (req.objective() != null) m.setObjective(req.objective());
  if (req.location() != null) m.setLocation(req.location());
  if (req.plannedStart() != null) m.setPlannedStart(req.plannedStart());
  if (req.plannedEnd() != null) m.setPlannedEnd(req.plannedEnd());
  if (req.plannedStart() != null && req.plannedEnd() != null && req.plannedEnd().isBefore(req.plannedStart())) throw new ValidationException("plannedEnd", "doit etre >= plannedStart");
  if (req.status() != null && !req.status().isBlank()) m.setStatus(normalizeStatus(req.status()));
  if (req.report() != null) m.setReport(req.report());
 }

 private String normalizeStatus(String s) {
  String v = s.trim().toUpperCase();
  return switch (v) { case "PLANNED", "IN_PROGRESS", "DONE", "CANCELLED" -> v; default -> throw new ValidationException("status", "valeur invalide"); };
 }

 private FieldMissionView toView(FieldMission m) { return new FieldMissionView(m.getId(), m.getProject().getId(), m.getAgent() == null ? null : m.getAgent().getId(), m.getTitle(), m.getObjective(), m.getLocation(), m.getPlannedStart(), m.getPlannedEnd(), m.getStatus(), m.getReport(), m.getCreatedAt(), m.getUpdatedAt()); }
}
