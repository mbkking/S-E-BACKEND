// DTO SplitHouseholdRequest (A2.8).
package com.ong.se.beneficiary.api.dto;
import java.util.List; import java.util.UUID;
import jakarta.validation.constraints.NotEmpty;
public record SplitHouseholdRequest(@NotEmpty List<UUID> memberIds, String newHouseholdCode, String newHeadName, UUID newVillageId, String reason) {}
