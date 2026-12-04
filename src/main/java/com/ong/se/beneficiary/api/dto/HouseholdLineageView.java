// DTO HouseholdLineageView (A2.8).
package com.ong.se.beneficiary.api.dto;
import java.time.Instant; import java.util.UUID;
public record HouseholdLineageView(UUID id, UUID sourceHouseholdId, UUID targetHouseholdId, UUID memberId, UUID beneficiaryId, String eventType, String reason, UUID createdBy, Instant createdAt) {}
