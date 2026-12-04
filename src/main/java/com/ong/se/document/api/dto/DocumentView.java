// DTO DocumentView du module M10.
package com.ong.se.document.api.dto;
import java.time.Instant; import java.util.UUID;
public record DocumentView(UUID id, UUID projectId, String title, String category, String confidentiality, String relatedEntityType, UUID relatedEntityId, String status, UUID currentVersionId, Instant createdAt) {}
