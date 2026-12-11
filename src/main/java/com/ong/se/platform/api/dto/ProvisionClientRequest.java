package com.ong.se.platform.api.dto;
import java.time.LocalDate;
import jakarta.validation.constraints.Email; import jakarta.validation.constraints.NotBlank;
public record ProvisionClientRequest(@NotBlank String organizationCode, @NotBlank String organizationName, @Email String contactEmail,
        @NotBlank @Email String adminEmail, @NotBlank String adminFirstName, @NotBlank String adminLastName,
        String planCode, LocalDate licenseEndsAt, Integer maxUsers, String notes) {}
