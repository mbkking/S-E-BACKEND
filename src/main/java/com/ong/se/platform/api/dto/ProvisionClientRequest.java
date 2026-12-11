package com.ong.se.platform.api.dto;
import java.time.LocalDate;
import jakarta.validation.constraints.Email; import jakarta.validation.constraints.NotBlank;
public record ProvisionClientRequest(
        @NotBlank String organizationCode,
        @NotBlank String organizationName,
        String acronym,
        String organizationType,
        String country,
        String city,
        String address,
        @Email String contactEmail,
        String phone,
        String website,
        String contactName,
        String contactRole,
        @Email String contactPersonEmail,
        String contactPhone,
        @NotBlank @Email String adminEmail,
        @NotBlank String adminFirstName,
        @NotBlank String adminLastName,
        String planCode,
        LocalDate licenseEndsAt,
        Integer maxUsers,
        String notes) {}
