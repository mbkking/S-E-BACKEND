// DTO ExecutionSummaryView du module M5.
package com.ong.se.execution.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ExecutionSummaryView(
        UUID projectId,
        long totalActivities,
        long overdueActivities,
        long blockedActivities,
        long completedActivities,
        BigDecimal averageExecutionRate,
        BigDecimal projectExecutionRate,
        List<ComponentExecutionView> components,
        List<ActivityExecutionView> activities) {

    public record ComponentExecutionView(UUID componentId, String code, String name, long totalActivities,
            BigDecimal plannedQuantity, BigDecimal completedQuantity, BigDecimal executionRate) {}

    public record ActivityExecutionView(UUID activityId, UUID projectId, UUID componentId, UUID subcomponentId,
            String name, String status, UUID responsibleId, UUID zoneId,
            LocalDate plannedStartDate, LocalDate plannedEndDate, LocalDate actualStartDate, LocalDate actualEndDate,
            BigDecimal plannedQuantity, BigDecimal completedQuantity, String unit, BigDecimal executionRate,
            BigDecimal remainingQuantity, boolean overdue, long daysLate, boolean blocked, String blockedReason,
            boolean completionConsistent, long openCorrectiveActions, List<UUID> evidenceDocumentIds) {}
}
