// Controleur REST des partages projet (A1.2 MVP).
package com.ong.se.project.api;
import java.net.URI; import java.util.List; import java.util.UUID;
import org.springframework.http.ResponseEntity; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.ong.se.common.api.ApiResponse; import com.ong.se.common.api.ApiResponseFactory; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo;
import com.ong.se.project.api.dto.ProjectShareRequest; import com.ong.se.project.api.dto.ProjectShareView; import com.ong.se.project.application.ProjectShareService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.responses.ApiResponses; import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/shares")
@Tag(name = "Project Shares")
public class ProjectShareController {
    private final ProjectShareService service; private final ApiResponseFactory responseFactory;
    public ProjectShareController(ProjectShareService service, ApiResponseFactory responseFactory) { this.service = service; this.responseFactory = responseFactory; }

    @GetMapping
    @PreAuthorize("hasAuthority('project:manage')")
    @Operation(summary = "Lister partages projet", description = "Liste les partages lecture seule du projet. Droit: project:manage.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Liste"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<List<ProjectShareView>>> list(@PathVariable UUID projectId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.list(principal, projectId)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('project:manage')")
    @Operation(summary = "Creer partage projet", description = "Partage un projet en lecture seule avec un utilisateur. Droit: project:manage.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Partage cree"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Deja existant")})
    public ResponseEntity<ApiResponse<ProjectShareView>> create(@PathVariable UUID projectId, @Valid @RequestBody ProjectShareRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        ProjectShareView created = service.create(principal, projectId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/projects/" + projectId + "/shares/" + created.id())).body(responseFactory.ok(created));
    }

    @DeleteMapping("/{shareId}")
    @PreAuthorize("hasAuthority('project:manage')")
    @Operation(summary = "Revoquer partage projet", description = "Revoque un partage projet. Droit: project:manage.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Revoque"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<Void> revoke(@PathVariable UUID projectId, @PathVariable UUID shareId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.revoke(principal, projectId, shareId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }
}
