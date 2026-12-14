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
import org.springframework.web.bind.annotation.RequestHeader;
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
import com.ong.se.document.api.dto.VersionCompareView;
import com.ong.se.document.api.dto.VersionView;
import com.ong.se.document.application.DocumentService;
import com.ong.se.document.domain.DownloadTokenPurpose;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
    @Operation(summary = "Lister documents", description = "Liste paginee des documents selon filtres projet/categorie/confidentialite/recherche/lien entite/tag. Droit: document:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Page de documents"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Parametre invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<PageResponse<DocumentView>>> list(@RequestParam(required=false) UUID projectId, @RequestParam(required=false) String category, @RequestParam(required=false) String confidentiality, @RequestParam(required=false) String q, @RequestParam(required=false) String relatedEntityType, @RequestParam(required=false) UUID relatedEntityId, @RequestParam(required=false) String tag, @RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        Pageable pageable = pageRequestFactory.create(page, size, sort == null ? List.of() : List.of(sort), SORT);
        Page<DocumentView> result = service.list(principal, projectId, category, confidentiality, q, relatedEntityType, relatedEntityId, tag, pageable);
        return ResponseEntity.ok(responseFactory.ok(PageResponse.of(result, sortString(pageable))));
    }

    @PostMapping("/documents")
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Creer document", description = "Cree les metadonnees document et initialise la version 1. Droit: document:create.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Document cree"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Projet non trouve")})
    public ResponseEntity<ApiResponse<DocumentView>> create(@Valid @RequestBody CreateDocumentRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        DocumentView created = service.create(principal, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/documents/" + created.id())).body(responseFactory.ok(created));
    }

    @PostMapping("/documents/upload-init")
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Initialiser upload document", description = "Retourne une session d upload pour une version non finalisee. Droit: document:create.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Session upload"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Version deja finalisee")})
    public ResponseEntity<ApiResponse<UploadInitResponse>> uploadInit(@RequestParam UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.uploadInit(principal, documentId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PutMapping(value = "/documents/{documentId}/content", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Uploader contenu document", description = "Televerse le contenu binaire de la version courante. Droit: document:create.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Contenu uploade"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Version deja finalisee")})
    public ResponseEntity<Void> content(@PathVariable UUID documentId, @RequestBody byte[] body, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.uploadContent(principal, documentId, new java.io.ByteArrayInputStream(body), ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @PutMapping(value = "/documents/{documentId}/content/append", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Reprendre upload document", description = "Ajoute un chunk au contenu non finalise (reprise locale). Header X-Upload-Offset optionnel. Droit: document:create.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Chunk ajoute"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Offset invalide ou version finalisee")})
    public ResponseEntity<ApiResponse<com.ong.se.document.api.dto.UploadStatusView>> appendContent(@PathVariable UUID documentId, @RequestHeader(value = "X-Upload-Offset", required = false) Long offset, @RequestBody byte[] body, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.appendContent(principal, documentId, new java.io.ByteArrayInputStream(body), offset, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/documents/{documentId}/finalize")
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Finaliser document", description = "Calcule SHA-256, marque la version finalisee et active le document. Droit: document:create.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document finalise"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Contenu manquant"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Empreinte invalide")})
    public ResponseEntity<ApiResponse<DocumentView>> finalize(@PathVariable UUID documentId, @RequestBody(required=false) FinalizeRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.finalize(principal, documentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/documents/{documentId}/upload-status")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Statut upload document", description = "Retourne le statut d upload de la version courante. Droit: document:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Statut upload"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<com.ong.se.document.api.dto.UploadStatusView>> uploadStatus(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.uploadStatus(principal, documentId)));
    }

    @PostMapping("/documents/{documentId}/upload-abort")
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Abandonner upload document", description = "Annule un upload non finalise et purge le contenu stocke. Droit: document:create.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Upload annule"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Version deja finalisee")})
    public ResponseEntity<ApiResponse<com.ong.se.document.api.dto.UploadStatusView>> abortUpload(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.abortUpload(principal, documentId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/documents/{documentId}")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Obtenir document", description = "Retourne les metadonnees document. Hors perimetre/confidentialite non autorisee: 403/404 selon controle. Droit: document:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<DocumentView>> get(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal) { return ResponseEntity.ok(responseFactory.ok(service.get(principal, documentId))); }

    @GetMapping("/documents/{documentId}/preview")
    @PreAuthorize("hasAuthority('document:preview')")
    @Operation(summary = "Preview document", description = "Genere une URL de previsualisation controlee a duree courte. Droit: document:preview.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "URL preview"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Type non previsualisable"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<DownloadUrlView>> preview(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.downloadUrl(principal, documentId, null, DownloadTokenPurpose.PREVIEW, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/documents/{documentId}/download-url")
    @PreAuthorize("hasAuthority('document:download')")
    @Operation(summary = "URL telechargement document", description = "Genere une URL de telechargement controlee a duree courte. Droit: document:download.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "URL telechargement"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<DownloadUrlView>> downloadUrl(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.downloadUrl(principal, documentId, null, DownloadTokenPurpose.DOWNLOAD, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/documents/{documentId}/versions")
    @PreAuthorize("hasAuthority('document:create')")
    @Operation(summary = "Ajouter version document", description = "Cree une nouvelle version immuable du document. Droit: document:create.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Version creee"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<DocumentView>> addVersion(@PathVariable UUID documentId, @Valid @RequestBody CreateDocumentRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        DocumentView created = service.addVersion(principal, documentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.created(URI.create("/api/v1/documents/" + created.id())).body(responseFactory.ok(created));
    }

    @GetMapping("/documents/{documentId}/versions")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Lister versions document", description = "Historique des versions du document. Droit: document:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Liste versions"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<List<VersionView>>> versions(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.versions(principal, documentId)));
    }

    @GetMapping("/documents/{documentId}/history")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Historique document", description = "Historique des versions/metadonnees du document. Droit: document:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Historique"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<List<VersionView>>> history(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.history(principal, documentId)));
    }

    @GetMapping("/documents/{documentId}/versions/compare")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Comparer versions document", description = "Compare les metadonnees de deux versions. Droit: document:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Comparaison"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<VersionCompareView>> compareVersions(@PathVariable UUID documentId, @RequestParam UUID from, @RequestParam UUID to, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.compareVersions(principal, documentId, from, to)));
    }

    @GetMapping("/documents/{documentId}/versions/{versionId}/download-url")
    @PreAuthorize("hasAuthority('document:download')")
    @Operation(summary = "URL telechargement version", description = "Genere URL de telechargement pour une version precise. Droit: document:download.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "URL telechargement"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<DownloadUrlView>> versionDownloadUrl(@PathVariable UUID documentId, @PathVariable UUID versionId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.downloadUrl(principal, documentId, versionId, DownloadTokenPurpose.DOWNLOAD, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PatchMapping("/documents/{documentId}/metadata")
    @PreAuthorize("hasAuthority('document:update')")
    @Operation(summary = "Modifier metadata document", description = "Met a jour titre, categorie, confidentialite et liens. Droit: document:update.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document mis a jour"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<DocumentView>> metadata(@PathVariable UUID documentId, @RequestBody MetadataRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.updateMetadata(principal, documentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/documents/{documentId}/archive")
    @PreAuthorize("hasAuthority('document:archive')")
    @Operation(summary = "Archiver document", description = "Archive logiquement le document avec motif optionnel. Droit: document:archive.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document archive"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<DocumentView>> archive(@PathVariable UUID documentId, @RequestBody(required=false) ReasonRequest request, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.archive(principal, documentId, request, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @PostMapping("/documents/{documentId}/restore")
    @PreAuthorize("hasAuthority('document:archive')")
    @Operation(summary = "Restaurer document", description = "Restaure un document archive. Droit: document:archive.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document restaure"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<DocumentView>> restore(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        return ResponseEntity.ok(responseFactory.ok(service.restore(principal, documentId, ClientInfo.ip(http), ClientInfo.userAgent(http))));
    }

    @GetMapping("/documents/search")
    @PreAuthorize("hasAuthority('document:read')")
    @Operation(summary = "Rechercher documents", description = "Recherche paginee de documents. Droit: document:read.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Resultats recherche"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Parametre invalide"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse")})
    public ResponseEntity<ApiResponse<PageResponse<DocumentView>>> search(@RequestParam(required=false) UUID projectId, @RequestParam(required=false) String category, @RequestParam(required=false) String confidentiality, @RequestParam(required=false) String q, @RequestParam(required=false) String relatedEntityType, @RequestParam(required=false) UUID relatedEntityId, @RequestParam(required=false) String tag, @RequestParam(required=false) Integer page, @RequestParam(required=false) Integer size, @RequestParam(required=false) String sort, @AuthenticationPrincipal AuthenticatedUser principal) {
        return list(projectId, category, confidentiality, q, relatedEntityType, relatedEntityId, tag, page, size, sort, principal);
    }

    @GetMapping("/documents/{documentId}/integrity")
    @PreAuthorize("hasAuthority('document:integrity')")
    @Operation(summary = "Verifier integrite document", description = "Retourne empreinte SHA-256 et statut de verification de la version courante. Droit: document:integrity.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Integrite"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<ApiResponse<VersionView>> integrity(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(responseFactory.ok(service.integrity(principal, documentId)));
    }

    @DeleteMapping("/documents/{documentId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Suppression logique document", description = "Marque le document comme supprime logiquement. "
            + "Droit: document:delete, ou auteur d'un document encore en brouillon (DRAFT, envoi inacheve). B37.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Supprime"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Non authentifie"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Acces refuse"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Non trouve")})
    public ResponseEntity<Void> delete(@PathVariable UUID documentId, @AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
        service.deleteLogical(principal, documentId, ClientInfo.ip(http), ClientInfo.userAgent(http));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/documents/download")
    @Operation(summary = "Telecharger document par token", description = "Telecharge le contenu via token court controle. Token invalide/expire: 401/404.")
    @ApiResponses({@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Fichier"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Token expire"), @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Token inconnu")})
    public ResponseEntity<byte[]> downloadByToken(@RequestParam String token, HttpServletRequest http) throws Exception {
        DocumentService.LoadedDocument doc = service.loadByToken(token, ClientInfo.ip(http), ClientInfo.userAgent(http));
        try (InputStream in = doc.content()) {
            byte[] bytes = in.readAllBytes();
            return ResponseEntity.ok().contentType(MediaType.parseMediaType(doc.contentType() == null ? "application/octet-stream" : doc.contentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.fileName().replace("\"", "") + "\"").body(bytes);
        }
    }
}
