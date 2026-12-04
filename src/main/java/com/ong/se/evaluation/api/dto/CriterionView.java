// DTO CriterionView du module M7.
package com.ong.se.evaluation.api.dto;
import java.util.UUID;
public record CriterionView(UUID id, UUID evaluationId, String criterion, String analysis, String rating) {}
