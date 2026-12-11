// Controleur REST M2 : resultats cadre logique.
package com.ong.se.logframe.api;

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

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.logframe.api.dto.AssumptionView;
import com.ong.se.logframe.api.dto.CreateAssumptionRequest;
import com.ong.se.logframe.api.dto.CausalLinkView;
import com.ong.se.logframe.api.dto.CreateCausalLinkRequest;
import com.ong.se.logframe.api.dto.LinkActivitiesRequest;
import com.ong.se.logframe.api.dto.LinkIndicatorsRequest;
import com.ong.se.logframe.api.dto.LinkObjectivesRequest;
import com.ong.se.logframe.api.dto.LinkRisksRequest;
import com.ong.se.logframe.api.dto.LogframeView;
import com.ong.se.logframe.api.dto.UpdateResultRequest;
import com.ong.se.logframe.application.LogframeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/results")
@Validated
@Tag(name = "Cadre logique - Résultats")
public class LogframeResultController {

	private final LogframeService service;
	private final ApiResponseFactory responseFactory;

	public LogframeResultController(LogframeService service, ApiResponseFactory responseFactory) {
		this.service = service;
		this.responseFactory = responseFactory;
	}

	@GetMapping("/{resultId}")
	@PreAuthorize("hasAuthority('logframe:read')")
	@Operation(summary = "Détail d'un résultat")
	public ResponseEntity<ApiResponse<LogframeView.ResultView>> get(@PathVariable UUID resultId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.getResult(principal, resultId)));
	}

	@PatchMapping("/{resultId}")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Modifier résultat")
	public ResponseEntity<ApiResponse<LogframeView>> update(@PathVariable UUID resultId,
			@Valid @RequestBody UpdateResultRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.updateResult(principal, resultId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@DeleteMapping("/{resultId}")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Supprimer résultat brouillon")
	public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID resultId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		service.deleteResult(principal, resultId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@PostMapping("/{resultId}/activities")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Lier activités au résultat")
	public ResponseEntity<ApiResponse<Void>> linkActivities(@PathVariable UUID resultId,
			@Valid @RequestBody LinkActivitiesRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		service.linkActivities(principal, resultId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@DeleteMapping("/{resultId}/activities/{activityId}")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Délier une activité du résultat")
	public ResponseEntity<ApiResponse<Void>> unlinkActivity(@PathVariable UUID resultId,
			@PathVariable UUID activityId, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		service.unlinkActivity(principal, resultId, activityId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@PostMapping("/{resultId}/indicators")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Lier indicateurs au résultat")
	public ResponseEntity<ApiResponse<Void>> linkIndicators(@PathVariable UUID resultId,
			@Valid @RequestBody LinkIndicatorsRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		service.linkIndicators(principal, resultId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@DeleteMapping("/{resultId}/indicators/{indicatorId}")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Délier un indicateur du résultat")
	public ResponseEntity<ApiResponse<Void>> unlinkIndicator(@PathVariable UUID resultId,
			@PathVariable UUID indicatorId, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		service.unlinkIndicator(principal, resultId, indicatorId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@PostMapping("/{resultId}/risks")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Lier risques au résultat")
	public ResponseEntity<ApiResponse<Void>> linkRisks(@PathVariable UUID resultId,
			@Valid @RequestBody LinkRisksRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		service.linkRisks(principal, resultId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@DeleteMapping("/{resultId}/risks/{riskId}")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Délier un risque du résultat")
	public ResponseEntity<ApiResponse<Void>> unlinkRisk(@PathVariable UUID resultId,
			@PathVariable UUID riskId, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		service.unlinkRisk(principal, resultId, riskId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@PostMapping("/{resultId}/objectives")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Lier objectifs projet au résultat")
	public ResponseEntity<ApiResponse<Void>> linkObjectives(@PathVariable UUID resultId,
			@Valid @RequestBody LinkObjectivesRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		service.linkObjectives(principal, resultId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@DeleteMapping("/{resultId}/objectives/{objectiveId}")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Délier un objectif projet du résultat")
	public ResponseEntity<ApiResponse<Void>> unlinkObjective(@PathVariable UUID resultId,
			@PathVariable UUID objectiveId, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		service.unlinkObjective(principal, resultId, objectiveId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@PostMapping("/{resultId}/assumptions")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Ajouter hypothèse ou condition externe")
	public ResponseEntity<ApiResponse<AssumptionView>> addAssumption(@PathVariable UUID resultId,
			@Valid @RequestBody CreateAssumptionRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.addAssumption(principal, resultId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@GetMapping("/{resultId}/assumptions")
	@PreAuthorize("hasAuthority('logframe:read')")
	@Operation(summary = "Lister hypothèses et conditions externes")
	public ResponseEntity<ApiResponse<java.util.List<AssumptionView>>> listAssumptions(@PathVariable UUID resultId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listAssumptions(principal, resultId)));
	}

	@DeleteMapping("/{resultId}/assumptions/{assumptionId}")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Supprimer une hypothèse")
	public ResponseEntity<ApiResponse<Void>> deleteAssumption(@PathVariable UUID resultId,
			@PathVariable UUID assumptionId, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		service.deleteAssumptionForResult(principal, resultId, assumptionId, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}

	@GetMapping("/{resultId}/causal-links")
	@PreAuthorize("hasAuthority('logframe:read')")
	@Operation(summary = "Lister les liens causaux d'un r?sultat (source)")
	public ResponseEntity<ApiResponse<java.util.List<CausalLinkView>>> listCausalLinks(@PathVariable UUID resultId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok(responseFactory.ok(service.listCausalLinksByResult(principal, resultId)));
	}

	@PostMapping("/{resultId}/causal-links")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Ajouter un lien causal depuis ce r?sultat")
	public ResponseEntity<ApiResponse<CausalLinkView>> addCausalLink(@PathVariable UUID resultId,
			@Valid @RequestBody CreateCausalLinkRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok(responseFactory.ok(service.addCausalLink(principal, resultId, request,
				ClientInfo.ip(http), ClientInfo.userAgent(http))));
	}

	@DeleteMapping("/{resultId}/causal-links/{linkId}")
	@PreAuthorize("hasAuthority('logframe:update')")
	@Operation(summary = "Supprimer un lien causal")
	public ResponseEntity<ApiResponse<Void>> deleteCausalLink(@PathVariable UUID resultId,
			@PathVariable UUID linkId, @AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		service.deleteCausalLink(principal, resultId, linkId, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok(responseFactory.ok(null));
	}
}
