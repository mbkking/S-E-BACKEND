// DTO AttachmentInitRequest du module M4.
package com.ong.se.collection.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.Size;
public record AttachmentInitRequest(@Size(max=255) String filename, @Size(max=100) String contentType,
 Long sizeBytes, @Size(max=64) String sha256, UUID submissionId, UUID clientUuid) {}
