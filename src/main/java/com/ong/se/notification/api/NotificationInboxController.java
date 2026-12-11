// Controleur REST de la boite de reception des notifications.
package com.ong.se.notification.api;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.notification.api.NotificationDtos.Inbox;
import com.ong.se.notification.api.NotificationDtos.UnreadCount;
import com.ong.se.notification.application.NotificationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Chacun ne lit et ne marque que ses propres notifications : aucune permission requise. */
@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications")
public class NotificationInboxController {

	private final NotificationService service;
	private final ApiResponseFactory responses;

	public NotificationInboxController(NotificationService service, ApiResponseFactory responses) {
		this.service = service;
		this.responses = responses;
	}

	@GetMapping
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Mes notifications", description = "Les 50 plus récentes et le nombre de non lues.")
	public ResponseEntity<ApiResponse<Inbox>> inbox(
			@RequestParam(defaultValue = "false") boolean unreadOnly,
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(service.inbox(user.userId(), unreadOnly)));
	}

	@GetMapping("/unread-count")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Nombre de notifications non lues")
	public ResponseEntity<ApiResponse<UnreadCount>> unreadCount(@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(responses.ok(new UnreadCount(service.unreadCount(user.userId()))));
	}

	@PostMapping("/{id}/read")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Marquer une notification comme lue")
	public ResponseEntity<ApiResponse<UnreadCount>> read(@PathVariable UUID id,
			@AuthenticationPrincipal AuthenticatedUser user) {
		service.markRead(user.userId(), id);
		return ResponseEntity.ok(responses.ok(new UnreadCount(service.unreadCount(user.userId()))));
	}

	@PostMapping("/read-all")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Tout marquer comme lu")
	public ResponseEntity<ApiResponse<UnreadCount>> readAll(@AuthenticationPrincipal AuthenticatedUser user) {
		service.markAllRead(user.userId());
		return ResponseEntity.ok(responses.ok(new UnreadCount(0)));
	}
}
