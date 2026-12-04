// DTO MetricView du module M6.
package com.ong.se.dashboard.api.dto;
import java.math.BigDecimal;
import java.time.Instant;
public record MetricView(String metric, String period, String unit, BigDecimal value, BigDecimal numerator, BigDecimal denominator, String source, Instant updatedAt, String validationStatus, String sourceStatus) {}
