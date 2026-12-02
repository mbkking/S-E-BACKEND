// DTO ReplaceCalendarRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.time.LocalDate; import java.util.List;
import jakarta.validation.Valid; import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Size;
public record ReplaceCalendarRequest(@Valid List<ItemInput> items) {
 public record ItemInput(@NotBlank @Size(max=200) String label, @Size(max=5000) String description, LocalDate startDate, LocalDate endDate, Boolean milestone, Integer sortOrder) {}
}
