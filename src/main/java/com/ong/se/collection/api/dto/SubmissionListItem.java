// DTO SubmissionListItem du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.UUID;
public record SubmissionListItem(UUID id, UUID projectId, UUID formId, UUID formVersionId, UUID clientUuid, UUID assignedTo, String status, Instant createdAt, Instant submittedAt) {}
