// Conventions bailleurs M11 (lot 4) : tranches, reception des fonds, situation et rapport.
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.document.application.EvidenceGuard;
import com.ong.se.finance.api.dto.DonorDtos.AgreementDefaults;
import com.ong.se.finance.api.dto.DonorDtos.AgreementRequest;
import com.ong.se.finance.api.dto.DonorDtos.DocumentsRequest;
import com.ong.se.finance.api.dto.DonorDtos.DossierActivity;
import com.ong.se.finance.api.dto.DonorDtos.DossierExpense;
import com.ong.se.finance.api.dto.DonorDtos.FundRequestInput;
import com.ong.se.finance.api.dto.DonorDtos.SendRequest;
import com.ong.se.finance.api.dto.DonorDtos.TrancheDossier;
import com.ong.se.finance.api.dto.DonorDtos.AgreementView;
import com.ong.se.finance.api.dto.DonorDtos.FinancialReport;
import com.ong.se.finance.api.dto.DonorDtos.FundsStatement;
import com.ong.se.finance.api.dto.DonorDtos.ReceiveRequest;
import com.ong.se.finance.api.dto.DonorDtos.ReportLine;
import com.ong.se.finance.api.dto.DonorDtos.TrancheInput;
import com.ong.se.finance.api.dto.DonorDtos.TrancheView;
import com.ong.se.finance.application.PostingService.Posting;
import com.ong.se.finance.domain.JournalEntry;

/**
 * Une convention lie un bailleur a un projet, pour un montant verse en tranches. La reception
 * d'une tranche passe l'ecriture D 52x / C 458 « fonds recus du bailleur » [compte a valider
 * par l'expert-comptable]. La situation des fonds compare :
 * <pre>
 * recu                 = tranches recues
 * depenses justifiees  = achats (classe 2) et charges (classe 6, hors dotations) validees du
 *                        projet imputees a ce bailleur
 *                        (ou sans bailleur si le projet n'a que cette convention)
 * solde a justifier    = recu - depenses justifiees
 * tresorerie du projet = soldes 52x + 57x des lignes du projet
 * </pre>
 * Les deux derniers doivent etre egaux : sinon une operation manque ou est mal imputee.
 */
@Service
public class DonorAgreementService {

	private com.ong.se.project.application.ProjectPeriod period;

	/** Cohérence des dates avec la période du projet. */
	@org.springframework.beans.factory.annotation.Autowired
	void setPeriod(com.ong.se.project.application.ProjectPeriod period) {
		this.period = period;
	}

	private static final String NOT_FOUND = "Ressource introuvable.";

	private final NamedParameterJdbcTemplate jdbc;
	private final TreasuryService treasury;
	private final PostingService posting;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;
	private EvidenceGuard evidenceGuard;
	private com.ong.se.project.infrastructure.ProjectRefRepository projects;
	private final tools.jackson.databind.ObjectMapper json = tools.jackson.databind.json.JsonMapper.builder().build();

	/** Pieces jointes : meme projet, finalisees. */
	@org.springframework.beans.factory.annotation.Autowired
	void setEvidence(EvidenceGuard evidenceGuard, com.ong.se.project.infrastructure.ProjectRefRepository projects) {
		this.evidenceGuard = evidenceGuard;
		this.projects = projects;
	}

	public DonorAgreementService(JdbcTemplate jdbcTemplate, TreasuryService treasury, PostingService posting,
			ScopeGuard scopeGuard, AuditService auditService) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
		this.treasury = treasury;
		this.posting = posting;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public List<AgreementView> list(AuthenticatedUser user, UUID projectId) {
		scopeGuard.requireProject(user.userId(), projectId);
		UUID org = treasury.organizationOf(user);
		return jdbc.queryForList("select id from fin_donor_agreements where project_id = :p and organization_id = :org order by start_date",
				new MapSqlParameterSource().addValue("p", projectId).addValue("org", org), UUID.class)
				.stream().map(id -> view(org, id)).toList();
	}

	@Transactional(readOnly = true)
	public AgreementView get(AuthenticatedUser user, UUID id) {
		UUID org = treasury.organizationOf(user);
		AgreementView view = view(org, id);
		scopeGuard.requireProject(user.userId(), view.projectId());
		return view;
	}

	@Transactional
	/**
	 * La convention finance le projet : sa période recoupe celle du projet, et chaque tranche est
	 * attendue pendant la convention.
	 */
	private void requireCoherentAgreement(AgreementRequest request) {
		com.ong.se.project.application.ProjectPeriod.Period project = period.of(request.projectId());
		java.time.format.DateTimeFormatter day = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
		if ((project.end() != null && request.startDate().isAfter(project.end()))
				|| (project.start() != null && request.endDate().isBefore(project.start()))) {
			throw new ValidationException("startDate", "La convention (du " + request.startDate().format(day) + " au "
					+ request.endDate().format(day) + ") ne recoupe pas la période du projet.");
		}
		for (TrancheInput tranche : request.tranches()) {
			if (tranche.expectedDate().isBefore(request.startDate()) || tranche.expectedDate().isAfter(request.endDate())) {
				throw new ValidationException("tranches", "La tranche « " + tranche.label() + " » est attendue le "
						+ tranche.expectedDate().format(day) + ", hors de la période de la convention.");
			}
		}
	}

	@Transactional
	public AgreementView create(AuthenticatedUser user, AgreementRequest request, String ip, String ua) {
		UUID org = treasury.organizationOf(user);
		scopeGuard.requireProject(user.userId(), request.projectId());
		Integer donor = jdbc.queryForObject("select count(*) from donors where id = :d and organization_id = :org",
				new MapSqlParameterSource().addValue("d", request.donorId()).addValue("org", org), Integer.class);
		if (donor == null || donor == 0) throw new ValidationException("donorId", "bailleur introuvable");
		if (request.amount().signum() <= 0) throw new ValidationException("amount", "montant strictement positif requis");
		if (request.endDate().isBefore(request.startDate())) throw new ValidationException("endDate", "doit suivre la date de début");
		requireCoherentAgreement(request);
		BigDecimal tranches = request.tranches().stream().map(TrancheInput::expectedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (tranches.compareTo(request.amount()) > 0) {
			throw new ValidationException("tranches", "le total des tranches (" + tranches.toPlainString() + ") dépasse la convention");
		}
		Integer duplicate = jdbc.queryForObject("select count(*) from fin_donor_agreements where organization_id = :org and reference = :r",
				new MapSqlParameterSource().addValue("org", org).addValue("r", request.reference().trim()), Integer.class);
		if (duplicate != null && duplicate > 0) throw new ConflictException("La convention " + request.reference().trim() + " existe déjà.");

		requireDocuments(request.documentIds(), request.projectId());
		UUID id = UUID.randomUUID();
		String currency = request.currency() == null || request.currency().isBlank() ? "XOF" : request.currency().trim().toUpperCase(Locale.ROOT);
		requireWithinProjectBudget(request.projectId(), currency, request.amount());
		jdbc.update("""
				insert into fin_donor_agreements (id, organization_id, project_id, donor_id, reference, amount, currency, start_date, end_date, eligibility_rules, created_by, document_ids)
				values (:id, :org, :p, :d, :r, :amount, :currency, :start, :end, :rules, :user, :docs)
				""", new MapSqlParameterSource().addValue("id", id).addValue("org", org).addValue("p", request.projectId())
				.addValue("d", request.donorId()).addValue("r", request.reference().trim()).addValue("amount", request.amount())
				.addValue("currency", currency).addValue("start", Date.valueOf(request.startDate()))
				.addValue("end", Date.valueOf(request.endDate())).addValue("rules", request.eligibilityRules()).addValue("user", user.userId())
				.addValue("docs", writeIds(request.documentIds())));
		short order = 0;
		for (TrancheInput tranche : request.tranches()) {
			if (tranche.expectedAmount().signum() <= 0) throw new ValidationException("tranches", "montant de tranche strictement positif");
			jdbc.update("""
					insert into fin_donor_tranches (id, agreement_id, label, expected_amount, expected_date, sort_order)
					values (:id, :a, :label, :amount, :date, :order)
					""", new MapSqlParameterSource().addValue("id", UUID.randomUUID()).addValue("a", id).addValue("label", tranche.label().trim())
					.addValue("amount", tranche.expectedAmount()).addValue("date", Date.valueOf(tranche.expectedDate())).addValue("order", order++));
		}
		audit(user, "DONOR_AGREEMENT_CREATED", id, ip, ua);
		return view(org, id);
	}

	/** Reception d'une tranche sur un compte bancaire du projet (ou commun) : ecriture D 52x / C 458. */
	@Transactional
	public AgreementView receive(AuthenticatedUser user, UUID agreementId, UUID trancheId, ReceiveRequest request, String ip, String ua) {
		AgreementView agreement = get(user, agreementId);
		UUID org = treasury.organizationOf(user);
		TrancheView tranche = agreement.tranches().stream().filter(item -> item.id().equals(trancheId)).findFirst()
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (tranche.receivedAt() != null) throw new ConflictException("Cette tranche est déjà reçue.");

		TreasuryService.Treasury account = treasury.load(org, request.treasuryAccountId());
		if (account.isCash()) throw new ValidationException("treasuryAccountId", "une tranche est reçue sur un compte bancaire");
		if (!account.currency().equals(agreement.currency())) {
			throw new ValidationException("treasuryAccountId", "le compte est en " + account.currency() + ", la convention en " + agreement.currency());
		}
		BigDecimal amount = request.receivedAmount() == null ? tranche.expectedAmount() : request.receivedAmount();
		if (amount.signum() <= 0) throw new ValidationException("receivedAmount", "montant strictement positif requis");
		LocalDate date = request.receivedAt() == null ? LocalDate.now() : request.receivedAt();
		com.ong.se.project.application.ProjectPeriod.requireNotFuture(date, "receivedAt", "La réception des fonds");

		String label = tranche.label() + " — " + agreement.reference() + " (" + agreement.donorName() + ")";
		JournalEntry entry = posting.post(org, account.journal(), date, label, agreement.currency(), "DONOR_FUNDS", trancheId, user.userId(), List.of(
				Posting.debit(account.account(), amount, label, agreement.projectId(), agreement.donorId()),
				Posting.credit(posting.account(org, "458"), amount, label, agreement.projectId(), agreement.donorId())));
		jdbc.update("""
				update fin_donor_tranches set received_amount = :amount, received_at = :date, treasury_account_id = :t,
				journal_entry_id = :e, received_by = :user where id = :id
				""", new MapSqlParameterSource().addValue("amount", amount).addValue("date", Date.valueOf(date)).addValue("t", account.id())
				.addValue("e", entry.getId()).addValue("user", user.userId()).addValue("id", trancheId));
		audit(user, "DONOR_TRANCHE_RECEIVED", trancheId, ip, ua);
		return view(org, agreementId);
	}

	@Transactional(readOnly = true)
	public FundsStatement fundsStatement(AuthenticatedUser user, UUID agreementId, LocalDate asOf) {
		return statement(get(user, agreementId), asOf == null ? LocalDate.now() : asOf);
	}

	@Transactional(readOnly = true)
	public FinancialReport financialReport(AuthenticatedUser user, UUID agreementId, LocalDate from, LocalDate to) {
		AgreementView agreement = get(user, agreementId);
		LocalDate end = to == null ? LocalDate.now() : to;
		LocalDate start = from == null ? agreement.startDate() : from;
		List<ReportLine> lines = jdbc.query("""
				select b.code, b.label, coalesce(b.planned_amount, 0) as budget,
				       coalesce((select sum(l.debit - l.credit) from fin_journal_lines l join fin_journal_entries e on e.id = l.entry_id
				                 join fin_accounts a on a.id = l.account_id
				                 where l.budget_line_id = b.id and e.status = 'POSTED' and a.account_class in (2, 6)
				                   and e.entry_date between :from and :to), 0) as period,
				       coalesce((select sum(l.debit - l.credit) from fin_journal_lines l join fin_journal_entries e on e.id = l.entry_id
				                 join fin_accounts a on a.id = l.account_id
				                 where l.budget_line_id = b.id and e.status = 'POSTED' and a.account_class in (2, 6)
				                   and e.entry_date <= :to), 0) as cumulative
				from budget_lines b where b.project_id = :p and coalesce(b.currency, 'XOF') = :currency order by b.code
				""", new MapSqlParameterSource().addValue("p", agreement.projectId()).addValue("currency", agreement.currency())
				.addValue("from", Date.valueOf(start)).addValue("to", Date.valueOf(end)), (row, i) -> {
			BigDecimal budget = row.getBigDecimal("budget");
			BigDecimal cumulative = row.getBigDecimal("cumulative");
			BigDecimal rate = budget.signum() == 0 ? BigDecimal.ZERO : cumulative.multiply(BigDecimal.valueOf(100)).divide(budget, 1, RoundingMode.HALF_UP);
			return new ReportLine(row.getString("code"), row.getString("label"), budget, row.getBigDecimal("period"), cumulative,
					budget.subtract(cumulative), rate);
		});
		BigDecimal totalBudget = lines.stream().map(ReportLine::budget).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal totalPeriod = lines.stream().map(ReportLine::spentInPeriod).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal totalToDate = lines.stream().map(ReportLine::spentToDate).reduce(BigDecimal.ZERO, BigDecimal::add);
		return new FinancialReport(agreement, start, end, lines, totalBudget, totalPeriod, totalToDate, statement(agreement, end));
	}

	// -------------------------------------------------------------------------
	// Plafond et pre-remplissage d'une nouvelle convention
	// -------------------------------------------------------------------------

	/**
	 * Ce qu'il faut pour saisir une convention : budget du projet (plafond des conventions),
	 * deja conventionne, reste a couvrir, et des valeurs proposees (bailleur du projet pas
	 * encore conventionne, periode du projet, regles d'eligibilite de la convention precedente).
	 */
	@Transactional(readOnly = true)
	public AgreementDefaults defaults(AuthenticatedUser user, UUID projectId) {
		scopeGuard.requireProject(user.userId(), projectId);
		UUID org = treasury.organizationOf(user);
		Map<String, Object> project = projectRow(projectId);
		String currency = project.get("currency") == null ? "XOF" : (String) project.get("currency");
		BigDecimal budget = (BigDecimal) project.get("budget_amount");
		BigDecimal agreed = agreedAmount(projectId, currency, null);
		List<AgreementView> existing = list(user, projectId);
		AgreementView last = existing.isEmpty() ? null : existing.get(existing.size() - 1);

		MapSqlParameterSource params = new MapSqlParameterSource().addValue("p", projectId).addValue("org", org);
		// Bailleur propose : un financeur du projet sans convention, sinon le bailleur principal.
		List<UUID> candidates = jdbc.queryForList("""
				select f.donor_id from project_fundings f
				where f.project_id = :p and f.donor_id is not null
				  and not exists (select 1 from fin_donor_agreements g where g.project_id = :p and g.donor_id = f.donor_id)
				order by f.created_at
				""", params, UUID.class);
		UUID mainDonor = (UUID) project.get("donor_id");
		UUID donorId = !candidates.isEmpty() ? candidates.get(0) : mainDonor != null ? mainDonor : last == null ? null : last.donorId();

		LocalDate projectStart = localDate((java.sql.Date) project.get("start_date"));
		LocalDate projectEnd = localDate((java.sql.Date) project.get("end_date"));
		LocalDate start = last == null ? projectStart : LocalDate.now();
		if (start != null && projectEnd != null && start.isAfter(projectEnd)) start = projectEnd;

		Integer count = jdbc.queryForObject("select count(*) from fin_donor_agreements where organization_id = :org", params, Integer.class);
		String reference;
		int next = (count == null ? 0 : count) + 1;
		do {
			reference = String.format(Locale.ROOT, "CONV-%02d-%03d", LocalDate.now().getYear() % 100, next++);
		} while (Boolean.TRUE.equals(jdbc.queryForObject(
				"select exists(select 1 from fin_donor_agreements where organization_id = :org and reference = :r)",
				new MapSqlParameterSource().addValue("org", org).addValue("r", reference), Boolean.class)));

		BigDecimal remaining = budget == null ? null : budget.subtract(agreed).max(BigDecimal.ZERO);
		return new AgreementDefaults(projectId, currency, budget, agreed, remaining, projectStart, projectEnd,
				existing.size(), donorId, reference, start, projectEnd, last == null ? null : last.eligibilityRules());
	}

	/**
	 * Les conventions d'un projet ne depassent pas son budget : pour en signer davantage, on
	 * augmente d'abord le budget du projet (financement supplementaire).
	 */
	private void requireWithinProjectBudget(UUID projectId, String currency, BigDecimal amount) {
		Map<String, Object> project = projectRow(projectId);
		BigDecimal budget = (BigDecimal) project.get("budget_amount");
		String projectCurrency = project.get("currency") == null ? "XOF" : (String) project.get("currency");
		if (budget == null || !projectCurrency.equalsIgnoreCase(currency)) return;
		BigDecimal agreed = agreedAmount(projectId, currency, null);
		BigDecimal remaining = budget.subtract(agreed);
		if (amount.compareTo(remaining) > 0) {
			java.text.NumberFormat format = java.text.NumberFormat.getIntegerInstance(Locale.FRANCE);
			throw new ValidationException("amount", "Le projet est financé à " + format.format(budget) + " " + currency
					+ ", dont " + format.format(agreed) + " déjà sous convention : il reste "
					+ format.format(remaining.max(BigDecimal.ZERO)) + ". Pour un financement supplémentaire, augmentez "
					+ "d'abord le budget du projet.");
		}
	}

	private Map<String, Object> projectRow(UUID projectId) {
		return jdbc.queryForList("select budget_amount, currency, start_date, end_date, donor_id from projects where id = :p",
				new MapSqlParameterSource("p", projectId)).stream().findFirst().orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private BigDecimal agreedAmount(UUID projectId, String currency, UUID except) {
		return jdbc.queryForObject("""
				select coalesce(sum(amount), 0) from fin_donor_agreements
				where project_id = :p and currency = :c and (cast(:except as uuid) is null or id <> :except)
				""", new MapSqlParameterSource().addValue("p", projectId).addValue("c", currency).addValue("except", except),
				BigDecimal.class);
	}

	// -------------------------------------------------------------------------
	// Pieces de la convention et demande de tranche
	// -------------------------------------------------------------------------

	/** Remplace les pieces de la convention (convention signee, budget annexe, avenants). */
	@Transactional
	public AgreementView setDocuments(AuthenticatedUser user, UUID agreementId, DocumentsRequest request, String ip, String ua) {
		AgreementView agreement = get(user, agreementId);
		requireDocuments(request.documentIds(), agreement.projectId());
		jdbc.update("update fin_donor_agreements set document_ids = :docs where id = :id",
				new MapSqlParameterSource().addValue("docs", writeIds(request.documentIds())).addValue("id", agreementId));
		audit(user, "DONOR_AGREEMENT_DOCUMENTS_UPDATED", agreementId, ip, ua);
		return view(treasury.organizationOf(user), agreementId);
	}

	/**
	 * Monte (ou remonte, tant qu'elle n'est pas envoyee) la demande d'une tranche : periode
	 * justifiee, note, pieces. Les tranches precedentes doivent etre recues.
	 */
	@Transactional
	public AgreementView prepareRequest(AuthenticatedUser user, UUID agreementId, UUID trancheId, FundRequestInput request,
			String ip, String ua) {
		AgreementView agreement = get(user, agreementId);
		TrancheView tranche = tranche(agreement, trancheId);
		if (tranche.receivedAt() != null) throw new ConflictException("Cette tranche est déjà reçue.");
		if ("SENT".equals(tranche.requestStatus())) throw new ConflictException("La demande est déjà envoyée au bailleur.");
		for (TrancheView earlier : agreement.tranches()) {
			if (earlier.id().equals(trancheId)) break;
			if (earlier.receivedAt() == null) {
				throw new ConflictException("« " + earlier.label() + " » n'est pas encore reçue : demandez les tranches dans l'ordre.");
			}
		}
		if (request.to().isBefore(request.from())) throw new ValidationException("to", "la fin de période suit son début");
		com.ong.se.project.application.ProjectPeriod.requireNotFuture(request.to(), "to", "La fin de la période justifiée");
		requireDocuments(request.documentIds(), agreement.projectId());

		jdbc.update("""
				update fin_donor_tranches set request_status = 'PREPARED', request_from = :from, request_to = :to,
				       request_note = :note, request_document_ids = :docs, requested_at = now(), requested_by = :user,
				       sent_at = null, sent_by = null
				where id = :t
				""", new MapSqlParameterSource().addValue("from", Date.valueOf(request.from())).addValue("to", Date.valueOf(request.to()))
				.addValue("note", request.note() == null || request.note().isBlank() ? null : request.note().trim())
				.addValue("docs", writeIds(request.documentIds())).addValue("user", user.userId()).addValue("t", trancheId));
		audit(user, "DONOR_TRANCHE_REQUEST_PREPARED", agreementId, ip, ua);
		return view(treasury.organizationOf(user), agreementId);
	}

	/** Envoi au bailleur : par une autre personne que celle qui a monte le dossier. */
	@Transactional
	public AgreementView sendRequest(AuthenticatedUser user, UUID agreementId, UUID trancheId, SendRequest request,
			String ip, String ua) {
		AgreementView agreement = get(user, agreementId);
		TrancheView tranche = tranche(agreement, trancheId);
		if (!"PREPARED".equals(tranche.requestStatus())) throw new ConflictException("Aucun dossier prêt pour cette tranche.");
		if (user.userId().equals(tranche.requestedBy())) {
			throw new com.ong.se.common.error.ApiException(com.ong.se.common.error.ErrorCode.ACCESS_DENIED,
					"Vous avez monté ce dossier : une autre personne (coordinateur, directeur) l'envoie au bailleur.");
		}
		LocalDate sentAt = request == null || request.sentAt() == null ? LocalDate.now() : request.sentAt();
		com.ong.se.project.application.ProjectPeriod.requireNotFuture(sentAt, "sentAt", "L'envoi");
		jdbc.update("update fin_donor_tranches set request_status = 'SENT', sent_at = :at, sent_by = :user where id = :t",
				new MapSqlParameterSource().addValue("at", Date.valueOf(sentAt)).addValue("user", user.userId()).addValue("t", trancheId));
		audit(user, "DONOR_TRANCHE_REQUEST_SENT", agreementId, ip, ua);
		return view(treasury.organizationOf(user), agreementId);
	}

	/** Dossier de la demande : rapport financier de la periode, depenses payees et leurs pieces, activites. */
	@Transactional(readOnly = true)
	public TrancheDossier dossier(AuthenticatedUser user, UUID agreementId, UUID trancheId) {
		AgreementView agreement = get(user, agreementId);
		TrancheView tranche = tranche(agreement, trancheId);
		if (tranche.requestStatus() == null) throw new ConflictException("Préparez d'abord la demande de cette tranche.");
		FinancialReport report = financialReport(user, agreementId, tranche.requestFrom(), tranche.requestTo());
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("p", agreement.projectId())
				.addValue("from", Date.valueOf(tranche.requestFrom())).addValue("to", Date.valueOf(tranche.requestTo()))
				.addValue("c", agreement.currency());

		List<DossierExpense> expenses = jdbc.query("""
				select e.id, e.reference, e.object, e.quote_document_ids, a.code as activity_code, a.name as activity_name,
				       b.code as line_code, acc.number as account_number, s.name as supplier_name,
				       i.number as invoice_number, i.document_id as invoice_document, p.paid_at, p.amount, p.proof_document_id
				from fin_expenses e
				join fin_payments p on p.expense_id = e.id
				left join fin_invoices i on i.expense_id = e.id
				left join project_activities a on a.id = e.activity_id
				left join budget_lines b on b.id = e.budget_line_id
				left join fin_accounts acc on acc.id = e.account_id
				left join fin_suppliers s on s.id = e.supplier_id
				where e.project_id = :p and e.currency = :c and e.status in ('PAID', 'CLOSED', 'SETTLED')
				  and p.paid_at between :from and :to
				order by a.code nulls last, p.paid_at, e.reference
				""", params, (r, i) -> {
			List<UUID> documents = new java.util.ArrayList<>(readIds(r.getString("quote_document_ids")));
			UUID invoice = r.getObject("invoice_document", UUID.class);
			UUID proof = r.getObject("proof_document_id", UUID.class);
			if (invoice != null) documents.add(invoice);
			if (proof != null) documents.add(proof);
			return new DossierExpense(r.getObject("id", UUID.class), r.getString("reference"), r.getString("object"),
					r.getString("activity_code"), r.getString("activity_name"), r.getString("line_code"),
					r.getString("account_number"), r.getString("supplier_name"), r.getString("invoice_number"),
					r.getDate("paid_at").toLocalDate(), r.getBigDecimal("amount"), documents);
		});
		BigDecimal expensesTotal = expenses.stream().map(DossierExpense::amount).reduce(BigDecimal.ZERO, BigDecimal::add);

		// Depense par activite : celle des depenses payees rattachees a l'activite, jusqu'a la fin de periode.
		List<DossierActivity> activities = jdbc.query("""
				select a.id, a.code, a.name, a.status, a.planned_budget_amount, a.quantity, a.unit,
				       coalesce((select sum(p.amount) from fin_expenses e join fin_payments p on p.expense_id = e.id
				                 where e.activity_id = a.id and e.status in ('PAID', 'CLOSED', 'SETTLED')
				                   and p.paid_at <= :to), 0) as spent,
				       coalesce((select sum(g.quantity_completed) from activity_progress g
				                 where g.activity_id = a.id and g.status = 'VALIDATED' and g.reported_at <= :to), 0) as achieved
				from project_activities a where a.project_id = :p order by a.code
				""", params, (r, i) -> new DossierActivity(r.getObject("id", UUID.class), r.getString("code"), r.getString("name"),
				r.getString("status"), r.getBigDecimal("planned_budget_amount"), r.getBigDecimal("spent"),
				r.getBigDecimal("quantity"), r.getBigDecimal("achieved"), r.getString("unit")));

		return new TrancheDossier(agreement, tranche, report, expenses, expensesTotal, activities);
	}

	private static TrancheView tranche(AgreementView agreement, UUID trancheId) {
		return agreement.tranches().stream().filter(item -> item.id().equals(trancheId)).findFirst()
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private void requireDocuments(List<UUID> documentIds, UUID projectId) {
		if (documentIds == null || documentIds.isEmpty()) return;
		evidenceGuard.requireUsable(documentIds, projects.findById(projectId).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
	}

	private String writeIds(List<UUID> ids) {
		return json.writeValueAsString(ids == null ? List.of() : ids.stream().distinct().toList());
	}

	private List<UUID> readIds(String raw) {
		try {
			List<UUID> ids = json.readValue(raw == null ? "[]" : raw, new tools.jackson.core.type.TypeReference<List<UUID>>() { });
			return ids == null ? List.of() : ids;
		} catch (RuntimeException e) {
			return List.of();
		}
	}

	private static LocalDate localDate(java.sql.Date date) {
		return date == null ? null : date.toLocalDate();
	}

	// -------------------------------------------------------------------------

	private FundsStatement statement(AgreementView agreement, LocalDate asOf) {
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("a", agreement.id()).addValue("p", agreement.projectId())
				.addValue("d", agreement.donorId()).addValue("c", agreement.currency()).addValue("asOf", Date.valueOf(asOf));
		BigDecimal received = jdbc.queryForObject("""
				select coalesce(sum(received_amount), 0) from fin_donor_tranches where agreement_id = :a and received_at <= :asOf
				""", params, BigDecimal.class);
		Integer agreements = jdbc.queryForObject("select count(*) from fin_donor_agreements where project_id = :p", params, Integer.class);
		params.addValue("single", agreements != null && agreements == 1);
		BigDecimal justified = jdbc.queryForObject("""
				select coalesce(sum(l.debit - l.credit), 0) from fin_journal_lines l
				join fin_journal_entries e on e.id = l.entry_id join fin_accounts a on a.id = l.account_id
				where l.project_id = :p and e.status = 'POSTED' and e.currency = :c and e.entry_date <= :asOf
				  and a.account_class in (2, 6) and e.source_type <> 'DEPRECIATION'
				  and (l.donor_id = :d or (l.donor_id is null and :single))
				""", params, BigDecimal.class);
		Map<String, Object> cash = jdbc.queryForMap("""
				select coalesce(sum(case when a.number like '52%' then l.debit - l.credit end), 0) as bank,
				       coalesce(sum(case when a.number like '57%' then l.debit - l.credit end), 0) as cash
				from fin_journal_lines l join fin_journal_entries e on e.id = l.entry_id join fin_accounts a on a.id = l.account_id
				where l.project_id = :p and e.status = 'POSTED' and e.currency = :c and e.entry_date <= :asOf
				""", params);
		BigDecimal bank = (BigDecimal) cash.get("bank");
		BigDecimal box = (BigDecimal) cash.get("cash");
		BigDecimal balance = received.subtract(justified);
		BigDecimal total = bank.add(box);
		return new FundsStatement(agreement.id(), agreement.currency(), asOf, received, justified, balance, bank, box, total,
				balance.subtract(total).abs().compareTo(new BigDecimal("0.01")) < 0);
	}

	private AgreementView view(UUID org, UUID id) {
		Map<String, Object> row = jdbc.queryForList("""
				select g.*, d.name as donor_name from fin_donor_agreements g join donors d on d.id = g.donor_id
				where g.id = :id and g.organization_id = :org
				""", new MapSqlParameterSource().addValue("id", id).addValue("org", org)).stream().findFirst()
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		LocalDate today = LocalDate.now();
		List<TrancheView> tranches = jdbc.query("select * from fin_donor_tranches where agreement_id = :a order by sort_order",
				new MapSqlParameterSource("a", id), (r, i) -> {
					LocalDate expected = r.getDate("expected_date").toLocalDate();
					java.sql.Date received = r.getDate("received_at");
					return new TrancheView(r.getObject("id", UUID.class), r.getString("label"), r.getBigDecimal("expected_amount"), expected,
							r.getBigDecimal("received_amount"), received == null ? null : received.toLocalDate(),
							r.getObject("treasury_account_id", UUID.class), r.getObject("journal_entry_id", UUID.class),
							received == null && today.isAfter(expected), r.getString("request_status"),
							localDate(r.getDate("request_from")), localDate(r.getDate("request_to")), r.getString("request_note"),
							readIds(r.getString("request_document_ids")),
							r.getTimestamp("requested_at") == null ? null : r.getTimestamp("requested_at").toInstant(),
							r.getObject("requested_by", UUID.class), localDate(r.getDate("sent_at")), r.getObject("sent_by", UUID.class));
				});
		BigDecimal received = tranches.stream().map(TrancheView::receivedAmount).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
		return new AgreementView(id, (UUID) row.get("project_id"), (UUID) row.get("donor_id"), (String) row.get("donor_name"),
				(String) row.get("reference"), (BigDecimal) row.get("amount"), (String) row.get("currency"),
				((java.sql.Date) row.get("start_date")).toLocalDate(), ((java.sql.Date) row.get("end_date")).toLocalDate(),
				(String) row.get("eligibility_rules"), received, tranches, readIds((String) row.get("document_ids")));
	}

	private void audit(AuthenticatedUser user, String action, UUID id, String ip, String ua) {
		auditService.record(AuditService.ACTOR_USER, user.userId(), action, AuditService.OUTCOME_SUCCESS, null, "DonorAgreement",
				id.toString(), ip, ua);
	}
}
