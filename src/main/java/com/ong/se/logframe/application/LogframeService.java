// Service applicatif M2 : cadres logiques, theorie du changement, resultats,
// hypotheses, liens, workflow soumission/validation/publication et historique.
package com.ong.se.logframe.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
import com.ong.se.logframe.api.dto.AssumptionView;
import com.ong.se.logframe.api.dto.CreateAssumptionRequest;
import com.ong.se.logframe.api.dto.CreateLogframeRequest;
import com.ong.se.logframe.api.dto.CreateResultRequest;
import com.ong.se.logframe.api.dto.LinkActivitiesRequest;
import com.ong.se.logframe.api.dto.LinkIndicatorsRequest;
import com.ong.se.logframe.api.dto.LinkObjectivesRequest;
import com.ong.se.logframe.api.dto.LinkRisksRequest;
import com.ong.se.logframe.api.dto.LogframeHistoryView;
import com.ong.se.logframe.api.dto.LogframeListItem;
import com.ong.se.logframe.api.dto.LogframeView;
import com.ong.se.logframe.api.dto.ReturnLogframeRequest;
import com.ong.se.logframe.api.dto.TheoryOfChangeView;
import com.ong.se.logframe.api.dto.UpdateAssumptionRequest;
import com.ong.se.logframe.api.dto.UpdateLogframeRequest;
import com.ong.se.logframe.api.dto.UpdateResultRequest;
import com.ong.se.logframe.api.dto.CausalLinkView;
import com.ong.se.logframe.api.dto.CreateCausalLinkRequest;
import com.ong.se.logframe.domain.Logframe;
import com.ong.se.logframe.domain.LogframeAssumption;
import com.ong.se.logframe.domain.LogframeAssumptionType;
import com.ong.se.logframe.domain.LogframeHistory;
import com.ong.se.logframe.domain.LogframeResult;
import com.ong.se.logframe.domain.LogframeResultLevel;
import com.ong.se.logframe.domain.LogframeResultStatus;
import com.ong.se.logframe.domain.LogframeStatus;
import com.ong.se.logframe.infrastructure.LogframeAssumptionRepository;
import com.ong.se.logframe.infrastructure.LogframeHistoryRepository;
import com.ong.se.logframe.infrastructure.LogframeRepository;
import com.ong.se.logframe.infrastructure.LogframeResultRepository;
import com.ong.se.logframe.domain.LogframeCausalLink;
import com.ong.se.logframe.infrastructure.LogframeCausalLinkRepository;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectObjective;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectObjectiveRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;

@Service
public class LogframeService {

	private static final String NOT_FOUND = "Ressource introuvable.";
	private static final Set<LogframeStatus> OPEN_STATUSES =
			Set.of(LogframeStatus.DRAFT, LogframeStatus.SUBMITTED, LogframeStatus.VALIDATED);

	private final LogframeRepository logframeRepository;
	private final LogframeResultRepository resultRepository;
	private final LogframeAssumptionRepository assumptionRepository;
	private final LogframeHistoryRepository historyRepository;
	private final LogframeCausalLinkRepository causalLinkRepository;
	private final ProjectRefRepository projectRepository;
	private final ProjectActivityRepository activityRepository;
	private final ProjectObjectiveRepository objectiveRepository;
	private final UserRepository userRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;

	private com.ong.se.project.application.ProjectPeriod period;

	/** Cohérence des dates avec la période du projet. */
	@org.springframework.beans.factory.annotation.Autowired
	void setPeriod(com.ong.se.project.application.ProjectPeriod period) {
		this.period = period;
	}

	public LogframeService(LogframeRepository logframeRepository, LogframeResultRepository resultRepository,
			LogframeAssumptionRepository assumptionRepository, LogframeHistoryRepository historyRepository,
			LogframeCausalLinkRepository causalLinkRepository,
			ProjectRefRepository projectRepository, ProjectActivityRepository activityRepository,
			ProjectObjectiveRepository objectiveRepository, UserRepository userRepository, ScopeGuard scopeGuard,
			AuditService auditService) {
		this.logframeRepository = logframeRepository;
		this.resultRepository = resultRepository;
		this.assumptionRepository = assumptionRepository;
		this.historyRepository = historyRepository;
		this.causalLinkRepository = causalLinkRepository;
		this.projectRepository = projectRepository;
		this.activityRepository = activityRepository;
		this.objectiveRepository = objectiveRepository;
		this.userRepository = userRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
	}

	// -------------------------------------------------------------------------
	// Cadres logiques
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public List<LogframeListItem> listByProject(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return logframeRepository.findByProjectIdOrderByVersionNumberDesc(projectId).stream()
				.map(this::toListItem).toList();
	}

	@Transactional
	public LogframeView create(AuthenticatedUser actor, UUID projectId, CreateLogframeRequest request,
			String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireNoOpenVersion(projectId);
		int nextVersion = logframeRepository.findTopByProjectIdOrderByVersionNumberDesc(projectId)
				.map(l -> l.getVersionNumber() + 1).orElse(1);
		Logframe lf = new Logframe(project, nextVersion);
		if (request != null) {
			lf.setTitle(trimToNull(request.title()));
			lf.setDescription(trimToNull(request.description()));
			lf.setProblemStatement(trimToNull(request.problemStatement()));
			lf.setCauses(trimToNull(request.causes()));
			lf.setExpectedChanges(trimToNull(request.expectedChanges()));
			lf.setResultChain(trimToNull(request.resultChain()));
			lf.setExternalConditions(trimToNull(request.externalConditions()));
		}
		User actorUser = requireActor(actor);
		lf.setCreatedBy(actorUser);
		logframeRepository.save(lf);
		recordHistory(lf, null, "LOGFRAME_CREATED", null, LogframeStatus.DRAFT.name(), actorUser, null);
		audit(actor, "LOGFRAME_CREATED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional(readOnly = true)
	public LogframeView get(AuthenticatedUser actor, UUID logframeId) {
		return toView(requireLogframe(actor, logframeId));
	}

	@Transactional
	public LogframeView update(AuthenticatedUser actor, UUID logframeId, UpdateLogframeRequest request,
			String ip, String userAgent) {
		Logframe lf = requireDraft(actor, logframeId);
		if (request != null) {
			if (request.title() != null) lf.setTitle(trimToNull(request.title()));
			if (request.description() != null) lf.setDescription(trimToNull(request.description()));
			if (request.problemStatement() != null) lf.setProblemStatement(trimToNull(request.problemStatement()));
			if (request.causes() != null) lf.setCauses(trimToNull(request.causes()));
			if (request.expectedChanges() != null) lf.setExpectedChanges(trimToNull(request.expectedChanges()));
			if (request.resultChain() != null) lf.setResultChain(trimToNull(request.resultChain()));
			if (request.externalConditions() != null) lf.setExternalConditions(trimToNull(request.externalConditions()));
		}
		logframeRepository.save(lf);
		recordHistory(lf, null, "LOGFRAME_UPDATED", lf.getStatus().name(), lf.getStatus().name(),
				requireActor(actor), null);
		audit(actor, "LOGFRAME_UPDATED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	// -------------------------------------------------------------------------
	// Resultats
	// -------------------------------------------------------------------------

	@Transactional
	public LogframeView addResult(AuthenticatedUser actor, UUID logframeId, CreateResultRequest request,
			String ip, String userAgent) {
		Logframe lf = requireDraft(actor, logframeId);
		LogframeResultLevel level = parseLevel(request.level());
		String title = requireNonBlank(request.title(), "title");
		LogframeResult parent = request.parentResultId() == null ? null
				: requireResultInLogframe(request.parentResultId(), lf.getId());
		validateHierarchy(lf, null, level, parent);

		String code = trimToNull(request.code());
		validateCodeUnique(lf.getId(), code, null);

		LogframeResult r = new LogframeResult(lf, level, title);
		r.setCode(code);
		r.setDescription(trimToNull(request.description()));
		r.setParentResult(parent);
		r.setSortOrder(request.sortOrder() == null ? nextSortOrder(lf.getId()) : request.sortOrder());
		r.setStatus(request.status() == null ? LogframeResultStatus.PLANIFIE : parseResultStatus(request.status()));
		if (request.managerId() != null) {
			r.setManager(requireUserInOrganization(request.managerId(),
					lf.getProject().getOrganization().getId(), "managerId"));
		}
		r.setStartDate(request.startDate());
		r.setEndDate(request.endDate());
		validateDates(r.getStartDate(), r.getEndDate());
		period.requireRange(lf.getProject().getId(), r.getStartDate(), r.getEndDate(), "startDate",
				"Le résultat « " + r.getTitle() + " »");
		r.setVerificationSources(trimToNull(request.verificationSources()));
		applyResultLinks(r, request.activityIds(), request.indicatorIds(), request.riskIds(), request.objectiveIds());

		resultRepository.save(r);
		recordHistory(lf, r.getId(), "LOGFRAME_RESULT_ADDED", null, r.getStatus().name(),
				requireActor(actor), r.getLevel().name() + " " + r.getTitle());
		audit(actor, "LOGFRAME_RESULT_ADDED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional(readOnly = true)
	public LogframeView.ResultView getResult(AuthenticatedUser actor, UUID resultId) {
		return toResultView(requireResult(actor, resultId));
	}

	@Transactional
	public LogframeView updateResult(AuthenticatedUser actor, UUID resultId, UpdateResultRequest request,
			String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());

		LogframeResultLevel newLevel = request.level() == null || request.level().isBlank()
				? r.getLevel() : parseLevel(request.level());
		LogframeResult parent = request.parentResultId() != null
				? requireResultInLogframe(request.parentResultId(), lf.getId())
				: (newLevel == LogframeResultLevel.IMPACT ? null : r.getParentResult());
		validateHierarchy(lf, r.getId(), newLevel, parent);
		validateChildren(r, newLevel);

		String code = request.code() != null ? trimToNull(request.code()) : r.getCode();
		validateCodeUnique(lf.getId(), code, r.getId());

		// Toutes les validations sont realisees avant toute mutation de l'entite
		// geree : une ValidationException ne doit jamais laisser un resultat
		// partiellement modifie dans le contexte de persistance (sinon le flush
		// ulterieur viole les contraintes SQL et produit un 500).
		String title = request.title() != null ? requireNonBlank(request.title(), "title") : r.getTitle();
		LocalDate startDate = request.startDate() != null ? request.startDate() : r.getStartDate();
		LocalDate endDate = request.endDate() != null ? request.endDate() : r.getEndDate();
		validateDates(startDate, endDate);
		period.requireRange(r.getLogframe().getProject().getId(), startDate, endDate, "startDate",
				"Le résultat « " + title + " »");
		LogframeResultStatus status = request.status() != null && !request.status().isBlank()
				? parseResultStatus(request.status()) : r.getStatus();
		User manager = request.managerId() != null
				? requireUserInOrganization(request.managerId(),
						lf.getProject().getOrganization().getId(), "managerId")
				: r.getManager();

		r.setLevel(newLevel);
		r.setParentResult(parent);
		if (request.code() != null) r.setCode(code);
		r.setTitle(title);
		if (request.description() != null) r.setDescription(trimToNull(request.description()));
		if (request.sortOrder() != null) r.setSortOrder(request.sortOrder());
		r.setManager(manager);
		r.setStartDate(startDate);
		r.setEndDate(endDate);
		r.setStatus(status);
		if (request.verificationSources() != null) r.setVerificationSources(trimToNull(request.verificationSources()));

		resultRepository.save(r);
		recordHistory(lf, r.getId(), "LOGFRAME_RESULT_UPDATED", null, r.getStatus().name(),
				requireActor(actor), r.getCode() + " " + r.getTitle());
		audit(actor, "LOGFRAME_RESULT_UPDATED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional
	public void deleteResult(AuthenticatedUser actor, UUID resultId, String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		if (!resultRepository.findByParentResultIdOrderBySortOrderAscCreatedAtAsc(resultId).isEmpty()) {
			throw new ConflictException("Supprimez d'abord les résultats enfants de ce résultat.");
		}
		User actorUser = requireActor(actor);
		String label = (r.getCode() == null ? "" : r.getCode() + " ") + r.getTitle();
		// Le schema declare ON DELETE CASCADE sur les hypotheses ; la suppression JPA
		// doit refleter ce comportement pour ne pas laisser d'entite geree referencee.
		assumptionRepository.deleteAll(assumptionRepository.findByResultIdOrderByCreatedAtAsc(resultId));
		resultRepository.delete(r);
		resultRepository.flush();
		// L'evenement survit au resultat : result_id est volontairement nul
		// (la FK logframe_history.result_id est ON DELETE SET NULL).
		recordHistory(lf, null, "LOGFRAME_RESULT_DELETED", null, null, actorUser, label);
		audit(actor, "LOGFRAME_RESULT_DELETED", lf.getId(), ip, userAgent);
	}

	// -------------------------------------------------------------------------
	// Liens resultats : activites, indicateurs, risques, objectifs
	// -------------------------------------------------------------------------

	@Transactional
	public void linkActivities(AuthenticatedUser actor, UUID resultId, LinkActivitiesRequest request,
			String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		r.getActivities().clear();
		if (request != null && request.activityIds() != null) {
			for (UUID activityId : request.activityIds()) {
				r.getActivities().add(requireActivityInProject(activityId, lf.getProject().getId()));
			}
		}
		resultRepository.save(r);
		recordHistory(lf, r.getId(), "LOGFRAME_RESULT_ACTIVITIES_LINKED", null, null,
				requireActor(actor), request == null || request.activityIds() == null ? null
						: request.activityIds().toString());
		audit(actor, "LOGFRAME_RESULT_ACTIVITIES_LINKED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public void unlinkActivity(AuthenticatedUser actor, UUID resultId, UUID activityId, String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		boolean removed = r.getActivities().removeIf(a -> a.getId().equals(activityId));
		if (!removed) throw new NotFoundException(NOT_FOUND);
		resultRepository.save(r);
		recordHistory(lf, r.getId(), "LOGFRAME_RESULT_ACTIVITY_UNLINKED", null, null,
				requireActor(actor), activityId.toString());
		audit(actor, "LOGFRAME_RESULT_ACTIVITY_UNLINKED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public void linkIndicators(AuthenticatedUser actor, UUID resultId, LinkIndicatorsRequest request,
			String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		r.getIndicatorIds().clear();
		if (request != null && request.indicatorIds() != null) r.getIndicatorIds().addAll(request.indicatorIds());
		resultRepository.save(r);
		recordHistory(lf, r.getId(), "LOGFRAME_RESULT_INDICATORS_LINKED", null, null,
				requireActor(actor), request == null || request.indicatorIds() == null ? null
						: request.indicatorIds().toString());
		audit(actor, "LOGFRAME_RESULT_INDICATORS_LINKED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public void unlinkIndicator(AuthenticatedUser actor, UUID resultId, UUID indicatorId, String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		if (!r.getIndicatorIds().remove(indicatorId)) throw new NotFoundException(NOT_FOUND);
		resultRepository.save(r);
		recordHistory(lf, r.getId(), "LOGFRAME_RESULT_INDICATOR_UNLINKED", null, null,
				requireActor(actor), indicatorId.toString());
		audit(actor, "LOGFRAME_RESULT_INDICATOR_UNLINKED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public void linkRisks(AuthenticatedUser actor, UUID resultId, LinkRisksRequest request,
			String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		r.getRiskIds().clear();
		if (request != null && request.riskIds() != null) r.getRiskIds().addAll(request.riskIds());
		resultRepository.save(r);
		recordHistory(lf, r.getId(), "LOGFRAME_RESULT_RISKS_LINKED", null, null,
				requireActor(actor), request == null || request.riskIds() == null ? null
						: request.riskIds().toString());
		audit(actor, "LOGFRAME_RESULT_RISKS_LINKED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public void unlinkRisk(AuthenticatedUser actor, UUID resultId, UUID riskId, String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		if (!r.getRiskIds().remove(riskId)) throw new NotFoundException(NOT_FOUND);
		resultRepository.save(r);
		recordHistory(lf, r.getId(), "LOGFRAME_RESULT_RISK_UNLINKED", null, null,
				requireActor(actor), riskId.toString());
		audit(actor, "LOGFRAME_RESULT_RISK_UNLINKED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public void linkObjectives(AuthenticatedUser actor, UUID resultId, LinkObjectivesRequest request,
			String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		r.getObjectives().clear();
		if (request != null && request.objectiveIds() != null) {
			for (UUID objectiveId : request.objectiveIds()) {
				r.getObjectives().add(requireObjectiveInProject(objectiveId, lf.getProject().getId()));
			}
		}
		resultRepository.save(r);
		recordHistory(lf, r.getId(), "LOGFRAME_RESULT_OBJECTIVES_LINKED", null, null,
				requireActor(actor), request == null || request.objectiveIds() == null ? null
						: request.objectiveIds().toString());
		audit(actor, "LOGFRAME_RESULT_OBJECTIVES_LINKED", lf.getId(), ip, userAgent);
	}

	@Transactional
	public void unlinkObjective(AuthenticatedUser actor, UUID resultId, UUID objectiveId, String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		boolean removed = r.getObjectives().removeIf(o -> o.getId().equals(objectiveId));
		if (!removed) throw new NotFoundException(NOT_FOUND);
		resultRepository.save(r);
		recordHistory(lf, r.getId(), "LOGFRAME_RESULT_OBJECTIVE_UNLINKED", null, null,
				requireActor(actor), objectiveId.toString());
		audit(actor, "LOGFRAME_RESULT_OBJECTIVE_UNLINKED", lf.getId(), ip, userAgent);
	}

	// -------------------------------------------------------------------------
	// Hypotheses et conditions externes
	// -------------------------------------------------------------------------

	@Transactional
	public AssumptionView addAssumption(AuthenticatedUser actor, UUID resultId, CreateAssumptionRequest request,
			String ip, String userAgent) {
		LogframeResult r = requireResult(actor, resultId);
		Logframe lf = requireDraft(actor, r.getLogframe().getId());
		String description = requireNonBlank(request.description(), "description");
		validateAssumptionUnique(resultId, description, null);
		LogframeAssumption a = new LogframeAssumption(r, description);
		a.setAssumptionType(request.assumptionType() == null ? LogframeAssumptionType.HYPOTHESIS
				: parseAssumptionType(request.assumptionType()));
		a.setLikelihood(trimToNull(request.likelihood()));
		a.setImpactLevel(trimToNull(request.impact()));
		a.setMonitoringPlan(trimToNull(request.monitoringPlan()));
		assumptionRepository.save(a);
		recordHistory(lf, r.getId(), "LOGFRAME_ASSUMPTION_ADDED", null, null,
				requireActor(actor), description);
		audit(actor, "LOGFRAME_ASSUMPTION_ADDED", lf.getId(), ip, userAgent);
		return toAssumptionView(a);
	}

	@Transactional(readOnly = true)
	public List<AssumptionView> listAssumptions(AuthenticatedUser actor, UUID resultId) {
		LogframeResult r = requireResult(actor, resultId);
		return assumptionRepository.findByResultIdOrderByCreatedAtAsc(r.getId()).stream()
				.map(this::toAssumptionView).toList();
	}

	@Transactional
	public AssumptionView updateAssumption(AuthenticatedUser actor, UUID assumptionId, UpdateAssumptionRequest request,
			String ip, String userAgent) {
		LogframeAssumption a = assumptionRepository.findById(assumptionId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Logframe lf = requireDraft(actor, a.getResult().getLogframe().getId());
		if (request.description() != null) {
			String description = requireNonBlank(request.description(), "description");
			validateAssumptionUnique(a.getResult().getId(), description, a.getId());
			a.setDescription(description);
		}
		if (request.assumptionType() != null) a.setAssumptionType(parseAssumptionType(request.assumptionType()));
		if (request.likelihood() != null) a.setLikelihood(trimToNull(request.likelihood()));
		if (request.impact() != null) a.setImpactLevel(trimToNull(request.impact()));
		if (request.monitoringPlan() != null) a.setMonitoringPlan(trimToNull(request.monitoringPlan()));
		assumptionRepository.save(a);
		recordHistory(lf, a.getResult().getId(), "LOGFRAME_ASSUMPTION_UPDATED", null, null,
				requireActor(actor), a.getDescription());
		audit(actor, "LOGFRAME_ASSUMPTION_UPDATED", lf.getId(), ip, userAgent);
		return toAssumptionView(a);
	}

	@Transactional
	public void deleteAssumption(AuthenticatedUser actor, UUID assumptionId, String ip, String userAgent) {
		LogframeAssumption a = assumptionRepository.findById(assumptionId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		deleteAssumptionEntity(actor, a, ip, userAgent);
	}

	/**
	 * Suppression via l'URL imbriquee : l'hypothese doit appartenir au resultat
	 * indique, sinon 404 (aucune suppression croisee entre resultats).
	 */
	@Transactional
	public void deleteAssumptionForResult(AuthenticatedUser actor, UUID resultId, UUID assumptionId,
			String ip, String userAgent) {
		LogframeAssumption a = assumptionRepository.findByIdAndResultId(assumptionId, resultId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		deleteAssumptionEntity(actor, a, ip, userAgent);
	}

	private void deleteAssumptionEntity(AuthenticatedUser actor, LogframeAssumption a, String ip, String userAgent) {
		Logframe lf = requireDraft(actor, a.getResult().getLogframe().getId());
		UUID resultId = a.getResult().getId();
		String description = a.getDescription();
		assumptionRepository.delete(a);
		recordHistory(lf, resultId, "LOGFRAME_ASSUMPTION_DELETED", null, null,
				requireActor(actor), description);
		audit(actor, "LOGFRAME_ASSUMPTION_DELETED", lf.getId(), ip, userAgent);
	}

	// -------------------------------------------------------------------------
	// Workflow : soumission, validation, retour/rejet, publication
	// -------------------------------------------------------------------------

	@Transactional
	public LogframeView submit(AuthenticatedUser actor, UUID logframeId, String ip, String userAgent) {
		Logframe lf = requireLogframe(actor, logframeId);
		if (lf.getStatus() != LogframeStatus.DRAFT) {
			throw new ConflictException("Seul un cadre logique brouillon peut être soumis.");
		}
		requireSubmissionReady(lf);
		User actorUser = requireActor(actor);
		String from = lf.getStatus().name();
		lf.setStatus(LogframeStatus.SUBMITTED);
		lf.setSubmittedAt(Instant.now());
		lf.setSubmittedBy(actorUser);
		logframeRepository.save(lf);
		recordHistory(lf, null, "LOGFRAME_SUBMITTED", from, lf.getStatus().name(), actorUser, null);
		audit(actor, "LOGFRAME_SUBMITTED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional
	public LogframeView validate(AuthenticatedUser actor, UUID logframeId, String ip, String userAgent) {
		Logframe lf = requireLogframe(actor, logframeId);
		if (lf.getStatus() != LogframeStatus.SUBMITTED) {
			throw new ConflictException("Seul un cadre logique soumis peut être validé.");
		}
		User actorUser = requireActor(actor);
		if (lf.getSubmittedBy() != null && lf.getSubmittedBy().getId().equals(actorUser.getId())) {
			throw new ConflictException("Séparation des tâches : le soumissionnaire ne peut pas valider son propre cadre logique.");
		}
		String from = lf.getStatus().name();
		lf.setStatus(LogframeStatus.VALIDATED);
		lf.setValidatedAt(Instant.now());
		lf.setValidatedBy(actorUser);
		logframeRepository.save(lf);
		recordHistory(lf, null, "LOGFRAME_VALIDATED", from, lf.getStatus().name(), actorUser, null);
		audit(actor, "LOGFRAME_VALIDATED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional
	public LogframeView returnForCorrection(AuthenticatedUser actor, UUID logframeId, ReturnLogframeRequest request,
			String ip, String userAgent) {
		return rejectOrReturn(actor, logframeId, request, "LOGFRAME_RETURNED", ip, userAgent);
	}

	@Transactional
	public LogframeView reject(AuthenticatedUser actor, UUID logframeId, ReturnLogframeRequest request,
			String ip, String userAgent) {
		return rejectOrReturn(actor, logframeId, request, "LOGFRAME_REJECTED", ip, userAgent);
	}

	private LogframeView rejectOrReturn(AuthenticatedUser actor, UUID logframeId, ReturnLogframeRequest request,
			String action, String ip, String userAgent) {
		Logframe lf = requireLogframe(actor, logframeId);
		if (lf.getStatus() != LogframeStatus.SUBMITTED) {
			throw new ConflictException("Seul un cadre logique soumis peut être retourné ou rejeté.");
		}
		String reason = requireNonBlank(request == null ? null : request.reason(), "reason");
		User actorUser = requireActor(actor);
		String from = lf.getStatus().name();
		lf.setStatus(LogframeStatus.DRAFT);
		lf.setSubmittedAt(null);
		lf.setSubmittedBy(null);
		lf.setValidatedAt(null);
		lf.setValidatedBy(null);
		logframeRepository.save(lf);
		recordHistory(lf, null, action, from, lf.getStatus().name(), actorUser, reason);
		audit(actor, action, lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional
	public LogframeView publish(AuthenticatedUser actor, UUID logframeId, String ip, String userAgent) {
		Logframe lf = requireLogframe(actor, logframeId);
		if (lf.getStatus() != LogframeStatus.VALIDATED) {
			throw new ConflictException("Seul un cadre logique validé peut être publié.");
		}
		// Controle final : une evolution de donnees entre validation et publication
		// ne doit pas permettre de publier un cadre incoherent.
		requireSubmissionReady(lf);
		User actorUser = requireActor(actor);
		String from = lf.getStatus().name();
		lf.setStatus(LogframeStatus.PUBLISHED);
		lf.setPublishedAt(Instant.now());
		lf.setPublishedBy(actorUser);
		logframeRepository.save(lf);
		recordHistory(lf, null, "LOGFRAME_PUBLISHED", from, lf.getStatus().name(), actorUser, null);
		audit(actor, "LOGFRAME_PUBLISHED", lf.getId(), ip, userAgent);
		return toView(lf);
	}

	@Transactional
	public LogframeView createNewVersion(AuthenticatedUser actor, UUID logframeId, String ip, String userAgent) {
		Logframe source = requireLogframe(actor, logframeId);
		if (source.getStatus() != LogframeStatus.PUBLISHED) {
			throw new ConflictException("Seule une version publiée peut être dupliquée en nouvelle version.");
		}
		requireNoOpenVersion(source.getProject().getId());
		int nextVersion = logframeRepository.findTopByProjectIdOrderByVersionNumberDesc(source.getProject().getId())
				.map(l -> l.getVersionNumber() + 1).orElse(1);
		User actorUser = requireActor(actor);

		Logframe copy = new Logframe(source.getProject(), nextVersion);
		copy.setTitle(source.getTitle());
		copy.setDescription(source.getDescription());
		copy.setProblemStatement(source.getProblemStatement());
		copy.setCauses(source.getCauses());
		copy.setExpectedChanges(source.getExpectedChanges());
		copy.setResultChain(source.getResultChain());
		copy.setExternalConditions(source.getExternalConditions());
		copy.setSourceLogframe(source);
		copy.setCreatedBy(actorUser);
		logframeRepository.save(copy);

		List<LogframeResult> sourceResults = resultRepository
				.findByLogframeIdOrderBySortOrderAscCreatedAtAsc(source.getId());
		Map<UUID, LogframeResult> copies = new HashMap<>();
		for (LogframeResult sourceResult : sourceResults) {
			LogframeResult target = new LogframeResult(copy, sourceResult.getLevel(), sourceResult.getTitle());
			target.setCode(sourceResult.getCode());
			target.setDescription(sourceResult.getDescription());
			target.setSortOrder(sourceResult.getSortOrder());
			target.setManager(sourceResult.getManager());
			target.setStartDate(sourceResult.getStartDate());
			target.setEndDate(sourceResult.getEndDate());
			target.setStatus(sourceResult.getStatus());
			target.setVerificationSources(sourceResult.getVerificationSources());
			target.getActivities().addAll(sourceResult.getActivities());
			target.getObjectives().addAll(sourceResult.getObjectives());
			target.getIndicatorIds().addAll(sourceResult.getIndicatorIds());
			target.getRiskIds().addAll(sourceResult.getRiskIds());
			resultRepository.save(target);
			copies.put(sourceResult.getId(), target);
		}
		for (LogframeResult sourceResult : sourceResults) {
			if (sourceResult.getParentResult() != null) {
				LogframeResult target = copies.get(sourceResult.getId());
				target.setParentResult(copies.get(sourceResult.getParentResult().getId()));
				resultRepository.save(target);
			}
		}
		for (LogframeResult sourceResult : sourceResults) {
			for (LogframeAssumption assumption : assumptionRepository
					.findByResultIdOrderByCreatedAtAsc(sourceResult.getId())) {
				LogframeAssumption target = new LogframeAssumption(copies.get(sourceResult.getId()),
						assumption.getDescription());
				target.setAssumptionType(assumption.getAssumptionType());
				target.setLikelihood(assumption.getLikelihood());
				target.setImpactLevel(assumption.getImpactLevel());
				target.setMonitoringPlan(assumption.getMonitoringPlan());
				assumptionRepository.save(target);
			}
		}
		recordHistory(copy, null, "LOGFRAME_VERSION_CREATED", null, LogframeStatus.DRAFT.name(), actorUser,
				"Copie de la version " + source.getVersionNumber());
		audit(actor, "LOGFRAME_VERSION_CREATED", copy.getId(), ip, userAgent);
		return toView(copy);
	}

	@Transactional(readOnly = true)
	public List<LogframeListItem> versions(AuthenticatedUser actor, UUID logframeId) {
		Logframe lf = requireLogframe(actor, logframeId);
		return logframeRepository.findByProjectIdOrderByVersionNumberDesc(lf.getProject().getId()).stream()
				.map(this::toListItem).toList();
	}

	@Transactional(readOnly = true)
	public List<LogframeHistoryView> history(AuthenticatedUser actor, UUID logframeId) {
		requireLogframe(actor, logframeId);
		return historyRepository.findByLogframeIdOrderByOccurredAtDesc(logframeId).stream()
				.map(this::toHistoryView).toList();
	}

	// -------------------------------------------------------------------------
	// Theorie du changement et visualisation
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public TheoryOfChangeView theoryOfChange(AuthenticatedUser actor, UUID logframeId) {
		Logframe lf = requireLogframe(actor, logframeId);
		LogframeView view = toView(lf);
		List<AssumptionView> assumptions = view.results().stream()
				.flatMap(r -> r.assumptions().stream()).toList();
		List<TheoryOfChangeView.ChangeLink> changes = view.results().stream()
				.map(r -> new TheoryOfChangeView.ChangeLink(r.id(), r.level(), r.code(), r.title(),
						r.parentResultId()))
				.toList();
		List<TheoryOfChangeView.InterventionLink> interventions = view.results().stream()
				.flatMap(r -> r.activityIds().stream()
						.map(activityId -> new TheoryOfChangeView.InterventionLink(r.id(), activityId)))
				.toList();
		List<CausalLinkView> causalLinks = causalLinkRepository.findByLogframeIdOrderByCreatedAtAsc(logframeId)
				.stream().map(this::toCausalLinkView).toList();
		return new TheoryOfChangeView(lf.getId(), lf.getProject().getId(), lf.getVersionNumber(),
				lf.getStatus().name(), lf.getProblemStatement(), lf.getCauses(), lf.getExpectedChanges(),
				lf.getResultChain(), lf.getExternalConditions(), view.results(), assumptions, changes,
				interventions, causalLinks);
	}

	@Transactional(readOnly = true)
	public Map<String, Object> diagram(AuthenticatedUser actor, UUID logframeId) {
		Logframe lf = requireLogframe(actor, logframeId);
		List<LogframeResult> results = resultRepository
				.findByLogframeIdOrderBySortOrderAscCreatedAtAsc(logframeId);
		List<Map<String, Object>> nodes = new ArrayList<>();
		for (LogframeResult r : results) {
			Map<String, Object> n = new LinkedHashMap<>();
			n.put("id", r.getId());
			n.put("parentResultId", r.getParentResult() == null ? null : r.getParentResult().getId());
			n.put("level", r.getLevel().name());
			n.put("code", r.getCode());
			n.put("title", r.getTitle());
			n.put("status", r.getStatus().name());
			n.put("managerId", r.getManager() == null ? null : r.getManager().getId());
			n.put("startDate", r.getStartDate());
			n.put("endDate", r.getEndDate());
			n.put("verificationSources", r.getVerificationSources());
			n.put("indicatorIds", Set.copyOf(r.getIndicatorIds()));
			n.put("activityIds", r.getActivities().stream().map(ProjectActivity::getId).toList());
			n.put("objectiveIds", r.getObjectives().stream().map(ProjectObjective::getId).toList());
			n.put("riskIds", Set.copyOf(r.getRiskIds()));
			n.put("assumptions", assumptionRepository.findByResultIdOrderByCreatedAtAsc(r.getId()).stream()
					.map(this::toAssumptionView).toList());
			nodes.add(n);
		}
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("logframeId", lf.getId());
		out.put("projectId", lf.getProject().getId());
		out.put("versionNumber", lf.getVersionNumber());
		out.put("status", lf.getStatus().name());
		out.put("problemStatement", lf.getProblemStatement());
		out.put("causes", lf.getCauses());
		out.put("expectedChanges", lf.getExpectedChanges());
		out.put("resultChain", lf.getResultChain());
		out.put("externalConditions", lf.getExternalConditions());
		out.put("results", nodes);
		return out;
	}

	// -------------------------------------------------------------------------
	// Regles de coherence et resolution des references
	// -------------------------------------------------------------------------

	private void requireSubmissionReady(Logframe lf) {
		List<LogframeResult> results = resultsOf(lf.getId());
		if (results.isEmpty()) {
			throw new ValidationException("results", "au moins un résultat requis avant soumission");
		}
		List<LogframeResult> impacts = results.stream()
				.filter(r -> r.getLevel() == LogframeResultLevel.IMPACT).toList();
		List<LogframeResult> effects = results.stream()
				.filter(r -> r.getLevel() == LogframeResultLevel.EFFET).toList();
		List<LogframeResult> products = results.stream()
				.filter(r -> r.getLevel() == LogframeResultLevel.PRODUIT).toList();

		if (impacts.size() != 1) {
			throw new ValidationException("results", "un seul résultat IMPACT est requis");
		}
		LogframeResult impact = impacts.get(0);
		if (impact.getParentResult() != null) {
			throw new ValidationException("parentResultId", "un résultat IMPACT ne peut pas avoir de parent");
		}
		if (effects.isEmpty()) {
			throw new ValidationException("results", "chaîne causale incomplète : au moins un EFFET relié à l'IMPACT est requis");
		}
		for (LogframeResult effect : effects) {
			if (effect.getParentResult() == null
					|| !effect.getParentResult().getId().equals(impact.getId())) {
				throw new ValidationException("parentResultId",
						"chaîne causale incomplète : chaque EFFET doit être relié à l'IMPACT");
			}
		}
		if (products.isEmpty()) {
			throw new ValidationException("results", "chaîne causale incomplète : au moins un PRODUIT relié à un EFFET est requis");
		}
		for (LogframeResult product : products) {
			if (product.getParentResult() == null
					|| product.getParentResult().getLevel() != LogframeResultLevel.EFFET) {
				throw new ValidationException("parentResultId",
						"chaîne causale incomplète : chaque PRODUIT doit être relié à un EFFET");
			}
			if (product.getIndicatorIds().isEmpty()) {
				throw new ValidationException("indicatorIds",
						"le produit « " + product.getTitle() + " » doit avoir au moins un indicateur");
			}
			if (isBlank(product.getVerificationSources())) {
				throw new ValidationException("verificationSources",
						"le produit « " + product.getTitle() + " » doit avoir des sources de vérification");
			}
		}
		for (LogframeResult effect : effects) {
			boolean hasProduct = products.stream().anyMatch(product -> product.getParentResult() != null
					&& product.getParentResult().getId().equals(effect.getId()));
			if (!hasProduct) {
				throw new ValidationException("results",
						"chaîne causale incomplète : chaque EFFET doit avoir au moins un PRODUIT");
			}
		}
		boolean hasAssumption = results.stream()
				.anyMatch(result -> !assumptionRepository
						.findByResultIdOrderByCreatedAtAsc(result.getId()).isEmpty());
		if (!hasAssumption) {
			throw new ValidationException("assumptions",
					"au moins une hypothèse ou condition externe est requise avant soumission");
		}
	}

	private void validateHierarchy(Logframe lf, UUID selfId, LogframeResultLevel level, LogframeResult parent) {
		if (level == LogframeResultLevel.IMPACT) {
			if (parent != null) {
				throw new ValidationException("parentResultId", "un résultat IMPACT ne peut pas avoir de parent");
			}
			boolean anotherImpact = resultsOf(lf.getId()).stream().anyMatch(result ->
					result.getLevel() == LogframeResultLevel.IMPACT
							&& (selfId == null || !result.getId().equals(selfId)));
			if (anotherImpact) {
				throw new ValidationException("level", "un seul résultat IMPACT est autorisé par cadre logique");
			}
			return;
		}
		if (parent == null) {
			throw new ValidationException("parentResultId", level == LogframeResultLevel.EFFET
					? "un résultat EFFET doit être relié à un IMPACT"
					: "un résultat PRODUIT doit être relié à un EFFET");
		}
		if (selfId != null && parent.getId().equals(selfId)) {
			throw new ValidationException("parentResultId", "un résultat ne peut pas être son propre parent");
		}
		if (!parent.getLogframe().getId().equals(lf.getId())) {
			throw new ValidationException("parentResultId", "le parent doit appartenir au même cadre logique");
		}
		LogframeResultLevel expected = level == LogframeResultLevel.EFFET
				? LogframeResultLevel.IMPACT : LogframeResultLevel.EFFET;
		if (parent.getLevel() != expected) {
			throw new ValidationException("parentResultId", "niveau de parent incompatible : "
					+ (level == LogframeResultLevel.EFFET ? "IMPACT attendu" : "EFFET attendu"));
		}
	}

	private void validateChildren(LogframeResult result, LogframeResultLevel newLevel) {
		List<LogframeResult> children = resultRepository
				.findByParentResultIdOrderBySortOrderAscCreatedAtAsc(result.getId());
		if (children.isEmpty()) return;
		LogframeResultLevel expected = newLevel == LogframeResultLevel.IMPACT
				? LogframeResultLevel.EFFET
				: (newLevel == LogframeResultLevel.EFFET ? LogframeResultLevel.PRODUIT : null);
		for (LogframeResult child : children) {
			if (expected == null || child.getLevel() != expected) {
				throw new ValidationException("level",
						"des résultats enfants sont incompatibles avec le nouveau niveau");
			}
		}
	}

	private void validateCodeUnique(UUID logframeId, String code, UUID excludedResultId) {
		if (code == null) return;
		boolean duplicate = resultsOf(logframeId).stream().anyMatch(result ->
				(excludedResultId == null || !result.getId().equals(excludedResultId))
						&& result.getCode() != null && result.getCode().equalsIgnoreCase(code));
		if (duplicate) {
			throw new ValidationException("code", "code déjà utilisé dans ce cadre logique");
		}
	}

	private void validateDates(LocalDate startDate, LocalDate endDate) {
		if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
			throw new ValidationException("endDate", "la fin de période doit être postérieure au début");
		}
	}

	private void validateAssumptionUnique(UUID resultId, String description, UUID excludedId) {
		boolean duplicate = assumptionRepository.findByResultIdOrderByCreatedAtAsc(resultId).stream()
				.anyMatch(assumption -> (excludedId == null || !assumption.getId().equals(excludedId))
						&& assumption.getDescription().equalsIgnoreCase(description));
		if (duplicate) {
			throw new ValidationException("description", "une hypothèse identique existe déjà pour ce résultat");
		}
	}

	private void applyResultLinks(LogframeResult result, Set<UUID> activityIds, Set<UUID> indicatorIds,
			Set<UUID> riskIds, Set<UUID> objectiveIds) {
		if (activityIds != null) {
			for (UUID activityId : activityIds) {
				result.getActivities().add(requireActivityInProject(activityId,
						result.getLogframe().getProject().getId()));
			}
		}
		if (indicatorIds != null) result.getIndicatorIds().addAll(indicatorIds);
		if (riskIds != null) result.getRiskIds().addAll(riskIds);
		if (objectiveIds != null) {
			for (UUID objectiveId : objectiveIds) {
				result.getObjectives().add(requireObjectiveInProject(objectiveId,
						result.getLogframe().getProject().getId()));
			}
		}
	}

	private int nextSortOrder(UUID logframeId) {
		return resultsOf(logframeId).stream().mapToInt(LogframeResult::getSortOrder).max().orElse(0) + 1;
	}

	private List<LogframeResult> resultsOf(UUID logframeId) {
		return resultRepository.findByLogframeIdOrderBySortOrderAscCreatedAtAsc(logframeId);
	}

	// -------------------------------------------------------------------------
	// Resolution et validation des references
	// -------------------------------------------------------------------------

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
		if (lf.getStatus() != LogframeStatus.DRAFT) {
			throw new ConflictException("Cadre logique non brouillon : modification non autorisée.");
		}
		return lf;
	}

	private LogframeResult requireResult(AuthenticatedUser actor, UUID resultId) {
		LogframeResult result = resultRepository.findById(resultId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		scopeGuard.requireProject(actor.userId(), result.getLogframe().getProject().getId());
		return result;
	}

	private LogframeResult requireResultInLogframe(UUID resultId, UUID logframeId) {
		LogframeResult result = resultRepository.findById(resultId)
				.orElseThrow(() -> new ValidationException("parentResultId", "résultat introuvable"));
		if (!result.getLogframe().getId().equals(logframeId)) {
			throw new ValidationException("parentResultId", "résultat hors cadre logique");
		}
		return result;
	}

	private ProjectActivity requireActivityInProject(UUID activityId, UUID projectId) {
		ProjectActivity activity = activityRepository.findById(activityId)
				.orElseThrow(() -> new ValidationException("activityIds", "activité introuvable"));
		if (!activity.getProject().getId().equals(projectId)) {
			throw new ValidationException("activityIds", "activité hors projet");
		}
		return activity;
	}

	private ProjectObjective requireObjectiveInProject(UUID objectiveId, UUID projectId) {
		ProjectObjective objective = objectiveRepository.findById(objectiveId)
				.orElseThrow(() -> new ValidationException("objectiveIds", "objectif introuvable"));
		if (!objective.getProject().getId().equals(projectId)) {
			throw new ValidationException("objectiveIds", "objectif hors projet");
		}
		return objective;
	}

	private User requireActor(AuthenticatedUser actor) {
		return userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private User requireUserInOrganization(UUID userId, UUID organizationId, String field) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ValidationException(field, "utilisateur introuvable"));
		if (user.getOrganization() == null || !user.getOrganization().getId().equals(organizationId)) {
			throw new ValidationException(field, "utilisateur hors organisation du projet");
		}
		return user;
	}

	private void requireNoOpenVersion(UUID projectId) {
		if (logframeRepository.existsByProjectIdAndStatusIn(projectId, OPEN_STATUSES)) {
			throw new ConflictException("Une version non publiée du cadre logique existe déjà pour ce projet.");
		}
	}

	// -------------------------------------------------------------------------
	// Historique, audit et transformation des vues
	// -------------------------------------------------------------------------

	private void recordHistory(Logframe lf, UUID resultId, String action, String from, String to,
			User actor, String comment) {
		LogframeHistory history = new LogframeHistory(lf, action);
		history.setResultId(resultId);
		history.setStatusFrom(from);
		history.setStatusTo(to);
		history.setActor(actor);
		history.setComment(comment);
		historyRepository.save(history);
	}

	private void audit(AuthenticatedUser actor, String action, UUID entityId, String ip, String userAgent) {
		auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS,
				null, "LOGFRAME", entityId.toString(), null, null, ip, userAgent);
	}

	private LogframeListItem toListItem(Logframe lf) {
		return new LogframeListItem(lf.getId(), lf.getProject().getId(), lf.getVersionNumber(),
				lf.getStatus().name(), lf.getTitle(), lf.getCreatedAt(), lf.getSubmittedAt(),
				lf.getValidatedAt(), lf.getPublishedAt());
	}

	private LogframeView toView(Logframe lf) {
		List<LogframeView.ResultView> results = resultsOf(lf.getId()).stream().map(this::toResultView).toList();
		return new LogframeView(lf.getId(), lf.getProject().getId(), lf.getVersionNumber(),
				lf.getStatus().name(), lf.getTitle(), lf.getDescription(), lf.getProblemStatement(),
				lf.getCauses(), lf.getExpectedChanges(), lf.getResultChain(), lf.getExternalConditions(),
				lf.getCreatedBy() == null ? null : lf.getCreatedBy().getId(), lf.getSubmittedAt(),
				lf.getSubmittedBy() == null ? null : lf.getSubmittedBy().getId(), lf.getValidatedAt(),
				lf.getValidatedBy() == null ? null : lf.getValidatedBy().getId(), lf.getPublishedAt(),
				lf.getPublishedBy() == null ? null : lf.getPublishedBy().getId(),
				lf.getSourceLogframe() == null ? null : lf.getSourceLogframe().getId(),
				lf.getCreatedAt(), lf.getUpdatedAt(), results);
	}

	private LogframeView.ResultView toResultView(LogframeResult result) {
		List<AssumptionView> assumptions = assumptionRepository
				.findByResultIdOrderByCreatedAtAsc(result.getId()).stream()
				.map(this::toAssumptionView).toList();
		return new LogframeView.ResultView(result.getId(), result.getLogframe().getId(),
				result.getLogframe().getProject().getId(),
				result.getParentResult() == null ? null : result.getParentResult().getId(),
				result.getLevel().name(), result.getCode(), result.getTitle(), result.getDescription(),
				result.getSortOrder(), result.getManager() == null ? null : result.getManager().getId(),
				displayName(result.getManager()), result.getStartDate(), result.getEndDate(),
				result.getStatus().name(), result.getVerificationSources(),
				result.getActivities().stream().map(ProjectActivity::getId).collect(Collectors.toSet()),
				// Copies défensives : open-in-view=false, la sérialisation Jackson a lieu
				// après la fermeture de la transaction. Exposer directement les
				// collections @ElementCollection paresseuses provoquerait une
				// LazyInitializationException (500).
				Set.copyOf(result.getIndicatorIds()), Set.copyOf(result.getRiskIds()),
				result.getObjectives().stream().map(ProjectObjective::getId).collect(Collectors.toSet()),
				assumptions);
	}

	private AssumptionView toAssumptionView(LogframeAssumption assumption) {
		return new AssumptionView(assumption.getId(), assumption.getResult().getId(),
				assumption.getDescription(), assumption.getAssumptionType().name(),
				assumption.getLikelihood(), assumption.getImpactLevel(), assumption.getMonitoringPlan());
	}

	private LogframeHistoryView toHistoryView(LogframeHistory history) {
		return new LogframeHistoryView(history.getId(), history.getLogframe().getId(), history.getResultId(),
				history.getAction(), history.getStatusFrom(), history.getStatusTo(),
				history.getActor() == null ? null : history.getActor().getId(), history.getComment(),
				history.getOccurredAt());
	}

	private static String displayName(User user) {
		if (user == null) return null;
		String firstName = user.getFirstName() == null ? "" : user.getFirstName().trim();
		String lastName = user.getLastName() == null ? "" : user.getLastName().trim();
		String full = (firstName + " " + lastName).trim();
		return full.isEmpty() ? user.getEmail() : full;
	}

	// -------------------------------------------------------------------------
	// Parsing et helpers
	// -------------------------------------------------------------------------

	private static LogframeResultLevel parseLevel(String value) {
		try {
			return LogframeResultLevel.valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (Exception e) {
			throw new ValidationException("level", "niveau invalide (IMPACT|EFFET|PRODUIT)");
		}
	}

	private static LogframeResultStatus parseResultStatus(String value) {
		try {
			return LogframeResultStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (Exception e) {
			throw new ValidationException("status", "statut invalide (PLANIFIE|EN_COURS|ATTEINT|ABANDONNE)");
		}
	}

	private static LogframeAssumptionType parseAssumptionType(String value) {
		try {
			return LogframeAssumptionType.valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (Exception e) {
			throw new ValidationException("assumptionType", "type invalide (HYPOTHESIS|EXTERNAL_CONDITION)");
		}
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private static String requireNonBlank(String value, String field) {
		if (value == null || value.isBlank()) throw new ValidationException(field, "ne peut pas être vide");
		return value.trim();
	}

	private static String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	// --- Causal links (M02, option B) ---

	public List<CausalLinkView> listCausalLinks(AuthenticatedUser actor, UUID logframeId) {
		requireLogframe(actor, logframeId);
		return causalLinkRepository.findByLogframeIdOrderByCreatedAtAsc(logframeId).stream()
				.map(this::toCausalLinkView).toList();
	}

	public List<CausalLinkView> listCausalLinksByResult(AuthenticatedUser actor, UUID resultId) {
		LogframeResult r = requireResult(actor, resultId);
		return causalLinkRepository.findBySourceResultIdOrderByCreatedAtAsc(r.getId()).stream()
				.map(this::toCausalLinkView).toList();
	}

	@Transactional
	public CausalLinkView addCausalLink(AuthenticatedUser actor, UUID sourceResultId, CreateCausalLinkRequest request,
			String ip, String userAgent) {
		LogframeResult source = requireResult(actor, sourceResultId);
		Logframe lf = requireDraft(actor, source.getLogframe().getId());
		if (request == null || request.targetResultId() == null) {
			throw new ValidationException("targetResultId", "cible obligatoire");
		}
		if (sourceResultId.equals(request.targetResultId())) {
			throw new ValidationException("targetResultId", "un resultat ne peut pas etre lie a lui-meme");
		}
		LogframeResult target = resultRepository.findById(request.targetResultId())
				.orElseThrow(() -> new ValidationException("targetResultId", "resultat cible introuvable"));
		if (!target.getLogframe().getId().equals(lf.getId())) {
			throw new ValidationException("targetResultId", "les deux resultats doivent appartenir au meme cadre logique");
		}
		String linkType = normalizeCausalLinkType(request.linkType());
		if (causalLinkRepository.existsBySourceResultIdAndTargetResultIdAndLinkType(sourceResultId, target.getId(), linkType)) {
			throw new ConflictException("Ce lien causal existe deja.");
		}
		LogframeCausalLink link = new LogframeCausalLink(lf, source, target, linkType, trimToNull(request.description()), actor.userId());
		causalLinkRepository.save(link);
		recordHistory(lf, source.getId(), "LOGFRAME_CAUSAL_LINK_ADDED", null, null, requireActor(actor),
				"{\"targetResultId\":\"" + target.getId() + "\",\"linkType\":\"" + linkType + "\"}");
		audit(actor, "LOGFRAME_CAUSAL_LINK_ADDED", lf.getId(), ip, userAgent);
		return toCausalLinkView(link);
	}

	@Transactional
	public void deleteCausalLink(AuthenticatedUser actor, UUID sourceResultId, UUID linkId, String ip, String userAgent) {
		LogframeResult source = requireResult(actor, sourceResultId);
		Logframe lf = requireDraft(actor, source.getLogframe().getId());
		LogframeCausalLink link = causalLinkRepository.findByIdAndSourceResultId(linkId, sourceResultId)
				.orElseThrow(() -> new NotFoundException("Lien causal introuvable"));
		String payload = "{\"targetResultId\":\"" + link.getTargetResult().getId() + "\",\"linkType\":\"" + link.getLinkType() + "\"}";
		causalLinkRepository.delete(link);
		recordHistory(lf, source.getId(), "LOGFRAME_CAUSAL_LINK_DELETED", null, null, requireActor(actor), payload);
		audit(actor, "LOGFRAME_CAUSAL_LINK_DELETED", lf.getId(), ip, userAgent);
	}

	private CausalLinkView toCausalLinkView(LogframeCausalLink link) {
		return new CausalLinkView(link.getId(), link.getLogframe().getId(), link.getSourceResult().getId(),
				link.getTargetResult().getId(), link.getLinkType(), link.getDescription(), link.getCreatedAt());
	}

	private static String normalizeCausalLinkType(String value) {
		String v = (value == null || value.isBlank()) ? "CONTRIBUE_A" : value.trim().toUpperCase(java.util.Locale.ROOT);
		return switch (v) {
			case "CONTRIBUE_A", "DEPEND_DE", "BLOQUE", "RENFORCE" -> v;
			default -> throw new ValidationException("linkType", "type de lien causal invalide (CONTRIBUE_A, DEPEND_DE, BLOQUE, RENFORCE)");
		};
	}
}
