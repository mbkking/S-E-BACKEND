// Controleur REST du socle comptable M11 (lot 1).
package com.ong.se.finance.api;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.api.PageRequestFactory;
import com.ong.se.common.api.PageResponse;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.finance.api.dto.AccountingDtos.AccountRequest;
import com.ong.se.finance.api.dto.AccountingDtos.AccountView;
import com.ong.se.finance.api.dto.AccountingDtos.EntryRequest;
import com.ong.se.finance.api.dto.AccountingDtos.EntryView;
import com.ong.se.finance.api.dto.AccountingDtos.JournalRequest;
import com.ong.se.finance.api.dto.AccountingDtos.JournalView;
import com.ong.se.finance.api.dto.AccountingDtos.LedgerAccount;
import com.ong.se.finance.api.dto.AccountingDtos.PeriodView;
import com.ong.se.finance.api.dto.AccountingDtos.ReverseRequest;
import com.ong.se.finance.api.dto.AccountingDtos.TrialBalance;
import com.ong.se.finance.application.AccountingService;
import com.ong.se.finance.application.LedgerService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Comptabilite de l'organisation (module M11, lot 1). Lecture : {@code finance:read} ;
 * parametrage : {@code finance:settings} ; saisie : {@code journal:write} ; validation et
 * extourne : {@code journal:approve} ; cloture : {@code period:close}.
 */
@RestController
@RequestMapping("/api/v1/finance")
@Validated
@Tag(name = "M11 Comptabilite")
public class AccountingController {

	private static final SortWhitelist ENTRY_SORT = SortWhitelist.of("entryDate", "createdAt", "number")
			.withDefault("entryDate", Sort.Direction.DESC);

	private final AccountingService accounting;
	private final LedgerService ledger;
	private final ApiResponseFactory responseFactory;
	private final PageRequestFactory pageRequestFactory;

	public AccountingController(AccountingService accounting, LedgerService ledger, ApiResponseFactory responseFactory,
			PageRequestFactory pageRequestFactory) {
		this.accounting = accounting;
		this.ledger = ledger;
		this.responseFactory = responseFactory;
		this.pageRequestFactory = pageRequestFactory;
	}

	// Plan de comptes et journaux ---------------------------------------------------------------

	@GetMapping("/accounts")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Plan de comptes de l'organisation")
	public ResponseEntity<ApiResponse<List<AccountView>>> accounts(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(accounting.accounts(principal)));
	}

	@PostMapping("/accounts")
	@PreAuthorize("hasAuthority('finance:settings')")
	@Operation(summary = "Créer un compte ou un sous-compte", description = "Numero de 2 a 20 chiffres ; classe et "
			+ "nature déduites du premier chiffre ; compte parent rattaché automatiquement.")
	public ResponseEntity<ApiResponse<AccountView>> createAccount(@Valid @RequestBody AccountRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		AccountView created = accounting.createAccount(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/finance/accounts/" + created.id())).body(responseFactory.ok(created));
	}

	@PatchMapping("/accounts/{accountId}")
	@PreAuthorize("hasAuthority('finance:settings')")
	@Operation(summary = "Renommer ou désactiver un compte", description = "Le numéro n'est pas modifiable.")
	public ResponseEntity<ApiResponse<AccountView>> updateAccount(@PathVariable UUID accountId,
			@Valid @RequestBody AccountRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				accounting.updateAccount(principal, accountId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/accounts/initialize")
	@PreAuthorize("hasAuthority('finance:settings')")
	@Operation(summary = "Installer le plan de comptes et les journaux par défaut", description = "Comptes usuels "
			+ "SYCEBNL (à valider par l'expert-comptable) et journaux ACH, BQ1, CA1, OD. Sans effet sur l'existant.")
	public ResponseEntity<ApiResponse<Map<String, Integer>>> initialize(@AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				accounting.initialize(principal, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/journals")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Journaux comptables")
	public ResponseEntity<ApiResponse<List<JournalView>>> journals(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(accounting.journals(principal)));
	}

	@PostMapping("/journals")
	@PreAuthorize("hasAuthority('finance:settings')")
	@Operation(summary = "Créer un journal")
	public ResponseEntity<ApiResponse<JournalView>> createJournal(@Valid @RequestBody JournalRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		JournalView created = accounting.createJournal(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/finance/journals/" + created.id())).body(responseFactory.ok(created));
	}

	// Periodes ------------------------------------------------------------------------------------

	@GetMapping("/periods")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Périodes comptables", description = "Un mois est ouvert automatiquement à sa première écriture.")
	public ResponseEntity<ApiResponse<List<PeriodView>>> periods(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(accounting.periods(principal)));
	}

	@PostMapping("/periods/{periodId}/close")
	@PreAuthorize("hasAuthority('period:close')")
	@Operation(summary = "Clôturer un mois", description = "Refuse s'il reste des brouillons dans le mois ou si un "
			+ "mois antérieur est ouvert. Une période clôturée n'accepte plus d'écriture (R7).")
	public ResponseEntity<ApiResponse<PeriodView>> closePeriod(@PathVariable UUID periodId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				accounting.closePeriod(principal, periodId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	// Ecritures -------------------------------------------------------------------------------------

	@GetMapping("/entries")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Écritures", description = "Filtres : journal, période, statut (DRAFT, POSTED), projet.")
	public ResponseEntity<ApiResponse<PageResponse<EntryView>>> entries(
			@RequestParam(required = false) UUID journalId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) UUID projectId,
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), ENTRY_SORT);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(
				accounting.entries(principal, journalId, from, to, status, projectId, pageable), sortString(pageable))));
	}

	@GetMapping("/entries/{entryId}")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Détail d'une écriture", description = "availableActions : POST, UPDATE, DELETE, REVERSE.")
	public ResponseEntity<ApiResponse<EntryView>> entry(@PathVariable UUID entryId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(accounting.entry(principal, entryId)));
	}

	@PostMapping("/entries")
	@PreAuthorize("hasAuthority('journal:write')")
	@Operation(summary = "Saisir une écriture manuelle (brouillon)", description = "Sans numéro tant qu'elle n'est "
			+ "pas validée. Chaque ligne : débit OU crédit ; une seule devise par écriture.")
	public ResponseEntity<ApiResponse<EntryView>> createEntry(@Valid @RequestBody EntryRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		EntryView created = accounting.createEntry(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/finance/entries/" + created.id())).body(responseFactory.ok(created));
	}

	@PutMapping("/entries/{entryId}")
	@PreAuthorize("hasAnyAuthority('journal:write','journal:approve')")
	@Operation(summary = "Modifier un brouillon", description = "Brouillon seulement ; une écriture validée s'extourne.")
	public ResponseEntity<ApiResponse<EntryView>> updateEntry(@PathVariable UUID entryId,
			@Valid @RequestBody EntryRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				accounting.updateEntry(principal, entryId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@DeleteMapping("/entries/{entryId}")
	@PreAuthorize("hasAnyAuthority('journal:write','journal:approve')")
	@Operation(summary = "Supprimer un brouillon", description = "Impossible pour une écriture validée (R5).")
	public ResponseEntity<Void> deleteEntry(@PathVariable UUID entryId, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		accounting.deleteEntry(principal, entryId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/entries/{entryId}/post")
	@PreAuthorize("hasAuthority('journal:approve')")
	@Operation(summary = "Valider une écriture", description = "Par un autre que son auteur ; écriture équilibrée "
			+ "(422 UNBALANCED_ENTRY) ; période ouverte (409 PERIOD_CLOSED) ; numéro continu du journal.")
	public ResponseEntity<ApiResponse<EntryView>> postEntry(@PathVariable UUID entryId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				accounting.postEntry(principal, entryId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/entries/{entryId}/reverse")
	@PreAuthorize("hasAuthority('journal:approve')")
	@Operation(summary = "Extourner une écriture validée", description = "Crée et valide l'écriture inverse ; "
			+ "les deux écritures sont conservées.")
	public ResponseEntity<ApiResponse<EntryView>> reverseEntry(@PathVariable UUID entryId,
			@RequestBody(required = false) ReverseRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				accounting.reverseEntry(principal, entryId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	// Etats -------------------------------------------------------------------------------------------

	@GetMapping("/general-ledger")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Grand livre", description = "accountNumber : numéro ou debut de numéro (ex. 6, 521). "
			+ "Par défaut du 1er janvier a aujourd'hui. Un compte par devise.")
	public ResponseEntity<ApiResponse<List<LedgerAccount>>> generalLedger(@RequestParam String accountNumber,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(ledger.generalLedger(principal, accountNumber, from, to, projectId)));
	}

	@GetMapping("/trial-balance")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Balance générale", description = "Soldes d'ouverture, mouvements et soldes de clôture par "
			+ "compte ; totaux par devise (jamais additionnées).")
	public ResponseEntity<ApiResponse<TrialBalance>> trialBalance(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(ledger.trialBalance(principal, from, to, projectId)));
	}

	private static String sortString(Pageable pageable) {
		return pageable.getSort().stream()
				.map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase(Locale.ROOT))
				.collect(Collectors.joining(","));
	}
}
