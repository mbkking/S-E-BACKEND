// DTO AttachmentView du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.UUID;
public record AttachmentView(UUID id, UUID submissionId, UUID clientUuid, String filename, String contentType, Long sizeBytes,
 String sha256, String status, int chunkCount, Instant createdAt, Instant finalizedAt, Instant expiresAt) {}
