// Service applicatif M3 : indicateurs, cibles, desagregations, realisations, calculs et statistiques.
package com.ong.se.indicator.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.indicator.api.dto.AggregateStatisticsView;
import com.ong.se.indicator.api.dto.CreateDisaggregationRequest;
import com.ong.se.indicator.api.dto.CreateIndicatorRequest;
import com.ong.se.indicator.api.dto.CreateRealisationRequest;
import com.ong.se.indicator.api.dto.CreateTargetRequest;
import com.ong.se.indicator.api.dto.DisaggregationStatView;
import com.ong.se.indicator.api.dto.DisaggregationView;
import com.ong.se.indicator.api.dto.IndicatorHistoryView;
import com.ong.se.indicator.api.dto.IndicatorListItem;
import com.ong.se.indicator.api.dto.IndicatorStatisticsView;
import com.ong.se.indicator.api.dto.IndicatorView;
import com.ong.se.indicator.api.dto.PerformanceView;
import com.ong.se.indicator.api.dto.RealisationView;
import com.ong.se.indicator.api.dto.RejectRealisationRequest;
import com.ong.se.indicator.api.dto.TargetView;
import com.ong.se.indicator.api.dto.UpdateDisaggregationRequest;
import com.ong.se.indicator.api.dto.UpdateIndicatorRequest;
import com.ong.se.indicator.api.dto.UpdateRealisationRequest;
import com.ong.se.indicator.domain.Indicator;
import com.ong.se.indicator.domain.IndicatorDirection;
import com.ong.se.indicator.domain.IndicatorDisaggregation;
import com.ong.se.indicator.domain.IndicatorHistory;
import com.ong.se.indicator.domain.IndicatorRealisation;
import com.ong.se.indicator.domain.IndicatorRealisationStatus;
import com.ong.se.indicator.domain.IndicatorStatus;
import com.ong.se.indicator.domain.IndicatorTarget;
import com.ong.se.indicator.infrastructure.IndicatorDisaggregationRepository;
import com.ong.se.indicator.infrastructure.IndicatorHistoryRepository;
import com.ong.se.indicator.infrastructure.IndicatorRealisationRepository;
import com.ong.se.indicator.infrastructure.IndicatorRepository;
import com.ong.se.indicator.infrastructure.IndicatorResultLinkRepository;
import com.ong.se.indicator.infrastructure.IndicatorTargetRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class IndicatorService {

	private com.ong.se.project.application.ProjectPeriod period;
	private IndicatorSourceCalculator sourceCalculator;

	@org.springframework.beans.factory.annotation.Autowired
	void setSourceCalculator(IndicatorSourceCalculator sourceCalculator) {
		this.sourceCalculator = sourceCalculator;
	}

	/** Cohérence des dates avec la période du projet. */
	@org.springframework.beans.factory.annotation.Autowired
	void setPeriod(com.ong.se.project.application.ProjectPeriod period) {
		this.period = period;
	}

	public static final SortWhitelist SORT_WHITELIST = SortWhitelist.of("code", "title", "createdAt", "level", "status")
			.withDefault("createdAt", org.springframework.data.domain.Sort.Direction.DESC);

	private static final String NOT_FOUND = "Ressource introuvable.";
	private static final Set<String> CALCULATION_METHODS = Set.of("SUM_VALIDATED", "AVERAGE_VALIDATED",
			"LAST_VALIDATED", "COUNT_VALIDATED", "MIN_VALIDATED", "MAX_VALIDATED");

	private final IndicatorRepository indicatorRepository;
	private final IndicatorTargetRepository targetRepository;
	private final IndicatorDisaggregationRepository disaggregationRepository;
	private final IndicatorRealisationRepository realisationRepository;
	private final IndicatorHistoryRepository historyRepository;
	private final IndicatorResultLinkRepository resultLinkRepository;
	private final ProjectRefRepository projectRepository;
	private final UserRepository userRepository;
	private final UserRoleAssignmentRepository assignmentRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;
	private final IndicatorNotifications notifications;

	public IndicatorService(IndicatorRepository indicatorRepository, IndicatorTargetRepository targetRepository,
			IndicatorDisaggregationRepository disaggregationRepository,
			IndicatorRealisationRepository realisationRepository, IndicatorHistoryRepository historyRepository,
			IndicatorResultLinkRepository resultLinkRepository, ProjectRefRepository projectRepository,
			UserRepository userRepository, UserRoleAssignmentRepository assignmentRepository, ScopeGuard scopeGuard,
			AuditService auditService, IndicatorNotifications notifications) {
		this.indicatorRepository = indicatorRepository;
		this.targetRepository = targetRepository;
		this.disaggregationRepository = disaggregationRepository;
		this.realisationRepository = realisationRepository;
		this.historyRepository = historyRepository;
		this.resultLinkRepository = resultLinkRepository;
		this.projectRepository = projectRepository;
		this.userRepository = userRepository;
		this.assignmentRepository = assignmentRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
		this.notifications = notifications;
	}

	// -------------------------------------------------------------------------
	// Catalogue et fiche indicateur
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public Page<IndicatorListItem> list(AuthenticatedUser actor, String q, String level, UUID projectId, String unit,
			String type, String status, UUID managerId, Pageable pageable) {
		// Perimetre projet : une affectation limitee a un projet ne doit pas exposer
		// les indicateurs des autres projets (aligne sur ScopeGuard.requireProject).
		Set<UUID> orgWide = new LinkedHashSet<>();
		Set<UUID> scopedProjects = new LinkedHashSet<>();
		for (UserRoleAssignment a : assignmentRepository.findByUserId(actor.userId())) {
			if (a.getProject() != null) {
				scopedProjects.add(a.getProject().getId());
			} else if (a.getOrganization() != null) {
				orgWide.add(a.getOrganization().getId());
			}
		}
		if (orgWide.isEmpty() && scopedProjects.isEmpty()) {
			return Page.empty(pageable);
		}
		Specification<Indicator> spec = (root, query, cb) -> {
			List<Predicate> parts = new ArrayList<>();
			if (!orgWide.isEmpty()) {
				parts.add(root.get("project").get("organization").get("id").in(orgWide));
			}
			if (!scopedProjects.isEmpty()) {
				parts.add(root.get("project").get("id").in(scopedProjects));
			}
			return cb.or(parts.toArray(new Predicate[0]));
		};
		if (projectId != null) {
			scopeGuard.requireProject(actor.userId(), projectId);
			spec = spec.and((root, query, cb) -> cb.equal(root.get("project").get("id"), projectId));
		}
		if (q != null && !q.isBlank()) {
			String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
			spec = spec.and((root, query, cb) -> cb.or(
					cb.like(cb.lower(root.get("code")), pattern),
					cb.like(cb.lower(root.get("title")), pattern)));
		}
		if (level != null && !level.isBlank()) {
			spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("level")),
					level.trim().toLowerCase(Locale.ROOT)));
		}
		if (unit != null && !unit.isBlank()) {
			spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("unit")),
					unit.trim().toLowerCase(Locale.ROOT)));
		}
		if (type != null && !type.isBlank()) {
			spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("type")),
					type.trim().toLowerCase(Locale.ROOT)));
		}
		if (status != null && !status.isBlank()) {
			IndicatorStatus parsed = parseStatus(status);
			spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), parsed));
		}
		if (managerId != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("manager").get("id"), managerId));
		}
		return indicatorRepository.findAll(spec, pageable).map(this::toListItem);
	}

	@Transactional
	public IndicatorView create(AuthenticatedUser actor, CreateIndicatorRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, request.projectId());
		String code = requireNonBlank(request.code(), "code");
		if (indicatorRepository.findByProjectIdAndCode(project.getId(), code).isPresent()) {
			throw new ConflictException("Un indicateur existe déjà avec ce code pour ce projet.");
		}
		String title = requireNonBlank(request.title(), "title");
		String unit = requireNonBlank(request.unit(), "unit");
		IndicatorDirection direction = request.direction() == null || request.direction().isBlank()
				? IndicatorDirection.INCREASE
				: parseDirection(request.direction());
		String calculationMethod = resolveCalculationMethod(request.calculationMethod());
		Indicator indicator = new Indicator(project, code, title);
		indicator.setDefinition(trimToNull(request.definition()));
		indicator.setType(normalizeIndicatorType(request.type()));
		indicator.setLevel(normalizeIndicatorLevel(request.level()));
		indicator.setUnit(unit);
		indicator.setBaseline(request.baseline());
		indicator.setBaselineDate(request.baselineDate());
		indicator.setFrequency(normalizeIndicatorFrequency(request.frequency()));
		indicator.setDirection(direction);
		indicator.setCalculationMethod(calculationMethod);
		indicator.setCalculationVersion(1);
		indicator.setSource(trimToNull(request.source()));
		indicator.setMeansOfVerification(trimToNull(request.meansOfVerification()));
		indicator.setManager(resolveManager(project, request.managerId(), "managerId"));
		applySource(indicator, request.dataSource() == null ? "MANUAL" : request.dataSource(),
				request.sourceActivityId(), request.sourceInterventionType());
		IndicatorStatus status = request.status() == null || request.status().isBlank()
				? IndicatorStatus.ACTIVE
				: parseStatus(request.status());
		indicator.setStatus(status);
		indicatorRepository.save(indicator);
		User actorUser = requireActor(actor);
		recordHistory(indicator, null, null, "INDICATOR_CREATED", actorUser, null);
		audit(actor, "INDICATOR_CREATED", indicator.getId(), ip, userAgent);
		return toView(indicator);
	}

	@Transactional(readOnly = true)
	public IndicatorView get(AuthenticatedUser actor, UUID indicatorId) {
		return toView(requireIndicator(actor, indicatorId));
	}

	@Transactional
	public IndicatorView update(AuthenticatedUser actor, UUID indicatorId, UpdateIndicatorRequest request,
			String ip, String userAgent) {
		Indicator indicator = requireIndicator(actor, indicatorId);
		String oldMethod = indicator.getCalculationMethod();
		IndicatorDirection oldDirection = indicator.getDirection();
		IndicatorStatus oldStatus = indicator.getStatus();

		if (request.code() != null) {
			String code = requireNonBlank(request.code(), "code");
			indicatorRepository.findByProjectIdAndCode(indicator.getProject().getId(), code)
					.filter(other -> !other.getId().equals(indicator.getId()))
					.ifPresent(other -> {
						throw new ConflictException("Code indicateur déjà utilisé.");
					});
			indicator.setCode(code);
		}
		if (request.title() != null) {
			indicator.setTitle(requireNonBlank(request.title(), "title"));
		}
		if (request.definition() != null) {
			indicator.setDefinition(trimToNull(request.definition()));
		}
		if (request.type() != null) {
			indicator.setType(normalizeIndicatorType(request.type()));
		}
		if (request.level() != null) {
			indicator.setLevel(normalizeIndicatorLevel(request.level()));
		}
		if (request.unit() != null) {
			indicator.setUnit(requireNonBlank(request.unit(), "unit"));
		}
		if (request.baseline() != null) {
			indicator.setBaseline(request.baseline());
		}
		if (request.baselineDate() != null) {
			indicator.setBaselineDate(request.baselineDate());
		}
		if (request.frequency() != null) {
			indicator.setFrequency(normalizeIndicatorFrequency(request.frequency()));
		}
		if (request.direction() != null && !request.direction().isBlank()) {
			indicator.setDirection(parseDirection(request.direction()));
		}
		if (request.calculationMethod() != null) {
			indicator.setCalculationMethod(resolveCalculationMethod(request.calculationMethod()));
		}
		if (request.source() != null) {
			indicator.setSource(trimToNull(request.source()));
		}
		if (request.meansOfVerification() != null) {
			indicator.setMeansOfVerification(trimToNull(request.meansOfVerification()));
		}
		if (request.managerId() != null) {
			indicator.setManager(resolveManager(indicator.getProject(), request.managerId(), "managerId"));
		}
		if (request.status() != null && !request.status().isBlank()) {
			indicator.setStatus(parseStatus(request.status()));
		} else if (request.active() != null) {
			indicator.setActive(request.active());
		}
		String oldSource = indicator.getDataSource() + "|" + indicator.getSourceActivityId() + "|"
				+ indicator.getSourceInterventionType();
		// La source est envoyée en entier (source, activité, type) : une valeur absente l'efface.
		if (request.dataSource() != null) {
			applySource(indicator, request.dataSource(), request.sourceActivityId(),
					request.sourceInterventionType());
		}
		String newSource = indicator.getDataSource() + "|" + indicator.getSourceActivityId() + "|"
				+ indicator.getSourceInterventionType();
		boolean formulaChanged = !Objects.equals(oldMethod, indicator.getCalculationMethod())
				|| oldDirection != indicator.getDirection() || !oldSource.equals(newSource);
		if (formulaChanged) {
			indicator.setCalculationVersion(indicator.getCalculationVersion() + 1);
		}
		indicatorRepository.save(indicator);
		User actorUser = requireActor(actor);
		String details = "status=" + oldStatus.name() + "->" + indicator.getStatus().name()
				+ "; calculationVersion=" + indicator.getCalculationVersion();
		recordHistory(indicator, null, null, "INDICATOR_UPDATED", actorUser, details);
		audit(actor, "INDICATOR_UPDATED", indicator.getId(), ip, userAgent);
		return toView(indicator);
	}

	// -------------------------------------------------------------------------
	// Cibles
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public List<TargetView> listTargets(AuthenticatedUser actor, UUID indicatorId) {
		requireIndicator(actor, indicatorId);
		return targetRepository.findByIndicatorIdOrderByPeriodStartAsc(indicatorId).stream()
				.map(this::toTargetView).toList();
	}

	@Transactional
	public TargetView createTarget(AuthenticatedUser actor, UUID indicatorId, CreateTargetRequest request,
			String ip, String userAgent) {
		Indicator indicator = requireIndicator(actor, indicatorId);
		validatePeriod(request.periodStart(), request.periodEnd(), "periodStart", "periodEnd");
		period.requireRange(indicator.getProject().getId(), request.periodStart(), request.periodEnd(),
				"periodStart", "La cible");
		if (request.targetValue() == null) {
			throw new ValidationException("targetValue", "requis");
		}
		IndicatorDisaggregation disaggregation = resolveDisaggregation(indicator, request.disaggregationId(),
				request.disaggregationValue(), "disaggregation");
		String periodType = requireNonBlank(request.periodType(), "periodType");
		ensureNoTargetOverlap(indicator, null, periodType, request.periodStart(), request.periodEnd(),
				disaggregation, request.disaggregationValue());
		IndicatorTarget target = new IndicatorTarget(indicator, periodType, request.periodStart(), request.periodEnd(),
				request.targetValue());
		target.setDisaggregation(disaggregation);
		target.setDisaggregationValue(trimToNull(request.disaggregationValue()));
		targetRepository.save(target);
		recordHistory(indicator, null, target.getId(), "INDICATOR_TARGET_CREATED", requireActor(actor),
				"period=" + periodType + ":" + request.periodStart() + "/" + request.periodEnd()
						+ "; target=" + request.targetValue());
		audit(actor, "INDICATOR_TARGET_CREATED", indicator.getId(), ip, userAgent);
		return toTargetView(target);
	}

	@Transactional
	public TargetView updateTarget(AuthenticatedUser actor, UUID targetId, CreateTargetRequest request, String ip,
			String userAgent) {
		IndicatorTarget target = targetRepository.findById(targetId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Indicator indicator = requireIndicator(actor, target.getIndicator().getId());
		validatePeriod(request.periodStart(), request.periodEnd(), "periodStart", "periodEnd");
		period.requireRange(indicator.getProject().getId(), request.periodStart(), request.periodEnd(),
				"periodStart", "La cible");
		if (request.targetValue() == null) {
			throw new ValidationException("targetValue", "requis");
		}
		IndicatorDisaggregation disaggregation = resolveDisaggregation(indicator, request.disaggregationId(),
				request.disaggregationValue(), "disaggregation");
		String periodType = requireNonBlank(request.periodType(), "periodType");
		ensureNoTargetOverlap(indicator, target.getId(), periodType, request.periodStart(), request.periodEnd(),
				disaggregation, request.disaggregationValue());
		target.setPeriodType(periodType);
		target.setPeriodStart(request.periodStart());
		target.setPeriodEnd(request.periodEnd());
		target.setTargetValue(request.targetValue());
		target.setDisaggregation(disaggregation);
		target.setDisaggregationValue(trimToNull(request.disaggregationValue()));
		targetRepository.save(target);
		recordHistory(indicator, null, target.getId(), "INDICATOR_TARGET_UPDATED", requireActor(actor),
				"target=" + request.targetValue());
		audit(actor, "INDICATOR_TARGET_UPDATED", indicator.getId(), ip, userAgent);
		return toTargetView(target);
	}

	@Transactional
	public void deactivateTarget(AuthenticatedUser actor, UUID targetId, String ip, String userAgent) {
		IndicatorTarget target = targetRepository.findById(targetId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Indicator indicator = requireIndicator(actor, target.getIndicator().getId());
		target.setActive(false);
		targetRepository.save(target);
		recordHistory(indicator, null, target.getId(), "INDICATOR_TARGET_DEACTIVATED", requireActor(actor), null);
		audit(actor, "INDICATOR_TARGET_DEACTIVATED", indicator.getId(), ip, userAgent);
	}

	// -------------------------------------------------------------------------
	// Desagregations
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public List<DisaggregationView> listDisaggregations(AuthenticatedUser actor, UUID indicatorId) {
		requireIndicator(actor, indicatorId);
		return disaggregationRepository.findByIndicatorId(indicatorId).stream()
				.map(this::toDisaggregationView).toList();
	}

	@Transactional
	public DisaggregationView addDisaggregation(AuthenticatedUser actor, UUID indicatorId,
			CreateDisaggregationRequest request, String ip, String userAgent) {
		Indicator indicator = requireIndicator(actor, indicatorId);
		String dimension = requireNonBlank(request.dimension(), "dimension");
		ensureUniqueDimension(indicator, null, dimension);
		IndicatorDisaggregation disaggregation = new IndicatorDisaggregation(indicator, dimension);
		disaggregation.setValuesJson(trimToNull(request.valuesJson()));
		disaggregationRepository.save(disaggregation);
		recordHistory(indicator, null, null, "INDICATOR_DISAGGREGATION_ADDED", requireActor(actor), dimension);
		audit(actor, "INDICATOR_DISAGGREGATION_ADDED", indicator.getId(), ip, userAgent);
		return toDisaggregationView(disaggregation);
	}

	@Transactional
	public DisaggregationView updateDisaggregation(AuthenticatedUser actor, UUID indicatorId, UUID disaggregationId,
			UpdateDisaggregationRequest request, String ip, String userAgent) {
		Indicator indicator = requireIndicator(actor, indicatorId);
		IndicatorDisaggregation disaggregation = disaggregationRepository.findById(disaggregationId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (!disaggregation.getIndicator().getId().equals(indicator.getId())) {
			throw new NotFoundException(NOT_FOUND);
		}
		if (request.dimension() != null) {
			String dimension = requireNonBlank(request.dimension(), "dimension");
			ensureUniqueDimension(indicator, disaggregation.getId(), dimension);
			disaggregation.setDimension(dimension);
		}
		if (request.valuesJson() != null) {
			disaggregation.setValuesJson(trimToNull(request.valuesJson()));
		}
		disaggregationRepository.save(disaggregation);
		recordHistory(indicator, null, null, "INDICATOR_DISAGGREGATION_UPDATED", requireActor(actor),
				disaggregation.getDimension());
		audit(actor, "INDICATOR_DISAGGREGATION_UPDATED", indicator.getId(), ip, userAgent);
		return toDisaggregationView(disaggregation);
	}

	@Transactional
	public void deleteDisaggregation(AuthenticatedUser actor, UUID indicatorId, UUID disaggregationId, String ip,
			String userAgent) {
		Indicator indicator = requireIndicator(actor, indicatorId);
		IndicatorDisaggregation disaggregation = disaggregationRepository.findById(disaggregationId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (!disaggregation.getIndicator().getId().equals(indicator.getId())) {
			throw new NotFoundException(NOT_FOUND);
		}
		if (targetRepository.existsByDisaggregationId(disaggregationId)
				|| realisationRepository.existsByDisaggregationId(disaggregationId)) {
			throw new ConflictException("Désagrégation utilisée par une cible ou une réalisation : "
					+ "désactivez-la ou conservez-la pour l'historique.");
		}
		disaggregationRepository.delete(disaggregation);
		recordHistory(indicator, null, null, "INDICATOR_DISAGGREGATION_DELETED", requireActor(actor),
				disaggregation.getDimension());
		audit(actor, "INDICATOR_DISAGGREGATION_DELETED", indicator.getId(), ip, userAgent);
	}

	// -------------------------------------------------------------------------
	// Realisations et workflow
	// -------------------------------------------------------------------------

	@Transactional
	/**
	 * Une mesure porte sur une période du projet déjà commencée : on ne mesure pas l'avenir.
	 */
	private void requireMeasurablePeriod(Indicator indicator, LocalDate start, LocalDate end) {
		if (indicator.isAutomatic()) {
			throw new ConflictException("Cet indicateur se calcule automatiquement depuis les "
					+ IndicatorSourceCalculator.describe(indicator.getDataSource())
					+ " : aucune mesure n'est à saisir.");
		}
		com.ong.se.project.application.ProjectPeriod.requireNotFuture(start, "periodStart",
				"La période mesurée");
		period.requireRange(indicator.getProject().getId(), start, end, "periodStart", "La période mesurée");
	}

	@Transactional
	public RealisationView createRealisation(AuthenticatedUser actor, UUID indicatorId,
			CreateRealisationRequest request, String ip, String userAgent) {
		Indicator indicator = requireIndicator(actor, indicatorId);
		ResolvedRealisationValue resolved = resolveRealisationValue(indicator, request.value(), request.numerator(),
				request.denominator(), request.textValue());
		validatePeriod(request.periodStart(), request.periodEnd(), "periodStart", "periodEnd");
		requireMeasurablePeriod(indicator, request.periodStart(), request.periodEnd());
		IndicatorDisaggregation disaggregation = resolveDisaggregation(indicator, request.disaggregationId(),
				request.disaggregationValue(), "disaggregation");
		String zone = trimToNull(request.zoneLabel());
		ensureNoRealisationOverlap(indicator, null, request.periodStart(), request.periodEnd(), disaggregation,
				request.disaggregationValue(), zone);
		IndicatorRealisation realisation = new IndicatorRealisation(indicator, resolved.value());
		realisation.setNumerator(resolved.numerator());
		realisation.setDenominator(resolved.denominator());
		realisation.setTextValue(resolved.textValue());
		realisation.setPeriodStart(request.periodStart());
		realisation.setPeriodEnd(request.periodEnd());
		realisation.setSource(trimToNull(request.source()));
		realisation.setJustification(trimToNull(request.justification()));
		realisation.setZoneLabel(zone);
		realisation.setDisaggregation(disaggregation);
		realisation.setDisaggregationValue(trimToNull(request.disaggregationValue()));
		realisation.setSubmittedBy(requireActor(actor));
		realisation.setSubmittedAt(Instant.now());
		realisation.setStatus(IndicatorRealisationStatus.SUBMITTED);
		realisationRepository.save(realisation);
		recordHistory(indicator, realisation.getId(), null, "INDICATOR_REALISATION_SUBMITTED", requireActor(actor),
				"value=" + resolved.value() + "; period=" + request.periodStart() + "/" + request.periodEnd());
		audit(actor, "INDICATOR_REALISATION_CREATED", indicator.getId(), ip, userAgent);
		notifications.submitted(realisation, actor.userId(), false);
		return toRealisationView(realisation);
	}

	/**
	 * Mesures en attente que l'utilisateur peut valider : soumises, sur les indicateurs de son
	 * périmètre, et saisies par quelqu'un d'autre (on ne valide pas sa propre saisie).
	 */
	@Transactional(readOnly = true)
	public List<com.ong.se.indicator.api.dto.PendingRealisationView> pendingForValidation(AuthenticatedUser actor,
			UUID projectId) {
		List<UUID> ids = list(actor, null, null, projectId, null, null, null, null,
				org.springframework.data.domain.Pageable.unpaged()).map(IndicatorListItem::id).getContent();
		if (ids.isEmpty()) {
			return List.of();
		}
		return realisationRepository.findByIndicatorIdInAndStatus(ids, IndicatorRealisationStatus.SUBMITTED).stream()
				.filter(r -> r.getSubmittedBy() == null || !r.getSubmittedBy().getId().equals(actor.userId()))
				.sorted(java.util.Comparator.comparing(IndicatorRealisation::getSubmittedAt,
						java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
				.map(r -> {
					Indicator i = r.getIndicator();
					User by = r.getSubmittedBy();
					String name = by == null ? null
							: ((by.getFirstName() == null ? "" : by.getFirstName()) + " "
									+ (by.getLastName() == null ? "" : by.getLastName())).trim();
					return new com.ong.se.indicator.api.dto.PendingRealisationView(r.getId(), i.getId(), i.getCode(),
							i.getTitle(), i.getUnit(), i.getProject().getId(), i.getProject().getCode(),
							i.getProject().getName(), r.getValue(), r.getTextValue(), r.getPeriodStart(),
							r.getPeriodEnd(), name == null || name.isBlank() ? (by == null ? null : by.getEmail()) : name,
							r.getSubmittedAt());
				}).toList();
	}

	@Transactional(readOnly = true)
	public Page<RealisationView> listRealisations(AuthenticatedUser actor, UUID indicatorId, String status,
			LocalDate periodStart, LocalDate periodEnd, String zoneLabel, String source, Pageable pageable) {
		requireIndicator(actor, indicatorId);
		if (periodStart != null && periodEnd != null && periodEnd.isBefore(periodStart)) {
			throw new ValidationException("periodEnd", "doit être >= periodStart");
		}
		IndicatorRealisationStatus parsedStatus = status == null || status.isBlank() ? null : parseRealisationStatus(status);
		Specification<IndicatorRealisation> spec = (root, query, cb) -> {
			List<Predicate> parts = new ArrayList<>();
			parts.add(cb.equal(root.get("indicator").get("id"), indicatorId));
			if (parsedStatus != null) {
				parts.add(cb.equal(root.get("status"), parsedStatus));
			}
			if (periodStart != null) {
				parts.add(cb.greaterThanOrEqualTo(root.get("periodEnd"), periodStart));
			}
			if (periodEnd != null) {
				parts.add(cb.lessThanOrEqualTo(root.get("periodStart"), periodEnd));
			}
			if (zoneLabel != null && !zoneLabel.isBlank()) {
				parts.add(cb.like(cb.lower(root.get("zoneLabel")),
						"%" + zoneLabel.trim().toLowerCase(Locale.ROOT) + "%"));
			}
			if (source != null && !source.isBlank()) {
				parts.add(cb.like(cb.lower(root.get("source")),
						"%" + source.trim().toLowerCase(Locale.ROOT) + "%"));
			}
			return cb.and(parts.toArray(new Predicate[0]));
		};
		return realisationRepository.findAll(spec, pageable).map(this::toRealisationView);
	}

	@Transactional(readOnly = true)
	public RealisationView getRealisation(AuthenticatedUser actor, UUID realisationId) {
		IndicatorRealisation realisation = realisationRepository.findById(realisationId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		requireIndicator(actor, realisation.getIndicator().getId());
		return toRealisationView(realisation);
	}

	@Transactional
	public RealisationView updateRealisation(AuthenticatedUser actor, UUID realisationId,
			UpdateRealisationRequest request, String ip, String userAgent) {
		IndicatorRealisation realisation = realisationRepository.findById(realisationId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Indicator indicator = requireIndicator(actor, realisation.getIndicator().getId());
		if (realisation.getStatus() == IndicatorRealisationStatus.VALIDATED) {
			throw new ConflictException("Une réalisation validée est immuable ; créez une correction "
					+ "ou une nouvelle réalisation après justification.");
		}
		BigDecimal requestedValue = request.value() != null ? request.value() : realisation.getValue();
		BigDecimal requestedNumerator = request.numerator() != null ? request.numerator() : realisation.getNumerator();
		BigDecimal requestedDenominator = request.denominator() != null ? request.denominator() : realisation.getDenominator();
		String requestedText = request.textValue() != null ? request.textValue() : realisation.getTextValue();
		boolean valueTouched = request.value() != null || request.numerator() != null || request.denominator() != null || request.textValue() != null;
		ResolvedRealisationValue resolved = valueTouched
				? resolveRealisationValue(indicator, request.value(), request.numerator(), request.denominator(), request.textValue())
				: new ResolvedRealisationValue(requestedValue, requestedNumerator, requestedDenominator, trimToNull(requestedText));
		LocalDate newStart = request.periodStart() == null ? realisation.getPeriodStart() : request.periodStart();
		LocalDate newEnd = request.periodEnd() == null ? realisation.getPeriodEnd() : request.periodEnd();
		validatePeriod(newStart, newEnd, "periodStart", "periodEnd");
		requireMeasurablePeriod(indicator, newStart, newEnd);
		IndicatorDisaggregation newDisaggregation = realisation.getDisaggregation();
		String newDisaggregationValue = realisation.getDisaggregationValue();
		if (request.disaggregationId() != null || request.disaggregationValue() != null) {
			newDisaggregation = resolveDisaggregation(indicator, request.disaggregationId(),
					request.disaggregationValue(), "disaggregation");
			newDisaggregationValue = trimToNull(request.disaggregationValue());
		}
		String newZone = request.zoneLabel() == null ? realisation.getZoneLabel() : trimToNull(request.zoneLabel());
		ensureNoRealisationOverlap(indicator, realisation.getId(), newStart, newEnd, newDisaggregation,
				newDisaggregationValue, newZone);

		String oldDetails = "value=" + realisation.getValue() + "; period=" + realisation.getPeriodStart() + "/"
				+ realisation.getPeriodEnd() + "; status=" + realisation.getStatus().name();
		realisation.setValue(resolved.value());
		realisation.setNumerator(resolved.numerator());
		realisation.setDenominator(resolved.denominator());
		realisation.setTextValue(resolved.textValue());
		realisation.setPeriodStart(newStart);
		realisation.setPeriodEnd(newEnd);
		if (request.source() != null) {
			realisation.setSource(trimToNull(request.source()));
		}
		if (request.justification() != null) {
			realisation.setJustification(trimToNull(request.justification()));
		}
		if (request.zoneLabel() != null) {
			realisation.setZoneLabel(newZone);
		}
		realisation.setDisaggregation(newDisaggregation);
		realisation.setDisaggregationValue(newDisaggregationValue);
		realisation.setStatus(IndicatorRealisationStatus.SUBMITTED);
		realisation.setSubmittedBy(requireActor(actor));
		realisation.setSubmittedAt(Instant.now());
		realisation.setValidatedBy(null);
		realisation.setValidatedAt(null);
		realisation.setRejectedAt(null);
		realisation.setRejectionReason(null);
		realisationRepository.save(realisation);
		recordHistory(indicator, realisation.getId(), null, "INDICATOR_REALISATION_CORRECTED", requireActor(actor),
				oldDetails + " -> value=" + resolved.value() + "; period=" + newStart + "/" + newEnd);
		audit(actor, "INDICATOR_REALISATION_CORRECTED", indicator.getId(), ip, userAgent);
		notifications.submitted(realisation, actor.userId(), true);
		return toRealisationView(realisation);
	}

	@Transactional
	public RealisationView validateRealisation(AuthenticatedUser actor, UUID realisationId, String ip,
			String userAgent) {
		IndicatorRealisation realisation = realisationRepository.findById(realisationId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Indicator indicator = requireIndicator(actor, realisation.getIndicator().getId());
		if (realisation.getStatus() != IndicatorRealisationStatus.SUBMITTED) {
			throw new ConflictException("Seule une réalisation soumise peut être validée.");
		}
		User actorUser = requireActor(actor);
		ensureNotSubmitter(realisation, actorUser, "valider");
		realisation.setStatus(IndicatorRealisationStatus.VALIDATED);
		realisation.setValidatedBy(actorUser);
		realisation.setValidatedAt(Instant.now());
		realisation.setRejectedAt(null);
		realisation.setRejectionReason(null);
		realisationRepository.save(realisation);
		recordHistory(indicator, realisation.getId(), null, "INDICATOR_REALISATION_VALIDATED", actorUser, null);
		audit(actor, "INDICATOR_REALISATION_VALIDATED", indicator.getId(), ip, userAgent);
		notifications.validated(realisation, actor.userId());
		return toRealisationView(realisation);
	}

	@Transactional
	public RealisationView rejectRealisation(AuthenticatedUser actor, UUID realisationId,
			RejectRealisationRequest request, String ip, String userAgent) {
		IndicatorRealisation realisation = realisationRepository.findById(realisationId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Indicator indicator = requireIndicator(actor, realisation.getIndicator().getId());
		if (realisation.getStatus() != IndicatorRealisationStatus.SUBMITTED) {
			throw new ConflictException("Seule une réalisation soumise peut être rejetée.");
		}
		if (request == null || request.reason() == null || request.reason().isBlank()) {
			throw new ValidationException("reason", "motif requis");
		}
		User actorUser = requireActor(actor);
		ensureNotSubmitter(realisation, actorUser, "rejeter");
		realisation.setStatus(IndicatorRealisationStatus.REJECTED);
		realisation.setValidatedBy(actorUser);
		realisation.setValidatedAt(null);
		realisation.setRejectedAt(Instant.now());
		realisation.setRejectionReason(request.reason().trim());
		realisationRepository.save(realisation);
		recordHistory(indicator, realisation.getId(), null, "INDICATOR_REALISATION_REJECTED", actorUser,
				request.reason().trim());
		audit(actor, "INDICATOR_REALISATION_REJECTED", indicator.getId(), ip, userAgent);
		notifications.rejected(realisation, actor.userId(), request.reason().trim());
		return toRealisationView(realisation);
	}

	// -------------------------------------------------------------------------
	// Calculs et statistiques
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public PerformanceView performance(AuthenticatedUser actor, UUID indicatorId, LocalDate periodStart,
			LocalDate periodEnd, UUID disaggregationId, String disaggregationValue) {
		Indicator indicator = requireIndicator(actor, indicatorId);
		if (periodStart != null && periodEnd != null && periodEnd.isBefore(periodStart)) {
			throw new ValidationException("periodEnd", "doit être >= periodStart");
		}
		IndicatorTarget target = findTarget(indicator, periodStart, periodEnd, disaggregationId,
				disaggregationValue);
		return buildPerformance(indicator, periodStart, periodEnd, disaggregationId, disaggregationValue, target);
	}

	@Transactional
	public PerformanceView recalculate(AuthenticatedUser actor, UUID indicatorId, LocalDate periodStart,
			LocalDate periodEnd, UUID disaggregationId, String disaggregationValue, String ip, String userAgent) {
		PerformanceView performance = performance(actor, indicatorId, periodStart, periodEnd, disaggregationId,
				disaggregationValue);
		recordHistory(requireIndicator(actor, indicatorId), null, null, "INDICATOR_RECALCULATED",
				requireActor(actor), "status=" + performance.status() + "; rate=" + performance.achievementRate());
		audit(actor, "INDICATOR_RECALCULATED", indicatorId, ip, userAgent);
		return performance;
	}

	@Transactional(readOnly = true)
	public IndicatorStatisticsView statistics(AuthenticatedUser actor, UUID indicatorId, LocalDate periodStart,
			LocalDate periodEnd, UUID disaggregationId, String disaggregationValue) {
		Indicator indicator = requireIndicator(actor, indicatorId);
		PerformanceView overall = performance(actor, indicatorId, periodStart, periodEnd, disaggregationId,
				disaggregationValue);
		List<PerformanceView> byPeriod = new ArrayList<>();
		for (IndicatorTarget target : targetRepository.findByIndicatorIdOrderByPeriodStartAsc(indicatorId)) {
			if (!target.isActive()) {
				continue;
			}
			if (!matchesDisaggregationFilter(target, disaggregationId, disaggregationValue)) {
				continue;
			}
			byPeriod.add(buildPerformance(indicator, target.getPeriodStart(), target.getPeriodEnd(),
					target.getDisaggregation() == null ? null : target.getDisaggregation().getId(),
					target.getDisaggregationValue(), target));
		}
		List<DisaggregationStatView> byDisaggregation = buildDisaggregationStats(indicator, periodStart, periodEnd);
		return new IndicatorStatisticsView(indicator.getId(), indicator.getUnit(),
				indicator.getDirection().name(), indicator.getCalculationMethod(), indicator.getBaseline(), overall,
				byPeriod, byDisaggregation);
	}

	@Transactional(readOnly = true)
	public AggregateStatisticsView aggregateStatistics(AuthenticatedUser actor, List<UUID> indicatorIds,
			LocalDate periodStart, LocalDate periodEnd) {
		if (indicatorIds == null || indicatorIds.isEmpty()) {
			throw new ValidationException("indicatorIds", "au moins un indicateur est requis");
		}
		if (periodStart != null && periodEnd != null && periodEnd.isBefore(periodStart)) {
			throw new ValidationException("periodEnd", "doit être >= periodStart");
		}
		List<Indicator> indicators = new ArrayList<>();
		for (UUID id : new LinkedHashSet<>(indicatorIds)) {
			indicators.add(requireIndicator(actor, id));
		}
		Set<UUID> projects = new LinkedHashSet<>();
		Set<String> units = new LinkedHashSet<>();
		Set<String> directions = new LinkedHashSet<>();
		Set<String> methods = new LinkedHashSet<>();
		for (Indicator indicator : indicators) {
			projects.add(indicator.getProject().getId());
			units.add(normalize(indicator.getUnit()));
			directions.add(indicator.getDirection().name());
			methods.add(normalize(indicator.getCalculationMethod()));
		}
		if (projects.size() > 1) {
			throw new ValidationException("indicatorIds", "les indicateurs doivent appartenir au même projet");
		}
		if (units.size() > 1) {
			throw new ValidationException("indicatorIds", "unités incompatibles entre indicateurs");
		}
		if (directions.size() > 1) {
			throw new ValidationException("indicatorIds", "directions incompatibles entre indicateurs");
		}
		if (methods.size() > 1) {
			throw new ValidationException("indicatorIds", "méthodes de calcul incompatibles entre indicateurs");
		}
		BigDecimal realised = BigDecimal.ZERO;
		BigDecimal targetSum = BigDecimal.ZERO;
		boolean allTargets = true;
		for (Indicator indicator : indicators) {
			PerformanceView performance = performance(actor, indicator.getId(), periodStart, periodEnd, null, null);
			realised = realised.add(performance.validatedRealisation());
			if (performance.target() == null) {
				allTargets = false;
			} else {
				targetSum = targetSum.add(performance.target());
			}
		}
		BigDecimal target = allTargets ? targetSum : null;
		Indicator first = indicators.get(0);
		BigDecimal rate = achievementRate(first, realised, target);
		BigDecimal gap = target == null ? null : realised.subtract(target);
		String status = rate == null ? "N/A" : "CALCULATED";
		return new AggregateStatisticsView(first.getProject().getId(), first.getUnit(),
				first.getDirection().name(), first.getCalculationMethod(), periodStart, periodEnd, indicators.size(),
				realised, target, rate, gap, status);
	}

	@Transactional(readOnly = true)
	public List<IndicatorHistoryView> history(AuthenticatedUser actor, UUID indicatorId) {
		requireIndicator(actor, indicatorId);
		return historyRepository.findByIndicatorIdOrderByOccurredAtDesc(indicatorId).stream()
				.map(this::toHistoryView).toList();
	}

	@Transactional(readOnly = true)
	public List<UUID> listResultIds(AuthenticatedUser actor, UUID indicatorId) {
		requireIndicator(actor, indicatorId);
		return resultLinkRepository.findResultIds(indicatorId);
	}

	// -------------------------------------------------------------------------
	// Moteur de calcul
	// -------------------------------------------------------------------------

	private PerformanceView buildPerformance(Indicator indicator, LocalDate periodStart, LocalDate periodEnd,
			UUID disaggregationId, String disaggregationValue, IndicatorTarget target) {
		List<IndicatorRealisation> periodValidated = realisationRepository
				.findByIndicatorIdAndStatus(indicator.getId(), IndicatorRealisationStatus.VALIDATED).stream()
				.filter(realisation -> matchesPeriod(realisation, periodStart, periodEnd))
				.toList();
		List<IndicatorRealisation> validated;
		if (hasDisaggregationFilter(disaggregationId, disaggregationValue)) {
			validated = periodValidated.stream()
					.filter(realisation -> matchesDisaggregationFilter(realisation, disaggregationId,
							disaggregationValue))
					.toList();
		} else {
			// B21 : le total global ne prend en compte que les réalisations globales
			// (non désagrégées) validées. Les réalisations ventilées servent
			// à l'analyse par dimension et ne sont jamais additionnées au total.
			validated = periodValidated.stream()
					.filter(IndicatorService::isNotDisaggregated)
					.toList();
		}
		BigDecimal realised = aggregate(validated, indicator.getCalculationMethod());
		long validatedCount = validated.size();
		if (indicator.isAutomatic()) {
			// Valeur calculée depuis sa source : les mesures saisies ne comptent pas.
			IndicatorSourceCalculator.Computed computed = sourceCalculator.compute(indicator, periodStart, periodEnd);
			realised = computed.value();
			validatedCount = computed.records();
		}
		BigDecimal targetValue = target == null ? null : target.getTargetValue();
		BigDecimal rate = achievementRate(indicator, realised, targetValue);
		BigDecimal gap = targetValue == null ? null : realised.subtract(targetValue);
		BigDecimal progression = progression(indicator, realised, targetValue);
		Boolean favourable = targetValue == null ? null
				: (indicator.getDirection() == IndicatorDirection.DECREASE
						? realised.compareTo(targetValue) <= 0
						: realised.compareTo(targetValue) >= 0);
		String status = rate == null ? "N/A" : "CALCULATED";
		String period = target == null ? periodLabel(periodStart, periodEnd, null)
				: periodLabel(target.getPeriodStart(), target.getPeriodEnd(), target.getPeriodType());
		return new PerformanceView(indicator.getId(), period, realised, targetValue, rate, gap, status, progression,
				indicator.getBaseline(), indicator.getDirection().name(), indicator.getUnit(),
				target == null ? periodStart : target.getPeriodStart(),
				target == null ? periodEnd : target.getPeriodEnd(), validatedCount, favourable);
	}

	private BigDecimal aggregate(List<IndicatorRealisation> realisations, String calculationMethod) {
		List<BigDecimal> values = realisations.stream().map(IndicatorRealisation::getValue)
				.filter(v -> v != null).toList();
		if (values.isEmpty()) {
			return BigDecimal.ZERO;
		}
		String method = normalize(calculationMethod);
		return switch (method) {
			case "average_validated" -> values.stream()
					.reduce(BigDecimal.ZERO, BigDecimal::add)
					.divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
			case "last_validated" -> realisations.stream()
					.filter(r -> r.getValue() != null)
					.max(Comparator
							.comparing(IndicatorRealisation::getPeriodEnd,
									Comparator.nullsFirst(Comparator.naturalOrder()))
							.thenComparing(IndicatorRealisation::getCreatedAt,
									Comparator.nullsFirst(Comparator.naturalOrder())))
					.map(IndicatorRealisation::getValue).orElse(BigDecimal.ZERO);
			case "count_validated" -> BigDecimal.valueOf(realisations.size());
			case "min_validated" -> values.stream().min(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
			case "max_validated" -> values.stream().max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
			default -> values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
		};
	}

	/**
	 * Taux d'atteinte directionnel : INCREASE = realise / cible * 100 ;
	 * DECREASE = cible / realise * 100 (une valeur basse est favorable). Une
	 * cible nulle ou absente renvoie N/A (aucune division par zero).
	 */
	private BigDecimal achievementRate(Indicator indicator, BigDecimal realised, BigDecimal target) {
		if (target == null || target.compareTo(BigDecimal.ZERO) == 0) {
			return null;
		}
		if (indicator.getDirection() == IndicatorDirection.DECREASE) {
			if (realised == null || realised.compareTo(BigDecimal.ZERO) <= 0) {
				return BigDecimal.valueOf(100).setScale(2, RoundingMode.HALF_UP);
			}
			return target.multiply(BigDecimal.valueOf(100)).divide(realised, 2, RoundingMode.HALF_UP);
		}
		BigDecimal safeRealised = realised == null ? BigDecimal.ZERO : realised;
		return safeRealised.multiply(BigDecimal.valueOf(100)).divide(target, 2, RoundingMode.HALF_UP);
	}

	private BigDecimal progression(Indicator indicator, BigDecimal realised, BigDecimal target) {
		BigDecimal baseline = indicator.getBaseline();
		if (baseline == null || target == null || baseline.compareTo(target) == 0) {
			return null;
		}
		BigDecimal denominator = indicator.getDirection() == IndicatorDirection.DECREASE
				? baseline.subtract(target)
				: target.subtract(baseline);
		if (denominator.compareTo(BigDecimal.ZERO) == 0) {
			return null;
		}
		BigDecimal numerator = indicator.getDirection() == IndicatorDirection.DECREASE
				? baseline.subtract(realised)
				: realised.subtract(baseline);
		return numerator.multiply(BigDecimal.valueOf(100)).divide(denominator, 2, RoundingMode.HALF_UP);
	}

	private List<DisaggregationStatView> buildDisaggregationStats(Indicator indicator, LocalDate periodStart,
			LocalDate periodEnd) {
		List<IndicatorRealisation> validated = realisationRepository
				.findByIndicatorIdAndStatus(indicator.getId(), IndicatorRealisationStatus.VALIDATED).stream()
				.filter(realisation -> matchesPeriod(realisation, periodStart, periodEnd))
				.toList();
		Map<DisaggregationKey, List<IndicatorRealisation>> groups = new LinkedHashMap<>();
		for (IndicatorRealisation realisation : validated) {
			DisaggregationKey key = new DisaggregationKey(
					realisation.getDisaggregation() == null ? null : realisation.getDisaggregation().getId(),
					normalize(realisation.getDisaggregationValue()));
			groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(realisation);
		}
		List<DisaggregationStatView> stats = new ArrayList<>();
		for (Map.Entry<DisaggregationKey, List<IndicatorRealisation>> entry : groups.entrySet()) {
			DisaggregationKey key = entry.getKey();
			List<IndicatorRealisation> group = entry.getValue();
			BigDecimal realised = aggregate(group, indicator.getCalculationMethod());
			IndicatorTarget target = findTarget(indicator, periodStart, periodEnd, key.disaggregationId(),
					key.disaggregationValue());
			BigDecimal targetValue = target == null ? null : target.getTargetValue();
			BigDecimal rate = achievementRate(indicator, realised, targetValue);
			String dimension = null;
			if (key.disaggregationId() != null) {
				dimension = disaggregationRepository.findById(key.disaggregationId())
						.map(IndicatorDisaggregation::getDimension).orElse(null);
			}
			stats.add(new DisaggregationStatView(key.disaggregationId(), dimension, key.disaggregationValue(),
					realised, targetValue, rate, group.size()));
		}
		return stats;
	}

	// -------------------------------------------------------------------------
	// Helpers de validation et de mapping
	// -------------------------------------------------------------------------

	private Indicator requireIndicator(AuthenticatedUser actor, UUID id) {
		Indicator indicator = indicatorRepository.findById(id)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		scopeGuard.requireProject(actor.userId(), indicator.getProject().getId());
		return indicator;
	}

	private ProjectRef requireProject(AuthenticatedUser actor, UUID projectId) {
		scopeGuard.requireProject(actor.userId(), projectId);
		return projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private User requireActor(AuthenticatedUser actor) {
		return userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private User resolveManager(ProjectRef project, UUID managerId, String field) {
		if (managerId == null) {
			return null;
		}
		User user = userRepository.findById(managerId)
				.orElseThrow(() -> new ValidationException(field, "utilisateur introuvable"));
		if (user.getOrganization() == null
				|| !user.getOrganization().getId().equals(project.getOrganization().getId())) {
			throw new ValidationException(field, "utilisateur hors organisation du projet");
		}
		return user;
	}

	private IndicatorDisaggregation resolveDisaggregation(Indicator indicator, UUID disaggregationId,
			String disaggregationValue, String fieldPrefix) {
		if (disaggregationId == null) {
			if (disaggregationValue != null && !disaggregationValue.isBlank()) {
				throw new ValidationException(fieldPrefix + "Id", "requis lorsque la valeur est fournie");
			}
			return null;
		}
		IndicatorDisaggregation disaggregation = disaggregationRepository.findById(disaggregationId)
				.orElseThrow(() -> new ValidationException(fieldPrefix + "Id", "désagrégation introuvable"));
		if (!disaggregation.getIndicator().getId().equals(indicator.getId())) {
			throw new ValidationException(fieldPrefix + "Id", "désagrégation hors indicateur");
		}
		return disaggregation;
	}

	private void ensureUniqueDimension(Indicator indicator, UUID excludeId, String dimension) {
		for (IndicatorDisaggregation existing : disaggregationRepository.findByIndicatorId(indicator.getId())) {
			if (excludeId != null && excludeId.equals(existing.getId())) {
				continue;
			}
			if (normalize(existing.getDimension()).equals(normalize(dimension))) {
				throw new ConflictException("Une désagrégation existe déjà pour cette dimension.");
			}
		}
	}

	private void ensureNoTargetOverlap(Indicator indicator, UUID excludeId, String periodType, LocalDate start,
			LocalDate end, IndicatorDisaggregation disaggregation, String disaggregationValue) {
		for (IndicatorTarget target : targetRepository.findByIndicatorIdOrderByPeriodStartAsc(indicator.getId())) {
			if (!target.isActive() || (excludeId != null && excludeId.equals(target.getId()))) {
				continue;
			}
			if (!normalize(target.getPeriodType()).equals(normalize(periodType))) {
				continue;
			}
			if (!sameDisaggregation(target.getDisaggregation(), target.getDisaggregationValue(), disaggregation,
					disaggregationValue)) {
				continue;
			}
			if (overlaps(target.getPeriodStart(), target.getPeriodEnd(), start, end)) {
				throw new ConflictException("Chevauchement de période cible pour cette granularité et "
						+ "cette désagrégation.");
			}
		}
	}

	private void ensureNoRealisationOverlap(Indicator indicator, UUID excludeId, LocalDate start, LocalDate end,
			IndicatorDisaggregation disaggregation, String disaggregationValue, String zoneLabel) {
		for (IndicatorRealisation realisation : realisationRepository.findByIndicatorId(indicator.getId())) {
			if (excludeId != null && excludeId.equals(realisation.getId())) {
				continue;
			}
			if (realisation.getStatus() == IndicatorRealisationStatus.REJECTED) {
				continue;
			}
			if (realisation.getPeriodStart() == null || realisation.getPeriodEnd() == null) {
				continue;
			}
			if (!sameDisaggregation(realisation.getDisaggregation(), realisation.getDisaggregationValue(),
					disaggregation, disaggregationValue)) {
				continue;
			}
			if (!normalize(realisation.getZoneLabel()).equals(normalize(zoneLabel))) {
				continue;
			}
			if (overlaps(realisation.getPeriodStart(), realisation.getPeriodEnd(), start, end)) {
				throw new ConflictException("Une réalisation active existe déjà pour cette période, cette zone "
						+ "et cette désagrégation.");
			}
		}
	}

	private void ensureNotSubmitter(IndicatorRealisation realisation, User actor, String action) {
		if (realisation.getSubmittedBy() != null
				&& realisation.getSubmittedBy().getId().equals(actor.getId())) {
			throw new ConflictException("Séparation des tâches : le déclarant ne peut pas " + action
					+ " sa propre réalisation.");
		}
	}

	private void validatePeriod(LocalDate start, LocalDate end, String startField, String endField) {
		if (start == null || end == null) {
			throw new ValidationException(startField, "période requise (periodStart et periodEnd)");
		}
		if (end.isBefore(start)) {
			throw new ValidationException(endField, "doit être >= periodStart");
		}
	}

	private IndicatorTarget findTarget(Indicator indicator, LocalDate periodStart, LocalDate periodEnd,
			UUID disaggregationId, String disaggregationValue) {
		List<IndicatorTarget> candidates = targetRepository
				.findByIndicatorIdOrderByPeriodStartAsc(indicator.getId()).stream()
				.filter(IndicatorTarget::isActive)
				.filter(target -> matchesDisaggregationFilter(target, disaggregationId, disaggregationValue))
				.toList();
		if (candidates.isEmpty()) {
			return null;
		}
		if (periodStart == null && periodEnd == null) {
			// Sans période demandée : la cible qui finit le plus tard ; à fin égale, la plus large
			// (cible du projet plutôt que cible annuelle de la dernière année).
			return candidates.stream()
					.max(Comparator.comparing(IndicatorTarget::getPeriodEnd,
							Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder()))
							.thenComparing(IndicatorTarget::getPeriodStart,
									Comparator.nullsFirst(Comparator.<LocalDate>reverseOrder())))
					.orElse(null);
		}
		for (IndicatorTarget target : candidates) {
			if (Objects.equals(target.getPeriodStart(), periodStart) && Objects.equals(target.getPeriodEnd(), periodEnd)) {
				return target;
			}
		}
		for (IndicatorTarget target : candidates) {
			if (matchesTarget(target, periodStart, periodEnd)) {
				return target;
			}
		}
		return null;
	}

	private boolean matchesDisaggregationFilter(IndicatorTarget target, UUID disaggregationId,
			String disaggregationValue) {
		return sameDisaggregation(target.getDisaggregation(), target.getDisaggregationValue(),
				disaggregationId == null ? null : findDisaggregation(disaggregationId), disaggregationValue);
	}

	private boolean matchesDisaggregationFilter(IndicatorRealisation realisation, UUID disaggregationId,
			String disaggregationValue) {
		return sameDisaggregation(realisation.getDisaggregation(), realisation.getDisaggregationValue(),
				disaggregationId == null ? null : findDisaggregation(disaggregationId), disaggregationValue);
	}

	private IndicatorDisaggregation findDisaggregation(UUID id) {
		return disaggregationRepository.findById(id).orElse(null);
	}

	private static boolean sameDisaggregation(IndicatorDisaggregation left, String leftValue,
			IndicatorDisaggregation right, String rightValue) {
		UUID leftId = left == null ? null : left.getId();
		UUID rightId = right == null ? null : right.getId();
		if (!Objects.equals(leftId, rightId)) {
			return false;
		}
		return normalize(leftValue).equals(normalize(rightValue));
	}

	private record ResolvedRealisationValue(BigDecimal value, BigDecimal numerator, BigDecimal denominator, String textValue) {}

	private static String indicatorNature(String type) {
		String v = normalize(type);
		return switch (v) {
			case "quantitative", "quantity", "quantitatif", "number" -> "QUANTITATIVE";
			case "percentage", "percent", "pourcentage" -> "PERCENTAGE";
			case "ratio", "rate", "taux" -> "RATIO";
			case "qualitative", "qualitatif", "text", "texte" -> "QUALITATIVE";
			default -> "QUANTITATIVE";
		};
	}

	private static String normalizeIndicatorType(String value) {
		String v = trimToNull(value);
		if (v == null) return null;
		return switch (normalize(v)) {
			case "quantitative", "quantity", "quantitatif", "number" -> "QUANTITATIVE";
			case "percentage", "percent", "pourcentage" -> "PERCENTAGE";
			case "ratio", "rate", "taux" -> "RATIO";
			case "qualitative", "qualitatif", "text", "texte" -> "QUALITATIVE";
			default -> throw new ValidationException("type", "valeur invalide (QUANTITATIVE|PERCENTAGE|RATIO|QUALITATIVE)");
		};
	}

	private static String normalizeIndicatorLevel(String value) {
		String v = trimToNull(value);
		if (v == null) return null;
		return switch (normalize(v)) {
			case "impact" -> "IMPACT";
			case "outcome", "effet", "effect" -> "OUTCOME";
			case "output", "produit", "result", "resultat", "r\u00e9sultat" -> "OUTPUT";
			case "activity", "activite", "activit\u00e9" -> "ACTIVITY";
			default -> throw new ValidationException("level", "valeur invalide (IMPACT|OUTCOME|OUTPUT|ACTIVITY)");
		};
	}

	private static String normalizeIndicatorFrequency(String value) {
		String v = trimToNull(value);
		if (v == null) return null;
		return switch (normalize(v)) {
			case "monthly", "mensuel", "mensuelle" -> "MONTHLY";
			case "quarterly", "trimestriel", "trimestrielle" -> "QUARTERLY";
			case "semiannual", "semestriel", "semestrielle", "biannual" -> "SEMIANNUAL";
			case "annual", "annuel", "annuelle", "yearly" -> "ANNUAL";
			case "ad_hoc", "adhoc", "ponctuel", "ponctuelle" -> "AD_HOC";
			case "weekly", "hebdomadaire" -> "WEEKLY";
			default -> throw new ValidationException("frequency", "valeur invalide (MONTHLY|QUARTERLY|SEMIANNUAL|ANNUAL|AD_HOC|WEEKLY)");
		};
	}

	private static ResolvedRealisationValue resolveRealisationValue(Indicator indicator, BigDecimal value,
			BigDecimal numerator, BigDecimal denominator, String textValue) {
		String nature = indicatorNature(indicator.getType());
		String normalizedText = trimToNull(textValue);
		if ("QUALITATIVE".equals(nature)) {
			if (normalizedText == null) {
				throw new ValidationException("textValue", "requis pour un indicateur qualitatif");
			}
			return new ResolvedRealisationValue(null, null, null, normalizedText);
		}
		if ("RATIO".equals(nature) || "PERCENTAGE".equals(nature)) {
			if (numerator != null || denominator != null) {
				if (numerator == null) throw new ValidationException("numerator", "requis");
				if (denominator == null || denominator.compareTo(BigDecimal.ZERO) <= 0)
					throw new ValidationException("denominator", "doit etre > 0");
				BigDecimal factor = "PERCENTAGE".equals(nature) ? BigDecimal.valueOf(100) : BigDecimal.ONE;
				BigDecimal computed = numerator.multiply(factor).divide(denominator, 4, RoundingMode.HALF_UP);
				return new ResolvedRealisationValue(computed, numerator, denominator, null);
			}
		}
		if (value == null) {
			throw new ValidationException("value", "requis");
		}
		if ("PERCENTAGE".equals(nature) && (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0)) {
			throw new ValidationException("value", "doit etre compris entre 0 et 100 pour un pourcentage");
		}
		return new ResolvedRealisationValue(value, numerator, denominator, null);
	}

	private static boolean hasDisaggregationFilter(UUID disaggregationId, String disaggregationValue) {
		return disaggregationId != null || (disaggregationValue != null && !disaggregationValue.isBlank());
	}

	private static boolean isNotDisaggregated(IndicatorRealisation realisation) {
		return realisation.getDisaggregation() == null
				&& (realisation.getDisaggregationValue() == null || realisation.getDisaggregationValue().isBlank());
	}

	private static boolean matchesPeriod(IndicatorRealisation realisation, LocalDate start, LocalDate end) {
		if (start == null && end == null) {
			return true;
		}
		if (realisation.getPeriodStart() == null || realisation.getPeriodEnd() == null) {
			return false;
		}
		return (start == null || !realisation.getPeriodEnd().isBefore(start))
				&& (end == null || !realisation.getPeriodStart().isAfter(end));
	}

	private static boolean matchesTarget(IndicatorTarget target, LocalDate start, LocalDate end) {
		if (start == null && end == null) {
			return true;
		}
		return (start == null || !target.getPeriodEnd().isBefore(start))
				&& (end == null || !target.getPeriodStart().isAfter(end));
	}

	private static boolean overlaps(LocalDate aStart, LocalDate aEnd, LocalDate bStart, LocalDate bEnd) {
		return !aEnd.isBefore(bStart) && !bEnd.isBefore(aStart);
	}

	private static String periodLabel(LocalDate start, LocalDate end, String periodType) {
		if (start == null || end == null) {
			return null;
		}
		if (periodType != null) {
			String type = periodType.trim().toUpperCase(Locale.ROOT);
			if ("YEAR".equals(type) && start.getMonthValue() == 1 && start.getDayOfMonth() == 1
					&& end.getMonthValue() == 12 && end.getDayOfMonth() == 31
					&& start.getYear() == end.getYear()) {
				return String.valueOf(start.getYear());
			}
			if ("MONTH".equals(type) && start.getYear() == end.getYear()
					&& start.getMonthValue() == end.getMonthValue()) {
				return YearMonth.from(start).toString();
			}
			if ("QUARTER".equals(type) && start.getYear() == end.getYear()) {
				int quarter = ((start.getMonthValue() - 1) / 3) + 1;
				return start.getYear() + "-Q" + quarter;
			}
		}
		return start + "/" + end;
	}

	private static String resolveCalculationMethod(String calculationMethod) {
		String method = calculationMethod == null || calculationMethod.isBlank() ? "SUM_VALIDATED"
				: calculationMethod.trim().toUpperCase(Locale.ROOT);
		if (!CALCULATION_METHODS.contains(method)) {
			throw new ValidationException("calculationMethod", "méthode de calcul non supportée : " + method);
		}
		return method;
	}

	private static IndicatorDirection parseDirection(String value) {
		try {
			return IndicatorDirection.valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (Exception exception) {
			throw new ValidationException("direction", "INCREASE ou DECREASE attendu");
		}
	}

	private static IndicatorStatus parseStatus(String value) {
		try {
			return IndicatorStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (Exception exception) {
			throw new ValidationException("status", "ACTIVE, INACTIVE ou ARCHIVED attendu");
		}
	}

	private static IndicatorRealisationStatus parseRealisationStatus(String value) {
		try {
			return IndicatorRealisationStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (Exception exception) {
			throw new ValidationException("status", "DRAFT, SUBMITTED, VALIDATED ou REJECTED attendu");
		}
	}

	private static String requireNonBlank(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new ValidationException(field, "ne peut pas être vide");
		}
		return value.trim();
	}

	private static String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private static String normalize(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
	}

	private void recordHistory(Indicator indicator, UUID realisationId, UUID targetId, String action, User actor,
			String details) {
		historyRepository.save(new IndicatorHistory(indicator, realisationId, targetId, action, actor, details));
	}

	private void audit(AuthenticatedUser actor, String action, UUID entityId, String ip, String userAgent) {
		auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null,
				"INDICATOR", entityId.toString(), null, null, ip, userAgent);
	}

	private IndicatorListItem toListItem(Indicator indicator) {
		return new IndicatorListItem(indicator.getId(), indicator.getProject().getId(), indicator.getCode(),
				indicator.getTitle(), indicator.getType(), indicator.getLevel(), indicator.getUnit(),
				indicator.getFrequency(), indicator.getStatus().name(),
				indicator.getManager() == null ? null : indicator.getManager().getId(), indicator.isActive());
	}

	private IndicatorView toView(Indicator indicator) {
		return new IndicatorView(indicator.getId(), indicator.getProject().getId(), indicator.getCode(),
				indicator.getTitle(), indicator.getDefinition(), indicator.getType(), indicator.getLevel(),
				indicator.getUnit(), indicator.getBaseline(), indicator.getBaselineDate(), indicator.getFrequency(),
				indicator.getDirection().name(), indicator.getCalculationMethod(),
				indicator.getCalculationVersion(), indicator.getSource(), indicator.getMeansOfVerification(),
				indicator.getManager() == null ? null : indicator.getManager().getId(),
				displayName(indicator.getManager()), indicator.getStatus().name(), indicator.isActive(),
				indicator.getCreatedAt(), indicator.getUpdatedAt(), indicator.getVersion(),
				indicator.getDataSource(), indicator.getSourceActivityId(),
				sourceCalculator.activity(indicator.getSourceActivityId())
						.map(IndicatorSourceCalculator.ActivityInfo::name).orElse(null),
				indicator.getSourceInterventionType(), indicator.isAutomatic());
	}

	private static final Set<String> DATA_SOURCES = Set.of("MANUAL", "BENEFICIARIES", "ACTIVITY_PROGRESS");

	/**
	 * Source des données : un indicateur automatique compte ce que le système connaît déjà, dans
	 * une unité cohérente avec sa source.
	 */
	private void applySource(Indicator indicator, String rawSource, UUID activityId, String rawType) {
		String source = rawSource == null ? "MANUAL" : rawSource.trim().toUpperCase(java.util.Locale.ROOT);
		if (!DATA_SOURCES.contains(source)) {
			throw new ValidationException("dataSource", "Source inconnue : saisie manuelle, bénéficiaires ou avancement.");
		}
		String type = trimToNull(rawType);
		UUID activity = activityId;
		if ("MANUAL".equals(source)) {
			activity = null;
			type = null;
		} else if (!"QUANTITATIVE".equals(indicator.getType())) {
			throw new ValidationException("dataSource",
					"Seul un indicateur quantitatif peut être calculé automatiquement.");
		}
		if (activity != null) {
			IndicatorSourceCalculator.ActivityInfo info = sourceCalculator.activity(activity)
					.filter(item -> item.projectId().equals(indicator.getProject().getId()))
					.orElseThrow(() -> new ValidationException("sourceActivityId", "Activité introuvable dans ce projet."));
			if ("ACTIVITY_PROGRESS".equals(source) && info.unit() != null && indicator.getUnit() != null
					&& !info.unit().equalsIgnoreCase(indicator.getUnit())) {
				throw new ValidationException("sourceActivityId", "L'activité « " + info.name() + " » se mesure en « "
						+ info.unit() + " » : l'indicateur doit avoir la même unité (actuellement « "
						+ indicator.getUnit() + " »).");
			}
		}
		if ("ACTIVITY_PROGRESS".equals(source)) {
			if (activity == null) {
				throw new ValidationException("sourceActivityId", "Choisissez l'activité dont l'avancement est compté.");
			}
			type = null;
		}
		indicator.setDataSource(source);
		indicator.setSourceActivityId(activity);
		indicator.setSourceInterventionType(type);
	}

	private TargetView toTargetView(IndicatorTarget target) {
		return new TargetView(target.getId(), target.getIndicator().getId(), target.getPeriodType(),
				target.getPeriodStart(), target.getPeriodEnd(), target.getTargetValue(),
				target.getDisaggregation() == null ? null : target.getDisaggregation().getId(),
				target.getDisaggregationValue(), target.isActive());
	}

	private RealisationView toRealisationView(IndicatorRealisation realisation) {
		return new RealisationView(realisation.getId(), realisation.getIndicator().getId(), realisation.getValue(),
				realisation.getPeriodStart(), realisation.getPeriodEnd(), realisation.getStatus().name(),
				realisation.getSource(), realisation.getJustification(), realisation.isManual(),
				realisation.getZoneLabel(),
				realisation.getDisaggregation() == null ? null : realisation.getDisaggregation().getId(),
				realisation.getDisaggregationValue(),
				realisation.getSubmittedBy() == null ? null : realisation.getSubmittedBy().getId(),
				realisation.getValidatedBy() == null ? null : realisation.getValidatedBy().getId(),
				realisation.getRejectionReason(), realisation.getSubmittedAt(), realisation.getValidatedAt(),
				realisation.getRejectedAt(), realisation.getCreatedAt(), realisation.getUpdatedAt(),
				realisation.getNumerator(), realisation.getDenominator(), realisation.getTextValue());
	}

	private DisaggregationView toDisaggregationView(IndicatorDisaggregation disaggregation) {
		return new DisaggregationView(disaggregation.getId(), disaggregation.getIndicator().getId(),
				disaggregation.getDimension(), disaggregation.getValuesJson());
	}

	private IndicatorHistoryView toHistoryView(IndicatorHistory history) {
		return new IndicatorHistoryView(history.getId(), history.getIndicator().getId(), history.getRealisationId(),
				history.getTargetId(), history.getAction(),
				history.getActor() == null ? null : history.getActor().getId(),
				displayName(history.getActor()), history.getDetails(), history.getOccurredAt());
	}

	private static String displayName(User user) {
		if (user == null) {
			return null;
		}
		String firstName = user.getFirstName() == null ? "" : user.getFirstName().trim();
		String lastName = user.getLastName() == null ? "" : user.getLastName().trim();
		String full = (firstName + " " + lastName).trim();
		return full.isEmpty() ? user.getEmail() : full;
	}

	private record DisaggregationKey(UUID disaggregationId, String disaggregationValue) {
	}
}
