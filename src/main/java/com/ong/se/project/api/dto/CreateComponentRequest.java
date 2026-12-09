// DTO CreateComponentRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.math.BigDecimal; import java.util.UUID;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Size;
public record CreateComponentRequest(@Size(max=50) String code, @NotBlank @Size(max=200) String name, @Size(max=5000) String description, Integer sortOrder, UUID axisId, BigDecimal budget) {}
