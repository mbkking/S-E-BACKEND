// DTO AssessmentRequest du module M9.
package com.ong.se.risk.api.dto;
import java.time.Instant;
import jakarta.validation.constraints.Max; import jakarta.validation.constraints.Min;
public record AssessmentRequest(@Min(1) @Max(5) int probability, @Min(1) @Max(5) int impact, String status, String comment, String type, Instant nextReviewAt) {}
