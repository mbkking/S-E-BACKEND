// DTO CreateInterventionRequest du module M8.
package com.ong.se.beneficiary.api.dto;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List; import java.util.UUID;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
public record CreateInterventionRequest(@NotNull UUID projectId, UUID beneficiaryId, UUID householdId, @NotBlank String type, @NotBlank String directIndirect, @NotNull LocalDate occurredAt, BigDecimal quantity, String unit, UUID activityId, List<UUID> evidenceDocumentIds) {}
