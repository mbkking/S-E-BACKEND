// DTO DuplicateCandidateView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record DuplicateCandidateView(
        UUID caseId,
        UUID beneficiaryId,
        String fullName,
        Integer ageYears,
        String gender,
        UUID villageId,
        BigDecimal score,
        List<String> reasons,
        String status,
        boolean nominativeRestricted) {
}
