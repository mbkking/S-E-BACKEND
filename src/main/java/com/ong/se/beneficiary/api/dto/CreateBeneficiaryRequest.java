// DTO CreateBeneficiaryRequest du module M8.
package com.ong.se.beneficiary.api.dto;
import java.time.LocalDate; import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
public record CreateBeneficiaryRequest(@NotBlank String fullName, LocalDate birthDate, String gender, String phone, String nationalIdRef, UUID villageId) {}
