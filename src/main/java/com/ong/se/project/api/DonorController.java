// Controleur REST des bailleurs du module M1 Projets et programmes.
package com.ong.se.project.api;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.api.PageRequestFactory;
import com.ong.se.common.api.PageResponse;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.project.api.dto.ArchiveDonorRequest;
import com.ong.se.project.api.dto.DonorRequest;
import com.ong.se.project.api.dto.DonorView;
import com.ong.se.project.application.DonorService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/donors")
@Validated
@Tag(name = "Bailleurs", description = "Gestion des bailleurs financiers M1.")
public class DonorController {

	private static final SortWhitelist SORT_WHITELIST = SortWhitelist.of("code", "name", "type", "createdAt")
			.withDefault("name", org.springframework.data.domain.Sort.Direction.ASC);

	private final DonorService donorService;
	private final PageRequestFactory pageRequestFactory;
	private final ApiResponseFactory responseFactory;

	public DonorController(DonorService donorService, PageRequestFactory pageRequestFactory,
			ApiResponseFactory responseFactory) {
		this.donorService = donorService;
		this.pageRequestFactory = pageRequestFactory;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/types")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les types de bailleurs autorisés",
			description = "Valeurs acceptées par le champ type (code stable + libellé d'affichage). Alias acceptés en saisie : FONDATION, PRIVE, ONG/NGO, GOUVERNEMENT/ETAT, INDIVIDU, AUTRE.")
	public ResponseEntity<ApiResponse<List<com.ong.se.project.api.dto.TypeOptionView>>> types() {
		return ResponseEntity.ok(responseFactory.ok(List.of(
				new com.ong.se.project.api.dto.TypeOptionView("BILATERAL", "Bilatéral"),
				new com.ong.se.project.api.dto.TypeOptionView("MULTILATERAL", "Multilatéral"),
				new com.ong.se.project.api.dto.TypeOptionView("FOUNDATION", "Fondation"),
				new com.ong.se.project.api.dto.TypeOptionView("PRIVATE", "Privé"),
				new com.ong.se.project.api.dto.TypeOptionView("NGO", "ONG"),
				new com.ong.se.project.api.dto.TypeOptionView("GOVERNMENT", "Gouvernement"),
				new com.ong.se.project.api.dto.TypeOptionView("INDIVIDUAL", "Individu"),
				new com.ong.se.project.api.dto.TypeOptionView("OTHER", "Autre"))));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les bailleurs", description = "Recherche et filtres dans l'organisation de l'appelant.")
	public ResponseEntity<ApiResponse<PageResponse<DonorView>>> list(
			@RequestParam(required = false) String q,
			@RequestParam(required = false) String type,
			@RequestParam(required = false) Boolean active,
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT_WHITELIST);
		Page<DonorView> result = donorService.list(principal, q, type, active, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Créer un bailleur")
	public ResponseEntity<ApiResponse<DonorView>> create(@Valid @RequestBody DonorRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		DonorView created = donorService.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/donors/" + created.id())).body(responseFactory.ok(created));
	}

	@GetMapping("/{donorId}")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Obtenir un bailleur")
	public ResponseEntity<ApiResponse<DonorView>> get(@PathVariable UUID donorId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(donorService.get(principal, donorId)));
	}

	@PatchMapping("/{donorId}")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Modifier un bailleur")
	public ResponseEntity<ApiResponse<DonorView>> update(@PathVariable UUID donorId,
			@RequestBody DonorRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				donorService.update(principal, donorId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{donorId}/archive")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Archiver un bailleur", description = "Refusé si des projets non clôturés le référencent.")
	public ResponseEntity<ApiResponse<DonorView>> archive(@PathVariable UUID donorId,
			@RequestBody(required = false) ArchiveDonorRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				donorService.archive(principal, donorId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/{donorId}/restore")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Restaurer un bailleur archivé")
	public ResponseEntity<ApiResponse<DonorView>> restore(@PathVariable UUID donorId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				donorService.restore(principal, donorId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	private static String sortString(Pageable pageable) {
		return pageable.getSort().stream()
				.map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase(Locale.ROOT))
				.collect(Collectors.joining(","));
	}
}
