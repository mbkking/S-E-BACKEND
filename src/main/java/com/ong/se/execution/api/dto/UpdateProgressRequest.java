// DTO UpdateProgressRequest du module M5.
package com.ong.se.execution.api.dto;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List; import java.util.UUID;
public record UpdateProgressRequest(BigDecimal quantityCompleted, String unit, LocalDate reportedAt, String comment, List<UUID> evidenceDocumentIds) {}
