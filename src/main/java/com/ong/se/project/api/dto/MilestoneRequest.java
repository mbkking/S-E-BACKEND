// DTO MilestoneRequest (A2.3).
package com.ong.se.project.api.dto;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List; import java.util.UUID;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Size;
public record MilestoneRequest(@NotBlank @Size(max=255) String title, LocalDate plannedDate, BigDecimal weight, @Size(max=5000) String deliverable, List<UUID> evidenceDocumentIds) {}
