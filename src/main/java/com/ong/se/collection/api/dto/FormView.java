// DTO FormView du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.UUID;
public record FormView(UUID id, UUID projectId, String code, String title, String description, String status, String draftSchemaJson,
 Integer publishedVersionNumber, UUID publishedVersionId, Instant expiresAt, String lifecycleReason, Instant createdAt, Instant updatedAt) {}
