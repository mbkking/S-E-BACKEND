// Controleur REST du referentiel des secteurs d'intervention (B26).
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
import com.ong.se.project.api.dto.SectorRequest;
import com.ong.se.project.api.dto.SectorView;
import com.ong.se.project.application.SectorService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/sectors")
@Validated
@Tag(name = "Secteurs", description = "Referentiel des secteurs d'intervention M1 (B26).")
public class SectorController {

	private static final SortWhitelist SORT_WHITELIST = SortWhitelist.of("code", "name", "createdAt")
			.withDefault("name", org.springframework.data.domain.Sort.Direction.ASC);

	private final SectorService sectorService;
	private final PageRequestFactory pageRequestFactory;
	private final ApiResponseFactory responseFactory;

	public SectorController(SectorService sectorService, PageRequestFactory pageRequestFactory,
			ApiResponseFactory responseFactory) {
		this.sectorService = sectorService;
		this.pageRequestFactory = pageRequestFactory;
		this.responseFactory = responseFactory;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Lister les secteurs",
			description = "Referentiel de l'organisation de l'appelant. Droit requis : `project:read`.")
	public ResponseEntity<ApiResponse<PageResponse<SectorView>>> list(
			@RequestParam(required = false) String q,
			@RequestParam(required = false) Boolean active,
			@RequestParam(required = false) Integer page,
			@RequestParam(required = false) Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort),
				SORT_WHITELIST);
		Page<SectorView> result = sectorService.list(principal, q, active, pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Creer un secteur", description = "Droit requis : `project:update`.")
	public ResponseEntity<ApiResponse<SectorView>> create(@Valid @RequestBody SectorRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		SectorView created = sectorService.create(principal, request, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/sectors/" + created.id())).body(responseFactory.ok(created));
	}

	@GetMapping("/{sectorId}")
	@PreAuthorize("hasAuthority('project:read')")
	@Operation(summary = "Obtenir un secteur")
	public ResponseEntity<ApiResponse<SectorView>> get(@PathVariable UUID sectorId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(sectorService.get(principal, sectorId)));
	}

	@PatchMapping("/{sectorId}")
	@PreAuthorize("hasAuthority('project:update')")
	@Operation(summary = "Modifier un secteur", description = "Droit requis : `project:update`.")
	public ResponseEntity<ApiResponse<SectorView>> update(@PathVariable UUID sectorId,
			@Valid @RequestBody SectorRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(sectorService.update(principal, sectorId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	private static String sortString(Pageable pageable) {
		return pageable.getSort().stream()
				.map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase(Locale.ROOT))
				.collect(Collectors.joining(","));
	}
}
