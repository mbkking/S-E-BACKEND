// DTO CreateTargetRequest du module M3.
package com.ong.se.indicator.api.dto;
import java.math.BigDecimal; import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
public record CreateTargetRequest(@NotBlank String periodType, @NotNull LocalDate periodStart, @NotNull LocalDate periodEnd, @NotNull BigDecimal targetValue) {}
