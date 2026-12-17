// DTO RegionRequest du referentiel geographique.
package com.ong.se.reference.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
/** {@code countryId} facultatif : une région peut exister sans pays (imports anciens). */
public record RegionRequest(@NotBlank String code, @NotBlank String name, Boolean active, UUID countryId) {}
