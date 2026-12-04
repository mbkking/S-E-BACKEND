// DTO ActivityView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
public record ActivityView(UUID id, UUID projectId, UUID subcomponentId, String code, String name, String description, String status,
 LocalDate startDate, LocalDate endDate, BigDecimal quantity, String unit, UUID responsibleId,
 BigDecimal weight, Instant completedAt, String cancelledReason) {}
