// Service applicatif chaine financiere (topo frontend, lot 5A : B31-B36).
package com.ong.se.project.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.transversal.application.NotificationInboxService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.api.dto.FinanceBudgetLineView;
import com.ong.se.project.api.dto.FinanceCommitmentRequest;
import com.ong.se.project.api.dto.FinanceCommitmentStatusRequest;
import com.ong.se.project.api.dto.FinanceCommitmentView;
import com.ong.se.project.api.dto.FinanceConventionRequest;
import com.ong.se.project.api.dto.FinanceConventionView;
import com.ong.se.project.api.dto.FinanceData;
import com.ong.se.project.api.dto.FinanceEventView;
import com.ong.se.project.api.dto.FinanceExpenseDecisionRequest;
import com.ong.se.project.api.dto.FinanceExpenseRequest;
import com.ong.se.project.api.dto.FinanceExpenseView;
import com.ong.se.project.api.dto.FinanceLineRequest;
import com.ong.se.project.api.dto.FinanceReallocationRequest;
import com.ong.se.project.api.dto.FinanceReallocationView;
import com.ong.se.project.api.dto.FinanceOverviewView;
import com.ong.se.project.api.dto.FinanceTrancheRequest;
import com.ong.se.project.api.dto.FinanceTrancheView;
import com.ong.se.project.domain.BudgetLine;
import com.ong.se.project.domain.Donor;
import com.ong.se.project.domain.FinanceCommitment;
import com.ong.se.project.domain.FinanceConvention;
import com.ong.se.project.domain.FinanceEvent;
import com.ong.se.project.domain.FinanceExpense;
import com.ong.se.project.domain.FinanceReallocation;
import com.ong.se.project.domain.FinanceTranche;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.BudgetLineRepository;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.project.infrastructure.FinanceCommitmentRepository;
import com.ong.se.project.infrastructure.FinanceConventionRepository;
import com.ong.se.project.infrastructure.FinanceEventRepository;
import com.ong.se.project.infrastructure.FinanceExpenseRepository;
import com.ong.se.project.infrastructure.FinanceReallocationRepository;
import com.ong.se.project.infrastructure.FinanceTrancheRepository;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectComponentRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectSubcomponentRepository;

/** Figures de liquidite d'une ligne : budget, engage, depense, en attente, disponible, taux. */
record FinanceLineFigures(BigDecimal budget, BigDecimal committed, BigDecimal spent, BigDecimal pending,
		BigDecimal available, BigDecimal rate) {
}

@Service
public class FinanceService {
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
	private static final BigDecimal ZERO = BigDecimal.ZERO;
	private static final BigDecimal EPSILON = new BigDecimal("0.005");
	private static final Set<String> BUDGET_CATEGORIES = Set.of("personnel", "equipment", "training", "services", "travel",
			"operations", "indirect", "other");
	private static final Set<String> COMMITMENT_STATUSES = Set.of("open", "settled", "cancelled");
	private static final Set<String> EXPENSE_STATUSES = Set.of("recorded", "validated", "rejected");

	private final BudgetLineRepository budgetLineRepository;
	private final ProjectRefRepository projectRepository;
	private final ProjectComponentRepository componentRepository;
	private final ProjectSubcomponentRepository subcomponentRepository;
	private final ProjectActivityRepository activityRepository;
	private final DonorRepository donorRepository;
	private final FinanceConventionRepository conventionRepository;
	private final FinanceTrancheRepository trancheRepository;
	private final FinanceEventRepository eventRepository;
	private final FinanceCommitmentRepository commitmentRepository;
	private final FinanceExpenseRepository expenseRepository;
	private final FinanceReallocationRepository reallocationRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;
	private final UserRepository userRepository;
	private final NotificationInboxService notificationInboxService;

	public FinanceService(BudgetLineRepository budgetLineRepository, ProjectRefRepository projectRepository,
			ProjectComponentRepository componentRepository, ProjectSubcomponentRepository subcomponentRepository,
			ProjectActivityRepository activityRepository, DonorRepository donorRepository,
			FinanceConventionRepository conventionRepository, FinanceTrancheRepository trancheRepository,
			FinanceEventRepository eventRepository, FinanceCommitmentRepository commitmentRepository,
			FinanceExpenseRepository expenseRepository, FinanceReallocationRepository reallocationRepository,
			ScopeGuard scopeGuard, AuditService auditService, UserRepository userRepository,
			NotificationInboxService notificationInboxService) {
		this.budgetLineRepository = budgetLineRepository;
		this.projectRepository = projectRepository;
		this.componentRepository = componentRepository;
		this.subcomponentRepository = subcomponentRepository;
		this.activityRepository = activityRepository;
		this.donorRepository = donorRepository;
		this.conventionRepository = conventionRepository;
		this.trancheRepository = trancheRepository;
		this.eventRepository = eventRepository;
		this.commitmentRepository = commitmentRepository;
		this.expenseRepository = expenseRepository;
		this.reallocationRepository = reallocationRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
		this.userRepository = userRepository;
		this.notificationInboxService = notificationInboxService;
	}

	// ------------------------------------------------------------------ lecture

	@Transactional(readOnly = true)
	public FinanceData getData(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		List<FinanceConvention> conventions = conventionRepository.findByProjectIdOrderByAgreementRefAsc(projectId);
		List<FinanceBudgetLineView> lines = budgetLineRepository.findByProjectIdOrderByCodeAsc(projectId).stream()
				.map(line -> FinanceBudgetLineView.of(line, historyFor(projectId, "BUDGET_LINE", line.getId()))).toList();
		List<FinanceCommitmentView> commitments = commitmentRepository.findByProjectIdOrderByDateDesc(projectId)
				.stream().map(this::toCommitmentView).toList();
		List<FinanceExpenseView> expenses = expenseRepository.findByProjectIdOrderByDateDesc(projectId)
				.stream().map(this::toExpenseView).toList();
		List<FinanceConventionView> funders = conventions.stream().map(this::toConventionView).toList();
		return new FinanceData(funders, lines, commitments, expenses);
	}

	@Transactional(readOnly = true)
	public List<FinanceConventionView> listFunders(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return conventionRepository.findByProjectIdOrderByAgreementRefAsc(projectId).stream().map(this::toConventionView)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<FinanceBudgetLineView> listLines(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return budgetLineRepository.findByProjectIdOrderByCodeAsc(projectId).stream()
				.map(line -> FinanceBudgetLineView.of(line, historyFor(projectId, "BUDGET_LINE", line.getId()))).toList();
	}

	@Transactional(readOnly = true)
	public List<FinanceReallocationView> listReallocations(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return reallocationRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream().map(this::toReallocationView)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<FinanceCommitmentView> listCommitments(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return commitmentRepository.findByProjectIdOrderByDateDesc(projectId).stream().map(this::toCommitmentView).toList();
	}

	@Transactional(readOnly = true)
	public List<FinanceExpenseView> listExpenses(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return expenseRepository.findByProjectIdOrderByDateDesc(projectId).stream().map(this::toExpenseView).toList();
	}

	// ------------------------------------------------------------------ conventions

	@Transactional
	public FinanceConventionView createConvention(AuthenticatedUser actor, UUID projectId,
			FinanceConventionRequest request, String ip, String userAgent) {
		requireProject(actor, projectId);
		ProjectRef project = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		UUID donorId = parseUuid(request.referenceId());
		if (donorId == null) {
			throw new ValidationException("referenceId", "bailleur requis");
		}
		Donor donor = donorRepository.findByIdAndOrganizationId(donorId, project.getOrganization().getId())
				.orElseThrow(() -> new NotFoundException("Bailleur introuvable."));
		String agreementRef = requireText(request.agreementRef(), "agreementRef");
		BigDecimal amount = requirePositive(request.amount(), "amount");
		String currency = normalizeCurrency(request.currency(), project.getCurrency());
		LocalDate startDate = requireDate(request.startDate(), "startDate");
		LocalDate endDate = requireDate(request.endDate(), "endDate");
		if (endDate.isBefore(startDate)) {
			throw new ValidationException("endDate", "la date de fin doit etre >= date de debut");
		}
		List<FinanceTrancheRequest> tranches = request.tranches() == null ? List.of() : request.tranches();
		BigDecimal trancheTotal = BigDecimal.ZERO;
		for (FinanceTrancheRequest tranche : tranches) {
			trancheTotal = trancheTotal.add(requirePositive(tranche.getAmount(), "tranches.amount"));
		}
		if (trancheTotal.compareTo(amount) > 0) {
			throw new ValidationException("tranches", "la somme des tranches depasse le montant de la convention");
		}
		FinanceConvention convention = new FinanceConvention(project, donor, agreementRef, amount, currency, startDate, endDate);
		convention.setCreatedBy(actor.userId());
		convention = conventionRepository.save(convention);
		replaceTranches(convention, tranches);
		audit(actor, projectId, "FINANCE_CONVENTION_CREATED", "FinanceConvention", convention.getId().toString(), null, ip,
				userAgent);
		return toConventionView(convention);
	}

	@Transactional
	public FinanceConventionView updateConvention(AuthenticatedUser actor, UUID projectId, UUID funderId,
			FinanceConventionRequest request, String ifMatch, String ip, String userAgent) {
		requireProject(actor, projectId);
		FinanceConvention convention = conventionRepository.findByIdAndProjectId(funderId, projectId)
				.orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		requireMatchingVersion(convention.getVersion(), ifMatch);
		String agreementRef = requireText(request.agreementRef(), "agreementRef");
		BigDecimal amount = requirePositive(request.amount(), "amount");
		String currency = normalizeCurrency(request.currency(), convention.getProject().getCurrency());
		LocalDate startDate = requireDate(request.startDate(), "startDate");
		LocalDate endDate = requireDate(request.endDate(), "endDate");
		if (endDate.isBefore(startDate)) {
			throw new ValidationException("endDate", "la date de fin doit etre >= date de debut");
		}
		List<FinanceTrancheRequest> tranches = request.tranches() == null ? List.of() : request.tranches();
		BigDecimal trancheTotal = BigDecimal.ZERO;
		for (FinanceTrancheRequest tranche : tranches) {
			trancheTotal = trancheTotal.add(requirePositive(tranche.getAmount(), "tranches.amount"));
		}
		if (trancheTotal.compareTo(amount) > 0) {
			throw new ValidationException("tranches", "la somme des tranches depasse le montant de la convention");
		}
		convention.setAgreementRef(agreementRef);
		convention.setAmount(amount);
		convention.setCurrency(currency);
		convention.setStartDate(startDate);
		convention.setEndDate(endDate);
		convention.setVersion(convention.getVersion() + 1);
		convention = conventionRepository.save(convention);
		replaceTranches(convention, tranches);
		audit(actor, projectId, "FINANCE_CONVENTION_UPDATED", "FinanceConvention", convention.getId().toString(), null, ip,
				userAgent);
		return toConventionView(convention);
	}

	// ------------------------------------------------------------------ lignes budgetaires

	@Transactional
	public FinanceBudgetLineView createLine(AuthenticatedUser actor, UUID projectId, FinanceLineRequest request, String ip,
			String userAgent) {
		requireProject(actor, projectId);
		ProjectRef project = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		String code = requireText(request.code(), "code");
		String label = requireText(request.label(), "label");
		String category = normalizeCategory(request.category());
		UUID structureId = parseUuid(request.structureId());
		if (structureId == null) {
			throw new ValidationException("structureId", "structure requise");
		}
		requireStructureInProject(structureId, projectId);
		UUID funderId = parseUuid(request.funderId());
		FinanceConvention funder = funderId == null ? null
				: conventionRepository.findByIdAndProjectId(funderId, projectId).orElseThrow(() -> new NotFoundException("Convention introuvable."));
		BigDecimal amount = requirePositive(request.amount(), "amount");
		String currency = normalizeCurrency(request.currency(), project.getCurrency());
		if (budgetLineRepository.existsByProjectIdAndCodeIgnoreCase(projectId, code)) {
			throw new ConflictException("Code budget deja existant");
		}
		BudgetLine line = new BudgetLine(project, code, label);
		line.setCategory(category);
		line.setStructureId(structureId);
		line.setConventionId(funder == null ? null : funder.getId());
		line.setPlannedAmount(amount);
		line.setCurrency(currency);
		line.setRevision(1);
		line.setCreatedBy(actor.userId());
		line = budgetLineRepository.save(line);
		audit(actor, projectId, "BUDGET_LINE_CREATED", "BudgetLine", line.getId().toString(), null, ip, userAgent);
		return FinanceBudgetLineView.of(line, historyFor(projectId, "BUDGET_LINE", line.getId()));
	}

	@Transactional
	public FinanceBudgetLineView updateLine(AuthenticatedUser actor, UUID projectId, UUID lineId,
			FinanceLineRequest request, String ifMatch, String ip, String userAgent) {
		requireProject(actor, projectId);
		BudgetLine line = budgetLineRepository.findById(lineId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		if (!line.getProject().getId().equals(projectId)) {
			throw new NotFoundException("Ressource introuvable.");
		}
		requireMatchingVersion(line.getRevision(), ifMatch);
		if (request.code() != null) {
			String code = requireText(request.code(), "code");
			if (budgetLineRepository.existsByProjectIdAndCodeIgnoreCase(projectId, code)
					&& !code.equalsIgnoreCase(line.getCode())) {
				throw new ConflictException("Code budget deja existant");
			}
			line.setCode(code);
		}
		if (request.label() != null) {
			line.setLabel(requireText(request.label(), "label"));
		}
		if (request.category() != null) {
			line.setCategory(normalizeCategory(request.category()));
		}
		if (request.structureId() != null) {
			UUID structureId = parseUuid(request.structureId());
			if (structureId == null) {
				throw new ValidationException("structureId", "structure requise");
			}
			requireStructureInProject(structureId, projectId);
			line.setStructureId(structureId);
		}
		if (request.funderId() != null) {
			line.setConventionId(parseUuid(request.funderId()));
		}
		BigDecimal plannedAmount = request.amount() == null ? line.getPlannedAmount() : request.amount();
		if (plannedAmount == null) {
			plannedAmount = BigDecimal.ZERO;
		}
		if (plannedAmount.compareTo(BigDecimal.ZERO) < 0) {
			throw new ValidationException("amount", "doit etre >= 0");
		}
		if (plannedAmount.compareTo(line.getPlannedAmount()) != 0
				&& (request.reason() == null || request.reason().isBlank())) {
			throw new ValidationException("reason", "motif requis pour une revision du montant");
		}
		line.setPlannedAmount(plannedAmount);
		if (request.currency() != null) {
			line.setCurrency(normalizeCurrency(request.currency(), line.getCurrency()));
		}
		line.setRevision(line.getRevision() + 1);
		line = budgetLineRepository.save(line);
		audit(actor, projectId, "BUDGET_LINE_UPDATED", "BudgetLine", line.getId().toString(), null, ip, userAgent);
		return FinanceBudgetLineView.of(line, historyFor(projectId, "BUDGET_LINE", line.getId()));
	}

	// ------------------------------------------------------------------ reallocation

	@Transactional
	public FinanceReallocationView createReallocation(AuthenticatedUser actor, UUID projectId,
			FinanceReallocationRequest request, String ip, String userAgent) {
		requireProject(actor, projectId);
		ProjectRef project = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		UUID fromLineId = parseUuid(request.fromLineId());
		UUID toLineId = parseUuid(request.toLineId());
		if (fromLineId == null || toLineId == null) {
			throw new ValidationException("fromLineId", "lignes requises");
		}
		BudgetLine fromLine = requireLine(projectId, fromLineId);
		BudgetLine toLine = requireLine(projectId, toLineId);
		if (!fromLine.getCurrency().equals(toLine.getCurrency())) {
			throw new ValidationException("currency", "les lignes doivent etre de meme devise");
		}
		BigDecimal amount = requirePositive(request.amount(), "amount");
		String reason = requireText(request.reason(), "reason");
		List<FinanceCommitment> commitments = commitmentRepository.findByProjectIdOrderByDateDesc(projectId);
		List<FinanceExpense> expenses = expenseRepository.findByProjectIdOrderByDateDesc(projectId);
	 BigDecimal available = figures(fromLine, commitments, expenses).available();
		if (amount.compareTo(available) > 0) {
			throw new ApiException(ErrorCode.BUDGET_OVERFLOW,
					"La reallocation (" + amount + ") depasse le disponible de la ligne (" + available + ").");
		}
		fromLine.setPlannedAmount(fromLine.getPlannedAmount().subtract(amount));
		fromLine.setRevision(fromLine.getRevision() + 1);
		toLine.setPlannedAmount(toLine.getPlannedAmount().add(amount));
		toLine.setRevision(toLine.getRevision() + 1);
		budgetLineRepository.save(fromLine);
		budgetLineRepository.save(toLine);
		FinanceReallocation reallocation = new FinanceReallocation(project, fromLine, toLine, amount, reason);
		reallocation.setCreatedBy(actor.userId());
		reallocation = reallocationRepository.save(reallocation);
		audit(actor, projectId, "FINANCE_REALLOCATION_CREATED", "FinanceReallocation", reallocation.getId().toString(), null,
				ip, userAgent);
		return toReallocationView(reallocation);
	}

	// ------------------------------------------------------------------ engagements

	@Transactional
	public FinanceCommitmentView createCommitment(AuthenticatedUser actor, UUID projectId,
			FinanceCommitmentRequest request, String ip, String userAgent) {
		requireProject(actor, projectId);
		ProjectRef project = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		BudgetLine line = requireLine(projectId, parseUuid(request.lineId()));
		BigDecimal amount = requirePositive(request.amount(), "amount");
		LocalDate date = requireDate(request.date(), "date");
		UUID activityId = parseUuid(request.activityId());
		ProjectActivity activity = activityId == null ? null
				: activityRepository.findByIdAndProjectId(activityId, projectId).orElseThrow(() -> new NotFoundException("Activite introuvable."));
		String reference = requireText(request.reference(), "reference");
		String supplier = requireText(request.supplier(), "supplier");
		String description = request.description() == null ? "" : request.description();
		List<FinanceCommitment> commitments = commitmentRepository.findByProjectIdOrderByDateDesc(projectId);
		List<FinanceExpense> expenses = expenseRepository.findByProjectIdOrderByDateDesc(projectId);
		BigDecimal available = figures(line, commitments, expenses).available();
		if (amount.compareTo(available) > 0) {
			throw new ApiException(ErrorCode.BUDGET_OVERFLOW,
					"L'engagement (" + amount + ") depasse le disponible de la ligne (" + available + ").");
		}
		FinanceCommitment commitment = new FinanceCommitment(project, line, activity, reference, supplier, description,
				amount, date);
		commitment.setCreatedBy(actor.userId());
		commitment = commitmentRepository.save(commitment);
		audit(actor, projectId, "FINANCE_COMMITMENT_CREATED", "FinanceCommitment", commitment.getId().toString(), null, ip,
				userAgent);
		return toCommitmentView(commitment);
	}

	@Transactional
	public FinanceCommitmentView updateCommitmentStatus(AuthenticatedUser actor, UUID projectId, UUID commitmentId,
			FinanceCommitmentStatusRequest request, String ip, String userAgent) {
		requireProject(actor, projectId);
		FinanceCommitment commitment = commitmentRepository.findByIdAndProjectId(commitmentId, projectId)
				.orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		String status = requireText(request.status(), "status");
		if (!COMMITMENT_STATUSES.contains(status)) {
			throw new ValidationException("status", "statut invalide");
		}
		if (!isValidCommitmentTransition(commitment.getStatus(), status)) {
			throw new ValidationException("status", "transition de statut invalide : " + commitment.getStatus() + " -> " + status);
		}
		commitment.setStatus(status);
		commitment.setVersion(commitment.getVersion() + 1);
		commitment = commitmentRepository.save(commitment);
		audit(actor, projectId, "FINANCE_COMMITMENT_STATUS", "FinanceCommitment", commitment.getId().toString(), status, ip,
				userAgent);
		return toCommitmentView(commitment);
	}

	// ------------------------------------------------------------------ depenses

	@Transactional
	public FinanceExpenseView createExpense(AuthenticatedUser actor, UUID projectId, FinanceExpenseRequest request,
			String ip, String userAgent) {
		requireProject(actor, projectId);
		ProjectRef project = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		BudgetLine line = requireLine(projectId, parseUuid(request.lineId()));
		BigDecimal amount = requirePositive(request.amount(), "amount");
		LocalDate date = requireDate(request.date(), "date");
		UUID activityId = parseUuid(request.activityId());
		ProjectActivity activity = activityId == null ? null
				: activityRepository.findByIdAndProjectId(activityId, projectId)
						.orElseThrow(() -> new NotFoundException("Activite introuvable."));
		UUID commitmentId = parseUuid(request.commitmentId());
		FinanceCommitment commitment = commitmentId == null ? null
				: commitmentRepository.findByIdAndProjectId(commitmentId, projectId).orElseThrow(() -> new NotFoundException("Engagement introuvable."));
		if (commitment != null) {
			if (!commitment.getLine().getId().equals(line.getId())) {
				throw new ValidationException("commitmentId", "l'engagement est lie a une autre ligne");
			}
			if (!"open".equals(commitment.getStatus()) && !"settled".equals(commitment.getStatus())) {
				throw new ValidationException("commitmentId", "l'engagement n'est plus ouvert");
			}
		}
		List<FinanceCommitment> commitments = commitmentRepository.findByProjectIdOrderByDateDesc(projectId);
		List<FinanceExpense> expenses = new ArrayList<>();
		for (FinanceExpense expense : expenseRepository.findByProjectIdOrderByDateDesc(projectId)) {
			if (expense.getLine().getId().equals(line.getId())) {
				expenses.add(expense);
			}
		}
		BigDecimal available = figures(line, commitments, expenses).available();
		String overrunReason = request.overrunReason() == null ? "" : request.overrunReason();
		if (amount.compareTo(available) > 0 && (overrunReason == null || overrunReason.isBlank())) {
			throw new ValidationException("overrunReason", "justifiez le depassement du disponible de la ligne");
		}
		String currency = line.getCurrency() == null ? (project.getCurrency() == null ? "XOF" : project.getCurrency())
				: line.getCurrency();
		FinanceExpense expense = new FinanceExpense(project, line, activity, commitment,
				requireText(request.reference(), "reference"), date, requireText(request.payee(), "payee"),
				request.description() == null ? "" : request.description(), amount, currency,
				request.evidenceUrl() == null ? "" : request.evidenceUrl(),
				overrunReason.isBlank() ? null : overrunReason, "recorded", null, null, null, actor.userId());
		expense = expenseRepository.save(expense);
		audit(actor, projectId, "FINANCE_EXPENSE_CREATED", "FinanceExpense", expense.getId().toString(), null, ip, userAgent);
		notifyBudgetOverrunIfNeeded(project, line, actor.userId());
		return toExpenseView(expense);
	}

	@Transactional
	public FinanceExpenseView decideExpense(AuthenticatedUser actor, UUID projectId, UUID expenseId,
			FinanceExpenseDecisionRequest request, String ip, String userAgent) {
		requireProject(actor, projectId);
		FinanceExpense expense = expenseRepository.findByIdAndProjectId(expenseId, projectId)
				.orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		if (!"recorded".equals(expense.getStatus())) {
			throw new ValidationException("status", "seule une depense en attente peut etre decisionnee");
		}
		String decision = requireText(request.decision(), "decision");
		if (!"validated".equals(decision) && !"rejected".equals(decision)) {
			throw new ValidationException("decision", "decision invalide");
		}
		User decider = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
		if (expense.getCreatedBy() != null && expense.getCreatedBy().equals(decider.getId())) {
			throw new ApiException(ErrorCode.ACCESS_DENIED,
					"La decision doit etre prise par un autre acteur que celui qui a enregistre la depense.");
		}
		if (expense.getDecidedBy() != null && expense.getDecidedBy().equals(decider.getId())) {
			throw new ConflictException("La decision doit etre prise par un autre acteur que celui qui a enregistre la depense.");
		}
		if ("rejected".equals(decision) && (request.comment() == null || request.comment().isBlank())) {
			throw new ValidationException("comment", "motif requis pour un rejet");
		}
		expense.setStatus(decision);
		expense.setDecidedBy(decider.getId());
		expense.setDecidedOn(Instant.now());
		expense.setDecisionComment(request.comment() == null ? null : request.comment());
		expense.setVersion(expense.getVersion() + 1);
		expense = expenseRepository.save(expense);
		audit(actor, projectId, "FINANCE_EXPENSE_" + decision.toUpperCase(), "FinanceExpense", expense.getId().toString(),
				decision, ip, userAgent);
		if ("validated".equals(decision)) {
			ProjectRef project = projectRepository.findById(projectId).orElse(null);
			notifyBudgetOverrunIfNeeded(project, expense.getLine(), actor.userId());
		}
		return toExpenseView(expense);
	}

	// ------------------------------------------------------------------ vues

	private FinanceConventionView toConventionView(FinanceConvention convention) {
		List<FinanceTrancheView> tranches = trancheRepository.findByConventionIdOrderBySortOrderAscIdAsc(convention.getId())
				.stream()
				.map(tranche -> new FinanceTrancheView(tranche.getId().toString(), tranche.getLabel(),
						tranche.getExpectedDate() == null ? null : tranche.getExpectedDate().toString(), tranche.getAmount(),
						tranche.getReceivedDate() == null ? null : tranche.getReceivedDate().toString())).toList();
		List<FinanceEventView> history = eventRepository
				.findByProjectIdAndEntityTypeAndEntityIdOrderByOccurredAtDesc(convention.getProject().getId(),
						"FinanceConvention", convention.getId()).stream()
						.map(event -> new FinanceEventView(event.getId().toString(), event.getOccurredAt().toString(),
								event.getActorName(), event.getAction(), event.getReason())).toList();
		return FinanceConventionView.of(convention.getProject().getId(), convention, tranches, history);
	}

	private FinanceReallocationView toReallocationView(FinanceReallocation reallocation) {
		return new FinanceReallocationView(reallocation.getId(), reallocation.getProject().getId(),
				reallocation.getFromLine().getId(), reallocation.getToLine().getId(), reallocation.getAmount(),
				reallocation.getReason(), reallocation.getCreatedBy() == null ? null
						: reallocation.getCreatedBy().toString(), reallocation.getCreatedAt());
	}

	private FinanceCommitmentView toCommitmentView(FinanceCommitment commitment) {
		List<FinanceEventView> history = eventRepository
				.findByProjectIdAndEntityTypeAndEntityIdOrderByOccurredAtDesc(commitment.getProject().getId(),
						"FinanceCommitment", commitment.getId()).stream()
						.map(event -> new FinanceEventView(event.getId().toString(), event.getOccurredAt().toString(),
								event.getActorName(), event.getAction(), event.getReason())).toList();
		return new FinanceCommitmentView(commitment.getId(), commitment.getProject().getId(), commitment.getReference(),
				commitment.getSupplier(), commitment.getDescription(), commitment.getLine().getId(),
				commitment.getActivity() == null ? null : commitment.getActivity().getId(), commitment.getAmount(),
				commitment.getDate() == null ? null : commitment.getDate().toString(), commitment.getStatus(),
				commitment.getVersion(), history);
	}

	private FinanceExpenseView toExpenseView(FinanceExpense expense) {
		List<FinanceEventView> history = eventRepository
				.findByProjectIdAndEntityTypeAndEntityIdOrderByOccurredAtDesc(expense.getProject().getId(),
						"FinanceExpense", expense.getId()).stream()
						.map(event -> new FinanceEventView(event.getId().toString(), event.getOccurredAt().toString(),
								event.getActorName(), event.getAction(), event.getReason())).toList();
		return new FinanceExpenseView(expense.getId(), expense.getProject().getId(), expense.getReference(),
				expense.getDate() == null ? null : expense.getDate().toString(), expense.getPayee(), expense.getDescription(),
				expense.getLine().getId(), expense.getActivity() == null ? null : expense.getActivity().getId(),
				expense.getCommitment() == null ? null : expense.getCommitment().getId(), expense.getAmount(),
				expense.getCurrency(), expense.getEvidenceUrl(), expense.getOverrunReason(), expense.getStatus(),
				expense.getDecidedBy() == null ? null : expense.getDecidedBy().toString(),
				expense.getDecidedOn() == null ? null : expense.getDecidedOn().toString(),
				expense.getDecisionComment(), expense.getVersion(), history);
	}

	private List<FinanceEventView> historyFor(UUID projectId, String entityType, UUID entityId) {
		return eventRepository.findByProjectIdAndEntityTypeAndEntityIdOrderByOccurredAtDesc(projectId, entityType, entityId)
				.stream().map(event -> new FinanceEventView(event.getId().toString(), event.getOccurredAt().toString(),
						event.getActorName(), event.getAction(), event.getReason())).toList();
	}

	// ------------------------------------------------------------------ tranches

	private void replaceTranches(FinanceConvention convention, List<FinanceTrancheRequest> tranches) {
		List<FinanceTranche> current = trancheRepository.findByConventionIdOrderBySortOrderAscIdAsc(convention.getId());
		Set<String> kept = new HashSet<>();
		int index = 0;
		for (FinanceTrancheRequest tranche : tranches) {
			FinanceTranche target = (tranche.getId() == null || tranche.getId().isBlank()) ? null
					: current.stream().filter(item -> item.getId().toString().equals(tranche.getId())).findFirst().orElse(null);
			if (target == null) {
				FinanceTranche created = new FinanceTranche(convention, requireText(tranche.getLabel(), "tranches.label"),
						requireDate(tranche.getExpectedDate(), "tranches.expectedDate"),
						requirePositive(tranche.getAmount(), "tranches.amount"), parseDateOrNull(tranche.getReceivedDate()), index++);
				created.setVersion(1);
				trancheRepository.save(created);
				kept.add(created.getId().toString());
				continue;
			}
			target.setLabel(requireText(tranche.getLabel(), "tranches.label"));
			target.setExpectedDate(requireDate(tranche.getExpectedDate(), "tranches.expectedDate"));
			target.setAmount(requirePositive(tranche.getAmount(), "tranches.amount"));
			target.setReceivedDate(parseDateOrNull(tranche.getReceivedDate()));
			target.setVersion(target.getVersion() + 1);
			trancheRepository.save(target);
			kept.add(target.getId().toString());
		}
		for (FinanceTranche tranche : current) {
			if (!kept.contains(tranche.getId().toString())) {
				trancheRepository.delete(tranche);
			}
		}
	}

	// ------------------------------------------------------------------ figures

	private FinanceLineFigures figures(BudgetLine line, List<FinanceCommitment> commitments,
			List<FinanceExpense> expenses) {
		List<FinanceExpense> own = new ArrayList<>();
		for (FinanceExpense expense : expenses) {
			if (expense.getLine().getId().equals(line.getId()) && !"rejected".equals(expense.getStatus())) {
				own.add(expense);
			}
		}
		BigDecimal spent = BigDecimal.ZERO;
		BigDecimal pending = BigDecimal.ZERO;
		for (FinanceExpense expense : own) {
			if ("validated".equals(expense.getStatus())) {
				spent = spent.add(expense.getAmount());
			}
			if ("recorded".equals(expense.getStatus())) {
				pending = pending.add(expense.getAmount());
			}
		}
		BigDecimal committed = BigDecimal.ZERO;
		for (FinanceCommitment commitment : commitments) {
			if (!line.getId().equals(commitment.getLine().getId()) || !"open".equals(commitment.getStatus())) {
				continue;
			}
			BigDecimal liquidated = BigDecimal.ZERO;
			for (FinanceExpense expense : own) {
				if (expense.getCommitment() != null && expense.getCommitment().getId().equals(commitment.getId())) {
					liquidated = liquidated.add(expense.getAmount());
				}
			}
			committed = committed.add(commitment.getAmount().subtract(liquidated).max(BigDecimal.ZERO));
		}
		BigDecimal budget = line.getPlannedAmount() == null ? BigDecimal.ZERO : line.getPlannedAmount();
		BigDecimal available = budget.subtract(committed).subtract(spent).subtract(pending);
		BigDecimal rate = budget.compareTo(BigDecimal.ZERO) > 0 ? spent.add(pending).multiply(HUNDRED).divide(budget, 2, RoundingMode.HALF_UP) : null;
		return new FinanceLineFigures(budget, committed, spent, pending, available, rate);
	}

	// ------------------------------------------------------------------ audit

	private void audit(AuthenticatedUser actor, UUID projectId, String action, String entityType, String entityId,
			String reason, String ip, String userAgent) {
		eventRepository.save(new FinanceEvent(projectId, entityType, UUID.fromString(entityId), action, reason, actor.userId(),
				actor.userId() == null ? "USER" : "USER", java.time.Clock.systemUTC().instant()));
		auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, reason, entityType,
				entityId, ip, userAgent);
	}

	// ------------------------------------------------------------------ helpers

	private void requireProject(AuthenticatedUser actor, UUID projectId) {
		scopeGuard.requireProject(actor.userId(), projectId);
	}

	private BudgetLine requireLine(UUID projectId, UUID lineId) {
		BudgetLine line = budgetLineRepository.findById(lineId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		if (!line.getProject().getId().equals(projectId)) {
			throw new NotFoundException("Ressource introuvable.");
		}
		return line;
	}

	private void requireStructureInProject(UUID structureId, UUID projectId) {
		boolean found = componentRepository.findByIdAndProjectId(structureId, projectId).isPresent();
		if (found) {
			return;
		}
		com.ong.se.project.domain.ProjectSubcomponent subcomponent = subcomponentRepository.findById(structureId)
				.orElseThrow(() -> new ValidationException("structureId", "structure introuvable"));
		if (!subcomponent.getComponent().getProject().getId().equals(projectId)) {
			throw new ValidationException("structureId", "structure hors projet");
		}
	}

	private void requireStructureBudgetCovers(BudgetLine line, BigDecimal newAmount) {
		Set<UUID> scope = structureDescendantIds(line.getProject().getId(), line.getStructureId());
		BigDecimal allocated = BigDecimal.ZERO;
		for (BudgetLine other : budgetLineRepository.findByProjectIdOrderByCodeAsc(line.getProject().getId())) {
			if (other.getId().equals(line.getId()) || other.getStructureId() == null) {
				continue;
			}
			if (scope.contains(other.getStructureId())) {
				allocated = allocated.add(other.getPlannedAmount() == null ? BigDecimal.ZERO : other.getPlannedAmount());
			}
		}
		BigDecimal budget = structureBudget(line.getStructureId());
		BigDecimal total = allocated.add(newAmount == null ? BigDecimal.ZERO : newAmount);
		if (total.compareTo(budget.add(EPSILON)) > 0) {
			throw new ApiException(ErrorCode.BUDGET_OVERFLOW,
					"Le budget de la structure (" + budget + ") est depasse par les lignes (" + total + ").");
		}
	}

	private BigDecimal structureBudget(UUID structureId) {
		if (structureId == null) {
			return BigDecimal.ZERO;
		}
		return componentRepository.findById(structureId).map(component -> component.getBudget() == null ? BigDecimal.ZERO
				: component.getBudget()).orElseGet(() -> subcomponentRepository.findById(structureId).map(
						subcomponent -> subcomponent.getBudget() == null ? BigDecimal.ZERO : subcomponent.getBudget())
						.orElse(BigDecimal.ZERO));
	}

	private Set<UUID> structureDescendantIds(UUID projectId, UUID structureId) {
		Set<UUID> ids = new LinkedHashSet<>();
		if (structureId != null) {
			ids.add(structureId);
		}
		for (var component : componentRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId)) {
			if (component.getId().equals(structureId) || (component.getAxis() != null && structureId != null
					&& component.getAxis().getId().equals(structureId))) {
				ids.add(component.getId());
			}
		}
		for (var subcomponent : subcomponentRepository.findByComponentProjectIdOrderBySortOrderAscCreatedAtAsc(projectId)) {
			if (subcomponent.getId().equals(structureId)
					|| (subcomponent.getComponent() != null && structureId != null
							&& subcomponent.getComponent().getId().equals(structureId))) {
				ids.add(subcomponent.getId());
			}
		}
		return ids;
	}

	private void requireMatchingVersion(long current, String ifMatch) {
		if (ifMatch == null || ifMatch.isBlank()) {
			return;
		}
		String value = ifMatch.trim();
		if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
			value = value.substring(1, value.length() - 1);
		}
		try {
			if (Long.parseLong(value) != current) {
				throw new ConflictException("Version obsolète : la ressource a été modifiée entre-temps.");
			}
		}
		catch (NumberFormatException e) {
			throw new ValidationException("If-Match", "version invalide");
		}
	}

	private String normalizeCurrency(String value, String fallback) {
		String currency = value == null ? fallback : value;
		if (currency == null || currency.isBlank()) {
			currency = "XOF";
		}
		return currency.trim().toUpperCase(Locale.ROOT);
	}

	private String normalizeCategory(String value) {
		if (value == null || value.isBlank()) {
			return "other";
		}
		String category = value.trim().toLowerCase(Locale.ROOT).replace('-', '_');
		if (!BUDGET_CATEGORIES.contains(category)) {
			throw new ValidationException("category", "categorie invalide");
		}
		return category;
	}

	private String requireText(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new ValidationException(field, "ne peut pas etre vide");
		}
		return value.trim();
	}

	private BigDecimal requirePositive(BigDecimal value, String field) {
		if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
			throw new ValidationException(field, "doit etre superieur a zero");
		}
		return value;
	}

	private LocalDate requireDate(String value, String field) {
		LocalDate date = parseDateOrNull(value);
		if (date == null) {
			throw new ValidationException(field, "date requise");
		}
		return date;
	}

	private LocalDate parseDateOrNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return LocalDate.parse(value.trim(), DATE_FORMAT);
		}
		catch (Exception e) {
			throw new ValidationException("date", "date invalide");
		}
	}

	private UUID parseUuid(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return UUID.fromString(value.trim());
		}
		catch (Exception e) {
			throw new ValidationException("id", "identifiant invalide");
		}
	}

	private boolean isValidCommitmentTransition(String current, String requested) {
		return switch ((current == null ? "open" : current) + "->" + requested) {
			case "open->settled", "open->cancelled", "settled->cancelled", "cancelled->open" -> true;
			default -> false;
		};
	}

	private void notifyBudgetOverrunIfNeeded(ProjectRef project, BudgetLine line, UUID actorUserId) {
		if (project == null || line == null || notificationInboxService == null || actorUserId == null) return;
		List<FinanceCommitment> commitments = commitmentRepository.findByProjectIdOrderByDateDesc(project.getId());
		List<FinanceExpense> expenses = expenseRepository.findByProjectIdOrderByDateDesc(project.getId());
		FinanceLineFigures figures = figures(line, commitments, expenses);
		if (figures.budget().compareTo(java.math.BigDecimal.ZERO) <= 0) return;
		if (figures.spent().add(figures.pending()).compareTo(figures.budget()) <= 0 && figures.committed().compareTo(figures.budget()) <= 0) return;
		String title = "D?passement budget";
		String body = "La ligne budg?taire '" + line.getLabel() + "' d?passe le budget pr?vu (" + figures.budget() + " " + line.getCurrency() + ").";
		notificationInboxService.publishToUser(actorUserId, "BUDGET_OVERRUN", title, body, "BUDGET_LINE", line.getId());
	}

	@Transactional(readOnly = true)
	public FinanceOverviewView overview(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		ProjectRef project = projectRepository.findById(projectId)
				.orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		List<BudgetLine> lines = budgetLineRepository.findByProjectIdOrderByCodeAsc(projectId);
		List<FinanceCommitment> commitments = commitmentRepository.findByProjectIdOrderByDateDesc(projectId);
		List<FinanceExpense> expenses = expenseRepository.findByProjectIdOrderByDateDesc(projectId);
		java.util.Map<UUID, FinanceConvention> conventions = conventionRepository.findByProjectIdOrderByAgreementRefAsc(projectId)
				.stream().collect(java.util.stream.Collectors.toMap(FinanceConvention::getId, c -> c, (a, b) -> a, java.util.LinkedHashMap::new));

		java.math.BigDecimal planned = lines.stream()
				.map(l -> l.getPlannedAmount() == null ? java.math.BigDecimal.ZERO : l.getPlannedAmount())
				.reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
		java.math.BigDecimal committed = commitments.stream()
				.filter(c -> !"cancelled".equals(c.getStatus()))
				.map(c -> c.getAmount() == null ? java.math.BigDecimal.ZERO : c.getAmount())
				.reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
		java.math.BigDecimal spentValidated = expenses.stream()
				.filter(e -> "validated".equals(e.getStatus()))
				.map(e -> e.getAmount() == null ? java.math.BigDecimal.ZERO : e.getAmount())
				.reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
		java.math.BigDecimal spentPending = expenses.stream()
				.filter(e -> "recorded".equals(e.getStatus()))
				.map(e -> e.getAmount() == null ? java.math.BigDecimal.ZERO : e.getAmount())
				.reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
		java.math.BigDecimal rejected = expenses.stream()
				.filter(e -> "rejected".equals(e.getStatus()))
				.map(e -> e.getAmount() == null ? java.math.BigDecimal.ZERO : e.getAmount())
				.reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
		java.math.BigDecimal remainingToCommit = planned.subtract(committed);

		java.util.Map<UUID, FinanceOverviewView.DonorSummary> byDonor = new java.util.LinkedHashMap<>();
		for (BudgetLine line : lines) {
			UUID conventionId = line.getConventionId();
			FinanceConvention convention = conventionId == null ? null : conventions.get(conventionId);
			UUID donorId = conventionId;
			String donorName = (convention == null || convention.getDonor() == null) ? "Non affecte" : convention.getDonor().getName();
			FinanceOverviewView.DonorSummary current = byDonor.getOrDefault(donorId,
					new FinanceOverviewView.DonorSummary(donorId, donorName, java.math.BigDecimal.ZERO, java.math.BigDecimal.ZERO, java.math.BigDecimal.ZERO));
			java.math.BigDecimal linePlanned = line.getPlannedAmount() == null ? java.math.BigDecimal.ZERO : line.getPlannedAmount();
			java.math.BigDecimal lineCommitted = commitments.stream()
					.filter(c -> c.getLine().getId().equals(line.getId()) && !"cancelled".equals(c.getStatus()))
					.map(c -> c.getAmount() == null ? java.math.BigDecimal.ZERO : c.getAmount())
					.reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
			java.math.BigDecimal lineSpent = expenses.stream()
					.filter(e -> e.getLine().getId().equals(line.getId()) && "validated".equals(e.getStatus()))
					.map(e -> e.getAmount() == null ? java.math.BigDecimal.ZERO : e.getAmount())
					.reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
			byDonor.put(donorId, new FinanceOverviewView.DonorSummary(donorId, donorName,
					current.planned().add(linePlanned), current.committed().add(lineCommitted), current.spentValidated().add(lineSpent)));
		}

		return new FinanceOverviewView(project.getId(), project.getCurrency(), planned, committed, spentValidated,
				spentPending, rejected, remainingToCommit, new java.util.ArrayList<>(byDonor.values()));
	}
}
