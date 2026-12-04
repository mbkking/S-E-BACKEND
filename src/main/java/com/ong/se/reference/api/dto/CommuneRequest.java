// DTO CommuneRequest du referentiel geographique.
package com.ong.se.reference.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
public record CommuneRequest(@NotNull UUID departmentId, @NotBlank String code, @NotBlank String name, Boolean active) {}
