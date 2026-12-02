// DTO CalendarItemView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.time.LocalDate; import java.util.UUID;
public record CalendarItemView(UUID id, String label, String description, LocalDate startDate, LocalDate endDate, boolean milestone, int sortOrder) {}
