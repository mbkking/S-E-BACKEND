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
import com.ong.se.finance.api.dto.ExpenseDtos.CheckRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.CommentRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.DeliveryRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.ExpenseEventView;
import com.ong.se.finance.api.dto.ExpenseDtos.ExpenseRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.ExpenseView;
import com.ong.se.finance.api.dto.ExpenseDtos.ImputeRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.InvoiceRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.JustifyRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.PaymentRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.PurchaseOrderRequest;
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
	@Operation(summary = "Lister les depenses", description = "Avec finance:read, celles du perimetre ; sinon ses "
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
	@Operation(summary = "Creer une demande (brouillon)", description = "kind : PURCHASE_ORDER, PETTY ou ADVANCE.")
	public ResponseEntity<ApiResponse<ExpenseView>> create(@Valid @RequestBody ExpenseRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		ExpenseView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/expenses/" + created.id())).body(responseFactory.ok(created));
	}

	@GetMapping("/{id}")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Detail d'une depense et de ses pieces")
	public ResponseEntity<ApiResponse<ExpenseView>> get(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.get(principal, id)));
	}

	@PatchMapping("/{id}")
	@PreAuthorize("hasAuthority('expense:request')")
	@Operation(summary = "Modifier le brouillon", description = "Par le demandeur, a l'etat DRAFT seulement.")
	public ResponseEntity<ApiResponse<ExpenseView>> update(@PathVariable UUID id, @Valid @RequestBody ExpenseRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.update(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@GetMapping("/{id}/events")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Trace complete des etapes (R11)")
	public ResponseEntity<ApiResponse<List<ExpenseEventView>>> events(@PathVariable UUID id,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.events(principal, id)));
	}

	@GetMapping("/{id}/entries")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Ecritures generees par cette depense")
	public ResponseEntity<ApiResponse<List<EntryView>>> entries(@PathVariable UUID id,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.entriesOf(principal, id)));
	}

	// Etapes ------------------------------------------------------------------------------------

	@PostMapping("/{id}/submit")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Soumettre", description = "Bon de commande : au moins un devis. Petite depense : plafond "
			+ "(422 PETTY_CEILING_EXCEEDED), alerte de fractionnement. Avance : refus si une avance n'est pas soldee.")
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

	@PostMapping("/{id}/impute")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Imputer (comptable)", description = "Compte de charge et axes analytiques.")
	public ResponseEntity<ApiResponse<ExpenseView>> impute(@PathVariable UUID id, @Valid @RequestBody ImputeRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.impute(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/check")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Controle financier (financier)", description = "Disponible, nombre de devis, eligibilite.")
	public ResponseEntity<ApiResponse<ExpenseView>> check(@PathVariable UUID id, @Valid @RequestBody CheckRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.check(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/purchase-order")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Preparer le bon de commande (comptable)")
	public ResponseEntity<ApiResponse<ExpenseView>> purchaseOrder(@PathVariable UUID id,
			@Valid @RequestBody PurchaseOrderRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.preparePurchaseOrder(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/sign-po")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Signer le bon de commande (financier)", description = "Le montant est engage sur la ligne.")
	public ResponseEntity<ApiResponse<ExpenseView>> signPurchaseOrder(@PathVariable UUID id,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.signPurchaseOrder(principal, id, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/endorse")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Visa du chef de projet")
	public ResponseEntity<ApiResponse<ExpenseView>> endorse(@PathVariable UUID id,
			@RequestBody(required = false) CommentRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.endorse(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/validate")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Validation du coordinateur", description = "R1 a R3 : jamais par le demandeur ; le directeur "
			+ "seulement pour une demande d'un coordinateur (403 SELF_VALIDATION_FORBIDDEN).")
	public ResponseEntity<ApiResponse<ExpenseView>> validate(@PathVariable UUID id,
			@RequestBody(required = false) CommentRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.validate(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/delivery")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Service fait", description = "Au moins une piece (bon de livraison, PV de reception).")
	public ResponseEntity<ApiResponse<ExpenseView>> delivery(@PathVariable UUID id, @Valid @RequestBody DeliveryRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.recordDelivery(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/invoice")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Facture et liquidation (comptable)", description = "Ecart facture / bon au-dela de la "
			+ "tolerance : 409. Genere l'ecriture d'achat.")
	public ResponseEntity<ApiResponse<ExpenseView>> invoice(@PathVariable UUID id, @Valid @RequestBody InvoiceRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.recordInvoice(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/order-payment")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Ordre de paiement (financier)")
	public ResponseEntity<ApiResponse<ExpenseView>> orderPayment(@PathVariable UUID id,
			@RequestBody(required = false) CommentRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.orderPayment(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/pay")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Paiement (comptable)", description = "R4 : l'ordonnateur n'execute pas "
			+ "(403 PAYMENT_SEPARATION_REQUIRED) ; tresorerie suffisante ; genere l'ecriture de paiement.")
	public ResponseEntity<ApiResponse<ExpenseView>> pay(@PathVariable UUID id, @Valid @RequestBody PaymentRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.pay(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/disburse")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Decaissement d'une petite depense ou d'une avance (comptable)")
	public ResponseEntity<ApiResponse<ExpenseView>> disburse(@PathVariable UUID id, @Valid @RequestBody PaymentRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.disburse(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/justify")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Deposer les pieces (demandeur)", description = "Pieces + reliquat = montant decaisse.")
	public ResponseEntity<ApiResponse<ExpenseView>> justify(@PathVariable UUID id, @Valid @RequestBody JustifyRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.justify(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/check-justification")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Controler les pieces (comptable)", description = "Genere les ecritures de justification.")
	public ResponseEntity<ApiResponse<ExpenseView>> checkJustification(@PathVariable UUID id,
			@RequestBody(required = false) CommentRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.checkJustification(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/settle")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Solder une avance (financier)", description = "Compte 421 de l'avance a zero, sinon 409.")
	public ResponseEntity<ApiResponse<ExpenseView>> settle(@PathVariable UUID id,
			@RequestBody(required = false) CommentRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ok(service.settle(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize(ANY_FINANCE)
	@Operation(summary = "Rejeter avec motif (R10)", description = "Retour au demandeur ; engagement libere ; facture "
			+ "deja liquidee extournee. Des pieces refusees renvoient seulement a la justification.")
	public ResponseEntity<ApiResponse<ExpenseView>> reject(@PathVariable UUID id, @RequestBody CommentRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ok(service.reject(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http)));
	}

	private ResponseEntity<ApiResponse<ExpenseView>> ok(ExpenseView view) {
		return ResponseEntity.ok(responseFactory.ok(view));
	}
}
