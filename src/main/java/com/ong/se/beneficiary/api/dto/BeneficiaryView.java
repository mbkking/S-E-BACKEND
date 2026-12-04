// DTO BeneficiaryView du module M8.
package com.ong.se.beneficiary.api.dto;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
public record BeneficiaryView(UUID id, String fullName, LocalDate birthDate, String gender, String phone, String nationalIdRef, UUID villageId, Instant createdAt) {}
