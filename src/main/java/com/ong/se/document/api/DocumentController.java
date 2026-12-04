// Controleur REST M10 : gestion documentaire MVP.
package com.ong.se.document.api;

import java.io.InputStream;
import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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
import com.ong.se.document.api.dto.CreateDocumentRequest;
import com.ong.se.document.api.dto.DocumentView;
import com.ong.se.document.api.dto.DownloadUrlView;
import com.ong.se.document.api.dto.FinalizeRequest;
import com.ong.se.document.api.dto.MetadataRequest;
import com.ong.se.document.api.dto.ReasonRequest;
import com.ong.se.document.api.dto.UploadInitResponse;
import com.ong.se.document.api.dto.VersionView;
import com.ong.se.document.application.DocumentService;
import com.ong.se.document.domain.DownloadTokenPurpose;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Documents")
public class DocumentController {
    private static final SortWhitelist SORT = SortWhitelist.of("createdAt", "title", "category", "status");
    private final DocumentService service;
    private final ApiResponseFactory responseFactory;
    private final PageRequestFactory pageRequestFactory;
    public DocumentController(DocumentService service, ApiResponseFactory responseFactory, PageRequestFactory pageRequestFactory) { this.service = service; this.responseFactory = responseFactory; this.pageRequestFactory = pageRequestFactory; }
    private String sortString(Pageable pageable) { return pageable.getSort().isSorted() ? pageable.getSort().toList().get(0).getProperty() + "," + pageable.getSort().toList().get(0).getDirection().name().toLowerCase() : null; }

    @GetMapping("/documents")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Lister documents")
    public ResponseEntity<ApiResponse<PageResponse<DocumentView>>> list(@RequestParam(required=false) UUID projectId, @RequestParam(required=false) String category, @RequestParam(required=false) String confidentiality, @RequestParam(required=false) String q, @RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT);
        Page<DocumentView> result = service.list(principal, projectId, category, confidentiality, q, pageable);
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
    }

    @PostMapping("/documents")
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Creer document")
    public ResponseEntity<ApiResponse<DocumentView>> create(@Valid @RequestBody CreateDocumentRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        DocumentView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/documents/" + created.id())).body(responseFactory.ok(created));
    }

    @PostMapping("/documents/upload-init")
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Initialiser upload document")
    public ResponseEntity<ApiResponse<UploadInitResponse>> uploadInit(@RequestParam UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.uploadInit(principal, documentId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PutMapping(value = "/documents/{documentId}/content", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Uploader contenu document")
    public ResponseEntity<Void> content(@PathVariable UUID documentId, @RequestBody byte[] body, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.uploadContent(principal, documentId, new java.io.ByteArrayInputStream(body), ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/documents/{documentId}/finalize")
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Finaliser document")
    public ResponseEntity<ApiResponse<DocumentView>> finalize(@PathVariable UUID documentId, @RequestBody(required=false) FinalizeRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.finalize(principal, documentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/documents/{documentId}")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Obtenir document")
    public ResponseEntity<ApiResponse<DocumentView>> get(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.get(principal, documentId))); }

    @GetMapping("/documents/{documentId}/preview")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Preview document")
    public ResponseEntity<ApiResponse<DownloadUrlView>> preview(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.downloadUrl(principal, documentId, null, DownloadTokenPurpose.PREVIEW, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/documents/{documentId}/download-url")
    @PreAuthorize("hasAuthority('document:download')")
    @Operation(summary = "URL telechargement document")
    public ResponseEntity<ApiResponse<DownloadUrlView>> downloadUrl(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.downloadUrl(principal, documentId, null, DownloadTokenPurpose.DOWNLOAD, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/documents/{documentId}/versions")
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Ajouter version document")
    public ResponseEntity<ApiResponse<DocumentView>> addVersion(@PathVariable UUID documentId, @Valid @RequestBody CreateDocumentRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        DocumentView created = service.addVersion(principal, documentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/documents/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/documents/{documentId}/versions")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Lister versions document")
    public ResponseEntity<ApiResponse<List<VersionView>>> versions(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.versions(principal, documentId)));
    }

    @GetMapping("/documents/{documentId}/versions/{versionId}/download-url")
    @PreAuthorize("hasAuthority('document:download')")
    @Operation(summary = "URL telechargement version")
    public ResponseEntity<ApiResponse<DownloadUrlView>> versionDownloadUrl(@PathVariable UUID documentId, @PathVariable UUID versionId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.downloadUrl(principal, documentId, versionId, DownloadTokenPurpose.DOWNLOAD, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PatchMapping("/documents/{documentId}/metadata")
    @PreAuthorize("hasAuthority('document:update')")
    @Operation(summary = "Modifier metadata document")
    public ResponseEntity<ApiResponse<DocumentView>> metadata(@PathVariable UUID documentId, @RequestBody MetadataRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateMetadata(principal, documentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/documents/{documentId}/archive")
    @PreAuthorize("hasAuthority('document:archive')")
    @Operation(summary = "Archiver document")
    public ResponseEntity<ApiResponse<DocumentView>> archive(@PathVariable UUID documentId, @RequestBody(required=false) ReasonRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.archive(principal, documentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/documents/{documentId}/restore")
    @PreAuthorize("hasAuthority('document:archive')")
    @Operation(summary = "Restaurer document")
    public ResponseEntity<ApiResponse<DocumentView>> restore(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.restore(principal, documentId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/documents/search")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Rechercher documents")
    public ResponseEntity<ApiResponse<PageResponse<DocumentView>>> search(@RequestParam(required=false) UUID projectId, @RequestParam(required=false) String category, @RequestParam(required=false) String confidentiality, @RequestParam(required=false) String q, @RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        return list(projectId, category, confidentiality, q, page, size, sort, principal);
    }

    @GetMapping("/documents/{documentId}/integrity")
    @PreAuthorize("hasAuthority('document:integrity')")
    @Operation(summary = "Verifier integrite document")
    public ResponseEntity<ApiResponse<VersionView>> integrity(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.integrity(principal, documentId)));
    }

    @DeleteMapping("/documents/{documentId}")
    @PreAuthorize("hasAuthority('document:delete')")
    @Operation(summary = "Suppression logique document")
    public ResponseEntity<Void> delete(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.deleteLogical(principal, documentId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/documents/download")
    @Operation(summary = "Telecharger document par token")
    public ResponseEntity<byte[]> downloadByToken(@RequestParam String token, HttpServletRequest http) throws Exception {
        DocumentService.LoadedDocument doc = service.loadByToken(token, ClientInfo.ip(http), ClientInfo.userAgent(http));
        try (InputStream in = doc.content()) {
            byte[] bytes = in.readAllBytes();
            return ResponseEntity.ok().contentType(MediaType.parseMediaType(doc.contentType() == null ? "application/octet-stream" : doc.contentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.fileName().replace("\"", "") + "\"").body(bytes);
        }
    }
}
