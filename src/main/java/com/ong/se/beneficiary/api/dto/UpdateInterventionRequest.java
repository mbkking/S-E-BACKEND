// DTO UpdateInterventionRequest du module M8.
package com.ong.se.beneficiary.api.dto;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List; import java.util.UUID;
public record UpdateInterventionRequest(String type, String directIndirect, LocalDate occurredAt, BigDecimal quantity, String unit, String status, List<UUID> evidenceDocumentIds) {}
