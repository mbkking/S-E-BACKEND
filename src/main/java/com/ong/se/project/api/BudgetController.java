// Controleur REST budget light (A2.10 MVP).
package com.ong.se.project.api;
import java.net.URI; import java.util.List; import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.ApiResponse; import com.ong.se.common.api.ApiResponseFactory; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.project.api.dto.BudgetLineRequest; import com.ong.se.project.api.dto.BudgetLineView; import com.ong.se.project.application.BudgetService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;
@RestController
@RequestMapping("/api/v1/projects/{projectId}/budget-lines")
@Tag(name = "Budget")
public class BudgetController {
    private final BudgetService service; private final ApiResponseFactory responseFactory;
    public BudgetController(BudgetService service, ApiResponseFactory responseFactory) { this.service = service; this.responseFactory = responseFactory; }
    @GetMapping
    @PreAuthorize("hasAuthority('budget:read')")
    @Operation(summary = "Lister lignes budgetaires", description = "Liste les lignes budgetaires du projet. Droit: budget:read.")
    public ResponseEntity<ApiResponse<List<BudgetLineView>>> list(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.list(principal, projectId)));
    }
    @PostMapping
    @PreAuthorize("hasAuthority('budget:manage')")
    @Operation(summary = "Creer ligne budgetaire", description = "Cree une ligne budgetaire projet. Droit: budget:manage.")
    public ResponseEntity<ApiResponse<BudgetLineView>> create(@PathVariable UUID projectId, @Valid @RequestBody BudgetLineRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        BudgetLineView created = service.create(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/projects/" + projectId + "/budget-lines/" + created.id())).body(responseFactory.ok(created));
    }
    @PatchMapping("/{lineId}")
    @PreAuthorize("hasAuthority('budget:manage')")
    @Operation(summary = "Modifier ligne budgetaire", description = "Met a jour une ligne budgetaire projet. Droit: budget:manage.")
    public ResponseEntity<ApiResponse<BudgetLineView>> update(@PathVariable UUID projectId, @PathVariable UUID lineId, @RequestBody BudgetLineRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.update(principal, projectId, lineId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
}
