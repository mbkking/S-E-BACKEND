// Controleur REST M11 : rapports.
package com.ong.se.transversal.api;
import java.net.URI; import java.util.List; import java.util.UUID;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders; import org.springframework.http.MediaType; import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping; import org.springframework.web.bind.annotation.PathVariable; import org.springframework.web.bind.annotation.PostMapping; import org.springframework.web.bind.annotation.RequestBody; import org.springframework.web.bind.annotation.RequestMapping; import org.springframework.web.bind.annotation.RequestParam; import org.springframework.web.bind.annotation.RestController;
import com.ong.se.common.api.ApiResponse; import com.ong.se.common.api.ApiResponseFactory; import com.ong.se.common.api.PageRequestFactory; import com.ong.se.common.api.PageResponse;
import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.web.ClientInfo; import com.ong.se.common.web.SortWhitelist;
import com.ong.se.transversal.api.dto.GenerateReportRequest; import com.ong.se.transversal.api.dto.ReportJobView;
import com.ong.se.transversal.application.TransversalService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports")
public class ReportController {
    private static final SortWhitelist SORT = SortWhitelist.of("createdAt", "status", "reportType");
    private final TransversalService service; private final ApiResponseFactory responseFactory; private final PageRequestFactory pageRequestFactory;
    public ReportController(TransversalService service, ApiResponseFactory responseFactory, PageRequestFactory pageRequestFactory) { this.service = service; this.responseFactory = responseFactory; this.pageRequestFactory = pageRequestFactory; }

    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('report:create')")
    public ResponseEntity<ApiResponse<ReportJobView>> generate(@Valid @RequestBody GenerateReportRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        ReportJobView job = service.generateReport(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/reports/" + job.id())).body(responseFactory.ok(job));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('report:read')")
    public ResponseEntity<ApiResponse<PageResponse<ReportJobView>>> list(@RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT);
        Page<ReportJobView> result = service.listReports(principal, pageable);
        String sortString = pageable.getSort().isSorted() ? pageable.getSort().toList().get(0).getProperty() + "," + pageable.getSort().toList().get(0).getDirection().name().toLowerCase() : null;
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString)));
    }

    @GetMapping("/{reportId}")
    @PreAuthorize("hasAuthority('report:read')")
    public ResponseEntity<ApiResponse<ReportJobView>> get(@PathVariable UUID reportId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.getReport(principal, reportId))); }

    @GetMapping("/{reportId}/download")
    @PreAuthorize("hasAuthority('report:read')")
    public ResponseEntity<byte[]> download(@PathVariable UUID reportId, @AuthenticationPrincipal AuthenticatedUser principal) {
        TransversalService.LoadedArtifact a = service.downloadReport(principal, reportId);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(a.contentType())).header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + a.fileName().replace("\"", "") + "\"").body(a.bytes());
    }

    @PostMapping("/{reportId}/publish")
    @PreAuthorize("hasAuthority('report:publish')")
    public ResponseEntity<ApiResponse<ReportJobView>> publish(@PathVariable UUID reportId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.publishReport(principal, reportId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }
}
