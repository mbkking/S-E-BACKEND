// Service applicatif M10 : gestion documentaire (stockage prive, versionnage, securite).
package com.ong.se.document.application;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.document.api.dto.CreateDocumentRequest;
import com.ong.se.document.api.dto.DocumentView;
import com.ong.se.document.api.dto.DownloadUrlView;
import com.ong.se.document.api.dto.FinalizeRequest;
import com.ong.se.document.api.dto.MetadataRequest;
import com.ong.se.document.api.dto.ReasonRequest;
import com.ong.se.document.api.dto.UploadInitResponse;
import com.ong.se.document.api.dto.UploadStatusView;
import com.ong.se.document.api.dto.VersionCompareView;
import com.ong.se.document.api.dto.VersionView;
import com.ong.se.document.domain.AntivirusStatus;
import com.ong.se.document.domain.Document;
import com.ong.se.document.domain.DocumentConfidentiality;
import com.ong.se.document.domain.DocumentDownloadToken;
import com.ong.se.document.domain.DocumentStatus;
import com.ong.se.document.domain.DocumentVersion;
import com.ong.se.document.domain.DownloadTokenPurpose;
import com.ong.se.document.infrastructure.DocumentDownloadTokenRepository;
import com.ong.se.document.infrastructure.DocumentRepository;
import com.ong.se.document.infrastructure.DocumentVersionRepository;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class DocumentService {
    private static final String NOT_FOUND = "Ressource introuvable.";
    private static final long MAX_SIZE = 20L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".pdf", ".png", ".jpg", ".jpeg", ".docx", ".xlsx", ".csv", ".txt");
    private static final Map<String, Set<String>> MIME_BY_EXT = Map.of(
            ".pdf", Set.of("application/pdf"),
            ".png", Set.of("image/png"),
            ".jpg", Set.of("image/jpeg"),
            ".jpeg", Set.of("image/jpeg"),
            ".docx", Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/octet-stream"),
            ".xlsx", Set.of("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream"),
            ".csv", Set.of("text/csv", "application/csv", "text/plain", "application/vnd.ms-excel"),
            ".txt", Set.of("text/plain")
    );
    private static final Set<String> PREVIEW_CONTENT_TYPES = Set.of("application/pdf", "image/png", "image/jpeg", "text/plain", "text/csv");

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository versionRepository;
    private final DocumentDownloadTokenRepository tokenRepository;
    private final ProjectRefRepository projectRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;
    private final ObjectStorageService storageService;
    private final PermissionEvaluator permissionEvaluator;
    private final String antivirusMode;

    public DocumentService(DocumentRepository documentRepository, DocumentVersionRepository versionRepository, DocumentDownloadTokenRepository tokenRepository, ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService, ObjectStorageService storageService, PermissionEvaluator permissionEvaluator,
            @Value("${app.document.antivirus:SKIPPED}") String antivirusMode) {
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
        this.tokenRepository = tokenRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.scopeGuard = scopeGuard;
        this.auditService = auditService;
        this.storageService = storageService;
        this.permissionEvaluator = permissionEvaluator;
        this.antivirusMode = antivirusMode == null ? "SKIPPED" : antivirusMode.trim().toUpperCase(Locale.ROOT);
    }

    @Transactional
    public DocumentView create(AuthenticatedUser actor, CreateDocumentRequest req, String ip, String ua) {
        User user = currentUser(actor);
        ValidatedFile file = validateFile(req.fileName(), req.contentType(), req.sizeBytes());
        Document d = new Document(req.title().trim());
        d.setOrganization(user.getOrganization());
        if (req.projectId() != null) {
            try { scopeGuard.requireProject(actor.userId(), req.projectId()); }
            catch (RuntimeException ex) { throw new NotFoundException(NOT_FOUND); }
            ProjectRef project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
            requireSameOrganization(user, project);
            d.setProject(project);
            d.setOrganization(project.getOrganization());
        }
        d.setOwner(user);
        d.setCategory(req.category());
        d.setDescription(normalizeOptional(req.description()));
        d.setTags(writeTags(req.tags()));
        d.setConfidentiality(parseConf(req.confidentiality()));
        d.setRelatedEntityType(normalizeOptional(req.relatedEntityType()));
        d.setRelatedEntityId(req.relatedEntityId());
        d.setAntivirusStatus(AntivirusStatus.PENDING);
        d.setStorageProvider("LOCAL");
        documentRepository.save(d);
        DocumentVersion v = new DocumentVersion(d, 1, file.safeName(), file.contentType(), req.sizeBytes());
        v.setUploadSessionId(UUID.randomUUID().toString());
        v.setCreatedBy(user);
        v.setAntivirusStatus(AntivirusStatus.PENDING);
        versionRepository.save(v);
        d.setCurrentVersion(v);
        documentRepository.save(d);
        audit(actor, "DOCUMENT_CREATED", d.getId().toString(), ip, ua);
        return toView(d);
    }

    @Transactional
    public UploadInitResponse uploadInit(AuthenticatedUser actor, UUID documentId, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        DocumentVersion v = latestVersion(d.getId());
        requireOwnerOrManager(actor, d, v);
        if (v.isFinalized()) throw new ApiException(ErrorCode.CONFLICT, "Version deja finalisee");
        if (v.getUploadSessionId() == null) v.setUploadSessionId(UUID.randomUUID().toString());
        versionRepository.save(v);
        return new UploadInitResponse(d.getId(), v.getId(), v.getUploadSessionId(), "/api/v1/documents/" + d.getId() + "/content");
    }

    @Transactional
    public void uploadContent(AuthenticatedUser actor, UUID documentId, InputStream content, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        DocumentVersion v = latestVersion(d.getId());
        requireOwnerOrManager(actor, d, v);
        if (v.isFinalized()) throw new ApiException(ErrorCode.CONFLICT, "Version deja finalisee");
        String key = storageKey(d, v);
        try {
            storageService.store(key, content, v.getSizeBytes());
        } catch (Exception e) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "Echec stockage document");
        }
        v.setStorageKey(key);
        versionRepository.save(v);
        audit(actor, "DOCUMENT_CONTENT_UPLOADED", d.getId().toString(), ip, ua);
    }

    @Transactional(readOnly = true)
    public UploadStatusView uploadStatus(AuthenticatedUser actor, UUID documentId) {
        Document d = requireDocument(actor, documentId);
        DocumentVersion v = latestVersion(d.getId());
        long uploaded = 0L;
        if (v.getStorageKey() != null) {
            try { uploaded = storageService.size(v.getStorageKey()); } catch (Exception ignored) { uploaded = 0L; }
        }
        return new UploadStatusView(d.getId(), v.getId(), v.getVersionNumber(), v.isFinalized(), v.getStorageKey() != null, uploaded, v.getSizeBytes(), d.getStatus().name(), v.getAntivirusStatus().name());
    }

    @Transactional
    public UploadStatusView abortUpload(AuthenticatedUser actor, UUID documentId, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        DocumentVersion v = latestVersion(d.getId());
        requireOwnerOrManager(actor, d, v);
        if (v.isFinalized()) throw new ApiException(ErrorCode.CONFLICT, "Version deja finalisee");
        if (v.getStorageKey() != null) {
            try { storageService.delete(v.getStorageKey()); } catch (Exception ignored) { }
            v.setStorageKey(null);
        }
        v.setSha256(null);
        v.setUploadSessionId(null);
        versionRepository.save(v);
        d.setStatus(DocumentStatus.DRAFT);
        documentRepository.save(d);
        audit(actor, "DOCUMENT_UPLOAD_ABORTED", d.getId().toString(), ip, ua);
        return new UploadStatusView(d.getId(), v.getId(), v.getVersionNumber(), v.isFinalized(), false, 0L, v.getSizeBytes(), d.getStatus().name(), v.getAntivirusStatus().name());
    }

    @Transactional
    public UploadStatusView appendContent(AuthenticatedUser actor, UUID documentId, InputStream content, Long offset, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        DocumentVersion v = latestVersion(d.getId());
        requireOwnerOrManager(actor, d, v);
        if (v.isFinalized()) throw new ApiException(ErrorCode.CONFLICT, "Version deja finalisee");
        String key = v.getStorageKey();
        if (key == null) {
            key = storageKey(d, v);
            v.setStorageKey(key);
        }
        long current = 0L;
        try { current = storageService.size(key); } catch (Exception ignored) { current = 0L; }
        if (offset != null && offset != current) throw new ApiException(ErrorCode.CONFLICT, "Offset upload invalide");
        long uploaded;
        try {
            uploaded = storageService.append(key, content);
        } catch (Exception e) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "Echec stockage document");
        }
        if (uploaded > v.getSizeBytes()) throw new ApiException(ErrorCode.BAD_REQUEST, "Taille upload depasse la taille declaree");
        versionRepository.save(v);
        audit(actor, "DOCUMENT_CONTENT_APPENDED", d.getId().toString(), ip, ua);
        return new UploadStatusView(d.getId(), v.getId(), v.getVersionNumber(), v.isFinalized(), true, uploaded, v.getSizeBytes(), d.getStatus().name(), v.getAntivirusStatus().name());
    }

    @Transactional
    public DocumentView finalize(AuthenticatedUser actor, UUID documentId, FinalizeRequest req, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        DocumentVersion v = latestVersion(d.getId());
        requireOwnerOrManager(actor, d, v);
        if (v.isFinalized()) return toView(d);
        if (v.getStorageKey() == null) throw new ApiException(ErrorCode.BAD_REQUEST, "Contenu manquant");
        ensureStored(v);
        long actualSize = safeSize(v.getStorageKey());
        if (actualSize <= 0) throw new ApiException(ErrorCode.BAD_REQUEST, "Contenu manquant");
        if (actualSize != v.getSizeBytes()) throw new ApiException(ErrorCode.BAD_REQUEST, "Taille fichier invalide");
        String sha = computeSha256(v.getStorageKey());
        if (req != null && req.sha256() != null && !req.sha256().isBlank() && !req.sha256().equalsIgnoreCase(sha)) {
            throw new ApiException(ErrorCode.CONFLICT, "Empreinte SHA-256 invalide");
        }
        AntivirusStatus antivirus = resolveAntivirusStatus();
        if (antivirus == AntivirusStatus.INFECTED) {
            v.setAntivirusStatus(antivirus);
            versionRepository.save(v);
            audit(actor, "DOCUMENT_ANTIVIRUS_INFECTED", d.getId().toString(), ip, ua);
            throw new ApiException(ErrorCode.BAD_REQUEST, "Fichier rejete par le controle antivirus");
        }
        v.setSha256(sha);
        v.setFinalized(true);
        v.setAntivirusStatus(antivirus);
        versionRepository.save(v);
        d.setStatus(DocumentStatus.ACTIVE);
        d.setCurrentVersion(v);
        d.setAntivirusStatus(antivirus);
        d.setStorageProvider("LOCAL");
        documentRepository.save(d);
        audit(actor, "DOCUMENT_FINALIZED", d.getId().toString(), ip, ua);
        return toView(d);
    }

    @Transactional(readOnly = true)
    public Page<DocumentView> list(AuthenticatedUser actor, UUID projectId, String category, String confidentiality, String q, Pageable pageable) {
        return list(actor, projectId, category, confidentiality, q, null, null, null, pageable);
    }

    @Transactional(readOnly = true)
    public Page<DocumentView> list(AuthenticatedUser actor, UUID projectId, String category, String confidentiality, String q, String relatedEntityType, UUID relatedEntityId, String tag, Pageable pageable) {
        User user = currentUser(actor);
        if (projectId != null) {
            try { scopeGuard.requireProject(actor.userId(), projectId); }
            catch (RuntimeException ex) { throw new NotFoundException(NOT_FOUND); }
        }
        boolean canReadSensitive = permissionEvaluator.hasPermission(actor.userId(), "document:read_sensitive");
        // B36 : sans projet demande, une portee restreinte ne voit que ses projets et les documents sans projet.
        java.util.Optional<java.util.Set<UUID>> restriction = projectId == null
                ? scopeGuard.projectRestriction(actor.userId()) : java.util.Optional.empty();
        Specification<Document> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.notEqual(root.get("status"), DocumentStatus.DELETED));
            ps.add(cb.equal(root.get("organization").get("id"), user.getOrganization().getId()));
            if (projectId != null) {
                ps.add(cb.equal(root.get("project").get("id"), projectId));
            } else if (restriction.isPresent()) {
                jakarta.persistence.criteria.Join<Document, ?> project =
                        root.join("project", jakarta.persistence.criteria.JoinType.LEFT);
                ps.add(restriction.get().isEmpty()
                        ? cb.isNull(project.get("id"))
                        : cb.or(cb.isNull(project.get("id")), project.get("id").in(restriction.get())));
            }
            if (category != null && !category.isBlank()) ps.add(cb.equal(root.get("category"), category));
            if (confidentiality != null && !confidentiality.isBlank()) ps.add(cb.equal(root.get("confidentiality"), parseConf(confidentiality)));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.toLowerCase(Locale.ROOT).trim() + "%";
                Predicate title = cb.like(cb.lower(root.get("title")), like);
                Predicate description = cb.like(cb.lower(cb.coalesce(root.get("description"), "")), like);
                Predicate categoryLike = cb.like(cb.lower(cb.coalesce(root.get("category"), "")), like);
                Predicate tags = cb.like(cb.lower(cb.function("text", String.class, root.get("tags"))), like);
                ps.add(cb.or(title, description, categoryLike, tags));
            }
            if (relatedEntityType != null && !relatedEntityType.isBlank()) {
                ps.add(cb.equal(cb.lower(root.get("relatedEntityType")), relatedEntityType.toLowerCase(Locale.ROOT).trim()));
            }
            if (relatedEntityId != null) {
                ps.add(cb.equal(root.get("relatedEntityId"), relatedEntityId));
            }
            if (tag != null && !tag.isBlank()) {
                // simple JSONB text match fallback; tags stored as lowercased JSON array
                String tagLike = "%" + tag.toLowerCase(Locale.ROOT).trim() + "%";
                ps.add(cb.like(cb.lower(cb.function("text", String.class, root.get("tags"))), tagLike));
            }
            if (!canReadSensitive) {
                ps.add(root.get("confidentiality").in(DocumentConfidentiality.PUBLIC_PROJECT, DocumentConfidentiality.PROJECT));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return documentRepository.findAll(spec, pageable).map(this::toView);
    }

    @Transactional(readOnly = true)
    public DocumentView get(AuthenticatedUser actor, UUID documentId) { return toView(requireDocument(actor, documentId)); }

    @Transactional(readOnly = true)
    public List<VersionView> versions(AuthenticatedUser actor, UUID documentId) {
        requireDocument(actor, documentId);
        return versionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId).stream().map(this::toVersionView).toList();
    }

    @Transactional(readOnly = true)
    public List<VersionView> history(AuthenticatedUser actor, UUID documentId) {
        return versions(actor, documentId);
    }

    @Transactional(readOnly = true)
    public VersionCompareView compareVersions(AuthenticatedUser actor, UUID documentId, UUID fromVersionId, UUID toVersionId) {
        requireDocument(actor, documentId);
        DocumentVersion from = versionRepository.findById(fromVersionId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        DocumentVersion to = versionRepository.findById(toVersionId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!from.getDocument().getId().equals(documentId) || !to.getDocument().getId().equals(documentId)) {
            throw new NotFoundException(NOT_FOUND);
        }
        return new VersionCompareView(toVersionView(from), toVersionView(to),
                !safeEq(from.getFileName(), to.getFileName()),
                !safeEq(from.getContentType(), to.getContentType()),
                from.getSizeBytes() != to.getSizeBytes(),
                !safeEq(from.getSha256(), to.getSha256()));
    }

    @Transactional
    public DocumentView addVersion(AuthenticatedUser actor, UUID documentId, CreateDocumentRequest req, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        User user = currentUser(actor);
        ValidatedFile file = validateFile(req.fileName(), req.contentType(), req.sizeBytes());
        DocumentVersion latest = latestVersion(d.getId());
        DocumentVersion v = new DocumentVersion(d, latest.getVersionNumber() + 1, file.safeName(), file.contentType(), req.sizeBytes());
        v.setUploadSessionId(UUID.randomUUID().toString());
        v.setCreatedBy(user);
        v.setAntivirusStatus(AntivirusStatus.PENDING);
        versionRepository.save(v);
        d.setCurrentVersion(v);
        d.setStatus(DocumentStatus.DRAFT);
        d.setAntivirusStatus(AntivirusStatus.PENDING);
        documentRepository.save(d);
        audit(actor, "DOCUMENT_VERSION_CREATED", d.getId().toString(), ip, ua);
        return toView(d);
    }

    @Transactional
    public DownloadUrlView downloadUrl(AuthenticatedUser actor, UUID documentId, UUID versionId, DownloadTokenPurpose purpose, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        requireSensitiveAccess(actor, d);
        if (purpose == DownloadTokenPurpose.PREVIEW && !isSafePreviewType(d)) {
            throw new ApiException(ErrorCode.BAD_REQUEST, "Previsualisation non disponible pour ce type");
        }
        DocumentVersion v = versionId == null ? latestVersion(d.getId()) : versionRepository.findById(versionId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!v.getDocument().getId().equals(d.getId()) || !v.isFinalized() || v.getStorageKey() == null) {
            throw new ApiException(ErrorCode.BAD_REQUEST, "Version non disponible");
        }
        ensureStored(v);
        String token = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        Instant exp = Instant.now().plus(10, ChronoUnit.MINUTES);
        DocumentDownloadToken t = new DocumentDownloadToken(d, v, token, purpose, exp);
        t.setCreatedBy(currentUser(actor));
        tokenRepository.save(t);
        audit(actor, purpose == DownloadTokenPurpose.PREVIEW ? "DOCUMENT_PREVIEW_URL" : "DOCUMENT_DOWNLOAD_URL", d.getId().toString(), ip, ua);
        return new DownloadUrlView("/api/v1/documents/download?token=" + token, exp);
    }

    @Transactional
    public LoadedDocument loadByToken(String token, String ip, String ua) {
        DocumentDownloadToken t = tokenRepository.findByToken(token).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (t.getExpiresAt().isBefore(Instant.now())) throw new ApiException(ErrorCode.UNAUTHENTICATED, "Token expire");
        Document d = t.getDocument();
        if (d.getStatus() == DocumentStatus.DELETED) throw new NotFoundException(NOT_FOUND);
        DocumentVersion v = t.getVersion();
        if (!v.isFinalized() || v.getStorageKey() == null) throw new NotFoundException(NOT_FOUND);
        try {
            ensureStored(v);
            t.setUsedAt(Instant.now());
            tokenRepository.save(t);
            auditService.record(AuditService.ACTOR_USER, t.getCreatedBy() == null ? null : t.getCreatedBy().getId(), "DOCUMENT_DOWNLOADED", AuditService.OUTCOME_SUCCESS, null, "Document", d.getId().toString(), ip, ua);
            InputStream in = storageService.load(v.getStorageKey());
            return new LoadedDocument(v.getFileName(), v.getContentType(), in);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new NotFoundException(NOT_FOUND);
        }
    }

    @Transactional
    public DocumentView updateMetadata(AuthenticatedUser actor, UUID documentId, MetadataRequest req, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        if (req.title() != null && !req.title().isBlank()) d.setTitle(req.title().trim());
        if (req.category() != null) d.setCategory(req.category());
        if (req.description() != null) d.setDescription(normalizeOptional(req.description()));
        if (req.tags() != null) d.setTags(writeTags(req.tags()));
        if (req.confidentiality() != null && !req.confidentiality().isBlank()) d.setConfidentiality(parseConf(req.confidentiality()));
        if (req.relatedEntityType() != null) d.setRelatedEntityType(normalizeOptional(req.relatedEntityType()));
        if (req.relatedEntityId() != null) d.setRelatedEntityId(req.relatedEntityId());
        documentRepository.save(d);
        audit(actor, "DOCUMENT_METADATA_UPDATED", d.getId().toString(), ip, ua);
        return toView(d);
    }

    @Transactional
    public DocumentView archive(AuthenticatedUser actor, UUID documentId, ReasonRequest req, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        d.setStatus(DocumentStatus.ARCHIVED);
        d.setArchivedReason(req == null ? null : req.reason());
        documentRepository.save(d);
        audit(actor, "DOCUMENT_ARCHIVED", d.getId().toString(), ip, ua);
        return toView(d);
    }

    @Transactional
    public DocumentView restore(AuthenticatedUser actor, UUID documentId, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        if (d.getStatus() != DocumentStatus.ARCHIVED) throw new ApiException(ErrorCode.CONFLICT, "Seul un document archive peut etre restaure");
        d.setStatus(DocumentStatus.ACTIVE);
        d.setArchivedReason(null);
        documentRepository.save(d);
        audit(actor, "DOCUMENT_RESTORED", d.getId().toString(), ip, ua);
        return toView(d);
    }

    @Transactional
    public void deleteLogical(AuthenticatedUser actor, UUID documentId, String ip, String ua) {
        Document d = requireDocument(actor, documentId);
        if (d.getStatus() == DocumentStatus.DELETED) return;
        requireDeletable(actor, d);
        d.setStatus(DocumentStatus.DELETED);
        documentRepository.save(d);
        audit(actor, "DOCUMENT_DELETED_LOGICAL", d.getId().toString(), ip, ua);
    }

    /**
     * B37 : document:delete supprime tout document ; sans ce droit, l'auteur peut retirer
     * son brouillon dont l'envoi n'a pas abouti (il ne restait sinon jamais en DRAFT).
     */
    private void requireDeletable(AuthenticatedUser actor, Document d) {
        if (permissionEvaluator.hasPermission(actor.userId(), "document:delete")) return;
        boolean ownDraft = d.getStatus() == DocumentStatus.DRAFT
                && d.getOwner() != null && d.getOwner().getId().equals(actor.userId());
        if (!ownDraft) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "Droit requis : document:delete");
        }
    }

    @Transactional(readOnly = true)
    public VersionView integrity(AuthenticatedUser actor, UUID documentId) {
        Document d = requireDocument(actor, documentId);
        DocumentVersion v = latestVersion(d.getId());
        if (!v.isFinalized() || v.getStorageKey() == null || v.getSha256() == null) {
            throw new ApiException(ErrorCode.BAD_REQUEST, "Version non finalisee");
        }
        String computed = computeSha256(v.getStorageKey());
        if (!computed.equalsIgnoreCase(v.getSha256())) {
            throw new ApiException(ErrorCode.CONFLICT, "Empreinte SHA-256 invalide");
        }
        return toVersionView(v);
    }

    public record LoadedDocument(String fileName, String contentType, InputStream content) {}

    private Document requireDocument(AuthenticatedUser actor, UUID documentId) {
        User user = currentUser(actor);
        Document d = documentRepository.findById(documentId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (d.getStatus() == DocumentStatus.DELETED) throw new NotFoundException(NOT_FOUND);
        if (d.getOrganization() != null && !d.getOrganization().getId().equals(user.getOrganization().getId())) {
            throw new NotFoundException(NOT_FOUND);
        }
        if (d.getProject() != null) {
            requireSameOrganization(user, d.getProject());
            try {
                scopeGuard.requireProject(actor.userId(), d.getProject().getId());
            } catch (RuntimeException ex) {
                // Masquer l'existence d'une ressource hors perimetre.
                throw new NotFoundException(NOT_FOUND);
            }
        }
        requireSensitiveAccess(actor, d);
        return d;
    }

    private void requireSensitiveAccess(AuthenticatedUser actor, Document d) {
        if ((d.getConfidentiality() == DocumentConfidentiality.CONFIDENTIAL || d.getConfidentiality() == DocumentConfidentiality.RESTRICTED)
                && !permissionEvaluator.hasPermission(actor.userId(), "document:read_sensitive")) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "Document sensible");
        }
    }

    private void requireOwnerOrManager(AuthenticatedUser actor, Document d, DocumentVersion v) {
        if (v.getCreatedBy() != null && actor.userId().equals(v.getCreatedBy().getId())) return;
        if (d.getOwner() != null && actor.userId().equals(d.getOwner().getId())) return;
        if (permissionEvaluator.hasPermission(actor.userId(), "document:update")) return;
        throw new ApiException(ErrorCode.ACCESS_DENIED, "Seul le proprietaire ou un gestionnaire autorise peut modifier ce document");
    }

    private User currentUser(AuthenticatedUser actor) {
        return userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private void requireSameOrganization(User user, ProjectRef project) {
        if (project.getOrganization() == null || user.getOrganization() == null
                || !project.getOrganization().getId().equals(user.getOrganization().getId())) {
            throw new NotFoundException(NOT_FOUND);
        }
    }

    private DocumentVersion latestVersion(UUID documentId) {
        return versionRepository.findTopByDocumentIdOrderByVersionNumberDesc(documentId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private List<String> readTags(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            String v = json.trim();
            if (!v.startsWith("[") || !v.endsWith("]")) return List.of();
            v = v.substring(1, v.length() - 1).trim();
            if (v.isEmpty()) return List.of();
            List<String> out = new ArrayList<>();
            for (String part : v.split(",")) {
                String t = part.trim();
                if (t.startsWith("\"") && t.endsWith("\"") && t.length() >= 2) t = t.substring(1, t.length() - 1);
                if (!t.isBlank()) out.add(t);
            }
            return out;
        } catch (Exception e) {
            return List.of();
        }
    }

        private String writeTags(List<String> tags) {
        if (tags == null) return "[]";
        List<String> cleaned = tags.stream().filter(t -> t != null && !t.isBlank())
                .map(t -> t.trim().toLowerCase(Locale.ROOT))
                .distinct().toList();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < cleaned.size(); i++) {
            if (i > 0) sb.append(',');
            String val = cleaned.get(i).replace("\\", "\\\\").replace("\"", "\\\"");
            sb.append('"').append(val).append('"');
        }
        sb.append(']');
        return sb.toString();
    }

private DocumentView toView(Document d) {
        DocumentVersion v = d.getCurrentVersion();
        return new DocumentView(
                d.getId(),
                d.getProject() == null ? null : d.getProject().getId(),
                d.getOrganization() == null ? null : d.getOrganization().getId(),
                d.getOwner() == null ? null : d.getOwner().getId(),
                d.getTitle(),
                d.getCategory(),
                d.getDescription(),
                readTags(d.getTags()),
                d.getConfidentiality().name(),
                d.getRelatedEntityType(),
                d.getRelatedEntityId(),
                d.getStatus().name(),
                v == null ? null : v.getId(),
                v == null ? null : v.getVersionNumber(),
                v == null ? null : v.getFileName(),
                v == null ? null : v.getContentType(),
                v == null ? null : v.getSizeBytes(),
                v == null ? null : v.getSha256(),
                d.getAntivirusStatus() == null ? null : d.getAntivirusStatus().name(),
                d.getStorageProvider(),
                d.getCreatedAt(),
                d.getUpdatedAt());
    }

    private VersionView toVersionView(DocumentVersion v) {
        return new VersionView(v.getId(), v.getVersionNumber(), v.getFileName(), v.getContentType(), v.getSizeBytes(), v.getSha256(), v.isFinalized(), v.getAntivirusStatus().name(), v.getCreatedAt());
    }

    private static DocumentConfidentiality parseConf(String v) {
        if (v == null || v.isBlank()) return DocumentConfidentiality.PROJECT;
        try { return DocumentConfidentiality.valueOf(v.trim().toUpperCase(Locale.ROOT)); }
        catch (Exception e) { throw new ValidationException("confidentiality", "invalide"); }
    }

    private static ValidatedFile validateFile(String fileName, String contentType, Long size) {
        if (fileName == null || fileName.isBlank()) throw new ValidationException("fileName", "requis");
        if (contentType == null || contentType.isBlank()) throw new ValidationException("contentType", "requis");
        if (size == null || size <= 0 || size > MAX_SIZE) throw new ValidationException("sizeBytes", "invalide");
        String safeName = normalizeFileName(fileName);
        String lower = safeName.toLowerCase(Locale.ROOT);
        String extension = extensionOf(lower);
        if (!ALLOWED_EXTENSIONS.contains(extension)) throw new ValidationException("fileName", "extension non autorisee");
        String normalizedContentType = contentType.trim().toLowerCase(Locale.ROOT);
        Set<String> allowedMimes = MIME_BY_EXT.getOrDefault(extension, Set.of());
        if (!allowedMimes.contains(normalizedContentType)) throw new ValidationException("contentType", "type MIME non autorise pour cette extension");
        return new ValidatedFile(safeName, normalizedContentType);
    }

    private static String normalizeFileName(String fileName) {
        String name = fileName.trim();
        if (name.contains("..") || name.contains("/") || name.contains("\\")) {
            throw new ValidationException("fileName", "nom de fichier invalide");
        }
        name = name.replaceAll("[\\r\\n\\t]", "");
        if (name.isBlank() || name.length() > 255) throw new ValidationException("fileName", "nom de fichier invalide");
        return name;
    }

    private static String extensionOf(String lowerName) {
        int idx = lowerName.lastIndexOf('.');
        if (idx < 0 || idx == lowerName.length() - 1) throw new ValidationException("fileName", "extension non autorisee");
        return lowerName.substring(idx);
    }

    private static String normalizeOptional(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String storageKey(Document d, DocumentVersion v) {
        return "doc-" + d.getId() + "/v" + v.getVersionNumber() + "-" + UUID.randomUUID();
    }

    private void ensureStored(DocumentVersion v) {
        if (v.getStorageKey() == null) throw new NotFoundException(NOT_FOUND);
        try {
            if (!storageService.exists(v.getStorageKey())) throw new NotFoundException(NOT_FOUND);
        } catch (NotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new NotFoundException(NOT_FOUND);
        }
    }

    private long safeSize(String storageKey) {
        try { return storageService.size(storageKey); } catch (Exception e) { return -1L; }
    }

    private String computeSha256(String storageKey) {
        try (InputStream in = storageService.load(storageKey)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) md.update(buf, 0, r);
            return HexFormat.of().formatHex(md.digest());
        } catch (Exception e) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "Echec calcul empreinte");
        }
    }

    private AntivirusStatus resolveAntivirusStatus() {
        // NoOp par defaut : aucun scan antivirus reel n'est execute.
        // Ce mode n'est PAS adapte a une production exigeant une analyse antivirus reelle.
        // Configurer app.document.antivirus=CLEAN uniquement avec un scanner externe valide.
        return switch (antivirusMode) {
            case "CLEAN" -> AntivirusStatus.CLEAN;
            case "INFECTED" -> AntivirusStatus.INFECTED;
            case "FAILED" -> AntivirusStatus.FAILED;
            case "PENDING" -> AntivirusStatus.PENDING;
            case "SKIPPED", "NOOP", "DISABLED", "DISABLED_NOOP" -> AntivirusStatus.SKIPPED;
            default -> AntivirusStatus.SKIPPED;
        };
    }

    private boolean isSafePreviewType(Document d) {
        DocumentVersion v = d.getCurrentVersion();
        if (v == null || v.getContentType() == null) return false;
        return PREVIEW_CONTENT_TYPES.contains(v.getContentType().toLowerCase(Locale.ROOT));
    }

    private void audit(AuthenticatedUser actor, String action, String entityId, String ip, String ua) {
        auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null, "Document", entityId, ip, ua);
    }

    private static boolean safeEq(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private record ValidatedFile(String safeName, String contentType) {}
}
