// DTO CloseRiskRequest du module M9.
package com.ong.se.risk.api.dto;
import jakarta.validation.constraints.NotBlank;
public record CloseRiskRequest(@NotBlank String justification) {}
