// Controleur REST des partenaires et des liens projet-partenaire (M1).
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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
import com.ong.se.project.api.dto.ArchivePartnerRequest;
import com.ong.se.project.api.dto.PartnerRequest;
import com.ong.se.project.api.dto.PartnerView;
import com.ong.se.project.api.dto.ProjectPartnerRequest;
import com.ong.se.project.api.dto.ProjectPartnerView;
import com.ong.se.project.api.dto.ReplaceProjectPartnersRequest;
import com.ong.se.project.application.PartnerService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Partenaires")
public class PartnerController {

	private static final SortWhitelist SORT_WHITELIST = SortWhitelist.of("code", "name", "type", "createdAt")
			.withDefault("name", org.springframework.data.domain.Sort.Direction.ASC);

	private final PartnerService service;
	private final PageRequestFactory pageRequestFactory;
	private final ApiResponseFactory responseFactory;

	public PartnerController(PartnerService service, PageRequestFactory pageRequestFactory,
			ApiResponseFactory responseFactory) {
		this.service = service;
		this.pageRequestFactory = pageRequestFactory;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/partners/types")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les types de partenaires autorisés",
			description = "Valeurs acceptées par le champ type (code stable + libellé). Alias acceptés : MISE_EN_OEUVRE/OPERATIONNEL/ONG/NGO -> IMPLEMENTATION, INSTITUTIONNEL -> INSTITUTIONAL, AUTRE/PARTIE_PRENANTE -> OTHER.")
	public ResponseEntity<ApiResponse<List<com.ong.se.project.api.dto.TypeOptionView>>> types() {
		return ResponseEntity.ok(responseFactory.ok(List.of(
				new com.ong.se.project.api.dto.TypeOptionView("IMPLEMENTATION", "Mise en œuvre / ONG"),
				new com.ong.se.project.api.dto.TypeOptionView("INSTITUTIONAL", "Institutionnel"),
				new com.ong.se.project.api.dto.TypeOptionView("OTHER", "Autre"))));
	}

	@GetMapping("/partners")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les partenaires", description = "Recherche et filtres dans l'organisation de l'appelant.")
	public ResponseEntity<ApiResponse<PageResponse<PartnerView>>> list(
			@RequestParam(required = false) String q,
			@RequestParam(required = false) String type,
			@RequestParam(required = false) Boolean active,
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT_WHITELIST);
		Page<PartnerView> result = service.list(principal, q, type, active, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@PostMapping("/partners")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Créer un partenaire")
	public ResponseEntity<ApiResponse<PartnerView>> create(@Valid @RequestBody PartnerRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		PartnerView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/partners/" + created.id())).body(responseFactory.ok(created));
	}

	@GetMapping("/partners/{partnerId}")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Obtenir un partenaire")
	public ResponseEntity<ApiResponse<PartnerView>> get(@PathVariable UUID partnerId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.get(principal, partnerId)));
	}

	@PatchMapping("/partners/{partnerId}")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Modifier un partenaire")
	public ResponseEntity<ApiResponse<PartnerView>> update(@PathVariable UUID partnerId,
			@RequestBody PartnerRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				service.update(principal, partnerId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/partners/{partnerId}/archive")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Archiver un partenaire", description = "Refusé si des projets non clôturés y sont liés.")
	public ResponseEntity<ApiResponse<PartnerView>> archive(@PathVariable UUID partnerId,
			@RequestBody(required = false) ArchivePartnerRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				service.archive(principal, partnerId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/partners/{partnerId}/restore")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Restaurer un partenaire archivé")
	public ResponseEntity<ApiResponse<PartnerView>> restore(@PathVariable UUID partnerId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				service.restore(principal, partnerId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/projects/{projectId}/partners")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les partenaires du projet")
	public ResponseEntity<ApiResponse<List<ProjectPartnerView>>> listProjectPartners(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listProjectPartners(principal, projectId)));
	}

	@PutMapping("/projects/{projectId}/partners")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Remplacer les partenaires du projet")
	public ResponseEntity<ApiResponse<List<ProjectPartnerView>>> replaceProjectPartners(@PathVariable UUID projectId,
			@RequestBody ReplaceProjectPartnersRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.replaceProjectPartners(principal, projectId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@PostMapping("/projects/{projectId}/partners")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Ajouter un partenaire au projet")
	public ResponseEntity<ApiResponse<ProjectPartnerView>> addProjectPartner(@PathVariable UUID projectId,
			@Valid @RequestBody ProjectPartnerRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.addProjectPartner(principal, projectId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@DeleteMapping("/projects/{projectId}/partners/{partnerId}")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Clore l'association partenaire/projet")
	public ResponseEntity<Void> removeProjectPartner(@PathVariable UUID projectId, @PathVariable UUID partnerId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		service.removeProjectPartner(principal, projectId, partnerId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.noContent().build();
	}

	private static String sortString(Pageable pageable) {
		return pageable.getSort().stream()
				.map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase(Locale.ROOT))
				.collect(Collectors.joining(","));
	}
}
