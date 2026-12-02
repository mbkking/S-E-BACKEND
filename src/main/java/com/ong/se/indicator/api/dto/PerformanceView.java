// DTO PerformanceView du module M3.
package com.ong.se.indicator.api.dto;
import java.math.BigDecimal; import java.util.UUID;
public record PerformanceView(UUID indicatorId, String period, BigDecimal validatedRealisation, BigDecimal target, BigDecimal achievementRate, BigDecimal gap, String status) {}
