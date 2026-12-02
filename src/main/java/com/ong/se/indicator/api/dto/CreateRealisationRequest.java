// DTO CreateRealisationRequest du module M3.
package com.ong.se.indicator.api.dto;
import java.math.BigDecimal; import java.time.LocalDate;
import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.Size;
public record CreateRealisationRequest(@NotNull BigDecimal value, LocalDate periodStart, LocalDate periodEnd, @Size(max=255) String source, @Size(max=255) String zoneLabel) {}
