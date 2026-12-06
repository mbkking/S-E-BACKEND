// DTO BeneficiaryHistoryView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record BeneficiaryHistoryView(
        UUID id,
        String subjectType,
        UUID subjectId,
        String action,
        Map<String, Object> details,
        UUID actorId,
        Instant occurredAt) {
}
