// DTO VarianceView du module M5 : ecarts, retards et activites non atteintes.
package com.ong.se.execution.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record VarianceView(UUID projectId, long totalActivities, long lateActivities, long blockedActivities,
        long notAchievedActivities, BigDecimal projectExecutionRate, List<VarianceItem> items) {

    public record VarianceItem(UUID activityId, String name, String status, UUID responsibleId, UUID zoneId,
            LocalDate plannedStartDate, LocalDate plannedEndDate, LocalDate actualStartDate, LocalDate actualEndDate,
            BigDecimal plannedQuantity, BigDecimal completedQuantity, String unit, BigDecimal executionRate,
            BigDecimal quantityGap, long daysLate, boolean overdue, boolean blocked, String blockedReason,
            boolean notAchieved, List<UUID> correctiveActionIds, List<String> causes) {}
}
