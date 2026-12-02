// DTO IndicatorView du module M3.
package com.ong.se.indicator.api.dto;
import java.math.BigDecimal; import java.time.Instant; import java.util.UUID;
public record IndicatorView(UUID id, UUID projectId, String code, String title, String definition, String level, String unit,
 BigDecimal baseline, String frequency, String direction, String calculationMethod, String source, boolean active, Instant createdAt, Instant updatedAt, long version) {}
