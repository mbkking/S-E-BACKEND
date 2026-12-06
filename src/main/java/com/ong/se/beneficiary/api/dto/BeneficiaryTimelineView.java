// DTO BeneficiaryTimelineView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.util.List;
import java.util.UUID;

public record BeneficiaryTimelineView(
        UUID beneficiaryId,
        String fullName,
        String status,
        UUID mergedIntoId,
        List<BeneficiaryHistoryView> events,
        List<BeneficiaryProjectView> enrollments,
        List<InterventionView> interventions,
        List<HouseholdMemberView> householdMemberships) {
}
