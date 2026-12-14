// Controleur REST de la chaine de la depense M11 (lot 2).
package com.ong.se.finance.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.finance.api.dto.AccountingDtos.EntryView;
import com.ong.se.finance.api.dto.ExpenseDtos.CommentRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.ExpenseEventView;
import com.ong.se.finance.api.dto.ExpenseDtos.ExpenseRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.ExpenseView;
import com.ong.se.finance.api.dto.ExpenseDtos.JustifyRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.PaymentRequest;
import com.ong.se.finance.application.ExpenseService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Depenses : chaque action est un POST {@code /expenses/{id}/{action}}. Les droits fins et la
 * separation des taches (R1 a R4) sont verifies par le service ; {@code availableActions} de
 * chaque reponse liste ce que l'utilisateur peut faire ensuite.
 */
@RestController
@RequestMapping("/api/v1/expenses")
@Validated
@Tag(name = "M11 Depenses")
public class ExpenseController {

	private static final String ANY_FINANCE = "isAuthenticated()";

	private final ExpenseService service;
	private final ApiResponseFactory responseFactory;

	public ExpenseController(ExpenseService service, ApiResponseFactory responseFactory) {
		this.service = service;
		this.responseFactory = responseFactory;
	}

	@GetMapping
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Lister les dépenses", description = "Avec finance:read, celles du périmètre ; sinon ses "
			+ "propres demandes. toDo=true : celles qui attendent une action de l'utilisateur ; overdue=true : "
			+ "justifications en retard.")
	public ResponseEntity<ApiResponse<List<ExpenseView>>> list(@RequestParam(required = false) UUID projectId,
			@RequestParam(required = false) String kind, @RequestParam(required = false) String status,
			@RequestParam(required = false) Boolean toDo, @RequestParam(required = false) Boolean overdue,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.list(principal, projectId, kind, status, toDo, overdue)));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('expense:request')")
	@Operation(summary = "Créer une demande (brouillon)", description = "kind : PURCHASE_ORDER, PETTY ou ADVANCE.")
	public ResponseEntity<ApiResponse<ExpenseView>> create(@Valid @RequestBody ExpenseRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		ExpenseView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/expenses/" + created.id())).body(responseFactory.ok(created));
	}

	@GetMapping("/{id}")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Détail d'une dépense et de ses pièces")
	public ResponseEntity<ApiResponse<ExpenseView>> get(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.get(principal, id)));
	}

	@PatchMapping("/{id}")
	@PreAuthorize("hasAuthority('expense:request')")
	@Operation(summary = "Modifier le brouillon", description = "Par le demandeur, à l'état DRAFT seulement.")
	public ResponseEntity<ApiResponse<ExpenseView>> update(@PathVariable UUID id, @Valid @RequestBody ExpenseRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.update(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@GetMapping("/{id}/events")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Trace complète des étapes (R11)")
	public ResponseEntity<ApiResponse<List<ExpenseEventView>>> events(@PathVariable UUID id,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.events(principal, id)));
	}

	@GetMapping("/{id}/entries")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Écritures générées par cette dépense")
	public ResponseEntity<ApiResponse<List<EntryView>>> entries(@PathVariable UUID id,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.entriesOf(principal, id)));
	}

	// Etapes ------------------------------------------------------------------------------------

	@PostMapping("/{id}/submit")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Soumettre", description = "Bon de commande : au moins un devis. Petite dépense : plafond "
			+ "(422 PETTY_CEILING_EXCEEDED), alerte de fractionnement. Avance : refus si une avance n'est pas soldée.")
	public ResponseEntity<ApiResponse<ExpenseView>> submit(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.submit(principal, id, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/cancel")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Annuler un brouillon")
	public ResponseEntity<ApiResponse<ExpenseView>> cancel(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.cancel(principal, id, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/validate")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Approbation du coordinateur", description = "Engage le montant ; pour un achat, genere et signe "
			+ "le bon de commande. Jamais par le demandeur ; le directeur seulement pour une demande d'un coordinateur "
			+ "(403 SELF_VALIDATION_FORBIDDEN).")
	public ResponseEntity<ApiResponse<ExpenseView>> validate(@PathVariable UUID id,
			@RequestBody(required = false) CommentRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.validate(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/pay")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Paiement d'un achat (comptable)", description = "Compte de charge, facture du fournisseur "
			+ "(écart limité avec le bon de commande) et règlement en une fois : écritures d'achat et de trésorerie. "
			+ "Ni le demandeur ni l'approbateur ne paient.")
	public ResponseEntity<ApiResponse<ExpenseView>> pay(@PathVariable UUID id, @Valid @RequestBody PaymentRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.pay(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/disburse")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Paiement d'une petite dépense (close) ou décaissement d'une avance (comptable)")
	public ResponseEntity<ApiResponse<ExpenseView>> disburse(@PathVariable UUID id, @Valid @RequestBody PaymentRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.disburse(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/justify")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Déposer les pièces (demandeur)", description = "Pièces + reliquat = montant décaissé.")
	public ResponseEntity<ApiResponse<ExpenseView>> justify(@PathVariable UUID id, @Valid @RequestBody JustifyRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.justify(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/check-justification")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Contrôler les pièces (comptable)", description = "Génère les écritures de justification.")
	public ResponseEntity<ApiResponse<ExpenseView>> checkJustification(@PathVariable UUID id,
			@RequestBody(required = false) CommentRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.checkJustification(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/settle")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Solder une avance (financier)", description = "Compte 421 de l'avance à zéro, sinon 409.")
	public ResponseEntity<ApiResponse<ExpenseView>> settle(@PathVariable UUID id,
			@RequestBody(required = false) CommentRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.settle(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Rejeter avec motif (R10)", description = "Retour au demandeur ; engagement libere ; facture "
			+ "déjà liquidée extournée. Des pièces refusées renvoient seulement à la justification.")
	public ResponseEntity<ApiResponse<ExpenseView>> reject(@PathVariable UUID id, @RequestBody CommentRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.reject(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	private ResponseEntity<ApiResponse<ExpenseView>> ok(ExpenseView view) {
		return ResponseEntity.ok(responseFactory.ok(view));
	}
}
