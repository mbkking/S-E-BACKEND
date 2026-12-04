// DTO AssignRecommendationRequest du module M7.
package com.ong.se.evaluation.api.dto;
import java.time.LocalDate; import java.util.UUID;
import jakarta.validation.constraints.NotNull;
public record AssignRecommendationRequest(@NotNull UUID ownerId, LocalDate dueDate) {}
