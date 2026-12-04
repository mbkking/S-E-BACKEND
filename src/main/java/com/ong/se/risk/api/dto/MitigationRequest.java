// DTO MitigationRequest du module M9.
package com.ong.se.risk.api.dto;
import java.time.LocalDate; import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
public record MitigationRequest(@NotBlank String description, UUID ownerId, LocalDate dueDate, String status) {}
