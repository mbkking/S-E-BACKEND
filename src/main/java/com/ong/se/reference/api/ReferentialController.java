// Controleur REST des referentiels geographiques : consultation en lecture seule regions, departements, communes, villages.
package com.ong.se.reference.api;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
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
import com.ong.se.common.api.PageResponse;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.api.PageRequestFactory;
import com.ong.se.reference.api.dto.CommuneRequest;
import com.ong.se.reference.api.dto.CommuneView;
import com.ong.se.reference.api.dto.CountryRequest;
import com.ong.se.reference.api.dto.CountryView;
import com.ong.se.reference.api.dto.DepartmentRequest;
import com.ong.se.reference.api.dto.DepartmentView;
import com.ong.se.reference.api.dto.RegionRequest;
import com.ong.se.reference.api.dto.RegionView;
import com.ong.se.reference.api.dto.VillageRequest;
import com.ong.se.reference.api.dto.VillageView;
import com.ong.se.reference.application.ReferentialCommandService;
import com.ong.se.reference.application.ReferentialQueryService;
import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/referentials")
@Validated
@Tag(name = "Référentiels", description = "Consultation en lecture seule des référentiels géographiques (régions, départements, communes, villages).")
public class ReferentialController {

	private final ReferentialQueryService service;
	private final ReferentialCommandService commandService;

	private final PageRequestFactory pageRequestFactory;

	private final ApiResponseFactory responseFactory;

	public ReferentialController(ReferentialQueryService service, ReferentialCommandService commandService, PageRequestFactory pageRequestFactory,
			ApiResponseFactory responseFactory) {
		this.service = service;
		this.commandService = commandService;
		this.pageRequestFactory = pageRequestFactory;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/countries")
	@PreAuthorize("hasAuthority('reference:read')")
	@Operation(summary = "Lister les pays", description = "Page des pays. Filtre optionnel `active`. Tri `code,name` (défaut `name,asc`). Droit requis : `reference:read`.")
	public ResponseEntity<ApiResponse<PageResponse<CountryView>>> listCountries(
			@Parameter(description = "Filtre actif/inactif") @RequestParam(value = "active", required = false) Boolean active,
			@RequestParam(value = "page", required = false) Integer page,
			@RequestParam(value = "size", required = false) Integer size,
			@RequestParam(value = "sort", required = false) String sort) {
		Pageable pageable = pageable(page, size, sort);
		Page<CountryView> result = service.listCountries(active, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@PostMapping("/countries")
	@PreAuthorize("hasAuthority('reference:manage')")
	@Operation(summary = "Créer un pays", description = "Crée un pays. Droit requis : `reference:manage`.")
	public ResponseEntity<ApiResponse<CountryView>> createCountry(@Valid @RequestBody CountryRequest request) {
		return ResponseEntity.ok(responseFactory.ok(commandService.createCountry(request)));
	}

	@PatchMapping("/countries/{countryId}")
	@PreAuthorize("hasAuthority('reference:manage')")
	@Operation(summary = "Modifier un pays", description = "Renomme, active ou désactive un pays. Droit requis : `reference:manage`.")
	public ResponseEntity<ApiResponse<CountryView>> updateCountry(@PathVariable UUID countryId, @RequestBody CountryRequest request) {
		return ResponseEntity.ok(responseFactory.ok(commandService.updateCountry(countryId, request)));
	}

	@GetMapping("/regions")
	@PreAuthorize("hasAuthority('reference:read')")
	@Operation(summary = "Lister les régions", description = "Page des régions. Filtres optionnels `countryId`, `active`. Tri liste blanche `code,name` (défaut `name,asc`). Droit requis : `reference:read`.")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Page des régions"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Paramètre invalide (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit reference:read absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<PageResponse<RegionView>>> listRegions(
			@Parameter(description = "Filtre par pays") @RequestParam(value = "countryId", required = false) UUID countryId,
			@Parameter(description = "Filtre actif/inactif") @RequestParam(value = "active", required = false) Boolean active,
			@RequestParam(value = "page", required = false) Integer page,
			@RequestParam(value = "size", required = false) Integer size,
			@RequestParam(value = "sort", required = false) String sort) {
		Pageable pageable = pageable(page, size, sort);
		Page<RegionView> result = service.listRegions(countryId, active, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@GetMapping("/regions/{regionId}")
	@PreAuthorize("hasAuthority('reference:read')")
	@Operation(summary = "Consulter une région", description = "Détail d'une région. Inconnu → 404. Droit requis : `reference:read`.")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Région trouvée"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit reference:read absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Région inconnue (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<RegionView>> getRegion(@PathVariable UUID regionId) {
		return ResponseEntity.ok(responseFactory.ok(service.getRegion(regionId)));
	}

	@GetMapping("/departments")
	@PreAuthorize("hasAuthority('reference:read')")
	@Operation(summary = "Lister les départements", description = "Page des départements. Filtres optionnels `regionId`, `active`. Tri `code,name` (défaut `name,asc`). Droit requis : `reference:read`.")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Page des départements"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Paramètre invalide (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit reference:read absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<PageResponse<DepartmentView>>> listDepartments(
			@Parameter(description = "Filtre par région") @RequestParam(value = "regionId", required = false) UUID regionId,
			@Parameter(description = "Filtre actif/inactif") @RequestParam(value = "active", required = false) Boolean active,
			@RequestParam(value = "page", required = false) Integer page,
			@RequestParam(value = "size", required = false) Integer size,
			@RequestParam(value = "sort", required = false) String sort) {
		Pageable pageable = pageable(page, size, sort);
		Page<DepartmentView> result = service.listDepartments(regionId, active, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@GetMapping("/departments/{departmentId}")
	@PreAuthorize("hasAuthority('reference:read')")
	@Operation(summary = "Consulter un département", description = "Détail d'un département. Inconnu → 404. Droit requis : `reference:read`.")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Département trouvé"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit reference:read absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Département inconnu (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<DepartmentView>> getDepartment(@PathVariable UUID departmentId) {
		return ResponseEntity.ok(responseFactory.ok(service.getDepartment(departmentId)));
	}

	@GetMapping("/communes")
	@PreAuthorize("hasAuthority('reference:read')")
	@Operation(summary = "Lister les communes", description = "Page des communes. Filtres optionnels `departmentId`, `active`. Tri `code,name` (défaut `name,asc`). Droit requis : `reference:read`.")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Page des communes"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Paramètre invalide (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit reference:read absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<PageResponse<CommuneView>>> listCommunes(
			@Parameter(description = "Filtre par département") @RequestParam(value = "departmentId", required = false) UUID departmentId,
			@Parameter(description = "Filtre actif/inactif") @RequestParam(value = "active", required = false) Boolean active,
			@RequestParam(value = "page", required = false) Integer page,
			@RequestParam(value = "size", required = false) Integer size,
			@RequestParam(value = "sort", required = false) String sort) {
		Pageable pageable = pageable(page, size, sort);
		Page<CommuneView> result = service.listCommunes(departmentId, active, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@GetMapping("/communes/{communeId}")
	@PreAuthorize("hasAuthority('reference:read')")
	@Operation(summary = "Consulter une commune", description = "Détail d'une commune. Inconnu → 404. Droit requis : `reference:read`.")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Commune trouvée"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit reference:read absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Commune inconnue (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<CommuneView>> getCommune(@PathVariable UUID communeId) {
		return ResponseEntity.ok(responseFactory.ok(service.getCommune(communeId)));
	}

	@GetMapping("/villages")
	@PreAuthorize("hasAuthority('reference:read')")
	@Operation(summary = "Lister les villages", description = "Page des villages. Filtres optionnels `communeId`, `active`. Tri `code,name` (défaut `name,asc`). Droit requis : `reference:read`.")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Page des villages"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Paramètre invalide (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit reference:read absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<PageResponse<VillageView>>> listVillages(
			@Parameter(description = "Filtre par commune") @RequestParam(value = "communeId", required = false) UUID communeId,
			@Parameter(description = "Filtre actif/inactif") @RequestParam(value = "active", required = false) Boolean active,
			@RequestParam(value = "page", required = false) Integer page,
			@RequestParam(value = "size", required = false) Integer size,
			@RequestParam(value = "sort", required = false) String sort) {
		Pageable pageable = pageable(page, size, sort);
		Page<VillageView> result = service.listVillages(communeId, active, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@GetMapping("/villages/{villageId}")
	@PreAuthorize("hasAuthority('reference:read')")
	@Operation(summary = "Consulter un village", description = "Détail d'un village. Inconnu → 404. Droit requis : `reference:read`.")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Village trouvé"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifié (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit reference:read absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Village inconnu (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<VillageView>> getVillage(@PathVariable UUID villageId) {
		return ResponseEntity.ok(responseFactory.ok(service.getVillage(villageId)));
	}

	@PostMapping("/regions")
	@PreAuthorize("hasAuthority('reference:manage')")
	@Operation(summary = "Creer region", description = "Cree une region geographique. Droit: reference:manage (ADMIN).")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Region creee"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse") })
	public ResponseEntity<ApiResponse<RegionView>> createRegion(@Valid @RequestBody RegionRequest request) {
		return ResponseEntity.ok(responseFactory.ok(commandService.createRegion(request)));
	}

	@PatchMapping("/regions/{regionId}")
	@PreAuthorize("hasAuthority('reference:manage')")
	@Operation(summary = "Modifier region", description = "Modifie une region geographique. Droit: reference:manage (ADMIN).")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Region modifiee"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve") })
	public ResponseEntity<ApiResponse<RegionView>> updateRegion(@PathVariable UUID regionId, @RequestBody RegionRequest request) {
		return ResponseEntity.ok(responseFactory.ok(commandService.updateRegion(regionId, request)));
	}

	@PostMapping("/departments")
	@PreAuthorize("hasAuthority('reference:manage')")
	@Operation(summary = "Creer departement", description = "Cree un departement. Droit: reference:manage (ADMIN).")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Departement cree"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Region non trouvee") })
	public ResponseEntity<ApiResponse<DepartmentView>> createDepartment(@Valid @RequestBody DepartmentRequest request) {
		return ResponseEntity.ok(responseFactory.ok(commandService.createDepartment(request)));
	}

	@PatchMapping("/departments/{departmentId}")
	@PreAuthorize("hasAuthority('reference:manage')")
	@Operation(summary = "Modifier departement", description = "Modifie un departement. Droit: reference:manage (ADMIN).")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Departement modifie"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve") })
	public ResponseEntity<ApiResponse<DepartmentView>> updateDepartment(@PathVariable UUID departmentId, @RequestBody DepartmentRequest request) {
		return ResponseEntity.ok(responseFactory.ok(commandService.updateDepartment(departmentId, request)));
	}

	@PostMapping("/communes")
	@PreAuthorize("hasAuthority('reference:manage')")
	@Operation(summary = "Creer commune", description = "Cree une commune. Droit: reference:manage (ADMIN).")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Commune creee"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Departement non trouve") })
	public ResponseEntity<ApiResponse<CommuneView>> createCommune(@Valid @RequestBody CommuneRequest request) {
		return ResponseEntity.ok(responseFactory.ok(commandService.createCommune(request)));
	}

	@PatchMapping("/communes/{communeId}")
	@PreAuthorize("hasAuthority('reference:manage')")
	@Operation(summary = "Modifier commune", description = "Modifie une commune. Droit: reference:manage (ADMIN).")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Commune modifiee"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve") })
	public ResponseEntity<ApiResponse<CommuneView>> updateCommune(@PathVariable UUID communeId, @RequestBody CommuneRequest request) {
		return ResponseEntity.ok(responseFactory.ok(commandService.updateCommune(communeId, request)));
	}

	@PostMapping("/villages")
	@PreAuthorize("hasAuthority('reference:manage')")
	@Operation(summary = "Creer village", description = "Cree un village. Droit: reference:manage (ADMIN).")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Village cree"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Commune non trouvee") })
	public ResponseEntity<ApiResponse<VillageView>> createVillage(@Valid @RequestBody VillageRequest request) {
		return ResponseEntity.ok(responseFactory.ok(commandService.createVillage(request)));
	}

	@PatchMapping("/villages/{villageId}")
	@PreAuthorize("hasAuthority('reference:manage')")
	@Operation(summary = "Modifier village", description = "Modifie un village. Droit: reference:manage (ADMIN).")
	@ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Village modifie"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve") })
	public ResponseEntity<ApiResponse<VillageView>> updateVillage(@PathVariable UUID villageId, @RequestBody VillageRequest request) {
		return ResponseEntity.ok(responseFactory.ok(commandService.updateVillage(villageId, request)));
	}

	private Pageable pageable(Integer page, Integer size, String sort) {
		return pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
				ReferentialQueryService.GEO_SORT_WHITELIST);
	}

	private static String sortString(Pageable pageable) {
		return pageable.getSort().stream()
				.map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase(Locale.ROOT))
				.collect(Collectors.joining(","));
	}
}
