package com.ong.se.platform.api.dto;
import java.util.UUID;
public record ProvisionClientResponse(PlatformClientView client, PlatformLicenseView license, UUID adminUserId, String adminEmail, String temporaryPassword) {}
