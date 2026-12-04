// DTO ResolveDuplicateRequest du module M8.
package com.ong.se.beneficiary.api.dto;
import jakarta.validation.constraints.NotBlank;
public record ResolveDuplicateRequest(@NotBlank String decision, String note) {}
