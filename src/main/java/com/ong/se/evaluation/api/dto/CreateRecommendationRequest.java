// DTO CreateRecommendationRequest du module M7.
package com.ong.se.evaluation.api.dto;
import java.time.LocalDate; import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
public record CreateRecommendationRequest(String criterion, @NotBlank String title, String description, String priority, UUID ownerId, LocalDate dueDate) {}
