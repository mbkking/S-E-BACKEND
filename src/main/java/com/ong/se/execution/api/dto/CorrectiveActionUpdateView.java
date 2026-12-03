// DTO CorrectiveActionUpdateView du module M5.
package com.ong.se.execution.api.dto;
import java.time.Instant; import java.util.UUID;
public record CorrectiveActionUpdateView(UUID id, String progressComment, Integer progressPercent, String status, UUID createdBy, Instant createdAt) {}
