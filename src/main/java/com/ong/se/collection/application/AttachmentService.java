// Service applicatif M4 : transfert reel, finalisation et telechargement des pieces jointes.
package com.ong.se.collection.application;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.collection.api.dto.AttachmentCompleteRequest;
import com.ong.se.collection.api.dto.AttachmentInitRequest;
import com.ong.se.collection.api.dto.AttachmentView;
import com.ong.se.collection.domain.AttachmentEntity;
import com.ong.se.collection.domain.SubmissionEntity;
import com.ong.se.collection.infrastructure.AttachmentRepository;
import com.ong.se.collection.infrastructure.SubmissionRepository;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.document.application.ObjectStorageService;
import com.ong.se.identity.infrastructure.persistence.UserRepository;

@Service
public class AttachmentService {
    private static final Logger log = LoggerFactory.getLogger(AttachmentService.class);
    private static final String NOT_FOUND = "Pièce jointe introuvable.";
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/heic",
            "application/pdf", "text/csv", "text/plain",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "video/mp4", "audio/mp4", "audio/mpeg");
    private static final Map<String, String> EXTENSION_TYPES = Map.ofEntries(
            Map.entry("jpg", "image/jpeg"), Map.entry("jpeg", "image/jpeg"), Map.entry("png", "image/png"),
            Map.entry("webp", "image/webp"), Map.entry("heic", "image/heic"),
            Map.entry("pdf", "application/pdf"), Map.entry("csv", "text/csv"), Map.entry("txt", "text/plain"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Map.entry("xls", "application/vnd.ms-excel"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("mp4", "video/mp4"), Map.entry("m4a", "audio/mp4"), Map.entry("mp3", "audio/mpeg"));

    private final AttachmentRepository attachmentRepository;
    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;
    private final ObjectStorageService storageService;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;
    private final long chunkSize;
    private final long maxSize;
    private final long abandonedTtlHours;

    public AttachmentService(AttachmentRepository attachmentRepository, SubmissionRepository submissionRepository,
                             UserRepository userRepository, ObjectStorageService storageService, ScopeGuard scopeGuard,
                             AuditService auditService,
                             @Value("${app.attachments.chunk-size:1048576}") long chunkSize,
                             @Value("${app.attachments.max-size:20971520}") long maxSize,
                             @Value("${app.attachments.abandoned-ttl-hours:24}") long abandonedTtlHours) {
        this.attachmentRepository = attachmentRepository;
        this.submissionRepository = submissionRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.scopeGuard = scopeGuard;
        this.auditService = auditService;
        this.chunkSize = Math.max(64 * 1024, chunkSize);
        this.maxSize = Math.max(this.chunkSize, maxSize);
        this.abandonedTtlHours = Math.max(1, abandonedTtlHours);
    }

    @Transactional
    public Map<String, Object> init(AuthenticatedUser actor, AttachmentInitRequest req, String ip, String ua) {
        if (req == null || req.filename() == null || req.filename().isBlank())
            throw new ValidationException("filename", "requis");
        String filename = req.filename().trim();
        String contentType = normalizeContentType(filename, req.contentType());
        if (req.sizeBytes() != null && (req.sizeBytes() <= 0 || req.sizeBytes() > maxSize))
            throw new ValidationException("sizeBytes", "taille invalide (max " + maxSize + " octets)");
        SubmissionEntity submission = null;
        if (req.submissionId() != null) {
            submission = submissionRepository.findById(req.submissionId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
            scopeGuard.requireProject(actor.userId(), submission.getProject().getId());
            if (submission.getCreatedBy() == null || !submission.getCreatedBy().getId().equals(actor.userId())) {
                // Un validateur/agent du projet peut joindre un justificatif a une collecte existante.
                if (submission.getAssignedTo() == null || !submission.getAssignedTo().getId().equals(actor.userId()))
                    throw new NotFoundException(NOT_FOUND);
            }
        }
        // Idempotence d'initialisation pour un meme clientUuid sur une meme collecte.
        if (submission != null && req.clientUuid() != null) {
            Optional<AttachmentEntity> existing = attachmentRepository.findBySubmissionIdAndClientUuid(submission.getId(), req.clientUuid());
            if (existing.isPresent()) return initView(existing.get());
        }
        AttachmentEntity a = new AttachmentEntity(req.clientUuid());
        a.setFilename(filename);
        a.setContentType(contentType);
        a.setSizeBytes(req.sizeBytes());
        a.setSha256(req.sha256() == null ? null : req.sha256().trim().toLowerCase(Locale.ROOT));
        a.setSubmission(submission);
        a.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        a.setExpiresAt(Instant.now().plus(abandonedTtlHours, ChronoUnit.HOURS));
        attachmentRepository.save(a);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "ATTACHMENT_UPLOAD_INITIALIZED", AuditService.OUTCOME_SUCCESS, null, "ATTACHMENT", a.getId().toString(), null, null, ip, ua);
        return initView(a);
    }

    private Map<String, Object> initView(AttachmentEntity a) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("attachmentId", a.getId());
        out.put("status", a.getStatus());
        out.put("filename", a.getFilename());
        out.put("contentType", a.getContentType());
        out.put("chunkSize", chunkSize);
        out.put("maxSizeBytes", maxSize);
        out.put("uploadUrl", "/api/v1/attachments/" + a.getId() + "/chunks/{chunkNo}");
        out.put("completeUrl", "/api/v1/attachments/" + a.getId() + "/complete");
        out.put("downloadUrl", "/api/v1/attachments/" + a.getId() + "/download");
        out.put("expiresAt", a.getExpiresAt());
        return out;
    }

    @Transactional
    public Map<String, Object> uploadChunk(AuthenticatedUser actor, UUID attachmentId, int chunkNo, byte[] content, String ip, String ua) {
        if (chunkNo < 0 || chunkNo > 10000) throw new ValidationException("chunkNo", "invalide");
        if (content == null || content.length == 0) throw new ValidationException("content", "fragment vide");
        if (content.length > chunkSize * 2L) throw new ValidationException("content", "fragment trop volumineux (max " + (chunkSize * 2) + " octets)");
        AttachmentEntity a = requireOwnedAttachment(actor, attachmentId);
        if ("UPLOADED".equals(a.getStatus())) throw new ConflictException("Pièce jointe déjà finalisée.");
        long already = uploadedBytes(a);
        if (already + content.length > maxSize) throw new ApiException(ErrorCode.PAYLOAD_TOO_LARGE, "La pièce jointe dépasse la taille maximale autorisée.");
        String key = chunkKey(a.getId(), chunkNo);
        try { storageService.store(key, new ByteArrayInputStream(content), content.length); }
        catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Échec du stockage du fragment."); }
        a.setChunkCount(Math.max(a.getChunkCount(), chunkNo + 1));
        a.setStatus("UPLOADING");
        a.setExpiresAt(Instant.now().plus(abandonedTtlHours, ChronoUnit.HOURS));
        attachmentRepository.save(a);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("attachmentId", a.getId());
        out.put("chunkNo", chunkNo);
        out.put("receivedBytes", content.length);
        out.put("totalChunks", a.getChunkCount());
        out.put("uploadedBytes", uploadedBytes(a));
        out.put("status", a.getStatus());
        return out;
    }

    @Transactional
    public AttachmentView complete(AuthenticatedUser actor, UUID attachmentId, AttachmentCompleteRequest req, String ip, String ua) {
        AttachmentEntity a = requireOwnedAttachment(actor, attachmentId);
        if ("UPLOADED".equals(a.getStatus())) return toView(a);
        if (a.getChunkCount() <= 0) throw new ValidationException("chunks", "aucun fragment reçu");
        for (int i = 0; i < a.getChunkCount(); i++) {
            try { if (!storageService.exists(chunkKey(a.getId(), i))) throw new ValidationException("chunks", "fragment manquant: " + i); }
            catch (ValidationException e) { throw e; }
            catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Échec de vérification des fragments."); }
        }
        String finalKey = contentKey(a.getId());
        try { if (storageService.exists(finalKey)) storageService.delete(finalKey); }
        catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Échec de préparation du stockage."); }
        MessageDigest digest;
        try { digest = MessageDigest.getInstance("SHA-256"); }
        catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Échec d'initialisation de l'empreinte."); }
        long total;
        try {
            for (int i = 0; i < a.getChunkCount(); i++) {
                try (InputStream in = storageService.load(chunkKey(a.getId(), i));
                     DigestInputStream dis = new DigestInputStream(in, digest)) {
                    storageService.append(finalKey, dis);
                }
            }
            total = storageService.size(finalKey);
        } catch (Exception e) {
            safeDelete(finalKey);
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "Échec de l'assemblage des fragments.");
        }
        if (total <= 0 || total > maxSize) {
            safeDelete(finalKey);
            throw new ApiException(ErrorCode.PAYLOAD_TOO_LARGE, "La pièce jointe dépasse la taille maximale autorisée.");
        }
        String sha = HexFormat.of().formatHex(digest.digest());
        if (req != null && req.sha256() != null && !req.sha256().isBlank() && !req.sha256().trim().equalsIgnoreCase(sha)) {
            safeDelete(finalKey);
            throw new ConflictException("Empreinte SHA-256 invalide : fichier corrompu ou altéré.");
        }
        if (req != null && req.sizeBytes() != null && req.sizeBytes() > 0 && req.sizeBytes() != total) {
            safeDelete(finalKey);
            throw new ConflictException("Taille déclarée incohérente avec le contenu reçu.");
        }
        a.setStorageKey(finalKey);
        a.setSha256(sha);
        a.setSizeBytes(total);
        a.setStatus("UPLOADED");
        a.setFinalizedAt(Instant.now());
        a.setExpiresAt(null);
        attachmentRepository.save(a);
        for (int i = 0; i < a.getChunkCount(); i++) safeDelete(chunkKey(a.getId(), i));
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "ATTACHMENT_UPLOADED", AuditService.OUTCOME_SUCCESS, null, "ATTACHMENT", a.getId().toString(), null, null, ip, ua);
        return toView(a);
    }

    @Transactional(readOnly = true)
    public AttachmentView get(AuthenticatedUser actor, UUID attachmentId) {
        return toView(requireReadableAttachment(actor, attachmentId));
    }

    @Transactional(readOnly = true)
    public List<AttachmentView> listForSubmission(AuthenticatedUser actor, UUID submissionId) {
        SubmissionEntity submission = submissionRepository.findById(submissionId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), submission.getProject().getId());
        return attachmentRepository.findBySubmissionIdOrderByCreatedAtAsc(submissionId).stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public LoadedAttachment download(AuthenticatedUser actor, UUID attachmentId) {
        AttachmentEntity a = requireReadableAttachment(actor, attachmentId);
        if (!"UPLOADED".equals(a.getStatus()) || a.getStorageKey() == null)
            throw new ConflictException("Pièce jointe non finalisée.");
        try {
            InputStream in = storageService.load(a.getStorageKey());
            return new LoadedAttachment(a.getFilename(), a.getContentType(), a.getSizeBytes(), in);
        } catch (Exception e) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "Échec de lecture de la pièce jointe.");
        }
    }

    @Transactional
    public void delete(AuthenticatedUser actor, UUID attachmentId, String ip, String ua) {
        AttachmentEntity a = requireOwnedAttachment(actor, attachmentId);
        purgeContent(a);
        a.setStatus("REJECTED");
        a.setStorageKey(null);
        a.setExpiresAt(null);
        attachmentRepository.save(a);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "ATTACHMENT_DELETED", AuditService.OUTCOME_SUCCESS, null, "ATTACHMENT", a.getId().toString(), null, null, ip, ua);
    }

    /** Nettoyage periodique des fragments abandonnes (cadrage M4 : nettoyage des uploads non finalises). */
    @Scheduled(fixedDelayString = "${app.attachments.cleanup-interval-ms:3600000}", initialDelayString = "${app.attachments.cleanup-initial-delay-ms:600000}")
    @Transactional
    public void cleanupAbandoned() {
        Instant cutoff = Instant.now().minus(abandonedTtlHours, ChronoUnit.HOURS);
        List<AttachmentEntity> abandoned = attachmentRepository.findByStatusInAndCreatedAtBefore(List.of("PENDING", "UPLOADING"), cutoff);
        for (AttachmentEntity a : abandoned) {
            try {
                purgeContent(a);
                a.setStatus("REJECTED");
                a.setStorageKey(null);
                a.setExpiresAt(null);
                attachmentRepository.save(a);
            } catch (Exception e) {
                log.warn("Nettoyage piece jointe abandonnee impossible [{}]", a.getId(), e);
            }
        }
        if (!abandoned.isEmpty()) log.info("Pieces jointes abandonnees nettoyees: {}", abandoned.size());
    }

    private AttachmentEntity requireOwnedAttachment(AuthenticatedUser actor, UUID attachmentId) {
        AttachmentEntity a = attachmentRepository.findById(attachmentId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (a.getCreatedBy() == null || actor == null || !a.getCreatedBy().getId().equals(actor.userId()))
            throw new NotFoundException(NOT_FOUND);
        return a;
    }

    private AttachmentEntity requireReadableAttachment(AuthenticatedUser actor, UUID attachmentId) {
        AttachmentEntity a = attachmentRepository.findById(attachmentId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (a.getCreatedBy() != null && actor != null && a.getCreatedBy().getId().equals(actor.userId())) return a;
        if (a.getSubmission() != null) {
            scopeGuard.requireProject(actor.userId(), a.getSubmission().getProject().getId());
            return a;
        }
        throw new NotFoundException(NOT_FOUND);
    }

    private long uploadedBytes(AttachmentEntity a) {
        long total = 0;
        for (int i = 0; i < a.getChunkCount(); i++) {
            try { total += storageService.size(chunkKey(a.getId(), i)); } catch (Exception ignored) { }
        }
        return total;
    }

    private void purgeContent(AttachmentEntity a) {
        for (int i = 0; i < a.getChunkCount(); i++) safeDelete(chunkKey(a.getId(), i));
        if (a.getStorageKey() != null) safeDelete(a.getStorageKey());
    }

    private void safeDelete(String key) {
        try { if (storageService.exists(key)) storageService.delete(key); } catch (Exception ignored) { }
    }

    private static String chunkKey(UUID id, int chunkNo) { return "m4-attachments/" + id + "/chunks/" + chunkNo; }
    private static String contentKey(UUID id) { return "m4-attachments/" + id + "/content"; }

    private String normalizeContentType(String filename, String contentType) {
        int dot = filename.lastIndexOf('.');
        String ext = dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
        String expected = EXTENSION_TYPES.get(ext);
        if (expected == null) throw new ValidationException("filename", "extension non autorisée");
        if (contentType == null || contentType.isBlank() || "application/octet-stream".equalsIgnoreCase(contentType)) return expected;
        String normalized = contentType.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_CONTENT_TYPES.contains(normalized)) throw new ValidationException("contentType", "type de contenu non autorisé");
        // Le type declare doit rester coherent avec l'extension (anti-usurpation simple).
        if (!normalized.equals(expected) && !(normalized.startsWith("image/") && expected.startsWith("image/")))
            throw new ValidationException("contentType", "type de contenu incohérent avec l'extension");
        return normalized;
    }

    private AttachmentView toView(AttachmentEntity a) {
        return new AttachmentView(a.getId(), a.getSubmission() == null ? null : a.getSubmission().getId(), a.getClientUuid(),
                a.getFilename(), a.getContentType(), a.getSizeBytes(), a.getSha256(), a.getStatus(), a.getChunkCount(),
                a.getCreatedAt(), a.getFinalizedAt(), a.getExpiresAt());
    }

    public record LoadedAttachment(String filename, String contentType, Long sizeBytes, InputStream content) {}
}
