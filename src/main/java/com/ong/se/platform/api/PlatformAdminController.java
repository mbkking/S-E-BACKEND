package com.ong.se.platform.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.platform.api.dto.*;
import com.ong.se.platform.application.PlatformAdminService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/platform")
@Tag(name = "Platform Admin (BINOV)")
public class PlatformAdminController {

    private final PlatformAdminService service;
    private final ApiResponseFactory responseFactory;

    public PlatformAdminController(PlatformAdminService service, ApiResponseFactory responseFactory) {
        this.service = service;
        this.responseFactory = responseFactory;
    }

    // Clients / provisioning
    @PostMapping("/clients")
    @PreAuthorize("hasAuthority('platform:client:write')")
    @Operation(summary = "Provisionner un client (ONG)", description = "Cr?e une organisation cliente, une licence initiale et un compte admin org (mot de passe temporaire retourn? une seule fois).")
    public ResponseEntity<ApiResponse<ProvisionClientResponse>> provisionClient(@AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ProvisionClientRequest request) {
        return ResponseEntity.ok(responseFactory.ok(service.provisionClient(principal, request)));
    }

    @GetMapping("/clients")
    @PreAuthorize("hasAuthority('platform:client:read')")
    @Operation(summary = "Lister les clients plateforme")
    public ResponseEntity<ApiResponse<List<PlatformClientView>>> listClients() { return ResponseEntity.ok(responseFactory.ok(service.listClients())); }

    @GetMapping("/clients/{clientId}")
    @PreAuthorize("hasAuthority('platform:client:read')")
    @Operation(summary = "Obtenir un client plateforme")
    public ResponseEntity<ApiResponse<PlatformClientView>> getClient(@PathVariable UUID clientId) { return ResponseEntity.ok(responseFactory.ok(service.getClient(clientId))); }

    @PatchMapping("/clients/{clientId}/status")
    @PreAuthorize("hasAuthority('platform:client:write')")
    @Operation(summary = "Modifier le statut d'un client")
    public ResponseEntity<ApiResponse<PlatformClientView>> updateClientStatus(@PathVariable UUID clientId, @Valid @RequestBody PlatformClientStatusRequest request) {
        return ResponseEntity.ok(responseFactory.ok(service.updateClientStatus(clientId, request.status())));
    }

    // Licenses
    @PostMapping("/clients/{clientId}/licenses")
    @PreAuthorize("hasAuthority('platform:license:write')")
    @Operation(summary = "Cr?er une licence client")
    public ResponseEntity<ApiResponse<PlatformLicenseView>> createLicense(@PathVariable UUID clientId, @RequestBody PlatformLicenseRequest request) {
        return ResponseEntity.ok(responseFactory.ok(service.createLicense(clientId, request)));
    }

    @GetMapping("/clients/{clientId}/licenses")
    @PreAuthorize("hasAuthority('platform:license:read')")
    @Operation(summary = "Lister les licences d'un client")
    public ResponseEntity<ApiResponse<List<PlatformLicenseView>>> listLicenses(@PathVariable UUID clientId) { return ResponseEntity.ok(responseFactory.ok(service.listLicenses(clientId))); }

    @PatchMapping("/licenses/{licenseId}")
    @PreAuthorize("hasAuthority('platform:license:write')")
    @Operation(summary = "Mettre a jour une licence")
    public ResponseEntity<ApiResponse<PlatformLicenseView>> updateLicense(@PathVariable UUID licenseId, @RequestBody PlatformLicenseRequest request) {
        return ResponseEntity.ok(responseFactory.ok(service.updateLicense(licenseId, request)));
    }

    // Modules
    @PostMapping("/modules")
    @PreAuthorize("hasAuthority('platform:module:write')")
    @Operation(summary = "Cr?er un module plateforme")
    public ResponseEntity<ApiResponse<PlatformModuleView>> createModule(@RequestBody PlatformModuleRequest request) { return ResponseEntity.ok(responseFactory.ok(service.createModule(request))); }

    @GetMapping("/modules")
    @PreAuthorize("hasAuthority('platform:module:read')")
    @Operation(summary = "Lister les modules plateforme")
    public ResponseEntity<ApiResponse<List<PlatformModuleView>>> listModules() { return ResponseEntity.ok(responseFactory.ok(service.listModules())); }

    @PatchMapping("/modules/{moduleId}")
    @PreAuthorize("hasAuthority('platform:module:write')")
    @Operation(summary = "Mettre a jour un module plateforme")
    public ResponseEntity<ApiResponse<PlatformModuleView>> updateModule(@PathVariable UUID moduleId, @RequestBody PlatformModuleRequest request) { return ResponseEntity.ok(responseFactory.ok(service.updateModule(moduleId, request))); }

    @GetMapping("/clients/{clientId}/modules")
    @PreAuthorize("hasAuthority('platform:module:read')")
    @Operation(summary = "Lister les modules d'un client")
    public ResponseEntity<ApiResponse<List<PlatformClientModuleView>>> listClientModules(@PathVariable UUID clientId) { return ResponseEntity.ok(responseFactory.ok(service.listClientModules(clientId))); }

    @PutMapping("/clients/{clientId}/modules/{moduleId}")
    @PreAuthorize("hasAuthority('platform:module:write')")
    @Operation(summary = "Activer/desactiver un module pour un client")
    public ResponseEntity<ApiResponse<PlatformClientModuleView>> setClientModule(@PathVariable UUID clientId, @PathVariable UUID moduleId, @RequestBody PlatformClientModuleRequest request) {
        return ResponseEntity.ok(responseFactory.ok(service.setClientModule(clientId, moduleId, request.enabled())));
    }

    // Platform team
    @PostMapping("/team-users")
    @PreAuthorize("hasAuthority('platform:team:write')")
    @Operation(summary = "Cr?er un utilisateur plateforme BINOV")
    public ResponseEntity<ApiResponse<PlatformTeamUserView>> createPlatformUser(@AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody PlatformTeamUserRequest request) {
        return ResponseEntity.ok(responseFactory.ok(service.createPlatformUser(principal, request)));
    }

    @GetMapping("/team-users")
    @PreAuthorize("hasAuthority('platform:team:read')")
    @Operation(summary = "Lister les utilisateurs plateforme")
    public ResponseEntity<ApiResponse<List<PlatformTeamUserView>>> listPlatformUsers() { return ResponseEntity.ok(responseFactory.ok(service.listPlatformUsers())); }

    // Invitations
    @PostMapping("/invitations")
    @PreAuthorize("hasAuthority('platform:invitation:write')")
    @Operation(summary = "Cr?er une invitation plateforme")
    public ResponseEntity<ApiResponse<PlatformInvitationView>> createInvitation(@AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody PlatformInvitationRequest request) {
        return ResponseEntity.ok(responseFactory.ok(service.createInvitation(principal, request)));
    }

    @GetMapping("/invitations")
    @PreAuthorize("hasAuthority('platform:invitation:read')")
    @Operation(summary = "Lister les invitations plateforme")
    public ResponseEntity<ApiResponse<List<PlatformInvitationView>>> listInvitations() { return ResponseEntity.ok(responseFactory.ok(service.listInvitations())); }

    @PostMapping("/invitations/{invitationId}/revoke")
    @PreAuthorize("hasAuthority('platform:invitation:write')")
    @Operation(summary = "R?voquer une invitation plateforme")
    public ResponseEntity<ApiResponse<PlatformInvitationView>> revokeInvitation(@PathVariable UUID invitationId) { return ResponseEntity.ok(responseFactory.ok(service.revokeInvitation(invitationId))); }

    @PostMapping("/invitations/accept")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Accepter une invitation plateforme")
    public ResponseEntity<ApiResponse<PlatformInvitationView>> acceptInvitation(@AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody PlatformInvitationAcceptRequest request) {
        return ResponseEntity.ok(responseFactory.ok(service.acceptInvitation(principal, request)));
    }
}
