// DTO CriterionRequest du module M7.
package com.ong.se.evaluation.api.dto;
import jakarta.validation.constraints.NotBlank;
public record CriterionRequest(@NotBlank String criterion, String analysis, String rating) {}
