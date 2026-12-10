// Controleur REST M6 : tableaux de bord, analyses et exports.
package com.ong.se.dashboard.api;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.MultiValueMap;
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
import com.ong.se.dashboard.api.dto.CreateExportRequest;
import com.ong.se.dashboard.api.dto.DashboardBreakdownView;
import com.ong.se.dashboard.api.dto.DashboardFilter;
import com.ong.se.dashboard.api.dto.DashboardFiltersView;
import com.ong.se.dashboard.api.dto.DashboardProfileView;
import com.ong.se.dashboard.api.dto.DashboardSectionView;
import com.ong.se.dashboard.api.dto.DashboardSeriesView;
import com.ong.se.dashboard.api.dto.ExportJobView;
import com.ong.se.dashboard.application.DashboardService;
import com.ong.se.dashboard.domain.DashboardExportJob;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/dashboards")
@Validated
@Tag(name = "Dashboards")
public class DashboardController {

	private final DashboardService service;
	private final ApiResponseFactory responseFactory;

	public DashboardController(DashboardService service, ApiResponseFactory responseFactory) {
		this.service = service;
		this.responseFactory = responseFactory;
	}

	// ------------------------------------------------------------------
	// Vue globale et portefeuille
	// ------------------------------------------------------------------

	@GetMapping("/overview")
	@PreAuthorize("hasAuthority('dashboard:overview:read')")
	@Operation(summary = "Vue globale des tableaux de bord")
	public ResponseEntity<ApiResponse<DashboardSectionView>> overview(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.overview(principal, filter(params))));
	}

	@GetMapping("/portfolio")
	@PreAuthorize("hasAuthority('dashboard:portfolio:read')")
	@Operation(summary = "Dashboard portefeuille")
	public ResponseEntity<ApiResponse<DashboardSectionView>> portfolio(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.portfolio(principal, filter(params))));
	}

	@GetMapping("/projects/{projectId}")
	@PreAuthorize("hasAuthority('dashboard:project:read')")
	@Operation(summary = "Dashboard projet")
	public ResponseEntity<ApiResponse<DashboardSectionView>> project(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.projectDashboard(principal, projectId, filter(params))));
	}

	@GetMapping("/me")
	@PreAuthorize("hasAuthority('dashboard:profile:read')")
	@Operation(summary = "Profil et sections de tableau de bord accessibles")
	public ResponseEntity<ApiResponse<DashboardProfileView>> me(
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.me(principal)));
	}

	@GetMapping("/filters")
	@PreAuthorize("hasAuthority('dashboard:filter:read')")
	@Operation(summary = "Valeurs de filtres disponibles dans le perimetre")
	public ResponseEntity<ApiResponse<DashboardFiltersView>> filters(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.filters(principal, filter(params))));
	}

	// ------------------------------------------------------------------
	// Sections metier
	// ------------------------------------------------------------------

	@GetMapping("/indicators")
	@PreAuthorize("hasAuthority('dashboard:indicator:read')")
	@Operation(summary = "Dashboard indicateurs et taux d'atteinte")
	public ResponseEntity<ApiResponse<DashboardSectionView>> indicators(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.indicators(principal, filter(params))));
	}

	@GetMapping("/activities")
	@PreAuthorize("hasAuthority('dashboard:activity:read')")
	@Operation(summary = "Dashboard activites et execution")
	public ResponseEntity<ApiResponse<DashboardSectionView>> activities(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.activities(principal, filter(params))));
	}

	@GetMapping("/beneficiaries")
	@PreAuthorize("hasAuthority('dashboard:beneficiary:read')")
	@Operation(summary = "Dashboard beneficiaires et interventions")
	public ResponseEntity<ApiResponse<DashboardSectionView>> beneficiaries(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.beneficiaries(principal, filter(params))));
	}

	@GetMapping("/risks")
	@PreAuthorize("hasAuthority('dashboard:risk:read')")
	@Operation(summary = "Dashboard risques et mesures d'attenuation")
	public ResponseEntity<ApiResponse<DashboardSectionView>> risks(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.risks(principal, filter(params))));
	}

	@GetMapping("/evaluations")
	@PreAuthorize("hasAuthority('dashboard:evaluation:read')")
	@Operation(summary = "Dashboard evaluations et recommandations")
	public ResponseEntity<ApiResponse<DashboardSectionView>> evaluations(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.evaluations(principal, filter(params))));
	}

	@GetMapping("/geography")
	@PreAuthorize("hasAuthority('dashboard:geography:read')")
	@Operation(summary = "Dashboard geographie")
	public ResponseEntity<ApiResponse<DashboardSectionView>> geography(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.geography(principal, filter(params))));
	}

	@GetMapping("/zones")
	@PreAuthorize("hasAuthority('dashboard:geography:read')")
	@Operation(summary = "Analyse par zone geographique")
	public ResponseEntity<ApiResponse<DashboardSectionView>> zones(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.zones(principal, filter(params))));
	}

	@GetMapping("/periods")
	@PreAuthorize("hasAuthority('dashboard:overview:read')")
	@Operation(summary = "Analyse par periode")
	public ResponseEntity<ApiResponse<DashboardSectionView>> periods(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.periods(principal, filter(params))));
	}

	@GetMapping("/series")
	@PreAuthorize("hasAuthority('dashboard:trend:read')")
	@Operation(summary = "Series temporelles")
	public ResponseEntity<ApiResponse<DashboardSeriesView>> series(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam(required = false) String metric,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.series(principal, filter(params), metric)));
	}

	@GetMapping("/breakdown")
	@PreAuthorize("hasAuthority('dashboard:overview:read')")
	@Operation(summary = "Repartition par dimension")
	public ResponseEntity<ApiResponse<DashboardBreakdownView>> breakdown(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.breakdown(principal, filter(params))));
	}

	@GetMapping("/budget")
	@PreAuthorize("hasAuthority('dashboard:budget:read')")
	@Operation(summary = "Dashboard budget")
	public ResponseEntity<ApiResponse<DashboardSectionView>> budget(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.budget(principal, filter(params))));
	}

	@GetMapping("/trends")
	@PreAuthorize("hasAuthority('dashboard:trend:read')")
	@Operation(summary = "Dashboard tendances")
	public ResponseEntity<ApiResponse<DashboardSectionView>> trends(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam MultiValueMap<String, String> params) {
		return ResponseEntity.ok(responseFactory.ok(service.trends(principal, filter(params))));
	}

	// ------------------------------------------------------------------
	// Exports
	// ------------------------------------------------------------------

	@PostMapping("/export")
	@PreAuthorize("hasAuthority('dashboard:export:create')")
	@Operation(summary = "Exporter dashboard")
	public ResponseEntity<ApiResponse<ExportJobView>> export(@Valid @RequestBody CreateExportRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		ExportJobView job = service.createExport(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.accepted().body(responseFactory.ok(job));
	}

	@GetMapping("/exports/{jobId}")
	@PreAuthorize("hasAuthority('dashboard:export:read')")
	@Operation(summary = "Statut export dashboard")
	public ResponseEntity<ApiResponse<ExportJobView>> exportStatus(@PathVariable UUID jobId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.getExport(principal, jobId)));
	}

	@GetMapping("/exports/{jobId}/download")
	@PreAuthorize("hasAuthority('dashboard:export:read')")
	@Operation(summary = "Telecharger export dashboard")
	public ResponseEntity<byte[]> download(@PathVariable UUID jobId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		DashboardExportJob job = service.getExportFile(principal, jobId);
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + job.getFileName() + "\"")
				.contentType(MediaType.parseMediaType(
						job.getContentType() == null ? "application/octet-stream" : job.getContentType()))
				.body(job.getFileContent());
	}

	// ------------------------------------------------------------------
	// Binding des filtres
	// ------------------------------------------------------------------

	private static DashboardFilter filter(MultiValueMap<String, String> params) {
		return new DashboardFilter(
				uuids(params, "projectIds"),
				date(params, "from"),
				date(params, "to"),
				uuids(params, "regionIds"),
				uuids(params, "componentIds"),
				value(params, "groupBy"),
				uuid(params, "organizationId"),
				uuid(params, "donorId"),
				values(params, "statuses"),
				values(params, "indicatorLevels"),
				value(params, "zoneLevel"),
				value(params, "granularity"),
				uuids(params, "indicatorIds"),
				value(params, "profile"));
	}

	private static String value(MultiValueMap<String, String> params, String name) {
		String value = params.getFirst(name);
		return value == null || value.isBlank() ? null : value.trim();
	}

	private static List<String> values(MultiValueMap<String, String> params, String name) {
		List<String> values = params.get(name);
		if (values == null || values.isEmpty()) {
			return null;
		}
		List<String> cleaned = new java.util.ArrayList<>();
		for (String entry : values) {
			if (entry == null) {
				continue;
			}
			for (String part : entry.split(",")) {
				if (!part.isBlank()) {
					cleaned.add(part.trim());
				}
			}
		}
		return cleaned.isEmpty() ? null : List.copyOf(cleaned);
	}

	private static List<UUID> uuids(MultiValueMap<String, String> params, String name) {
		List<String> values = values(params, name);
		if (values == null) {
			// support des listes separees par des virgules
			String single = value(params, name);
			if (single == null) {
				return null;
			}
			values = List.of(single.split(","));
		}
		List<UUID> ids = new java.util.ArrayList<>();
		for (String entry : values) {
			for (String part : entry.split(",")) {
				if (!part.isBlank()) {
					ids.add(UUID.fromString(part.trim()));
				}
			}
		}
		return ids.isEmpty() ? null : List.copyOf(ids);
	}

	private static UUID uuid(MultiValueMap<String, String> params, String name) {
		String value = value(params, name);
		return value == null ? null : UUID.fromString(value);
	}

	private static LocalDate date(MultiValueMap<String, String> params, String name) {
		String value = value(params, name);
		return value == null ? null : LocalDate.parse(value);
	}
}
