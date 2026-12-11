// Service applicatif M5 : missions agent terrain (creation, execution, compte rendu, validation).
package com.ong.se.execution.application;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.execution.api.dto.FieldMissionRequest;
import com.ong.se.execution.api.dto.FieldMissionStatusRequest;
import com.ong.se.execution.api.dto.FieldMissionValidateRequest;
import com.ong.se.execution.api.dto.FieldMissionView;
import com.ong.se.execution.domain.FieldMission;
import com.ong.se.execution.infrastructure.FieldMissionRepository;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectZone;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectZoneRepository;

@Service
public class FieldMissionService {
    private static final String NOT_FOUND = "Ressource introuvable.";
    private final FieldMissionRepository repository;
    private final ProjectRefRepository projectRepository;
    private final ProjectZoneRepository zoneRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    private final com.ong.se.document.application.EvidenceGuard evidenceGuard;
    private final com.ong.se.common.security.PermissionEvaluator permissionEvaluator;

    public FieldMissionService(FieldMissionRepository repository, ProjectRefRepository projectRepository,
            ProjectZoneRepository zoneRepository, UserRepository userRepository, ScopeGuard scopeGuard,
            AuditService auditService, ObjectMapper objectMapper,
            com.ong.se.document.application.EvidenceGuard evidenceGuard,
            com.ong.se.common.security.PermissionEvaluator permissionEvaluator) {
        this.evidenceGuard = evidenceGuard;
        this.permissionEvaluator = permissionEvaluator;
        this.repository = repository;
        this.projectRepository = projectRepository;
        this.zoneRepository = zoneRepository;
        this.userRepository = userRepository;
        this.scopeGuard = scopeGuard;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public FieldMissionView create(AuthenticatedUser actor, FieldMissionRequest req, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), req.projectId());
        ProjectRef project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        FieldMission m = new FieldMission(project, requireNonBlank(req.title(), "title"));
        if (req.status() != null && !req.status().isBlank() && !"PLANNED".equals(normalizeStatus(req.status())))
            throw new ValidationException("status", "une mission est créée au statut PLANNED");
        apply(m, req, project);
        m.setStatus("PLANNED");
        m.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        repository.save(m);
        audit(actor, "FIELD_MISSION_CREATED", m.getId().toString(), ip, ua);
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
        return toView(requireMission(actor, id));
    }

    @Transactional
    public FieldMissionView update(AuthenticatedUser actor, UUID id, FieldMissionRequest req, String ip, String ua) {
        FieldMission m = requireMission(actor, id);
        requireEditable(m);
        if (req.title() != null && !req.title().isBlank()) m.setTitle(req.title().trim());
        apply(m, req, m.getProject());
        if (req.status() != null && !req.status().isBlank()) applyStatusTransition(m, normalizeStatus(req.status()));
        repository.save(m);
        audit(actor, "FIELD_MISSION_UPDATED", m.getId().toString(), ip, ua);
        return toView(m);
    }

    @Transactional
    public FieldMissionView updateStatus(AuthenticatedUser actor, UUID id, FieldMissionStatusRequest req, String ip, String ua) {
        FieldMission m = requireMission(actor, id);
        if (req == null) throw new ValidationException("status", "requis");
        requireStatusUpdater(actor, m, req);
        if (req.status() != null && !req.status().isBlank()) applyStatusTransition(m, normalizeStatus(req.status()));
        if (req.report() != null) m.setReport(req.report());
        if (req.findings() != null) m.setFindings(req.findings());
        evidenceGuard.requireUsable(req.evidenceDocumentIds(), m.getProject());
        if (req.evidenceDocumentIds() != null) m.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        if (req.actualStart() != null) m.setActualStart(req.actualStart());
        if (req.actualEnd() != null) m.setActualEnd(req.actualEnd());
        if ("IN_PROGRESS".equals(m.getStatus()) && m.getActualStart() == null) m.setActualStart(Instant.now());
        if ("DONE".equals(m.getStatus()) && m.getActualEnd() == null) m.setActualEnd(Instant.now());
        validateDates(m.getPlannedStart(), m.getPlannedEnd());
        validateDates(m.getActualStart(), m.getActualEnd());
        repository.save(m);
        audit(actor, "FIELD_MISSION_STATUS_UPDATED", m.getId().toString(), ip, ua);
        return toView(m);
    }

    @Transactional
    public FieldMissionView validate(AuthenticatedUser actor, UUID id, FieldMissionValidateRequest req, String ip, String ua) {
        FieldMission m = requireMission(actor, id);
        if (!"DONE".equals(m.getStatus()))
            throw new ConflictException("Seule une mission terminée peut être validée.");
        m.setStatus("VALIDATED");
        m.setValidatedBy(userRepository.findById(actor.userId()).orElse(null));
        m.setValidatedAt(Instant.now());
        m.setValidationComment(req == null ? null : trimToNull(req.comment()));
        evidenceGuard.requireUsable(req == null ? null : req.evidenceDocumentIds(), m.getProject());
        if (req != null && req.evidenceDocumentIds() != null) m.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        repository.save(m);
        audit(actor, "FIELD_MISSION_VALIDATED", m.getId().toString(), ip, ua);
        return toView(m);
    }

    private void apply(FieldMission m, FieldMissionRequest req, ProjectRef project) {
        clearFields(m, req.clearFields());
        if (req.agentUserId() != null) m.setAgent(requireUserInProject(req.agentUserId(), project, "agentUserId"));
        if (req.responsibleUserId() != null) m.setResponsible(requireUserInProject(req.responsibleUserId(), project, "responsibleUserId"));
        if (req.zoneId() != null) m.setZone(requireZoneInProject(req.zoneId(), project));
        if (req.objective() != null) m.setObjective(req.objective());
        if (req.location() != null) m.setLocation(req.location());
        if (req.program() != null) m.setProgram(req.program());
        if (req.plannedStart() != null) m.setPlannedStart(req.plannedStart());
        if (req.plannedEnd() != null) m.setPlannedEnd(req.plannedEnd());
        if (req.report() != null) m.setReport(req.report());
        if (req.findings() != null) m.setFindings(req.findings());
        if (req.teamUserIds() != null) m.setTeamUserIds(toJson(validateTeam(req.teamUserIds(), project)));
        evidenceGuard.requireUsable(req.evidenceDocumentIds(), project);
        if (req.evidenceDocumentIds() != null) m.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        if (req.actualStart() != null) m.setActualStart(req.actualStart());
        if (req.actualEnd() != null) m.setActualEnd(req.actualEnd());
        validateDates(m.getPlannedStart(), m.getPlannedEnd());
        validateDates(m.getActualStart(), m.getActualEnd());
    }

    /**
     * B31 : sans field_mission:update, le chef de mission (agent) fait avancer sa propre
     * mission (depart IN_PROGRESS, retour DONE) et depose son rapport ; rien d'autre.
     */
    private void requireStatusUpdater(AuthenticatedUser actor, FieldMission m, FieldMissionStatusRequest req) {
        if (permissionEvaluator.hasPermission(actor.userId(), "field_mission:update")) return;

        boolean isAgent = m.getAgent() != null && m.getAgent().getId().equals(actor.userId());
        if (!isAgent) throw new ApiException(ErrorCode.ACCESS_DENIED, "Seul le chef de mission peut mettre a jour sa mission.");

        if (req.status() != null && !req.status().isBlank()) {
            String target = normalizeStatus(req.status());
            if (!"IN_PROGRESS".equals(target) && !"DONE".equals(target)) {
                throw new ApiException(ErrorCode.ACCESS_DENIED, "Le chef de mission declare seulement son depart ou son retour.");
            }
        }
    }

    /**
     * B32 : un PATCH ignore les champs absents ou null ; {@code clearFields} nomme ceux a vider.
     */
    private static void clearFields(FieldMission m, List<String> fields) {
        if (fields == null) return;
        for (String field : fields) {
            switch (field) {
                case "agentUserId" -> m.setAgent(null);
                case "responsibleUserId" -> m.setResponsible(null);
                case "zoneId" -> m.setZone(null);
                case "objective" -> m.setObjective(null);
                case "location" -> m.setLocation(null);
                case "program" -> m.setProgram(null);
                case "plannedStart" -> m.setPlannedStart(null);
                case "plannedEnd" -> m.setPlannedEnd(null);
                case "report" -> m.setReport(null);
                case "findings" -> m.setFindings(null);
                case "actualStart" -> m.setActualStart(null);
                case "actualEnd" -> m.setActualEnd(null);
                default -> throw new ValidationException("clearFields", "champ non effacable : " + field);
            }
        }
    }

    private FieldMission requireMission(AuthenticatedUser actor, UUID id) {
        FieldMission m = repository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), m.getProject().getId());
        return m;
    }

    private void requireEditable(FieldMission m) {
        if ("VALIDATED".equals(m.getStatus()) || "CANCELLED".equals(m.getStatus()))
            throw new ConflictException("Mission clôturée : modification impossible.");
    }

    private void applyStatusTransition(FieldMission m, String target) {
        String current = m.getStatus();
        if (current.equals(target)) return;
        boolean allowed = switch (current) {
            case "PLANNED" -> target.equals("IN_PROGRESS") || target.equals("CANCELLED");
            case "IN_PROGRESS" -> target.equals("DONE") || target.equals("CANCELLED");
            case "DONE" -> target.equals("CANCELLED");
            default -> false;
        };
        if (!allowed) throw new ConflictException("Transition de mission interdite : " + current + " -> " + target);
        m.setStatus(target);
        if ("IN_PROGRESS".equals(target) && m.getActualStart() == null) m.setActualStart(Instant.now());
        if ("DONE".equals(target) && m.getActualEnd() == null) m.setActualEnd(Instant.now());
    }

    private String normalizeStatus(String s) {
        String v = s.trim().toUpperCase(Locale.ROOT);
        return switch (v) {
            case "PLANNED", "IN_PROGRESS", "DONE", "VALIDATED", "CANCELLED" -> v;
            default -> throw new ValidationException("status", "valeur invalide");
        };
    }

    private User requireUserInProject(UUID userId, ProjectRef project, String field) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ValidationException(field, "utilisateur introuvable"));
        if (user.getOrganization() == null || project.getOrganization() == null
                || !user.getOrganization().getId().equals(project.getOrganization().getId()))
            throw new ValidationException(field, "utilisateur hors organisation du projet");
        return user;
    }

    private ProjectZone requireZoneInProject(UUID zoneId, ProjectRef project) {
        ProjectZone zone = zoneRepository.findById(zoneId).orElseThrow(() -> new ValidationException("zoneId", "zone introuvable"));
        if (!zone.getProject().getId().equals(project.getId())) throw new ValidationException("zoneId", "zone hors projet");
        return zone;
    }

    private List<UUID> validateTeam(List<UUID> team, ProjectRef project) {
        for (UUID userId : team) requireUserInProject(userId, project, "teamUserIds");
        return team;
    }

    private void validateDates(Instant start, Instant end) {
        if (start != null && end != null && end.isBefore(start))
            throw new ValidationException("actualEnd", "doit être >= date de début");
    }

    private FieldMissionView toView(FieldMission m) {
        return new FieldMissionView(m.getId(), m.getProject().getId(),
                m.getAgent() == null ? null : m.getAgent().getId(),
                m.getResponsible() == null ? null : m.getResponsible().getId(), m.getTitle(), m.getObjective(),
                m.getZone() == null ? null : m.getZone().getId(), m.getLocation(), m.getPlannedStart(),
                m.getPlannedEnd(), m.getProgram(), m.getStatus(), m.getReport(), m.getFindings(),
                fromJson(m.getTeamUserIds()), fromJson(m.getEvidenceDocumentIds()), m.getActualStart(),
                m.getActualEnd(), m.getValidatedBy() == null ? null : m.getValidatedBy().getId(), m.getValidatedAt(),
                m.getValidationComment(), m.getCreatedAt(), m.getUpdatedAt());
    }

    private String toJson(List<UUID> ids) {
        if (ids == null) return null;
        try { return objectMapper.writeValueAsString(ids); }
        catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Erreur sérialisation JSON."); }
    }

    private List<UUID> fromJson(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<List<UUID>>() {}); }
        catch (Exception e) { return List.of(); }
    }

    private void audit(AuthenticatedUser actor, String action, String entityId, String ip, String ua) {
        auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null,
                "FieldMission", entityId, null, null, ip, ua);
    }

    private static String trimToNull(String v) { return v == null || v.isBlank() ? null : v.trim(); }

    private static String requireNonBlank(String v, String field) {
        if (v == null || v.isBlank()) throw new ValidationException(field, "ne peut pas être vide");
        return v.trim();
    }
}
