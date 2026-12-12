// Chaine de la depense M11 (lot 2) : bon de commande, petite depense, avance.
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.document.application.EvidenceGuard;
import com.ong.se.finance.api.dto.AccountingDtos.EntryView;
import com.ong.se.finance.api.dto.ExpenseDtos.CheckRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.CommentRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.DeliveryRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.DeliveryView;
import com.ong.se.finance.api.dto.ExpenseDtos.ExpenseEventView;
import com.ong.se.finance.api.dto.ExpenseDtos.ExpenseRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.ExpenseView;
import com.ong.se.finance.api.dto.ExpenseDtos.ImputeRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.InvoiceRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.InvoiceView;
import com.ong.se.finance.api.dto.ExpenseDtos.JustificationLineInput;
import com.ong.se.finance.api.dto.ExpenseDtos.JustificationView;
import com.ong.se.finance.api.dto.ExpenseDtos.JustifyRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.PaymentRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.PaymentView;
import com.ong.se.finance.api.dto.ExpenseDtos.PurchaseOrderLineInput;
import com.ong.se.finance.api.dto.ExpenseDtos.PurchaseOrderRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.PurchaseOrderView;
import com.ong.se.finance.application.ExpenseEntries.Movement;
import com.ong.se.finance.domain.Expense;
import com.ong.se.finance.domain.Expense.Kind;
import com.ong.se.finance.domain.Expense.Status;
import com.ong.se.finance.domain.ExpenseRecords.Delivery;
import com.ong.se.finance.domain.ExpenseRecords.Event;
import com.ong.se.finance.domain.ExpenseRecords.Invoice;
import com.ong.se.finance.domain.ExpenseRecords.Justification;
import com.ong.se.finance.domain.ExpenseRecords.Payment;
import com.ong.se.finance.domain.FinAccount;
import com.ong.se.finance.domain.FinanceSettings;
import com.ong.se.finance.domain.JournalEntry;
import com.ong.se.finance.domain.PurchaseOrder;
import com.ong.se.finance.domain.Supplier;
import com.ong.se.finance.infrastructure.DeliveryRepository;
import com.ong.se.finance.infrastructure.ExpenseEventRepository;
import com.ong.se.finance.infrastructure.ExpenseRepository;
import com.ong.se.finance.infrastructure.FinAccountRepository;
import com.ong.se.finance.infrastructure.FinanceSettingsRepository;
import com.ong.se.finance.infrastructure.InvoiceRepository;
import com.ong.se.finance.infrastructure.JustificationRepository;
import com.ong.se.finance.infrastructure.PaymentRepository;
import com.ong.se.finance.infrastructure.PurchaseOrderRepository;
import com.ong.se.finance.infrastructure.SupplierRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.project.domain.BudgetLine;
import com.ong.se.project.infrastructure.BudgetLineRepository;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Trois circuits (specification section 4), tous termines par la validation du coordinateur
 * avant tout decaissement (R1). Chaque etape :
 * <ul>
 * <li>verifie l'etat, le droit et la separation des taches ({@link ExpenseRules}) ;</li>
 * <li>applique ses controles metier (disponible, devis, plafond, ecart de facture...) ;</li>
 * <li>trace l'evenement (R11, jamais modifie) et l'audit ;</li>
 * <li>genere ses ecritures dans la meme transaction ({@link ExpenseEntries}).</li>
 * </ul>
 */
@Service
public class ExpenseService {

	private com.ong.se.project.application.ProjectPeriod period;

	/** Cohérence des dates avec la période du projet. */
	@org.springframework.beans.factory.annotation.Autowired
	void setPeriod(com.ong.se.project.application.ProjectPeriod period) {
		this.period = period;
	}

	private static final String NOT_FOUND = "Ressource introuvable.";
	private static final int MAX_LIST = 500;
	private static final Set<String> METHODS = Set.of("TRANSFER", "CHEQUE", "CASH");
	/** Droits qui donnent a voir les depenses du perimetre (pas seulement les siennes). */
	private static final Set<String> WORKFLOW_READERS = Set.of("finance:read", "expense:impute", "expense:check",
			"expense:validate", "purchase_order:prepare", "purchase_order:sign", "purchase_order:endorse",
			"delivery:record", "invoice:record", "payment:order", "payment:execute", "advance:settle");

	private static final EnumSet<Status> OPEN_ADVANCE = EnumSet.of(Status.SUBMITTED, Status.IMPUTED, Status.CHECKED,
			Status.VALIDATED, Status.DISBURSED, Status.JUSTIFIED, Status.CHECKED_JUSTIFICATION);

	private ExpenseNotifications notifications;

	private final ExpenseRepository expenseRepository;
	private final PurchaseOrderRepository purchaseOrderRepository;
	private final DeliveryRepository deliveryRepository;
	private final InvoiceRepository invoiceRepository;
	private final PaymentRepository paymentRepository;
	private final JustificationRepository justificationRepository;
	private final ExpenseEventRepository eventRepository;
	private final SupplierRepository supplierRepository;
	private final FinAccountRepository accountRepository;
	private final FinanceSettingsRepository settingsRepository;
	private final BudgetLineRepository budgetLineRepository;
	private final UserRepository userRepository;
	private final UserRoleAssignmentRepository roleAssignments;
	private final BudgetAvailability availability;
	private final ExpenseEntries entries;
	private final AccountingService accounting;
	private final FinanceNumbering numbering;
	private final EvidenceGuard evidenceGuard;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;
	private final ObjectMapper objectMapper;
	private final TreasuryService treasuryService;

	public ExpenseService(ExpenseRepository expenseRepository, PurchaseOrderRepository purchaseOrderRepository,
			DeliveryRepository deliveryRepository, InvoiceRepository invoiceRepository,
			PaymentRepository paymentRepository, JustificationRepository justificationRepository,
			ExpenseEventRepository eventRepository, SupplierRepository supplierRepository,
			FinAccountRepository accountRepository, FinanceSettingsRepository settingsRepository,
			BudgetLineRepository budgetLineRepository, UserRepository userRepository,
			UserRoleAssignmentRepository roleAssignments, BudgetAvailability availability, ExpenseEntries entries,
			AccountingService accounting, FinanceNumbering numbering, EvidenceGuard evidenceGuard,
			ScopeGuard scopeGuard, AuditService auditService, ObjectMapper objectMapper, TreasuryService treasuryService) {
		this.expenseRepository = expenseRepository;
		this.purchaseOrderRepository = purchaseOrderRepository;
		this.deliveryRepository = deliveryRepository;
		this.invoiceRepository = invoiceRepository;
		this.paymentRepository = paymentRepository;
		this.justificationRepository = justificationRepository;
		this.eventRepository = eventRepository;
		this.supplierRepository = supplierRepository;
		this.accountRepository = accountRepository;
		this.settingsRepository = settingsRepository;
		this.budgetLineRepository = budgetLineRepository;
		this.userRepository = userRepository;
		this.roleAssignments = roleAssignments;
		this.availability = availability;
		this.entries = entries;
		this.accounting = accounting;
		this.numbering = numbering;
		this.evidenceGuard = evidenceGuard;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
		this.objectMapper = objectMapper;
		this.treasuryService = treasuryService;
	}

	// =========================================================================
	// Lecture
	// =========================================================================

	/**
	 * Avec {@code finance:read}, toutes les depenses du perimetre ; sinon (demandeur seulement)
	 * ses propres demandes. {@code toDo} : seulement celles qui attendent une action de
	 * l'utilisateur ; {@code overdue} : justifications en retard.
	 */
	@Transactional(readOnly = true)
	public List<ExpenseView> list(AuthenticatedUser user, UUID projectId, String kind, String status, Boolean toDo,
			Boolean overdue) {
		ExpenseRules.Actor actor = actor(user);
		UUID org = organizationOf(user);
		if (projectId != null) scopeGuard.requireProject(user.userId(), projectId);

		Specification<Expense> spec = (root, query, cb) -> cb.equal(root.get("organizationId"), org);
		if (projectId != null) spec = spec.and((root, query, cb) -> cb.equal(root.get("projectId"), projectId));
		if (kind != null && !kind.isBlank()) {
			Kind parsed = parseKind(kind);
			spec = spec.and((root, query, cb) -> cb.equal(root.get("kind"), parsed));
		}
		if (status != null && !status.isBlank()) {
			Status parsed = parseStatus(status);
			spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), parsed));
		}
		if (!actor.has("finance:read")) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("requestedBy"), user.userId()));
		} else {
			Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(user.userId());
			if (restriction.isPresent()) {
				if (restriction.get().isEmpty()) return List.of();
				spec = spec.and((root, query, cb) -> root.get("projectId").in(restriction.get()));
			}
		}

		List<Expense> found = expenseRepository.findAll(spec,
				PageRequest.of(0, MAX_LIST, Sort.by(Sort.Direction.DESC, "updatedAt"))).getContent();
		return found.stream()
				.map(expense -> toView(actor, expense, false))
				.filter(view -> !Boolean.TRUE.equals(toDo) || view.availableActions().stream().anyMatch(code -> !"update".equals(code) && !"cancel".equals(code)))
				.filter(view -> !Boolean.TRUE.equals(overdue) || view.overdue())
				.toList();
	}

	@Transactional(readOnly = true)
	public ExpenseView get(AuthenticatedUser user, UUID expenseId) {
		ExpenseRules.Actor actor = actor(user);
		return toView(actor, requireReadable(actor, user, expenseId), true);
	}

	@Transactional(readOnly = true)
	public List<ExpenseEventView> events(AuthenticatedUser user, UUID expenseId) {
		requireReadable(actor(user), user, expenseId);
		return eventRepository.findByExpenseIdOrderByOccurredAtAsc(expenseId).stream()
				.map(event -> new ExpenseEventView(event.getAction(), event.getFromStatus(), event.getToStatus(),
						event.getActorId(), event.getComment(), readIds(event.getDocumentIds()), event.getOccurredAt(),
						nameOf(event.getActorId())))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<EntryView> entriesOf(AuthenticatedUser user, UUID expenseId) {
		Expense expense = requireReadable(actor(user), user, expenseId);
		return entries.entriesOf(expense).stream().map(entry -> accounting.entry(user, entry.getId())).toList();
	}

	// =========================================================================
	// Demande
	// =========================================================================

	@Transactional
	public ExpenseView create(AuthenticatedUser user, ExpenseRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		if (!actor.has("expense:request")) throw new ApiException(ErrorCode.ACCESS_DENIED, "Droit requis : expense:request");
		if (request.projectId() == null) throw new ValidationException("projectId", "requis");
		scopeGuard.requireProject(user.userId(), request.projectId());

		UUID org = organizationOf(user);
		BudgetLine line = requireBudgetLine(request.budgetLineId(), request.projectId());
		Kind kind = parseKind(request.kind());
		Expense expense = new Expense(org, numbering.next(org, "DEP", LocalDate.now().getYear()), kind,
				request.projectId(), line.getId(), user.userId());
		applyDraft(expense, request, line);
		expenseRepository.save(expense);
		record(user, expense, "CREATED", null, Status.DRAFT, null, List.of(), ip, ua);
		return toView(actor, expense, true);
	}

	@Transactional
	public ExpenseView update(AuthenticatedUser user, UUID expenseId, ExpenseRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("update", actor, expense);
		if (request.kind() != null && parseKind(request.kind()) != expense.getKind()) {
			throw new ValidationException("kind", "non modifiable : créez une autre demande");
		}

		BudgetLine line = requireBudgetLine(request.budgetLineId() != null ? request.budgetLineId() : expense.getBudgetLineId(),
				expense.getProjectId());
		expense.setBudgetLineId(line.getId());
		applyDraft(expense, request, line);
		expenseRepository.save(expense);
		record(user, expense, "UPDATED", Status.DRAFT, Status.DRAFT, null, List.of(), ip, ua);
		return toView(actor, expense, true);
	}

	private void applyDraft(Expense expense, ExpenseRequest request, BudgetLine line) {
		if (request.object() != null || expense.getObject() == null) expense.setObject(required(request.object(), "object"));
		if (request.justification() != null) expense.setJustification(trimToNull(request.justification()));
		if (request.estimatedAmount() != null || expense.getEstimatedAmount() == null) {
			expense.setEstimatedAmount(positive(request.estimatedAmount(), "estimatedAmount"));
		}
		// Une depense est dans la devise de sa ligne budgetaire : jamais de conversion.
		String currency = line.getCurrency() == null ? "XOF" : line.getCurrency().toUpperCase(Locale.ROOT);
		if (request.currency() != null && !request.currency().isBlank() && !request.currency().equalsIgnoreCase(currency)) {
			throw new ValidationException("currency", "la ligne budgétaire est en " + currency);
		}
		expense.setCurrency(currency);
		if (request.quoteDocumentIds() != null) {
			evidenceGuard.requireUsable(request.quoteDocumentIds(), projectRef(expense));
			expense.setQuoteDocumentIds(writeIds(request.quoteDocumentIds()));
		}
		if (request.supplierId() != null) expense.setSupplier(requireSupplier(expense.getOrganizationId(), request.supplierId()));
	}

	@Transactional
	public ExpenseView submit(AuthenticatedUser user, UUID expenseId, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("submit", actor, expense);
		FinanceSettings settings = settings(expense.getOrganizationId());

		switch (expense.getKind()) {
			case PURCHASE_ORDER -> {
				if (readIds(expense.getQuoteDocumentIds()).isEmpty()) {
					throw new ValidationException("quoteDocumentIds", "au moins un devis est requis");
				}
			}
			case PETTY -> {
				if (expense.getEstimatedAmount().compareTo(settings.getPettyExpenseCeiling()) > 0) {
					throw new ApiException(ErrorCode.PETTY_CEILING_EXCEEDED, "Au-delà du plafond de "
							+ settings.getPettyExpenseCeiling().toPlainString() + ", un bon de commande est obligatoire.");
				}
				expense.setSplitWarning(splitSuspected(expense, settings));
			}
			case ADVANCE -> {
				long open = expenseRepository.countByRequestedByAndKindAndStatusIn(expense.getRequestedBy(), Kind.ADVANCE, OPEN_ADVANCE);
				if (open > 0) throw new ConflictException("Une avance précédente n'est pas soldée : justifiez-la d'abord.");
			}
		}

		BudgetAvailability.LineExecution line = availability.line(expense.getBudgetLineId(), expense.getId());
		if (line != null && line.available().signum() < 0) {
			throw new ConflictException("La ligne " + line.code() + " est déjà dépassée : une révision du budget est nécessaire.");
		}

		return transition(user, actor, expense, "SUBMITTED", Status.SUBMITTED,
				expense.isSplitWarning() ? "Alerte : petites dépenses répétées sur la ligne (fractionnement possible)." : null,
				List.of(), ip, ua);
	}

	@Transactional
	public ExpenseView cancel(AuthenticatedUser user, UUID expenseId, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("cancel", actor, expense);
		return transition(user, actor, expense, "CANCELLED", Status.CANCELLED, null, List.of(), ip, ua);
	}

	// =========================================================================
	// Imputation, controle, bon de commande, visa, validation
	// =========================================================================

	@Transactional
	public ExpenseView impute(AuthenticatedUser user, UUID expenseId, ImputeRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("impute", actor, expense);

		FinAccount account = resolveAccount(expense.getOrganizationId(), request.accountId(), request.accountNumber());
		if (account.getAccountClass() != 6 && account.getAccountClass() != 2) {
			throw new ValidationException("accountNumber", "compte de charge (classe 6) ou d'immobilisation (classe 2) attendu");
		}
		expense.setImputation(account, request.componentId(), request.subcomponentId(), request.activityId(),
				request.donorId(), request.zoneId());
		if (request.supplierId() != null) expense.setSupplier(requireSupplier(expense.getOrganizationId(), request.supplierId()));
		if (request.amount() != null) expense.setAmount(positive(request.amount(), "amount"));
		expense.setImputedBy(user.userId());

		// La petite depense n'a pas de controle financier : le disponible se verifie ici.
		if (expense.getKind() == Kind.PETTY) requireAvailable(expense, expense.effectiveAmount());

		return transition(user, actor, expense, "IMPUTED", Status.IMPUTED, account.getNumber(), List.of(), ip, ua);
	}

	@Transactional
	public ExpenseView check(AuthenticatedUser user, UUID expenseId, CheckRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("check", actor, expense);
		if (request == null || !Boolean.TRUE.equals(request.eligible())) {
			throw new ValidationException("eligible", "déclarez la dépense éligible chez le bailleur, ou rejetez-la");
		}

		requireAvailable(expense, expense.effectiveAmount());
		FinanceSettings settings = settings(expense.getOrganizationId());
		if (expense.getKind() == Kind.PURCHASE_ORDER && expense.effectiveAmount().compareTo(settings.getQuotesRequiredAbove()) > 0
				&& readIds(expense.getQuoteDocumentIds()).size() < settings.getQuotesRequiredCount()) {
			throw new ConflictException("Au-delà de " + settings.getQuotesRequiredAbove().toPlainString() + ", "
					+ settings.getQuotesRequiredCount() + " devis sont exiges.");
		}
		expense.setCheckedBy(user.userId());
		return transition(user, actor, expense, "CHECKED", Status.CHECKED, commentOf(request.comment()), List.of(), ip, ua);
	}

	/** Prepare (ou remplace, tant qu'il n'est pas signe) le bon de commande. */
	@Transactional
	public ExpenseView preparePurchaseOrder(AuthenticatedUser user, UUID expenseId, PurchaseOrderRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("purchase-order", actor, expense);

		Supplier supplier = requireSupplier(expense.getOrganizationId(), request.supplierId());
		if (!supplier.isActive()) throw new ValidationException("supplierId", "fournisseur inactif");
		BigDecimal total = BigDecimal.ZERO;
		List<Map<String, Object>> lines = new ArrayList<>();
		for (PurchaseOrderLineInput input : request.lines()) {
			BigDecimal quantity = positive(input.quantity(), "lines.quantity");
			BigDecimal unitPrice = positive(input.unitPrice(), "lines.unitPrice");
			BigDecimal amount = quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
			total = total.add(amount);
			lines.add(Map.of("designation", input.designation().trim(), "quantity", quantity, "unitPrice", unitPrice, "amount", amount));
		}
		String linesJson = objectMapper.writeValueAsString(lines);

		Optional<PurchaseOrder> existing = purchaseOrderRepository.findByExpenseId(expense.getId());
		PurchaseOrder order;
		if (existing.isPresent()) {
			order = existing.get();
			if (order.isSigned()) throw new ConflictException("Bon de commande déjà signé.");
			order.replace(supplier, total, linesJson, user.userId());
		} else {
			order = new PurchaseOrder(expense.getId(), numbering.next(expense.getOrganizationId(), "BC", LocalDate.now().getYear()),
					supplier, total, expense.getCurrency(), linesJson, user.userId());
		}
		purchaseOrderRepository.save(order);
		expense.setSupplier(supplier);
		expense.setAmount(total);
		expenseRepository.save(expense);
		record(user, expense, "PURCHASE_ORDER_PREPARED", expense.getStatus(), expense.getStatus(), order.getNumber(), List.of(), ip, ua);
		return toView(actor, expense, true);
	}

	/** Signature : le montant est engage sur la ligne (disponible re-verifie). */
	@Transactional
	public ExpenseView signPurchaseOrder(AuthenticatedUser user, UUID expenseId, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("sign-po", actor, expense);

		PurchaseOrder order = purchaseOrderRepository.findByExpenseId(expense.getId())
				.orElseThrow(() -> new ConflictException("Bon de commande à préparer d'abord."));
		requireAvailable(expense, order.getAmount());
		order.sign(user.userId());
		purchaseOrderRepository.save(order);

		boolean endorsement = settings(expense.getOrganizationId()).isCpEndorsementRequired();
		Status next = endorsement ? Status.COMMITTED : Status.ENDORSED;
		return transition(user, actor, expense, "PURCHASE_ORDER_SIGNED", next,
				endorsement ? order.getNumber() : order.getNumber() + " (visa du chef de projet non requis)", List.of(), ip, ua);
	}

	@Transactional
	public ExpenseView endorse(AuthenticatedUser user, UUID expenseId, CommentRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("endorse", actor, expense);
		return transition(user, actor, expense, "ENDORSED", Status.ENDORSED, commentOf(request), List.of(), ip, ua);
	}

	/** Validation finale (R1, R2, R3) : sans elle, rien n'est paye ni decaisse. */
	@Transactional
	public ExpenseView validate(AuthenticatedUser user, UUID expenseId, CommentRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("validate", actor, expense);
		if (expense.getKind() != Kind.PURCHASE_ORDER) requireAvailable(expense, expense.effectiveAmount());
		expense.validate(user.userId());
		return transition(user, actor, expense, "VALIDATED", Status.VALIDATED, commentOf(request), List.of(), ip, ua);
	}

	// =========================================================================
	// Bon de commande : service fait, facture, ordre, paiement
	// =========================================================================

	@Transactional
	public ExpenseView recordDelivery(AuthenticatedUser user, UUID expenseId, DeliveryRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("delivery", actor, expense);
		evidenceGuard.requireUsable(request.documentIds(), projectRef(expense));

		LocalDate receivedAt = request.receivedAt() == null ? LocalDate.now() : request.receivedAt();
		period.requireObserved(expense.getProjectId(), receivedAt, "receivedAt", "La livraison");
		deliveryRepository.save(new Delivery(expense.getId(), receivedAt, user.userId(), trimToNull(request.note()),
				writeIds(request.documentIds())));
		return transition(user, actor, expense, "DELIVERED", Status.DELIVERED, trimToNull(request.note()),
				request.documentIds(), ip, ua);
	}

	/** Facture rapprochee du bon de commande : liquidation et ecriture d'achat. */
	@Transactional
	public ExpenseView recordInvoice(AuthenticatedUser user, UUID expenseId, InvoiceRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("invoice", actor, expense);

		PurchaseOrder order = purchaseOrderRepository.findByExpenseId(expense.getId())
				.orElseThrow(() -> new ConflictException("Bon de commande introuvable."));
		BigDecimal amount = positive(request.amount(), "amount");
		BigDecimal gap = amount.subtract(order.getAmount()).abs().multiply(BigDecimal.valueOf(100))
				.divide(order.getAmount(), 2, RoundingMode.HALF_UP);
		BigDecimal tolerance = settings(expense.getOrganizationId()).getInvoiceGapTolerancePercent();
		if (gap.compareTo(tolerance) > 0) {
			throw new ConflictException("Écart facture / bon de commande de " + gap.toPlainString() + " % (tolérance "
					+ tolerance.toPlainString() + " %) : ecart a faire valider, rejetez pour reprendre le circuit.");
		}
		if (request.documentId() != null) evidenceGuard.requireUsable(request.documentId(), projectRef(expense));
		com.ong.se.project.application.ProjectPeriod.requireNotFuture(request.invoiceDate(), "invoiceDate", "La facture");

		Invoice invoice = new Invoice(expense.getId(), order.getSupplier().getId(), request.supplierInvoiceNumber().trim(),
				request.invoiceDate(), amount, request.documentId(), gap, user.userId());
		String label = "Facture " + invoice.getNumber() + " / " + order.getNumber();
		JournalEntry entry = entries.liquidation(expense, supplierAccount(expense, order.getSupplier()), amount,
				request.invoiceDate(), label, user.userId());
		invoice.setEntryId(entry.getId());
		invoiceRepository.save(invoice);
		return transition(user, actor, expense, "LIQUIDATED", Status.LIQUIDATED, label + " -> " + entry.getNumber(),
				request.documentId() == null ? List.of() : List.of(request.documentId()), ip, ua);
	}

	@Transactional
	public ExpenseView orderPayment(AuthenticatedUser user, UUID expenseId, CommentRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("order-payment", actor, expense);
		expense.setPaymentOrderedBy(user.userId());
		return transition(user, actor, expense, "PAYMENT_ORDERED", Status.PAYMENT_ORDERED, commentOf(request), List.of(), ip, ua);
	}

	/** Paiement du fournisseur (R1, R3, R4, R8) : ecriture de tresorerie. */
	@Transactional
	public ExpenseView pay(AuthenticatedUser user, UUID expenseId, PaymentRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("pay", actor, expense);

		Invoice invoice = invoiceRepository.findFirstByExpenseIdOrderByCreatedAtDesc(expense.getId())
				.orElseThrow(() -> new ConflictException("Facture absente : on ne paie pas ce qui n'est pas liquidé (R8)."));
		PurchaseOrder order = purchaseOrderRepository.findByExpenseId(expense.getId())
				.orElseThrow(() -> new ConflictException("Bon de commande introuvable."));
		String method = parseMethod(request.method());
		LocalDate paidAt = request.paidAt() == null ? LocalDate.now() : request.paidAt();
		requirePaymentDate(expense, paidAt);
		if (request.proofDocumentId() != null) evidenceGuard.requireUsable(request.proofDocumentId(), projectRef(expense));
		TreasuryService.Treasury chosen = chosenTreasury(expense, request);
		requireFunds(expense, method, chosen, invoice.getAmount());

		String label = "Paiement " + order.getNumber() + " / facture " + invoice.getNumber();
		JournalEntry entry = entries.supplierPayment(expense, supplierAccount(expense, order.getSupplier()),
				entries.treasury(expense, method, chosen), invoice.getAmount(), paidAt, label, user.userId());
		Payment payment = new Payment(expense.getId(), entry.getJournal(), method, invoice.getAmount(), paidAt,
				expense.getPaymentOrderedBy(), user.userId(), request.proofDocumentId());
		payment.setEntryId(entry.getId());
		if (chosen != null) payment.setTreasuryAccountId(chosen.id());
		paymentRepository.save(payment);
		expense.setPaidBy(user.userId());
		return transition(user, actor, expense, "PAID", Status.PAID, label + " -> " + entry.getNumber(),
				request.proofDocumentId() == null ? List.of() : List.of(request.proofDocumentId()), ip, ua);
	}

	// =========================================================================
	// Petite depense et avance : decaissement, justification, controle, solde
	// =========================================================================

	@Transactional
	public ExpenseView disburse(AuthenticatedUser user, UUID expenseId, PaymentRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("disburse", actor, expense);

		String method = parseMethod(request.method());
		LocalDate paidAt = request.paidAt() == null ? LocalDate.now() : request.paidAt();
		requirePaymentDate(expense, paidAt);
		BigDecimal amount = expense.effectiveAmount();
		if (request.proofDocumentId() != null) evidenceGuard.requireUsable(request.proofDocumentId(), projectRef(expense));
		TreasuryService.Treasury chosen = chosenTreasury(expense, request);
		requireFunds(expense, method, chosen, amount);
		ExpenseEntries.Treasury treasury = entries.treasury(expense, method, chosen);

		String label = (expense.getKind() == Kind.ADVANCE ? "Avance " : "Dépense ") + expense.getReference() + " : " + expense.getObject();
		JournalEntry entry = expense.getKind() == Kind.ADVANCE
				? entries.advanceDisbursement(expense, treasury, amount, paidAt, label, user.userId())
				: entries.pettyDisbursement(expense, treasury, amount, paidAt, label, user.userId());
		Payment payment = new Payment(expense.getId(), entry.getJournal(), method, amount, paidAt, null, user.userId(),
				request.proofDocumentId());
		payment.setEntryId(entry.getId());
		if (chosen != null) payment.setTreasuryAccountId(chosen.id());
		paymentRepository.save(payment);

		FinanceSettings settings = settings(expense.getOrganizationId());
		int days = expense.getKind() == Kind.ADVANCE ? settings.getAdvanceJustificationDays() : settings.getPettyJustificationDays();
		expense.setDueJustificationAt(paidAt.plusDays(days));
		expense.setPaidBy(user.userId());
		return transition(user, actor, expense, "DISBURSED", Status.DISBURSED, label + " -> " + entry.getNumber(),
				request.proofDocumentId() == null ? List.of() : List.of(request.proofDocumentId()), ip, ua);
	}

	/** Pieces du demandeur : leur total plus le reliquat rendu egale le montant decaisse. */
	@Transactional
	public ExpenseView justify(AuthenticatedUser user, UUID expenseId, JustifyRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("justify", actor, expense);

		BigDecimal returned = request.returnedAmount() == null ? BigDecimal.ZERO : nonNegative(request.returnedAmount(), "returnedAmount");
		BigDecimal spent = BigDecimal.ZERO;
		List<UUID> documents = new ArrayList<>();
		List<Map<String, Object>> lines = new ArrayList<>();
		for (JustificationLineInput input : request.lines()) {
			BigDecimal value = positive(input.amount(), "lines.amount");
			spent = spent.add(value);
			if (input.documentId() != null) documents.add(input.documentId());
			if (input.accountNumber() != null && !input.accountNumber().isBlank()) {
				FinAccount account = resolveAccount(expense.getOrganizationId(), null, input.accountNumber());
				if (account.getAccountClass() != 6 && account.getAccountClass() != 2) {
					throw new ValidationException("lines.accountNumber", "compte de charge attendu : " + account.getNumber());
				}
			}
			Map<String, Object> line = new java.util.LinkedHashMap<>();
			line.put("label", input.label().trim());
			line.put("amount", value);
			line.put("accountNumber", trimToNull(input.accountNumber()));
			line.put("documentId", input.documentId());
			lines.add(line);
		}
		evidenceGuard.requireUsable(documents, projectRef(expense));

		BigDecimal disbursed = expense.effectiveAmount();
		if (spent.add(returned).compareTo(disbursed) != 0) {
			throw new ApiException(ErrorCode.UNBALANCED_ENTRY, "Pièces (" + spent.toPlainString() + ") + reliquat ("
					+ returned.toPlainString() + ") doivent égaler le montant décaissé (" + disbursed.toPlainString() + ").");
		}
		if (expense.getKind() == Kind.PETTY && returned.signum() == 0 && lines.size() == 0) {
			throw new ValidationException("lines", "au moins une pièce");
		}

		String linesJson = objectMapper.writeValueAsString(lines);
		Justification justification = justificationRepository.findByExpenseId(expense.getId())
				.map(existing -> { existing.replace(linesJson, returned, user.userId()); return existing; })
				.orElseGet(() -> new Justification(expense.getId(), linesJson, returned, user.userId()));
		justificationRepository.save(justification);
		return transition(user, actor, expense, "JUSTIFIED", Status.JUSTIFIED,
				lines.size() + " pièce(s), reliquat " + returned.toPlainString(), documents, ip, ua);
	}

	/**
	 * Controle des pieces par le comptable. Petite depense : la charge est deja passee au
	 * decaissement ; un reliquat la reduit. Avance : charges des pieces contre 421, et
	 * reliquat rendu en caisse contre 421.
	 */
	@Transactional
	public ExpenseView checkJustification(AuthenticatedUser user, UUID expenseId, CommentRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("check-justification", actor, expense);

		Justification justification = justificationRepository.findByExpenseId(expense.getId())
				.orElseThrow(() -> new ConflictException("Aucune pièce déposée."));
		LocalDate today = LocalDate.now();
		List<String> numbers = new ArrayList<>();

		if (expense.getKind() == Kind.ADVANCE) {
			List<Movement> charges = new ArrayList<>();
			for (Map<String, Object> line : readLines(justification.getLinesJson())) {
				String number = (String) line.get("accountNumber");
				FinAccount account = number == null ? requireCharge(expense) : resolveAccount(expense.getOrganizationId(), null, number);
				charges.add(new Movement(account, true, new BigDecimal(String.valueOf(line.get("amount"))),
						String.valueOf(line.get("label")), true));
			}
			if (!charges.isEmpty()) {
				numbers.add(entries.advanceJustification(expense, charges, today,
						"Justification avance " + expense.getReference(), user.userId()).getNumber());
			}
			if (justification.getReturnedAmount().signum() > 0) {
				numbers.add(entries.returnedCash(expense, entries.account(expense, ExpenseEntries.STAFF_ADVANCES), false,
						justification.getReturnedAmount(), today, "Reliquat avance " + expense.getReference(), user.userId()).getNumber());
			}
		} else if (justification.getReturnedAmount().signum() > 0) {
			numbers.add(entries.returnedCash(expense, requireCharge(expense), true, justification.getReturnedAmount(), today,
					"Reliquat " + expense.getReference(), user.userId()).getNumber());
		}

		justification.check(user.userId());
		justificationRepository.save(justification);
		Status next = expense.getKind() == Kind.ADVANCE ? Status.CHECKED_JUSTIFICATION : Status.CLOSED;
		String comment = commentOf(request);
		String detail = numbers.isEmpty() ? comment : String.join(", ", numbers) + (comment == null ? "" : " - " + comment);
		return transition(user, actor, expense, "JUSTIFICATION_CHECKED", next, detail, List.of(), ip, ua);
	}

	/** Solde de l'avance : le compte 421 de cette avance doit etre a zero. */
	@Transactional
	public ExpenseView settle(AuthenticatedUser user, UUID expenseId, CommentRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("settle", actor, expense);
		BigDecimal balance = entries.advanceBalance(expense);
		if (balance.signum() != 0) {
			throw new ConflictException("Le compte 421 de cette avance n'est pas soldé (" + balance.toPlainString() + ").");
		}
		return transition(user, actor, expense, "SETTLED", Status.SETTLED, commentOf(request), List.of(), ip, ua);
	}

	// =========================================================================
	// Rejet (R10)
	// =========================================================================

	/**
	 * Rejet motive : retour au demandeur (brouillon). L'engagement est libere ; une facture
	 * deja liquidee est extournee. Des pieces justificatives refusees renvoient seulement a
	 * la justification.
	 */
	@Transactional
	public ExpenseView reject(AuthenticatedUser user, UUID expenseId, CommentRequest request, String ip, String ua) {
		ExpenseRules.Actor actor = actor(user);
		Expense expense = requireReadable(actor, user, expenseId);
		require("reject", actor, expense);
		String reason = request == null ? null : trimToNull(request.comment());
		if (reason == null || reason.length() < 5) throw new ValidationException("comment", "motif obligatoire (5 caractères au moins)");

		if (expense.getStatus() == Status.JUSTIFIED) {
			return transition(user, actor, expense, "JUSTIFICATION_REJECTED", Status.DISBURSED, reason, List.of(), ip, ua);
		}

		if (expense.getStatus() == Status.LIQUIDATED || expense.getStatus() == Status.PAYMENT_ORDERED) {
			invoiceRepository.findFirstByExpenseIdOrderByCreatedAtDesc(expense.getId())
					.filter(invoice -> invoice.getEntryId() != null)
					.ifPresent(invoice -> accounting.reverseEntry(user, invoice.getEntryId(),
							new com.ong.se.finance.api.dto.AccountingDtos.ReverseRequest(LocalDate.now(),
									"Extourne (rejet) " + expense.getReference()), ip, ua));
		}
		purchaseOrderRepository.findByExpenseId(expense.getId()).filter(PurchaseOrder::isSigned).ifPresent(order -> {
			order.unsign();
			purchaseOrderRepository.save(order);
		});
		expense.resetDecisions();
		return transition(user, actor, expense, "REJECTED", Status.DRAFT, reason, List.of(), ip, ua);
	}

	// =========================================================================
	// Outils
	// =========================================================================

	private ExpenseView transition(AuthenticatedUser user, ExpenseRules.Actor actor, Expense expense, String action,
			Status to, String comment, List<UUID> documents, String ip, String ua) {
		Status from = expense.getStatus();
		expense.setStatus(to);
		expenseRepository.save(expense);
		record(user, expense, action, from, to, comment, documents, ip, ua);
		return toView(actor, expense, true);
	}

	private void record(AuthenticatedUser user, Expense expense, String action, Status from, Status to, String comment,
			List<UUID> documents, String ip, String ua) {
		eventRepository.save(new Event(expense.getId(), action, from == null ? null : from.name(), to == null ? null : to.name(),
				user.userId(), comment, writeIds(documents)));
		auditService.record(AuditService.ACTOR_USER, user.userId(), "EXPENSE_" + action, AuditService.OUTCOME_SUCCESS, null,
				"Expense", expense.getId().toString(), ip, ua);
		if (!"CREATED".equals(action) && !"UPDATED".equals(action)) {
			notifications.afterStep(user.userId(), expense, action, facts(expense), comment);
		}
	}

	/** Notifications du circuit ; injectees par setter pour ne pas alourdir le constructeur. */
	@org.springframework.beans.factory.annotation.Autowired
	void setNotifications(ExpenseNotifications notifications) {
		this.notifications = notifications;
	}

	/** Compte de tresorerie choisi (lot 3) : meme devise, et caisse pour un paiement en especes. */
	private TreasuryService.Treasury chosenTreasury(Expense expense, PaymentRequest request) {
		if (request.treasuryAccountId() == null) return null;
		TreasuryService.Treasury treasury = treasuryService.load(expense.getOrganizationId(), request.treasuryAccountId());
		if (!treasury.currency().equals(expense.getCurrency())) {
			throw new ValidationException("treasuryAccountId", "le compte est en " + treasury.currency() + ", la dépense en " + expense.getCurrency());
		}
		if (ExpenseEntries.isCash(parseMethod(request.method())) != treasury.isCash()) {
			throw new ValidationException("treasuryAccountId", "espèces : choisissez une caisse ; virement ou chèque : un compte bancaire");
		}
		return treasury;
	}

	private void requireFunds(Expense expense, String method, TreasuryService.Treasury chosen, BigDecimal amount) {
		if (chosen != null) treasuryService.requireFunds(chosen, amount);
		else entries.requireTreasury(expense, method, amount);
	}

	private void require(String action, ExpenseRules.Actor actor, Expense expense) {
		ExpenseRules.require(action, actor, expense, facts(expense));
	}

	private ExpenseRules.Facts facts(Expense expense) {
		boolean endorsement = settings(expense.getOrganizationId()).isCpEndorsementRequired();
		boolean poReady = expense.getKind() == Kind.PURCHASE_ORDER && purchaseOrderRepository.findByExpenseId(expense.getId()).isPresent();
		return new ExpenseRules.Facts(endorsement, poReady, requestedByCoordinator(expense));
	}

	/** R2 : demande faite par un coordinateur (le directeur la valide alors). */
	private boolean requestedByCoordinator(Expense expense) {
		List<String> roles = roleAssignments.findRoleCodesByUserId(expense.getRequestedBy());
		return roles.contains("COORD") || roles.contains("COORD_BIS");
	}

	private ExpenseRules.Actor actor(AuthenticatedUser user) {
		return new ExpenseRules.Actor(user.userId(), new HashSet<>(roleAssignments.findPermissionCodesByUserId(user.userId())),
				new HashSet<>(roleAssignments.findRoleCodesByUserId(user.userId())));
	}

	/** Meme organisation, projet du perimetre ; sans finance:read, seulement ses propres demandes. */
	private Expense requireReadable(ExpenseRules.Actor actor, AuthenticatedUser user, UUID expenseId) {
		UUID org = organizationOf(user);
		Expense expense = expenseRepository.findById(expenseId)
				.filter(item -> item.getOrganizationId().equals(org))
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		try {
			scopeGuard.requireProject(user.userId(), expense.getProjectId());
		} catch (RuntimeException e) {
			throw new NotFoundException(NOT_FOUND);
		}
		boolean own = user.userId().equals(expense.getRequestedBy());
		boolean involved = actor.permissions().stream().anyMatch(WORKFLOW_READERS::contains);
		if (!own && !involved) throw new NotFoundException(NOT_FOUND);
		return expense;
	}

	private void requireAvailable(Expense expense, BigDecimal amount) {
		BudgetAvailability.LineExecution line = availability.line(expense.getBudgetLineId(), expense.getId());
		if (line != null && line.available().compareTo(amount) < 0) {
			throw new ConflictException("Disponible insuffisant sur la ligne " + line.code() + " : "
					+ line.available().toPlainString() + " " + line.currency() + " pour " + amount.toPlainString() + ".");
		}
	}

	/** Meme demandeur, meme ligne, 7 jours glissants : somme au-dela du plafond -> alerte. */
	private boolean splitSuspected(Expense expense, FinanceSettings settings) {
		Instant since = Instant.now().minus(7, ChronoUnit.DAYS);
		BigDecimal sum = expenseRepository.findByRequestedByAndBudgetLineIdAndKindAndCreatedAtAfter(expense.getRequestedBy(),
				expense.getBudgetLineId(), Kind.PETTY, since).stream()
				.filter(item -> item.getStatus() != Status.CANCELLED && item.getStatus() != Status.DRAFT || item.getId().equals(expense.getId()))
				.map(Expense::effectiveAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		return sum.compareTo(settings.getPettyExpenseCeiling()) > 0;
	}

	private FinanceSettings settings(UUID org) {
		return settingsRepository.findById(org).orElseGet(() -> new FinanceSettings(org));
	}

	private BudgetLine requireBudgetLine(UUID budgetLineId, UUID projectId) {
		if (budgetLineId == null) throw new ValidationException("budgetLineId", "requis");
		BudgetLine line = budgetLineRepository.findById(budgetLineId)
				.orElseThrow(() -> new ValidationException("budgetLineId", "ligne budgétaire introuvable"));
		if (!line.getProject().getId().equals(projectId)) throw new ValidationException("budgetLineId", "ligne hors projet");
		return line;
	}

	private Supplier requireSupplier(UUID org, UUID supplierId) {
		return supplierRepository.findById(supplierId)
				.filter(item -> item.getOrganizationId().equals(org))
				.orElseThrow(() -> new ValidationException("supplierId", "fournisseur introuvable"));
	}

	private FinAccount supplierAccount(Expense expense, Supplier supplier) {
		return supplier.getAccount() != null ? supplier.getAccount() : entries.account(expense, ExpenseEntries.SUPPLIERS);
	}

	private FinAccount requireCharge(Expense expense) {
		if (expense.getAccount() == null) throw new ConflictException("Dépense non imputée.");
		return expense.getAccount();
	}

	private FinAccount resolveAccount(UUID org, UUID accountId, String accountNumber) {
		Optional<FinAccount> account = accountId != null
				? accountRepository.findById(accountId).filter(item -> item.getOrganizationId().equals(org))
				: accountNumber == null ? Optional.empty() : accountRepository.findByOrganizationIdAndNumber(org, accountNumber.trim());
		FinAccount resolved = account.orElseThrow(() -> new ValidationException("accountNumber", "compte introuvable"));
		if (!resolved.isActive()) throw new ValidationException("accountNumber", "compte inactif");
		return resolved;
	}

	private com.ong.se.project.domain.ProjectRef projectRef(Expense expense) {
		return budgetLineRepository.findById(expense.getBudgetLineId()).map(BudgetLine::getProject)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private UUID organizationOf(AuthenticatedUser user) {
		return userRepository.findById(user.userId())
				.filter(item -> item.getOrganization() != null)
				.map(item -> item.getOrganization().getId())
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private ExpenseView toView(ExpenseRules.Actor actor, Expense e, boolean detailed) {
		BudgetLine line = budgetLineRepository.findById(e.getBudgetLineId()).orElse(null);
		PurchaseOrder order = detailed || e.getKind() == Kind.PURCHASE_ORDER ? purchaseOrderRepository.findByExpenseId(e.getId()).orElse(null) : null;
		Delivery delivery = detailed ? deliveryRepository.findByExpenseIdOrderByCreatedAtAsc(e.getId()).stream().reduce((a, b) -> b).orElse(null) : null;
		Invoice invoice = detailed ? invoiceRepository.findFirstByExpenseIdOrderByCreatedAtDesc(e.getId()).orElse(null) : null;
		Payment payment = detailed ? paymentRepository.findFirstByExpenseIdOrderByCreatedAtDesc(e.getId()).orElse(null) : null;
		Justification justification = detailed ? justificationRepository.findByExpenseId(e.getId()).orElse(null) : null;
		BigDecimal available = detailed ? Optional.ofNullable(availability.line(e.getBudgetLineId(), null))
				.map(BudgetAvailability.LineExecution::available).orElse(null) : null;

		boolean overdue = (e.getStatus() == Status.DISBURSED) && e.getDueJustificationAt() != null
				&& LocalDate.now().isAfter(e.getDueJustificationAt());
		ExpenseRules.Facts facts = new ExpenseRules.Facts(settings(e.getOrganizationId()).isCpEndorsementRequired(),
				order != null, requestedByCoordinator(e));

		return new ExpenseView(e.getId(), e.getReference(), e.getKind().name(), e.getProjectId(), e.getBudgetLineId(),
				line == null ? null : line.getCode(), e.getObject(), e.getJustification(), e.getEstimatedAmount(), e.getAmount(),
				e.getCurrency(), e.getStatus().name(), e.getRequestedBy(), e.getSupplier() == null ? null : e.getSupplier().getId(),
				e.getSupplier() == null ? null : e.getSupplier().getName(), e.getAccount() == null ? null : e.getAccount().getId(),
				e.getAccount() == null ? null : e.getAccount().getNumber(), e.getComponentId(), e.getSubcomponentId(),
				e.getActivityId(), e.getDonorId(), e.getZoneId(), readIds(e.getQuoteDocumentIds()), e.isSplitWarning(),
				e.getDueJustificationAt(), overdue, e.getValidatedBy(), e.getValidatedAt(), e.getCreatedAt(), e.getUpdatedAt(),
				e.getVersion(),
				order == null ? null : new PurchaseOrderView(order.getId(), order.getNumber(), order.getSupplier().getId(),
						order.getSupplier().getName(), order.getAmount(), order.getCurrency(), order.getLinesJson(),
						order.getPreparedBy(), order.getPreparedAt(), order.getSignedBy(), order.getSignedAt()),
				delivery == null ? null : new DeliveryView(delivery.getReceivedAt(), delivery.getReceivedBy(), delivery.getNote(),
						readIds(delivery.getDocumentIds())),
				invoice == null ? null : new InvoiceView(invoice.getNumber(), invoice.getInvoiceDate(), invoice.getAmount(),
						invoice.getDocumentId(), invoice.getGapPercent(), invoice.getEntryId()),
				payment == null ? null : new PaymentView(payment.getMethod(), payment.getJournal().getCode(), payment.getAmount(),
						payment.getPaidAt(), payment.getOrderedBy(), payment.getExecutedBy(), payment.getProofDocumentId(),
						payment.getEntryId()),
				justification == null ? null : new JustificationView(justification.getLinesJson(), justification.getReturnedAmount(),
						justification.getSubmittedBy(), justification.getSubmittedAt(), justification.getCheckedBy()),
				available, ExpenseRules.available(actor, e, facts),
				detailed ? nameOf(e.getRequestedBy()) : null,
				detailed ? nameOf(e.getValidatedBy()) : null);
	}

	/**
	 * Nom affiche d'un utilisateur de l'organisation. Envoye avec la depense : sans cela, un
	 * profil qui ne lit pas l'annuaire (le comptable) ne verrait que des identifiants.
	 */
	private String nameOf(UUID userId) {
		if (userId == null) {
			return null;
		}
		return userRepository.findById(userId)
				.map(user -> (user.getFirstName() + " " + user.getLastName()).trim())
				.orElse(null);
	}

	/**
	 * Un paiement est un fait constaté : pas dans le futur, dans la période du projet, et jamais
	 * avant la validation qui l'autorise.
	 */
	private void requirePaymentDate(Expense expense, LocalDate paidAt) {
		period.requireObserved(expense.getProjectId(), paidAt, "paidAt", "Le paiement");
		if (expense.getValidatedAt() != null) {
			LocalDate validated = expense.getValidatedAt().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
			if (paidAt.isBefore(validated)) {
				throw new com.ong.se.common.error.ValidationException("paidAt", "Le paiement ("
						+ paidAt.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
						+ ") ne peut pas précéder la validation de la dépense ("
						+ validated.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ").");
			}
		}
	}

	private static Kind parseKind(String raw) {
		try {
			return Kind.valueOf(raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new ValidationException("kind", "valeur attendue PURCHASE_ORDER, PETTY ou ADVANCE");
		}
	}

	private static Status parseStatus(String raw) {
		try {
			return Status.valueOf(raw.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new ValidationException("status", "état inconnu");
		}
	}

	private static String parseMethod(String raw) {
		String method = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
		if (!METHODS.contains(method)) {
			throw new ValidationException("method", "TRANSFER, CHEQUE ou CASH (mobile money non activé)");
		}
		return method;
	}

	private static BigDecimal positive(BigDecimal value, String field) {
		if (value == null || value.signum() <= 0) throw new ValidationException(field, "montant strictement positif requis");
		return value.setScale(2, RoundingMode.HALF_UP);
	}

	private static BigDecimal nonNegative(BigDecimal value, String field) {
		if (value.signum() < 0) throw new ValidationException(field, "montant négatif");
		return value.setScale(2, RoundingMode.HALF_UP);
	}

	private String writeIds(List<UUID> ids) {
		return objectMapper.writeValueAsString(ids == null ? List.of() : ids.stream().distinct().toList());
	}

	private List<UUID> readIds(String json) {
		try {
			List<UUID> ids = objectMapper.readValue(json == null ? "[]" : json, new TypeReference<List<UUID>>() { });
			return ids == null ? List.of() : ids;
		} catch (RuntimeException e) {
			return List.of();
		}
	}

	private List<Map<String, Object>> readLines(String json) {
		try {
			return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() { });
		} catch (RuntimeException e) {
			return List.of();
		}
	}

	private static String commentOf(CommentRequest request) {
		return request == null ? null : trimToNull(request.comment());
	}

	private static String commentOf(String comment) {
		return trimToNull(comment);
	}

	private static String required(String value, String field) {
		if (value == null || value.isBlank()) throw new ValidationException(field, "requis");
		return value.trim();
	}

	private static String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
