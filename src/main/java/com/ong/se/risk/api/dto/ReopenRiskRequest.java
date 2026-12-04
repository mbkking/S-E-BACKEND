// DTO ReopenRiskRequest du module M9.
package com.ong.se.risk.api.dto;
import jakarta.validation.constraints.NotBlank;
public record ReopenRiskRequest(@NotBlank String motive) {}
