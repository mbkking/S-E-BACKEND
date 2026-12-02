// DTO AssignProjectTeamRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.time.LocalDate; import java.util.UUID;
import jakarta.validation.constraints.NotNull;
public record AssignProjectTeamRequest(@NotNull UUID userId, String roleLabel, UUID zoneId, LocalDate startDate, LocalDate endDate) {}
