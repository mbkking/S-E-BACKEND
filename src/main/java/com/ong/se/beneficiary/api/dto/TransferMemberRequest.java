// DTO TransferMemberRequest (A2.8).
package com.ong.se.beneficiary.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.NotNull;
public record TransferMemberRequest(@NotNull UUID memberId, @NotNull UUID targetHouseholdId, String relationship, String reason) {}
