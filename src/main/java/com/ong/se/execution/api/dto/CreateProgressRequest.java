// DTO CreateProgressRequest du module M5.
package com.ong.se.execution.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List; import java.util.UUID;
import jakarta.validation.constraints.DecimalMin; import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.Size;
@Schema(description = "Création avancement activité")
public record CreateProgressRequest(@NotNull @DecimalMin("0.0") BigDecimal quantityCompleted, @Size(max=50) String unit,
        @NotNull LocalDate reportedAt, @Size(max=5000) String comment, List<UUID> evidenceDocumentIds) {}
