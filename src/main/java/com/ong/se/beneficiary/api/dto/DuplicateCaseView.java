// DTO DuplicateCaseView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DuplicateCaseView(
        UUID id,
        UUID beneficiaryId,
        String beneficiaryName,
        UUID candidateBeneficiaryId,
        String candidateName,
        BigDecimal score,
        List<String> scoreReasons,
        String status,
        String resolution,
        UUID survivorId,
        UUID mergedBeneficiaryId,
        String note,
        UUID resolvedBy,
        Instant resolvedAt,
        Instant createdAt,
        Instant updatedAt,
        boolean nominativeRestricted) {
}
