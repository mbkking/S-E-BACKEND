// DTO CreateExportRequest du module M6.
package com.ong.se.dashboard.api.dto;
import jakarta.validation.constraints.NotBlank;
public record CreateExportRequest(@NotBlank String format, DashboardFilter filters) {}
