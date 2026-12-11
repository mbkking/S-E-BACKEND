package com.ong.se.platform.api.dto;
import java.time.Instant; import java.util.UUID;
public record PlatformClientView(UUID id, UUID organizationId, String organizationCode, String displayName, String acronym,
        String organizationType, String country, String city, String address,
        String contactEmail, String phone, String website,
        String contactName, String contactRole, String contactPersonEmail, String contactPhone,
        String status, Instant provisionedAt) {}
