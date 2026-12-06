// DTO HouseholdTimelineView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.util.List;
import java.util.UUID;

public record HouseholdTimelineView(
        UUID householdId,
        String householdCode,
        String status,
        long size,
        List<HouseholdMemberView> members,
        List<BeneficiaryHistoryView> events) {
}
