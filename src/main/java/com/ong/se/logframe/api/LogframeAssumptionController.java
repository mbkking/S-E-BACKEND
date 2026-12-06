// Controleur REST M2 : hypotheses.
package com.ong.se.logframe.api;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.logframe.api.dto.AssumptionView;
import com.ong.se.logframe.api.dto.UpdateAssumptionRequest;
import com.ong.se.logframe.application.LogframeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/assumptions")
@Validated
@Tag(name = "Cadre logique - Hypothèses")
public class LogframeAssumptionController {

	private final LogframeService service;
	private final ApiResponseFactory responseFactory;

	public LogframeAssumptionController(LogframeService service, ApiResponseFactory responseFactory) {
		this.service = service;
		this.responseFactory = responseFactory;
	}

	@PatchMapping("/{id}")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Modifier hypothèse")
	public ResponseEntity<ApiResponse<AssumptionView>> update(@PathVariable("id") UUID assumptionId,
			@Valid @RequestBody UpdateAssumptionRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.updateAssumption(principal, assumptionId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Supprimer hypothèse")
	public ResponseEntity<ApiResponse<Void>> delete(@PathVariable("id") UUID assumptionId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		service.deleteAssumption(principal, assumptionId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}
}
