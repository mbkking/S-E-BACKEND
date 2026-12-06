// DTO UniqueBeneficiaryStatsView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record UniqueBeneficiaryStatsView(
        String scope,
        UUID projectId,
        LocalDate from,
        LocalDate to,
        UUID zoneId,
        long directBeneficiaries,
        long indirectBeneficiaries,
        long uniqueBeneficiaries,
        long households,
        long householdMembers,
        long totalIndividuals,
        List<String> rules) {
}
