// Controleur REST M6 : tableaux de bord et exports.
package com.ong.se.dashboard.api;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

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
import com.ong.se.dashboard.api.dto.CreateExportRequest;
import com.ong.se.dashboard.api.dto.DashboardFilter;
import com.ong.se.dashboard.api.dto.DashboardSectionView;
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

    @GetMapping("/portfolio")
    @PreAuthorize("hasAuthority('dashboard:portfolio:read')")
    @Operation(summary = "Dashboard portefeuille")
    public ResponseEntity<ApiResponse<DashboardSectionView>> portfolio(@AuthenticationPrincipal AuthenticatedUser principal, @RequestParam(required = false) List<UUID> projectIds, @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to, @RequestParam(required = false) List<UUID> regionIds, @RequestParam(required = false) List<UUID> componentIds, @RequestParam(required = false) String groupBy) {
        return ResponseEntity.ok(responseFactory.ok(service.portfolio(principal, filter(projectIds, from, to, regionIds, componentIds, groupBy))));
    }

    @GetMapping("/projects/{projectId}")
    @PreAuthorize("hasAuthority('dashboard:project:read')")
    @Operation(summary = "Dashboard projet")
    public ResponseEntity<ApiResponse<DashboardSectionView>> project(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal, @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to, @RequestParam(required = false) String groupBy) {
        return ResponseEntity.ok(responseFactory.ok(service.projectDashboard(principal, projectId, filter(List.of(projectId), from, to, null, null, groupBy))));
    }

    @GetMapping("/indicators")
    @PreAuthorize("hasAuthority('dashboard:indicator:read')")
    @Operation(summary = "Dashboard indicateurs")
    public ResponseEntity<ApiResponse<DashboardSectionView>> indicators(@AuthenticationPrincipal AuthenticatedUser principal, @RequestParam(required = false) List<UUID> projectIds, @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to, @RequestParam(required = false) String groupBy) {
        return ResponseEntity.ok(responseFactory.ok(service.indicators(principal, filter(projectIds, from, to, null, null, groupBy))));
    }

    @GetMapping("/activities")
    @PreAuthorize("hasAuthority('dashboard:activity:read')")
    @Operation(summary = "Dashboard activites")
    public ResponseEntity<ApiResponse<DashboardSectionView>> activities(@AuthenticationPrincipal AuthenticatedUser principal, @RequestParam(required = false) List<UUID> projectIds, @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to, @RequestParam(required = false) String groupBy) {
        return ResponseEntity.ok(responseFactory.ok(service.activities(principal, filter(projectIds, from, to, null, null, groupBy))));
    }

    @GetMapping("/beneficiaries")
    @PreAuthorize("hasAuthority('dashboard:beneficiary:read')")
    @Operation(summary = "Dashboard beneficiaires")
    public ResponseEntity<ApiResponse<DashboardSectionView>> beneficiaries(@AuthenticationPrincipal AuthenticatedUser principal, @RequestParam(required = false) List<UUID> projectIds, @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        return ResponseEntity.ok(responseFactory.ok(service.beneficiaries(principal, filter(projectIds, from, to, null, null, null))));
    }

    @GetMapping("/risks")
    @PreAuthorize("hasAuthority('dashboard:risk:read')")
    @Operation(summary = "Dashboard risques")
    public ResponseEntity<ApiResponse<DashboardSectionView>> risks(@AuthenticationPrincipal AuthenticatedUser principal, @RequestParam(required = false) List<UUID> projectIds, @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        return ResponseEntity.ok(responseFactory.ok(service.risks(principal, filter(projectIds, from, to, null, null, null))));
    }

    @GetMapping("/geography")
    @PreAuthorize("hasAuthority('dashboard:geography:read')")
    @Operation(summary = "Dashboard geographie")
    public ResponseEntity<ApiResponse<DashboardSectionView>> geography(@AuthenticationPrincipal AuthenticatedUser principal, @RequestParam(required = false) List<UUID> projectIds, @RequestParam(required = false) List<UUID> regionIds) {
        return ResponseEntity.ok(responseFactory.ok(service.geography(principal, filter(projectIds, null, null, regionIds, null, null))));
    }

    @GetMapping("/budget")
    @PreAuthorize("hasAuthority('dashboard:budget:read')")
    @Operation(summary = "Dashboard budget")
    public ResponseEntity<ApiResponse<DashboardSectionView>> budget(@AuthenticationPrincipal AuthenticatedUser principal, @RequestParam(required = false) List<UUID> projectIds, @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        return ResponseEntity.ok(responseFactory.ok(service.budget(principal, filter(projectIds, from, to, null, null, null))));
    }

    @GetMapping("/trends")
    @PreAuthorize("hasAuthority('dashboard:trend:read')")
    @Operation(summary = "Dashboard tendances")
    public ResponseEntity<ApiResponse<DashboardSectionView>> trends(@AuthenticationPrincipal AuthenticatedUser principal, @RequestParam(required = false) List<UUID> projectIds, @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to, @RequestParam(required = false) String groupBy) {
        return ResponseEntity.ok(responseFactory.ok(service.trends(principal, filter(projectIds, from, to, null, null, groupBy))));
    }

    @PostMapping("/export")
    @PreAuthorize("hasAuthority('dashboard:export:create')")
    @Operation(summary = "Exporter dashboard")
    public ResponseEntity<ApiResponse<ExportJobView>> export(@Valid @RequestBody CreateExportRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        ExportJobView job = service.createExport(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.accepted().body(responseFactory.ok(job));
    }

    @GetMapping("/exports/{jobId}")
    @PreAuthorize("hasAuthority('dashboard:export:read')")
    @Operation(summary = "Statut export dashboard")
    public ResponseEntity<ApiResponse<ExportJobView>> exportStatus(@PathVariable UUID jobId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.getExport(principal, jobId)));
    }

    @GetMapping("/exports/{jobId}/download")
    @PreAuthorize("hasAuthority('dashboard:export:read')")
    @Operation(summary = "Telecharger export dashboard")
    public ResponseEntity<byte[]> download(@PathVariable UUID jobId, @AuthenticationPrincipal AuthenticatedUser principal) {
        DashboardExportJob job = service.getExportFile(principal, jobId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + job.getFileName() + "\"")
                .contentType(MediaType.parseMediaType(job.getContentType() == null ? "application/octet-stream" : job.getContentType()))
                .body(job.getFileContent());
    }

    private static DashboardFilter filter(List<UUID> projectIds, LocalDate from, LocalDate to, List<UUID> regionIds, List<UUID> componentIds, String groupBy) {
        return new DashboardFilter(projectIds, from, to, regionIds, componentIds, groupBy);
    }
}
