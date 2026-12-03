// DTO ExecutionSummaryView du module M5.
package com.ong.se.execution.api.dto;
import java.math.BigDecimal; import java.util.List; import java.util.UUID;
public record ExecutionSummaryView(UUID projectId, long totalActivities, long overdueActivities, BigDecimal averageExecutionRate, List<ActivityExecutionView> activities) {
  public record ActivityExecutionView(UUID activityId, String name, String status, BigDecimal plannedQuantity, BigDecimal completedQuantity, String unit, BigDecimal executionRate, boolean overdue) {}
}
