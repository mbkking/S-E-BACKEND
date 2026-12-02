// DTO CreateFormRequest du module M4.
package com.ong.se.collection.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.Size;
public record CreateFormRequest(@NotNull UUID projectId, @NotBlank @Size(max=80) String code, @NotBlank @Size(max=255) String title, @Size(max=5000) String description) {}
