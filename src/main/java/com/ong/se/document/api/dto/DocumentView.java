// DTO DocumentView du module M10.
package com.ong.se.document.api.dto;
import java.time.Instant; import java.util.List; import java.util.UUID;
public record DocumentView(UUID id, UUID projectId, UUID organizationId, UUID ownerId, String title, String category, String description, List<String> tags, String confidentiality, String relatedEntityType, UUID relatedEntityId, String status, UUID currentVersionId, Integer currentVersionNumber, String fileName, String contentType, Long sizeBytes, String sha256, String antivirusStatus, String storageProvider, Instant createdAt, Instant updatedAt) {}
