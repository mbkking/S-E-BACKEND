// DTO QuestionRequest du module M7.
package com.ong.se.evaluation.api.dto;
import jakarta.validation.constraints.NotBlank;
public record QuestionRequest(@NotBlank String questionText, String criterion) {}
