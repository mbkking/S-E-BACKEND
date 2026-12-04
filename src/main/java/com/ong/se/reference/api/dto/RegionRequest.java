// DTO RegionRequest du referentiel geographique.
package com.ong.se.reference.api.dto;
import jakarta.validation.constraints.NotBlank;
public record RegionRequest(@NotBlank String code, @NotBlank String name, Boolean active) {}
