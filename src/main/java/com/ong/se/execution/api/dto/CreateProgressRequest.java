// DTO CreateProgressRequest du module M5.
package com.ong.se.execution.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List; import java.util.UUID;
import jakarta.validation.constraints.NotNull;
@Schema(description = "Création avancement activité")
public record CreateProgressRequest(@NotNull BigDecimal quantityCompleted, String unit, @NotNull LocalDate reportedAt, String comment, List<UUID> evidenceDocumentIds) {}
