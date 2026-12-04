// DTO MitigationView du module M9.
package com.ong.se.risk.api.dto;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
public record MitigationView(UUID id, UUID riskId, String description, UUID ownerId, LocalDate dueDate, String status, Instant createdAt) {}
