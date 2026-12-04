// DTO QuestionView du module M7.
package com.ong.se.evaluation.api.dto;
import java.util.UUID;
public record QuestionView(UUID id, UUID evaluationId, String questionText, String criterion) {}
