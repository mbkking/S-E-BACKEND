// Service applicatif M2 : cadres logiques, resultats, hypotheses, liens, validation et publication.
package com.ong.se.logframe.application;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.logframe.api.dto.*;
import com.ong.se.logframe.domain.*;
import com.ong.se.logframe.infrastructure.*;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;

@Service
public class LogframeService {
	private static final String NOT_FOUND = "Ressource introuvable.";
	private final LogframeRepository logframeRepository;
	private final LogframeResultRepository resultRepository;
	private final LogframeAssumptionRepository assumptionRepository;
	private final ProjectRefRepository projectRepository;
	private final ProjectActivityRepository activityRepository;
	private final UserRepository userRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;

	public LogframeService(LogframeRepository logframeRepository, LogframeResultRepository resultRepository,
			LogframeAssumptionRepository assumptionRepository, ProjectRefRepository projectRepository,
			ProjectActivityRepository activityRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService) {
		this.logframeRepository = logframeRepository;
		this.resultRepository = resultRepository;
		this.assumptionRepository = assumptionRepository;
		this.projectRepository = projectRepository;
		this.activityRepository = activityRepository;
		this.userRepository = userRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public List<LogframeListItem> listByProject(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return logframeRepository.findByProjectIdOrderByVersionNumberDesc(projectId).stream().map(this::toListItem).toList();
	}

	@Transactional
	public LogframeView create(AuthenticatedUser actor, UUID projectId, CreateLogframeRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		int nextVersion = logframeRepository.findTopByProjectIdOrderByVersionNumberDesc(projectId).map(l -> l.getVersionNumber() + 1).orElse(1);
		Logframe lf = new Logframe(project, nextVersion);
		lf.setTitle(trimToNull(request == null ? null : request.title()));
		lf.setDescription(trimToNull(request == null ? null : request.description()));
		lf.setCreatedBy(requireActor(actor));
		logframeRepository.save(lf);
		audit(actor, "LOGFRAME_CREATED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional(readOnly = true)
	public LogframeView get(AuthenticatedUser actor, UUID logframeId) {
		return toView(requireLogframe(actor, logframeId));
	}

	@Transactional
	public LogframeView update(AuthenticatedUser actor, UUID logframeId, UpdateLogframeRequest request, String ip, String userAgent) {
		Logframe lf = requireDraft(actor, logframeId);
		if (request != null) {
			if (request.title() != null) lf.setTitle(trimToNull(request.title()));
			if (request.description() != null) lf.setDescription(trimToNull(request.description()));
		}
		logframeRepository.save(lf);
		audit(actor, "LOGFRAME_UPDATED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional
	public LogframeView addResult(AuthenticatedUser actor, UUID logframeId, CreateResultRequest request, String ip, String userAgent) {
		Logframe lf = requireDraft(actor, logframeId);
		LogframeResultLevel level = parseLevel(request.level());
		LogframeResult r = new LogframeResult(lf, level, requireNonBlank(request.title(), "title"));
		r.setCode(trimToNull(request.code()));
		r.setDescription(trimToNull(request.description()));
		if (request.parentResultId() != null) r.setParentResult(requireResultInLogframe(request.parentResultId(), lf.getId()));
		if (request.activityIds() != null) for (UUID aid : request.activityIds()) r.getActivities().add(requireActivityInProject(aid, lf.getProject().getId()));
		if (request.indicatorIds() != null) r.getIndicatorIds().addAll(request.indicatorIds());
		resultRepository.save(r);
		audit(actor, "LOGFRAME_RESULT_ADDED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional
	public LogframeView updateResult(AuthenticatedUser actor, UUID resultId, UpdateResultRequest request, String ip, String userAgent) {
		LogframeResult r = resultRepository.findById(resultId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		if (request.level() != null && !request.level().isBlank()) r.setLevel(parseLevel(request.level()));
		if (request.code() != null) r.setCode(trimToNull(request.code()));
		if (request.title() != null) r.setTitle(requireNonBlank(request.title(), "title"));
		if (request.description() != null) r.setDescription(trimToNull(request.description()));
		if (request.parentResultId() != null) r.setParentResult(requireResultInLogframe(request.parentResultId(), lf.getId()));
		if (request.sortOrder() != null) r.setSortOrder(request.sortOrder());
		resultRepository.save(r);
		audit(actor, "LOGFRAME_RESULT_UPDATED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional
	public void deleteResult(AuthenticatedUser actor, UUID resultId, String ip, String userAgent) {
		LogframeResult r = resultRepository.findById(resultId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		// Le schéma déclare ON DELETE CASCADE sur les hypothèses ; la suppression JPA
		// doit refléter ce comportement pour ne pas laisser d'entité gérée référençant
		// un résultat supprimé.
		assumptionRepository.deleteAll(assumptionRepository.findByResultIdOrderByCreatedAtAsc(resultId));
		resultRepository.delete(r);
		resultRepository.flush();
		audit(actor, "LOGFRAME_RESULT_DELETED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public void linkActivities(AuthenticatedUser actor, UUID resultId, LinkActivitiesRequest request, String ip, String userAgent) {
		LogframeResult r = resultRepository.findById(resultId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		r.getActivities().clear();
		if (request != null && request.activityIds() != null) for (UUID aid : request.activityIds()) r.getActivities().add(requireActivityInProject(aid, lf.getProject().getId()));
		resultRepository.save(r);
		audit(actor, "LOGFRAME_RESULT_ACTIVITIES_LINKED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public void linkIndicators(AuthenticatedUser actor, UUID resultId, LinkIndicatorsRequest request, String ip, String userAgent) {
		LogframeResult r = resultRepository.findById(resultId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		r.getIndicatorIds().clear();
		if (request != null && request.indicatorIds() != null) r.getIndicatorIds().addAll(request.indicatorIds());
		resultRepository.save(r);
		audit(actor, "LOGFRAME_RESULT_INDICATORS_LINKED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public void linkRisks(AuthenticatedUser actor, UUID resultId, LinkRisksRequest request, String ip, String userAgent) {
		LogframeResult r = resultRepository.findById(resultId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		r.getRiskIds().clear();
		if (request != null && request.riskIds() != null) r.getRiskIds().addAll(request.riskIds());
		resultRepository.save(r);
		audit(actor, "LOGFRAME_RESULT_RISKS_LINKED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public AssumptionView addAssumption(AuthenticatedUser actor, UUID resultId, CreateAssumptionRequest request, String ip, String userAgent) {
		LogframeResult r = resultRepository.findById(resultId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		LogframeAssumption a = new LogframeAssumption(r, requireNonBlank(request.description(), "description"));
		a.setLikelihood(trimToNull(request.likelihood())); a.setImpactLevel(trimToNull(request.impact())); a.setMonitoringPlan(trimToNull(request.monitoringPlan()));
		assumptionRepository.save(a);
		audit(actor, "LOGFRAME_ASSUMPTION_ADDED", lf.getId(), ip, userAgent);
		return toAssumptionView(a);
	}

	@Transactional(readOnly = true)
	public List<AssumptionView> listAssumptions(AuthenticatedUser actor, UUID resultId) {
		LogframeResult r = resultRepository.findById(resultId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		requireLogframe(actor, r.getLogframe().getId());
		return assumptionRepository.findByResultIdOrderByCreatedAtAsc(resultId).stream().map(this::toAssumptionView).toList();
	}

	@Transactional
	public AssumptionView updateAssumption(AuthenticatedUser actor, UUID assumptionId, UpdateAssumptionRequest request, String ip, String userAgent) {
		LogframeAssumption a = assumptionRepository.findById(assumptionId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		requireDraft(actor, a.getResult().getLogframe().getId());
		if (request.description() != null) a.setDescription(requireNonBlank(request.description(), "description"));
		if (request.likelihood() != null) a.setLikelihood(trimToNull(request.likelihood()));
		if (request.impact() != null) a.setImpactLevel(trimToNull(request.impact()));
		if (request.monitoringPlan() != null) a.setMonitoringPlan(trimToNull(request.monitoringPlan()));
		assumptionRepository.save(a);
		audit(actor, "LOGFRAME_ASSUMPTION_UPDATED", a.getResult().getLogframe().getId(), ip, userAgent);
		return toAssumptionView(a);
	}

	@Transactional(readOnly = true)
	public Map<String, Object> diagram(AuthenticatedUser actor, UUID logframeId) {
		Logframe lf = requireLogframe(actor, logframeId);
		List<LogframeResult> results = resultRepository.findByLogframeIdOrderBySortOrderAscCreatedAtAsc(logframeId);
		List<Map<String, Object>> nodes = new ArrayList<>();
		for (LogframeResult r : results) {
			Map<String, Object> n = new LinkedHashMap<>();
			n.put("id", r.getId()); n.put("parentResultId", r.getParentResult() == null ? null : r.getParentResult().getId());
			n.put("level", r.getLevel().name()); n.put("code", r.getCode()); n.put("title", r.getTitle());
			n.put("indicatorIds", r.getIndicatorIds()); n.put("activityIds", r.getActivities().stream().map(ProjectActivity::getId).toList());
			nodes.add(n);
		}
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("logframeId", lf.getId()); out.put("versionNumber", lf.getVersionNumber()); out.put("status", lf.getStatus().name());
		out.put("results", nodes);
		return out;
	}

	@Transactional
	public LogframeView validate(AuthenticatedUser actor, UUID logframeId, String ip, String userAgent) {
		Logframe lf = requireDraft(actor, logframeId);
		List<LogframeResult> results = resultRepository.findByLogframeIdOrderBySortOrderAscCreatedAtAsc(logframeId);
		if (results.isEmpty()) throw new ValidationException("results", "au moins un résultat requis avant validation");
		boolean hasImpact = results.stream().anyMatch(r -> r.getLevel() == LogframeResultLevel.IMPACT);
		if (!hasImpact) throw new ValidationException("results", "un résultat IMPACT est requis");
		audit(actor, "LOGFRAME_VALIDATED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional
	public LogframeView publish(AuthenticatedUser actor, UUID logframeId, String ip, String userAgent) {
		Logframe lf = requireDraft(actor, logframeId);
		validate(actor, logframeId, ip, userAgent); // revalidate; will throw if invalid
		lf = requireLogframe(actor, logframeId);
		lf.setStatus(LogframeStatus.PUBLISHED);
		lf.setPublishedAt(Instant.now());
		lf.setPublishedBy(requireActor(actor));
		logframeRepository.save(lf);
		audit(actor, "LOGFRAME_PUBLISHED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional(readOnly = true)
	public List<LogframeListItem> versions(AuthenticatedUser actor, UUID logframeId) {
		Logframe lf = requireLogframe(actor, logframeId);
		return logframeRepository.findByProjectIdOrderByVersionNumberDesc(lf.getProject().getId()).stream().map(this::toListItem).toList();
	}

	private ProjectRef requireProject(AuthenticatedUser actor, UUID projectId) {
		scopeGuard.requireProject(actor.userId(), projectId);
		return projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}
	private Logframe requireLogframe(AuthenticatedUser actor, UUID logframeId) {
		Logframe lf = logframeRepository.findById(logframeId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		scopeGuard.requireProject(actor.userId(), lf.getProject().getId());
		return lf;
	}
	private Logframe requireDraft(AuthenticatedUser actor, UUID logframeId) {
		Logframe lf = requireLogframe(actor, logframeId);
		if (lf.getStatus() != LogframeStatus.DRAFT) throw new ConflictException("Cadre logique publié : modification non autorisée.");
		return lf;
	}
	private LogframeResult requireResultInLogframe(UUID resultId, UUID logframeId) {
		LogframeResult r = resultRepository.findById(resultId).orElseThrow(() -> new ValidationException("parentResultId", "résultat introuvable"));
		if (!r.getLogframe().getId().equals(logframeId)) throw new ValidationException("parentResultId", "résultat hors cadre logique");
		return r;
	}
	private ProjectActivity requireActivityInProject(UUID activityId, UUID projectId) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new ValidationException("activityIds", "activité introuvable"));
		if (!a.getProject().getId().equals(projectId)) throw new ValidationException("activityIds", "activité hors projet");
		return a;
	}
	private User requireActor(AuthenticatedUser actor) { return userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)); }
	private void audit(AuthenticatedUser actor, String action, UUID entityId, String ip, String userAgent) {
		auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null, "LOGFRAME", entityId.toString(), null, null, ip, userAgent);
	}
	private LogframeListItem toListItem(Logframe lf) { return new LogframeListItem(lf.getId(), lf.getProject().getId(), lf.getVersionNumber(), lf.getStatus().name(), lf.getTitle(), lf.getCreatedAt(), lf.getPublishedAt()); }
	private LogframeView toView(Logframe lf) {
		List<LogframeResult> results = resultRepository.findByLogframeIdOrderBySortOrderAscCreatedAtAsc(lf.getId());
		List<LogframeView.ResultView> rvs = results.stream().map(r -> new LogframeView.ResultView(r.getId(), r.getParentResult()==null?null:r.getParentResult().getId(), r.getLevel().name(), r.getCode(), r.getTitle(), r.getDescription(), r.getSortOrder(),
				r.getActivities().stream().map(ProjectActivity::getId).collect(Collectors.toSet()), r.getIndicatorIds(), r.getRiskIds())).toList();
		return new LogframeView(lf.getId(), lf.getProject().getId(), lf.getVersionNumber(), lf.getStatus().name(), lf.getTitle(), lf.getDescription(),
				lf.getCreatedBy()==null?null:lf.getCreatedBy().getId(), lf.getPublishedAt(), lf.getPublishedBy()==null?null:lf.getPublishedBy().getId(), lf.getCreatedAt(), lf.getUpdatedAt(), rvs);
	}
	private AssumptionView toAssumptionView(LogframeAssumption a) { return new AssumptionView(a.getId(), a.getResult().getId(), a.getDescription(), a.getLikelihood(), a.getImpactLevel(), a.getMonitoringPlan()); }
	private static LogframeResultLevel parseLevel(String value) {
		try { return LogframeResultLevel.valueOf(value.trim().toUpperCase(Locale.ROOT)); }
		catch (Exception e) { throw new ValidationException("level", "niveau invalide (IMPACT|EFFET|PRODUIT)"); }
	}
	private static String requireNonBlank(String v, String field) { if (v==null||v.isBlank()) throw new ValidationException(field,"ne peut pas être vide"); return v.trim(); }
	private static String trimToNull(String v) { return v==null||v.isBlank()?null:v.trim(); }
}
