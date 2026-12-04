// DTO EvidenceRequest du module M7.
package com.ong.se.evaluation.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.NotNull;
public record EvidenceRequest(@NotNull UUID documentId, String note) {}
