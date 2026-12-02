// DTO CreateResultRequest du module M2.
package com.ong.se.logframe.api.dto;
import java.util.Set; import java.util.UUID;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.Size;
public record CreateResultRequest(@NotBlank String level, @Size(max=50) String code, @NotBlank @Size(max=500) String title,
 @Size(max=5000) String description, UUID parentResultId, Set<UUID> indicatorIds, Set<UUID> activityIds) {}
