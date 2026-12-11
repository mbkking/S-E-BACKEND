// Controleur REST de la cloture M11 (lot 5).
package com.ong.se.finance.api;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
import com.ong.se.finance.api.dto.ClosingDtos.AssetRequest;
import com.ong.se.finance.api.dto.ClosingDtos.AssetView;
import com.ong.se.finance.api.dto.ClosingDtos.DepreciationResult;
import com.ong.se.finance.api.dto.ClosingDtos.FiscalYearView;
import com.ong.se.finance.api.dto.ClosingDtos.Statements;
import com.ong.se.finance.application.ClosingService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/finance")
@Validated
@Tag(name = "M11 Clôture")
public class ClosingController {

	private final ClosingService service;
	private final ApiResponseFactory responses;

	public ClosingController(ClosingService service, ApiResponseFactory responses) {
		this.service = service;
		this.responses = responses;
	}

	@GetMapping("/assets")
	@PreAuthorize("hasAnyAuthority('finance:read','asset:manage')")
	@Operation(summary = "Immobilisations, amortissements cumulés et valeur nette")
	public ResponseEntity<ApiResponse<List<AssetView>>> assets(@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.assets(user)));
	}

	@PostMapping("/assets")
	@PreAuthorize("hasAuthority('asset:manage')")
	@Operation(summary = "Enregistrer une immobilisation")
	public ResponseEntity<ApiResponse<AssetView>> createAsset(@Valid @RequestBody AssetRequest request,
			@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.createAsset(user, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/assets/depreciation/{year}")
	@PreAuthorize("hasAuthority('asset:manage')")
	@Operation(summary = "Passer les dotations aux amortissements de l'année", description = "D 681 / C 28x au 31 décembre, une fois par an.")
	public ResponseEntity<ApiResponse<DepreciationResult>> depreciate(@PathVariable int year, @AuthenticationPrincipal AuthenticatedUser user,
			HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.depreciate(user, year, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/fiscal-years")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Exercices clôturés")
	public ResponseEntity<ApiResponse<List<FiscalYearView>>> years(@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.fiscalYears(user)));
	}

	@PostMapping("/fiscal-years/{year}/close")
	@PreAuthorize("hasAuthority('period:close')")
	@Operation(summary = "Clôturer l'exercice", description = "Résultat contre 130 au 31 décembre, à-nouveaux au 1er janvier, décembre clôturé.")
	public ResponseEntity<ApiResponse<FiscalYearView>> close(@PathVariable int year, @AuthenticationPrincipal AuthenticatedUser user,
			HttpServletRequest http) {
		return ResponseEntity.ok(responses.ok(service.closeYear(user, year, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/statements")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Bilan et compte de résultat simplifiés", description = "Par devise ; à valider par l'expert-comptable.")
	public ResponseEntity<ApiResponse<Statements>> statements(@RequestParam int year, @RequestParam(required = false) String currency,
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.statements(user, year, currency)));
	}

	@GetMapping(value = "/exports/entries.csv", produces = "text/csv")
	@PreAuthorize("hasAuthority('finance:read')")
	@Operation(summary = "Exporter les écritures (CSV)", description = "Séparateur « ; », UTF-8 ; base de l'export TOM²PRO (gabarit à confirmer).")
	public ResponseEntity<byte[]> export(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ecritures.csv\"")
				.body(service.export(user, from, to));
	}
}
