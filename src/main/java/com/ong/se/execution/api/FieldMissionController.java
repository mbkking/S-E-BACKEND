// Controleur REST M5 : missions agent terrain.
package com.ong.se.execution.api;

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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.execution.api.dto.FieldMissionRequest;
import com.ong.se.execution.api.dto.FieldMissionStatusRequest;
import com.ong.se.execution.api.dto.FieldMissionValidateRequest;
import com.ong.se.execution.api.dto.FieldMissionView;
import com.ong.se.execution.application.FieldMissionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Missions terrain")
public class FieldMissionController {
    private final FieldMissionService service;
    private final ApiResponseFactory responseFactory;

    public FieldMissionController(FieldMissionService service, ApiResponseFactory responseFactory) {
        this.service = service;
        this.responseFactory = responseFactory;
    }

    @PostMapping("/field-missions")
    @PreAuthorize("hasAuthority('field_mission:create')")
    @Operation(summary = "Creer mission terrain")
    public ResponseEntity<ApiResponse<FieldMissionView>> create(@Valid @RequestBody FieldMissionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        FieldMissionView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/field-missions/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/projects/{projectId}/field-missions")
    @PreAuthorize("hasAuthority('field_mission:read')")
    @Operation(summary = "Lister missions terrain du projet")
    public ResponseEntity<ApiResponse<List<FieldMissionView>>> listByProject(@PathVariable UUID projectId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.listByProject(principal, projectId)));
    }

    @GetMapping("/field-missions/{missionId}")
    @PreAuthorize("hasAuthority('field_mission:read')")
    @Operation(summary = "Detail mission terrain")
    public ResponseEntity<ApiResponse<FieldMissionView>> get(@PathVariable UUID missionId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.get(principal, missionId)));
    }

    @PatchMapping("/field-missions/{missionId}")
    @PreAuthorize("hasAuthority('field_mission:update')")
    @Operation(summary = "Modifier mission terrain")
    public ResponseEntity<ApiResponse<FieldMissionView>> update(@PathVariable UUID missionId,
            @RequestBody FieldMissionRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.update(principal, missionId, request, ClientInfo.ip(http),
                ClientInfo.userAgent(http))));
    }

    @PostMapping("/field-missions/{missionId}/status")
    @PreAuthorize("hasAnyAuthority('field_mission:update','field_mission:read')")
    @Operation(summary = "Changer statut mission terrain")
    public ResponseEntity<ApiResponse<FieldMissionView>> updateStatus(@PathVariable UUID missionId,
            @RequestBody FieldMissionStatusRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateStatus(principal, missionId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/field-missions/{missionId}/validate")
    @PreAuthorize("hasAuthority('field_mission:validate')")
    @Operation(summary = "Valider une mission terrain terminee")
    public ResponseEntity<ApiResponse<FieldMissionView>> validate(@PathVariable UUID missionId,
            @RequestBody(required = false) FieldMissionValidateRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.validate(principal, missionId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
}
