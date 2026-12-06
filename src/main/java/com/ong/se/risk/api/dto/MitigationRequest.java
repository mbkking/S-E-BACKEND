// DTO MitigationRequest du module M9.
package com.ong.se.risk.api.dto;
import java.math.BigDecimal;
import java.time.LocalDate; import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
public record MitigationRequest(@NotBlank String description, UUID ownerId, LocalDate dueDate, String status, BigDecimal budget, Integer progress, String outcome) {}
