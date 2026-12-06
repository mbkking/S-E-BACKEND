// DTO UpdateCorrectiveActionRequest du module M5.
package com.ong.se.execution.api.dto;

import java.time.LocalDate; import java.util.List; import java.util.UUID;
public record UpdateCorrectiveActionRequest(String reason, String cause, String actionDescription, UUID ownerId,
        LocalDate dueDate, String priority, String status, UUID riskId, UUID recommendationId,
        List<UUID> evidenceDocumentIds) {}
