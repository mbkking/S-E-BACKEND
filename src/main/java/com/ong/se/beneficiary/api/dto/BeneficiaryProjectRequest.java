// DTO BeneficiaryProjectRequest du module M8.
package com.ong.se.beneficiary.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
public record BeneficiaryProjectRequest(@NotNull UUID projectId, @NotBlank String directIndirect) {}
