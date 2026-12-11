// Controleur REST chaine financiere (topo frontend, lot 5A : B31-B36).
package com.ong.se.project.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.project.api.dto.FinanceBudgetLineView;
import com.ong.se.project.api.dto.FinanceConventionRequest;
import com.ong.se.project.api.dto.FinanceConventionView;
import com.ong.se.project.api.dto.FinanceData;
import com.ong.se.project.api.dto.FinanceExpenseDecisionRequest;
import com.ong.se.project.api.dto.FinanceExpenseRequest;
import com.ong.se.project.api.dto.FinanceExpenseView;
import com.ong.se.project.api.dto.FinanceLineRequest;
import com.ong.se.project.api.dto.FinanceReallocationRequest;
import com.ong.se.project.api.dto.FinanceReallocationView;
import com.ong.se.project.api.dto.FinanceOverviewView;
import com.ong.se.project.api.dto.FinanceCommitmentRequest;
import com.ong.se.project.api.dto.FinanceCommitmentStatusRequest;
import com.ong.se.project.api.dto.FinanceCommitmentView;
import com.ong.se.project.application.FinanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/finances")
@Tag(name = "Finances")
public class FinanceController {
	private final FinanceService service;
	private final ApiResponseFactory responseFactory;

	public FinanceController(FinanceService service, ApiResponseFactory responseFactory) {
		this.service = service;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/overview")
	@PreAuthorize("hasAuthority('budget:read')")
	@Operation(summary = "Vue d'ensemble budgetaire", description = "Totaux prevu/engage/depense/reste et synthese par bailleur. Droit: budget:read.")
	public ResponseEntity<ApiResponse<FinanceOverviewView>> overview(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.overview(principal, projectId)));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('budget:read')")
	@Operation(summary = "Donnees financieres du projet", description = "Funder, lignes, engagements et depenses. Droit: budget:read.")
	public ResponseEntity<ApiResponse<FinanceData>> data(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.getData(principal, projectId)));
	}

	@GetMapping("/funders")
	@PreAuthorize("hasAuthority('budget:read')")
	@Operation(summary = "Conventions de financement", description = "Conventions avec tranches par projet. Droit: budget:read.")
	public ResponseEntity<ApiResponse<List<FinanceConventionView>>> funders(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listFunders(principal, projectId)));
	}

	@PostMapping("/funders")
	@PreAuthorize("hasAuthority('budget:manage')")
	@Operation(summary = "Creer une convention de financement", description = "Cree une convention avec tranches. Droit: budget:manage.")
	public ResponseEntity<ApiResponse<FinanceConventionView>> createFunder(@PathVariable UUID projectId,
			@Valid @RequestBody FinanceConventionRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		FinanceConventionView created = service.createConvention(principal, projectId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/projects/" + projectId + "/finances/funders/" + created.id()))
				.body(responseFactory.ok(created));
	}

	@PatchMapping("/funders/{funderId}")
	@PreAuthorize("hasAuthority('budget:manage')")
	@Operation(summary = "Mettre a jour une convention de financement", description = "Met a jour une convention avec tranches. Droit: budget:manage.")
	public ResponseEntity<ApiResponse<FinanceConventionView>> updateFunder(@PathVariable UUID projectId,
			@PathVariable UUID funderId, @RequestBody FinanceConventionRequest request,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		FinanceConventionView updated = service.updateConvention(principal, projectId, funderId, request, ifMatch,
				ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(updated));
	}

	@GetMapping("/lines")
	@PreAuthorize("hasAuthority('budget:read')")
	@Operation(summary = "Lister les lignes budgetaires", description = "Lignes budgetaires enrichies (categorie, structure, bailleur, revision). Droit: budget:read.")
	public ResponseEntity<ApiResponse<List<FinanceBudgetLineView>>> lines(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listLines(principal, projectId)));
	}

	@PostMapping("/lines")
	@PreAuthorize("hasAuthority('budget:manage')")
	@Operation(summary = "Creer une ligne budgetaire", description = "Cree une ligne budgetaire enrichie. Droit: budget:manage.")
	public ResponseEntity<ApiResponse<FinanceBudgetLineView>> createLine(@PathVariable UUID projectId,
			@Valid @RequestBody FinanceLineRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		FinanceBudgetLineView created = service.createLine(principal, projectId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/projects/" + projectId + "/finances/lines/" + created.id()))
				.body(responseFactory.ok(created));
	}

	@PatchMapping("/lines/{lineId}")
	@PreAuthorize("hasAuthority('budget:manage')")
	@Operation(summary = "Mettre a jour une ligne budgetaire", description = "Met a jour une ligne budgetaire enrichie. Droit: budget:manage.")
	public ResponseEntity<ApiResponse<FinanceBudgetLineView>> updateLine(@PathVariable UUID projectId,
			@PathVariable UUID lineId, @RequestBody FinanceLineRequest request,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		FinanceBudgetLineView updated = service.updateLine(principal, projectId, lineId, request, ifMatch, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(updated));
	}

	@GetMapping("/reallocations")
	@PreAuthorize("hasAuthority('budget:read')")
	@Operation(summary = "Historique des reallocations", description = "Reallocations de budget entre lignes. Droit: budget:read.")
	public ResponseEntity<ApiResponse<List<FinanceReallocationView>>> reallocations(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listReallocations(principal, projectId)));
	}

	@PostMapping("/reallocations")
	@PreAuthorize("hasAuthority('budget:manage')")
	@Operation(summary = "Reallouer un budget", description = "Transfert de budget entre lignes de meme devise. Droit: budget:manage.")
	public ResponseEntity<ApiResponse<FinanceReallocationView>> createReallocation(@PathVariable UUID projectId,
			@RequestBody FinanceReallocationRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		FinanceReallocationView created = service.createReallocation(principal, projectId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(created));
	}

	@GetMapping("/commitments")
	@PreAuthorize("hasAuthority('budget:read')")
	@Operation(summary = "Lister les engagements", description = "Engagements lies aux lignes budgetaires. Droit: budget:read.")
	public ResponseEntity<ApiResponse<List<FinanceCommitmentView>>> commitments(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listCommitments(principal, projectId)));
	}

	@PostMapping("/commitments")
	@PreAuthorize("hasAuthority('budget:manage')")
	@Operation(summary = "Creer un engagement", description = "Enregistrement d un engagement sur une ligne. Droit: budget:manage.")
	public ResponseEntity<ApiResponse<FinanceCommitmentView>> createCommitment(@PathVariable UUID projectId,
			@Valid @RequestBody FinanceCommitmentRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		FinanceCommitmentView created = service.createCommitment(principal, projectId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/projects/" + projectId + "/finances/commitments/" + created.id()))
				.body(responseFactory.ok(created));
	}

	@PostMapping("/commitments/{commitmentId}/status")
	@PreAuthorize("hasAuthority('budget:manage')")
	@Operation(summary = "Changer le statut d un engagement", description = "Ouvert, solde ou annule. Droit: budget:manage.")
	public ResponseEntity<ApiResponse<FinanceCommitmentView>> updateCommitmentStatus(@PathVariable UUID projectId,
			@PathVariable UUID commitmentId, @RequestBody FinanceCommitmentStatusRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		FinanceCommitmentView updated = service.updateCommitmentStatus(principal, projectId, commitmentId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(updated));
	}

	@GetMapping("/expenses")
	@PreAuthorize("hasAuthority('budget:read')")
	@Operation(summary = "Lister les depenses", description = "Depenses justifiees par une piece avec decision. Droit: budget:read.")
	public ResponseEntity<ApiResponse<List<FinanceExpenseView>>> expenses(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listExpenses(principal, projectId)));
	}

	@PostMapping("/expenses")
	@PreAuthorize("hasAuthority('budget:manage')")
	@Operation(summary = "Enregistrer une depense", description = "Depense justifiee par une piece. Droit: budget:manage.")
	public ResponseEntity<ApiResponse<FinanceExpenseView>> createExpense(@PathVariable UUID projectId,
			@Valid @RequestBody FinanceExpenseRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		FinanceExpenseView created = service.createExpense(principal, projectId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/projects/" + projectId + "/finances/expenses/" + created.id()))
				.body(responseFactory.ok(created));
	}

	@PostMapping("/expenses/{expenseId}/decision")
	@PreAuthorize("hasAuthority('budget:validate')")
	@Operation(summary = "Valider ou rejeter une depense", description = "Decision de validation/rejet par un acteur autre que l'enregistreur. Droit: budget:validate.")
	public ResponseEntity<ApiResponse<FinanceExpenseView>> decideExpense(@PathVariable UUID projectId,
			@PathVariable UUID expenseId, @RequestBody FinanceExpenseDecisionRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		FinanceExpenseView updated = service.decideExpense(principal, projectId, expenseId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(updated));
	}
}
