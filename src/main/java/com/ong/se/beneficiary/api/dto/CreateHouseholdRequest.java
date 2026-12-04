// DTO CreateHouseholdRequest du module M8.
package com.ong.se.beneficiary.api.dto;
import java.util.UUID;
public record CreateHouseholdRequest(String householdCode, String headName, UUID villageId) {}
