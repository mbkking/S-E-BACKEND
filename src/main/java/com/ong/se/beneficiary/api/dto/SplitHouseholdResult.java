// DTO SplitHouseholdResult (A2.8).
package com.ong.se.beneficiary.api.dto;
import java.util.List;
public record SplitHouseholdResult(HouseholdView sourceHousehold, HouseholdView targetHousehold, List<HouseholdMemberView> movedMembers) {}
