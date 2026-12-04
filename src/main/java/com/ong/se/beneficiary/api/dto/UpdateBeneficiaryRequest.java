// DTO UpdateBeneficiaryRequest du module M8.
package com.ong.se.beneficiary.api.dto;
import java.time.LocalDate; import java.util.UUID;
public record UpdateBeneficiaryRequest(String fullName, LocalDate birthDate, String gender, String phone, String nationalIdRef, UUID villageId) {}
