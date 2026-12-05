// Controleur REST du journal d'audit : consultation paginee et detail des evenements.
package com.ong.se.identity.api;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.audit.AuditService;
import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.api.PageRequestFactory;
import com.ong.se.common.api.PageResponse;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.identity.api.dto.AuditEventFilter;
import com.ong.se.identity.api.dto.AuditEventView;
import com.ong.se.identity.infrastructure.persistence.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/audit")
@Validated
@Tag(name = "Audit", description = "Consultation du journal d'audit append-only (D-01 à D-05, "
		+ "ADR-0007 et ADR-0014).")
public class AuditController {

	private static final SortWhitelist SORT_WHITELIST = SortWhitelist.of("occurredAt", "action", "entityType", "outcome")
			.withDefault("occurredAt", org.springframework.data.domain.Sort.Direction.DESC);

	private final AuditService auditService;

	private final PageRequestFactory pageRequestFactory;

	private final ApiResponseFactory responseFactory;

	private final PermissionEvaluator permissionEvaluator;

	private final UserRepository userRepository;

	public AuditController(AuditService auditService, PageRequestFactory pageRequestFactory,
			ApiResponseFactory responseFactory, PermissionEvaluator permissionEvaluator,
			UserRepository userRepository) {
		this.auditService = auditService;
		this.pageRequestFactory = pageRequestFactory;
		this.responseFactory = responseFactory;
		this.permissionEvaluator = permissionEvaluator;
		this.userRepository = userRepository;
	}

	@GetMapping
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('audit:read')")
	@Operation(summary = "Consulter le journal d'audit", description = "Page des événements d'audit (authentification, "
			+ "administration), triée par date décroissante par défaut. Filtres optionnels : `actorId`, `action`, "
			+ "`entityType`, `outcome`, plage `from`/`to` sur l'horodatage. Droit requis : `audit:read`. "
			+ "Pagination via `page`/`size`/`sort`. Aucun secret ni donnée personnelle superflue dans la réponse "
			+ "(D-05).")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Page des événements du journal (page débutant à 0)",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = PageResponse.class),
							examples = @ExampleObject(name = "exemple", value = """
								{"data":{"content":[{"id":"550e8400-e29b-41d4-a716-446655440000","occurredAt":"2026-12-01T12:00:00Z","action":"AUTH_LOGIN_SUCCESS","entityType":"AUTH_SESSION","entityId":"660e8400-e29b-41d4-a716-446655440000","outcome":"SUCCESS","reason":null,"actorId":"770e8400-e29b-41d4-a716-446655440000","actorType":"USER","requestId":"req-1","correlationId":"cor-1","errorCode":null,"beforeData":null,"afterData":null}],"page":{"page":0,"size":20,"totalElements":1,"totalPages":1,"sort":"occurredAt,desc"}},"meta":{"requestId":"...","timestamp":"2026-12-01T12:00:00Z"}}"""))),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Paramètre invalide (VALIDATION_ERROR : page, size, sort ou filtre)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit audit:read absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<PageResponse<AuditEventView>>> list(
			@Parameter(description = "Filtre par identifiant d'acteur") @RequestParam(value = "actorId", required = false) UUID actorId,
			@Parameter(description = "Filtre par action (ex. AUTH_LOGIN_SUCCESS)") @RequestParam(value = "action", required = false) String action,
			@Parameter(description = "Filtre par type d'entité (ex. USER)") @RequestParam(value = "entityType", required = false) String entityType,
			@Parameter(description = "Filtre par outcome (SUCCESS ou FAILURE)") @RequestParam(value = "outcome", required = false) String outcome,
			@Parameter(description = "Début de la plage d'horodatage (ISO-8601)") @RequestParam(value = "from", required = false) Instant from,
			@Parameter(description = "Fin de la plage d'horodatage (ISO-8601)") @RequestParam(value = "to", required = false) Instant to,
			@Parameter(description = "Numéro de page, à partir de 0") @RequestParam(value = "page", required = false) Integer page,
			@Parameter(description = "Taille de page, de 1 à 100") @RequestParam(value = "size", required = false) Integer size,
			@Parameter(description = "Tri au format champ[,asc|desc] : occurredAt, action, entityType ou outcome")
			@RequestParam(value = "sort", required = false) String sort,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT_WHITELIST);
		Page<AuditEventView> events = auditService.search(new AuditEventFilter(actorId, action, entityType, outcome, from,
				to), organizationScope(principal), pageable);
		return ResponseEntity.ok(responseFactory.ok(PageResponse.of(events, sortString(pageable))));
	}

	@GetMapping("/{eventId}")
	@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('audit:read')")
	@Operation(summary = "Consulter un événement du journal d'audit", description = "Détail d'un événement : action, "
			+ "acteur, entité, outcome, motif, requestId/correlationId et données avant/après minimisées. "
			+ "Inconnu → 404. Droit requis : `audit:read`.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Événement trouvé",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = AuditEventView.class),
							examples = @ExampleObject(name = "exemple", value = """
								{"data":{"id":"550e8400-e29b-41d4-a716-446655440000","occurredAt":"2026-12-01T12:00:00Z","action":"AUTH_LOGIN_SUCCESS","entityType":"AUTH_SESSION","entityId":"660e8400-e29b-41d4-a716-446655440000","outcome":"SUCCESS","reason":null,"actorId":"770e8400-e29b-41d4-a716-446655440000","actorType":"USER","requestId":"req-1","correlationId":"cor-1","errorCode":null,"beforeData":null,"afterData":null},"meta":{"requestId":"req-1","timestamp":"2026-12-01T12:00:00Z"}}"""))),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
					description = "Droit audit:read absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
					description = "Événement inconnu (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<AuditEventView>> detail(
			@Parameter(description = "Identifiant de l'événement") @PathVariable UUID eventId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(auditService.findById(eventId, organizationScope(principal))
				.orElseThrow(() -> new NotFoundException("Ressource introuvable."))));
	}

	/**
	 * Portée de consultation : globale uniquement pour le droit technique
	 * {@code audit:read_all} (ADMIN). Les autres détenteurs de {@code audit:read}
	 * (DIR) sont strictement restreints à leur organisation.
	 */
	private UUID organizationScope(AuthenticatedUser principal) {
		if (principal == null) {
			throw new NotFoundException("Ressource introuvable.");
		}
		if (permissionEvaluator.hasPermission(principal.userId(), "audit:read_all")) {
			return null;
		}
		return userRepository.findById(principal.userId())
				.map(user -> user.getOrganization().getId())
				.orElseThrow(() -> new NotFoundException("Ressource introuvable."));
	}

	private static String sortString(Pageable pageable) {
		return pageable.getSort().stream()
				.map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase(Locale.ROOT))
				.collect(Collectors.joining(","));
	}
}
