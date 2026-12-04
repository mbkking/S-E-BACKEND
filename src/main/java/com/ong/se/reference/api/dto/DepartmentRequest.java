// DTO DepartmentRequest du referentiel geographique.
package com.ong.se.reference.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
public record DepartmentRequest(@NotNull UUID regionId, @NotBlank String code, @NotBlank String name, Boolean active) {}
