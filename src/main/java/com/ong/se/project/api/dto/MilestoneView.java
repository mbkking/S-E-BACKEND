// DTO MilestoneView (A2.3).
package com.ong.se.project.api.dto;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.List; import java.util.UUID;
public record MilestoneView(UUID id, UUID activityId, String title, LocalDate plannedDate, BigDecimal weight, String deliverable, Instant completedAt, String completedComment, List<UUID> evidenceDocumentIds, boolean active) {}
