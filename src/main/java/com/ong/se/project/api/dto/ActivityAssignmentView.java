// DTO ActivityAssignmentView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.time.LocalDate; import java.util.UUID;
public record ActivityAssignmentView(UUID id, UUID activityId, UUID userId, String roleLabel, UUID zoneId, LocalDate startDate, LocalDate endDate, boolean active) {}
