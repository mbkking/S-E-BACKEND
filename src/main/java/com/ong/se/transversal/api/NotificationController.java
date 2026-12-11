// Controleur REST M11 : notifications (preferences + inbox).
package com.ong.se.transversal.api;

import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.transversal.api.dto.NotificationPreferencesView;
import com.ong.se.transversal.api.dto.NotificationView;
import com.ong.se.transversal.application.NotificationInboxService;
import com.ong.se.transversal.application.TransversalService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications")
public class NotificationController {
	private final TransversalService service;
	private final NotificationInboxService inboxService;
	private final ApiResponseFactory responseFactory;

	public NotificationController(TransversalService service, NotificationInboxService inboxService,
			ApiResponseFactory responseFactory) {
		this.service = service;
		this.inboxService = inboxService;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/preferences")
	@PreAuthorize("hasAuthority('notification:manage')")
	@Operation(summary = "Lire preferences notifications", description = "Retourne les preferences de notification de l utilisateur. Droit: notification:manage.")
	@ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Preferences"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
	public ResponseEntity<ApiResponse<NotificationPreferencesView>> getPreferences(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.getNotificationPreferences(principal)));
	}

	@PutMapping("/preferences")
	@PreAuthorize("hasAuthority('notification:manage')")
	@Operation(summary = "Modifier preferences notifications", description = "Met a jour les canaux et types autorises. Droit: notification:manage.")
	@ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Preferences mises a jour"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
	public ResponseEntity<ApiResponse<NotificationPreferencesView>> putPreferences(@RequestBody NotificationPreferencesView request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.putNotificationPreferences(principal,
				request == null ? Map.of() : request.preferences(), ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('notification:manage')")
	@Operation(summary = "Lister mes notifications")
	public ResponseEntity<ApiResponse<Page<NotificationView>>> list(
			@RequestParam(required = false, defaultValue = "false") boolean unreadOnly,
			@RequestParam(required = false, defaultValue = "0") int page,
			@RequestParam(required = false, defaultValue = "20") int size,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(inboxService.list(principal, unreadOnly, page, size)));
	}

	@GetMapping("/unread-count")
	@PreAuthorize("hasAuthority('notification:manage')")
	@Operation(summary = "Compter mes notifications non lues")
	public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(Map.of("unreadCount", inboxService.unreadCount(principal))));
	}

	@PostMapping("/{notificationId}/read")
	@PreAuthorize("hasAuthority('notification:manage')")
	@Operation(summary = "Marquer une notification comme lue")
	public ResponseEntity<ApiResponse<NotificationView>> markRead(@PathVariable UUID notificationId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(inboxService.markRead(principal, notificationId)));
	}

	@PostMapping("/read-all")
	@PreAuthorize("hasAuthority('notification:manage')")
	@Operation(summary = "Marquer toutes mes notifications comme lues")
	public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllRead(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(Map.of("updated", inboxService.markAllRead(principal))));
	}
}
