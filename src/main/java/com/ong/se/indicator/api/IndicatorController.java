// Controleur REST M3 : indicateurs.
package com.ong.se.indicator.api;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.api.PageRequestFactory;
import com.ong.se.common.api.PageResponse;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.indicator.api.dto.AggregateStatisticsView;
import com.ong.se.indicator.api.dto.CreateDisaggregationRequest;
import com.ong.se.indicator.api.dto.CreateIndicatorRequest;
import com.ong.se.indicator.api.dto.CreateRealisationRequest;
import com.ong.se.indicator.api.dto.CreateTargetRequest;
import com.ong.se.indicator.api.dto.DisaggregationView;
import com.ong.se.indicator.api.dto.IndicatorHistoryView;
import com.ong.se.indicator.api.dto.IndicatorListItem;
import com.ong.se.indicator.api.dto.IndicatorStatisticsView;
import com.ong.se.indicator.api.dto.IndicatorView;
import com.ong.se.indicator.api.dto.PerformanceView;
import com.ong.se.indicator.api.dto.RealisationView;
import com.ong.se.indicator.api.dto.TargetView;
import com.ong.se.indicator.api.dto.UpdateDisaggregationRequest;
import com.ong.se.indicator.api.dto.UpdateIndicatorRequest;
import com.ong.se.indicator.application.IndicatorService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/indicators")
@Validated
@Tag(name = "Indicateurs")
public class IndicatorController {

	private final IndicatorService service;
	private final PageRequestFactory pageRequestFactory;
	private final ApiResponseFactory responseFactory;

	public IndicatorController(IndicatorService service, PageRequestFactory pageRequestFactory,
			ApiResponseFactory responseFactory) {
		this.service = service;
		this.pageRequestFactory = pageRequestFactory;
		this.responseFactory = responseFactory;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Lister indicateurs")
	public ResponseEntity<ApiResponse<PageResponse<IndicatorListItem>>> list(
			@RequestParam(required = false) String q,
			@RequestParam(required = false) String level,
			@RequestParam(required = false) UUID projectId,
			@RequestParam(required = false) String unit,
			@RequestParam(required = false) String type,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) UUID managerId,
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
				IndicatorService.SORT_WHITELIST);
		Page<IndicatorListItem> result = service.list(principal, q, level, projectId, unit, type, status, managerId,
				pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@GetMapping("/statistics")
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Agréger les statistiques de plusieurs indicateurs homogènes")
	public ResponseEntity<ApiResponse<AggregateStatisticsView>> aggregateStatistics(
			@RequestParam List<UUID> indicatorIds,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodStart,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodEnd,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory
				.ok(service.aggregateStatistics(principal, indicatorIds, periodStart, periodEnd)));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('indicator:create')")
	@Operation(summary = "Créer indicateur")
	public ResponseEntity<ApiResponse<IndicatorView>> create(@Valid @RequestBody CreateIndicatorRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		IndicatorView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/indicators/" + created.id()))
				.body(responseFactory.ok(created));
	}

	@GetMapping("/{indicatorId}")
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Détail indicateur")
	public ResponseEntity<ApiResponse<IndicatorView>> get(@PathVariable UUID indicatorId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.get(principal, indicatorId)));
	}

	@PatchMapping("/{indicatorId}")
	@PreAuthorize("hasAuthority('indicator:update')")
	@Operation(summary = "Modifier indicateur")
	public ResponseEntity<ApiResponse<IndicatorView>> update(@PathVariable UUID indicatorId,
			@Valid @RequestBody UpdateIndicatorRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				service.update(principal, indicatorId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/{indicatorId}/targets")
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Lister cibles")
	public ResponseEntity<ApiResponse<List<TargetView>>> listTargets(@PathVariable UUID indicatorId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listTargets(principal, indicatorId)));
	}

	@PostMapping("/{indicatorId}/targets")
	@PreAuthorize("hasAuthority('indicator:manage_targets')")
	@Operation(summary = "Créer cible")
	public ResponseEntity<ApiResponse<TargetView>> createTarget(@PathVariable UUID indicatorId,
			@Valid @RequestBody CreateTargetRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		TargetView created = service.createTarget(principal, indicatorId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/targets/" + created.id()))
				.body(responseFactory.ok(created));
	}

	@GetMapping("/{indicatorId}/disaggregations")
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Lister désagrégations")
	public ResponseEntity<ApiResponse<List<DisaggregationView>>> listDisaggregations(@PathVariable UUID indicatorId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listDisaggregations(principal, indicatorId)));
	}

	@PostMapping("/{indicatorId}/disaggregations")
	@PreAuthorize("hasAuthority('indicator:manage_disaggregations')")
	@Operation(summary = "Ajouter désagrégation")
	public ResponseEntity<ApiResponse<DisaggregationView>> addDisaggregation(@PathVariable UUID indicatorId,
			@Valid @RequestBody CreateDisaggregationRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.addDisaggregation(principal, indicatorId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PatchMapping("/{indicatorId}/disaggregations/{disaggregationId}")
	@PreAuthorize("hasAuthority('indicator:manage_disaggregations')")
	@Operation(summary = "Modifier désagrégation")
	public ResponseEntity<ApiResponse<DisaggregationView>> updateDisaggregation(@PathVariable UUID indicatorId,
			@PathVariable UUID disaggregationId, @Valid @RequestBody UpdateDisaggregationRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.updateDisaggregation(principal, indicatorId,
				disaggregationId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@DeleteMapping("/{indicatorId}/disaggregations/{disaggregationId}")
	@PreAuthorize("hasAuthority('indicator:manage_disaggregations')")
	@Operation(summary = "Supprimer désagrégation non utilisée")
	public ResponseEntity<ApiResponse<Void>> deleteDisaggregation(@PathVariable UUID indicatorId,
			@PathVariable UUID disaggregationId, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		service.deleteDisaggregation(principal, indicatorId, disaggregationId, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@PostMapping("/{indicatorId}/realisations")
	@PreAuthorize("hasAuthority('indicator:create_realisation')")
	@Operation(summary = "Créer réalisation")
	public ResponseEntity<ApiResponse<RealisationView>> createRealisation(@PathVariable UUID indicatorId,
			@Valid @RequestBody CreateRealisationRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		RealisationView created = service.createRealisation(principal, indicatorId, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/realisations/" + created.id()))
				.body(responseFactory.ok(created));
	}

	@GetMapping("/{indicatorId}/realisations")
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Lister réalisations")
	public ResponseEntity<ApiResponse<PageResponse<RealisationView>>> listRealisations(@PathVariable UUID indicatorId,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodStart,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodEnd,
			@RequestParam(required = false) String zoneLabel,
			@RequestParam(required = false) String source,
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
				SortWhitelist.of("createdAt", "periodStart", "periodEnd", "status", "value")
						.withDefault("createdAt", org.springframework.data.domain.Sort.Direction.DESC));
		Page<RealisationView> result = service.listRealisations(principal, indicatorId, status, periodStart, periodEnd,
				zoneLabel, source, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@PostMapping("/{indicatorId}/recalculate")
	@PreAuthorize("hasAuthority('indicator:recalculate')")
	@Operation(summary = "Recalculer performance")
	public ResponseEntity<ApiResponse<PerformanceView>> recalculate(@PathVariable UUID indicatorId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodStart,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodEnd,
			@RequestParam(required = false) UUID disaggregationId,
			@RequestParam(required = false) String disaggregationValue,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.recalculate(principal, indicatorId, periodStart, periodEnd,
				disaggregationId, disaggregationValue, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/{indicatorId}/performance")
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Performance indicateur")
	public ResponseEntity<ApiResponse<PerformanceView>> performance(@PathVariable UUID indicatorId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodStart,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodEnd,
			@RequestParam(required = false) UUID disaggregationId,
			@RequestParam(required = false) String disaggregationValue,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.performance(principal, indicatorId, periodStart, periodEnd,
				disaggregationId, disaggregationValue)));
	}

	@GetMapping("/{indicatorId}/statistics")
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Statistiques indicateur (global, par période et par désagrégation)")
	public ResponseEntity<ApiResponse<IndicatorStatisticsView>> statistics(@PathVariable UUID indicatorId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodStart,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodEnd,
			@RequestParam(required = false) UUID disaggregationId,
			@RequestParam(required = false) String disaggregationValue,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.statistics(principal, indicatorId, periodStart, periodEnd,
				disaggregationId, disaggregationValue)));
	}

	@GetMapping("/{indicatorId}/history")
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Historique indicateur")
	public ResponseEntity<ApiResponse<List<IndicatorHistoryView>>> history(@PathVariable UUID indicatorId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.history(principal, indicatorId)));
	}

	@GetMapping("/{indicatorId}/results")
	@PreAuthorize("hasAuthority('indicator:read')")
	@Operation(summary = "Lister les résultats de cadre logique liés à l'indicateur")
	public ResponseEntity<ApiResponse<List<UUID>>> results(@PathVariable UUID indicatorId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listResultIds(principal, indicatorId)));
	}

	@GetMapping("/{indicatorId}/export")
	@PreAuthorize("hasAuthority('indicator:export')")
	@Operation(summary = "Exporter indicateur")
	public ResponseEntity<ApiResponse<Object>> export(@PathVariable UUID indicatorId,
			@RequestParam(defaultValue = "json") String format,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		if (!"json".equalsIgnoreCase(format)) {
			throw new ApiException(ErrorCode.BAD_REQUEST,
					"Export csv/xlsx/pdf non implémenté dans ce lot; utiliser format=json.");
		}
		return ResponseEntity.ok(responseFactory.ok(service.get(principal, indicatorId)));
	}

	private static String sortString(Pageable pageable) {
		return pageable.getSort().stream()
				.map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase(Locale.ROOT))
				.collect(Collectors.joining(","));
	}
}
