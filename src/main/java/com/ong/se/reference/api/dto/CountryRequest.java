// DTO CountryRequest du referentiel geographique.
package com.ong.se.reference.api.dto;
import jakarta.validation.constraints.NotBlank;
public record CountryRequest(@NotBlank String code, @NotBlank String name, Boolean active) {}
