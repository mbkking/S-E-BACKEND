// DTO VillageRequest du referentiel geographique.
package com.ong.se.reference.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
public record VillageRequest(@NotNull UUID communeId, @NotBlank String code, @NotBlank String name, Boolean active) {}
