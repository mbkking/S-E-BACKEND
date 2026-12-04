// DTO HouseholdView du module M8.
package com.ong.se.beneficiary.api.dto;
import java.time.Instant; import java.util.UUID;
public record HouseholdView(UUID id, String householdCode, String headName, UUID villageId, Instant createdAt) {}
