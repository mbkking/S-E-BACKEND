// DTO MitigationView du module M9.
package com.ong.se.risk.api.dto;
import java.math.BigDecimal;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
public record MitigationView(UUID id, UUID riskId, String description, UUID ownerId, LocalDate dueDate, String status, Instant createdAt, BigDecimal budget, Integer progress, String outcome, Instant verifiedAt, UUID verifiedBy) {}
