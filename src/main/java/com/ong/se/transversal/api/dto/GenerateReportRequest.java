// DTO GenerateReportRequest du module M11.
package com.ong.se.transversal.api.dto;
import java.time.LocalDate; import java.util.Map; import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
public record GenerateReportRequest(@NotBlank String type, UUID projectId, Map<String,Object> filters, LocalDate periodStart, LocalDate periodEnd, @NotBlank String format) {}
