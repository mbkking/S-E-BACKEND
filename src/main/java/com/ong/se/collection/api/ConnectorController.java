// Controleur REST M4 : connecteurs KoboToolbox / ODK Central (B43).
package com.ong.se.collection.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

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
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.collection.api.dto.ConnectorRequest;
import com.ong.se.collection.api.dto.ConnectorSyncView;
import com.ong.se.collection.api.dto.ConnectorView;
import com.ong.se.collection.application.ConnectorService;
import com.ong.se.collection.application.ConnectorSource.SourceField;
import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Connecteurs de collecte : lecture avec {@code import:read}, gestion et synchronisation avec
 * {@code import:collections}, toujours dans le perimetre projet. Le secret (jeton Kobo, mot de
 * passe ODK) est ecrit mais jamais relu : la vue indique seulement {@code hasSecret}.
 */
@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Connecteurs de collecte")
public class ConnectorController {

	private final ConnectorService service;
	private final ApiResponseFactory responseFactory;

	public ConnectorController(ConnectorService service, ApiResponseFactory responseFactory) {
		this.service = service;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/projects/{projectId}/connectors")
	@PreAuthorize("hasAuthority('import:read')")
	@Operation(summary = "Lister les connecteurs d'un projet")
	public ResponseEntity<ApiResponse<List<ConnectorView>>> list(@PathVariable UUID projectId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.list(principal, projectId)));
	}

	@PostMapping("/projects/{projectId}/connectors")
	@PreAuthorize("hasAuthority('import:collections')")
	@Operation(summary = "Créer un connecteur KoboToolbox ou ODK Central",
			description = "Kobo : sourceRef = identifiant de l'asset, secret = jeton d'API. ODK Central : "
					+ "sourceRef = idProjet/idFormulaire, username = e-mail du compte de service, secret = mot de passé. "
					+ "HTTPS et adresse publique obligatoires (configurable).")
	public ResponseEntity<ApiResponse<ConnectorView>> create(@PathVariable UUID projectId,
			@Valid @RequestBody ConnectorRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		ConnectorView created = service.create(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.created(URI.create("/api/v1/connectors/" + created.id())).body(responseFactory.ok(created));
	}

	@GetMapping("/connectors/{connectorId}")
	@PreAuthorize("hasAuthority('import:read')")
	@Operation(summary = "Détail d'un connecteur")
	public ResponseEntity<ApiResponse<ConnectorView>> get(@PathVariable UUID connectorId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.get(principal, connectorId)));
	}

	@PatchMapping("/connectors/{connectorId}")
	@PreAuthorize("hasAuthority('import:collections')")
	@Operation(summary = "Modifier un connecteur", description = "secret absent : secret conserve. "
			+ "resetCursor=true : la prochaine synchronisation reprend depuis le debut (doublons ignores).")
	public ResponseEntity<ApiResponse<ConnectorView>> update(@PathVariable UUID connectorId,
			@Valid @RequestBody ConnectorRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				service.update(principal, connectorId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@DeleteMapping("/connectors/{connectorId}")
	@PreAuthorize("hasAuthority('import:collections')")
	@Operation(summary = "Supprimer un connecteur", description = "Les collectes déjà importées sont conservées.")
	public ResponseEntity<Void> delete(@PathVariable UUID connectorId, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		service.delete(principal, connectorId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/connectors/{connectorId}/source-fields")
	@PreAuthorize("hasAuthority('import:collections')")
	@Operation(summary = "Champs du formulaire source", description = "Teste la connexion et liste les champs "
			+ "(chemin, libellé, type) pour etablir la correspondance avec les questions BINOV.")
	public ResponseEntity<ApiResponse<List<SourceField>>> sourceFields(@PathVariable UUID connectorId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.sourceFields(principal, connectorId)));
	}

	@PostMapping("/connectors/{connectorId}/sync")
	@PreAuthorize("hasAuthority('import:collections')")
	@Operation(summary = "Synchroniser maintenant", description = "Récupère les nouvelles soumissions et les cree "
			+ "comme collectes soumises, à valider par un autre utilisateur.")
	public ResponseEntity<ApiResponse<ConnectorSyncView>> sync(@PathVariable UUID connectorId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(
				service.sync(principal, connectorId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}
}
