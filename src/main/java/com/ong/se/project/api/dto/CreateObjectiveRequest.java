// DTO CreateObjectiveRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Size;
public record CreateObjectiveRequest(@NotBlank String type, @NotBlank @Size(max=5000) String text, Integer sortOrder) {}
