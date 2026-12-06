// DTO CreateExportRequest du module M6.
package com.ong.se.dashboard.api.dto;
import jakarta.validation.constraints.NotBlank;
/**
 * Demande d'export synchrone MVP. `section` est optionnel (portefeuille par
 * defaut) et permet d'exporter n'importe quelle section du tableau de bord.
 */
public record CreateExportRequest(@NotBlank String format, DashboardFilter filters, String section) {}
