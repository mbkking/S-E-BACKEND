package com.ong.se.project.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.project.api.dto.CreateIncidentRequest;
import com.ong.se.project.api.dto.IncidentView;
import com.ong.se.project.api.dto.UpdateIncidentRequest;
import com.ong.se.project.domain.ProjectIncident;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectIncidentRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.transversal.application.NotificationInboxService;

@Service
public class ProjectIncidentService {

	private static final String NOT_FOUND = "Incident introuvable";

	private final ProjectIncidentRepository incidentRepository;
	private final ProjectRefRepository projectRepository;
	private final ScopeGuard scopeGuard;
	private final NotificationInboxService notificationInboxService;

	public ProjectIncidentService(ProjectIncidentRepository incidentRepository, ProjectRefRepository projectRepository,
			ScopeGuard scopeGuard, NotificationInboxService notificationInboxService) {
		this.incidentRepository = incidentRepository;
		this.projectRepository = projectRepository;
		this.scopeGuard = scopeGuard;
		this.notificationInboxService = notificationInboxService;
	}

	@Transactional(readOnly = true)
	public List<IncidentView> list(AuthenticatedUser actor, UUID projectId, String status, String severity,
			LocalDate from, LocalDate to) {
		requireProject(actor, projectId);
		String normalizedStatus = status == null || status.isBlank() ? null : normalizeStatus(status);
		String normalizedSeverity = severity == null || severity.isBlank() ? null : normalizeSeverity(severity);
		return incidentRepository.search(projectId, normalizedStatus, normalizedSeverity, from, to).stream()
				.map(this::toView).toList();
	}

	@Transactional(readOnly = true)
	public IncidentView get(AuthenticatedUser actor, UUID projectId, UUID incidentId) {
		requireProject(actor, projectId);
		return toView(requireIncident(projectId, incidentId));
	}

	@Transactional
	public IncidentView create(AuthenticatedUser actor, UUID projectId, CreateIncidentRequest request) {
		ProjectRef project = requireProject(actor, projectId);
		if (request == null || request.title() == null || request.title().isBlank()) {
			throw new ValidationException("title", "titre obligatoire");
		}
		ProjectIncident incident = new ProjectIncident(project, request.title().trim());
		applyCreate(incident, request, actor.userId());
		incidentRepository.save(incident);
		notifyCriticalIncident(incident);
		return toView(incident);
	}

	@Transactional
	public IncidentView update(AuthenticatedUser actor, UUID projectId, UUID incidentId, UpdateIncidentRequest request) {
		requireProject(actor, projectId);
		ProjectIncident incident = requireIncident(projectId, incidentId);
		if (request == null) {
			return toView(incident);
		}
		if (request.code() != null) {
			incident.setCode(trimToNull(request.code()));
		}
		if (request.title() != null) {
			if (request.title().isBlank()) {
				throw new ValidationException("title", "titre obligatoire");
			}
			incident.setTitle(request.title().trim());
		}
		if (request.description() != null) {
			incident.setDescription(trimToNull(request.description()));
		}
		if (request.category() != null) {
			incident.setCategory(trimToNull(request.category()));
		}
		if (request.severity() != null) {
			incident.setSeverity(normalizeSeverity(request.severity()));
		}
		if (request.status() != null) {
			String next = normalizeStatus(request.status());
			validateStatusTransition(incident.getStatus(), next);
			incident.setStatus(next);
		}
		if (request.impact() != null) {
			incident.setImpact(trimToNull(request.impact()));
		}
		if (request.incidentDate() != null) {
			incident.setIncidentDate(request.incidentDate());
		}
		if (request.detectedAt() != null) {
			incident.setDetectedAt(request.detectedAt());
		}
		if (request.dueDate() != null) {
			incident.setDueDate(request.dueDate());
		}
		if (request.ownerUserId() != null) {
			incident.setOwnerUserId(request.ownerUserId());
		}
		if (request.resolution() != null) {
			incident.setResolution(trimToNull(request.resolution()));
		}
		if (request.linkedRiskId() != null) {
			incident.setLinkedRiskId(request.linkedRiskId());
		}
		if (request.linkedActivityId() != null) {
			incident.setLinkedActivityId(request.linkedActivityId());
		}
		if (request.linkedCorrectiveActionId() != null) {
			incident.setLinkedCorrectiveActionId(request.linkedCorrectiveActionId());
		}
		syncResolvedAt(incident);
		incidentRepository.save(incident);
		notifyCriticalIncident(incident);
		return toView(incident);
	}

	@Transactional
	public void delete(AuthenticatedUser actor, UUID projectId, UUID incidentId) {
		requireProject(actor, projectId);
		ProjectIncident incident = requireIncident(projectId, incidentId);
		incidentRepository.delete(incident);
	}

	private void applyCreate(ProjectIncident incident, CreateIncidentRequest request, UUID actorId) {
		incident.setCode(trimToNull(request.code()));
		incident.setDescription(trimToNull(request.description()));
		incident.setCategory(trimToNull(request.category()));
		if (request.severity() != null && !request.severity().isBlank()) {
			incident.setSeverity(normalizeSeverity(request.severity()));
		}
		if (request.status() != null && !request.status().isBlank()) {
			String next = normalizeStatus(request.status());
			validateStatusTransition("OPEN", next); // initial
			incident.setStatus(next);
		}
		incident.setImpact(trimToNull(request.impact()));
		incident.setIncidentDate(request.incidentDate());
		incident.setDetectedAt(request.detectedAt());
		incident.setDueDate(request.dueDate());
		incident.setOwnerUserId(request.ownerUserId());
		incident.setReportedBy(actorId);
		incident.setResolution(trimToNull(request.resolution()));
		incident.setLinkedRiskId(request.linkedRiskId());
		incident.setLinkedActivityId(request.linkedActivityId());
		incident.setLinkedCorrectiveActionId(request.linkedCorrectiveActionId());
		syncResolvedAt(incident);
	}

	private void syncResolvedAt(ProjectIncident incident) {
		if ("RESOLVED".equals(incident.getStatus()) || "CLOSED".equals(incident.getStatus())) {
			if (incident.getResolvedAt() == null) {
				incident.setResolvedAt(Instant.now());
			}
			if ("CLOSED".equals(incident.getStatus()) && incident.getClosedAt() == null) {
				incident.setClosedAt(Instant.now());
			}
		}
		else {
			incident.setResolvedAt(null);
			incident.setClosedAt(null);
		}
	}

	private static void validateStatusTransition(String current, String next) {
		if (current == null || current.equals(next)) {
			return;
		}
		boolean allowed = switch (current) {
			case "OPEN" -> "IN_PROGRESS".equals(next) || "RESOLVED".equals(next) || "CLOSED".equals(next);
			case "IN_PROGRESS" -> "OPEN".equals(next) || "RESOLVED".equals(next) || "CLOSED".equals(next);
			case "RESOLVED" -> "IN_PROGRESS".equals(next) || "CLOSED".equals(next) || "OPEN".equals(next);
			case "CLOSED" -> "IN_PROGRESS".equals(next) || "OPEN".equals(next);
			default -> true;
		};
		if (!allowed) {
			throw new ValidationException("status", "transition de statut invalide: " + current + " -> " + next);
		}
	}

	private ProjectRef requireProject(AuthenticatedUser actor, UUID projectId) {
		if (projectId == null) {
			throw new NotFoundException(NOT_FOUND);
		}
		scopeGuard.requireProject(actor.userId(), projectId);
		return projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Projet introuvable"));
	}

	private ProjectIncident requireIncident(UUID projectId, UUID incidentId) {
		return incidentRepository.findByIdAndProjectId(incidentId, projectId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private IncidentView toView(ProjectIncident i) {
		return new IncidentView(i.getId(), i.getProject().getId(), i.getCode(), i.getTitle(), i.getDescription(),
				i.getCategory(), i.getSeverity(), i.getStatus(), i.getImpact(), i.getIncidentDate(), i.getDetectedAt(),
				i.getDueDate(), i.getReportedBy(), i.getOwnerUserId(), i.getResolvedAt(), i.getClosedAt(),
				i.getResolution(), i.getLinkedRiskId(), i.getLinkedActivityId(), i.getLinkedCorrectiveActionId(),
				i.getCreatedAt(), i.getUpdatedAt());
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private static String normalizeSeverity(String value) {
		String v = value.trim().toUpperCase(Locale.ROOT);
		return switch (v) {
			case "LOW", "MEDIUM", "HIGH", "CRITICAL" -> v;
			default -> throw new ValidationException("severity", "severity invalide (LOW, MEDIUM, HIGH, CRITICAL)");
		};
	}

	private static String normalizeStatus(String value) {
		String v = value.trim().toUpperCase(Locale.ROOT);
		return switch (v) {
			case "OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED" -> v;
			default -> throw new ValidationException("status", "status invalide (OPEN, IN_PROGRESS, RESOLVED, CLOSED)");
		};
	}

	private void notifyCriticalIncident(ProjectIncident incident) {
		if (incident == null || incident.getOwnerUserId() == null) {
			return;
		}
		if (!"CRITICAL".equals(incident.getSeverity()) && !"HIGH".equals(incident.getSeverity())) {
			return;
		}
		if ("CLOSED".equals(incident.getStatus()) || "RESOLVED".equals(incident.getStatus())) {
			return;
		}
		notificationInboxService.publishToUser(incident.getOwnerUserId(), "INCIDENT_CRITICAL",
				"Incident " + incident.getSeverity().toLowerCase() + " : " + incident.getTitle(),
				incident.getDescription(),
				"PROJECT_INCIDENT", incident.getId());
	}
}
