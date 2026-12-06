// DTO CorrectiveActionProgressRequest du module M5.
package com.ong.se.execution.api.dto;

import java.util.List; import java.util.UUID;
import jakarta.validation.constraints.Max; import jakarta.validation.constraints.Min;
public record CorrectiveActionProgressRequest(String progressComment, @Min(0) @Max(100) Integer progressPercent,
        String status, List<UUID> evidenceDocumentIds) {}
