// Controleur REST des parametres financiers, fournisseurs et execution budgetaire (M11, lot 2).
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
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.finance.api.dto.ExpenseDtos.SettingsRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.SettingsView;
import com.ong.se.finance.api.dto.ExpenseDtos.SupplierRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.SupplierView;
import com.ong.se.finance.application.BudgetAvailability.LineExecution;
import com.ong.se.finance.application.FinanceReferenceService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "M11 Parametres et fournisseurs")
public class FinanceReferenceController {

	private final FinanceReferenceService service;
	private final ApiResponseFactory responseFactory;

	public FinanceReferenceController(FinanceReferenceService service, ApiResponseFactory responseFactory) {
		this.service = service;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/finance/settings")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Paramètres financiers", description = "Plafond des petites dépenses, devis, tolérance des "
			+ "factures, délais de justification, visa du chef de projet.")
	public ResponseEntity<ApiResponse<SettingsView>> settings(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.settings(principal)));
	}

	@PatchMapping("/finance/settings")
	@PreAuthorize("hasAuthority('finance:settings')")
	@Operation(summary = "Modifier les paramètres financiers")
	public ResponseEntity<ApiResponse<SettingsView>> updateSettings(@RequestBody SettingsRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.updateSettings(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/finance/suppliers")
	@PreAuthorize("hasAnyAuthority('finance:read','expense:request')")
	@Operation(summary = "Fournisseurs")
	public ResponseEntity<ApiResponse<List<SupplierView>>> suppliers(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.suppliers(principal)));
	}

	@PostMapping("/finance/suppliers")
	@PreAuthorize("hasAnyAuthority('expense:impute','finance:settings')")
	@Operation(summary = "Créer un fournisseur")
	public ResponseEntity<ApiResponse<SupplierView>> createSupplier(@Valid @RequestBody SupplierRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		SupplierView created = service.createSupplier(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/finance/suppliers/" + created.id())).body(responseFactory.ok(created));
	}

	@PatchMapping("/finance/suppliers/{id}")
	@PreAuthorize("hasAnyAuthority('expense:impute','finance:settings')")
	@Operation(summary = "Modifier un fournisseur")
	public ResponseEntity<ApiResponse<SupplierView>> updateSupplier(@PathVariable UUID id, @Valid @RequestBody SupplierRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.updateSupplier(principal, id, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/projects/{projectId}/budget-execution")
	@PreAuthorize("hasAnyAuthority('finance:read','expense:request')")
	@Operation(summary = "Exécution budgétaire du projet", description = "Par ligne : budget, engagé, payé, en attente, "
			+ "disponible et taux, dans la devise de la ligne.")
	public ResponseEntity<ApiResponse<List<LineExecution>>> budgetExecution(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.budgetExecution(principal, projectId)));
	}
}
