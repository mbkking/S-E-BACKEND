// Controleur REST M8 : beneficiaires, menages, inscriptions, interventions,
// doublons, fusion, historique, comptages et exports.
package com.ong.se.beneficiary.api;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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

import com.ong.se.beneficiary.api.dto.BeneficiaryHistoryView;
import com.ong.se.beneficiary.api.dto.BeneficiaryProjectRequest;
import com.ong.se.beneficiary.api.dto.BeneficiaryProjectView;
import com.ong.se.beneficiary.api.dto.BeneficiaryTimelineView;
import com.ong.se.beneficiary.api.dto.BeneficiaryView;
import com.ong.se.beneficiary.api.dto.CreateBeneficiaryRequest;
import com.ong.se.beneficiary.api.dto.CreateHouseholdRequest;
import com.ong.se.beneficiary.api.dto.CreateInterventionRequest;
import com.ong.se.beneficiary.api.dto.DuplicateCandidateView;
import com.ong.se.beneficiary.api.dto.DuplicateCaseView;
import com.ong.se.beneficiary.api.dto.DuplicateCheckRequest;
import com.ong.se.beneficiary.api.dto.DuplicateSignalRequest;
import com.ong.se.beneficiary.api.dto.HouseholdLineageView;
import com.ong.se.beneficiary.api.dto.HouseholdMemberRequest;
import com.ong.se.beneficiary.api.dto.HouseholdMemberView;
import com.ong.se.beneficiary.api.dto.HouseholdTimelineView;
import com.ong.se.beneficiary.api.dto.HouseholdView;
import com.ong.se.beneficiary.api.dto.InterventionView;
import com.ong.se.beneficiary.api.dto.MergeBeneficiaryRequest;
import com.ong.se.beneficiary.api.dto.RejectInterventionRequest;
import com.ong.se.beneficiary.api.dto.ResolveDuplicateRequest;
import com.ong.se.beneficiary.api.dto.SplitHouseholdRequest;
import com.ong.se.beneficiary.api.dto.SplitHouseholdResult;
import com.ong.se.beneficiary.api.dto.StatusUpdateRequest;
import com.ong.se.beneficiary.api.dto.TransferMemberRequest;
import com.ong.se.beneficiary.api.dto.UniqueBeneficiaryStatsView;
import com.ong.se.beneficiary.api.dto.UpdateBeneficiaryProjectRequest;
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

    private static final SortWhitelist BENEFICIARY_SORT = SortWhitelist.of(
            "createdAt", "updatedAt", "fullName", "status");
    private static final SortWhitelist HOUSEHOLD_SORT = SortWhitelist.of(
            "createdAt", "updatedAt", "householdCode", "status");
    private static final SortWhitelist INTERVENTION_SORT = SortWhitelist.of(
            "createdAt", "updatedAt", "occurredAt", "status", "type");
    private static final SortWhitelist DUPLICATE_SORT = SortWhitelist.of(
            "createdAt", "updatedAt", "score", "status");

    private final BeneficiaryService service;
    private final ApiResponseFactory responseFactory;
    private final PageRequestFactory pageRequestFactory;

    public BeneficiaryController(BeneficiaryService service, ApiResponseFactory responseFactory,
            PageRequestFactory pageRequestFactory) {
        this.service = service;
        this.responseFactory = responseFactory;
        this.pageRequestFactory = pageRequestFactory;
    }

    private String sortString(Pageable pageable) {
        return pageable.getSort().isSorted()
                ? pageable.getSort().toList().get(0).getProperty() + ","
                        + pageable.getSort().toList().get(0).getDirection().name().toLowerCase()
                : null;
    }

    // ------------------------------------------------------------------
    // Individus
    // ------------------------------------------------------------------

    @GetMapping("/beneficiaries")
    @PreAuthorize("hasAuthority('beneficiary:read')")
    @Operation(summary = "Lister les beneficiaires",
            description = "Sans beneficiary:read_nominative, les champs nominatifs sont masques (M8-V01).")
    public ResponseEntity<ApiResponse<PageResponse<BeneficiaryView>>> listBeneficiaries(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID zoneId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size,
                sort == null ? List.of() : List.of(sort), BENEFICIARY_SORT);
        Page<BeneficiaryView> result = service.listBeneficiaries(principal, q, projectId, type, status, zoneId,
                pageable);
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
    }

    @GetMapping("/beneficiaries/search")
    @PreAuthorize("hasAuthority('beneficiary:read')")
    @Operation(summary = "Rechercher un beneficiaire",
            description = "La recherche nominative requiert beneficiary:read_nominative.")
    public ResponseEntity<ApiResponse<List<BeneficiaryView>>> searchBeneficiaries(
            @RequestParam String q,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID zoneId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(
                service.searchBeneficiaries(principal, q, projectId, type, status, zoneId)));
    }

    @GetMapping("/beneficiaries/statistics/unique")
    @PreAuthorize("hasAuthority('beneficiary:stats_unique')")
    @Operation(summary = "Statistiques de beneficiaires uniques",
            description = "Comptage DISTINCT documente : pas de somme d interventions ou d activites.")
    public ResponseEntity<ApiResponse<UniqueBeneficiaryStatsView>> uniqueStats(
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) UUID zoneId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(
                service.uniqueBeneficiaryStats(principal, projectId, fromDate, toDate, zoneId)));
    }

    @GetMapping("/beneficiaries/export")
    @PreAuthorize("hasAuthority('beneficiary:export')")
    @Operation(summary = "Exporter les beneficiaires en CSV",
            description = "Export masque selon les droits, plafonne et audite.")
    public ResponseEntity<byte[]> exportBeneficiaries(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID zoneId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        String csv = service.exportBeneficiaries(principal, q, projectId, type, status, zoneId,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return csvResponse("beneficiaries.csv", csv);
    }

    @PostMapping("/beneficiaries")
    @PreAuthorize("hasAuthority('beneficiary:create')")
    @Operation(summary = "Creer un beneficiaire")
    public ResponseEntity<ApiResponse<BeneficiaryView>> createBeneficiary(
            @Valid @RequestBody CreateBeneficiaryRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        BeneficiaryView created = service.createBeneficiary(principal, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/beneficiaries/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/beneficiaries/{beneficiaryId}")
    @PreAuthorize("hasAuthority('beneficiary:read')")
    @Operation(summary = "Obtenir un beneficiaire",
            description = "Sans beneficiary:read_nominative, les champs nominatifs sont masques (M8-V01).")
    public ResponseEntity<ApiResponse<BeneficiaryView>> getBeneficiary(
            @PathVariable UUID beneficiaryId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.getBeneficiary(principal, beneficiaryId,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PatchMapping("/beneficiaries/{beneficiaryId}")
    @PreAuthorize("hasAuthority('beneficiary:update')")
    @Operation(summary = "Modifier un beneficiaire")
    public ResponseEntity<ApiResponse<BeneficiaryView>> updateBeneficiary(
            @PathVariable UUID beneficiaryId,
            @Valid @RequestBody UpdateBeneficiaryRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateBeneficiary(principal, beneficiaryId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PatchMapping("/beneficiaries/{beneficiaryId}/status")
    @PreAuthorize("hasAuthority('beneficiary:status:update')")
    @Operation(summary = "Modifier le statut d un beneficiaire")
    public ResponseEntity<ApiResponse<BeneficiaryView>> updateBeneficiaryStatus(
            @PathVariable UUID beneficiaryId,
            @Valid @RequestBody StatusUpdateRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateBeneficiaryStatus(principal, beneficiaryId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/beneficiaries/{beneficiaryId}/history")
    @PreAuthorize("hasAuthority('beneficiary:history:read')")
    @Operation(summary = "Consulter l historique d un beneficiaire")
    public ResponseEntity<ApiResponse<List<BeneficiaryHistoryView>>> beneficiaryHistory(
            @PathVariable UUID beneficiaryId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(
                service.beneficiaryTimeline(principal, beneficiaryId).events()));
    }

    @GetMapping("/beneficiaries/{beneficiaryId}/timeline")
    @PreAuthorize("hasAuthority('beneficiary:history:read')")
    @Operation(summary = "Consulter la chronologie d un beneficiaire")
    public ResponseEntity<ApiResponse<BeneficiaryTimelineView>> beneficiaryTimeline(
            @PathVariable UUID beneficiaryId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.beneficiaryTimeline(principal, beneficiaryId)));
    }

    @GetMapping("/beneficiaries/{beneficiaryId}/projects")
    @PreAuthorize("hasAuthority('beneficiary_project:read')")
    @Operation(summary = "Lister les inscriptions projet d un beneficiaire")
    public ResponseEntity<ApiResponse<List<BeneficiaryProjectView>>> listBeneficiaryProjects(
            @PathVariable UUID beneficiaryId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(
                service.listBeneficiaryProjects(principal, beneficiaryId)));
    }

    @PostMapping("/beneficiaries/{beneficiaryId}/projects")
    @PreAuthorize("hasAuthority('beneficiary_project:update')")
    @Operation(summary = "Inscrire un beneficiaire a un projet")
    public ResponseEntity<ApiResponse<BeneficiaryProjectView>> enrollProject(
            @PathVariable UUID beneficiaryId,
            @Valid @RequestBody BeneficiaryProjectRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        BeneficiaryProjectView created = service.enrollBeneficiaryProject(principal, beneficiaryId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/beneficiaries/" + beneficiaryId
                + "/projects/" + created.id())).body(responseFactory.ok(created));
    }

    @PatchMapping("/beneficiaries/{beneficiaryId}/projects/{enrollmentId}")
    @PreAuthorize("hasAuthority('beneficiary_project:update')")
    @Operation(summary = "Modifier une inscription projet")
    public ResponseEntity<ApiResponse<BeneficiaryProjectView>> updateEnrollment(
            @PathVariable UUID beneficiaryId, @PathVariable UUID enrollmentId,
            @Valid @RequestBody UpdateBeneficiaryProjectRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateEnrollment(principal, beneficiaryId,
                enrollmentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @DeleteMapping("/beneficiaries/{beneficiaryId}/projects/{enrollmentId}")
    @PreAuthorize("hasAuthority('beneficiary_project:update')")
    @Operation(summary = "Clore une inscription projet")
    public ResponseEntity<Void> exitEnrollment(
            @PathVariable UUID beneficiaryId, @PathVariable UUID enrollmentId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.exitEnrollment(principal, beneficiaryId, enrollmentId,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/beneficiaries/{beneficiaryId}/merge")
    @PreAuthorize("hasAuthority('beneficiary:merge')")
    @Operation(summary = "Fusionner un beneficiaire source dans un survivant",
            description = "Fusion non destructive : la source devient MERGED et l historique est conserve.")
    public ResponseEntity<ApiResponse<BeneficiaryView>> mergeBeneficiary(
            @PathVariable UUID beneficiaryId,
            @Valid @RequestBody MergeBeneficiaryRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.mergeBeneficiaries(principal, beneficiaryId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    // ------------------------------------------------------------------
    // Doublons
    // ------------------------------------------------------------------

    @PostMapping({"/beneficiaries/duplicate-check", "/beneficiaries/duplicates/check"})
    @PreAuthorize("hasAuthority('beneficiary:duplicate_check')")
    @Operation(summary = "Verifier les doublons d un beneficiaire")
    public ResponseEntity<ApiResponse<List<DuplicateCandidateView>>> duplicateCheck(
            @Valid @RequestBody DuplicateCheckRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.duplicateCheck(principal, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/beneficiaries/duplicates/signal")
    @PreAuthorize("hasAuthority('beneficiary:duplicate_check')")
    @Operation(summary = "Signaler manuellement un doublon entre deux beneficiaires")
    public ResponseEntity<ApiResponse<DuplicateCaseView>> signalDuplicate(
            @Valid @RequestBody DuplicateSignalRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        DuplicateCaseView created = service.signalDuplicate(principal, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/beneficiaries/duplicates/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/beneficiaries/duplicates")
    @PreAuthorize("hasAuthority('beneficiary:duplicate_check')")
    @Operation(summary = "Lister les cas de doublons")
    public ResponseEntity<ApiResponse<PageResponse<DuplicateCaseView>>> duplicates(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size,
                sort == null ? List.of() : List.of(sort), DUPLICATE_SORT);
        return ResponseEntity.ok(responseFactory.ok(
                PageResponse.of(service.listDuplicates(principal, status, pageable), sortString(pageable))));
    }

    @GetMapping("/beneficiaries/duplicates/{caseId}")
    @PreAuthorize("hasAuthority('beneficiary:duplicate_check')")
    @Operation(summary = "Obtenir un cas de doublon")
    public ResponseEntity<ApiResponse<DuplicateCaseView>> getDuplicateCase(
            @PathVariable UUID caseId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.getDuplicateCase(principal, caseId)));
    }

    @PostMapping("/beneficiaries/duplicates/{caseId}/resolve")
    @PreAuthorize("hasAuthority('beneficiary:duplicate_resolve')")
    @Operation(summary = "Resoudre un cas de doublon",
            description = "La fusion eventuelle requiert beneficiary:merge et conserve la source en MERGED.")
    public ResponseEntity<ApiResponse<DuplicateCaseView>> resolveDuplicate(
            @PathVariable UUID caseId,
            @Valid @RequestBody ResolveDuplicateRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.resolveDuplicate(principal, caseId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    // ------------------------------------------------------------------
    // Menages
    // ------------------------------------------------------------------

    @GetMapping("/households")
    @PreAuthorize("hasAuthority('household:read')")
    @Operation(summary = "Lister les menages",
            description = "Sans household:read_nominative, le nom du chef est masque (M8-V01).")
    public ResponseEntity<ApiResponse<PageResponse<HouseholdView>>> listHouseholds(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID zoneId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size,
                sort == null ? List.of() : List.of(sort), HOUSEHOLD_SORT);
        Page<HouseholdView> result = service.listHouseholds(principal, q, projectId, status, zoneId, pageable);
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
    }

    @GetMapping("/households/export")
    @PreAuthorize("hasAuthority('household:export')")
    @Operation(summary = "Exporter les menages en CSV",
            description = "Export masque selon les droits, plafonne et audite.")
    public ResponseEntity<byte[]> exportHouseholds(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID zoneId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest http) {
        String csv = service.exportHouseholds(principal, q, projectId, status, zoneId,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return csvResponse("households.csv", csv);
    }

    @PostMapping("/households")
    @PreAuthorize("hasAuthority('household:create')")
    @Operation(summary = "Creer un menage")
    public ResponseEntity<ApiResponse<HouseholdView>> createHousehold(
            @Valid @RequestBody CreateHouseholdRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        HouseholdView created = service.createHousehold(principal, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/households/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/households/{householdId}")
    @PreAuthorize("hasAuthority('household:read')")
    @Operation(summary = "Obtenir un menage",
            description = "Sans household:read_nominative, le nom du chef est masque (M8-V01).")
    public ResponseEntity<ApiResponse<HouseholdView>> getHousehold(
            @PathVariable UUID householdId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.getHousehold(principal, householdId,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PatchMapping("/households/{householdId}")
    @PreAuthorize("hasAuthority('household:update')")
    @Operation(summary = "Modifier un menage")
    public ResponseEntity<ApiResponse<HouseholdView>> updateHousehold(
            @PathVariable UUID householdId,
            @Valid @RequestBody CreateHouseholdRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateHousehold(principal, householdId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PatchMapping("/households/{householdId}/status")
    @PreAuthorize("hasAuthority('household:status:update')")
    @Operation(summary = "Modifier le statut d un menage")
    public ResponseEntity<ApiResponse<HouseholdView>> updateHouseholdStatus(
            @PathVariable UUID householdId,
            @Valid @RequestBody StatusUpdateRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateHouseholdStatus(principal, householdId,
                request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/households/{householdId}/members")
    @PreAuthorize("hasAuthority('household:read')")
    @Operation(summary = "Lister les membres d un menage")
    public ResponseEntity<ApiResponse<List<HouseholdMemberView>>> householdMembers(
            @PathVariable UUID householdId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.householdMembers(principal, householdId)));
    }

    @PostMapping("/households/{householdId}/members")
    @PreAuthorize("hasAuthority('household:member_manage')")
    @Operation(summary = "Ajouter un membre au menage")
    public ResponseEntity<ApiResponse<HouseholdMemberView>> addMember(
            @PathVariable UUID householdId,
            @Valid @RequestBody HouseholdMemberRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        HouseholdMemberView created = service.addMember(principal, householdId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/households/" + householdId
                + "/members/" + created.id())).body(responseFactory.ok(created));
    }

    @DeleteMapping("/households/{householdId}/members/{memberId}")
    @PreAuthorize("hasAuthority('household:member_manage')")
    @Operation(summary = "Clore un membre du menage")
    public ResponseEntity<Void> closeMember(
            @PathVariable UUID householdId, @PathVariable UUID memberId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.closeMember(principal, householdId, memberId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/households/{householdId}/history")
    @PreAuthorize("hasAuthority('household:history:read')")
    @Operation(summary = "Consulter l historique d un menage")
    public ResponseEntity<ApiResponse<List<BeneficiaryHistoryView>>> householdHistory(
            @PathVariable UUID householdId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(
                service.householdTimeline(principal, householdId).events()));
    }

    @GetMapping("/households/{householdId}/timeline")
    @PreAuthorize("hasAuthority('household:history:read')")
    @Operation(summary = "Consulter la chronologie d un menage")
    public ResponseEntity<ApiResponse<HouseholdTimelineView>> householdTimeline(
            @PathVariable UUID householdId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.householdTimeline(principal, householdId)));
    }

    @PostMapping("/households/{householdId}/split")
    @PreAuthorize("hasAuthority('household:member_manage')")
    @Operation(summary = "Scinder un menage")
    public ResponseEntity<ApiResponse<SplitHouseholdResult>> splitHousehold(
            @PathVariable UUID householdId,
            @Valid @RequestBody SplitHouseholdRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        SplitHouseholdResult result = service.splitHousehold(principal, householdId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/households/" + result.targetHousehold().id()))
                .body(responseFactory.ok(result));
    }

    @PostMapping("/households/{householdId}/transfer-member")
    @PreAuthorize("hasAuthority('household:member_manage')")
    @Operation(summary = "Transferer un membre vers un autre menage")
    public ResponseEntity<ApiResponse<HouseholdMemberView>> transferMember(
            @PathVariable UUID householdId,
            @Valid @RequestBody TransferMemberRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.transferMember(principal, householdId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/households/{householdId}/lineage")
    @PreAuthorize("hasAuthority('household:read')")
    @Operation(summary = "Consulter le lignage du menage")
    public ResponseEntity<ApiResponse<List<HouseholdLineageView>>> householdLineage(
            @PathVariable UUID householdId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.householdLineage(principal, householdId)));
    }

    // ------------------------------------------------------------------
    // Interventions
    // ------------------------------------------------------------------

    @GetMapping("/interventions")
    @PreAuthorize("hasAuthority('intervention:read')")
    @Operation(summary = "Lister les interventions")
    public ResponseEntity<ApiResponse<PageResponse<InterventionView>>> listInterventions(
            @RequestParam(required = false) UUID beneficiaryId,
            @RequestParam(required = false) UUID householdId,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size,
                sort == null ? List.of() : List.of(sort), INTERVENTION_SORT);
        Page<InterventionView> result = service.listInterventions(principal, beneficiaryId, householdId,
                projectId, type, status, from, to, pageable);
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
    }

    @PostMapping("/interventions")
    @PreAuthorize("hasAuthority('intervention:create')")
    @Operation(summary = "Creer une intervention")
    public ResponseEntity<ApiResponse<InterventionView>> createIntervention(
            @Valid @RequestBody CreateInterventionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        InterventionView created = service.createIntervention(principal, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/interventions/" + created.id()))
                .body(responseFactory.ok(created));
    }

    @GetMapping("/interventions/{interventionId}")
    @PreAuthorize("hasAuthority('intervention:read')")
    @Operation(summary = "Obtenir une intervention")
    public ResponseEntity<ApiResponse<InterventionView>> getIntervention(
            @PathVariable UUID interventionId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.getIntervention(principal, interventionId)));
    }

    @PatchMapping("/interventions/{interventionId}")
    @PreAuthorize("hasAuthority('intervention:update')")
    @Operation(summary = "Modifier une intervention brouillon ou rejetee")
    public ResponseEntity<ApiResponse<InterventionView>> updateIntervention(
            @PathVariable UUID interventionId,
            @Valid @RequestBody UpdateInterventionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateIntervention(principal, interventionId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/interventions/{interventionId}/submit")
    @PreAuthorize("hasAuthority('intervention:submit')")
    @Operation(summary = "Soumettre une intervention pour validation")
    public ResponseEntity<ApiResponse<InterventionView>> submitIntervention(
            @PathVariable UUID interventionId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.submitIntervention(principal, interventionId,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/interventions/{interventionId}/validate")
    @PreAuthorize("hasAuthority('intervention:validate')")
    @Operation(summary = "Valider une intervention soumise")
    public ResponseEntity<ApiResponse<InterventionView>> validateIntervention(
            @PathVariable UUID interventionId,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.validateIntervention(principal, interventionId,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/interventions/{interventionId}/reject")
    @PreAuthorize("hasAuthority('intervention:reject')")
    @Operation(summary = "Rejeter une intervention soumise pour correction")
    public ResponseEntity<ApiResponse<InterventionView>> rejectIntervention(
            @PathVariable UUID interventionId,
            @Valid @RequestBody RejectInterventionRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.rejectIntervention(principal, interventionId, request,
                ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/interventions/{interventionId}/history")
    @PreAuthorize("hasAuthority('intervention:read')")
    @Operation(summary = "Consulter l historique d une intervention")
    public ResponseEntity<ApiResponse<List<BeneficiaryHistoryView>>> interventionHistory(
            @PathVariable UUID interventionId,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(
                service.interventionHistory(principal, interventionId)));
    }

    private static ResponseEntity<byte[]> csvResponse(String filename, String csv) {
        byte[] payload = ("\ufeff" + csv).getBytes(StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        return ResponseEntity.ok().headers(headers).body(payload);
    }
}
