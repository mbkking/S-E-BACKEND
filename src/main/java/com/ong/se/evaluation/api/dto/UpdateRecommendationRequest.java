// DTO UpdateRecommendationRequest du module M7.
package com.ong.se.evaluation.api.dto;
import java.time.LocalDate; import java.util.UUID;
public record UpdateRecommendationRequest(String title, String description, String priority, UUID ownerId, LocalDate dueDate, String status) {}
