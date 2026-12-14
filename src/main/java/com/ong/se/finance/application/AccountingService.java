// Socle comptable M11 (lot 1) : plan de comptes, journaux, periodes, ecritures, extourne.
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.finance.api.dto.AccountingDtos.AccountRequest;
import com.ong.se.finance.api.dto.AccountingDtos.AccountView;
import com.ong.se.finance.api.dto.AccountingDtos.EntryRequest;
import com.ong.se.finance.api.dto.AccountingDtos.EntryView;
import com.ong.se.finance.api.dto.AccountingDtos.JournalRequest;
import com.ong.se.finance.api.dto.AccountingDtos.JournalView;
import com.ong.se.finance.api.dto.AccountingDtos.LineInput;
import com.ong.se.finance.api.dto.AccountingDtos.LineView;
import com.ong.se.finance.api.dto.AccountingDtos.PeriodView;
import com.ong.se.finance.api.dto.AccountingDtos.ReverseRequest;
import com.ong.se.finance.domain.FinAccount;
import com.ong.se.finance.domain.FinJournal;
import com.ong.se.finance.domain.FiscalPeriod;
import com.ong.se.finance.domain.JournalEntry;
import com.ong.se.finance.domain.JournalLine;
import com.ong.se.finance.infrastructure.FinAccountRepository;
import com.ong.se.finance.infrastructure.FinJournalRepository;
import com.ong.se.finance.infrastructure.FiscalPeriodRepository;
import com.ong.se.finance.infrastructure.JournalEntryRepository;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;

import jakarta.persistence.EntityManager;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Regles de la specification (section 1) appliquees ici :
 * <ul>
 * <li>R5 : une ecriture validee ne se modifie ni ne se supprime (aucun endpoint, et la base
 * refuse) ; numero continu par journal attribue a la validation, sous verrou ; annulation
 * par extourne, qui garde les deux ecritures ;</li>
 * <li>R6 : total debit = total credit (et non nul) avant validation, sinon 422 ;</li>
 * <li>R7 : aucune ecriture dans une periode cloturee (409) ;</li>
 * <li>R3 applique aux ecritures manuelles : on ne valide pas sa propre ecriture ;</li>
 * <li>R9 : une ecriture a une seule devise ; les etats totalisent par devise.</li>
 * </ul>
 */
@Service
public class AccountingService {

	private static final String NOT_FOUND = "Ressource introuvable.";
	private static final String DEFAULT_CURRENCY = "XOF";

	private final FinAccountRepository accountRepository;
	private final FinJournalRepository journalRepository;
	private final FiscalPeriodRepository periodRepository;
	private final JournalEntryRepository entryRepository;
	private final UserRepository userRepository;
	private final ProjectRefRepository projectRepository;
	private final ScopeGuard scopeGuard;
	private final PermissionEvaluator permissionEvaluator;
	private final AuditService auditService;
	private final ObjectMapper objectMapper;
	private final EntityManager entityManager;

	public AccountingService(FinAccountRepository accountRepository, FinJournalRepository journalRepository,
			FiscalPeriodRepository periodRepository, JournalEntryRepository entryRepository,
			UserRepository userRepository, ProjectRefRepository projectRepository, ScopeGuard scopeGuard,
			PermissionEvaluator permissionEvaluator, AuditService auditService, ObjectMapper objectMapper,
			EntityManager entityManager) {
		this.accountRepository = accountRepository;
		this.journalRepository = journalRepository;
		this.periodRepository = periodRepository;
		this.entryRepository = entryRepository;
		this.userRepository = userRepository;
		this.projectRepository = projectRepository;
		this.scopeGuard = scopeGuard;
		this.permissionEvaluator = permissionEvaluator;
		this.auditService = auditService;
		this.objectMapper = objectMapper;
		this.entityManager = entityManager;
	}

	// =========================================================================
	// Plan de comptes et journaux
	// =========================================================================

	@Transactional(readOnly = true)
	public List<AccountView> accounts(AuthenticatedUser actor) {
		return accountRepository.findByOrganizationIdOrderByNumberAsc(organizationOf(actor)).stream()
				.map(AccountingService::toView)
				.toList();
	}

	@Transactional
	public AccountView createAccount(AuthenticatedUser actor, AccountRequest request, String ip, String ua) {
		UUID org = organizationOf(actor);
		String number = requireAccountNumber(request.number());
		String label = required(request.label(), "label");
		if (accountRepository.findByOrganizationIdAndNumber(org, number).isPresent()) {
			throw new ConflictException("Le compte " + number + " existe déjà.");
		}

		List<String> existing = accountRepository.findByOrganizationIdOrderByNumberAsc(org).stream()
				.map(FinAccount::getNumber)
				.toList();
		FinAccount account = new FinAccount(org, number, label, ChartOfAccounts.parentOf(number, existing), false);
		accountRepository.save(account);
		audit(actor, "FINANCE_ACCOUNT_CREATED", "FinAccount", account.getId(), ip, ua);
		return toView(account);
	}

	/** Seuls le libelle et l'activation changent : le numero porte l'historique des ecritures. */
	@Transactional
	public AccountView updateAccount(AuthenticatedUser actor, UUID accountId, AccountRequest request, String ip, String ua) {
		FinAccount account = requireAccount(organizationOf(actor), accountId);
		if (request.number() != null && !request.number().trim().equals(account.getNumber())) {
			throw new ValidationException("number", "non modifiable : créez un nouveau compte");
		}
		if (request.label() != null) account.setLabel(required(request.label(), "label"));
		if (request.active() != null) account.setActive(request.active());
		accountRepository.save(account);
		audit(actor, "FINANCE_ACCOUNT_UPDATED", "FinAccount", account.getId(), ip, ua);
		return toView(account);
	}

	/**
	 * Installe le plan de comptes et les journaux par defaut (comptes absents seulement) :
	 * sans effet sur une organisation deja parametree. Renvoie le nombre d'elements crees.
	 */
	@Transactional
	public Map<String, Integer> initialize(AuthenticatedUser actor, String ip, String ua) {
		UUID org = organizationOf(actor);
		List<String> numbers = new ArrayList<>(accountRepository.findByOrganizationIdOrderByNumberAsc(org).stream()
				.map(FinAccount::getNumber)
				.toList());

		int accounts = 0;
		for (ChartOfAccounts.DefaultAccount item : ChartOfAccounts.ACCOUNTS) {
			if (numbers.contains(item.number())) continue;
			String parent = ChartOfAccounts.parentOf(item.number(), numbers);
			accountRepository.save(new FinAccount(org, item.number(), item.label(), parent, true));
			numbers.add(item.number());
			accounts++;
		}

		int journals = 0;
		for (ChartOfAccounts.DefaultJournal item : ChartOfAccounts.JOURNALS) {
			if (journalRepository.findByOrganizationIdAndCode(org, item.code()).isPresent()) continue;
			journalRepository.save(new FinJournal(org, item.code(), item.label(), item.type()));
			journals++;
		}

		audit(actor, "FINANCE_CHART_INITIALIZED", "Organization", org, ip, ua);
		return Map.of("accounts", accounts, "journals", journals);
	}

	@Transactional(readOnly = true)
	public List<JournalView> journals(AuthenticatedUser actor) {
		return journalRepository.findByOrganizationIdOrderByCodeAsc(organizationOf(actor)).stream()
				.map(AccountingService::toView)
				.toList();
	}

	@Transactional
	public JournalView createJournal(AuthenticatedUser actor, JournalRequest request, String ip, String ua) {
		UUID org = organizationOf(actor);
		String code = request.code().trim().toUpperCase(Locale.ROOT);
		if (!code.matches("[A-Z0-9]{1,10}")) throw new ValidationException("code", "1 à 10 lettres ou chiffres");
		if (journalRepository.findByOrganizationIdAndCode(org, code).isPresent()) {
			throw new ConflictException("Le journal " + code + " existe déjà.");
		}

		FinJournal.Type type;
		try {
			type = FinJournal.Type.valueOf(request.type().trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new ValidationException("type", "valeur attendue PURCHASES, BANK, CASH ou MISC");
		}

		FinJournal journal = new FinJournal(org, code, request.label().trim(), type);
		journalRepository.save(journal);
		audit(actor, "FINANCE_JOURNAL_CREATED", "FinJournal", journal.getId(), ip, ua);
		return toView(journal);
	}

	// =========================================================================
	// Periodes (R7)
	// =========================================================================

	@Transactional(readOnly = true)
	public List<PeriodView> periods(AuthenticatedUser actor) {
		return periodRepository.findByOrganizationIdOrderByYearDescMonthDesc(organizationOf(actor)).stream()
				.map(AccountingService::toView)
				.toList();
	}

	/**
	 * Cloture d'un mois : refusee s'il reste des brouillons dates dans le mois, ou si un mois
	 * anterieur est encore ouvert (les clotures se font dans l'ordre).
	 */
	@Transactional
	public PeriodView closePeriod(AuthenticatedUser actor, UUID periodId, String ip, String ua) {
		UUID org = organizationOf(actor);
		FiscalPeriod period = periodRepository.findById(periodId)
				.filter(item -> item.getOrganizationId().equals(org))
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (!period.isOpen()) throw new ConflictException("Cette période est déjà clôturée.");

		LocalDate first = LocalDate.of(period.getYear(), period.getMonth(), 1);
		LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
		long drafts = entryRepository.countDrafts(org, first, last);
		if (drafts > 0) {
			throw new ConflictException(drafts + " écriture(s) en brouillon dans ce mois : validez-les ou supprimez-les.");
		}

		boolean earlierOpen = periodRepository.findByOrganizationIdOrderByYearDescMonthDesc(org).stream()
				.anyMatch(item -> item.isOpen() && (item.getYear() * 12 + item.getMonth()) < (period.getYear() * 12 + period.getMonth()));
		if (earlierOpen) throw new ConflictException("Clôturez d'abord les mois précédents.");

		period.close(actor.userId());
		periodRepository.save(period);
		audit(actor, "PERIOD_CLOSED", "FiscalPeriod", period.getId(), ip, ua);
		return toView(period);
	}

	/** Periode du mois de la date, creee ouverte si besoin ; refus si elle est cloturee (R7). */
	private FiscalPeriod requireOpenPeriod(UUID org, LocalDate date) {
		short year = (short) date.getYear();
		short month = (short) date.getMonthValue();
		FiscalPeriod period = periodRepository.findByOrganizationIdAndYearAndMonth(org, year, month).orElse(null);
		// Mois jamais ouvert, mais un mois posterieur est clos (cloture mensuelle ou annuelle) :
		// on ne rouvre pas le passe.
		if (period == null && periodRepository.existsClosedAfter(org, year, month)) {
			throw new ApiException(ErrorCode.PERIOD_CLOSED,
					"La période " + String.format("%02d/%d", date.getMonthValue(), date.getYear()) + " est clôturée.");
		}
		if (period == null) period = periodRepository.save(new FiscalPeriod(org, date.getYear(), date.getMonthValue()));
		if (!period.isOpen()) {
			throw new ApiException(ErrorCode.PERIOD_CLOSED,
					"La période " + String.format("%02d/%d", date.getMonthValue(), date.getYear()) + " est clôturée.");
		}
		return period;
	}

	// =========================================================================
	// Ecritures
	// =========================================================================

	@Transactional(readOnly = true)
	public Page<EntryView> entries(AuthenticatedUser actor, UUID journalId, LocalDate from, LocalDate to, String status,
			UUID projectId, Pageable pageable) {
		UUID org = organizationOf(actor);
		Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
		if (projectId != null) scopeGuard.requireProject(actor.userId(), projectId);

		Specification<JournalEntry> spec = (root, query, cb) -> cb.equal(root.get("organizationId"), org);
		if (journalId != null) spec = spec.and((root, query, cb) -> cb.equal(root.get("journal").get("id"), journalId));
		if (from != null) spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("entryDate"), from));
		if (to != null) spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("entryDate"), to));
		if (status != null && !status.isBlank()) {
			JournalEntry.Status parsed = parseStatus(status);
			spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), parsed));
		}

		// Projet demande, ou portee restreinte : une ligne au moins sur un projet visible.
		Set<UUID> projects = projectId != null ? Set.of(projectId) : restriction.orElse(null);
		if (projects != null) {
			if (projects.isEmpty()) return Page.empty(pageable);
			spec = spec.and((root, query, cb) -> {
				var sub = query.subquery(UUID.class);
				var line = sub.from(JournalLine.class);
				sub.select(line.get("id")).where(cb.equal(line.get("entry"), root), line.get("projectId").in(projects));
				return cb.exists(sub);
			});
		}

		return entryRepository.findAll(spec, pageable).map(entry -> toView(actor, entry));
	}

	@Transactional(readOnly = true)
	public EntryView entry(AuthenticatedUser actor, UUID entryId) {
		return toView(actor, requireReadableEntry(actor, entryId));
	}

	/** Ecriture manuelle (operations diverses) en brouillon : sans numero, encore modifiable. */
	@Transactional
	public EntryView createEntry(AuthenticatedUser actor, EntryRequest request, String ip, String ua) {
		UUID org = organizationOf(actor);
		FinJournal journal = requireJournal(org, request.journalId());
		requireOpenPeriod(org, request.entryDate());

		JournalEntry entry = new JournalEntry(org, journal, request.entryDate(), request.label().trim(),
				currencyOf(request.currency()), actor.userId());
		entry.setDocumentIds(writeIds(request.documentIds()));
		entry.replaceLines(toLines(actor, org, request.lines()));
		entryRepository.save(entry);
		audit(actor, "ENTRY_CREATED", "JournalEntry", entry.getId(), ip, ua);
		return toView(actor, entry);
	}

	@Transactional
	public EntryView updateEntry(AuthenticatedUser actor, UUID entryId, EntryRequest request, String ip, String ua) {
		UUID org = organizationOf(actor);
		JournalEntry entry = requireDraftEditable(actor, entryId);
		requireOpenPeriod(org, request.entryDate());

		entry.setJournal(requireJournal(org, request.journalId()));
		entry.setEntryDate(request.entryDate());
		entry.setLabel(request.label().trim());
		entry.setCurrency(currencyOf(request.currency()));
		entry.setDocumentIds(writeIds(request.documentIds()));
		entry.replaceLines(toLines(actor, org, request.lines()));
		entryRepository.save(entry);
		audit(actor, "ENTRY_UPDATED", "JournalEntry", entry.getId(), ip, ua);
		return toView(actor, entry);
	}

	@Transactional
	public void deleteEntry(AuthenticatedUser actor, UUID entryId, String ip, String ua) {
		JournalEntry entry = requireDraftEditable(actor, entryId);
		audit(actor, "ENTRY_DELETED", "JournalEntry", entry.getId(), ip, ua);
		entryRepository.delete(entry);
	}

	/** Validation d'une ecriture manuelle par un autre que son auteur (R3), equilibree (R6). */
	@Transactional
	public EntryView postEntry(AuthenticatedUser actor, UUID entryId, String ip, String ua) {
		JournalEntry entry = requireReadableEntry(actor, entryId);
		if (entry.isPosted()) throw new ConflictException("Cette écriture est déjà validée.");
		if (actor.userId().equals(entry.getCreatedBy())) {
			throw new ApiException(ErrorCode.ACCESS_DENIED, "Vous ne pouvez pas valider votre propre écriture.");
		}

		post(entry, actor.userId());
		audit(actor, "ENTRY_POSTED", "JournalEntry", entry.getId(), ip, ua);
		return toView(actor, entry);
	}

	/**
	 * Extourne : cree et valide l'ecriture inverse (memes comptes et imputations, debit et
	 * credit permutes) ; l'ecriture d'origine reste, marquee « extournee ».
	 */
	@Transactional
	public EntryView reverseEntry(AuthenticatedUser actor, UUID entryId, ReverseRequest request, String ip, String ua) {
		JournalEntry original = requireReadableEntry(actor, entryId);
		if (!original.isPosted()) throw new ConflictException("Un brouillon se supprime, il ne s'extourne pas.");
		if (original.getReversedBy() != null) throw new ConflictException("Cette écriture est déjà extournée.");
		if (original.getReversalOf() != null) throw new ConflictException("Une extourne ne s'extourne pas.");

		LocalDate date = request == null || request.entryDate() == null ? LocalDate.now() : request.entryDate();
		String label = request != null && request.label() != null && !request.label().isBlank()
				? request.label().trim()
				: "Extourne de " + original.getNumber();

		JournalEntry reversal = new JournalEntry(original.getOrganizationId(), original.getJournal(), date, label,
				original.getCurrency(), actor.userId());
		reversal.setSource("REVERSAL", original.getId());
		reversal.setReversalOf(original.getId());
		reversal.replaceLines(original.getLines().stream().map(JournalLine::reversed).toList());
		entryRepository.save(reversal);
		post(reversal, actor.userId());

		original.setReversedBy(reversal.getId());
		entryRepository.save(original);
		audit(actor, "ENTRY_REVERSED", "JournalEntry", original.getId(), ip, ua);
		return toView(actor, reversal);
	}

	/**
	 * Valide une ecriture : periode ouverte (R7), equilibre (R6), puis numero suivant du journal
	 * pris sous verrou (R5). Le brouillon et ses lignes sont ecrits avant le passage en POSTED,
	 * car la base refuse ensuite toute modification des lignes.
	 */
	void post(JournalEntry entry, UUID userId) {
		requireOpenPeriod(entry.getOrganizationId(), entry.getEntryDate());
		requireBalanced(entry);

		entityManager.flush();
		FinJournal journal = journalRepository.lockById(entry.getJournal().getId())
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (!journal.isActive()) throw new ConflictException("Journal inactif.");

		String number = String.format("%s-%d-%06d", journal.getCode(), entry.getEntryDate().getYear(), journal.takeNextNumber());
		journalRepository.save(journal);
		entry.post(number, userId);
		entryRepository.save(entry);
	}

	private static void requireBalanced(JournalEntry entry) {
		if (entry.getLines().size() < 2) {
			throw new ApiException(ErrorCode.UNBALANCED_ENTRY, "Une écriture compte au moins deux lignes.");
		}
		BigDecimal debit = entry.totalDebit();
		BigDecimal credit = entry.totalCredit();
		if (debit.signum() <= 0 || debit.compareTo(credit) != 0) {
			throw new ApiException(ErrorCode.UNBALANCED_ENTRY,
					"Écriture déséquilibrée : débit " + debit.toPlainString() + ", crédit " + credit.toPlainString() + ".");
		}
	}

	// =========================================================================
	// Lignes
	// =========================================================================

	private List<JournalLine> toLines(AuthenticatedUser actor, UUID org, List<LineInput> inputs) {
		List<JournalLine> lines = new ArrayList<>();
		int index = 0;
		for (LineInput input : inputs) {
			String field = "lines[" + index++ + "]";
			FinAccount account = resolveAccount(org, input, field);
			BigDecimal debit = amount(input.debit(), field + ".debit");
			BigDecimal credit = amount(input.credit(), field + ".credit");
			if ((debit.signum() > 0) == (credit.signum() > 0)) {
				throw new ValidationException(field, "un montant au débit OU au crédit, strictement positif");
			}
			if (input.projectId() != null) requireProjectInOrganization(actor, org, input.projectId(), field);

			JournalLine line = new JournalLine(account, debit, credit, trimToNull(input.label()));
			line.setAnalytics(input.projectId(), input.componentId(), input.subcomponentId(), input.activityId(),
					input.donorId(), input.zoneId(), input.budgetLineId());
			lines.add(line);
		}
		return lines;
	}

	private FinAccount resolveAccount(UUID org, LineInput input, String field) {
		Optional<FinAccount> account = input.accountId() != null
				? accountRepository.findById(input.accountId()).filter(item -> item.getOrganizationId().equals(org))
				: input.accountNumber() == null ? Optional.empty()
						: accountRepository.findByOrganizationIdAndNumber(org, input.accountNumber().trim());
		FinAccount resolved = account.orElseThrow(() -> new ValidationException(field + ".account", "compte introuvable"));
		if (!resolved.isActive()) throw new ValidationException(field + ".account", "compte inactif : " + resolved.getNumber());
		return resolved;
	}

	private void requireProjectInOrganization(AuthenticatedUser actor, UUID org, UUID projectId, String field) {
		ProjectRef project = projectRepository.findById(projectId)
				.orElseThrow(() -> new ValidationException(field + ".projectId", "projet introuvable"));
		if (project.getOrganization() == null || !project.getOrganization().getId().equals(org)) {
			throw new ValidationException(field + ".projectId", "projet introuvable");
		}
		scopeGuard.requireProject(actor.userId(), projectId);
	}

	private static BigDecimal amount(BigDecimal value, String field) {
		if (value == null) return BigDecimal.ZERO;
		if (value.signum() < 0) throw new ValidationException(field, "montant négatif");
		if (value.scale() > 2 && value.stripTrailingZeros().scale() > 2) {
			throw new ValidationException(field, "deux décimales au plus");
		}
		return value.setScale(2, java.math.RoundingMode.UNNECESSARY);
	}

	// =========================================================================
	// Acces et vues
	// =========================================================================

	private UUID organizationOf(AuthenticatedUser actor) {
		User user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (user.getOrganization() == null) throw new NotFoundException(NOT_FOUND);
		return user.getOrganization().getId();
	}

	private FinAccount requireAccount(UUID org, UUID accountId) {
		return accountRepository.findById(accountId)
				.filter(item -> item.getOrganizationId().equals(org))
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private FinJournal requireJournal(UUID org, UUID journalId) {
		FinJournal journal = journalRepository.findById(journalId)
				.filter(item -> item.getOrganizationId().equals(org))
				.orElseThrow(() -> new ValidationException("journalId", "journal introuvable"));
		if (!journal.isActive()) throw new ValidationException("journalId", "journal inactif");
		return journal;
	}

	/** Meme organisation ; pour une portee restreinte, au moins une ligne sur un projet visible. */
	private JournalEntry requireReadableEntry(AuthenticatedUser actor, UUID entryId) {
		UUID org = organizationOf(actor);
		JournalEntry entry = entryRepository.findById(entryId)
				.filter(item -> item.getOrganizationId().equals(org))
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));

		Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
		if (restriction.isPresent()) {
			boolean visible = entry.getLines().stream()
					.anyMatch(line -> line.getProjectId() != null && restriction.get().contains(line.getProjectId()));
			if (!visible) throw new NotFoundException(NOT_FOUND);
		}
		return entry;
	}

	/** Brouillon modifiable par son auteur, ou par un valideur (journal:approve). */
	private JournalEntry requireDraftEditable(AuthenticatedUser actor, UUID entryId) {
		JournalEntry entry = requireReadableEntry(actor, entryId);
		if (entry.isPosted()) throw new ConflictException("Écriture validée : utilisez l'extourne.");
		boolean author = actor.userId().equals(entry.getCreatedBy());
		if (!author && !permissionEvaluator.hasPermission(actor.userId(), "journal:approve")) {
			throw new ApiException(ErrorCode.ACCESS_DENIED, "Seul l'auteur ou un valideur modifie ce brouillon.");
		}
		return entry;
	}

	private List<String> availableActions(AuthenticatedUser actor, JournalEntry entry) {
		boolean approver = permissionEvaluator.hasPermission(actor.userId(), "journal:approve");
		boolean author = actor.userId().equals(entry.getCreatedBy());
		List<String> actions = new ArrayList<>();
		if (!entry.isPosted()) {
			if (approver && !author) actions.add("POST");
			if (author || approver) {
				actions.add("UPDATE");
				actions.add("DELETE");
			}
		} else if (approver && entry.getReversedBy() == null && entry.getReversalOf() == null) {
			actions.add("REVERSE");
		}
		return actions;
	}

	private EntryView toView(AuthenticatedUser actor, JournalEntry e) {
		List<LineView> lines = e.getLines().stream()
				.map(line -> new LineView(line.getLineNo(), line.getAccount().getId(), line.getAccount().getNumber(),
						line.getAccount().getLabel(), line.getDebit(), line.getCredit(), line.getLabel(),
						line.getProjectId(), line.getComponentId(), line.getSubcomponentId(), line.getActivityId(),
						line.getDonorId(), line.getZoneId(), line.getBudgetLineId()))
				.toList();
		return new EntryView(e.getId(), e.getJournal().getId(), e.getJournal().getCode(), e.getNumber(),
				e.getEntryDate(), e.getLabel(), e.getCurrency(), e.getSourceType(), e.getSourceId(),
				e.getStatus().name(), e.getReversalOf(), e.getReversedBy(), e.totalDebit(), e.totalCredit(),
				readIds(e.getDocumentIds()), e.getCreatedBy(), e.getCreatedAt(), e.getPostedBy(), e.getPostedAt(),
				e.getVersion(), lines, availableActions(actor, e));
	}

	private static AccountView toView(FinAccount a) {
		return new AccountView(a.getId(), a.getNumber(), a.getLabel(), a.getAccountClass(), a.getParentNumber(),
				a.getKind().name(), a.isReference(), a.isActive());
	}

	private static JournalView toView(FinJournal j) {
		return new JournalView(j.getId(), j.getCode(), j.getLabel(), j.getType().name(), j.getNextNumber(), j.isActive());
	}

	private static PeriodView toView(FiscalPeriod p) {
		return new PeriodView(p.getId(), p.getYear(), p.getMonth(), p.getStatus().name(), p.getClosedAt(), p.getClosedBy());
	}

	// =========================================================================
	// Outils
	// =========================================================================

	private static String requireAccountNumber(String raw) {
		String number = raw == null ? "" : raw.trim();
		if (!number.matches("[1-9][0-9]{1,19}")) {
			throw new ValidationException("number", "2 à 20 chiffres, le premier (classe) de 1 à 9");
		}
		return number;
	}

	private static String currencyOf(String raw) {
		if (raw == null || raw.isBlank()) return DEFAULT_CURRENCY;
		String currency = raw.trim().toUpperCase(Locale.ROOT);
		if (!currency.matches("[A-Z]{3}")) throw new ValidationException("currency", "code ISO à 3 lettres");
		return currency;
	}

	private static JournalEntry.Status parseStatus(String raw) {
		try {
			return JournalEntry.Status.valueOf(raw.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new ValidationException("status", "valeur attendue DRAFT ou POSTED");
		}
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

	private static String required(String value, String field) {
		if (value == null || value.isBlank()) throw new ValidationException(field, "requis");
		return value.trim();
	}

	private static String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private void audit(AuthenticatedUser actor, String action, String entityType, UUID entityId, String ip, String ua) {
		auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null,
				entityType, entityId == null ? null : entityId.toString(), ip, ua);
	}
}
