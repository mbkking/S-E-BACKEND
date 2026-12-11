package com.ong.se.project.application;

import java.time.Instant;
import java.util.List;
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

@Service
public class ProjectIncidentService {

	private static final String NOT_FOUND = "Incident introuvable";

	private final ProjectIncidentRepository incidentRepository;
	private final ProjectRefRepository projectRepository;
	private final ScopeGuard scopeGuard;

	public ProjectIncidentService(ProjectIncidentRepository incidentRepository, ProjectRefRepository projectRepository,
			ScopeGuard scopeGuard) {
		this.incidentRepository = incidentRepository;
		this.projectRepository = projectRepository;
		this.scopeGuard = scopeGuard;
	}

	@Transactional(readOnly = true)
	public List<IncidentView> list(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return incidentRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream().map(this::toView).toList();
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
		if (request.severity() != null) {
			incident.setSeverity(normalizeSeverity(request.severity()));
		}
		if (request.status() != null) {
			incident.setStatus(normalizeStatus(request.status()));
		}
		if (request.incidentDate() != null) {
			incident.setIncidentDate(request.incidentDate());
		}
		if (request.resolution() != null) {
			incident.setResolution(trimToNull(request.resolution()));
		}
		syncResolvedAt(incident);
		incidentRepository.save(incident);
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
		if (request.severity() != null && !request.severity().isBlank()) {
			incident.setSeverity(normalizeSeverity(request.severity()));
		}
		if (request.status() != null && !request.status().isBlank()) {
			incident.setStatus(normalizeStatus(request.status()));
		}
		incident.setIncidentDate(request.incidentDate());
		incident.setReportedBy(actorId);
		incident.setResolution(trimToNull(request.resolution()));
		syncResolvedAt(incident);
	}

	private void syncResolvedAt(ProjectIncident incident) {
		if ("RESOLVED".equals(incident.getStatus()) || "CLOSED".equals(incident.getStatus())) {
			if (incident.getResolvedAt() == null) {
				incident.setResolvedAt(Instant.now());
			}
		}
		else {
			incident.setResolvedAt(null);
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
				i.getSeverity(), i.getStatus(), i.getIncidentDate(), i.getReportedBy(), i.getResolvedAt(),
				i.getResolution(), i.getCreatedAt(), i.getUpdatedAt());
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private static String normalizeSeverity(String value) {
		String v = value.trim().toUpperCase();
		return switch (v) {
			case "LOW", "MEDIUM", "HIGH", "CRITICAL" -> v;
			default -> throw new ValidationException("severity", "severity invalide (LOW, MEDIUM, HIGH, CRITICAL)");
		};
	}

	private static String normalizeStatus(String value) {
		String v = value.trim().toUpperCase();
		return switch (v) {
			case "OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED" -> v;
			default -> throw new ValidationException("status", "status invalide (OPEN, IN_PROGRESS, RESOLVED, CLOSED)");
		};
	}
}
