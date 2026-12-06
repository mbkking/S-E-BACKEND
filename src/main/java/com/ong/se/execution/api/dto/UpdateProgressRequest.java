// DTO UpdateProgressRequest du module M5.
package com.ong.se.execution.api.dto;

import java.math.BigDecimal; import java.time.LocalDate; import java.util.List; import java.util.UUID;
import jakarta.validation.constraints.DecimalMin; import jakarta.validation.constraints.Size;
public record UpdateProgressRequest(@DecimalMin("0.0") BigDecimal quantityCompleted, @Size(max=50) String unit,
        LocalDate reportedAt, @Size(max=5000) String comment, List<UUID> evidenceDocumentIds) {}
