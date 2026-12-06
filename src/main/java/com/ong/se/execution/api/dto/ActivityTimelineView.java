// DTO ActivityTimelineView du module M5 : jalons, dates prevues/reelles et avancements.
package com.ong.se.execution.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ActivityTimelineView(UUID activityId, String name, String status, LocalDate plannedStartDate,
        LocalDate plannedEndDate, LocalDate actualStartDate, LocalDate actualEndDate, long daysLate, boolean overdue,
        boolean blocked, String blockedReason, BigDecimal executionRate, List<MilestoneItem> milestones,
        List<ProgressView> progress) {

    public record MilestoneItem(UUID id, String title, LocalDate plannedDate, BigDecimal weight, String deliverable,
            java.time.Instant completedAt, String completedComment, List<UUID> evidenceDocumentIds, boolean active) {}
}
