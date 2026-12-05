// Controleur REST M8 : beneficiaires, menages, interventions.
package com.ong.se.beneficiary.api;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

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

import com.ong.se.beneficiary.api.dto.BeneficiaryProjectRequest;
import com.ong.se.beneficiary.api.dto.BeneficiaryView;
import com.ong.se.beneficiary.api.dto.CreateBeneficiaryRequest;
import com.ong.se.beneficiary.api.dto.CreateHouseholdRequest;
import com.ong.se.beneficiary.api.dto.CreateInterventionRequest;
import com.ong.se.beneficiary.api.dto.DuplicateCaseView;
import com.ong.se.beneficiary.api.dto.DuplicateCheckRequest;
import com.ong.se.beneficiary.api.dto.HouseholdMemberRequest;
import com.ong.se.beneficiary.api.dto.HouseholdMemberView;
import com.ong.se.beneficiary.api.dto.HouseholdLineageView;
import com.ong.se.beneficiary.api.dto.SplitHouseholdRequest;
import com.ong.se.beneficiary.api.dto.SplitHouseholdResult;
import com.ong.se.beneficiary.api.dto.TransferMemberRequest;
import com.ong.se.beneficiary.api.dto.HouseholdView;
import com.ong.se.beneficiary.api.dto.InterventionView;
import com.ong.se.beneficiary.api.dto.ResolveDuplicateRequest;
import com.ong.se.beneficiary.api.dto.UpdateBeneficiaryRequest;
import com.ong.se.beneficiary.api.dto.UpdateInterventionRequest;
import com.ong.se.beneficiary.application.BeneficiaryService;
import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.api.PageRequestFactory;
import com.ong.se.common.api.PageResponse;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.common.web.SortWhitelist;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Beneficiaries")
public class BeneficiaryController {
    private static final SortWhitelist SORT = SortWhitelist.of("createdAt", "fullName", "occurredAt", "status");
    private final BeneficiaryService service;
    private final ApiResponseFactory responseFactory;
    private final PageRequestFactory pageRequestFactory;

    public BeneficiaryController(BeneficiaryService service, ApiResponseFactory responseFactory, PageRequestFactory pageRequestFactory) {
        this.service = service;
        this.responseFactory = responseFactory;
        this.pageRequestFactory = pageRequestFactory;
    }

    private String sortString(Pageable pageable) { return pageable.getSort().isSorted() ? pageable.getSort().toList().get(0).getProperty() + "," + pageable.getSort().toList().get(0).getDirection().name().toLowerCase() : null; }

    @GetMapping("/beneficiaries")
    @PreAuthorize("hasAuthority('beneficiary:read')")
    @Operation(summary = "Lister beneficiaires")
    public ResponseEntity<ApiResponse<PageResponse<BeneficiaryView>>> listBeneficiaries(@RequestParam(required=false) String q, @RequestParam(required=false) UUID projectId, @RequestParam(required=false) String type, @RequestParam(required=false) UUID zoneId, @RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT);
        Page<BeneficiaryView> result = service.listBeneficiaries(principal, q, projectId, type, zoneId, pageable);
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
    }

    @PostMapping("/beneficiaries")
    @PreAuthorize("hasAuthority('beneficiary:create')")
    @Operation(summary = "Creer beneficiaire")
    public ResponseEntity<ApiResponse<BeneficiaryView>> createBeneficiary(@Valid @RequestBody CreateBeneficiaryRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        BeneficiaryView created = service.createBeneficiary(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/beneficiaries/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/beneficiaries/{beneficiaryId}")
    @PreAuthorize("hasAuthority('beneficiary:read')")
    @Operation(summary = "Obtenir beneficiaire",
            description = "Sans beneficiary:read_nominative, les champs nominatifs sont masques (M8-V01).")
    public ResponseEntity<ApiResponse<BeneficiaryView>> getBeneficiary(@PathVariable UUID beneficiaryId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.getBeneficiary(principal, beneficiaryId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PatchMapping("/beneficiaries/{beneficiaryId}")
    @PreAuthorize("hasAuthority('beneficiary:update')")
    @Operation(summary = "Modifier beneficiaire")
    public ResponseEntity<ApiResponse<BeneficiaryView>> updateBeneficiary(@PathVariable UUID beneficiaryId, @RequestBody UpdateBeneficiaryRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateBeneficiary(principal, beneficiaryId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/beneficiaries/duplicate-check")
    @PreAuthorize("hasAuthority('beneficiary:duplicate_check')")
    @Operation(summary = "Verifier doublons beneficiaire")
    public ResponseEntity<ApiResponse<List<BeneficiaryView>>> duplicateCheck(@RequestBody DuplicateCheckRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.duplicateCheck(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/beneficiaries/{beneficiaryId}/history")
    @PreAuthorize("hasAuthority('beneficiary:read')")
    @Operation(summary = "Historique beneficiaire")
    public ResponseEntity<ApiResponse<List<InterventionView>>> beneficiaryHistory(@PathVariable UUID beneficiaryId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.beneficiaryHistory(principal, beneficiaryId)));
    }

    @PostMapping("/households")
    @PreAuthorize("hasAuthority('household:create')")
    @Operation(summary = "Creer menage")
    public ResponseEntity<ApiResponse<HouseholdView>> createHousehold(@Valid @RequestBody CreateHouseholdRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        HouseholdView created = service.createHousehold(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/households/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/households")
    @PreAuthorize("hasAuthority('household:read')")
    @Operation(summary = "Lister menages")
    public ResponseEntity<ApiResponse<PageResponse<HouseholdView>>> listHouseholds(@RequestParam(required=false) String q, @RequestParam(required=false) UUID projectId, @RequestParam(required=false) UUID zoneId, @RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT);
        Page<HouseholdView> result = service.listHouseholds(principal, q, projectId, zoneId, pageable);
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
    }

    @GetMapping("/households/{householdId}")
    @PreAuthorize("hasAuthority('household:read')")
    @Operation(summary = "Obtenir menage",
            description = "Sans household:read_nominative, le nom du chef de menage est masque (M8-V01).")
    public ResponseEntity<ApiResponse<HouseholdView>> getHousehold(@PathVariable UUID householdId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.getHousehold(principal, householdId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PatchMapping("/households/{householdId}")
    @PreAuthorize("hasAuthority('household:update')")
    @Operation(summary = "Modifier menage")
    public ResponseEntity<ApiResponse<HouseholdView>> updateHousehold(@PathVariable UUID householdId, @RequestBody CreateHouseholdRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateHousehold(principal, householdId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/households/{householdId}/members")
    @PreAuthorize("hasAuthority('household:member_manage')")
    @Operation(summary = "Ajouter membre menage")
    public ResponseEntity<ApiResponse<HouseholdMemberView>> addMember(@PathVariable UUID householdId, @Valid @RequestBody HouseholdMemberRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        HouseholdMemberView created = service.addMember(principal, householdId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/households/" + householdId + "/members/" + created.id())).body(responseFactory.ok(created));
    }

    @DeleteMapping("/households/{householdId}/members/{memberId}")
    @PreAuthorize("hasAuthority('household:member_manage')")
    @Operation(summary = "Clore membre menage")
    public ResponseEntity<Void> closeMember(@PathVariable UUID householdId, @PathVariable UUID memberId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.closeMember(principal, householdId, memberId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/households/{householdId}/history")
    @PreAuthorize("hasAuthority('household:read')")
    @Operation(summary = "Historique menage")
    public ResponseEntity<ApiResponse<List<HouseholdMemberView>>> householdHistory(@PathVariable UUID householdId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.householdHistory(principal, householdId)));
    }

    @PostMapping("/households/{householdId}/split")
    @PreAuthorize("hasAuthority('household:member_manage')")
    @Operation(summary = "Scinder un menage")
    public ResponseEntity<ApiResponse<SplitHouseholdResult>> splitHousehold(@PathVariable UUID householdId, @Valid @RequestBody SplitHouseholdRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        SplitHouseholdResult result = service.splitHousehold(principal, householdId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/households/" + result.targetHousehold().id())).body(responseFactory.ok(result));
    }

    @PostMapping("/households/{householdId}/transfer-member")
    @PreAuthorize("hasAuthority('household:member_manage')")
    @Operation(summary = "Transferer un membre vers un autre menage")
    public ResponseEntity<ApiResponse<HouseholdMemberView>> transferMember(@PathVariable UUID householdId, @Valid @RequestBody TransferMemberRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.transferMember(principal, householdId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/households/{householdId}/lineage")
    @PreAuthorize("hasAuthority('household:read')")
    @Operation(summary = "Consulter le lignage du menage")
    public ResponseEntity<ApiResponse<List<HouseholdLineageView>>> householdLineage(@PathVariable UUID householdId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.householdLineage(principal, householdId)));
    }

    @PostMapping("/beneficiaries/{beneficiaryId}/projects")
    @PreAuthorize("hasAuthority('beneficiary:update')")
    @Operation(summary = "Inscrire beneficiaire a projet")
    public ResponseEntity<Void> enrollProject(@PathVariable UUID beneficiaryId, @Valid @RequestBody BeneficiaryProjectRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.enrollBeneficiaryProject(principal, beneficiaryId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/interventions")
    @PreAuthorize("hasAuthority('intervention:create')")
    @Operation(summary = "Creer intervention")
    public ResponseEntity<ApiResponse<InterventionView>> createIntervention(@Valid @RequestBody CreateInterventionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        InterventionView created = service.createIntervention(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/interventions/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/interventions")
    @PreAuthorize("hasAuthority('intervention:read')")
    @Operation(summary = "Lister interventions")
    public ResponseEntity<ApiResponse<PageResponse<InterventionView>>> listInterventions(@RequestParam(required=false) UUID beneficiaryId, @RequestParam(required=false) UUID householdId, @RequestParam(required=false) UUID projectId, @RequestParam(required=false) String type, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT);
        Page<InterventionView> result = service.listInterventions(principal, beneficiaryId, householdId, projectId, type, from, to, pageable);
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
    }

    @GetMapping("/interventions/{interventionId}")
    @PreAuthorize("hasAuthority('intervention:read')")
    @Operation(summary = "Obtenir intervention")
    public ResponseEntity<ApiResponse<InterventionView>> getIntervention(@PathVariable UUID interventionId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.getIntervention(principal, interventionId)));
    }

    @PatchMapping("/interventions/{interventionId}")
    @PreAuthorize("hasAuthority('intervention:update')")
    @Operation(summary = "Modifier intervention")
    public ResponseEntity<ApiResponse<InterventionView>> updateIntervention(@PathVariable UUID interventionId, @RequestBody UpdateInterventionRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateIntervention(principal, interventionId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/interventions/{interventionId}/validate")
    @PreAuthorize("hasAuthority('intervention:validate')")
    @Operation(summary = "Valider intervention")
    public ResponseEntity<ApiResponse<InterventionView>> validateIntervention(@PathVariable UUID interventionId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.validateIntervention(principal, interventionId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/beneficiaries/statistics/unique")
    @PreAuthorize("hasAuthority('beneficiary:stats_unique')")
    @Operation(summary = "Statistiques beneficiaires uniques")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> uniqueStats(@RequestParam(required=false) UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) {
        long count = service.uniqueBeneficiaryCount(principal, projectId);
        return ResponseEntity.ok(responseFactory.ok(java.util.Map.of("projectId", projectId == null ? "" : projectId.toString(), "uniqueBeneficiaries", count)));
    }

    @GetMapping("/beneficiaries/duplicates")
    @PreAuthorize("hasAuthority('beneficiary:duplicate_check')")
    @Operation(summary = "Lister doublons")
    public ResponseEntity<ApiResponse<PageResponse<DuplicateCaseView>>> duplicates(@RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT);
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(service.listDuplicates(principal, pageable), sortString(pageable))));
    }

    @PostMapping("/beneficiaries/duplicates/{caseId}/resolve")
    @PreAuthorize("hasAuthority('beneficiary:duplicate_resolve')")
    @Operation(summary = "Resoudre doublon")
    public ResponseEntity<ApiResponse<DuplicateCaseView>> resolveDuplicate(@PathVariable UUID caseId, @Valid @RequestBody ResolveDuplicateRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.resolveDuplicate(principal, caseId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
}
