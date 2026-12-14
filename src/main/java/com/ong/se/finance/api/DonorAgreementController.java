// Controleur REST des conventions bailleurs M11 (lot 4).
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
import com.ong.se.finance.api.dto.DonorDtos.AgreementRequest;
import com.ong.se.finance.api.dto.DonorDtos.AgreementView;
import com.ong.se.finance.api.dto.DonorDtos.FinancialReport;
import com.ong.se.finance.api.dto.DonorDtos.FundsStatement;
import com.ong.se.finance.api.dto.DonorDtos.ReceiveRequest;
import com.ong.se.finance.application.DonorAgreementService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "M11 Bailleurs")
public class DonorAgreementController {

	private final DonorAgreementService service;
	private final ApiResponseFactory responses;

	public DonorAgreementController(DonorAgreementService service, ApiResponseFactory responses) {
		this.service = service;
		this.responses = responses;
	}

	@GetMapping("/projects/{projectId}/donor-agreements")
	@PreAuthorize("hasAnyAuthority('finance:read','donor_report:read')")
	@Operation(summary = "Conventions de financement du projet")
	public ResponseEntity<ApiResponse<List<AgreementView>>> list(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.list(user, projectId)));
	}

	@GetMapping("/projects/{projectId}/donor-agreements/defaults")
	@PreAuthorize("hasAuthority('budget:revise')")
	@Operation(summary = "Préparer une nouvelle convention",
			description = "Budget du projet, déjà conventionné, reste à couvrir, valeurs proposées.")
	public ResponseEntity<ApiResponse<com.ong.se.finance.api.dto.DonorDtos.AgreementDefaults>> defaults(
			@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.defaults(user, projectId)));
	}

	@PostMapping("/donor-agreements")
	@PreAuthorize("hasAuthority('budget:revise')")
	@Operation(summary = "Créer une convention et ses tranches (financier)")
	public ResponseEntity<ApiResponse<AgreementView>> create(@Valid @RequestBody AgreementRequest request,
			@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.create(user, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/donor-agreements/{id}")
	@PreAuthorize("hasAnyAuthority('finance:read','donor_report:read')")
	@Operation(summary = "Détail d'une convention")
	public ResponseEntity<ApiResponse<AgreementView>> get(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.get(user, id)));
	}

	@PostMapping("/donor-agreements/{id}/tranches/{trancheId}/receive")
	@PreAuthorize("hasAuthority('cash:manage')")
	@Operation(summary = "Recevoir une tranche (comptable)", description = "Écriture D 52x banque / C 458 fonds du bailleur.")
	public ResponseEntity<ApiResponse<AgreementView>> receive(@PathVariable UUID id, @PathVariable UUID trancheId,
			@Valid @RequestBody ReceiveRequest request, @AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.receive(user, id, trancheId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/donor-agreements/{id}/funds-statement")
	@PreAuthorize("hasAuthority('donor_report:read')")
	@Operation(summary = "Situation des fonds", description = "Reçu, dépenses justifiées, solde, trésorerie du projet et cohérence.")
	public ResponseEntity<ApiResponse<FundsStatement>> funds(@PathVariable UUID id,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.fundsStatement(user, id, to)));
	}

	@GetMapping("/donor-agreements/{id}/financial-report")
	@PreAuthorize("hasAuthority('donor_report:read')")
	@Operation(summary = "Rapport financier", description = "Par ligne budgétaire : budget, dépensé sur la période et cumulé, disponible.")
	public ResponseEntity<ApiResponse<FinancialReport>> report(@PathVariable UUID id,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.financialReport(user, id, from, to)));
	}

	@org.springframework.web.bind.annotation.PutMapping("/donor-agreements/{id}/documents")
	@PreAuthorize("hasAuthority('budget:revise')")
	@Operation(summary = "Pièces de la convention", description = "Convention signée, budget annexé, avenants (financier).")
	public ResponseEntity<ApiResponse<AgreementView>> documents(@PathVariable UUID id,
			@Valid @RequestBody com.ong.se.finance.api.dto.DonorDtos.DocumentsRequest request,
			@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.setDocuments(user, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/donor-agreements/{id}/tranches/{trancheId}/request")
	@PreAuthorize("hasAuthority('budget:revise')")
	@Operation(summary = "Préparer la demande d'une tranche (financier)",
			description = "Période justifiée, note et pièces ; les tranches précédentes doivent être reçues.")
	public ResponseEntity<ApiResponse<AgreementView>> prepareRequest(@PathVariable UUID id, @PathVariable UUID trancheId,
			@Valid @RequestBody com.ong.se.finance.api.dto.DonorDtos.FundRequestInput request,
			@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.prepareRequest(user, id, trancheId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http))));
	}

	@PostMapping("/donor-agreements/{id}/tranches/{trancheId}/send")
	@PreAuthorize("hasAuthority('donor_report:read')")
	@Operation(summary = "Envoyer la demande au bailleur", description = "Par une autre personne que celle qui a monté le dossier.")
	public ResponseEntity<ApiResponse<AgreementView>> sendRequest(@PathVariable UUID id, @PathVariable UUID trancheId,
			@RequestBody(required = false) com.ong.se.finance.api.dto.DonorDtos.SendRequest request,
			@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.sendRequest(user, id, trancheId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http))));
	}

	@GetMapping("/donor-agreements/{id}/tranches/{trancheId}/dossier")
	@PreAuthorize("hasAuthority('donor_report:read')")
	@Operation(summary = "Dossier de la demande de tranche",
			description = "Rapport financier de la période, dépenses payées et leurs pièces, avancement des activités.")
	public ResponseEntity<ApiResponse<com.ong.se.finance.api.dto.DonorDtos.TrancheDossier>> dossier(@PathVariable UUID id,
			@PathVariable UUID trancheId, @AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.dossier(user, id, trancheId)));
	}
}
