// Controleur REST de la tresorerie M11 (lot 3).
package com.ong.se.finance.api;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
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
import com.ong.se.finance.api.dto.TreasuryDtos.CashCountRequest;
import com.ong.se.finance.api.dto.TreasuryDtos.CashCountView;
import com.ong.se.finance.api.dto.TreasuryDtos.DecisionRequest;
import com.ong.se.finance.api.dto.TreasuryDtos.ReconciliationLine;
import com.ong.se.finance.api.dto.TreasuryDtos.ReconciliationRequest;
import com.ong.se.finance.api.dto.TreasuryDtos.ReconciliationView;
import com.ong.se.finance.api.dto.TreasuryDtos.TransferRequest;
import com.ong.se.finance.api.dto.TreasuryDtos.TransferView;
import com.ong.se.finance.api.dto.TreasuryDtos.TreasuryAccountRequest;
import com.ong.se.finance.api.dto.TreasuryDtos.TreasuryAccountView;
import com.ong.se.finance.application.TreasuryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/finance")
@Validated
@Tag(name = "M11 Trésorerie")
public class TreasuryController {

	private final TreasuryService service;
	private final ApiResponseFactory responses;

	public TreasuryController(TreasuryService service, ApiResponseFactory responses) {
		this.service = service;
		this.responses = responses;
	}

	@GetMapping("/treasury-accounts")
	@PreAuthorize("hasAnyAuthority('finance:read','payment:execute')")
	@Operation(summary = "Comptes bancaires et caisses, avec leur solde")
	public ResponseEntity<ApiResponse<List<TreasuryAccountView>>> accounts(@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.accounts(user)));
	}

	@PostMapping("/treasury-accounts")
	@PreAuthorize("hasAuthority('finance:settings')")
	@Operation(summary = "Créer un compte bancaire ou une caisse", description = "Sous-compte 521x / 571x et journal dédié créés.")
	public ResponseEntity<ApiResponse<TreasuryAccountView>> create(@Valid @RequestBody TreasuryAccountRequest request,
			@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.create(user, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/treasury-accounts/initialize")
	@PreAuthorize("hasAuthority('finance:settings')")
	@Operation(summary = "Rattacher la banque et la caisse principales (BQ1/521, CA1/571)")
	public ResponseEntity<ApiResponse<List<TreasuryAccountView>>> initialize(@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.initialize(user, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/cash-transfers")
	@PreAuthorize("hasAnyAuthority('finance:read','cash:manage')")
	@Operation(summary = "Virements internes")
	public ResponseEntity<ApiResponse<List<TransferView>>> transfers(@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.transfers(user)));
	}

	@PostMapping("/cash-transfers")
	@PreAuthorize("hasAuthority('cash:manage')")
	@Operation(summary = "Préparer un virement interne (comptable)", description = "Validé ensuite par le financier.")
	public ResponseEntity<ApiResponse<TransferView>> requestTransfer(@Valid @RequestBody TransferRequest request,
			@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.requestTransfer(user, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/cash-transfers/{id}/decision")
	@PreAuthorize("hasAuthority('cash:close')")
	@Operation(summary = "Valider ou rejeter un virement (financier)", description = "Validation : deux écritures par le compte 585.")
	public ResponseEntity<ApiResponse<TransferView>> decide(@PathVariable UUID id, @RequestBody DecisionRequest request,
			@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.decideTransfer(user, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/treasury-accounts/{id}/cash-counts")
	@PreAuthorize("hasAnyAuthority('finance:read','cash:manage')")
	@Operation(summary = "Arrêtés d'une caisse")
	public ResponseEntity<ApiResponse<List<CashCountView>>> cashCounts(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.cashCounts(user, id)));
	}

	@PostMapping("/treasury-accounts/{id}/cash-counts")
	@PreAuthorize("hasAuthority('cash:manage')")
	@Operation(summary = "Déclarer un comptage de caisse (comptable)", description = "Écart avec le solde théorique : commentaire exigé.")
	public ResponseEntity<ApiResponse<CashCountView>> declare(@PathVariable UUID id, @Valid @RequestBody CashCountRequest request,
			@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.declareCashCount(user, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/cash-counts/{id}/validate")
	@PreAuthorize("hasAuthority('cash:close')")
	@Operation(summary = "Valider un arrêté de caisse (financier)")
	public ResponseEntity<ApiResponse<CashCountView>> validateCount(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser user,
			HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.validateCashCount(user, id, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/treasury-accounts/{id}/reconciliation-lines")
	@PreAuthorize("hasAuthority('bank:reconcile')")
	@Operation(summary = "Opérations à pointer jusqu'à la date du relevé")
	public ResponseEntity<ApiResponse<List<ReconciliationLine>>> lines(@PathVariable UUID id,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate statementDate,
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.candidates(user, id, statementDate)));
	}

	@GetMapping("/treasury-accounts/{id}/reconciliations")
	@PreAuthorize("hasAnyAuthority('finance:read','bank:reconcile')")
	@Operation(summary = "Rapprochements d'un compte bancaire")
	public ResponseEntity<ApiResponse<List<ReconciliationView>>> reconciliations(@PathVariable UUID id,
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.reconciliations(user, id)));
	}

	@PostMapping("/treasury-accounts/{id}/reconciliations")
	@PreAuthorize("hasAuthority('bank:reconcile')")
	@Operation(summary = "Préparer un rapprochement", description = "Écart = relevé − (solde comptable − opérations non pointées).")
	public ResponseEntity<ApiResponse<ReconciliationView>> prepare(@PathVariable UUID id, @Valid @RequestBody ReconciliationRequest request,
			@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.prepareReconciliation(user, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/reconciliations/{id}/validate")
	@PreAuthorize("hasAuthority('bank:reconcile')")
	@Operation(summary = "Valider un rapprochement", description = "Par un autre que le préparateur, à écart nul.")
	public ResponseEntity<ApiResponse<ReconciliationView>> validate(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser user,
			HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.validateReconciliation(user, id, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}
}
